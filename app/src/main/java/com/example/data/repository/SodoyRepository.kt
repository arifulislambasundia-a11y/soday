package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.SodoyDatabase
import com.example.data.local.entity.AppSettingEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.MotivationalQuoteEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.OrderWithDetails
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.PaymentWithShop
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RouteEntity
import com.example.data.local.entity.RouteScheduleOverrideEntity
import com.example.data.local.entity.SalesRepEntity
import com.example.data.local.entity.ShopEntity
import com.example.data.local.entity.ShopVisitEntity
import com.example.data.local.entity.ShopVisitWithShop
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.StockMovementWithProduct
import com.example.domain.model.BusinessSettings
import com.example.domain.model.DailyReport
import com.example.domain.model.DashboardSummary
import com.example.domain.model.FrequentlyOrderedItem
import com.example.domain.model.GlobalSearchResult
import com.example.domain.model.MonthlyReport
import com.example.domain.model.NearbyShopInfo
import com.example.domain.model.PeriodSalesReport
import com.example.domain.model.QuoteDisplayMode
import com.example.domain.model.RouteDay
import com.example.domain.model.RouteReport
import com.example.domain.model.RouteSalesSummary
import com.example.domain.model.SalesChartPoint
import com.example.domain.model.ShopPeriodStat
import com.example.domain.model.ShopProximityStatus
import com.example.domain.model.ShopStats
import com.example.domain.model.SmartShopOrderContext
import com.example.domain.model.SrPerformanceStat
import com.example.domain.model.TodayRouteState
import com.example.domain.model.TopProductStat
import com.example.utils.Coordinates
import com.example.utils.FormatUtils
import com.example.utils.ImageStorageManager
import com.example.utils.LocationHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import kotlin.math.roundToInt
import kotlin.random.Random

data class OrderDraftLine(
    val productId: Long,
    val productName: String,
    val unit: String,
    val quantity: Int,
    val unitPrice: Double,
    val discountPercent: Double
) {
    val lineGross: Double get() = quantity * unitPrice
    val lineDiscount: Double get() = lineGross * (discountPercent.coerceIn(0.0, 100.0) / 100.0)
    val lineTotal: Double get() = (lineGross - lineDiscount).coerceAtLeast(0.0)
}

interface OptionalSyncGateway {
    suspend fun syncPendingRecords(): Result<Int>
}

