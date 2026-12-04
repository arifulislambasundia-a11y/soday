package com.example.presentation.feature.payment

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.local.entity.PaymentWithShop
import com.example.data.local.entity.ShopEntity
import com.example.domain.model.ShopStats
import com.example.presentation.SodoyViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SodoyCard
import com.example.ui.theme.DueRed
import com.example.ui.theme.SuccessGreen
import com.example.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueCollectionScreen(
    preselectedShopId: Long?,
    shops: List<ShopEntity>,
    shopStatsMap: Map<Long, ShopStats>,
    payments: List<PaymentWithShop>,
    currencySymbol: String,
    viewModel: SodoyViewModel,
    onBack: () -> Unit
) {
    val dueShops = remember(shops, shopStatsMap) {
        shops.sortedByDescending { shopStatsMap[it.id]?.totalDue ?: it.openingDue }
    }
    var selectedShop by remember(preselectedShopId, dueShops) {
        mutableStateOf(
            if (preselectedShopId != null && preselectedShopId > 0) {
                dueShops.firstOrNull { it.id == preselectedShopId }
            } else {
                dueShops.firstOrNull { (shopStatsMap[it.id]?.totalDue ?: it.openingDue) > 0.01 }
                    ?: dueShops.firstOrNull()
            }
        )
    }

    var shopDropdownExpanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var paymentDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val currentDue = selectedShop?.let { shopStatsMap[it.id]?.totalDue ?: it.openingDue } ?: 0.0

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("বাকি আদায় ও পেমেন্ট") },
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
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SodoyCard {
                        Text(
                            text = "নতুন আদায় এন্ট্রি",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        ExposedDropdownMenuBox(
                            expanded = shopDropdownExpanded,
                            onExpandedChange = { shopDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedShop?.let {
                                    val due = shopStatsMap[it.id]?.totalDue ?: it.openingDue
                                    "${it.name} (বাকি: ${FormatUtils.formatMoney(due, currencySymbol)})"
                                } ?: "দোকান নির্বাচন করুন",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("দোকান") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = shopDropdownExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = shopDropdownExpanded,
                                onDismissRequest = { shopDropdownExpanded = false }
                            ) {
                                dueShops.forEach { shop ->
                                    val due = shopStatsMap[shop.id]?.totalDue ?: shop.openingDue
                                    DropdownMenuItem(
                                        text = {
                                            Text("${shop.name} — বাকি: ${FormatUtils.formatMoney(due, currencySymbol)}")
                                        },
                                        onClick = {
                                            selectedShop = shop
                                            shopDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("বর্তমান বাকি:", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = FormatUtils.formatMoney(currentDue, currencySymbol),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (currentDue > 0) DueRed else SuccessGreen
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text("আদায়ের পরিমাণ ($currencySymbol) *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("due_collection_amount_input")
                        )

                        if (currentDue > 0) {
                            Row(
                                modifier = Modifier.padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AssistChip(
                                    onClick = { amountText = currentDue.toInt().toString() },
                                    label = { Text("পূর্ণ বাকি পরিশোধ") }
                                )
                                AssistChip(
                                    onClick = { amountText = (currentDue / 2).toInt().coerceAtLeast(1).toString() },
                                    label = { Text("অর্ধেক (${FormatUtils.formatMoney(currentDue / 2, currencySymbol)})") }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null)
                            Text(
                                text = "তারিখ: ${FormatUtils.formatDate(paymentDateMillis)}",
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            label = { Text("নোট (ঐচ্ছিক)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (validationError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = validationError!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val shop = selectedShop
                                val amt = amountText.toDoubleOrNull()
                                when {
                                    shop == null -> validationError = "দোকান নির্বাচন করুন"
                                    amt == null || amt <= 0.0 -> validationError = "সঠিক আদায়ের পরিমাণ দিন"
                                    amt > currentDue + 0.01 -> validationError = "আদায়ের পরিমাণ বর্তমান বাকির চেয়ে বেশি হতে পারবে না"
                                    else -> {
                                        validationError = null
                                        viewModel.collectDue(shop.id, amt, paymentDateMillis, noteText) {
                                            amountText = ""
                                            noteText = ""
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_due_collection_button")
                        ) {
                            Text("আদায় সংরক্ষণ করুন")
                        }
                    }
                }

                item {
                    Text(
                        text = "পেমেন্ট ইতিহাস (${payments.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (payments.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.AccountBalanceWallet,
                            title = "কোনো পেমেন্ট রেকর্ড নেই",
                            subtitle = "অর্ডার বা বাকি আদায় করলে এখানে হিসাব দেখাবে।"
                        )
                    }
                } else {
                    items(payments, key = { it.payment.id }) { item ->
                        val p = item.payment
                        SodoyCard(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.shop.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = when (p.paymentType) {
                                            "DUE_COLLECTION" -> "বাকি আদায়"
                                            "ORDER_EDIT_ADJUSTMENT" -> "অর্ডার এডিট সমন্বয়"
                                            else -> "অর্ডারের সাথে জমা"
                                        } + " • ${FormatUtils.formatDate(p.paymentDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (p.note.isNotBlank()) {
                                        Text(
                                            text = p.note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = FormatUtils.formatMoney(p.amount, currencySymbol),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = paymentDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateState.selectedDateMillis?.let { paymentDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("বাতিল") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }
}
