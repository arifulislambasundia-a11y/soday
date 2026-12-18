package com.example.presentation.feature.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.MotivationalQuoteEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RouteScheduleOverrideEntity
import com.example.data.local.entity.SalesRepEntity
import com.example.data.local.entity.ShopEntity
import com.example.domain.model.BusinessSettings
import com.example.domain.model.QuoteDisplayMode
import com.example.domain.model.RouteDay
import com.example.domain.model.TodayRouteState
import com.example.presentation.SodoyViewModel
import com.example.ui.components.SodoyCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.utils.FormatUtils
import java.util.Calendar
import java.util.Locale

@Composable
fun AdminProductsTab(
    products: List<ProductEntity>,
    currency: String,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onQuickUpdatePrice: (productId: Long, newPrice: Double, newDiscount: Double, newPurchasePrice: Double?) -> Unit,
    onToggleActive: (ProductEntity) -> Unit,
    onDelete: (ProductEntity) -> Unit
) {
    var quickPriceTarget by remember { mutableStateOf<ProductEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ProductEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = onAdd,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_add_product_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("নতুন পণ্য যোগ করুন", modifier = Modifier.padding(start = 8.dp))
            }
        }
        items(products, key = { it.id }) { prod ->
            val marginAmount = prod.price - prod.purchasePrice
            val marginPct = if (prod.purchasePrice > 0) (marginAmount / prod.purchasePrice) * 100.0 else 0.0
            SodoyCard(contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(prod.name, fontWeight = FontWeight.Bold)
                                StatusBadge(
                                    text = if (prod.isActive) "সক্রিয়" else "Inactive",
                                    containerColor = if (prod.isActive) SuccessGreenBg else DueRedBg,
                                    contentColor = if (prod.isActive) SuccessGreen else DueRed
                                )
                            }
                            Text(
                                "SKU: ${prod.sku} • ${prod.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prod.isActive,
                            onCheckedChange = { onToggleActive(prod) },
                            modifier = Modifier.testTag("admin_toggle_product_${prod.id}")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "বিক্রয়মূল্য: ${FormatUtils.formatMoney(prod.price, currency)} / ${prod.unit}" +
                                    if (prod.discountPercent > 0) " (ছাড় ${prod.discountPercent.toInt()}%)" else "",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (prod.purchasePrice > 0) {
                                    "ক্রয়: ${FormatUtils.formatMoney(prod.purchasePrice, currency)} • লাভ: ${FormatUtils.formatMoney(marginAmount, currency)} (${String.format(Locale.US, "%.1f", marginPct)}%)"
                                } else {
                                    "ক্রয়মূল্য সেট করা হয়নি • স্টক: ${prod.stock} ${prod.unit}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (prod.unitsPerPack > 1) {
                                Text(
                                    text = "১ ${prod.packUnitLabel} = ${prod.unitsPerPack} ${prod.unit} • স্টক: ${prod.stock} ${prod.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            } else if (prod.purchasePrice > 0) {
                                Text(
                                    text = "স্টক: ${prod.stock} ${prod.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { quickPriceTarget = prod },
                                modifier = Modifier.testTag("admin_quick_price_${prod.id}")
                            ) {
                                Icon(Icons.Default.PriceChange, contentDescription = "দ্রুত দাম পরিবর্তন")
                            }
                            IconButton(
                                onClick = { onEdit(prod.id) },
                                modifier = Modifier.testTag("admin_edit_product_${prod.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "এডিট")
                            }
                            IconButton(
                                onClick = { deleteTarget = prod },
                                modifier = Modifier.testTag("admin_delete_product_${prod.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    quickPriceTarget?.let { prod ->
        var priceText by remember(prod) { mutableStateOf(prod.price.toString()) }
        var purchaseText by remember(prod) { mutableStateOf(if (prod.purchasePrice > 0) prod.purchasePrice.toString() else "") }
        var discountText by remember(prod) { mutableStateOf(prod.discountPercent.toString()) }
        var errorText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { quickPriceTarget = null },
            title = { Text("দ্রুত দাম পরিবর্তন: ${prod.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; errorText = null },
                        label = { Text("বিক্রয়মূল্য ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = purchaseText,
                        onValueChange = { purchaseText = it; errorText = null },
                        label = { Text("ক্রয়মূল্য ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it; errorText = null },
                        label = { Text("ছাড় (%)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorText != null) {
                        Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = priceText.toDoubleOrNull()
                    if (p == null || p <= 0) {
                        errorText = "সঠিক বিক্রয়মূল্য লিখুন"
                        return@Button
                    }
                    val pp = purchaseText.toDoubleOrNull()?.coerceAtLeast(0.0)
                    val d = discountText.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
                    quickPriceTarget = null
                    onQuickUpdatePrice(prod.id, p, d, pp)
                }) { Text("আপডেট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { quickPriceTarget = null }) { Text("বাতিল") }
            }
        )
    }

    deleteTarget?.let { prod ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("পণ্য মুছে ফেলবেন?") },
            text = { Text("${prod.name} (SKU: ${prod.sku}) ডাটাবেস থেকে মুছে ফেলা হবে। যদি এই পণ্যে আগে অর্ডার থাকে তবে মুছার বদলে Inactive করে রাখুন।") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val target = prod
                        deleteTarget = null
                        onDelete(target)
                    }
                ) { Text("হ্যাঁ, মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("বাতিল") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminShopsRoutesTab(
    shops: List<ShopEntity>,
    todayRouteState: TodayRouteState,
    routeOverrides: List<RouteScheduleOverrideEntity>,
    onSaveRouteOverride: (dateEpochDay: Long, assignedRoute: RouteDay?, isHoliday: Boolean, note: String) -> Unit,
    onClearRouteOverride: (dateEpochDay: Long) -> Unit,
    onAddShop: () -> Unit,
    onEditShop: (Long) -> Unit,
    onChangeRoute: (Long, RouteDay) -> Unit,
    onDeleteShop: (ShopEntity) -> Unit
) {
    val todayEpoch = remember { FormatUtils.todayEpochDay() }
    var targetEpochDay by remember { mutableLongStateOf(todayEpoch) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedOverrideRoute by remember { mutableStateOf(todayRouteState.activeRoute) }
    var overrideIsHoliday by remember { mutableStateOf(false) }
    var overrideNote by remember { mutableStateOf("") }
    var deleteShopTarget by remember { mutableStateOf<ShopEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Automatic Daily Route Schedule & Admin Override Card
        item {
            SodoyCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
                Text(
                    "দৈনিক রুট শিডিউল ও বিশেষ অ্যাসাইনমেন্ট (Admin Override)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (todayRouteState.isHoliday) {
                        "আজকের অবস্থা: ছুটির দিন (${todayRouteState.warningMessage ?: "কোনো নিয়মিত রুট নেই"})"
                    } else {
                        "আজকের নির্ধারিত রুট: ${todayRouteState.activeRoute.banglaName} (${todayRouteState.activeRoute.routeNumber})" +
                            if (todayRouteState.isAdminOverridden) " • [Admin Override]" else ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (todayRouteState.isHoliday) WarningAmber else MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = "তারিখ নির্বাচন: ${FormatUtils.formatEpochDay(targetEpochDay)}",
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("এই দিনটি ছুটির দিন (Holiday) ঘোষণা করুন", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = overrideIsHoliday,
                        onCheckedChange = { overrideIsHoliday = it }
                    )
                }

                if (!overrideIsHoliday) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RouteDay.ALL_ROUTES.forEach { day ->
                            FilterChip(
                                selected = selectedOverrideRoute == day,
                                onClick = { selectedOverrideRoute = day },
                                label = { Text("${day.banglaName} (${day.routeNumber})") }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = overrideNote,
                    onValueChange = { overrideNote = it },
                    label = { Text("বিশেষ নির্দেশনা / কারণ (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSaveRouteOverride(
                            targetEpochDay,
                            if (overrideIsHoliday) null else selectedOverrideRoute,
                            overrideIsHoliday,
                            overrideNote
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_save_route_override_button")
                ) {
                    Text("রুট ওভাররাইড সংরক্ষণ করুন")
                }

                if (routeOverrides.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("সংরক্ষিত বিশেষ রুট তালিকা:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    routeOverrides.forEach { ov ->
                        val ovLabel = if (ov.isHoliday) {
                            "ছুটির দিন"
                        } else {
                            val r = RouteDay.fromNameOrNull(ov.assignedRouteName)
                            if (r != null) "${r.banglaName} (${r.routeNumber})" else (ov.assignedRouteName ?: "-")
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${FormatUtils.formatEpochDay(ov.dateEpochDay)} → $ovLabel", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                if (ov.note.isNotBlank()) {
                                    Text(ov.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            TextButton(onClick = { onClearRouteOverride(ov.dateEpochDay) }) {
                                Text("বাতিল", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        item {
            SodoyCard {
                Text("সাপ্তাহিক ৬টি রুট (শনিবার – বৃহস্পতিবার, শুক্রবার ছুটি)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = RouteDay.ALL_ROUTES.joinToString(" • ") { "${it.banglaName} (${it.routeNumber})" },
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
                                val r = RouteDay.fromName(shop.routeName)
                                StatusBadge(
                                    text = "${r.banglaName} (${r.routeNumber}) ▾",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                RouteDay.ALL_ROUTES.forEach { day ->
                                    DropdownMenuItem(
                                        text = { Text("${day.banglaName} (${day.routeNumber} • ${day.routeName})") },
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
                        IconButton(onClick = { deleteShopTarget = shop }) {
                            Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = FormatUtils.millisFromEpochDay(targetEpochDay))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { targetEpochDay = FormatUtils.epochDayFromMillis(it) }
                    showDatePicker = false
                }) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("বাতিল") }
            }
        ) { DatePicker(state = state) }
    }

    deleteShopTarget?.let { shop ->
        AlertDialog(
            onDismissRequest = { deleteShopTarget = null },
            title = { Text("দোকান মুছে ফেলবেন?") },
            text = { Text("${shop.name} মুছে ফেলা হবে। এই দোকানে আগে অর্ডার থাকলে মুছা যাবে না।") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val t = shop
                        deleteShopTarget = null
                        onDeleteShop(t)
                    }
                ) { Text("হ্যাঁ, মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { deleteShopTarget = null }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
fun AdminTeamTargetTab(
    salesReps: List<SalesRepEntity>,
    businessSettings: BusinessSettings,
    currency: String,
    onUpdateDailyTarget: (Double) -> Unit,
    onSaveSalesRep: (SalesRepEntity) -> Unit,
    onSetActiveSalesRep: (SalesRepEntity) -> Unit,
    onDeleteSalesRep: (SalesRepEntity) -> Unit
) {
    var dailyTargetText by remember(businessSettings.dailyTarget) {
        mutableStateOf(businessSettings.dailyTarget.toLong().toString())
    }
    var editingRep by remember { mutableStateOf<SalesRepEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SodoyCard {
                Text("দৈনিক সেলস টার্গেট নির্ধারণ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = dailyTargetText,
                    onValueChange = { dailyTargetText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("দৈনিক বিক্রয় লক্ষ্য ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val target = dailyTargetText.toDoubleOrNull() ?: 15000.0
                        onUpdateDailyTarget(target.coerceAtLeast(100.0))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_save_daily_target_button")
                ) {
                    Text("টার্গেট আপডেট করুন")
                }
            }
        }

        item {
            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_add_sr_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("নতুন বিক্রয় প্রতিনিধি (SR) যোগ করুন", modifier = Modifier.padding(start = 8.dp))
            }
        }

        items(salesReps, key = { it.id }) { rep ->
            val isActiveCurrent = rep.id == businessSettings.activeSrId || (businessSettings.activeSrId <= 0L && rep.isActive)
            SodoyCard(
                containerColor = if (isActiveCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surface
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(rep.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                if (isActiveCurrent) {
                                    StatusBadge(
                                        text = "বর্তমান সক্রিয় SR",
                                        containerColor = SuccessGreenBg,
                                        contentColor = SuccessGreen
                                    )
                                }
                            }
                            if (rep.phone.isNotBlank()) {
                                Text("ফোন: ${rep.phone}", style = MaterialTheme.typography.bodySmall)
                            }
                            val routeLabel = RouteDay.fromNameOrNull(rep.assignedRouteName)?.let { "${it.banglaName} (${it.routeNumber})" }
                                ?: "সব রুট"
                            Text("নির্ধারিত রুট: $routeLabel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Row {
                            IconButton(onClick = { editingRep = rep }) {
                                Icon(Icons.Default.Edit, contentDescription = "এডিট SR")
                            }
                            if (salesReps.size > 1) {
                                IconButton(onClick = { onDeleteSalesRep(rep) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "মুছুন SR", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusBadge(
                            text = if (rep.canGiveDiscount) "ছাড়: অনুমোদিত" else "ছাড়: বন্ধ",
                            containerColor = if (rep.canGiveDiscount) SuccessGreenBg else WarningAmberBg,
                            contentColor = if (rep.canGiveDiscount) SuccessGreen else WarningAmber
                        )
                        StatusBadge(
                            text = if (rep.canEditOrders) "অর্ডার এডিট: চালু" else "অর্ডার এডিট: বন্ধ",
                            containerColor = if (rep.canEditOrders) SuccessGreenBg else WarningAmberBg,
                            contentColor = if (rep.canEditOrders) SuccessGreen else WarningAmber
                        )
                        StatusBadge(
                            text = if (rep.canExportReports) "রিপোর্ট PDF: চালু" else "রিপোর্ট PDF: বন্ধ",
                            containerColor = if (rep.canExportReports) SuccessGreenBg else WarningAmberBg,
                            contentColor = if (rep.canExportReports) SuccessGreen else WarningAmber
                        )
                    }

                    if (!isActiveCurrent) {
                        OutlinedButton(
                            onClick = { onSetActiveSalesRep(rep) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("এই SR-কে সক্রিয় করুন", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingRep != null) {
        val base = editingRep ?: SalesRepEntity(name = "", phone = "", assignedRouteName = "")
        var name by remember(base) { mutableStateOf(base.name) }
        var phone by remember(base) { mutableStateOf(base.phone) }
        var assignedRoute by remember(base) { mutableStateOf(base.assignedRouteName) }
        var canDiscount by remember(base) { mutableStateOf(base.canGiveDiscount) }
        var canEditOrders by remember(base) { mutableStateOf(base.canEditOrders) }
        var canExport by remember(base) { mutableStateOf(base.canExportReports) }
        var canViewPurchase by remember(base) { mutableStateOf(base.canViewPurchasePrice) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false; editingRep = null },
            title = { Text(if (editingRep == null) "নতুন বিক্রয় প্রতিনিধি (SR)" else "SR তথ্য সম্পাদনা") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; err = null },
                        label = { Text("নাম *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("মোবাইল নম্বর") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("রোল ও অনুমতি (Permissions):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    PermissionToggleRow("অতিরিক্ত ছাড় (Discount) দেওয়ার অনুমতি", canDiscount) { canDiscount = it }
                    PermissionToggleRow("অর্ডার এডিট করার অনুমতি", canEditOrders) { canEditOrders = it }
                    PermissionToggleRow("রিপোর্ট PDF এক্সপোর্ট অনুমতি", canExport) { canExport = it }
                    PermissionToggleRow("ক্রয়মূল্য দেখার অনুমতি", canViewPurchase) { canViewPurchase = it }

                    Text("ডিফল্ট রুট (ঐচ্ছিক):", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = assignedRoute.isBlank(),
                            onClick = { assignedRoute = "" },
                            label = { Text("সব রুট") }
                        )
                        RouteDay.ALL_ROUTES.forEach { r ->
                            FilterChip(
                                selected = assignedRoute == r.routeName,
                                onClick = { assignedRoute = r.routeName },
                                label = { Text(r.banglaName) }
                            )
                        }
                    }
                    if (err != null) {
                        Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) {
                        err = "SR-এর নাম লিখুন"
                        return@Button
                    }
                    val saved = base.copy(
                        name = name.trim(),
                        phone = phone.trim(),
                        assignedRouteName = assignedRoute,
                        canGiveDiscount = canDiscount,
                        canEditOrders = canEditOrders,
                        canExportReports = canExport,
                        canViewPurchasePrice = canViewPurchase
                    )
                    showAddDialog = false
                    editingRep = null
                    onSaveSalesRep(saved)
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false; editingRep = null }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun PermissionToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
fun AdminQuotesTab(
    quotes: List<MotivationalQuoteEntity>,
    quoteDisplayMode: QuoteDisplayMode,
    onSetDisplayMode: (QuoteDisplayMode) -> Unit,
    onSaveQuote: (MotivationalQuoteEntity) -> Unit,
    onDeleteQuote: (MotivationalQuoteEntity) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingQuote by remember { mutableStateOf<MotivationalQuoteEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SodoyCard {
                Text("মেমো ফুটার উক্তি প্রদর্শনের নিয়ম", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "প্রতিটি নতুন অর্ডার মেমো ও দৈনিক রিপোর্টের নিচে ডাইনামিক উক্তি যুক্ত হবে (পরপর দুই মেমোতে একই উক্তি আসবে না)।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuoteDisplayMode.entries.forEach { mode ->
                        FilterChip(
                            selected = quoteDisplayMode == mode,
                            onClick = { onSetDisplayMode(mode) },
                            label = { Text(mode.labelBn) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_add_quote_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("নতুন অনুপ্রেরণামূলক উক্তি যোগ করুন", modifier = Modifier.padding(start = 8.dp))
            }
        }

        items(quotes, key = { it.id }) { q ->
            SodoyCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.FormatQuote,
                            contentDescription = null,
                            tint = if (q.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = q.text,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = q.isActive,
                            onCheckedChange = { onSaveQuote(q.copy(isActive = it)) }
                        )
                        IconButton(onClick = { editingQuote = q }) {
                            Icon(Icons.Default.Edit, contentDescription = "উক্তি এডিট")
                        }
                        IconButton(onClick = { onDeleteQuote(q) }) {
                            Icon(Icons.Default.Delete, contentDescription = "উক্তি মুছুন", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingQuote != null) {
        val base = editingQuote ?: MotivationalQuoteEntity(text = "", sortOrder = quotes.size + 1)
        var text by remember(base) { mutableStateOf(base.text) }
        var isActive by remember(base) { mutableStateOf(base.isActive) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false; editingQuote = null },
            title = { Text(if (editingQuote == null) "নতুন উক্তি যোগ" else "উক্তি সম্পাদনা") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it; err = null },
                        label = { Text("বাংলা অনুপ্রেরণামূলক উক্তি *") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PermissionToggleRow("সক্রিয় রাখুন", isActive) { isActive = it }
                    if (err != null) {
                        Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (text.isBlank()) {
                        err = "উক্তিটি খালি রাখা যাবে না"
                        return@Button
                    }
                    val saved = base.copy(text = text.trim(), isActive = isActive)
                    showAddDialog = false
                    editingQuote = null
                    onSaveQuote(saved)
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false; editingQuote = null }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
fun AdminReportsTab(
    currency: String,
    viewModel: SodoyViewModel,
    onOpenDailyReport: () -> Unit,
    onOpenRouteReport: () -> Unit,
    onOpenAdvancedReports: () -> Unit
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
        item {
            Button(
                onClick = onOpenAdvancedReports,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_open_advanced_reports_button")
            ) {
                Icon(Icons.Default.Analytics, contentDescription = null)
                Text("সাপ্তাহিক / মাসিক / পণ্য-দোকান-SR বিশ্লেষণ", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
fun AdminBackupSettingsTab(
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
                    text = "সব দোকান, পণ্য, অর্ডার, পেমেন্ট, উক্তি, টিম, ভিজিট, রুট, সেটিংস ও লোকাল ছবি একটি .zip ব্যাকআপ ফাইলে সংরক্ষণ বা রিস্টোর করুন।",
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
                            settings.copy(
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
