package com.example.presentation.feature.admin

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.ShopEntity
import com.example.domain.model.BusinessSettings
import com.example.domain.model.RouteDay
import com.example.presentation.SodoyViewModel
import com.example.ui.components.SodoyCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DueRed
import com.example.ui.theme.SuccessGreen
import com.example.utils.FormatUtils
import java.util.Calendar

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
    onOpenRouteReport: () -> Unit
) {
    LaunchedEffect(Unit) {
        viewModel.adminSecurity.checkSessionValid()
    }

    BackHandler { onBack() }

    if (!isUnlocked) {
        AdminPasswordLockGate(
            onVerify = { input -> viewModel.verifyAdminPassword(input) },
            onBack = onBack
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.touchAdminSession()
            viewModel.exportBackup(uri)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.touchAdminSession()
            pendingRestoreUri = uri
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("অ্যাডমিন প্যানেল") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = {
                            viewModel.touchAdminSession()
                            selectedTab = 0
                        },
                        text = { Text("পণ্য") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = {
                            viewModel.touchAdminSession()
                            selectedTab = 1
                        },
                        text = { Text("দোকান ও রুট") }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = {
                            viewModel.touchAdminSession()
                            selectedTab = 2
                        },
                        text = { Text("রিপোর্ট") }
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = {
                            viewModel.touchAdminSession()
                            selectedTab = 3
                        },
                        text = { Text("ব্যাকআপ") }
                    )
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
                        onDelete = {
                            viewModel.touchAdminSession()
                            viewModel.deleteProduct(it)
                        }
                    )
                    1 -> AdminShopsRoutesTab(
                        shops = shops,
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
                    2 -> AdminReportsTab(
                        currency = businessSettings.currencySymbol,
                        viewModel = viewModel,
                        onOpenDailyReport = {
                            viewModel.touchAdminSession()
                            onOpenDailyReport()
                        },
                        onOpenRouteReport = {
                            viewModel.touchAdminSession()
                            onOpenRouteReport()
                        }
                    )
                    3 -> AdminBackupSettingsTab(
                        settings = businessSettings,
                        onExportBackup = {
                            viewModel.touchAdminSession()
                            exportBackupLauncher.launch("Sodoy_Backup_${FormatUtils.formatFileDate()}.zip")
                        },
                        onRestoreBackup = {
                            viewModel.touchAdminSession()
                            restoreBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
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
            text = { Text("রিস্টোর করলে বর্তমান ডাটাবেস প্রতিস্থাপিত হয়ে ব্যাকআপ ফাইলের সব দোকান, পণ্য, ছবি, অর্ডার ও পেমেন্ট লোড হবে।") },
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

@Composable
private fun AdminProductsTab(
    products: List<ProductEntity>,
    currency: String,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (ProductEntity) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("নতুন পণ্য যোগ করুন", modifier = Modifier.padding(start = 8.dp))
            }
        }
        items(products, key = { it.id }) { prod ->
            SodoyCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prod.name, fontWeight = FontWeight.Bold)
                        Text(
                            "SKU: ${prod.sku} • দাম: ${FormatUtils.formatMoney(prod.price, currency)} • স্টক: ${prod.stock}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row {
                        IconButton(onClick = { onEdit(prod.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "এডিট")
                        }
                        IconButton(onClick = { onDelete(prod) }) {
                            Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminShopsRoutesTab(
    shops: List<ShopEntity>,
    onAddShop: () -> Unit,
    onEditShop: (Long) -> Unit,
    onChangeRoute: (Long, RouteDay) -> Unit,
    onDeleteShop: (ShopEntity) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SodoyCard {
                Text("নির্ধারিত ৬টি রুট (Predefined Routes)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = RouteDay.ALL_ROUTES.joinToString(" • ") { "${it.banglaName} (${it.routeName})" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Button(onClick = onAddShop, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("নতুন দোকান যোগ করুন", modifier = Modifier.padding(start = 8.dp))
            }
        }
        items(shops, key = { it.id }) { shop ->
            var menuOpen by remember { mutableStateOf(false) }
            SodoyCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(shop.name, fontWeight = FontWeight.Bold)
                        Text("${shop.ownerName} • ${shop.phone}", style = MaterialTheme.typography.bodySmall)
                        Box {
                            TextButton(onClick = { menuOpen = true }, contentPadding = PaddingValues(0.dp)) {
                                StatusBadge(
                                    text = "রুট: ${RouteDay.fromName(shop.routeName).banglaName} ▾",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                RouteDay.ALL_ROUTES.forEach { day ->
                                    DropdownMenuItem(
                                        text = { Text("${day.banglaName} (${day.routeName})") },
                                        onClick = {
                                            menuOpen = false
                                            onChangeRoute(shop.id, day)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Row {
                        IconButton(onClick = { onEditShop(shop.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "এডিট")
                        }
                        IconButton(onClick = { onDeleteShop(shop) }) {
                            Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminReportsTab(
    currency: String,
    viewModel: SodoyViewModel,
    onOpenDailyReport: () -> Unit,
    onOpenRouteReport: () -> Unit
) {
    val cal = remember { Calendar.getInstance() }
    var year by remember { mutableIntStateOf(cal.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(cal.get(Calendar.MONTH)) }

    val monthly = remember(year, month, viewModel.orders.value, viewModel.payments.value) {
        viewModel.getMonthlyReport(year, month)
    }
    val summary = viewModel.dashboardSummary.value

    val monthNamesBn = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SodoyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        if (month == 0) {
                            month = 11; year -= 1
                        } else month -= 1
                    }) { Text("◀ আগে") }
                    Text(
                        text = "${monthNamesBn[month]} $year",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = {
                        if (month == 11) {
                            month = 0; year += 1
                        } else month += 1
                    }) { Text("পরে ▶") }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("মাসিক অর্ডার: ${monthly.totalOrders} টি", style = MaterialTheme.typography.bodyLarge)
                Text("মাসিক মোট বিক্রি: ${FormatUtils.formatMoney(monthly.totalSales, currency)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("মাসিক আদায়: ${FormatUtils.formatMoney(monthly.totalCollection, currency)}", color = SuccessGreen)
                Text("মাসিক বাকি: ${FormatUtils.formatMoney(monthly.totalDue, currency)}", color = DueRed)
                Text("সর্বমোট বকেয়া (সব সময়): ${FormatUtils.formatMoney(summary.totalDue, currency)}", fontWeight = FontWeight.Bold)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onOpenDailyReport, modifier = Modifier.weight(1f)) {
                    Text("দৈনিক রিপোর্ট")
                }
                OutlinedButton(onClick = onOpenRouteReport, modifier = Modifier.weight(1f)) {
                    Text("রুট রিপোর্ট")
                }
            }
        }
    }
}

@Composable
private fun AdminBackupSettingsTab(
    settings: BusinessSettings,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onSaveSettings: (BusinessSettings) -> Unit
) {
    var companyName by remember(settings) { mutableStateOf(settings.companyName) }
    var invoiceFooter by remember(settings) { mutableStateOf(settings.invoiceFooter) }
    var defaultDiscount by remember(settings) { mutableStateOf(settings.defaultDiscountPercent.toString()) }
    var currencySymbol by remember(settings) { mutableStateOf(settings.currencySymbol) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SodoyCard {
                Text("সম্পূর্ণ ডাটা ও ছবি ব্যাকআপ / রিস্টোর", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "সব দোকান, পণ্য, অর্ডার, পেমেন্ট, রুট, সেটিংস ও লোকাল ছবি একটি .zip ব্যাকআপ ফাইলে সংরক্ষণ বা রিস্টোর করুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onExportBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_backup_button")
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Backup Data", modifier = Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(
                        onClick = onRestoreBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("restore_backup_button")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Restore Data", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }

        item {
            SodoyCard {
                Text("ব্যবসায়িক ও মেমো সেটিংস", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = { Text("প্রতিষ্ঠান / অ্যাপ নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = invoiceFooter,
                    onValueChange = { invoiceFooter = it },
                    label = { Text("ইনভয়েস ফুটার মেসেজ") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = defaultDiscount,
                        onValueChange = { defaultDiscount = it },
                        label = { Text("ডিফল্ট ছাড় (%)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = currencySymbol,
                        onValueChange = { currencySymbol = it },
                        label = { Text("কারেন্সি চিহ্ন") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveSettings(
                            BusinessSettings(
                                companyName = companyName.ifBlank { "সদয়" },
                                invoiceFooter = invoiceFooter,
                                defaultDiscountPercent = defaultDiscount.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0,
                                currencySymbol = currencySymbol.ifBlank { "৳" }
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("সেটিংস সংরক্ষণ করুন")
                }
            }
        }
    }
}
