package com.example.presentation

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.MotivationalQuoteEntity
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
import com.example.data.local.entity.StockMovementWithProduct
import com.example.data.repository.OrderDraftLine
import com.example.data.repository.SodoyRepository
import com.example.di.AppContainer
import com.example.domain.model.BusinessSettings
import com.example.domain.model.DailyReport
import com.example.domain.model.DashboardSummary
import com.example.domain.model.GlobalSearchResult
import com.example.domain.model.MonthlyReport
import com.example.domain.model.NearbyShopInfo
import com.example.domain.model.PeriodSalesReport
import com.example.domain.model.QuoteDisplayMode
import com.example.domain.model.RouteDay
import com.example.domain.model.RouteReport
import com.example.domain.model.SavedDailyReportFile
import com.example.domain.model.ShopStats
import com.example.domain.model.SmartShopOrderContext
import com.example.domain.model.ThemeMode
import com.example.domain.model.TodayRouteState
import com.example.utils.AdminSecurityManager
import com.example.utils.BackupManager
import com.example.utils.Coordinates
import com.example.utils.FormatUtils
import com.example.utils.GeneratedPdfResult
import com.example.utils.ImageStorageManager
import com.example.utils.LocationHelper
import com.example.utils.NotificationHelper
import com.example.utils.PdfGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed class UiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : UiEvent()
    data class PdfReady(val result: GeneratedPdfResult) : UiEvent()
}

