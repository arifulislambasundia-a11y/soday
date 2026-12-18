package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "routes")
data class RouteEntity(
    @PrimaryKey val name: String,
    val banglaName: String,
    val sortOrder: Int,
    val isActive: Boolean = true,
    @ColumnInfo(defaultValue = "''") val routeNumber: String = "",
    @ColumnInfo(defaultValue = "''") val customNote: String = ""
)

@Entity(
    tableName = "shops",
    indices = [Index("routeName"), Index("name"), Index("phone")]
)
data class ShopEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val shopCode: String,
    val name: String,
    val ownerName: String,
    val phone: String,
    val altPhone: String = "",
    val address: String,
    val routeName: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val notes: String = "",
    val openingDue: Double = 0.0,
    val isActive: Boolean = true,
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "products",
    indices = [Index(value = ["sku"], unique = true), Index("category"), Index("name")]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sku: String,
    val category: String,
    val unit: String,
    val price: Double,
    val discountPercent: Double = 0.0,
    val stock: Int,
    val minStock: Int = 5,
    val description: String = "",
    val imagePath: String? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0.0") val purchasePrice: Double = 0.0,
    @ColumnInfo(defaultValue = "1") val unitsPerPack: Int = 1,
    @ColumnInfo(defaultValue = "'কার্টন'") val packUnitLabel: String = "কার্টন"
)

@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = ShopEntity::class,
            parentColumns = ["id"],
            childColumns = ["shopId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("shopId"),
        Index("routeName"),
        Index("orderDateEpochDay"),
        Index(value = ["orderNumber"], unique = true)
    ]
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderNumber: String,
    val shopId: Long,
    val routeName: String,
    val orderDateEpochDay: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val subtotal: Double,
    val discountAmount: Double = 0.0,
    val netTotal: Double,
    val paidAmount: Double,
    val dueAmount: Double,
    val status: String, // PAID, PARTIAL, DUE
    val note: String = "",
    val syncStatus: String = "LOCAL_ONLY", // Extendable hook for future optional sync
    @ColumnInfo(defaultValue = "1") val salesRepId: Long = 1L,
    @ColumnInfo(defaultValue = "'আরিফুল ইসলাম'") val salesRepName: String = "আরিফুল ইসলাম",
    @ColumnInfo(defaultValue = "''") val motivationalQuote: String = ""
)

@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("orderId"), Index("productId")]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderId: Long,
    val productId: Long,
    val productNameSnapshot: String,
    val unitSnapshot: String,
    val quantity: Int,
    val unitPrice: Double,
    val discountPercent: Double = 0.0,
    val lineTotal: Double
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = ShopEntity::class,
            parentColumns = ["id"],
            childColumns = ["shopId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("shopId"), Index("orderId"), Index("paymentDate")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val shopId: Long,
    val orderId: Long? = null,
    val amount: Double,
    val paymentDate: Long,
    val note: String = "",
    val paymentType: String, // ORDER_PAYMENT, DUE_COLLECTION, ORDER_EDIT_ADJUSTMENT
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "stock_movements",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productId"), Index("createdAt")]
)
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productId: Long,
    val changeQuantity: Int,
    val previousStock: Int,
    val newStock: Int,
    val reason: String, // ORDER, ORDER_EDIT, RESTOCK, MANUAL_ADJUSTMENT
    val referenceId: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "audit_logs",
    indices = [Index("entityType"), Index("entityId"), Index("timestamp")]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val entityType: String, // ORDER, PRODUCT, SHOP, PAYMENT
    val entityId: Long,
    val action: String,
    val fieldChanged: String,
    val previousValue: String,
    val newValue: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Entity(tableName = "motivational_quotes")
data class MotivationalQuoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val isActive: Boolean = true,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "route_overrides")
data class RouteScheduleOverrideEntity(
    @PrimaryKey val dateEpochDay: Long,
    val assignedRouteName: String?,
    val isHoliday: Boolean = false,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "shop_visits",
    foreignKeys = [
        ForeignKey(
            entity = ShopEntity::class,
            parentColumns = ["id"],
            childColumns = ["shopId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("shopId"), Index("visitDateEpochDay")]
)
data class ShopVisitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val shopId: Long,
    val routeName: String,
    val visitDateEpochDay: Long,
    val visitedAt: Long = System.currentTimeMillis(),
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distanceMeters: Double? = null,
    val visitType: String, // GPS_CHECK_IN, ORDER_TAKEN, MANUAL_VISIT
    val note: String = ""
)

@Entity(tableName = "sales_reps")
data class SalesRepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val assignedRouteName: String = "",
    val dailyTarget: Double = 15000.0,
    val isActive: Boolean = true,
    val canGiveDiscount: Boolean = true,
    val canEditOrders: Boolean = true,
    val canExportReports: Boolean = true,
    val canViewPurchasePrice: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class OrderWithDetails(
    @Embedded val order: OrderEntity,
    @Relation(
        parentColumn = "shopId",
        entityColumn = "id"
    )
    val shop: ShopEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId"
    )
    val items: List<OrderItemEntity>
)

data class PaymentWithShop(
    @Embedded val payment: PaymentEntity,
    @Relation(
        parentColumn = "shopId",
        entityColumn = "id"
    )
    val shop: ShopEntity
)

data class StockMovementWithProduct(
    @Embedded val movement: StockMovementEntity,
    @Relation(
        parentColumn = "productId",
        entityColumn = "id"
    )
    val product: ProductEntity
)

data class ShopVisitWithShop(
    @Embedded val visit: ShopVisitEntity,
    @Relation(
        parentColumn = "shopId",
        entityColumn = "id"
    )
    val shop: ShopEntity
)
