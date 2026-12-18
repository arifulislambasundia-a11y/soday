package com.example.utils

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.SodoyDatabase
import com.example.data.local.entity.AppSettingEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.MotivationalQuoteEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RouteEntity
import com.example.data.local.entity.RouteScheduleOverrideEntity
import com.example.data.local.entity.SalesRepEntity
import com.example.data.local.entity.ShopEntity
import com.example.data.local.entity.ShopVisitEntity
import com.example.data.local.entity.StockMovementEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class SodoyBackupPayload(
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val routes: List<RouteEntity> = emptyList(),
    val shops: List<ShopEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val orders: List<OrderEntity> = emptyList(),
    val orderItems: List<OrderItemEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val stockMovements: List<StockMovementEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val settings: List<AppSettingEntity> = emptyList(),
    val motivationalQuotes: List<MotivationalQuoteEntity> = emptyList(),
    val routeOverrides: List<RouteScheduleOverrideEntity> = emptyList(),
    val shopVisits: List<ShopVisitEntity> = emptyList(),
    val salesReps: List<SalesRepEntity> = emptyList()
)

class BackupManager(
    private val context: Context,
    private val database: SodoyDatabase,
    private val imageStorage: ImageStorageManager
) {
    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(SodoyBackupPayload::class.java)

    suspend fun exportBackupToUri(targetUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val rawShops = database.shopDao().getAllShopsSync()
            val rawProducts = database.productDao().getAllProductsSync()

            val imageFilesToInclude = mutableMapOf<String, File>()

            val portableShops = rawShops.map { shop ->
                val p = shop.photoPath
                if (!p.isNullOrBlank() && File(p).exists()) {
                    val zipName = "images/shop_${File(p).name}"
                    imageFilesToInclude[zipName] = File(p)
                    shop.copy(photoPath = zipName)
                } else {
                    shop.copy(photoPath = null)
                }
            }

            val portableProducts = rawProducts.map { prod ->
                val p = prod.imagePath
                if (!p.isNullOrBlank() && File(p).exists()) {
                    val zipName = "images/prod_${File(p).name}"
                    imageFilesToInclude[zipName] = File(p)
                    prod.copy(imagePath = zipName)
                } else {
                    prod.copy(imagePath = null)
                }
            }

            val payload = SodoyBackupPayload(
                version = 2,
                routes = database.routeDao().getAllRoutesSync(),
                shops = portableShops,
                products = portableProducts,
                orders = database.orderDao().getAllOrdersSync(),
                orderItems = database.orderDao().getAllOrderItemsSync(),
                payments = database.paymentDao().getAllPaymentsSync(),
                stockMovements = database.stockDao().getAllMovementsSync(),
                auditLogs = database.auditLogDao().getAllLogsSync(),
                settings = database.appSettingDao().getAllSettingsSync(),
                motivationalQuotes = database.motivationalQuoteDao().getAllQuotesSync(),
                routeOverrides = database.routeOverrideDao().getAllOverridesSync(),
                shopVisits = database.shopVisitDao().getAllVisitsSync(),
                salesReps = database.salesRepDao().getAllSalesRepsSync()
            )

            val json = adapter.toJson(payload)

            context.contentResolver.openOutputStream(targetUri)?.use { os ->
                ZipOutputStream(os).use { zos ->
                    zos.putNextEntry(ZipEntry("backup.json"))
                    zos.write(json.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    for ((entryName, file) in imageFilesToInclude) {
                        zos.putNextEntry(ZipEntry(entryName))
                        FileInputStream(file).use { fis -> fis.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            } ?: throw IllegalStateException("ব্যাকআপ ফাইল লেখার জন্য খোলা যায়নি")

            "ব্যাকআপ সফলভাবে সংরক্ষিত হয়েছে (${portableShops.size} দোকান, ${portableProducts.size} পণ্য, ${payload.orders.size} অর্ডার)"
        }
    }

    suspend fun restoreBackupFromUri(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            var jsonContent: String? = null
            val restoredImagesMap = mutableMapOf<String, String>()

            context.contentResolver.openInputStream(sourceUri)?.use { inputStream ->
                ZipInputStream(inputStream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            when {
                                entry.name == "backup.json" -> {
                                    jsonContent = zis.readBytes().toString(Charsets.UTF_8)
                                }
                                entry.name.startsWith("images/") -> {
                                    val rel = entry.name.removePrefix("images/")
                                    val safeFileName = File(rel).name
                                    val targetFile = imageStorage.resolveRestoreTargetFile(safeFileName)
                                    targetFile.parentFile?.mkdirs()
                                    FileOutputStream(targetFile).use { fos ->
                                        zis.copyTo(fos)
                                    }
                                    restoredImagesMap[entry.name] = targetFile.absolutePath
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: throw IllegalStateException("ব্যাকআপ ফাইল পড়া যায়নি")

            val payload = jsonContent?.let { adapter.fromJson(it) }
                ?: throw IllegalArgumentException("সঠিক সদয় ব্যাকআপ ফাইল পাওয়া যায়নি")

            imageStorage.getAllStoredImageFiles().forEach { existing ->
                if (!restoredImagesMap.values.contains(existing.absolutePath)) {
                    existing.delete()
                }
            }

            val restoredShops = payload.shops.map { shop ->
                val mapped = shop.photoPath?.let { restoredImagesMap[it] }
                shop.copy(photoPath = mapped)
            }
            val restoredProducts = payload.products.map { prod ->
                val mapped = prod.imagePath?.let { restoredImagesMap[it] }
                prod.copy(imagePath = mapped)
            }

            database.withTransaction {
                database.auditLogDao().deleteAll()
                database.stockDao().deleteAll()
                database.paymentDao().deleteAll()
                database.orderDao().deleteAllOrderItems()
                database.orderDao().deleteAllOrders()
                database.shopVisitDao().deleteAll()
                database.routeOverrideDao().deleteAll()
                database.motivationalQuoteDao().deleteAll()
                database.salesRepDao().deleteAll()
                database.productDao().deleteAll()
                database.shopDao().deleteAll()
                database.appSettingDao().deleteAll()
                database.routeDao().deleteAll()

                SodoyDatabase.ensureExactRoutes(database)
                if (restoredShops.isNotEmpty()) database.shopDao().insertAll(restoredShops)
                if (restoredProducts.isNotEmpty()) database.productDao().insertAll(restoredProducts)
                if (payload.orders.isNotEmpty()) database.orderDao().insertOrders(payload.orders)
                if (payload.orderItems.isNotEmpty()) database.orderDao().insertOrderItems(payload.orderItems)
                if (payload.payments.isNotEmpty()) database.paymentDao().insertAll(payload.payments)
                if (payload.stockMovements.isNotEmpty()) database.stockDao().insertAll(payload.stockMovements)
                if (payload.auditLogs.isNotEmpty()) database.auditLogDao().insertLogs(payload.auditLogs)
                if (payload.settings.isNotEmpty()) database.appSettingDao().insertAll(payload.settings)
                if (payload.motivationalQuotes.isNotEmpty()) {
                    database.motivationalQuoteDao().insertAll(payload.motivationalQuotes)
                }
                if (payload.routeOverrides.isNotEmpty()) {
                    database.routeOverrideDao().insertAll(payload.routeOverrides)
                }
                if (payload.shopVisits.isNotEmpty()) {
                    database.shopVisitDao().insertAll(payload.shopVisits)
                }
                if (payload.salesReps.isNotEmpty()) {
                    database.salesRepDao().insertAll(payload.salesReps)
                }
                SodoyDatabase.ensureDefaultQuotesAndRep(database)
            }

            "রিস্টোর সম্পন্ন: ${restoredShops.size} দোকান, ${restoredProducts.size} পণ্য, ${payload.orders.size} অর্ডার"
        }
    }
}
