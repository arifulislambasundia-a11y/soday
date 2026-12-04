package com.example.presentation.feature.order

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.OrderWithDetails
import com.example.domain.model.RouteDay
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.SodoyCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DueRed
import com.example.ui.theme.SuccessGreen
import com.example.utils.FormatUtils

private enum class OrderDateFilter(val labelBn: String) {
    ALL("সব তারিখ"),
    TODAY("আজ"),
    LAST_7("গত ৭ দিন")
}

private enum class OrderPaymentFilter(val labelBn: String) {
    ALL("সব পেমেন্ট"),
    PAID("পরিশোধিত"),
    DUE("বাকি আছে")
}

@Composable
fun OrdersScreen(
    orders: List<OrderWithDetails>,
    currencySymbol: String,
    onNewOrder: () -> Unit,
    onOrderClick: (Long) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf(OrderDateFilter.ALL) }
    var selectedRoute by remember { mutableStateOf<String?>(null) }
    var paymentFilter by remember { mutableStateOf(OrderPaymentFilter.ALL) }

    val today = remember { FormatUtils.todayEpochDay() }

    val filteredOrders = remember(orders, searchQuery, dateFilter, selectedRoute, paymentFilter) {
        val q = searchQuery.trim().lowercase()
        orders.filter { ow ->
            val matchQ = q.isBlank() ||
                ow.order.orderNumber.lowercase().contains(q) ||
                ow.shop.name.lowercase().contains(q) ||
                ow.shop.phone.contains(q) ||
                ow.items.any { it.productNameSnapshot.lowercase().contains(q) }

            val matchDate = when (dateFilter) {
                OrderDateFilter.ALL -> true
                OrderDateFilter.TODAY -> ow.order.orderDateEpochDay == today
                OrderDateFilter.LAST_7 -> ow.order.orderDateEpochDay >= (today - 6)
            }

            val matchRoute = selectedRoute == null || ow.order.routeName == selectedRoute

            val matchPayment = when (paymentFilter) {
                OrderPaymentFilter.ALL -> true
                OrderPaymentFilter.PAID -> ow.order.dueAmount <= 0.01
                OrderPaymentFilter.DUE -> ow.order.dueAmount > 0.01
            }

            matchQ && matchDate && matchRoute && matchPayment
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "অর্ডার ইতিহাস",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "মোট ${orders.size} টি অর্ডার",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onNewOrder,
                    modifier = Modifier.testTag("orders_new_order_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("নতুন অর্ডার", modifier = Modifier.padding(start = 6.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("অর্ডার ID, দোকান, পণ্য বা ফোন খুঁজুন...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "সার্চ") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OrderDateFilter.entries.forEach { df ->
                    FilterChip(
                        selected = dateFilter == df,
                        onClick = { dateFilter = df },
                        label = { Text(df.labelBn) }
                    )
                }
                OrderPaymentFilter.entries.forEach { pf ->
                    FilterChip(
                        selected = paymentFilter == pf,
                        onClick = { paymentFilter = pf },
                        label = { Text(pf.labelBn) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedRoute == null,
                    onClick = { selectedRoute = null },
                    label = { Text("সব রুট") }
                )
                RouteDay.ALL_ROUTES.forEach { day ->
                    FilterChip(
                        selected = selectedRoute == day.routeName,
                        onClick = { selectedRoute = if (selectedRoute == day.routeName) null else day.routeName },
                        label = { Text(day.banglaName) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (orders.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.ReceiptLong,
                    title = "এখনো কোনো অর্ডার নেওয়া হয়নি",
                    subtitle = "দোকান নির্বাচন করে আপনার প্রথম অর্ডার তৈরি করুন।",
                    actionLabel = "নতুন অর্ডার নিন",
                    onAction = onNewOrder,
                    actionTestTag = "empty_new_order_button"
                )
            } else if (filteredOrders.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Search,
                    title = "কোনো অর্ডার পাওয়া যায়নি",
                    subtitle = "ফিল্টার পরিবর্তন করে আবার চেষ্টা করুন।",
                    actionLabel = "ফিল্টার রিসেট",
                    onAction = {
                        searchQuery = ""
                        dateFilter = OrderDateFilter.ALL
                        selectedRoute = null
                        paymentFilter = OrderPaymentFilter.ALL
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredOrders, key = { it.order.id }) { ow ->
                        val o = ow.order
                        val totalQty = ow.items.sumOf { it.quantity }
                        SodoyCard(
                            onClick = { onOrderClick(o.id) },
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.testTag("order_card_${o.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${o.orderNumber} • ${ow.shop.name}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${FormatUtils.formatDate(o.createdAt)} • ${FormatUtils.formatTime(o.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OrderStatusBadge(o.status)
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusBadge(
                                    text = "${RouteDay.fromName(o.routeName).banglaName} • ${ow.items.size} পণ্য ($totalQty)",
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "মোট: ${FormatUtils.formatMoney(o.netTotal, currencySymbol)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "বাকি: ${FormatUtils.formatMoney(o.dueAmount, currencySymbol)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (o.dueAmount > 0) DueRed else SuccessGreen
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
