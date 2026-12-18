package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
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
import kotlinx.coroutines.flow.Flow

@Dao
interface RouteDao {
    @Query("SELECT * FROM routes ORDER BY sortOrder ASC")
    fun observeAllRoutes(): Flow<List<RouteEntity>>

    @Query("SELECT * FROM routes ORDER BY sortOrder ASC")
    suspend fun getAllRoutesSync(): List<RouteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(routes: List<RouteEntity>)

    @Update
    suspend fun updateRoute(route: RouteEntity)

    @Query("DELETE FROM routes")
    suspend fun deleteAll()
}

@Dao
interface ShopDao {
    @Query("SELECT * FROM shops ORDER BY name COLLATE NOCASE ASC")
    fun observeAllShops(): Flow<List<ShopEntity>>

    @Query("SELECT * FROM shops ORDER BY id ASC")
    suspend fun getAllShopsSync(): List<ShopEntity>

    @Query("SELECT * FROM shops WHERE id = :shopId")
    fun observeShopById(shopId: Long): Flow<ShopEntity?>

    @Query("SELECT * FROM shops WHERE id = :shopId")
    suspend fun getShopByIdSync(shopId: Long): ShopEntity?

    @Query("SELECT COUNT(*) FROM orders WHERE shopId = :shopId")
    suspend fun countOrdersForShop(shopId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShop(shop: ShopEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(shops: List<ShopEntity>)

    @Update
    suspend fun updateShop(shop: ShopEntity)

    @Delete
    suspend fun deleteShop(shop: ShopEntity)

    @Query("DELETE FROM shops")
    suspend fun deleteAll()

    @Query("UPDATE shops SET openingDue = :newOpeningDue, updatedAt = :updatedAt WHERE id = :shopId")
    suspend fun updateOpeningDue(shopId: Long, newOpeningDue: Double, updatedAt: Long)

    @Query("UPDATE shops SET routeName = :routeName, updatedAt = :updatedAt WHERE id = :shopId")
    suspend fun updateShopRoute(shopId: Long, routeName: String, updatedAt: Long)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY id ASC")
    suspend fun getAllProductsSync(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :productId")
    suspend fun getProductByIdSync(productId: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE sku = :sku LIMIT 1")
    suspend fun getProductBySku(sku: String): ProductEntity?

    @Query("SELECT * FROM products WHERE stock <= minStock AND isActive = 1 ORDER BY stock ASC")
    fun observeLowStockProducts(): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM order_items WHERE productId = :productId")
    suspend fun countOrderItemsForProduct(productId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("DELETE FROM products")
    suspend fun deleteAll()

    @Query("UPDATE products SET stock = :newStock, updatedAt = :updatedAt WHERE id = :productId")
    suspend fun updateStock(productId: Long, newStock: Int, updatedAt: Long)
}

@Dao
interface OrderDao {
    @Transaction
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAllOrdersWithDetails(): Flow<List<OrderWithDetails>>

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :orderId")
    fun observeOrderWithDetails(orderId: Long): Flow<OrderWithDetails?>

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :orderId")
    suspend fun getOrderWithDetailsSync(orderId: Long): OrderWithDetails?

    @Transaction
    @Query("SELECT * FROM orders WHERE shopId = :shopId ORDER BY createdAt DESC")
    fun observeOrdersForShop(shopId: Long): Flow<List<OrderWithDetails>>

    @Transaction
    @Query("SELECT * FROM orders WHERE shopId = :shopId ORDER BY createdAt DESC")
    suspend fun getOrdersForShopSync(shopId: Long): List<OrderWithDetails>

    @Query("SELECT * FROM orders ORDER BY id ASC")
    suspend fun getAllOrdersSync(): List<OrderEntity>

    @Query("SELECT * FROM order_items ORDER BY id ASC")
    suspend fun getAllOrderItemsSync(): List<OrderItemEntity>

    @Query("SELECT * FROM orders WHERE shopId = :shopId AND dueAmount > 0 ORDER BY createdAt ASC")
    suspend fun getUnpaidOrdersForShopSync(shopId: Long): List<OrderEntity>

    @Query("SELECT MAX(id) FROM orders")
    suspend fun getMaxOrderId(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrders(orders: List<OrderEntity>)

    @Update
    suspend fun updateOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Query("DELETE FROM order_items WHERE orderId = :orderId")
    suspend fun deleteItemsForOrder(orderId: Long)

    @Query("DELETE FROM order_items")
    suspend fun deleteAllOrderItems()

    @Query("DELETE FROM orders")
    suspend fun deleteAllOrders()
}

@Dao
interface PaymentDao {
    @Transaction
    @Query("SELECT * FROM payments ORDER BY paymentDate DESC, createdAt DESC")
    fun observeAllPaymentsWithShop(): Flow<List<PaymentWithShop>>

    @Query("SELECT * FROM payments WHERE shopId = :shopId ORDER BY paymentDate DESC, createdAt DESC")
    fun observePaymentsForShop(shopId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY id ASC")
    suspend fun getAllPaymentsSync(): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<PaymentEntity>)

    @Query("DELETE FROM payments WHERE orderId = :orderId AND paymentType = 'ORDER_PAYMENT'")
    suspend fun deleteInitialPaymentForOrder(orderId: Long)

    @Query("DELETE FROM payments")
    suspend fun deleteAll()
}

@Dao
interface StockDao {
    @Transaction
    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC LIMIT 200")
    fun observeRecentMovements(): Flow<List<StockMovementWithProduct>>

    @Query("SELECT * FROM stock_movements WHERE productId = :productId ORDER BY createdAt DESC")
    fun observeMovementsForProduct(productId: Long): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements ORDER BY id ASC")
    suspend fun getAllMovementsSync(): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovement(movement: StockMovementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(movements: List<StockMovementEntity>)

    @Query("DELETE FROM stock_movements")
    suspend fun deleteAll()
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs WHERE entityType = :entityType AND entityId = :entityId ORDER BY timestamp DESC")
    fun observeLogsForEntity(entityType: String, entityId: Long): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeRecentLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY id ASC")
    suspend fun getAllLogsSync(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<AuditLogEntity>)

    @Query("DELETE FROM audit_logs")
    suspend fun deleteAll()
}

@Dao
interface AppSettingDao {
    @Query("SELECT * FROM app_settings")
    fun observeAllSettings(): Flow<List<AppSettingEntity>>

    @Query("SELECT * FROM app_settings")
    suspend fun getAllSettingsSync(): List<AppSettingEntity>

    @Query("SELECT value FROM app_settings WHERE key = :key")
    suspend fun getSetting(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(setting: AppSettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(settings: List<AppSettingEntity>)

    @Query("DELETE FROM app_settings")
    suspend fun deleteAll()
}

@Dao
interface MotivationalQuoteDao {
    @Query("SELECT * FROM motivational_quotes ORDER BY sortOrder ASC, id ASC")
    fun observeAllQuotes(): Flow<List<MotivationalQuoteEntity>>

    @Query("SELECT * FROM motivational_quotes ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllQuotesSync(): List<MotivationalQuoteEntity>

    @Query("SELECT * FROM motivational_quotes WHERE isActive = 1 ORDER BY sortOrder ASC, id ASC")
    suspend fun getActiveQuotesSync(): List<MotivationalQuoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuote(quote: MotivationalQuoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(quotes: List<MotivationalQuoteEntity>)

    @Update
    suspend fun updateQuote(quote: MotivationalQuoteEntity)

    @Delete
    suspend fun deleteQuote(quote: MotivationalQuoteEntity)

    @Query("DELETE FROM motivational_quotes")
    suspend fun deleteAll()
}

@Dao
interface RouteScheduleOverrideDao {
    @Query("SELECT * FROM route_overrides ORDER BY dateEpochDay DESC")
    fun observeAllOverrides(): Flow<List<RouteScheduleOverrideEntity>>

    @Query("SELECT * FROM route_overrides ORDER BY dateEpochDay ASC")
    suspend fun getAllOverridesSync(): List<RouteScheduleOverrideEntity>

    @Query("SELECT * FROM route_overrides WHERE dateEpochDay = :epochDay LIMIT 1")
    suspend fun getOverrideForDaySync(epochDay: Long): RouteScheduleOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverride(overrideEntity: RouteScheduleOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(overrides: List<RouteScheduleOverrideEntity>)

    @Query("DELETE FROM route_overrides WHERE dateEpochDay = :epochDay")
    suspend fun deleteOverrideForDay(epochDay: Long)

    @Query("DELETE FROM route_overrides")
    suspend fun deleteAll()
}

@Dao
interface ShopVisitDao {
    @Transaction
    @Query("SELECT * FROM shop_visits ORDER BY visitedAt DESC LIMIT 300")
    fun observeAllVisitsWithShop(): Flow<List<ShopVisitWithShop>>

    @Query("SELECT * FROM shop_visits WHERE visitDateEpochDay = :epochDay ORDER BY visitedAt DESC")
    fun observeVisitsForDay(epochDay: Long): Flow<List<ShopVisitEntity>>

    @Query("SELECT * FROM shop_visits WHERE shopId = :shopId AND visitDateEpochDay = :epochDay ORDER BY visitedAt DESC")
    suspend fun getVisitsForShopOnDaySync(shopId: Long, epochDay: Long): List<ShopVisitEntity>

    @Query("SELECT * FROM shop_visits WHERE shopId = :shopId ORDER BY visitedAt DESC LIMIT 50")
    fun observeVisitsForShop(shopId: Long): Flow<List<ShopVisitEntity>>

    @Query("SELECT * FROM shop_visits ORDER BY id ASC")
    suspend fun getAllVisitsSync(): List<ShopVisitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVisit(visit: ShopVisitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(visits: List<ShopVisitEntity>)

    @Query("DELETE FROM shop_visits")
    suspend fun deleteAll()
}

@Dao
interface SalesRepDao {
    @Query("SELECT * FROM sales_reps ORDER BY id ASC")
    fun observeAllSalesReps(): Flow<List<SalesRepEntity>>

    @Query("SELECT * FROM sales_reps ORDER BY id ASC")
    suspend fun getAllSalesRepsSync(): List<SalesRepEntity>

    @Query("SELECT * FROM sales_reps WHERE id = :id LIMIT 1")
    suspend fun getSalesRepByIdSync(id: Long): SalesRepEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesRep(rep: SalesRepEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reps: List<SalesRepEntity>)

    @Update
    suspend fun updateSalesRep(rep: SalesRepEntity)

    @Delete
    suspend fun deleteSalesRep(rep: SalesRepEntity)

    @Query("DELETE FROM sales_reps")
    suspend fun deleteAll()
}