class SodoyViewModel(
    private val repository: SodoyRepository,
    private val prefs: UserPreferencesRepository,
    val imageStorage: ImageStorageManager,
    private val pdfGenerator: PdfGenerator,
    private val backupManager: BackupManager,
    val adminSecurity: AdminSecurityManager,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    companion object {
        private const val KEY_EDIT_SESSION_AUTHORIZED = "sodoy_edit_session_authorized"
        private const val KEY_IMAGE_PICKER_IN_PROGRESS = "sodoy_image_picker_in_progress"
    }

    private val _uiEvents = MutableSharedFlow<UiEvent>()
    val uiEvents = _uiEvents.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _currentCoordinates = MutableStateFlow<Coordinates?>(null)
    val currentCoordinates: StateFlow<Coordinates?> = _currentCoordinates.asStateFlow()

    private val _isRefreshingGps = MutableStateFlow(false)
    val isRefreshingGps: StateFlow<Boolean> = _isRefreshingGps.asStateFlow()

    private val _savedDailyReports = MutableStateFlow<List<SavedDailyReportFile>>(emptyList())
    val savedDailyReports: StateFlow<List<SavedDailyReportFile>> = _savedDailyReports.asStateFlow()

    // Image picker state kept strictly separate from admin authentication state
    val isImagePickerInProgress: StateFlow<Boolean> = savedStateHandle
        .getStateFlow(KEY_IMAGE_PICKER_IN_PROGRESS, false)

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val onboardingCompleted: StateFlow<Boolean?> = prefs.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val autoRouteEnabled: StateFlow<Boolean> = prefs.autoRouteEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val nearbyRadiusMeters: StateFlow<Int> = prefs.nearbyRadiusMeters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 250)

    val notificationsEnabled: StateFlow<Boolean> = prefs.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val dueReminderEnabled: StateFlow<Boolean> = prefs.dueReminderEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val lowStockAlertEnabled: StateFlow<Boolean> = prefs.lowStockAlertEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val lastBackupAt: StateFlow<Long> = prefs.lastBackupAt
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val routes: StateFlow<List<RouteEntity>> = repository.routesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shops: StateFlow<List<ShopEntity>> = repository.shopsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<ProductEntity>> = repository.productsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockProducts: StateFlow<List<ProductEntity>> = repository.lowStockProductsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<OrderWithDetails>> = repository.ordersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payments: StateFlow<List<PaymentWithShop>> = repository.paymentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stockMovements: StateFlow<List<StockMovementWithProduct>> = repository.stockMovementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quotes: StateFlow<List<MotivationalQuoteEntity>> = repository.quotesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routeOverrides: StateFlow<List<RouteScheduleOverrideEntity>> = repository.routeOverridesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shopVisits: StateFlow<List<ShopVisitWithShop>> = repository.shopVisitsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val salesReps: StateFlow<List<SalesRepEntity>> = repository.salesRepsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val businessSettings: StateFlow<BusinessSettings> = repository.businessSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessSettings())

    val adminUnlocked: StateFlow<Boolean> = adminSecurity.isUnlocked

    val todayRouteState: StateFlow<TodayRouteState> = routeOverrides.combine(prefs.autoRouteEnabled) { overrides, _ ->
        SodoyRepository.resolveTodayRouteState(overrides)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SodoyRepository.resolveTodayRouteState(emptyList()))

    val selectedRoute: StateFlow<RouteDay> = combine(
        prefs.selectedRoute,
        prefs.autoRouteEnabled,
        todayRouteState
    ) { manualRoute, isAuto, todayState ->
        if (isAuto) todayState.activeRoute else manualRoute
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RouteDay.todayDefault())

    val activeSalesRep: StateFlow<SalesRepEntity?> = combine(
        salesReps,
        businessSettings
    ) { reps, settings ->
        reps.firstOrNull { it.id == settings.activeSrId } ?: reps.firstOrNull { it.isActive } ?: reps.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val shopStatsMap: StateFlow<Map<Long, ShopStats>> = combine(
        shops, orders, payments, shopVisits
    ) { s, o, p, v ->
        repository.computeShopStatsMap(s, o, p, v)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val nearbyShops: StateFlow<List<NearbyShopInfo>> = combine(
        combine(shops, orders, payments) { s, o, p -> Triple(s, o, p) },
        combine(shopVisits, currentCoordinates, nearbyRadiusMeters) { v, c, r -> Triple(v, c, r) }
    ) { (s, o, p), (v, coords, radius) ->
        repository.computeNearbyShops(s, o, p, v, coords, radius)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardSummary: StateFlow<DashboardSummary> = combine(
        combine(shops, products, orders) { s, pr, o -> Triple(s, pr, o) },
        combine(payments, shopVisits, selectedRoute, businessSettings) { pa, v, r, bs ->
            listOf(pa, v, r, bs)
        }
    ) { (s, pr, o), second ->
        @Suppress("UNCHECKED_CAST")
        val pa = second[0] as List<PaymentWithShop>
        @Suppress("UNCHECKED_CAST")
        val v = second[1] as List<ShopVisitWithShop>
        val route = second[2] as RouteDay
        val bs = second[3] as BusinessSettings
        repository.computeDashboardSummary(s, pr, o, pa, v, route, bs.dailyTarget)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    init {
        if (savedStateHandle.get<Boolean>(KEY_EDIT_SESSION_AUTHORIZED) == true) {
            adminSecurity.restoreFromSavedState(true)
        } else if (adminSecurity.isUnlocked.value) {
            savedStateHandle[KEY_EDIT_SESSION_AUTHORIZED] = true
        }
        refreshSavedDailyReports()
    }

    // --- Preferences & Security ---

    fun completeOnboarding() = viewModelScope.launch {
        prefs.setOnboardingCompleted(true)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        prefs.setThemeMode(mode)
    }

    fun selectRoute(routeDay: RouteDay) = viewModelScope.launch {
        val todayActive = todayRouteState.value.activeRoute
        if (routeDay == todayActive && !todayRouteState.value.isHoliday) {
            prefs.setAutoRouteEnabled(true)
        } else {
            prefs.setAutoRouteEnabled(false)
            prefs.setSelectedRoute(routeDay)
        }
    }

    fun resetToAutoTodayRoute() = viewModelScope.launch {
        prefs.setAutoRouteEnabled(true)
        prefs.setSelectedRoute(todayRouteState.value.activeRoute)
    }

    fun setNearbyRadiusMeters(meters: Int) = viewModelScope.launch {
        prefs.setNearbyRadiusMeters(meters)
    }

    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.setNotificationsEnabled(enabled)
    }

    fun setDueReminderEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.setDueReminderEnabled(enabled)
    }

    fun setLowStockAlertEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.setLowStockAlertEnabled(enabled)
    }

    fun verifyAdminPassword(password: String): Boolean {
        val matched = adminSecurity.verifyPassword(password)
        if (matched) {
            savedStateHandle[KEY_EDIT_SESSION_AUTHORIZED] = true
        }
        return matched
    }

    fun lockAdmin() {
        savedStateHandle[KEY_EDIT_SESSION_AUTHORIZED] = false
        savedStateHandle[KEY_IMAGE_PICKER_IN_PROGRESS] = false
        adminSecurity.lock()
    }

    fun endProtectedEditSession() {
        lockAdmin()
    }

    fun touchAdminSession() {
        adminSecurity.recordActivity()
        if (!adminSecurity.isUnlocked.value) {
            savedStateHandle[KEY_EDIT_SESSION_AUTHORIZED] = false
        }
    }

    fun checkAdminSession(): Boolean {
        val valid = adminSecurity.checkSessionValid()
        savedStateHandle[KEY_EDIT_SESSION_AUTHORIZED] = valid
        return valid
    }

    fun beginExternalPickerSession() {
        savedStateHandle[KEY_IMAGE_PICKER_IN_PROGRESS] = true
        adminSecurity.beginExternalFlow()
    }

    fun endExternalPickerSession() {
        savedStateHandle[KEY_IMAGE_PICKER_IN_PROGRESS] = false
        adminSecurity.endExternalFlow()
        savedStateHandle[KEY_EDIT_SESSION_AUTHORIZED] = adminSecurity.isUnlocked.value
    }

    // --- GPS Location & Shop Visits ---

    fun refreshCurrentGpsLocation(context: Context, silent: Boolean = false) = viewModelScope.launch {
        if (!LocationHelper.hasLocationPermission(context)) {
            if (!silent) {
                _uiEvents.emit(UiEvent.ShowMessage("দোকান শনাক্ত করতে লোকেশন অনুমতি প্রয়োজন", isError = true))
            }
            return@launch
        }
        _isRefreshingGps.value = true
        val coords = LocationHelper.getCurrentLocation(context)
        _currentCoordinates.value = coords
        _isRefreshingGps.value = false
        if (coords == null && !silent) {
            _uiEvents.emit(UiEvent.ShowMessage("বর্তমান GPS অবস্থান পাওয়া যায়নি — GPS চালু করে আবার চেষ্টা করুন", isError = true))
        }
    }

    fun observeVisitsForShop(shopId: Long): Flow<List<ShopVisitEntity>> =
        repository.observeVisitsForShop(shopId)

    fun recordShopVisit(
        shop: ShopEntity,
        visitType: String = "GPS_CHECK_IN",
        note: String = ""
    ) = viewModelScope.launch {
        val coords = _currentCoordinates.value
        val distance = if (coords != null && shop.latitude != null && shop.longitude != null) {
            LocationHelper.haversineMeters(
                coords.latitude,
                coords.longitude,
                shop.latitude,
                shop.longitude
            )
        } else {
            null
        }
        repository.recordShopVisit(shop, coords, distance, visitType, note)
            .onSuccess {
                _uiEvents.emit(UiEvent.ShowMessage("${shop.name}-এ ভিজিট রেকর্ড সম্পন্ন হয়েছে"))
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "ভিজিট রেকর্ড করা যায়নি", isError = true))
            }
    }

    // --- Shop Operations ---

    fun observeShop(shopId: Long): Flow<ShopEntity?> = repository.observeShopById(shopId)
    fun observeShopOrders(shopId: Long): Flow<List<OrderWithDetails>> = repository.observeOrdersForShop(shopId)
    fun observeShopPayments(shopId: Long): Flow<List<PaymentEntity>> = repository.observePaymentsForShop(shopId)

    fun saveShop(shop: ShopEntity, onSuccess: (Long) -> Unit = {}) = viewModelScope.launch {
        repository.saveShop(shop)
            .onSuccess { id ->
                _uiEvents.emit(UiEvent.ShowMessage("দোকানের তথ্য সংরক্ষিত হয়েছে"))
                onSuccess(id)
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "দোকান সংরক্ষণ ব্যর্থ", isError = true))
            }
    }

    fun deleteShop(shop: ShopEntity, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        repository.deleteShop(shop)
            .onSuccess {
                _uiEvents.emit(UiEvent.ShowMessage("দোকান মুছে ফেলা হয়েছে"))
                onSuccess()
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "দোকান মুছা যায়নি", isError = true))
            }
    }

    fun updateShopRoute(shopId: Long, routeDay: RouteDay) = viewModelScope.launch {
        repository.updateShopRoute(shopId, routeDay.routeName)
        _uiEvents.emit(UiEvent.ShowMessage("দোকানের রুট ${routeDay.banglaName}-এ পরিবর্তন হয়েছে"))
    }

    // --- Product Operations (Admin Only) ---

    fun saveProduct(product: ProductEntity, onSuccess: (Long) -> Unit = {}) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("পণ্য যোগ বা এডিট করতে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.saveProduct(product)
            .onSuccess { id ->
                _uiEvents.emit(UiEvent.ShowMessage("পণ্যের তথ্য সংরক্ষিত হয়েছে"))
                onSuccess(id)
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "পণ্য সংরক্ষণ ব্যর্থ", isError = true))
            }
    }

    fun updateProductPrice(
        productId: Long,
        newPrice: Double,
        newDiscountPercent: Double,
        newPurchasePrice: Double? = null,
        revokeAfter: Boolean = false
    ) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("পণ্যের দাম পরিবর্তন করতে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        val existing = products.value.firstOrNull { it.id == productId }
        if (existing == null) {
            _uiEvents.emit(UiEvent.ShowMessage("পণ্যটি পাওয়া যায়নি", isError = true))
            return@launch
        }
        repository.saveProduct(
            existing.copy(
                price = newPrice,
                discountPercent = newDiscountPercent,
                purchasePrice = newPurchasePrice ?: existing.purchasePrice
            )
        ).onSuccess {
            if (revokeAfter) lockAdmin()
            _uiEvents.emit(UiEvent.ShowMessage("পণ্যের দাম আপডেট হয়েছে"))
        }.onFailure { e ->
            _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "দাম আপডেট ব্যর্থ", isError = true))
        }
    }

    fun toggleProductActive(product: ProductEntity) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("পণ্যের স্ট্যাটাস পরিবর্তনে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.saveProduct(product.copy(isActive = !product.isActive))
            .onSuccess {
                val msg = if (!product.isActive) "পণ্য সক্রিয় করা হয়েছে" else "পণ্য Inactive করা হয়েছে"
                _uiEvents.emit(UiEvent.ShowMessage(msg))
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "স্ট্যাটাস আপডেট ব্যর্থ", isError = true))
            }
    }

    fun deleteProduct(product: ProductEntity, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("পণ্য মুছতে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.deleteProduct(product)
            .onSuccess {
                _uiEvents.emit(UiEvent.ShowMessage("পণ্য মুছে ফেলা হয়েছে"))
                onSuccess()
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "পণ্য মুছা যায়নি", isError = true))
            }
    }

    fun adjustStock(
        productId: Long,
        delta: Int,
        reason: String = "MANUAL_ADJUSTMENT",
        note: String = "",
        revokeAfter: Boolean = false
    ) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("স্টক পরিবর্তন করতে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.adjustProductStock(productId, delta, reason, note.ifBlank { "স্টক আপডেট" })
            .onSuccess { newStock ->
                if (revokeAfter) lockAdmin()
                _uiEvents.emit(UiEvent.ShowMessage("স্টক আপডেট হয়েছে (বর্তমান: $newStock)"))
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "স্টক আপডেট ব্যর্থ", isError = true))
            }
    }

    // --- Admin Controls: Quotes, Route Overrides, SR Management ---

    fun saveQuote(quote: MotivationalQuoteEntity) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("উক্তি সম্পাদনা করতে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.saveQuote(quote)
            .onSuccess {
                _uiEvents.emit(UiEvent.ShowMessage("অনুপ্রেরণামূলক উক্তি সংরক্ষিত হয়েছে"))
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "উক্তি সংরক্ষণ ব্যর্থ", isError = true))
            }
    }

    fun deleteQuote(quote: MotivationalQuoteEntity) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("উক্তি মুছতে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.deleteQuote(quote)
            .onSuccess {
                _uiEvents.emit(UiEvent.ShowMessage("উক্তি মুছে ফেলা হয়েছে"))
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "উক্তি মুছা যায়নি", isError = true))
            }
    }

    fun setQuoteDisplayMode(mode: QuoteDisplayMode) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("সেটিংস পরিবর্তনে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.saveBusinessSettings(businessSettings.value.copy(quoteDisplayMode = mode))
        _uiEvents.emit(UiEvent.ShowMessage("মেমো উক্তি প্রদর্শনের ধরন (${mode.labelBn}) সেট করা হয়েছে"))
    }

    fun saveRouteOverride(
        dateEpochDay: Long,
        assignedRoute: RouteDay?,
        isHoliday: Boolean,
        note: String
    ) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("রুট শিডিউল পরিবর্তনে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.saveRouteScheduleOverride(
            dateEpochDay = dateEpochDay,
            assignedRouteName = assignedRoute?.routeName,
            isHoliday = isHoliday,
            note = note
        ).onSuccess {
            _uiEvents.emit(UiEvent.ShowMessage("তারিখভিত্তিক রুট শিডিউল আপডেট হয়েছে"))
        }.onFailure { e ->
            _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "রুট শিডিউল সংরক্ষণ ব্যর্থ", isError = true))
        }
    }

    fun clearRouteOverride(dateEpochDay: Long) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("রুট শিডিউল মুছতে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.clearRouteOverride(dateEpochDay)
        _uiEvents.emit(UiEvent.ShowMessage("বিশেষ রুট অ্যাসাইনমেন্ট বাতিল করা হয়েছে"))
    }

    fun saveSalesRep(rep: SalesRepEntity) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("টিম/SR তথ্য পরিবর্তনে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.saveSalesRep(rep)
            .onSuccess {
                _uiEvents.emit(UiEvent.ShowMessage("বিক্রয় প্রতিনিধি (SR) তথ্য সংরক্ষিত হয়েছে"))
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "SR সংরক্ষণ ব্যর্থ", isError = true))
            }
    }

    fun setActiveSalesRep(rep: SalesRepEntity) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("সক্রিয় SR পরিবর্তনে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.setActiveSalesRep(rep)
        _uiEvents.emit(UiEvent.ShowMessage("${rep.name}-কে বর্তমান সক্রিয় SR হিসেবে সেট করা হয়েছে"))
    }

    fun deleteSalesRep(rep: SalesRepEntity) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("SR মুছতে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.deleteSalesRep(rep)
            .onSuccess {
                _uiEvents.emit(UiEvent.ShowMessage("বিক্রয় প্রতিনিধি মুছে ফেলা হয়েছে"))
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "SR মুছা যায়নি", isError = true))
            }
    }

    fun updateDailyTarget(target: Double) = viewModelScope.launch {
        if (!checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("টার্গেট পরিবর্তনে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
            return@launch
        }
        adminSecurity.recordActivity()
        repository.updateDailyTarget(target)
        _uiEvents.emit(UiEvent.ShowMessage("দৈনিক সেলস টার্গেট আপডেট হয়েছে"))
    }

    // --- Image Helpers (Permanent Internal Storage + Crop/Rotate/Resize) ---

    suspend fun loadEditableBitmap(uri: Uri): Bitmap? = imageStorage.loadEditableBitmap(uri)

    suspend fun loadEditableBitmapFromFile(file: File): Bitmap? = imageStorage.loadEditableBitmapFromFile(file)

    suspend fun saveEditedImage(
        bitmap: Bitmap,
        isProduct: Boolean,
        cropSquare: Boolean,
        zoom: Float,
        offsetFractionX: Float,
        offsetFractionY: Float,
        rotationDegrees: Int,
        maxOutputDim: Int,
        oldPath: String?
    ): String? = imageStorage.saveEditedBitmap(
        sourceBitmap = bitmap,
        isProduct = isProduct,
        cropSquare = cropSquare,
        zoom = zoom,
        offsetFractionX = offsetFractionX,
        offsetFractionY = offsetFractionY,
        rotationDegrees = rotationDegrees,
        maxOutputDim = maxOutputDim,
        oldImagePath = oldPath
    )

    suspend fun compressPickedImage(uri: Uri, isProduct: Boolean, oldPath: String?): String? {
        return if (isProduct) {
            imageStorage.saveCompressedProductImage(uri, oldPath)
        } else {
            imageStorage.saveCompressedShopImage(uri, oldPath)
        }
    }

    suspend fun compressCameraFile(file: File, isProduct: Boolean, oldPath: String?): String? {
        return imageStorage.saveCompressedCameraFile(file, isProduct, oldPath)
    }

    fun deleteImageFile(path: String?) {
        imageStorage.deleteImageFile(path)
    }

    // --- Order Operations ---

    fun observeOrder(orderId: Long): Flow<OrderWithDetails?> = repository.observeOrderById(orderId)
    fun observeOrderAuditLogs(orderId: Long): Flow<List<AuditLogEntity>> = repository.observeOrderAuditLogs(orderId)

    suspend fun loadSmartOrderContext(shopId: Long): SmartShopOrderContext {
        return repository.getSmartContextForShop(shopId)
    }

    fun createOrder(
        shopId: Long,
        lines: List<OrderDraftLine>,
        extraDiscountAmount: Double,
        paidAmount: Double,
        note: String,
        onSuccess: (OrderWithDetails) -> Unit
    ) = viewModelScope.launch {
        _isBusy.value = true
        repository.createOrder(
            shopId = shopId,
            lines = lines,
            extraDiscountAmount = extraDiscountAmount,
            paidAmount = paidAmount,
            note = note,
            currentCoords = _currentCoordinates.value
        )
            .onSuccess { created ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.ShowMessage("অর্ডার ${created.order.orderNumber} সফলভাবে সংরক্ষিত হয়েছে"))
                onSuccess(created)
            }
            .onFailure { e ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "অর্ডার সংরক্ষণ ব্যর্থ", isError = true))
            }
    }

    fun updateOrder(
        orderId: Long,
        newLines: List<OrderDraftLine>,
        newDiscountAmount: Double,
        newPaidAmount: Double,
        newNote: String,
        onSuccess: (OrderWithDetails) -> Unit
    ) = viewModelScope.launch {
        val repCanEdit = activeSalesRep.value?.canEditOrders ?: true
        if (!repCanEdit && !checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("বর্তমান SR-এর অর্ডার এডিট করার অনুমতি নেই — অ্যাডমিন আনলক করুন", isError = true))
            return@launch
        }
        _isBusy.value = true
        repository.updateOrder(orderId, newLines, newDiscountAmount, newPaidAmount, newNote)
            .onSuccess { updated ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.ShowMessage("অর্ডার ${updated.order.orderNumber} আপডেট হয়েছে"))
                onSuccess(updated)
            }
            .onFailure { e ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "অর্ডার আপডেট ব্যর্থ", isError = true))
            }
    }

    // --- Due Collection ---

    fun collectDue(
        shopId: Long,
        amount: Double,
        dateMillis: Long,
        note: String,
        onSuccess: () -> Unit
    ) = viewModelScope.launch {
        repository.collectDue(shopId, amount, dateMillis, note)
            .onSuccess {
                _uiEvents.emit(UiEvent.ShowMessage("বাকি আদায় সফলভাবে সংরক্ষিত হয়েছে"))
                onSuccess()
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "বাকি আদায় ব্যর্থ", isError = true))
            }
    }

    // --- PDF Generation, Archive & Sharing ---

    fun refreshSavedDailyReports() {
        _savedDailyReports.value = pdfGenerator.listSavedDailyReports()
    }

    fun generateOrderPdf(orderDetails: OrderWithDetails) = viewModelScope.launch {
        _isBusy.value = true
        val fallbackQuote = quotes.value.firstOrNull { it.isActive }?.text
            ?: "সততা ও পরিশ্রমই ব্যবসার মূল শক্তি।"
        pdfGenerator.generateOrderMemoPdf(orderDetails, businessSettings.value, fallbackQuote)
            .onSuccess { res ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.PdfReady(res))
            }
            .onFailure { e ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.ShowMessage("PDF তৈরি ব্যর্থ: ${e.message}", isError = true))
            }
    }

    fun generateDailyReportPdf(report: DailyReport) = viewModelScope.launch {
        val repCanExport = activeSalesRep.value?.canExportReports ?: true
        if (!repCanExport && !checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("রিপোর্ট PDF এক্সপোর্ট করতে অ্যাডমিন অনুমতি প্রয়োজন", isError = true))
            return@launch
        }
        _isBusy.value = true
        val quote = quotes.value.firstOrNull { it.isActive }?.text
        pdfGenerator.generateDailyReportPdf(report, businessSettings.value, quote)
            .onSuccess { res ->
                _isBusy.value = false
                refreshSavedDailyReports()
                _uiEvents.emit(UiEvent.PdfReady(res))
            }
            .onFailure { e ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.ShowMessage("রিপোর্ট PDF ব্যর্থ: ${e.message}", isError = true))
            }
    }

    fun generatePeriodReportPdf(report: PeriodSalesReport, dimension: String) = viewModelScope.launch {
        val repCanExport = activeSalesRep.value?.canExportReports ?: true
        if (!repCanExport && !checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("রিপোর্ট PDF এক্সপোর্ট করতে অ্যাডমিন অনুমতি প্রয়োজন", isError = true))
            return@launch
        }
        _isBusy.value = true
        pdfGenerator.generatePeriodReportPdf(report, businessSettings.value, dimension)
            .onSuccess { res ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.PdfReady(res))
            }
            .onFailure { e ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.ShowMessage("রিপোর্ট PDF ব্যর্থ: ${e.message}", isError = true))
            }
    }

    fun generateRouteReportPdf(report: RouteReport) = viewModelScope.launch {
        val repCanExport = activeSalesRep.value?.canExportReports ?: true
        if (!repCanExport && !checkAdminSession()) {
            _uiEvents.emit(UiEvent.ShowMessage("রুট PDF এক্সপোর্ট করতে অ্যাডমিন অনুমতি প্রয়োজন", isError = true))
            return@launch
        }
        _isBusy.value = true
        pdfGenerator.generateRouteReportPdf(report, businessSettings.value)
            .onSuccess { res ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.PdfReady(res))
            }
            .onFailure { e ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.ShowMessage("রুট PDF ব্যর্থ: ${e.message}", isError = true))
            }
    }

    fun openSavedDailyReport(filePath: String) {
        val uri = pdfGenerator.getUriForSavedFile(filePath)
        if (uri != null) {
            pdfGenerator.openPdf(uri)
        } else {
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowMessage("ফাইলটি পাওয়া যায়নি", isError = true))
            }
        }
    }

    fun shareSavedDailyReport(filePath: String) {
        val uri = pdfGenerator.getUriForSavedFile(filePath)
        if (uri != null) {
            pdfGenerator.sharePdf(uri, "দৈনিক রিপোর্ট শেয়ার করুন")
        } else {
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowMessage("ফাইলটি পাওয়া যায়নি", isError = true))
            }
        }
    }

    fun reExportSavedDailyReportToDownloads(filePath: String) = viewModelScope.launch {
        pdfGenerator.exportSavedReportToDownloads(filePath)
            .onSuccess { res ->
                _uiEvents.emit(UiEvent.PdfReady(res))
            }
            .onFailure { e ->
                _uiEvents.emit(UiEvent.ShowMessage("ডাউনলোড ব্যর্থ: ${e.message}", isError = true))
            }
    }

    fun sharePdf(uri: Uri) {
        adminSecurity.beginExternalFlow()
        pdfGenerator.sharePdf(uri)
    }

    fun openPdf(uri: Uri) {
        adminSecurity.beginExternalFlow()
        pdfGenerator.openPdf(uri)
    }

    // --- Reports & Search ---

    fun getDailyReport(epochDay: Long): DailyReport {
        val todayRoute = todayRouteState.value.activeRoute
        val routeLabel = "${todayRoute.banglaName} (${todayRoute.routeNumber})"
        return repository.computeDailyReport(
            epochDay = epochDay,
            shops = shops.value,
            orders = orders.value,
            payments = payments.value,
            visits = shopVisits.value,
            settings = businessSettings.value,
            routeLabel = routeLabel
        )
    }

    fun getPeriodReport(
        title: String,
        startEpochDay: Long,
        endEpochDay: Long,
        routeFilter: RouteDay? = null,
        srNameFilter: String? = null
    ): PeriodSalesReport {
        return repository.computePeriodReport(
            title = title,
            startEpochDay = startEpochDay,
            endEpochDay = endEpochDay,
            shops = shops.value,
            orders = orders.value,
            payments = payments.value,
            visits = shopVisits.value,
            routeFilter = routeFilter,
            srNameFilter = srNameFilter
        )
    }

    fun getRouteReport(routeDay: RouteDay): RouteReport {
        return repository.computeRouteReport(routeDay, shops.value, orders.value, payments.value)
    }

    fun getMonthlyReport(year: Int, monthZeroBased: Int): MonthlyReport {
        return repository.computeMonthlyReport(year, monthZeroBased, orders.value, payments.value)
    }

    fun searchGlobal(query: String): GlobalSearchResult {
        return repository.globalSearch(query, shops.value, products.value, orders.value)
    }

    // --- Backup, Restore, Settings & Demo Data ---

    fun exportBackup(targetUri: Uri) = viewModelScope.launch {
        _isBusy.value = true
        backupManager.exportBackupToUri(targetUri)
            .onSuccess { msg ->
                prefs.setLastBackupAt(System.currentTimeMillis())
                _isBusy.value = false
                _uiEvents.emit(UiEvent.ShowMessage(msg))
            }
            .onFailure { e ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.ShowMessage("ব্যাকআপ ব্যর্থ: ${e.message}", isError = true))
            }
    }

    fun restoreBackup(sourceUri: Uri) = viewModelScope.launch {
        _isBusy.value = true
        backupManager.restoreBackupFromUri(sourceUri)
            .onSuccess { msg ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.ShowMessage(msg))
            }
            .onFailure { e ->
                _isBusy.value = false
                _uiEvents.emit(UiEvent.ShowMessage("রিস্টোর ব্যর্থ: ${e.message}", isError = true))
            }
    }

    fun saveBusinessSettings(settings: BusinessSettings) = viewModelScope.launch {
        repository.saveBusinessSettings(settings)
        _uiEvents.emit(UiEvent.ShowMessage("ব্যবসায়িক সেটিংস সংরক্ষিত হয়েছে"))
    }

    fun clearDemoData() = viewModelScope.launch {
        repository.clearDemoData()
        _uiEvents.emit(UiEvent.ShowMessage("সব ডেমো ডাটা মুছে ফেলা হয়েছে"))
    }

    fun restoreDemoData() = viewModelScope.launch {
        repository.seedDemoDataIfEmpty()
        _uiEvents.emit(UiEvent.ShowMessage("নমুনা ডাটা যোগ করা হয়েছে (যদি ডাটাবেস খালি থাকে)"))
    }

    fun triggerLocalSummaryNotification(context: Context) {
        val summary = dashboardSummary.value
        val lowCount = lowStockProducts.value.size
        NotificationHelper.showLocalNotification(
            context = context,
            notificationId = 2001,
            channelId = NotificationHelper.CHANNEL_SUMMARY,
            title = "সদয় দৈনিক আপডেট",
            message = "আজকের বিক্রি ${FormatUtils.formatMoney(summary.todaySales)}, মোট বাকি ${FormatUtils.formatMoney(summary.totalDue)}, কম স্টক পণ্য $lowCount টি।"
        )
        viewModelScope.launch {
            _uiEvents.emit(UiEvent.ShowMessage("অফলাইন নোটিফিকেশন পাঠানো হয়েছে"))
        }
    }

    fun emitMessage(message: String, isError: Boolean = false) = viewModelScope.launch {
        _uiEvents.emit(UiEvent.ShowMessage(message, isError))
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            return SodoyViewModel(
                repository = container.repository,
                prefs = container.userPreferences,
                imageStorage = container.imageStorageManager,
                pdfGenerator = container.pdfGenerator,
                backupManager = container.backupManager,
                adminSecurity = container.adminSecurityManager,
                savedStateHandle = extras.createSavedStateHandle()
            ) as T
        }

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SodoyViewModel(
                repository = container.repository,
                prefs = container.userPreferences,
                imageStorage = container.imageStorageManager,
                pdfGenerator = container.pdfGenerator,
                backupManager = container.backupManager,
                adminSecurity = container.adminSecurityManager
            ) as T
        }
    }
}
