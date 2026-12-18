package com.example.presentation.feature.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ShopEntity
import com.example.domain.model.DashboardSummary
import com.example.domain.model.NearbyShopInfo
import com.example.domain.model.RouteDay
import com.example.domain.model.ShopProximityStatus
import com.example.domain.model.TodayRouteState
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.SalesBarChart
import com.example.ui.components.SodoyCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.utils.FormatUtils
import com.example.utils.LocationHelper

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
    todayRouteState: TodayRouteState,
    autoRouteEnabled: Boolean,
    activeSrName: String,
    nearbyShops: List<NearbyShopInfo>,
    nearbyRadiusMeters: Int,
    isRefreshingGps: Boolean,
    hasGpsCoordinates: Boolean,
    currencySymbol: String,
    onSelectRoute: (RouteDay) -> Unit,
    onResetAutoRoute: () -> Unit,
    onChangeNearbyRadius: (Int) -> Unit,
    onRefreshGps: () -> Unit,
    onCheckInShop: (ShopEntity) -> Unit,
    onOpenShopDetail: (Long) -> Unit,
    onOrderForShop: (Long) -> Unit,
    onOpenOrderDetail: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onNewOrder: () -> Unit,
    onAddShop: () -> Unit,
    onOpenProducts: () -> Unit,
    onOpenDailyReport: () -> Unit,
    onOpenRouteReport: () -> Unit,
    onOpenAdvancedReports: () -> Unit,
    onOpenDueCollection: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenShops: () -> Unit
) {
    val context = LocalContext.current
    var routeMenuExpanded by remember { mutableStateOf(false) }
    var chartTabIndex by remember { mutableIntStateOf(1) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onRefreshGps()
        }
    }

    LaunchedEffect(Unit) {
        if (LocationHelper.hasLocationPermission(context) && !hasGpsCoordinates) {
            onRefreshGps()
        }
    }

    val quickActions = remember(
        onNewOrder, onAddShop, onOpenProducts, onOpenDailyReport, onOpenAdvancedReports, onOpenDueCollection
    ) {
        listOf(
            QuickActionItem("নতুন অর্ডার", Icons.Default.AddShoppingCart, "qa_new_order", onNewOrder),
            QuickActionItem("দোকান যোগ", Icons.Default.AddBusiness, "qa_add_shop", onAddShop),
            QuickActionItem("পণ্য তালিকা", Icons.Default.Inventory2, "qa_products", onOpenProducts),
            QuickActionItem("আজকের রিপোর্ট", Icons.Default.Assessment, "qa_daily_report", onOpenDailyReport),
            QuickActionItem("উন্নত রিপোর্ট", Icons.Default.Analytics, "qa_advanced_reports", onOpenAdvancedReports),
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header with Date, SR & Auto-Route Selector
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "SR",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "SR: $activeSrName",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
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
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                        text = "${selectedRoute.routeNumber} • ${selectedRoute.banglaName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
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
                                        text = { Text("${day.routeNumber}: ${day.banglaName} (${day.routeName})") },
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

            // Automatic Daily Route / Holiday / Wrong-Route Guard Banner
            if (todayRouteState.isHoliday || (!autoRouteEnabled && !todayRouteState.isHoliday)) {
                item {
                    val isHolidayBanner = todayRouteState.isHoliday
                    SodoyCard(
                        containerColor = if (isHolidayBanner) WarningAmberBg.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isHolidayBanner) Icons.Default.EventBusy else Icons.Default.WarningAmber,
                                contentDescription = "সতর্কতা",
                                tint = if (isHolidayBanner) WarningAmber else MaterialTheme.colorScheme.error
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHolidayBanner) "ছুটির দিন / রুট সতর্কতা"
                                    else "ভিন্ন রুটে কাজ করছেন",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isHolidayBanner) {
                                        todayRouteState.warningMessage
                                            ?: "আজকের জন্য কোনো নিয়মিত রুট নির্ধারিত নেই।"
                                    } else {
                                        "আজকের নির্ধারিত রুট ${todayRouteState.activeRoute.banglaName} (${todayRouteState.activeRoute.routeNumber}), আপনি ${selectedRoute.banglaName} দেখছেন।"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (!autoRouteEnabled && !todayRouteState.isHoliday) {
                                TextButton(
                                    onClick = onResetAutoRoute,
                                    modifier = Modifier.testTag("reset_auto_route_button")
                                ) {
                                    Text("আজকের রুট")
                                }
                            }
                        }
                    }
                }
            }

            // Hero Today Sales + Daily Target & Progress Card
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
                                    text = "${selectedRoute.routeNumber} (${selectedRoute.banglaName}) • ${summary.totalShopsInSelectedRoute} দোকান",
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
                                text = "অর্ডার: ${summary.todayOrders} টি • ভিজিট: ${summary.visitedShopsToday} • বাকি দোকান: ${summary.remainingShopsInRoute}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }

                        // Target & Achievement Bar
                        val clampedProgress = (summary.targetAchievementPercent / 100.0).toFloat().coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "দৈনিক টার্গেট: ${FormatUtils.formatMoney(summary.dailyTarget, currencySymbol)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                                Text(
                                    text = "${FormatUtils.toBanglaDigits(summary.targetAchievementPercent.toInt().toString())}% অর্জিত",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            LinearProgressIndicator(
                                progress = { clampedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.28f),
                                strokeCap = StrokeCap.Round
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
                            title = "ভিজিট / বাকি দোকান",
                            value = "${summary.visitedShopsToday} / ${summary.remainingShopsInRoute}",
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

            // GPS-Based Nearby Registered Shops Detection Card (Foreground Only)
            item {
                SodoyCard(modifier = Modifier.testTag("gps_nearby_shops_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GpsFixed,
                                contentDescription = "GPS",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "নিকটবর্তী নিবন্ধিত দোকান (GPS)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (hasGpsCoordinates) "ফোরগ্রাউন্ড GPS সক্রিয় • অফলাইনে দূরত্ব হিসাব"
                                    else "অফলাইনে GPS অবস্থান আপডেট করুন বা ম্যানুয়ালি দোকান খুলুন",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (isRefreshingGps) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            IconButton(
                                onClick = {
                                    if (LocationHelper.hasLocationPermission(context)) {
                                        onRefreshGps()
                                    } else {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("refresh_gps_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "GPS রিফ্রেশ করুন")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Distance Filter Chips (50m, 100m, 250m, 500m, 1km)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            50 to "৫০ মিটার",
                            100 to "১০০ মিটার",
                            250 to "২৫০ মিটার",
                            500 to "৫০০ মিটার",
                            1000 to "১ কিমি"
                        ).forEach { (meters, label) ->
                            FilterChip(
                                selected = nearbyRadiusMeters == meters,
                                onClick = { onChangeNearbyRadius(meters) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("gps_radius_$meters")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val displayNearby = if (hasGpsCoordinates) {
                        nearbyShops.filter {
                            it.status == ShopProximityStatus.NEARBY || it.status == ShopProximityStatus.UPCOMING
                        }.ifEmpty { nearbyShops.take(3) }
                    } else {
                        nearbyShops.filter { it.shop.routeName == selectedRoute.routeName }.take(3)
                            .ifEmpty { nearbyShops.take(3) }
                    }

                    if (displayNearby.isEmpty()) {
                        Text(
                            text = "কোনো নিবন্ধিত দোকান পাওয়া যায়নি। নতুন দোকান যোগ করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            displayNearby.take(4).forEach { info ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenShopDetail(info.shop.id) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = info.shop.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${info.shop.ownerName} • ${RouteDay.fromName(info.shop.routeName).banglaName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                val (badgeBg, badgeFg) = when (info.status) {
                                                    ShopProximityStatus.NEARBY -> SuccessGreenBg to SuccessGreen
                                                    ShopProximityStatus.UPCOMING -> WarningAmberBg to WarningAmber
                                                    ShopProximityStatus.FAR -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                                StatusBadge(
                                                    text = if (hasGpsCoordinates) "${info.status.labelBn} • ${info.formattedDistance}"
                                                    else info.formattedDistance,
                                                    containerColor = badgeBg,
                                                    contentColor = badgeFg
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "বাকি: ${FormatUtils.formatMoney(info.dueAmount, currencySymbol)}" +
                                                    if (info.visitedToday) " • আজ ভিজিট হয়েছে ✓" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (info.dueAmount > 0) DueRed else SuccessGreen
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onCheckInShop(info.shop) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("nearby_checkin_${info.shop.id}")
                                            ) {
                                                Icon(
                                                    imageVector = if (info.visitedToday) Icons.Default.CheckCircle else Icons.Default.LocationOn,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (info.visitedToday) "পুনরায় ভিজিট" else "ভিজিট")
                                            }
                                            FilledTonalButton(
                                                onClick = { onOrderForShop(info.shop.id) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("nearby_order_${info.shop.id}")
                                            ) {
                                                Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("অর্ডার নিন")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GPS না থাকলে ম্যানুয়ালি দোকান বাছাই করুন:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onOpenShops) {
                            Text("সব দোকান দেখুন")
                        }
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

            // Latest Orders Preview
            if (summary.latestOrders.isNotEmpty()) {
                item {
                    SodoyCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "সাম্প্রতিক অর্ডারসমূহ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "সব দেখুন",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { onOpenOrders() }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        summary.latestOrders.forEachIndexed { idx, ow ->
                            if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenOrderDetail(ow.order.id) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${ow.order.orderNumber} • ${ow.shop.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${FormatUtils.formatTime(ow.order.createdAt)} • ${FormatUtils.formatMoney(ow.order.netTotal, currencySymbol)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OrderStatusBadge(ow.order.status)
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
                    Text(
                        text = "বিক্রির গ্রাফ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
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
                                        text = "${route.routeNumber}: ${route.banglaName} (${route.routeName})",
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
