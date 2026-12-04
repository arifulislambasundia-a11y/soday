package com.example.presentation

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.OrderWithDetails
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.PaymentWithShop
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RouteEntity
import com.example.data.local.entity.ShopEntity
import com.example.data.local.entity.StockMovementWithProduct
import com.example.data.repository.OrderDraftLine
import com.example.data.repository.SodoyRepository
import com.example.di.AppContainer
import com.example.domain.model.BusinessSettings
import com.example.domain.model.DailyReport
import com.example.domain.model.DashboardSummary
import com.example.domain.model.GlobalSearchResult
import com.example.domain.model.MonthlyReport
import com.example.domain.model.RouteDay
import com.example.domain.model.RouteReport
import com.example.domain.model.ShopStats
import com.example.domain.model.SmartShopOrderContext
import com.example.domain.model.ThemeMode
import com.example.utils.AdminSecurityManager
import com.example.utils.BackupManager
import com.example.utils.FormatUtils
import com.example.utils.GeneratedPdfResult
import com.example.utils.ImageStorageManager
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
    val adminSecurity: AdminSecurityManager
) : ViewModel() {

    private val _uiEvents = MutableSharedFlow<UiEvent>()
    val uiEvents = _uiEvents.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val onboardingCompleted: StateFlow<Boolean?> = prefs.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedRoute: StateFlow<RouteDay> = prefs.selectedRoute
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RouteDay.todayDefault())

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

    val businessSettings: StateFlow<BusinessSettings> = repository.businessSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessSettings())

    val adminUnlocked: StateFlow<Boolean> = adminSecurity.isUnlocked

    val shopStatsMap: StateFlow<Map<Long, ShopStats>> = combine(shops, orders, payments) { s, o, p ->
        repository.computeShopStatsMap(s, o, p)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val dashboardSummary: StateFlow<DashboardSummary> = combine(
        shops, products, orders, payments, selectedRoute
    ) { s, pr, o, pa, route ->
        repository.computeDashboardSummary(s, pr, o, pa, route)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    // --- Preferences & Security ---

    fun completeOnboarding() = viewModelScope.launch {
        prefs.setOnboardingCompleted(true)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        prefs.setThemeMode(mode)
    }

    fun selectRoute(routeDay: RouteDay) = viewModelScope.launch {
        prefs.setSelectedRoute(routeDay)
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
        return adminSecurity.verifyPassword(password)
    }

    fun lockAdmin() {
        adminSecurity.lock()
    }

    fun touchAdminSession() {
        adminSecurity.recordActivity()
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
        if (!adminSecurity.checkSessionValid()) {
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
        newDiscountPercent: Double
    ) = viewModelScope.launch {
        if (!adminSecurity.checkSessionValid()) {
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
                discountPercent = newDiscountPercent
            )
        ).onSuccess {
            _uiEvents.emit(UiEvent.ShowMessage("পণ্যের দাম আপডেট হয়েছে"))
        }.onFailure { e ->
            _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "দাম আপডেট ব্যর্থ", isError = true))
        }
    }

    fun deleteProduct(product: ProductEntity, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        if (!adminSecurity.checkSessionValid()) {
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

    fun adjustStock(productId: Long, delta: Int, reason: String = "MANUAL_ADJUSTMENT", note: String = "") =
        viewModelScope.launch {
            if (!adminSecurity.checkSessionValid()) {
                _uiEvents.emit(UiEvent.ShowMessage("স্টক পরিবর্তন করতে অ্যাডমিন পাসওয়ার্ড প্রয়োজন", isError = true))
                return@launch
            }
            adminSecurity.recordActivity()
            repository.adjustProductStock(productId, delta, reason, note.ifBlank { "স্টক আপডেট" })
                .onSuccess { newStock ->
                    _uiEvents.emit(UiEvent.ShowMessage("স্টক আপডেট হয়েছে (বর্তমান: $newStock)"))
                }
                .onFailure { e ->
                    _uiEvents.emit(UiEvent.ShowMessage(e.message ?: "স্টক আপডেট ব্যর্থ", isError = true))
                }
        }

    // --- Image Helpers ---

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
        repository.createOrder(shopId, lines, extraDiscountAmount, paidAmount, note)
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

    // --- PDF Generation & Sharing ---

    fun generateOrderPdf(orderDetails: OrderWithDetails) = viewModelScope.launch {
        _isBusy.value = true
        pdfGenerator.generateOrderMemoPdf(orderDetails, businessSettings.value)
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
        _isBusy.value = true
        pdfGenerator.generateDailyReportPdf(report, businessSettings.value)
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

    fun sharePdf(uri: Uri) = pdfGenerator.sharePdf(uri)
    fun openPdf(uri: Uri) = pdfGenerator.openPdf(uri)

    // --- Reports & Search ---

    fun getDailyReport(epochDay: Long): DailyReport {
        return repository.computeDailyReport(epochDay, shops.value, orders.value, payments.value)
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
