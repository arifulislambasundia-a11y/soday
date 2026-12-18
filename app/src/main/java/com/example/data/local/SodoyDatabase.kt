package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AppSettingDao
import com.example.data.local.dao.AuditLogDao
import com.example.data.local.dao.MotivationalQuoteDao
import com.example.data.local.dao.OrderDao
import com.example.data.local.dao.PaymentDao
import com.example.data.local.dao.ProductDao
import com.example.data.local.dao.RouteDao
import com.example.data.local.dao.RouteScheduleOverrideDao
import com.example.data.local.dao.SalesRepDao
import com.example.data.local.dao.ShopDao
import com.example.data.local.dao.ShopVisitDao
import com.example.data.local.dao.StockDao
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
        AppSettingEntity::class,
        MotivationalQuoteEntity::class,
        RouteScheduleOverrideEntity::class,
        ShopVisitEntity::class,
        SalesRepEntity::class
    ],
    version = 2,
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
    abstract fun motivationalQuoteDao(): MotivationalQuoteDao
    abstract fun routeOverrideDao(): RouteScheduleOverrideDao
    abstract fun shopVisitDao(): ShopVisitDao
    abstract fun salesRepDao(): SalesRepDao

    companion object {
        private const val DATABASE_NAME = "sodoy_offline_db"

        val DEFAULT_QUOTES = listOf(
            "আপনার আজকের পরিশ্রমই আগামী দিনের সফলতা।",
            "প্রতিটি অর্ডার সফলতার পথে এক ধাপ এগিয়ে যাওয়া।",
            "সততা ও পরিশ্রমই ব্যবসার মূল শক্তি।",
            "আজকের সেরা কাজই আগামী দিনের সাফল্য।",
            "গ্রাহকের সন্তুষ্টিই আমাদের সবচেয়ে বড় অর্জন।",
            "থেমে না থেকে এগিয়ে যাওয়াই সফলতার চাবিকাঠি।",
            "প্রতিদিন নতুন লক্ষ্য, প্রতিদিন নতুন সম্ভাবনা।"
        )

        // Non-destructive migration from v1 to v2 preserving all existing user records
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE routes ADD COLUMN routeNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE routes ADD COLUMN customNote TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE routes SET routeNumber = 'Route 01' WHERE name = 'Saturday'")
                db.execSQL("UPDATE routes SET routeNumber = 'Route 02' WHERE name = 'Sunday'")
                db.execSQL("UPDATE routes SET routeNumber = 'Route 03' WHERE name = 'Monday'")
                db.execSQL("UPDATE routes SET routeNumber = 'Route 04' WHERE name = 'Tuesday'")
                db.execSQL("UPDATE routes SET routeNumber = 'Route 05' WHERE name = 'Wednesday'")
                db.execSQL("UPDATE routes SET routeNumber = 'Route 06' WHERE name = 'Thursday'")

                db.execSQL("ALTER TABLE products ADD COLUMN purchasePrice REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE products ADD COLUMN unitsPerPack INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE products ADD COLUMN packUnitLabel TEXT NOT NULL DEFAULT 'কার্টন'")

                db.execSQL("ALTER TABLE orders ADD COLUMN salesRepId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE orders ADD COLUMN salesRepName TEXT NOT NULL DEFAULT 'আরিফুল ইসলাম'")
                db.execSQL("ALTER TABLE orders ADD COLUMN motivationalQuote TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS motivational_quotes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        text TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS route_overrides (
                        dateEpochDay INTEGER PRIMARY KEY NOT NULL,
                        assignedRouteName TEXT,
                        isHoliday INTEGER NOT NULL,
                        note TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS shop_visits (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        shopId INTEGER NOT NULL,
                        routeName TEXT NOT NULL,
                        visitDateEpochDay INTEGER NOT NULL,
                        visitedAt INTEGER NOT NULL,
                        latitude REAL,
                        longitude REAL,
                        distanceMeters REAL,
                        visitType TEXT NOT NULL,
                        note TEXT NOT NULL,
                        FOREIGN KEY(shopId) REFERENCES shops(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_shop_visits_shopId ON shop_visits (shopId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_shop_visits_visitDateEpochDay ON shop_visits (visitDateEpochDay)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sales_reps (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        assignedRouteName TEXT NOT NULL,
                        dailyTarget REAL NOT NULL,
                        isActive INTEGER NOT NULL,
                        canGiveDiscount INTEGER NOT NULL,
                        canEditOrders INTEGER NOT NULL,
                        canExportReports INTEGER NOT NULL,
                        canViewPurchasePrice INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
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

                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            ensureDefaultsOnOpen(getInstance(context))
                        }
                    }
                })
                .build()
        }

        suspend fun ensureExactRoutes(database: SodoyDatabase) {
            val existing = database.routeDao().getAllRoutesSync()
            if (existing.size != 6 || existing.any { it.routeNumber.isBlank() }) {
                val existingMap = existing.associateBy { it.name }
                val routes = RouteDay.ALL_ROUTES.map { day ->
                    val prev = existingMap[day.routeName]
                    RouteEntity(
                        name = day.routeName,
                        banglaName = prev?.banglaName?.ifBlank { day.banglaName } ?: day.banglaName,
                        sortOrder = day.sortOrder,
                        isActive = prev?.isActive ?: true,
                        routeNumber = day.routeNumber,
                        customNote = prev?.customNote ?: ""
                    )
                }
                database.routeDao().insertAll(routes)
            }
        }

        suspend fun ensureDefaultQuotesAndRep(database: SodoyDatabase) {
            val quoteDao = database.motivationalQuoteDao()
            if (quoteDao.getAllQuotesSync().isEmpty()) {
                val now = System.currentTimeMillis()
                quoteDao.insertAll(
                    DEFAULT_QUOTES.mapIndexed { idx, txt ->
                        MotivationalQuoteEntity(
                            text = txt,
                            isActive = true,
                            sortOrder = idx + 1,
                            createdAt = now
                        )
                    }
                )
            }

            val repDao = database.salesRepDao()
            if (repDao.getAllSalesRepsSync().isEmpty()) {
                repDao.insertSalesRep(
                    SalesRepEntity(
                        id = 1L,
                        name = "আরিফুল ইসলাম",
                        phone = "01711000000",
                        assignedRouteName = "",
                        dailyTarget = 15000.0,
                        isActive = true,
                        canGiveDiscount = true,
                        canEditOrders = true,
                        canExportReports = true,
                        canViewPurchasePrice = false,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }

            val settingDao = database.appSettingDao()
            if (settingDao.getSetting(SETTING_QUOTE_MODE) == null) {
                settingDao.upsertSetting(AppSettingEntity(SETTING_QUOTE_MODE, "SEQUENTIAL"))
            }
            if (settingDao.getSetting(SETTING_DAILY_TARGET) == null) {
                settingDao.upsertSetting(AppSettingEntity(SETTING_DAILY_TARGET, "15000"))
            }
            if (settingDao.getSetting(SETTING_ACTIVE_SR_ID) == null) {
                settingDao.upsertSetting(AppSettingEntity(SETTING_ACTIVE_SR_ID, "1"))
            }
            if (settingDao.getSetting(SETTING_ACTIVE_SR_NAME) == null) {
                settingDao.upsertSetting(AppSettingEntity(SETTING_ACTIVE_SR_NAME, "আরিফুল ইসলাম"))
            }
        }

        suspend fun ensureDefaultsOnOpen(database: SodoyDatabase) {
            ensureExactRoutes(database)
            ensureDefaultQuotesAndRep(database)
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
                        AppSettingEntity(SETTING_CURRENCY, "৳"),
                        AppSettingEntity(SETTING_QUOTE_MODE, "SEQUENTIAL"),
                        AppSettingEntity(SETTING_DAILY_TARGET, "15000"),
                        AppSettingEntity(SETTING_ACTIVE_SR_ID, "1"),
                        AppSettingEntity(SETTING_ACTIVE_SR_NAME, "আরিফুল ইসলাম")
                    )
                )
            }
            ensureDefaultQuotesAndRep(database)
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
                    purchasePrice = 345.0,
                    unitsPerPack = 5,
                    packUnitLabel = "বস্তা",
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
                    purchasePrice = 795.0,
                    unitsPerPack = 4,
                    packUnitLabel = "কার্টন",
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
                    purchasePrice = 128.0,
                    unitsPerPack = 10,
                    packUnitLabel = "বস্তা",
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
                    purchasePrice = 120.0,
                    unitsPerPack = 20,
                    packUnitLabel = "বস্তা",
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
                    purchasePrice = 185.0,
                    unitsPerPack = 24,
                    packUnitLabel = "কার্টন",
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
                    unit = "পিস",
                    price = 320.0,
                    purchasePrice = 285.0,
                    unitsPerPack = 12,
                    packUnitLabel = "কার্টন",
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
                    unit = "প্যাকেট",
                    price = 460.0,
                    purchasePrice = 415.0,
                    unitsPerPack = 12,
                    packUnitLabel = "ডজন",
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
                    purchasePrice = 135.0,
                    unitsPerPack = 12,
                    packUnitLabel = "বক্স",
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
        const val SETTING_QUOTE_MODE = "quote_display_mode"
        const val SETTING_LAST_QUOTE_ID = "last_quote_id"
        const val SETTING_DAILY_TARGET = "daily_target"
        const val SETTING_ACTIVE_SR_ID = "active_sr_id"
        const val SETTING_ACTIVE_SR_NAME = "active_sr_name"
    }
}
