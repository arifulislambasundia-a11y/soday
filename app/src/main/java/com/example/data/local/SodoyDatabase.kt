package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AppSettingDao
import com.example.data.local.dao.AuditLogDao
import com.example.data.local.dao.OrderDao
import com.example.data.local.dao.PaymentDao
import com.example.data.local.dao.ProductDao
import com.example.data.local.dao.RouteDao
import com.example.data.local.dao.ShopDao
import com.example.data.local.dao.StockDao
import com.example.data.local.entity.AppSettingEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RouteEntity
import com.example.data.local.entity.ShopEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.domain.model.RouteDay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        RouteEntity::class,
        ShopEntity::class,
        ProductEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        PaymentEntity::class,
        StockMovementEntity::class,
        AuditLogEntity::class,
        AppSettingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SodoyDatabase : RoomDatabase() {
    abstract fun routeDao(): RouteDao
    abstract fun shopDao(): ShopDao
    abstract fun productDao(): ProductDao
    abstract fun orderDao(): OrderDao
    abstract fun paymentDao(): PaymentDao
    abstract fun stockDao(): StockDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun appSettingDao(): AppSettingDao

    companion object {
        private const val DATABASE_NAME = "sodoy_offline_db"

        // Safe non-destructive migration scaffold for future schema upgrades
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Future schema migrations preserve existing user records without data loss
            }
        }

        @Volatile
        private var INSTANCE: SodoyDatabase? = null

        fun getInstance(context: Context): SodoyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): SodoyDatabase {
            return Room.databaseBuilder(
                context,
                SodoyDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedInitialDatabase(getInstance(context))
                        }
                    }
                })
                .build()
        }

        suspend fun ensureExactRoutes(database: SodoyDatabase) {
            val existing = database.routeDao().getAllRoutesSync()
            if (existing.size != 6) {
                val routes = RouteDay.ALL_ROUTES.map {
                    RouteEntity(
                        name = it.routeName,
                        banglaName = it.banglaName,
                        sortOrder = it.sortOrder,
                        isActive = true
                    )
                }
                database.routeDao().deleteAll()
                database.routeDao().insertAll(routes)
            }
        }

        suspend fun seedInitialDatabase(database: SodoyDatabase) {
            ensureExactRoutes(database)
            val settingDao = database.appSettingDao()
            if (settingDao.getSetting(SETTING_COMPANY_NAME) == null) {
                settingDao.insertAll(
                    listOf(
                        AppSettingEntity(SETTING_COMPANY_NAME, "সদয়"),
                        AppSettingEntity(SETTING_INVOICE_FOOTER, "সদয়-এর সাথে ব্যবসা করার জন্য আন্তরিক ধন্যবাদ।"),
                        AppSettingEntity(SETTING_DEFAULT_DISCOUNT, "0"),
                        AppSettingEntity(SETTING_CURRENCY, "৳")
                    )
                )
            }
            seedDemoDataIfEmpty(database)
        }

        suspend fun seedDemoDataIfEmpty(database: SodoyDatabase) {
            val shopDao = database.shopDao()
            val productDao = database.productDao()
            if (shopDao.getAllShopsSync().isNotEmpty() || productDao.getAllProductsSync().isNotEmpty()) {
                return
            }

            val now = System.currentTimeMillis()
            val demoShops = listOf(
                ShopEntity(
                    shopCode = "SHP-101",
                    name = "রহমান জেনারেল স্টোর",
                    ownerName = "মোঃ আব্দুর রহমান",
                    phone = "01711223344",
                    altPhone = "01811223344",
                    address = "মিরপুর ১০ গোলচত্বর, ঢাকা",
                    routeName = RouteDay.SATURDAY.routeName,
                    latitude = 23.8069,
                    longitude = 90.3687,
                    notes = "সকাল ১০টার মধ্যে অর্ডার নেওয়া ভালো",
                    openingDue = 1200.0,
                    createdAt = now,
                    updatedAt = now
                ),
                ShopEntity(
                    shopCode = "SHP-102",
                    name = "বিসমিল্লাহ ভ্যারাইটিজ",
                    ownerName = "হাজী করিম উদ্দিন",
                    phone = "01819334455",
                    address = "উত্তরা সেক্টর ৭, ঢাকা",
                    routeName = RouteDay.SUNDAY.routeName,
                    latitude = 23.8728,
                    longitude = 90.3984,
                    notes = "নিয়মিত পাইকারি ক্রেতা",
                    openingDue = 500.0,
                    createdAt = now,
                    updatedAt = now
                ),
                ShopEntity(
                    shopCode = "SHP-103",
                    name = "মদিনা ডিপার্টমেন্টাল স্টোর",
                    ownerName = "জাহিদুল ইসলাম",
                    phone = "01912445566",
                    address = "ধানমন্ডি ২৭, ঢাকা",
                    routeName = RouteDay.MONDAY.routeName,
                    latitude = 23.7549,
                    longitude = 90.3765,
                    openingDue = 0.0,
                    createdAt = now,
                    updatedAt = now
                ),
                ShopEntity(
                    shopCode = "SHP-104",
                    name = "মা-বাবা ট্রেডার্স",
                    ownerName = "নজরুল ইসলাম",
                    phone = "01615556677",
                    address = "যাত্রাবাড়ী চৌরাস্তা, ঢাকা",
                    routeName = RouteDay.TUESDAY.routeName,
                    latitude = 23.7104,
                    longitude = 90.4349,
                    openingDue = 2500.0,
                    createdAt = now,
                    updatedAt = now
                ),
                ShopEntity(
                    shopCode = "SHP-105",
                    name = "জনতা সুপার শপ",
                    ownerName = "তানভীর আহমেদ",
                    phone = "01516667788",
                    address = "বাড্ডা লিংক রোড, ঢাকা",
                    routeName = RouteDay.WEDNESDAY.routeName,
                    latitude = 23.7805,
                    longitude = 90.4267,
                    openingDue = 0.0,
                    createdAt = now,
                    updatedAt = now
                ),
                ShopEntity(
                    shopCode = "SHP-106",
                    name = "সততা মুদি ভান্ডার",
                    ownerName = "সফিকুল ইসলাম",
                    phone = "01317778899",
                    address = "মোহাম্মদপুর টাউন হল, ঢাকা",
                    routeName = RouteDay.THURSDAY.routeName,
                    latitude = 23.7655,
                    longitude = 90.3626,
                    openingDue = 800.0,
                    createdAt = now,
                    updatedAt = now
                )
            )
            shopDao.insertAll(demoShops)

            val demoProducts = listOf(
                ProductEntity(
                    name = "মিনিকেট চাল (৫ কেজি)",
                    sku = "SDY-RICE-05",
                    category = "চাল ও ডাল",
                    unit = "ব্যাগ",
                    price = 385.0,
                    discountPercent = 0.0,
                    stock = 48,
                    minStock = 10,
                    description = "প্রিমিয়াম মানের পরিষ্কার মিনিকেট চাল",
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "সয়াবিন তেল (৫ লিটার)",
                    sku = "SDY-OIL-05",
                    category = "ভোজ্য তেল",
                    unit = "বোতল",
                    price = 840.0,
                    discountPercent = 2.0,
                    stock = 24,
                    minStock = 8,
                    description = "ফর্টিফাইড সয়াবিন তেল ৫ লিটার জার",
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "মসুর ডাল দেশি (১ কেজি)",
                    sku = "SDY-DAL-01",
                    category = "চাল ও ডাল",
                    unit = "প্যাকেট",
                    price = 145.0,
                    discountPercent = 0.0,
                    stock = 60,
                    minStock = 12,
                    description = "বাছাইকৃত দেশি মসুর ডাল",
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "রিফাইন্ড চিনি (১ কেজি)",
                    sku = "SDY-SUG-01",
                    category = "মুদি পণ্য",
                    unit = "প্যাকেট",
                    price = 132.0,
                    discountPercent = 0.0,
                    stock = 4,
                    minStock = 10,
                    description = "সাদা রিফাইন্ড চিনি ১ কেজি প্যাক",
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "গোল্ডেন চা পাতা (৪০০ গ্রাম)",
                    sku = "SDY-TEA-400",
                    category = "পানীয়",
                    unit = "প্যাকেট",
                    price = 210.0,
                    discountPercent = 5.0,
                    stock = 35,
                    minStock = 8,
                    description = "সিলেটের প্রিমিয়াম কড়া স্বাদের চা পাতা",
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "ক্রিম বিস্কুট (ফ্যামিলি প্যাক)",
                    sku = "SDY-BIS-12",
                    category = "স্ন্যাকস",
                    unit = "কার্টন",
                    price = 320.0,
                    discountPercent = 0.0,
                    stock = 18,
                    minStock = 5,
                    description = "১২ পিস ফ্যামিলি বিস্কুট কার্টন",
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "হলুদ ও মরিচ গুঁড়া কম্বো",
                    sku = "SDY-SPC-200",
                    category = "মসলা",
                    unit = "ডজন",
                    price = 460.0,
                    discountPercent = 3.0,
                    stock = 3,
                    minStock = 6,
                    description = "খাঁটি প্যাকেটজাত গুঁড়া মসলা কম্বো",
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "লন্ড্রি ডিটারজেন্ট (১ কেজি)",
                    sku = "SDY-DET-01",
                    category = "হোম কেয়ার",
                    unit = "প্যাকেট",
                    price = 155.0,
                    discountPercent = 0.0,
                    stock = 42,
                    minStock = 10,
                    description = "লেবু সুবাসযুক্ত ডিটারজেন্ট পাউডার",
                    createdAt = now,
                    updatedAt = now
                )
            )
            productDao.insertAll(demoProducts)
        }

        const val SETTING_COMPANY_NAME = "company_name"
        const val SETTING_INVOICE_FOOTER = "invoice_footer"
        const val SETTING_DEFAULT_DISCOUNT = "default_discount"
        const val SETTING_CURRENCY = "currency_symbol"
    }
}
