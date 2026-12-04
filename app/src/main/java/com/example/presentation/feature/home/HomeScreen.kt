package com.example.presentation.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.DashboardSummary
import com.example.domain.model.RouteDay
import com.example.ui.components.SalesBarChart
import com.example.ui.components.SodoyCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.utils.FormatUtils

private data class QuickActionItem(
    val title: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    summary: DashboardSummary,
    selectedRoute: RouteDay,
    currencySymbol: String,
    onSelectRoute: (RouteDay) -> Unit,
    onOpenSearch: () -> Unit,
    onNewOrder: () -> Unit,
    onAddShop: () -> Unit,
    onOpenProducts: () -> Unit,
    onOpenDailyReport: () -> Unit,
    onOpenRouteReport: () -> Unit,
    onOpenDueCollection: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenShops: () -> Unit
) {
    var routeMenuExpanded by remember { mutableStateOf(false) }
    var chartTabIndex by remember { mutableIntStateOf(1) } // 0=Today, 1=7 Days, 2=30 Days

    val quickActions = remember(
        onNewOrder, onAddShop, onOpenProducts, onOpenDailyReport, onOpenRouteReport, onOpenDueCollection
    ) {
        listOf(
            QuickActionItem("নতুন অর্ডার", Icons.Default.AddShoppingCart, "qa_new_order", onNewOrder),
            QuickActionItem("দোকান যোগ", Icons.Default.AddBusiness, "qa_add_shop", onAddShop),
            QuickActionItem("পণ্য তালিকা", Icons.Default.Inventory2, "qa_products", onOpenProducts),
            QuickActionItem("আজকের রিপোর্ট", Icons.Default.Assessment, "qa_daily_report", onOpenDailyReport),
            QuickActionItem("রুট রিপোর্ট", Icons.Default.AltRoute, "qa_route_report", onOpenRouteReport),
            QuickActionItem("বাকি আদায়", Icons.Default.AccountBalanceWallet, "qa_due_collection", onOpenDueCollection)
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${FormatUtils.banglaGreeting()} 👋",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = FormatUtils.banglaTodayDate(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clickable { routeMenuExpanded = true }
                                    .testTag("home_route_selector")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AltRoute,
                                        contentDescription = "রুট",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = selectedRoute.banglaName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = routeMenuExpanded,
                                onDismissRequest = { routeMenuExpanded = false }
                            ) {
                                RouteDay.ALL_ROUTES.forEach { day ->
                                    DropdownMenuItem(
                                        text = { Text("${day.banglaName} (${day.routeName})") },
                                        onClick = {
                                            onSelectRoute(day)
                                            routeMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("home_global_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "গ্লোবাল সার্চ"
                            )
                        }
                    }
                }
            }

            // Hero Today Sales Card
            item {
                val gradient = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                    )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(gradient)
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "আজকের মোট বিক্রি",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "${selectedRoute.banglaName} • ${summary.totalShopsInSelectedRoute} দোকান",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = FormatUtils.formatMoney(summary.todaySales, currencySymbol),
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "আজকের অর্ডার: ${summary.todayOrders} টি",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            Text(
                                text = "আজ আদায়: ${FormatUtils.formatMoney(summary.todayPaid, currencySymbol)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            // 6 Summary Metric Cards (2 columns x 3 rows)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryMetricCard(
                            title = "আজকের বিক্রি",
                            value = FormatUtils.formatMoney(summary.todaySales, currencySymbol),
                            icon = Icons.Default.TrendingUp,
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenDailyReport
                        )
                        SummaryMetricCard(
                            title = "আজকের অর্ডার",
                            value = "${summary.todayOrders} টি",
                            icon = Icons.Default.ReceiptLong,
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenOrders
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryMetricCard(
                            title = "আজ মোট জমা",
                            value = FormatUtils.formatMoney(summary.todayPaid, currencySymbol),
                            icon = Icons.Default.AccountBalanceWallet,
                            accent = SuccessGreen,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenDueCollection
                        )
                        SummaryMetricCard(
                            title = "সর্বমোট বাকি",
                            value = FormatUtils.formatMoney(summary.totalDue, currencySymbol),
                            icon = Icons.Default.PendingActions,
                            accent = DueRed,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenDueCollection
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryMetricCard(
                            title = "ভিজিট করা দোকান",
                            value = "${summary.visitedShopsToday} টি",
                            icon = Icons.Default.Storefront,
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenShops
                        )
                        SummaryMetricCard(
                            title = "বাকি থাকা অর্ডার",
                            value = "${summary.pendingDueOrders} টি",
                            icon = Icons.Default.WarningAmber,
                            accent = WarningAmber,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenOrders
                        )
                    }
                }
            }

            // Quick Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "দ্রুত কার্যক্রম",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    quickActions.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { action ->
                                SodoyCard(
                                    onClick = action.onClick,
                                    contentPadding = PaddingValues(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag(action.testTag)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = action.icon,
                                                contentDescription = action.title,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = action.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Low Stock Alert Card
            if (summary.lowStockProducts.isNotEmpty()) {
                item {
                    SodoyCard(
                        onClick = onOpenProducts,
                        containerColor = WarningAmberBg.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = "কম স্টক",
                                    tint = WarningAmber
                                )
                                Text(
                                    text = "কম স্টক সতর্কতা (${summary.lowStockProducts.size}টি পণ্য)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = WarningAmber
                                )
                            }
                            Text(
                                text = "সব দেখুন",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        summary.lowStockProducts.take(3).forEach { prod ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = prod.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                StatusBadge(
                                    text = "স্টক: ${prod.stock} ${prod.unit}",
                                    containerColor = DueRedBg,
                                    contentColor = DueRed
                                )
                            }
                        }
                    }
                }
            }

            // Sales Chart (Today / 7 Days / 30 Days)
            item {
                SodoyCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "বিক্রির গ্রাফ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = chartTabIndex == 0,
                            onClick = { chartTabIndex = 0 },
                            label = { Text("আজ") },
                            modifier = Modifier.testTag("chart_tab_today")
                        )
                        FilterChip(
                            selected = chartTabIndex == 1,
                            onClick = { chartTabIndex = 1 },
                            label = { Text("৭ দিন") },
                            modifier = Modifier.testTag("chart_tab_7d")
                        )
                        FilterChip(
                            selected = chartTabIndex == 2,
                            onClick = { chartTabIndex = 2 },
                            label = { Text("৩০ দিন") },
                            modifier = Modifier.testTag("chart_tab_30d")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val points = when (chartTabIndex) {
                        0 -> summary.chartPointsToday
                        1 -> summary.chartPoints7Days
                        else -> summary.chartPoints30Days
                    }
                    SalesBarChart(points = points, currencySymbol = currencySymbol)
                }
            }

            // Route-wise Sales Summary (Exact 6 routes)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "রুট অনুযায়ী বিক্রির সারসংক্ষেপ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "তুলনা ও রিপোর্ট",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onOpenRouteReport() }
                        )
                    }
                    summary.routeSummaries.forEach { route ->
                        SodoyCard(
                            onClick = onOpenRouteReport,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${route.banglaName} (${route.routeName})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "দোকান: ${route.shopCount} • অর্ডার: ${route.orderCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = FormatUtils.formatMoney(route.totalSales, currencySymbol),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "বাকি: ${FormatUtils.formatMoney(route.totalDue, currencySymbol)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (route.totalDue > 0) DueRed else SuccessGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    SodoyCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
