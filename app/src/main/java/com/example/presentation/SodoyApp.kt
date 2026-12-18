package com.example.presentation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.navigation.SodoyRoutes
import com.example.presentation.feature.admin.AdminPanelScreen
import com.example.presentation.feature.admin.SettingsScreen
import com.example.presentation.feature.home.HomeScreen
import com.example.presentation.feature.home.OnboardingScreen
import com.example.presentation.feature.order.NewOrderScreen
import com.example.presentation.feature.order.OrderDetailScreen
import com.example.presentation.feature.order.OrdersScreen
import com.example.presentation.feature.payment.DueCollectionScreen
import com.example.presentation.feature.product.ProductFormScreen
import com.example.presentation.feature.product.ProductsScreen
import com.example.presentation.feature.report.AdvancedReportsScreen
import com.example.presentation.feature.report.DailyReportScreen
import com.example.presentation.feature.report.RouteReportScreen
import com.example.presentation.feature.search.GlobalSearchScreen
import com.example.presentation.feature.shop.ShopDetailScreen
import com.example.presentation.feature.shop.ShopFormScreen
import com.example.presentation.feature.shop.ShopsScreen
import com.example.ui.theme.SodoyTheme
import com.example.utils.GeneratedPdfResult

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val MAIN_TABS = listOf(
    BottomNavTab(SodoyRoutes.HOME, "হোম", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavTab(SodoyRoutes.SHOPS, "দোকান", Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_shops"),
    BottomNavTab(SodoyRoutes.ORDERS, "অর্ডার", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_orders"),
    BottomNavTab(SodoyRoutes.PRODUCTS, "পণ্য", Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_products"),
    BottomNavTab(SodoyRoutes.SETTINGS, "সেটিংস", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun SodoyApp(viewModel: SodoyViewModel) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val selectedRoute by viewModel.selectedRoute.collectAsStateWithLifecycle()
    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val shops by viewModel.shops.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val stockMovements by viewModel.stockMovements.collectAsStateWithLifecycle()
    val shopStatsMap by viewModel.shopStatsMap.collectAsStateWithLifecycle()
    val businessSettings by viewModel.businessSettings.collectAsStateWithLifecycle()
    val adminUnlocked by viewModel.adminUnlocked.collectAsStateWithLifecycle()

    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val dueReminderEnabled by viewModel.dueReminderEnabled.collectAsStateWithLifecycle()
    val lowStockAlertEnabled by viewModel.lowStockAlertEnabled.collectAsStateWithLifecycle()
    val lastBackupAt by viewModel.lastBackupAt.collectAsStateWithLifecycle()
    val todayRouteState by viewModel.todayRouteState.collectAsStateWithLifecycle()
    val autoRouteEnabled by viewModel.autoRouteEnabled.collectAsStateWithLifecycle()
    val nearbyShops by viewModel.nearbyShops.collectAsStateWithLifecycle()
    val nearbyRadiusMeters by viewModel.nearbyRadiusMeters.collectAsStateWithLifecycle()
    val isRefreshingGps by viewModel.isRefreshingGps.collectAsStateWithLifecycle()
    val currentCoordinates by viewModel.currentCoordinates.collectAsStateWithLifecycle()
    val activeSalesRep by viewModel.activeSalesRep.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }
    var latestPdf by remember { mutableStateOf<GeneratedPdfResult?>(null) }

    // Check Admin session expiration safely on foreground resume (never lock during Gallery/Camera/Pickers)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                viewModel.checkAdminSession()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.PdfReady -> latestPdf = event.result
            }
        }
    }

    val navController = rememberNavController()

    SodoyTheme(themeMode = themeMode) {
        when (onboardingCompleted) {
            null -> {
                // Brief DataStore warm-up
                Box(modifier = Modifier.fillMaxSize())
            }
            false -> {
                OnboardingScreen(onFinish = { viewModel.completeOnboarding() })
            }
            true -> {
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = backStackEntry?.destination?.route
                val isMainTab = MAIN_TABS.any { it.route == currentDestination }
                val currency = businessSettings.currencySymbol

                fun navigateTab(route: String) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        floatingActionButton = {
                            if (isMainTab) {
                                ExtendedFloatingActionButton(
                                    onClick = { navController.navigate(SodoyRoutes.newOrder()) },
                                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                    text = { Text("নতুন অর্ডার") },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.testTag("fab_new_order")
                                )
                            }
                        },
                        bottomBar = {
                            if (isMainTab && !useRail) {
                                NavigationBar {
                                    MAIN_TABS.forEach { tab ->
                                        val selected = currentDestination == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, maxLines = 1) },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (isMainTab && useRail) {
                                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                    MAIN_TABS.forEach { tab ->
                                        val selected = currentDestination == tab.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) }
                                        )
                                    }
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = SodoyRoutes.HOME,
                                enterTransition = { fadeIn() },
                                exitTransition = { fadeOut() },
                                modifier = Modifier.weight(1f)
                            ) {
                                composable(SodoyRoutes.HOME) {
                                    HomeScreen(
                                        summary = summary,
                                        selectedRoute = selectedRoute,
                                        todayRouteState = todayRouteState,
                                        autoRouteEnabled = autoRouteEnabled,
                                        activeSrName = activeSalesRep?.name ?: businessSettings.activeSrName,
                                        nearbyShops = nearbyShops,
                                        nearbyRadiusMeters = nearbyRadiusMeters,
                                        isRefreshingGps = isRefreshingGps,
                                        hasGpsCoordinates = currentCoordinates != null,
                                        currencySymbol = currency,
                                        onSelectRoute = { viewModel.selectRoute(it) },
                                        onResetAutoRoute = { viewModel.resetToAutoTodayRoute() },
                                        onChangeNearbyRadius = { viewModel.setNearbyRadiusMeters(it) },
                                        onRefreshGps = { viewModel.refreshCurrentGpsLocation(context) },
                                        onCheckInShop = { viewModel.recordShopVisit(it) },
                                        onOpenShopDetail = { sid -> navController.navigate(SodoyRoutes.shopDetail(sid)) },
                                        onOrderForShop = { sid -> navController.navigate(SodoyRoutes.newOrder(shopId = sid)) },
                                        onOpenOrderDetail = { oid -> navController.navigate(SodoyRoutes.orderDetail(oid)) },
                                        onOpenSearch = { navController.navigate(SodoyRoutes.GLOBAL_SEARCH) },
                                        onNewOrder = { navController.navigate(SodoyRoutes.newOrder()) },
                                        onAddShop = { navController.navigate(SodoyRoutes.shopForm()) },
                                        onOpenProducts = { navigateTab(SodoyRoutes.PRODUCTS) },
                                        onOpenDailyReport = { navController.navigate(SodoyRoutes.DAILY_REPORT) },
                                        onOpenRouteReport = { navController.navigate(SodoyRoutes.ROUTE_REPORT) },
                                        onOpenAdvancedReports = { navController.navigate(SodoyRoutes.ADVANCED_REPORTS) },
                                        onOpenDueCollection = { navController.navigate(SodoyRoutes.dueCollection()) },
                                        onOpenOrders = { navigateTab(SodoyRoutes.ORDERS) },
                                        onOpenShops = { navigateTab(SodoyRoutes.SHOPS) }
                                    )
                                }

                                composable(SodoyRoutes.SHOPS) {
                                    ShopsScreen(
                                        shops = shops,
                                        shopStatsMap = shopStatsMap,
                                        currencySymbol = currency,
                                        onAddShop = { navController.navigate(SodoyRoutes.shopForm()) },
                                        onShopClick = { id -> navController.navigate(SodoyRoutes.shopDetail(id)) },
                                        onCreateOrderForShop = { id -> navController.navigate(SodoyRoutes.newOrder(shopId = id)) }
                                    )
                                }

                                composable(SodoyRoutes.ORDERS) {
                                    OrdersScreen(
                                        orders = orders,
                                        currencySymbol = currency,
                                        onNewOrder = { navController.navigate(SodoyRoutes.newOrder()) },
                                        onOrderClick = { id -> navController.navigate(SodoyRoutes.orderDetail(id)) }
                                    )
                                }

                                composable(SodoyRoutes.PRODUCTS) {
                                    ProductsScreen(
                                        products = products,
                                        stockMovements = stockMovements,
                                        currencySymbol = currency,
                                        isAdminUnlocked = adminUnlocked,
                                        onVerifyAdminPassword = { viewModel.verifyAdminPassword(it) },
                                        onLockAdmin = { viewModel.lockAdmin() },
                                        onAddProduct = { navController.navigate(SodoyRoutes.productForm(lockOnExit = true)) },
                                        onEditProduct = { id -> navController.navigate(SodoyRoutes.productForm(id, lockOnExit = true)) },
                                        onUpdateProductPrice = { prodId, newPrice, newDiscount ->
                                            viewModel.updateProductPrice(prodId, newPrice, newDiscount, revokeAfter = true)
                                        },
                                        onAdjustStock = { prodId, delta, note ->
                                            viewModel.adjustStock(prodId, delta, note = note, revokeAfter = true)
                                        }
                                    )
                                }

                                composable(SodoyRoutes.SETTINGS) {
                                    SettingsScreen(
                                        themeMode = themeMode,
                                        selectedRoute = selectedRoute,
                                        notificationsEnabled = notificationsEnabled,
                                        dueReminderEnabled = dueReminderEnabled,
                                        lowStockAlertEnabled = lowStockAlertEnabled,
                                        lastBackupAt = lastBackupAt,
                                        viewModel = viewModel,
                                        onOpenAdminPanel = { navController.navigate(SodoyRoutes.ADMIN_PANEL) },
                                        onOpenDueCollection = { navController.navigate(SodoyRoutes.dueCollection()) },
                                        onOpenAdvancedReports = { navController.navigate(SodoyRoutes.ADVANCED_REPORTS) }
                                    )
                                }

                                composable(
                                    route = SodoyRoutes.SHOP_FORM,
                                    arguments = listOf(navArgument("shopId") { type = NavType.LongType; defaultValue = -1L })
                                ) { entry ->
                                    val shopId = entry.arguments?.getLong("shopId")?.takeIf { it > 0 }
                                    val existing = shops.firstOrNull { it.id == shopId }
                                    ShopFormScreen(
                                        shopId = shopId,
                                        existingShop = existing,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() },
                                        onSaved = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = SodoyRoutes.SHOP_DETAIL,
                                    arguments = listOf(navArgument("shopId") { type = NavType.LongType })
                                ) { entry ->
                                    val shopId = entry.arguments?.getLong("shopId") ?: -1L
                                    val shop by viewModel.observeShop(shopId).collectAsStateWithLifecycle(initialValue = null)
                                    val shopOrders by viewModel.observeShopOrders(shopId).collectAsStateWithLifecycle(initialValue = emptyList())
                                    val shopPayments by viewModel.observeShopPayments(shopId).collectAsStateWithLifecycle(initialValue = emptyList())
                                    ShopDetailScreen(
                                        shop = shop,
                                        stats = shopStatsMap[shopId],
                                        orders = shopOrders,
                                        payments = shopPayments,
                                        currencySymbol = currency,
                                        onBack = { navController.popBackStack() },
                                        onEditShop = { id -> navController.navigate(SodoyRoutes.shopForm(id)) },
                                        onNewOrder = { id -> navController.navigate(SodoyRoutes.newOrder(shopId = id)) },
                                        onCollectDue = { id -> navController.navigate(SodoyRoutes.dueCollection(shopId = id)) },
                                        onOrderClick = { oid -> navController.navigate(SodoyRoutes.orderDetail(oid)) },
                                        onRecordVisit = { visitedShop -> viewModel.recordShopVisit(visitedShop) }
                                    )
                                }

                                composable(
                                    route = SodoyRoutes.PRODUCT_FORM,
                                    arguments = listOf(
                                        navArgument("productId") { type = NavType.LongType; defaultValue = -1L },
                                        navArgument("lockOnExit") { type = NavType.BoolType; defaultValue = true }
                                    )
                                ) { entry ->
                                    val productId = entry.arguments?.getLong("productId")?.takeIf { it > 0 }
                                    val lockOnExit = entry.arguments?.getBoolean("lockOnExit") ?: true
                                    val existing = products.firstOrNull { it.id == productId }
                                    ProductFormScreen(
                                        productId = productId,
                                        existingProduct = existing,
                                        defaultDiscount = businessSettings.defaultDiscountPercent,
                                        lockOnExit = lockOnExit,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() },
                                        onSaved = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = SodoyRoutes.NEW_ORDER,
                                    arguments = listOf(
                                        navArgument("shopId") { type = NavType.LongType; defaultValue = -1L },
                                        navArgument("editOrderId") { type = NavType.LongType; defaultValue = -1L }
                                    )
                                ) { entry ->
                                    val shopId = entry.arguments?.getLong("shopId")?.takeIf { it > 0 }
                                    val editOrderId = entry.arguments?.getLong("editOrderId")?.takeIf { it > 0 }
                                    val editOrder = editOrderId?.let { id -> orders.firstOrNull { it.order.id == id } }
                                    NewOrderScreen(
                                        preselectedShopId = shopId,
                                        editOrder = editOrder,
                                        shops = shops,
                                        products = products,
                                        currencySymbol = currency,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() },
                                        onOrderSavedGoDetail = { savedId ->
                                            navController.popBackStack()
                                            if (editOrderId == null) {
                                                navController.navigate(SodoyRoutes.orderDetail(savedId))
                                            }
                                        }
                                    )
                                }

                                composable(
                                    route = SodoyRoutes.ORDER_DETAIL,
                                    arguments = listOf(navArgument("orderId") { type = NavType.LongType })
                                ) { entry ->
                                    val orderId = entry.arguments?.getLong("orderId") ?: -1L
                                    val orderDetails by viewModel.observeOrder(orderId).collectAsStateWithLifecycle(initialValue = null)
                                    val auditLogs by viewModel.observeOrderAuditLogs(orderId).collectAsStateWithLifecycle(initialValue = emptyList())
                                    OrderDetailScreen(
                                        orderDetails = orderDetails,
                                        auditLogs = auditLogs,
                                        currencySymbol = currency,
                                        onBack = { navController.popBackStack() },
                                        onEditOrder = { oid -> navController.navigate(SodoyRoutes.newOrder(editOrderId = oid)) },
                                        onGeneratePdf = { details -> viewModel.generateOrderPdf(details) }
                                    )
                                }

                                composable(
                                    route = SodoyRoutes.DUE_COLLECTION,
                                    arguments = listOf(navArgument("shopId") { type = NavType.LongType; defaultValue = -1L })
                                ) { entry ->
                                    val shopId = entry.arguments?.getLong("shopId")?.takeIf { it > 0 }
                                    DueCollectionScreen(
                                        preselectedShopId = shopId,
                                        shops = shops,
                                        shopStatsMap = shopStatsMap,
                                        payments = payments,
                                        currencySymbol = currency,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(SodoyRoutes.DAILY_REPORT) {
                                    DailyReportScreen(
                                        currencySymbol = currency,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() },
                                        onOrderClick = { oid -> navController.navigate(SodoyRoutes.orderDetail(oid)) }
                                    )
                                }

                                composable(SodoyRoutes.ROUTE_REPORT) {
                                    RouteReportScreen(
                                        initialRoute = selectedRoute,
                                        currencySymbol = currency,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(SodoyRoutes.ADVANCED_REPORTS) {
                                    AdvancedReportsScreen(
                                        currencySymbol = currency,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(SodoyRoutes.GLOBAL_SEARCH) {
                                    GlobalSearchScreen(
                                        currencySymbol = currency,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() },
                                        onShopClick = { sid -> navController.navigate(SodoyRoutes.shopDetail(sid)) },
                                        onProductClick = { pid -> navController.navigate(SodoyRoutes.productForm(pid, lockOnExit = true)) },
                                        onOrderClick = { oid -> navController.navigate(SodoyRoutes.orderDetail(oid)) }
                                    )
                                }

                                composable(SodoyRoutes.ADMIN_PANEL) {
                                    AdminPanelScreen(
                                        isUnlocked = adminUnlocked,
                                        products = products,
                                        shops = shops,
                                        businessSettings = businessSettings,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() },
                                        onAddProduct = { navController.navigate(SodoyRoutes.productForm(lockOnExit = false)) },
                                        onEditProduct = { pid -> navController.navigate(SodoyRoutes.productForm(pid, lockOnExit = false)) },
                                        onAddShop = { navController.navigate(SodoyRoutes.shopForm()) },
                                        onEditShop = { sid -> navController.navigate(SodoyRoutes.shopForm(sid)) },
                                        onOpenDailyReport = { navController.navigate(SodoyRoutes.DAILY_REPORT) },
                                        onOpenRouteReport = { navController.navigate(SodoyRoutes.ROUTE_REPORT) },
                                        onOpenAdvancedReports = { navController.navigate(SodoyRoutes.ADVANCED_REPORTS) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // PDF Ready Share / Open Dialog
        latestPdf?.let { pdfRes ->
            AlertDialog(
                onDismissRequest = { latestPdf = null },
                icon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = { Text("PDF তৈরি হয়েছে") },
                text = {
                    Column {
                        Text("ফাইল সংরক্ষিত হয়েছে:", fontWeight = FontWeight.Bold)
                        Text(pdfRes.displayPath, style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.sharePdf(pdfRes.uri)
                            latestPdf = null
                        },
                        modifier = Modifier.testTag("share_pdf_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Text("শেয়ার (WhatsApp/Gmail)", modifier = Modifier.padding(start = 6.dp))
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            viewModel.openPdf(pdfRes.uri)
                            latestPdf = null
                        }) { Text("খুলুন") }
                        TextButton(onClick = { latestPdf = null }) { Text("বন্ধ") }
                    }
                }
            )
        }
    }
}
