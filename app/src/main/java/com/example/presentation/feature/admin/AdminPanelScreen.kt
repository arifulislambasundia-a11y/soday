package com.example.presentation.feature.admin

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.ShopEntity
import com.example.domain.model.BusinessSettings
import com.example.presentation.SodoyViewModel
import com.example.ui.components.SodoyCard
import com.example.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    isUnlocked: Boolean,
    products: List<ProductEntity>,
    shops: List<ShopEntity>,
    businessSettings: BusinessSettings,
    viewModel: SodoyViewModel,
    onBack: () -> Unit,
    onAddProduct: () -> Unit,
    onEditProduct: (Long) -> Unit,
    onAddShop: () -> Unit,
    onEditShop: (Long) -> Unit,
    onOpenDailyReport: () -> Unit,
    onOpenRouteReport: () -> Unit,
    onOpenAdvancedReports: () -> Unit = {}
) {
    fun exitPanel() {
        viewModel.endProtectedEditSession()
        onBack()
    }

    LaunchedEffect(Unit) {
        viewModel.checkAdminSession()
    }

    BackHandler { exitPanel() }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        viewModel.endExternalPickerSession()
        if (uri != null) {
            viewModel.touchAdminSession()
            viewModel.exportBackup(uri)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.endExternalPickerSession()
        if (uri != null) {
            viewModel.touchAdminSession()
            pendingRestoreUri = uri
        }
    }

    if (!isUnlocked) {
        AdminPasswordLockGate(
            onVerify = { input -> viewModel.verifyAdminPassword(input) },
            onBack = onBack
        )
        return
    }

    val todayRouteState by viewModel.todayRouteState.collectAsStateWithLifecycle()
    val routeOverrides by viewModel.routeOverrides.collectAsStateWithLifecycle()
    val salesReps by viewModel.salesReps.collectAsStateWithLifecycle()
    val quotes by viewModel.quotes.collectAsStateWithLifecycle()

    val tabs = listOf(
        "পণ্য",
        "দোকান ও রুট",
        "টিম ও টার্গেট",
        "উক্তি",
        "রিপোর্ট",
        "ব্যাকআপ"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("অ্যাডমিন প্যানেল") },
                navigationIcon = {
                    IconButton(onClick = { exitPanel() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            viewModel.lockAdmin()
                            onBack()
                        },
                        modifier = Modifier.testTag("admin_lock_button")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("লক", modifier = Modifier.padding(start = 4.dp))
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 12.dp
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = {
                                viewModel.touchAdminSession()
                                selectedTab = index
                            },
                            text = { Text(title, maxLines = 1) },
                            modifier = Modifier.testTag("admin_tab_$index")
                        )
                    }
                }

                when (selectedTab) {
                    0 -> AdminProductsTab(
                        products = products,
                        currency = businessSettings.currencySymbol,
                        onAdd = {
                            viewModel.touchAdminSession()
                            onAddProduct()
                        },
                        onEdit = {
                            viewModel.touchAdminSession()
                            onEditProduct(it)
                        },
                        onQuickUpdatePrice = { prodId, newPrice, newDiscount, newPurchase ->
                            viewModel.touchAdminSession()
                            viewModel.updateProductPrice(prodId, newPrice, newDiscount, newPurchase)
                        },
                        onToggleActive = {
                            viewModel.touchAdminSession()
                            viewModel.toggleProductActive(it)
                        },
                        onDelete = {
                            viewModel.touchAdminSession()
                            viewModel.deleteProduct(it)
                        }
                    )
                    1 -> AdminShopsRoutesTab(
                        shops = shops,
                        todayRouteState = todayRouteState,
                        routeOverrides = routeOverrides,
                        onSaveRouteOverride = { epochDay, assignedRoute, isHoliday, note ->
                            viewModel.touchAdminSession()
                            viewModel.saveRouteOverride(epochDay, assignedRoute, isHoliday, note)
                        },
                        onClearRouteOverride = { epochDay ->
                            viewModel.touchAdminSession()
                            viewModel.clearRouteOverride(epochDay)
                        },
                        onAddShop = {
                            viewModel.touchAdminSession()
                            onAddShop()
                        },
                        onEditShop = {
                            viewModel.touchAdminSession()
                            onEditShop(it)
                        },
                        onChangeRoute = { shopId, day ->
                            viewModel.touchAdminSession()
                            viewModel.updateShopRoute(shopId, day)
                        },
                        onDeleteShop = {
                            viewModel.touchAdminSession()
                            viewModel.deleteShop(it)
                        }
                    )
                    2 -> AdminTeamTargetTab(
                        salesReps = salesReps,
                        businessSettings = businessSettings,
                        currency = businessSettings.currencySymbol,
                        onUpdateDailyTarget = { target ->
                            viewModel.touchAdminSession()
                            viewModel.updateDailyTarget(target)
                        },
                        onSaveSalesRep = { rep ->
                            viewModel.touchAdminSession()
                            viewModel.saveSalesRep(rep)
                        },
                        onSetActiveSalesRep = { rep ->
                            viewModel.touchAdminSession()
                            viewModel.setActiveSalesRep(rep)
                        },
                        onDeleteSalesRep = { rep ->
                            viewModel.touchAdminSession()
                            viewModel.deleteSalesRep(rep)
                        }
                    )
                    3 -> AdminQuotesTab(
                        quotes = quotes,
                        quoteDisplayMode = businessSettings.quoteDisplayMode,
                        onSetDisplayMode = { mode ->
                            viewModel.touchAdminSession()
                            viewModel.setQuoteDisplayMode(mode)
                        },
                        onSaveQuote = { q ->
                            viewModel.touchAdminSession()
                            viewModel.saveQuote(q)
                        },
                        onDeleteQuote = { q ->
                            viewModel.touchAdminSession()
                            viewModel.deleteQuote(q)
                        }
                    )
                    4 -> AdminReportsTab(
                        currency = businessSettings.currencySymbol,
                        viewModel = viewModel,
                        onOpenDailyReport = {
                            viewModel.touchAdminSession()
                            onOpenDailyReport()
                        },
                        onOpenRouteReport = {
                            viewModel.touchAdminSession()
                            onOpenRouteReport()
                        },
                        onOpenAdvancedReports = {
                            viewModel.touchAdminSession()
                            onOpenAdvancedReports()
                        }
                    )
                    5 -> AdminBackupSettingsTab(
                        settings = businessSettings,
                        onExportBackup = {
                            viewModel.beginExternalPickerSession()
                            viewModel.touchAdminSession()
                            runCatching {
                                exportBackupLauncher.launch("Sodoy_Backup_${FormatUtils.formatFileDate()}.zip")
                            }.onFailure { viewModel.endExternalPickerSession() }
                        },
                        onRestoreBackup = {
                            viewModel.beginExternalPickerSession()
                            viewModel.touchAdminSession()
                            runCatching {
                                restoreBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                            }.onFailure { viewModel.endExternalPickerSession() }
                        },
                        onSaveSettings = { updated ->
                            viewModel.touchAdminSession()
                            viewModel.saveBusinessSettings(updated)
                        }
                    )
                }
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("ব্যাকআপ রিস্টোর করবেন?") },
            text = { Text("রিস্টোর করলে বর্তমান ডাটাবেস প্রতিস্থাপিত হয়ে ব্যাকআপ ফাইলের সব দোকান, পণ্য, ছবি, অর্ডার, উক্তি ও টিম লোড হবে।") },
            confirmButton = {
                Button(onClick = {
                    pendingRestoreUri = null
                    viewModel.restoreBackup(uri)
                }) { Text("হ্যাঁ, রিস্টোর করুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) { Text("বাতিল") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminPasswordLockGate(
    onVerify: (String) -> Boolean,
    onBack: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("অ্যাডমিন লক") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            SodoyCard(
                modifier = Modifier.widthIn(max = 420.dp),
                contentPadding = PaddingValues(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "অ্যাডমিন পাসওয়ার্ড দিন",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "অ্যাডমিন প্যানেল খুলতে অনুমোদিত পাসওয়ার্ড প্রবেশ করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMsg = null
                        },
                        label = { Text("পাসওয়ার্ড") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "পাসওয়ার্ড দেখুন/লুকান"
                                )
                            }
                        },
                        isError = errorMsg != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_password_input")
                    )
                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(
                        onClick = {
                            if (!onVerify(password)) {
                                errorMsg = "পাসওয়ার্ড সঠিক নয়। আবার চেষ্টা করুন।"
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_unlock_button")
                    ) {
                        Text("আনলক করুন")
                    }
                }
            }
        }
    }
}
