package com.example.domain.model

import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderWithDetails
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.ShopEntity

data class DashboardSummary(
    val todaySales: Double = 0.0,
    val todayOrders: Int = 0,
    val todayPaid: Double = 0.0,
    val totalDue: Double = 0.0,
    val visitedShopsToday: Int = 0,
    val pendingDueOrders: Int = 0,
    val totalShopsInSelectedRoute: Int = 0,
    val routeSummaries: List<RouteSalesSummary> = emptyList(),
    val lowStockProducts: List<ProductEntity> = emptyList(),
    val chartPoints7Days: List<SalesChartPoint> = emptyList(),
    val chartPoints30Days: List<SalesChartPoint> = emptyList(),
    val chartPointsToday: List<SalesChartPoint> = emptyList()
)

data class RouteSalesSummary(
    val routeName: String,
    val banglaName: String,
    val shopCount: Int,
    val orderCount: Int,
    val totalSales: Double,
    val totalPaid: Double,
    val totalDue: Double
)

data class SalesChartPoint(
    val label: String,
    val amount: Double
)

data class ShopStats(
    val shop: ShopEntity,
    val totalOrders: Int = 0,
    val totalSales: Double = 0.0,
    val totalPaid: Double = 0.0,
    val totalDue: Double = 0.0,
    val lastOrderDate: Long? = null
)

data class TopProductStat(
    val productId: Long,
    val productName: String,
    val unit: String,
    val totalQuantity: Int,
    val totalAmount: Double
)

data class DailyReport(
    val dateEpochDay: Long,
    val totalOrders: Int,
    val totalSales: Double,
    val totalPaid: Double,
    val totalDue: Double,
    val totalShops: Int,
    val visitedShops: Int,
    val totalProductQuantity: Int,
    val topProduct: TopProductStat?,
    val topProducts: List<TopProductStat>,
    val orders: List<OrderWithDetails>
)

data class RouteReport(
    val routeName: String,
    val banglaName: String,
    val totalShops: Int,
    val totalOrders: Int,
    val totalSales: Double,
    val totalCollection: Double,
    val totalDue: Double,
    val averageOrderValue: Double,
    val topProducts: List<TopProductStat>
)

data class MonthlyReport(
    val year: Int,
    val month: Int,
    val totalOrders: Int,
    val totalSales: Double,
    val totalCollection: Double,
    val totalDue: Double,
    val activeShopsCount: Int,
    val topProducts: List<TopProductStat>
)

data class FrequentlyOrderedItem(
    val productId: Long,
    val productName: String,
    val orderCount: Int,
    val lastQuantity: Int,
    val lastUnitPrice: Double
)

data class SmartShopOrderContext(
    val previousOrder: OrderWithDetails?,
    val lastPurchasedQtyByProduct: Map<Long, Int>,
    val lastPriceByProduct: Map<Long, Double>,
    val frequentProducts: List<FrequentlyOrderedItem>
)

data class GlobalSearchResult(
    val shops: List<ShopEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val orders: List<OrderWithDetails> = emptyList()
)

data class BusinessSettings(
    val companyName: String = "সদয়",
    val invoiceFooter: String = "সদয়-এর সাথে ব্যবসা করার জন্য আন্তরিক ধন্যবাদ।",
    val defaultDiscountPercent: Double = 0.0,
    val currencySymbol: String = "৳"
)
