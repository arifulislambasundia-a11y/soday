package com.example.domain.model

import com.example.data.local.entity.OrderWithDetails
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.SalesRepEntity
import com.example.data.local.entity.ShopEntity
import com.example.data.local.entity.ShopVisitEntity

enum class ShopProximityStatus(val labelBn: String) {
    NEARBY("Nearby Shop"),
    UPCOMING("Upcoming Shop"),
    FAR("দূরে")
}

data class NearbyShopInfo(
    val shop: ShopEntity,
    val distanceMeters: Double?,
    val formattedDistance: String,
    val status: ShopProximityStatus,
    val dueAmount: Double,
    val lastOrderDate: Long?,
    val lastVisitDate: Long?,
    val visitedToday: Boolean
)

data class TodayRouteState(
    val dateEpochDay: Long = 0L,
    val scheduledRoute: RouteDay? = RouteDay.todayScheduledOrNull(),
    val activeRoute: RouteDay = RouteDay.todayDefault(),
    val isHoliday: Boolean = false,
    val isAdminOverridden: Boolean = false,
    val overrideNote: String = "",
    val warningMessage: String? = null
)

data class DashboardSummary(
    val todaySales: Double = 0.0,
    val todayOrders: Int = 0,
    val todayPaid: Double = 0.0,
    val totalDue: Double = 0.0,
    val visitedShopsToday: Int = 0,
    val remainingShopsInRoute: Int = 0,
    val pendingDueOrders: Int = 0,
    val totalShopsInSelectedRoute: Int = 0,
    val dailyTarget: Double = 15000.0,
    val targetAchievementPercent: Double = 0.0,
    val latestOrders: List<OrderWithDetails> = emptyList(),
    val routeSummaries: List<RouteSalesSummary> = emptyList(),
    val lowStockProducts: List<ProductEntity> = emptyList(),
    val chartPoints7Days: List<SalesChartPoint> = emptyList(),
    val chartPoints30Days: List<SalesChartPoint> = emptyList(),
    val chartPointsToday: List<SalesChartPoint> = emptyList()
)

data class RouteSalesSummary(
    val routeName: String,
    val routeNumber: String,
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
    val lastOrderDate: Long? = null,
    val lastVisitDate: Long? = null
)

data class TopProductStat(
    val productId: Long,
    val productName: String,
    val unit: String,
    val totalQuantity: Int,
    val grossAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalAmount: Double,
    val estimatedCost: Double = 0.0
)

data class DailyReport(
    val dateEpochDay: Long,
    val salesRepName: String = "সদয় সেলস টিম",
    val routeLabel: String = "",
    val totalOrders: Int,
    val totalGrossSales: Double = 0.0,
    val totalDiscount: Double = 0.0,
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

data class PeriodSalesReport(
    val title: String,
    val startEpochDay: Long,
    val endEpochDay: Long,
    val totalOrders: Int,
    val totalGrossSales: Double,
    val totalDiscount: Double,
    val totalSales: Double,
    val totalCollection: Double,
    val totalDue: Double,
    val visitedShopsCount: Int,
    val totalProductQuantity: Int,
    val productSummaries: List<TopProductStat>,
    val shopSummaries: List<ShopPeriodStat>,
    val routeSummaries: List<RouteSalesSummary>,
    val srSummaries: List<SrPerformanceStat>,
    val orders: List<OrderWithDetails>
)

data class ShopPeriodStat(
    val shopId: Long,
    val shopName: String,
    val routeName: String,
    val orderCount: Int,
    val totalSales: Double,
    val totalPaid: Double,
    val totalDue: Double
)

data class SrPerformanceStat(
    val srName: String,
    val orderCount: Int,
    val visitedShopsCount: Int,
    val totalSales: Double,
    val totalPaid: Double,
    val totalDue: Double
)

data class RouteReport(
    val routeName: String,
    val routeNumber: String = "",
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
    val currencySymbol: String = "৳",
    val quoteDisplayMode: QuoteDisplayMode = QuoteDisplayMode.SEQUENTIAL,
    val dailyTarget: Double = 15000.0,
    val activeSrId: Long = 1L,
    val activeSrName: String = "আরিফুল ইসলাম"
)

data class SavedDailyReportFile(
    val fileName: String,
    val filePath: String,
    val dateLabel: String,
    val sizeBytes: Long,
    val lastModified: Long
)

data class SrPermissionsSummary(
    val activeRep: SalesRepEntity? = null,
    val recentVisits: List<ShopVisitEntity> = emptyList()
)