class SodoyRepository(
    private val database: SodoyDatabase,
    private val imageStorage: ImageStorageManager
) {
    private val routeDao = database.routeDao()
    private val shopDao = database.shopDao()
    private val productDao = database.productDao()
    private val orderDao = database.orderDao()
    private val paymentDao = database.paymentDao()
    private val stockDao = database.stockDao()
    private val auditLogDao = database.auditLogDao()
    private val settingDao = database.appSettingDao()
    private val quoteDao = database.motivationalQuoteDao()
    private val routeOverrideDao = database.routeOverrideDao()
    private val shopVisitDao = database.shopVisitDao()
    private val salesRepDao = database.salesRepDao()

    val routesFlow: Flow<List<RouteEntity>> = routeDao.observeAllRoutes()
    val shopsFlow: Flow<List<ShopEntity>> = shopDao.observeAllShops()
    val productsFlow: Flow<List<ProductEntity>> = productDao.observeAllProducts()
    val lowStockProductsFlow: Flow<List<ProductEntity>> = productDao.observeLowStockProducts()
    val ordersFlow: Flow<List<OrderWithDetails>> = orderDao.observeAllOrdersWithDetails()
    val paymentsFlow: Flow<List<PaymentWithShop>> = paymentDao.observeAllPaymentsWithShop()
    val stockMovementsFlow: Flow<List<StockMovementWithProduct>> = stockDao.observeRecentMovements()
    val auditLogsFlow: Flow<List<AuditLogEntity>> = auditLogDao.observeRecentLogs()
    val quotesFlow: Flow<List<MotivationalQuoteEntity>> = quoteDao.observeAllQuotes()
    val routeOverridesFlow: Flow<List<RouteScheduleOverrideEntity>> = routeOverrideDao.observeAllOverrides()
    val shopVisitsFlow: Flow<List<ShopVisitWithShop>> = shopVisitDao.observeAllVisitsWithShop()
    val salesRepsFlow: Flow<List<SalesRepEntity>> = salesRepDao.observeAllSalesReps()

    val businessSettingsFlow: Flow<BusinessSettings> = settingDao.observeAllSettings().map { list ->
        val map = list.associate { it.key to it.value }
        BusinessSettings(
            companyName = map[SodoyDatabase.SETTING_COMPANY_NAME] ?: "সদয়",
            invoiceFooter = map[SodoyDatabase.SETTING_INVOICE_FOOTER]
                ?: "সদয়-এর সাথে ব্যবসা করার জন্য আন্তরিক ধন্যবাদ।",
            defaultDiscountPercent = map[SodoyDatabase.SETTING_DEFAULT_DISCOUNT]?.toDoubleOrNull() ?: 0.0,
            currencySymbol = map[SodoyDatabase.SETTING_CURRENCY] ?: "৳",
            quoteDisplayMode = QuoteDisplayMode.fromString(map[SodoyDatabase.SETTING_QUOTE_MODE]),
            dailyTarget = map[SodoyDatabase.SETTING_DAILY_TARGET]?.toDoubleOrNull() ?: 15000.0,
            activeSrId = map[SodoyDatabase.SETTING_ACTIVE_SR_ID]?.toLongOrNull() ?: 1L,
            activeSrName = map[SodoyDatabase.SETTING_ACTIVE_SR_NAME] ?: "আরিফুল ইসলাম"
        )
    }

    fun observeOrderById(orderId: Long): Flow<OrderWithDetails?> = orderDao.observeOrderWithDetails(orderId)

    fun observeOrderAuditLogs(orderId: Long): Flow<List<AuditLogEntity>> =
        auditLogDao.observeLogsForEntity("ORDER", orderId)

    fun observeShopById(shopId: Long): Flow<ShopEntity?> = shopDao.observeShopById(shopId)

    fun observeOrdersForShop(shopId: Long): Flow<List<OrderWithDetails>> = orderDao.observeOrdersForShop(shopId)

    fun observePaymentsForShop(shopId: Long): Flow<List<PaymentEntity>> = paymentDao.observePaymentsForShop(shopId)

    fun observeStockMovementsForProduct(productId: Long): Flow<List<StockMovementEntity>> =
        stockDao.observeMovementsForProduct(productId)

    fun observeVisitsForShop(shopId: Long): Flow<List<ShopVisitEntity>> =
        shopVisitDao.observeVisitsForShop(shopId)

    suspend fun ensureSeeded() {
        SodoyDatabase.seedInitialDatabase(database)
    }

    // --- Motivational Quotes & Dynamic Selection ---

    suspend fun saveQuote(quote: MotivationalQuoteEntity): Result<Long> = runCatching {
        val clean = quote.text.trim()
        require(clean.length >= 5) { "অন্তত ৫ অক্ষরের একটি অনুপ্রেরণামূলক উক্তি লিখুন" }
        val now = System.currentTimeMillis()
        if (quote.id == 0L) {
            val nextOrder = (quoteDao.getAllQuotesSync().maxOfOrNull { it.sortOrder } ?: 0) + 1
            quoteDao.insertQuote(
                quote.copy(
                    text = clean,
                    sortOrder = if (quote.sortOrder > 0) quote.sortOrder else nextOrder,
                    createdAt = now
                )
            )
        } else {
            quoteDao.updateQuote(quote.copy(text = clean))
            quote.id
        }
    }

    suspend fun deleteQuote(quote: MotivationalQuoteEntity): Result<Unit> = runCatching {
        val remaining = quoteDao.getAllQuotesSync().filter { it.id != quote.id && it.isActive }
        require(remaining.isNotEmpty()) { "অন্তত একটি সক্রিয় উক্তি রাখতে হবে" }
        quoteDao.deleteQuote(quote)
    }

    suspend fun pickNextMotivationalQuote(): String {
        val active = quoteDao.getActiveQuotesSync()
        if (active.isEmpty()) return SodoyDatabase.DEFAULT_QUOTES.first()
        val mode = QuoteDisplayMode.fromString(settingDao.getSetting(SodoyDatabase.SETTING_QUOTE_MODE))
        val lastId = settingDao.getSetting(SodoyDatabase.SETTING_LAST_QUOTE_ID)?.toLongOrNull()
        val chosen = selectQuoteCandidate(active, lastId, mode) ?: active.first()
        settingDao.upsertSetting(
            AppSettingEntity(SodoyDatabase.SETTING_LAST_QUOTE_ID, chosen.id.toString())
        )
        return chosen.text
    }

    // --- Route Schedule Overrides & Auto Route ---

    suspend fun updateRouteNote(route: RouteEntity) {
        routeDao.updateRoute(route)
    }

    suspend fun saveRouteScheduleOverride(
        dateEpochDay: Long,
        assignedRouteName: String?,
        isHoliday: Boolean,
        note: String
    ): Result<Unit> = runCatching {
        if (!isHoliday && assignedRouteName.isNullOrBlank()) {
            routeOverrideDao.deleteOverrideForDay(dateEpochDay)
        } else {
            val cleanRoute = assignedRouteName?.let { RouteDay.fromName(it).routeName }
            routeOverrideDao.upsertOverride(
                RouteScheduleOverrideEntity(
                    dateEpochDay = dateEpochDay,
                    assignedRouteName = if (isHoliday) null else cleanRoute,
                    isHoliday = isHoliday,
                    note = note.trim(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun clearRouteOverride(dateEpochDay: Long) {
        routeOverrideDao.deleteOverrideForDay(dateEpochDay)
    }

    // --- Sales Representative (SR) Management ---

    suspend fun saveSalesRep(rep: SalesRepEntity): Result<Long> = runCatching {
        require(rep.name.isNotBlank()) { "বিক্রয় প্রতিনিধির নাম লিখুন" }
        require(rep.dailyTarget >= 0.0) { "দৈনিক টার্গেট ঋণাত্মক হতে পারবে না" }
        if (rep.id == 0L) {
            salesRepDao.insertSalesRep(rep.copy(name = rep.name.trim(), phone = rep.phone.trim()))
        } else {
            salesRepDao.updateSalesRep(rep.copy(name = rep.name.trim(), phone = rep.phone.trim()))
            val activeId = settingDao.getSetting(SodoyDatabase.SETTING_ACTIVE_SR_ID)?.toLongOrNull()
            if (activeId == rep.id) {
                settingDao.insertAll(
                    listOf(
                        AppSettingEntity(SodoyDatabase.SETTING_ACTIVE_SR_NAME, rep.name.trim()),
                        AppSettingEntity(SodoyDatabase.SETTING_DAILY_TARGET, rep.dailyTarget.toString())
                    )
                )
            }
            rep.id
        }
    }

    suspend fun setActiveSalesRep(rep: SalesRepEntity) {
        settingDao.insertAll(
            listOf(
                AppSettingEntity(SodoyDatabase.SETTING_ACTIVE_SR_ID, rep.id.toString()),
                AppSettingEntity(SodoyDatabase.SETTING_ACTIVE_SR_NAME, rep.name),
                AppSettingEntity(SodoyDatabase.SETTING_DAILY_TARGET, rep.dailyTarget.toString())
            )
        )
    }

    suspend fun deleteSalesRep(rep: SalesRepEntity): Result<Unit> = runCatching {
        val all = salesRepDao.getAllSalesRepsSync()
        require(all.size > 1) { "অন্তত একজন বিক্রয় প্রতিনিধি (SR) সক্রিয় রাখতে হবে" }
        val activeId = settingDao.getSetting(SodoyDatabase.SETTING_ACTIVE_SR_ID)?.toLongOrNull()
        require(activeId != rep.id) { "বর্তমানে সক্রিয় SR মুছা যাবে না — আগে অন্য একজনকে Active করুন" }
        salesRepDao.deleteSalesRep(rep)
    }

    // --- Shop Visit Tracking & Duplicate Prevention ---

    suspend fun recordShopVisit(
        shop: ShopEntity,
        coords: Coordinates?,
        distanceMeters: Double?,
        visitType: String = "GPS_CHECK_IN",
        note: String = ""
    ): Result<Long> = runCatching {
        val now = System.currentTimeMillis()
        val epochDay = FormatUtils.epochDayFromMillis(now)

        if (visitType == "GPS_CHECK_IN" || visitType == "MANUAL_VISIT") {
            val latest = shopVisitDao.getVisitsForShopOnDaySync(shop.id, epochDay).firstOrNull()
            if (latest != null && (now - latest.visitedAt) < 30 * 60 * 1000L) {
                throw IllegalStateException("এই দোকানে ৩০ মিনিটের মধ্যে আগেই ভিজিট রেকর্ড করা হয়েছে")
            }
        }

        shopVisitDao.insertVisit(
            ShopVisitEntity(
                shopId = shop.id,
                routeName = shop.routeName,
                visitDateEpochDay = epochDay,
                visitedAt = now,
                latitude = coords?.latitude,
                longitude = coords?.longitude,
                distanceMeters = distanceMeters,
                visitType = visitType,
                note = note.trim()
            )
        )
    }

    // --- Shop CRUD ---

    suspend fun saveShop(shop: ShopEntity): Result<Long> = runCatching {
        val now = System.currentTimeMillis()
        val normalizedPhone = FormatUtils.normalizeBdPhone(shop.phone)
        require(shop.name.isNotBlank()) { "দোকানের নাম লিখুন" }
        require(shop.ownerName.isNotBlank()) { "মালিকের নাম লিখুন" }
        require(FormatUtils.isValidBdPhone(normalizedPhone)) { "সঠিক বাংলাদেশি মোবাইল নম্বর দিন (যেমন: 017XXXXXXXX)" }
        require(shop.address.isNotBlank()) { "দোকানের পূর্ণ ঠিকানা লিখুন" }
        require(shop.openingDue >= 0.0) { "পূর্বের বাকি ঋণাত্মক হতে পারবে না" }

        val validRoute = RouteDay.fromName(shop.routeName).routeName
        if (shop.id == 0L) {
            val code = shop.shopCode.ifBlank {
                val count = shopDao.getAllShopsSync().size + 101
                "SHP-$count"
            }
            val newEntity = shop.copy(
                shopCode = code,
                phone = normalizedPhone,
                routeName = validRoute,
                createdAt = now,
                updatedAt = now
            )
            shopDao.insertShop(newEntity)
        } else {
            val existing = shopDao.getShopByIdSync(shop.id)
            if (existing != null && existing.photoPath != shop.photoPath) {
                imageStorage.deleteImageFile(existing.photoPath)
            }
            val updated = shop.copy(
                phone = normalizedPhone,
                routeName = validRoute,
                updatedAt = now
            )
            shopDao.updateShop(updated)
            shop.id
        }
    }

    suspend fun deleteShop(shop: ShopEntity): Result<Unit> = runCatching {
        val orderCount = shopDao.countOrdersForShop(shop.id)
        require(orderCount == 0) {
            "এই দোকানের নামে $orderCount টি অর্ডার রয়েছে। হিসাব রক্ষার জন্য দোকানটি মুছা যাবে না — অনুগ্রহ করে Inactive করুন।"
        }
        shopDao.deleteShop(shop)
        imageStorage.deleteImageFile(shop.photoPath)
    }

    suspend fun updateShopRoute(shopId: Long, routeName: String) {
        val valid = RouteDay.fromName(routeName).routeName
        shopDao.updateShopRoute(shopId, valid, System.currentTimeMillis())
    }

    // --- Product CRUD ---

    suspend fun saveProduct(product: ProductEntity): Result<Long> = runCatching {
        val now = System.currentTimeMillis()
        require(product.name.isNotBlank()) { "পণ্যের নাম লিখুন" }
        val cleanSku = product.sku.trim().uppercase()
        require(cleanSku.isNotBlank()) { "প্রোডাক্ট কোড / SKU লিখুন" }
        require(product.price > 0.0) { "পণ্যের দাম ০-এর বেশি হতে হবে" }
        require(product.purchasePrice >= 0.0) { "ক্রয়মূল্য ঋণাত্মক হতে পারবে না" }
        require(product.unitsPerPack >= 1) { "প্যাকেট/কার্টন সংখ্যা কমপক্ষে ১ হতে হবে" }
        require(product.stock >= 0) { "স্টক সংখ্যা ০ বা তার বেশি হতে হবে" }
        require(product.minStock >= 0) { "ন্যূনতম স্টক ০ বা তার বেশি হতে হবে" }
        require(product.discountPercent in 0.0..100.0) { "ডিসকাউন্ট ০ থেকে ১০০%-এর মধ্যে হতে হবে" }

        val duplicateSku = productDao.getProductBySku(cleanSku)
        if (duplicateSku != null && duplicateSku.id != product.id) {
            throw IllegalArgumentException("এই SKU কোড ($cleanSku) আগেই অন্য পণ্যে ব্যবহৃত হয়েছে")
        }

        if (product.id == 0L) {
            val id = productDao.insertProduct(
                product.copy(
                    sku = cleanSku,
                    packUnitLabel = product.packUnitLabel.ifBlank { "কার্টন" },
                    createdAt = now,
                    updatedAt = now
                )
            )
            if (product.stock > 0) {
                stockDao.insertMovement(
                    StockMovementEntity(
                        productId = id,
                        changeQuantity = product.stock,
                        previousStock = 0,
                        newStock = product.stock,
                        reason = "RESTOCK",
                        referenceId = "INITIAL",
                        createdAt = now
                    )
                )
            }
            id
        } else {
            val existing = productDao.getProductByIdSync(product.id)
            if (existing != null && existing.imagePath != product.imagePath) {
                imageStorage.deleteImageFile(existing.imagePath)
            }
            productDao.updateProduct(
                product.copy(
                    sku = cleanSku,
                    packUnitLabel = product.packUnitLabel.ifBlank { "কার্টন" },
                    updatedAt = now
                )
            )
            if (existing != null && existing.stock != product.stock) {
                stockDao.insertMovement(
                    StockMovementEntity(
                        productId = product.id,
                        changeQuantity = product.stock - existing.stock,
                        previousStock = existing.stock,
                        newStock = product.stock,
                        reason = "MANUAL_ADJUSTMENT",
                        referenceId = "ADMIN_EDIT",
                        createdAt = now
                    )
                )
            }
            product.id
        }
    }

    suspend fun deleteProduct(product: ProductEntity): Result<Unit> = runCatching {
        val usedCount = productDao.countOrderItemsForProduct(product.id)
        require(usedCount == 0) {
            "এই পণ্যটি $usedCount টি অর্ডারে ব্যবহৃত হয়েছে। পুরোনো মেমো ঠিক রাখতে এটি মুছা যাবে না — Inactive করুন।"
        }
        productDao.deleteProduct(product)
        imageStorage.deleteImageFile(product.imagePath)
    }

    suspend fun adjustProductStock(
        productId: Long,
        delta: Int,
        reason: String = "MANUAL_ADJUSTMENT",
        reference: String = "স্টক সমন্বয়"
    ): Result<Int> = runCatching {
        val product = productDao.getProductByIdSync(productId)
            ?: throw IllegalArgumentException("পণ্যটি পাওয়া যায়নি")
        val newStock = (product.stock + delta).coerceAtLeast(0)
        val actualDelta = newStock - product.stock
        val now = System.currentTimeMillis()
        database.withTransaction {
            productDao.updateStock(productId, newStock, now)
            stockDao.insertMovement(
                StockMovementEntity(
                    productId = productId,
                    changeQuantity = actualDelta,
                    previousStock = product.stock,
                    newStock = newStock,
                    reason = reason,
                    referenceId = reference,
                    createdAt = now
                )
            )
        }
        newStock
    }

    // --- Smart Ordering Context ---

    suspend fun getSmartContextForShop(shopId: Long): SmartShopOrderContext {
        val shopOrders = orderDao.getOrdersForShopSync(shopId)
        val previousOrder = shopOrders.firstOrNull()
        val lastQtyMap = mutableMapOf<Long, Int>()
        val lastPriceMap = mutableMapOf<Long, Double>()
        val freqMap = mutableMapOf<Long, MutableList<OrderItemEntity>>()

        for (ow in shopOrders) {
            for (item in ow.items) {
                if (!lastQtyMap.containsKey(item.productId)) {
                    lastQtyMap[item.productId] = item.quantity
                    lastPriceMap[item.productId] = item.unitPrice
                }
                freqMap.getOrPut(item.productId) { mutableListOf() }.add(item)
            }
        }

        val frequent = freqMap.entries
            .map { (prodId, list) ->
                val latest = list.first()
                FrequentlyOrderedItem(
                    productId = prodId,
                    productName = latest.productNameSnapshot,
                    orderCount = list.size,
                    lastQuantity = latest.quantity,
                    lastUnitPrice = latest.unitPrice
                )
            }
            .sortedByDescending { it.orderCount }
            .take(8)

        return SmartShopOrderContext(
            previousOrder = previousOrder,
            lastPurchasedQtyByProduct = lastQtyMap,
            lastPriceByProduct = lastPriceMap,
            frequentProducts = frequent
        )
    }

    // --- Order Creation & Editing ---

    suspend fun createOrder(
        shopId: Long,
        lines: List<OrderDraftLine>,
        extraDiscountAmount: Double,
        paidAmount: Double,
        note: String,
        currentCoords: Coordinates? = null
    ): Result<OrderWithDetails> = runCatching {
        val validLines = lines.filter { it.quantity > 0 }
        require(validLines.isNotEmpty()) { "অর্ডারের জন্য অন্তত একটি পণ্য নির্বাচন করুন" }
        require(extraDiscountAmount >= 0.0) { "ডিসকাউন্ট ঋণাত্মক হতে পারবে না" }
        require(paidAmount >= 0.0) { "জমা টাকা ঋণাত্মক হতে পারবে না" }

        val shop = shopDao.getShopByIdSync(shopId)
            ?: throw IllegalArgumentException("দোকান নির্বাচন করুন")

        val subtotal = validLines.sumOf { it.lineTotal }
        val discount = extraDiscountAmount.coerceAtMost(subtotal)
        val netTotal = (subtotal - discount).coerceAtLeast(0.0)
        require(paidAmount <= netTotal + 0.001) { "জমা টাকার পরিমাণ মোট বিলের চেয়ে বেশি হতে পারবে না" }

        val now = System.currentTimeMillis()

        // Duplicate rapid-tap order prevention (same shop & exact items within 15 seconds)
        val latestForShop = orderDao.getOrdersForShopSync(shopId).firstOrNull()
        if (latestForShop != null && (now - latestForShop.order.createdAt) < 15_000L) {
            val prevSig = latestForShop.items.sortedBy { it.productId }
                .joinToString(";") { "${it.productId}:${it.quantity}:${it.unitPrice}" }
            val newSig = validLines.sortedBy { it.productId }
                .joinToString(";") { "${it.productId}:${it.quantity}:${it.unitPrice}" }
            if (prevSig == newSig && kotlin.math.abs(latestForShop.order.netTotal - netTotal) < 0.01) {
                throw IllegalStateException("একই অর্ডার কিছুক্ষণ আগেই সংরক্ষিত হয়েছে (${latestForShop.order.orderNumber})")
            }
        }

        val clampedPaid = paidAmount.coerceIn(0.0, netTotal)
        val dueAmount = (netTotal - clampedPaid).coerceAtLeast(0.0)
        val status = when {
            dueAmount <= 0.01 -> "PAID"
            clampedPaid > 0.0 -> "PARTIAL"
            else -> "DUE"
        }

        val epochDay = FormatUtils.epochDayFromMillis(now)
        val activeSrId = settingDao.getSetting(SodoyDatabase.SETTING_ACTIVE_SR_ID)?.toLongOrNull() ?: 1L
        val activeSrName = settingDao.getSetting(SodoyDatabase.SETTING_ACTIVE_SR_NAME) ?: "আরিফুল ইসলাম"
        val quoteForMemo = pickNextMotivationalQuote()

        val savedOrderId = database.withTransaction {
            val nextSeq = (orderDao.getMaxOrderId() ?: 1000L) + 1001L
            val orderNumber = "ORD-$nextSeq"

            val orderId = orderDao.insertOrder(
                OrderEntity(
                    orderNumber = orderNumber,
                    shopId = shop.id,
                    routeName = shop.routeName,
                    orderDateEpochDay = epochDay,
                    createdAt = now,
                    updatedAt = now,
                    subtotal = subtotal,
                    discountAmount = discount,
                    netTotal = netTotal,
                    paidAmount = clampedPaid,
                    dueAmount = if (dueAmount <= 0.01) 0.0 else dueAmount,
                    status = status,
                    note = note.trim(),
                    salesRepId = activeSrId,
                    salesRepName = activeSrName,
                    motivationalQuote = quoteForMemo
                )
            )

            val itemEntities = validLines.map { line ->
                OrderItemEntity(
                    orderId = orderId,
                    productId = line.productId,
                    productNameSnapshot = line.productName,
                    unitSnapshot = line.unit,
                    quantity = line.quantity,
                    unitPrice = line.unitPrice,
                    discountPercent = line.discountPercent,
                    lineTotal = line.lineTotal
                )
            }
            orderDao.insertOrderItems(itemEntities)

            for (line in validLines) {
                val product = productDao.getProductByIdSync(line.productId) ?: continue
                val newStock = (product.stock - line.quantity).coerceAtLeast(0)
                productDao.updateStock(product.id, newStock, now)
                stockDao.insertMovement(
                    StockMovementEntity(
                        productId = product.id,
                        changeQuantity = newStock - product.stock,
                        previousStock = product.stock,
                        newStock = newStock,
                        reason = "ORDER",
                        referenceId = orderNumber,
                        createdAt = now
                    )
                )
            }

            if (clampedPaid > 0.0) {
                paymentDao.insertPayment(
                    PaymentEntity(
                        shopId = shop.id,
                        orderId = orderId,
                        amount = clampedPaid,
                        paymentDate = now,
                        note = "অর্ডার $orderNumber-এর সাথে জমা",
                        paymentType = "ORDER_PAYMENT",
                        createdAt = now
                    )
                )
            }

            val distance = if (currentCoords != null && shop.latitude != null && shop.longitude != null) {
                LocationHelper.haversineMeters(
                    currentCoords.latitude,
                    currentCoords.longitude,
                    shop.latitude,
                    shop.longitude
                )
            } else {
                null
            }
            shopVisitDao.insertVisit(
                ShopVisitEntity(
                    shopId = shop.id,
                    routeName = shop.routeName,
                    visitDateEpochDay = epochDay,
                    visitedAt = now,
                    latitude = currentCoords?.latitude,
                    longitude = currentCoords?.longitude,
                    distanceMeters = distance,
                    visitType = "ORDER_TAKEN",
                    note = "অর্ডার $orderNumber"
                )
            )

            orderId
        }

        orderDao.getOrderWithDetailsSync(savedOrderId)
            ?: throw IllegalStateException("অর্ডার সংরক্ষণ করা যায়নি")
    }

    suspend fun updateOrder(
        orderId: Long,
        newLines: List<OrderDraftLine>,
        newDiscountAmount: Double,
        newPaidAmount: Double,
        newNote: String
    ): Result<OrderWithDetails> = runCatching {
        val validLines = newLines.filter { it.quantity > 0 }
        require(validLines.isNotEmpty()) { "অর্ডারে অন্তত একটি পণ্য থাকতে হবে" }
        require(newDiscountAmount >= 0.0) { "ডিসকাউন্ট ঋণাত্মক হতে পারবে না" }
        require(newPaidAmount >= 0.0) { "জমা টাকা ঋণাত্মক হতে পারবে না" }

        val existingDetails = orderDao.getOrderWithDetailsSync(orderId)
            ?: throw IllegalArgumentException("অর্ডার পাওয়া যায়নি")
        val oldOrder = existingDetails.order
        val oldItems = existingDetails.items

        val subtotal = validLines.sumOf { it.lineTotal }
        val discount = newDiscountAmount.coerceAtMost(subtotal)
        val netTotal = (subtotal - discount).coerceAtLeast(0.0)
        require(newPaidAmount <= netTotal + 0.001) { "জমা টাকার পরিমাণ মোট বিলের চেয়ে বেশি হতে পারবে না" }

        val clampedPaid = newPaidAmount.coerceIn(0.0, netTotal)
        val dueAmount = (netTotal - clampedPaid).coerceAtLeast(0.0)
        val status = when {
            dueAmount <= 0.01 -> "PAID"
            clampedPaid > 0.0 -> "PARTIAL"
            else -> "DUE"
        }

        val now = System.currentTimeMillis()

        database.withTransaction {
            val oldQtyByProd = oldItems.groupBy { it.productId }.mapValues { (_, v) -> v.sumOf { it.quantity } }
            val newQtyByProd = validLines.groupBy { it.productId }.mapValues { (_, v) -> v.sumOf { it.quantity } }
            val allProdIds = (oldQtyByProd.keys + newQtyByProd.keys).distinct()

            for (prodId in allProdIds) {
                val oldQty = oldQtyByProd[prodId] ?: 0
                val newQty = newQtyByProd[prodId] ?: 0
                val diff = newQty - oldQty
                if (diff != 0) {
                    val product = productDao.getProductByIdSync(prodId) ?: continue
                    val updatedStock = (product.stock - diff).coerceAtLeast(0)
                    productDao.updateStock(prodId, updatedStock, now)
                    stockDao.insertMovement(
                        StockMovementEntity(
                            productId = prodId,
                            changeQuantity = updatedStock - product.stock,
                            previousStock = product.stock,
                            newStock = updatedStock,
                            reason = "ORDER_EDIT",
                            referenceId = oldOrder.orderNumber,
                            createdAt = now
                        )
                    )
                }
            }

            orderDao.deleteItemsForOrder(orderId)
            orderDao.insertOrderItems(
                validLines.map { line ->
                    OrderItemEntity(
                        orderId = orderId,
                        productId = line.productId,
                        productNameSnapshot = line.productName,
                        unitSnapshot = line.unit,
                        quantity = line.quantity,
                        unitPrice = line.unitPrice,
                        discountPercent = line.discountPercent,
                        lineTotal = line.lineTotal
                    )
                }
            )

            orderDao.updateOrder(
                oldOrder.copy(
                    subtotal = subtotal,
                    discountAmount = discount,
                    netTotal = netTotal,
                    paidAmount = clampedPaid,
                    dueAmount = if (dueAmount <= 0.01) 0.0 else dueAmount,
                    status = status,
                    note = newNote.trim(),
                    updatedAt = now
                )
            )

            val paidDiff = clampedPaid - oldOrder.paidAmount
            if (kotlin.math.abs(paidDiff) > 0.01) {
                paymentDao.insertPayment(
                    PaymentEntity(
                        shopId = oldOrder.shopId,
                        orderId = orderId,
                        amount = paidDiff,
                        paymentDate = now,
                        note = "অর্ডার ${oldOrder.orderNumber} এডিট সমন্বয়",
                        paymentType = "ORDER_EDIT_ADJUSTMENT",
                        createdAt = now
                    )
                )
            }

            val oldItemsSummary = oldItems.joinToString(", ") { "${it.productNameSnapshot}×${it.quantity}" }
            val newItemsSummary = validLines.joinToString(", ") { "${it.productName}×${it.quantity}" }
            if (oldItemsSummary != newItemsSummary) {
                auditLogDao.insertLog(
                    AuditLogEntity(
                        entityType = "ORDER",
                        entityId = orderId,
                        action = "EDIT_ITEMS",
                        fieldChanged = "পণ্য ও পরিমাণ",
                        previousValue = oldItemsSummary,
                        newValue = newItemsSummary,
                        timestamp = now
                    )
                )
            }
            if (kotlin.math.abs(oldOrder.discountAmount - discount) > 0.01) {
                auditLogDao.insertLog(
                    AuditLogEntity(
                        entityType = "ORDER",
                        entityId = orderId,
                        action = "EDIT_DISCOUNT",
                        fieldChanged = "ডিসকাউন্ট",
                        previousValue = FormatUtils.formatMoney(oldOrder.discountAmount),
                        newValue = FormatUtils.formatMoney(discount),
                        timestamp = now
                    )
                )
            }
            if (kotlin.math.abs(oldOrder.netTotal - netTotal) > 0.01) {
                auditLogDao.insertLog(
                    AuditLogEntity(
                        entityType = "ORDER",
                        entityId = orderId,
                        action = "EDIT_TOTAL",
                        fieldChanged = "নিট মোট",
                        previousValue = FormatUtils.formatMoney(oldOrder.netTotal),
                        newValue = FormatUtils.formatMoney(netTotal),
                        timestamp = now
                    )
                )
            }
            if (kotlin.math.abs(oldOrder.paidAmount - clampedPaid) > 0.01) {
                auditLogDao.insertLog(
                    AuditLogEntity(
                        entityType = "ORDER",
                        entityId = orderId,
                        action = "EDIT_PAID",
                        fieldChanged = "জমা টাকা",
                        previousValue = FormatUtils.formatMoney(oldOrder.paidAmount),
                        newValue = FormatUtils.formatMoney(clampedPaid),
                        timestamp = now
                    )
                )
            }
            if (oldOrder.note != newNote.trim()) {
                auditLogDao.insertLog(
                    AuditLogEntity(
                        entityType = "ORDER",
                        entityId = orderId,
                        action = "EDIT_NOTE",
                        fieldChanged = "নোট",
                        previousValue = oldOrder.note.ifBlank { "-" },
                        newValue = newNote.trim().ifBlank { "-" },
                        timestamp = now
                    )
                )
            }
        }

        orderDao.getOrderWithDetailsSync(orderId)
            ?: throw IllegalStateException("আপডেট করা অর্ডার লোড করা যায়নি")
    }

    // --- Due Collection ---

    suspend fun collectDue(
        shopId: Long,
        amount: Double,
        paymentDateMillis: Long,
        note: String
    ): Result<Unit> = runCatching {
        require(amount > 0.0) { "আদায়ের পরিমাণ ০-এর বেশি হতে হবে" }
        val shop = shopDao.getShopByIdSync(shopId)
            ?: throw IllegalArgumentException("দোকান পাওয়া যায়নি")
        val unpaidOrders = orderDao.getUnpaidOrdersForShopSync(shopId)
        val totalCurrentDue = shop.openingDue + unpaidOrders.sumOf { it.dueAmount }
        require(amount <= totalCurrentDue + 0.01) {
            "আদায়ের পরিমাণ বর্তমান বাকি (${FormatUtils.formatMoney(totalCurrentDue)})-এর বেশি হতে পারবে না"
        }

        val now = System.currentTimeMillis()
        database.withTransaction {
            paymentDao.insertPayment(
                PaymentEntity(
                    shopId = shopId,
                    orderId = null,
                    amount = amount,
                    paymentDate = paymentDateMillis,
                    note = note.trim().ifBlank { "বাকি আদায়" },
                    paymentType = "DUE_COLLECTION",
                    createdAt = now
                )
            )

            var remaining = amount
            for (order in unpaidOrders) {
                if (remaining <= 0.001) break
                val apply = minOf(remaining, order.dueAmount)
                val newPaid = order.paidAmount + apply
                val newDue = (order.netTotal - newPaid).coerceAtLeast(0.0)
                val newStatus = if (newDue <= 0.01) "PAID" else "PARTIAL"
                orderDao.updateOrder(
                    order.copy(
                        paidAmount = newPaid,
                        dueAmount = if (newDue <= 0.01) 0.0 else newDue,
                        status = newStatus,
                        updatedAt = now
                    )
                )
                remaining -= apply
            }

            if (remaining > 0.001 && shop.openingDue > 0.0) {
                val newOpening = (shop.openingDue - remaining).coerceAtLeast(0.0)
                shopDao.updateOpeningDue(shopId, if (newOpening <= 0.01) 0.0 else newOpening, now)
            }
        }
    }

    // --- Settings & Demo Data ---

    suspend fun saveBusinessSettings(settings: BusinessSettings) {
        settingDao.insertAll(
            listOf(
                AppSettingEntity(SodoyDatabase.SETTING_COMPANY_NAME, settings.companyName.ifBlank { "সদয়" }),
                AppSettingEntity(SodoyDatabase.SETTING_INVOICE_FOOTER, settings.invoiceFooter),
                AppSettingEntity(
                    SodoyDatabase.SETTING_DEFAULT_DISCOUNT,
                    settings.defaultDiscountPercent.coerceIn(0.0, 100.0).toString()
                ),
                AppSettingEntity(SodoyDatabase.SETTING_CURRENCY, settings.currencySymbol.ifBlank { "৳" }),
                AppSettingEntity(SodoyDatabase.SETTING_QUOTE_MODE, settings.quoteDisplayMode.name),
                AppSettingEntity(SodoyDatabase.SETTING_DAILY_TARGET, settings.dailyTarget.coerceAtLeast(0.0).toString()),
                AppSettingEntity(SodoyDatabase.SETTING_ACTIVE_SR_ID, settings.activeSrId.toString()),
                AppSettingEntity(SodoyDatabase.SETTING_ACTIVE_SR_NAME, settings.activeSrName.ifBlank { "আরিফুল ইসলাম" })
            )
        )
    }

    suspend fun updateDailyTarget(target: Double) {
        settingDao.upsertSetting(
            AppSettingEntity(SodoyDatabase.SETTING_DAILY_TARGET, target.coerceAtLeast(0.0).toString())
        )
    }

    suspend fun clearDemoData() {
        database.withTransaction {
            auditLogDao.deleteAll()
            stockDao.deleteAll()
            paymentDao.deleteAll()
            orderDao.deleteAllOrderItems()
            orderDao.deleteAllOrders()
            shopVisitDao.deleteAll()
            routeOverrideDao.deleteAll()
            productDao.deleteAll()
            shopDao.deleteAll()
            SodoyDatabase.ensureExactRoutes(database)
            SodoyDatabase.ensureDefaultQuotesAndRep(database)
        }
        imageStorage.getAllStoredImageFiles().forEach { it.delete() }
    }

    suspend fun seedDemoDataIfEmpty() {
        SodoyDatabase.seedDemoDataIfEmpty(database)
    }

    // --- Pure Analytics Calculators ---

    fun computeShopStatsMap(
        shops: List<ShopEntity>,
        orders: List<OrderWithDetails>,
        payments: List<PaymentWithShop>,
        visits: List<ShopVisitWithShop> = emptyList()
    ): Map<Long, ShopStats> {
        val ordersByShop = orders.groupBy { it.order.shopId }
        val paymentsByShop = payments.groupBy { it.payment.shopId }
        val visitsByShop = visits.groupBy { it.visit.shopId }

        return shops.associate { shop ->
            val shopOrders = ordersByShop[shop.id].orEmpty()
            val shopPayments = paymentsByShop[shop.id].orEmpty()
            val shopVisits = visitsByShop[shop.id].orEmpty()
            val totalSales = shopOrders.sumOf { it.order.netTotal }
            val totalPaid = shopPayments.sumOf { it.payment.amount }.coerceAtLeast(0.0)
            val totalDue = (shop.openingDue + shopOrders.sumOf { it.order.dueAmount }).coerceAtLeast(0.0)
            val lastOrderDate = shopOrders.maxOfOrNull { it.order.createdAt }
            val lastVisitDate = maxOfNotNull(
                lastOrderDate,
                shopVisits.maxOfOrNull { it.visit.visitedAt }
            )
            shop.id to ShopStats(
                shop = shop,
                totalOrders = shopOrders.size,
                totalSales = totalSales,
                totalPaid = totalPaid,
                totalDue = totalDue,
                lastOrderDate = lastOrderDate,
                lastVisitDate = lastVisitDate
            )
        }
    }

    fun computeNearbyShops(
        shops: List<ShopEntity>,
        orders: List<OrderWithDetails>,
        payments: List<PaymentWithShop>,
        visits: List<ShopVisitWithShop>,
        currentCoords: Coordinates?,
        thresholdMeters: Int
    ): List<NearbyShopInfo> {
        val today = FormatUtils.todayEpochDay()
        val statsMap = computeShopStatsMap(shops, orders, payments, visits)
        val visitedTodayIds = (
            visits.filter { it.visit.visitDateEpochDay == today }.map { it.visit.shopId } +
                orders.filter { it.order.orderDateEpochDay == today }.map { it.order.shopId }
            ).toSet()

        return shops.filter { it.isActive }.map { shop ->
            val stats = statsMap[shop.id]
            val dist = if (currentCoords != null && shop.latitude != null && shop.longitude != null) {
                LocationHelper.haversineMeters(
                    currentCoords.latitude,
                    currentCoords.longitude,
                    shop.latitude,
                    shop.longitude
                )
            } else {
                null
            }
            val status = LocationHelper.classifyProximity(dist, thresholdMeters)
            val formattedDist = dist?.let { LocationHelper.formatBanglaDistance(it) }
                ?: if (shop.latitude == null || shop.longitude == null) "GPS পিন নেই" else "GPS অপেক্ষমাণ"
            NearbyShopInfo(
                shop = shop,
                distanceMeters = dist,
                formattedDistance = formattedDist,
                status = status,
                dueAmount = stats?.totalDue ?: shop.openingDue,
                lastOrderDate = stats?.lastOrderDate,
                lastVisitDate = stats?.lastVisitDate,
                visitedToday = shop.id in visitedTodayIds
            )
        }.sortedWith(compareBy<NearbyShopInfo> { it.distanceMeters ?: Double.MAX_VALUE }.thenBy { it.shop.name })
    }

    fun computeDashboardSummary(
        shops: List<ShopEntity>,
        products: List<ProductEntity>,
        orders: List<OrderWithDetails>,
        payments: List<PaymentWithShop>,
        visits: List<ShopVisitWithShop>,
        selectedRoute: RouteDay,
        dailyTarget: Double
    ): DashboardSummary {
        val today = FormatUtils.todayEpochDay()
        val todayOrders = orders.filter { it.order.orderDateEpochDay == today }
        val todaySales = todayOrders.sumOf { it.order.netTotal }
        val todayPaid = payments
            .filter { FormatUtils.epochDayFromMillis(it.payment.paymentDate) == today }
            .sumOf { it.payment.amount }
            .coerceAtLeast(0.0)
        val totalDue = (shops.sumOf { it.openingDue } + orders.sumOf { it.order.dueAmount }).coerceAtLeast(0.0)
        val visitedShopIdsToday = (
            todayOrders.map { it.order.shopId } +
                visits.filter { it.visit.visitDateEpochDay == today }.map { it.visit.shopId }
            ).toSet()
        val activeShopsInRoute = shops.filter { it.routeName == selectedRoute.routeName && it.isActive }
        val visitedInSelectedRoute = activeShopsInRoute.count { it.id in visitedShopIdsToday }
        val remainingInRoute = (activeShopsInRoute.size - visitedInSelectedRoute).coerceAtLeast(0)
        val pendingDueOrders = orders.count { it.order.dueAmount > 0.01 }
        val targetPercent = if (dailyTarget > 0.0) {
            ((todaySales / dailyTarget) * 100.0).coerceAtLeast(0.0)
        } else {
            0.0
        }

        val routeSummaries = RouteDay.ALL_ROUTES.map { day ->
            val routeShops = shops.filter { it.routeName == day.routeName }
            val routeOrders = orders.filter { it.order.routeName == day.routeName }
            val routeSales = routeOrders.sumOf { it.order.netTotal }
            val routePaid = routeOrders.sumOf { it.order.paidAmount }
            val routeDue = (routeShops.sumOf { it.openingDue } + routeOrders.sumOf { it.order.dueAmount }).coerceAtLeast(0.0)
            RouteSalesSummary(
                routeName = day.routeName,
                routeNumber = day.routeNumber,
                banglaName = day.banglaName,
                shopCount = routeShops.size,
                orderCount = routeOrders.size,
                totalSales = routeSales,
                totalPaid = routePaid,
                totalDue = routeDue
            )
        }

        val lowStock = products.filter { it.isActive && it.stock <= it.minStock }.sortedBy { it.stock }

        val points7 = (6 downTo 0).map { offset ->
            val day = today - offset
            val amt = orders.filter { it.order.orderDateEpochDay == day }.sumOf { it.order.netTotal }
            val cal = Calendar.getInstance().apply {
                timeInMillis = FormatUtils.millisFromEpochDay(day)
            }
            val label = "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}"
            SalesChartPoint(label = label, amount = amt)
        }

        val points30 = (5 downTo 0).map { bucket ->
            val endDay = today - (bucket * 5L)
            val startDay = endDay - 4L
            val amt = orders.filter { it.order.orderDateEpochDay in startDay..endDay }.sumOf { it.order.netTotal }
            val cal = Calendar.getInstance().apply {
                timeInMillis = FormatUtils.millisFromEpochDay(endDay)
            }
            val label = "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}"
            SalesChartPoint(label = label, amount = amt)
        }

        val pointsToday = RouteDay.ALL_ROUTES.map { day ->
            val amt = todayOrders.filter { it.order.routeName == day.routeName }.sumOf { it.order.netTotal }
            SalesChartPoint(label = day.banglaName.take(3), amount = amt)
        }

        return DashboardSummary(
            todaySales = todaySales,
            todayOrders = todayOrders.size,
            todayPaid = todayPaid,
            totalDue = totalDue,
            visitedShopsToday = visitedShopIdsToday.size,
            remainingShopsInRoute = remainingInRoute,
            pendingDueOrders = pendingDueOrders,
            totalShopsInSelectedRoute = activeShopsInRoute.size,
            dailyTarget = dailyTarget,
            targetAchievementPercent = targetPercent,
            latestOrders = orders.take(5),
            routeSummaries = routeSummaries,
            lowStockProducts = lowStock,
            chartPoints7Days = points7,
            chartPoints30Days = points30,
            chartPointsToday = pointsToday
        )
    }

    fun computeDailyReport(
        epochDay: Long,
        shops: List<ShopEntity>,
        orders: List<OrderWithDetails>,
        payments: List<PaymentWithShop>,
        visits: List<ShopVisitWithShop> = emptyList(),
        settings: BusinessSettings = BusinessSettings(),
        routeLabel: String = ""
    ): DailyReport {
        val dayOrders = orders.filter { it.order.orderDateEpochDay == epochDay }
        val dayPayments = payments.filter { FormatUtils.epochDayFromMillis(it.payment.paymentDate) == epochDay }
        val dayVisits = visits.filter { it.visit.visitDateEpochDay == epochDay }
        val topProducts = aggregateTopProducts(dayOrders)
        val visitedCount = (dayOrders.map { it.order.shopId } + dayVisits.map { it.visit.shopId }).distinct().size

        return DailyReport(
            dateEpochDay = epochDay,
            salesRepName = dayOrders.firstOrNull()?.order?.salesRepName?.ifBlank { settings.activeSrName }
                ?: settings.activeSrName,
            routeLabel = routeLabel,
            totalOrders = dayOrders.size,
            totalGrossSales = dayOrders.sumOf { it.order.subtotal },
            totalDiscount = dayOrders.sumOf { it.order.discountAmount },
            totalSales = dayOrders.sumOf { it.order.netTotal },
            totalPaid = dayPayments.sumOf { it.payment.amount }.coerceAtLeast(0.0),
            totalDue = dayOrders.sumOf { it.order.dueAmount },
            totalShops = shops.count { it.isActive },
            visitedShops = visitedCount,
            totalProductQuantity = dayOrders.sumOf { ow -> ow.items.sumOf { it.quantity } },
            topProduct = topProducts.firstOrNull(),
            topProducts = topProducts,
            orders = dayOrders
        )
    }

    fun computePeriodReport(
        title: String,
        startEpochDay: Long,
        endEpochDay: Long,
        shops: List<ShopEntity>,
        orders: List<OrderWithDetails>,
        payments: List<PaymentWithShop>,
        visits: List<ShopVisitWithShop>,
        routeFilter: RouteDay? = null,
        srNameFilter: String? = null
    ): PeriodSalesReport {
        val rangeOrders = orders.filter { ow ->
            ow.order.orderDateEpochDay in startEpochDay..endEpochDay &&
                (routeFilter == null || ow.order.routeName == routeFilter.routeName) &&
                (srNameFilter.isNullOrBlank() || ow.order.salesRepName.equals(srNameFilter, ignoreCase = true))
        }
        val rangePayments = payments.filter { pw ->
            val pDay = FormatUtils.epochDayFromMillis(pw.payment.paymentDate)
            pDay in startEpochDay..endEpochDay &&
                (routeFilter == null || pw.shop.routeName == routeFilter.routeName)
        }
        val rangeVisits = visits.filter { vw ->
            vw.visit.visitDateEpochDay in startEpochDay..endEpochDay &&
                (routeFilter == null || vw.visit.routeName == routeFilter.routeName)
        }

        val shopSummaries = rangeOrders.groupBy { it.order.shopId }
            .map { (shopId, list) ->
                val shop = list.first().shop
                ShopPeriodStat(
                    shopId = shopId,
                    shopName = shop.name,
                    routeName = RouteDay.fromName(shop.routeName).banglaName,
                    orderCount = list.size,
                    totalSales = list.sumOf { it.order.netTotal },
                    totalPaid = list.sumOf { it.order.paidAmount },
                    totalDue = list.sumOf { it.order.dueAmount }
                )
            }
            .sortedByDescending { it.totalSales }

        val routeSummaries = RouteDay.ALL_ROUTES.map { day ->
            val routeShops = shops.filter { it.routeName == day.routeName }
            val rOrders = rangeOrders.filter { it.order.routeName == day.routeName }
            RouteSalesSummary(
                routeName = day.routeName,
                routeNumber = day.routeNumber,
                banglaName = day.banglaName,
                shopCount = routeShops.size,
                orderCount = rOrders.size,
                totalSales = rOrders.sumOf { it.order.netTotal },
                totalPaid = rOrders.sumOf { it.order.paidAmount },
                totalDue = rOrders.sumOf { it.order.dueAmount }
            )
        }

        val srSummaries = rangeOrders.groupBy { it.order.salesRepName.ifBlank { "অনির্ধারিত" } }
            .map { (srName, list) ->
                SrPerformanceStat(
                    srName = srName,
                    orderCount = list.size,
                    visitedShopsCount = list.map { it.order.shopId }.distinct().size,
                    totalSales = list.sumOf { it.order.netTotal },
                    totalPaid = list.sumOf { it.order.paidAmount },
                    totalDue = list.sumOf { it.order.dueAmount }
                )
            }
            .sortedByDescending { it.totalSales }

        val visitedCount = (rangeOrders.map { it.order.shopId } + rangeVisits.map { it.visit.shopId }).distinct().size

        return PeriodSalesReport(
            title = title,
            startEpochDay = startEpochDay,
            endEpochDay = endEpochDay,
            totalOrders = rangeOrders.size,
            totalGrossSales = rangeOrders.sumOf { it.order.subtotal },
            totalDiscount = rangeOrders.sumOf { it.order.discountAmount },
            totalSales = rangeOrders.sumOf { it.order.netTotal },
            totalCollection = rangePayments.sumOf { it.payment.amount }.coerceAtLeast(0.0),
            totalDue = rangeOrders.sumOf { it.order.dueAmount },
            visitedShopsCount = visitedCount,
            totalProductQuantity = rangeOrders.sumOf { ow -> ow.items.sumOf { it.quantity } },
            productSummaries = aggregateTopProducts(rangeOrders),
            shopSummaries = shopSummaries,
            routeSummaries = routeSummaries,
            srSummaries = srSummaries,
            orders = rangeOrders
        )
    }

    fun computeRouteReport(
        routeDay: RouteDay,
        shops: List<ShopEntity>,
        orders: List<OrderWithDetails>,
        payments: List<PaymentWithShop>
    ): RouteReport {
        val routeShops = shops.filter { it.routeName == routeDay.routeName }
        val routeShopIds = routeShops.map { it.id }.toSet()
        val routeOrders = orders.filter { it.order.routeName == routeDay.routeName }
        val totalSales = routeOrders.sumOf { it.order.netTotal }
        val totalCollection = payments
            .filter { it.payment.shopId in routeShopIds }
            .sumOf { it.payment.amount }
            .coerceAtLeast(0.0)
        val totalDue = (routeShops.sumOf { it.openingDue } + routeOrders.sumOf { it.order.dueAmount }).coerceAtLeast(0.0)
        val avg = if (routeOrders.isNotEmpty()) ((totalSales / routeOrders.size) * 100.0).roundToInt() / 100.0 else 0.0

        return RouteReport(
            routeName = routeDay.routeName,
            routeNumber = routeDay.routeNumber,
            banglaName = routeDay.banglaName,
            totalShops = routeShops.size,
            totalOrders = routeOrders.size,
            totalSales = totalSales,
            totalCollection = totalCollection,
            totalDue = totalDue,
            averageOrderValue = avg,
            topProducts = aggregateTopProducts(routeOrders)
        )
    }

    fun computeMonthlyReport(
        year: Int,
        monthZeroBased: Int,
        orders: List<OrderWithDetails>,
        payments: List<PaymentWithShop>
    ): MonthlyReport {
        val cal = Calendar.getInstance()
        val monthOrders = orders.filter { ow ->
            cal.timeInMillis = ow.order.createdAt
            cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroBased
        }
        val monthPayments = payments.filter { pw ->
            cal.timeInMillis = pw.payment.paymentDate
            cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroBased
        }
        return MonthlyReport(
            year = year,
            month = monthZeroBased,
            totalOrders = monthOrders.size,
            totalSales = monthOrders.sumOf { it.order.netTotal },
            totalCollection = monthPayments.sumOf { it.payment.amount }.coerceAtLeast(0.0),
            totalDue = monthOrders.sumOf { it.order.dueAmount },
            activeShopsCount = monthOrders.map { it.order.shopId }.distinct().size,
            topProducts = aggregateTopProducts(monthOrders)
        )
    }

    fun globalSearch(
        query: String,
        shops: List<ShopEntity>,
        products: List<ProductEntity>,
        orders: List<OrderWithDetails>
    ): GlobalSearchResult {
        val q = query.trim().lowercase()
        if (q.isBlank()) return GlobalSearchResult()
        val matchedShops = shops.filter {
            it.name.lowercase().contains(q) ||
                it.ownerName.lowercase().contains(q) ||
                it.phone.lowercase().contains(q) ||
                it.address.lowercase().contains(q) ||
                it.shopCode.lowercase().contains(q)
        }
        val matchedProducts = products.filter {
            it.name.lowercase().contains(q) ||
                it.sku.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }
        val matchedOrders = orders.filter { ow ->
            ow.order.orderNumber.lowercase().contains(q) ||
                ow.shop.name.lowercase().contains(q) ||
                ow.shop.phone.lowercase().contains(q) ||
                ow.items.any { it.productNameSnapshot.lowercase().contains(q) }
        }
        return GlobalSearchResult(
            shops = matchedShops,
            products = matchedProducts,
            orders = matchedOrders
        )
    }

    private fun aggregateTopProducts(orders: List<OrderWithDetails>): List<TopProductStat> {
        val map = mutableMapOf<Long, TopProductStat>()
        for (ow in orders) {
            for (item in ow.items) {
                val itemGross = item.quantity * item.unitPrice
                val itemDisc = (itemGross - item.lineTotal).coerceAtLeast(0.0)
                val prev = map[item.productId]
                if (prev == null) {
                    map[item.productId] = TopProductStat(
                        productId = item.productId,
                        productName = item.productNameSnapshot,
                        unit = item.unitSnapshot,
                        totalQuantity = item.quantity,
                        grossAmount = itemGross,
                        discountAmount = itemDisc,
                        totalAmount = item.lineTotal
                    )
                } else {
                    map[item.productId] = prev.copy(
                        totalQuantity = prev.totalQuantity + item.quantity,
                        grossAmount = prev.grossAmount + itemGross,
                        discountAmount = prev.discountAmount + itemDisc,
                        totalAmount = prev.totalAmount + item.lineTotal
                    )
                }
            }
        }
        return map.values.sortedByDescending { it.totalAmount }
    }

    private fun maxOfNotNull(a: Long?, b: Long?): Long? {
        return when {
            a == null -> b
            b == null -> a
            else -> maxOf(a, b)
        }
    }

    companion object {
        fun resolveTodayRouteState(
            overrides: List<RouteScheduleOverrideEntity>,
            epochDay: Long = FormatUtils.todayEpochDay(),
            dayOfWeek: Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        ): TodayRouteState {
            val todayOverride = overrides.firstOrNull { it.dateEpochDay == epochDay }
            if (todayOverride != null) {
                if (todayOverride.isHoliday) {
                    return TodayRouteState(
                        dateEpochDay = epochDay,
                        scheduledRoute = null,
                        activeRoute = RouteDay.todayDefault(),
                        isHoliday = true,
                        isAdminOverridden = true,
                        overrideNote = todayOverride.note,
                        warningMessage = todayOverride.note.ifBlank {
                            "আজ অ্যাডমিন কর্তৃক ছুটির দিন হিসেবে নির্ধারিত হয়েছে।"
                        }
                    )
                }
                val overriddenRoute = RouteDay.fromNameOrNull(todayOverride.assignedRouteName)
                if (overriddenRoute != null) {
                    return TodayRouteState(
                        dateEpochDay = epochDay,
                        scheduledRoute = overriddenRoute,
                        activeRoute = overriddenRoute,
                        isHoliday = false,
                        isAdminOverridden = true,
                        overrideNote = todayOverride.note,
                        warningMessage = todayOverride.note.takeIf { it.isNotBlank() }
                    )
                }
            }

            val dayRoute = RouteDay.forDayOfWeek(dayOfWeek)
            return if (dayRoute == null) {
                TodayRouteState(
                    dateEpochDay = epochDay,
                    scheduledRoute = null,
                    activeRoute = RouteDay.SATURDAY,
                    isHoliday = true,
                    isAdminOverridden = false,
                    warningMessage = "আজ শুক্রবার সাপ্তাহিক ছুটির দিন। কোনো রুট নির্ধারিত নেই (প্রয়োজনে অ্যাডমিন রুট অ্যাসাইন করতে পারবেন)।"
                )
            } else {
                TodayRouteState(
                    dateEpochDay = epochDay,
                    scheduledRoute = dayRoute,
                    activeRoute = dayRoute,
                    isHoliday = false,
                    isAdminOverridden = false
                )
            }
        }

        fun selectQuoteCandidate(
            activeQuotes: List<MotivationalQuoteEntity>,
            lastQuoteId: Long?,
            mode: QuoteDisplayMode,
            randomPicker: (Int) -> Int = { bound -> Random.nextInt(bound) }
        ): MotivationalQuoteEntity? {
            if (activeQuotes.isEmpty()) return null
            val sorted = activeQuotes.sortedWith(compareBy<MotivationalQuoteEntity> { it.sortOrder }.thenBy { it.id })
            if (sorted.size == 1) return sorted.first()

            return when (mode) {
                QuoteDisplayMode.SEQUENTIAL -> {
                    val lastIdx = sorted.indexOfFirst { it.id == lastQuoteId }
                    if (lastIdx < 0) sorted.first() else sorted[(lastIdx + 1) % sorted.size]
                }
                QuoteDisplayMode.RANDOM -> {
                    val candidates = sorted.filter { it.id != lastQuoteId }.ifEmpty { sorted }
                    val pickIdx = randomPicker(candidates.size).coerceIn(0, candidates.lastIndex)
                    candidates[pickIdx]
                }
            }
        }
    }
}
