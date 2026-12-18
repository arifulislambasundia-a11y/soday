package com.example.presentation.feature.shop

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.OrderWithDetails
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.ShopEntity
import com.example.domain.model.RouteDay
import com.example.domain.model.ShopStats
import com.example.ui.components.LocalImageThumbnail
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.SodoyCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DueRed
import com.example.ui.theme.SuccessGreen
import com.example.utils.FormatUtils
import com.example.utils.LocationHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopDetailScreen(
    shop: ShopEntity?,
    stats: ShopStats?,
    orders: List<OrderWithDetails>,
    payments: List<PaymentEntity>,
    currencySymbol: String,
    onBack: () -> Unit,
    onEditShop: (Long) -> Unit,
    onNewOrder: (Long) -> Unit,
    onCollectDue: (Long) -> Unit,
    onRecordVisit: (ShopEntity) -> Unit = {},
    onOrderClick: (Long) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(shop?.name ?: "দোকানের বিবরণ") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    if (shop != null) {
                        IconButton(
                            onClick = { onEditShop(shop.id) },
                            modifier = Modifier.testTag("edit_shop_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "এডিট")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (shop == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("দোকানের তথ্য পাওয়া যায়নি")
            }
            return@Scaffold
        }

        val routeBn = RouteDay.fromName(shop.routeName).let { "${it.routeNumber}: ${it.banglaName} (${it.routeName})" }
        val totalOrders = stats?.totalOrders ?: orders.size
        val totalSales = stats?.totalSales ?: orders.sumOf { it.order.netTotal }
        val totalPaid = stats?.totalPaid ?: payments.sumOf { it.amount }
        val totalDue = stats?.totalDue ?: (shop.openingDue + orders.sumOf { it.order.dueAmount })
        val lastOrderDate = stats?.lastOrderDate ?: orders.maxOfOrNull { it.order.createdAt }
        val lastVisitDate = stats?.lastVisitDate ?: lastOrderDate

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
                // Header card
                item {
                    SodoyCard {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LocalImageThumbnail(
                                imagePath = shop.photoPath,
                                contentDescription = shop.name,
                                fallbackIcon = Icons.Default.Storefront,
                                modifier = Modifier.size(68.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = shop.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "কোড: ${shop.shopCode} • মালিক: ${shop.ownerName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge(
                                        text = routeBn,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (!shop.isActive) {
                                        StatusBadge(
                                            text = "Inactive",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (shop.altPhone.isNotBlank()) "${shop.phone} / ${shop.altPhone}" else shop.phone,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ঠিকানা: ${shop.address}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (shop.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "নোট: ${shop.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onRecordVisit(shop) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("shop_record_visit_button")
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("ভিজিট রেকর্ড", modifier = Modifier.padding(start = 6.dp))
                            }
                            if (shop.latitude != null && shop.longitude != null) {
                                OutlinedButton(
                                    onClick = {
                                        LocationHelper.openInGoogleMaps(
                                            context,
                                            shop.latitude,
                                            shop.longitude,
                                            shop.name
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_in_google_maps_button")
                                ) {
                                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("Google Maps", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                }

                // Financial Summary
                item {
                    SodoyCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatCol("মোট অর্ডার", "$totalOrders টি")
                            StatCol("মোট বিক্রি", FormatUtils.formatMoney(totalSales, currencySymbol))
                            StatCol("মোট জমা", FormatUtils.formatMoney(totalPaid, currencySymbol), SuccessGreen)
                            StatCol("মোট বাকি", FormatUtils.formatMoney(totalDue, currencySymbol), if (totalDue > 0) DueRed else SuccessGreen)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "সর্বশেষ অর্ডার: ${lastOrderDate?.let { FormatUtils.formatDateTime(it) } ?: "এখনো অর্ডার হয়নি"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "সর্বশেষ ভিজিট: ${lastVisitDate?.let { FormatUtils.formatDateTime(it) } ?: "এখনো ভিজিট হয়নি"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Primary Actions
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onNewOrder(shop.id) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("shop_detail_new_order_button")
                        ) {
                            Icon(Icons.Default.AddShoppingCart, contentDescription = null)
                            Text("নতুন অর্ডার", modifier = Modifier.padding(start = 6.dp))
                        }
                        FilledTonalButton(
                            onClick = { onCollectDue(shop.id) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("shop_detail_collect_due_button")
                        ) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null)
                            Text("বাকি আদায়", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }

                // Tabs
                item {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("অর্ডার ইতিহাস (${orders.size})") }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("পেমেন্ট (${payments.size})") }
                        )
                    }
                }

                if (selectedTab == 0) {
                    if (orders.isEmpty()) {
                        item {
                            SodoyCard {
                                Text("এই দোকানে এখনো কোনো অর্ডার নেই।", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        items(orders, key = { it.order.id }) { ow ->
                            SodoyCard(onClick = { onOrderClick(ow.order.id) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(ow.order.orderNumber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            FormatUtils.formatDateTime(ow.order.createdAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OrderStatusBadge(ow.order.status)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("মোট: ${FormatUtils.formatMoney(ow.order.netTotal, currencySymbol)}")
                                    Text("জমা: ${FormatUtils.formatMoney(ow.order.paidAmount, currencySymbol)}", color = SuccessGreen)
                                    Text("বাকি: ${FormatUtils.formatMoney(ow.order.dueAmount, currencySymbol)}", color = if (ow.order.dueAmount > 0) DueRed else SuccessGreen)
                                }
                            }
                        }
                    }
                } else {
                    if (payments.isEmpty()) {
                        item {
                            SodoyCard {
                                Text("এখনো কোনো পেমেন্ট এন্ট্রি নেই।", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        items(payments, key = { it.id }) { pay ->
                            SodoyCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = when (pay.paymentType) {
                                                "DUE_COLLECTION" -> "বাকি আদায়"
                                                "ORDER_EDIT_ADJUSTMENT" -> "অর্ডার এডিট সমন্বয়"
                                                else -> "অর্ডারের সাথে জমা"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${FormatUtils.formatDateTime(pay.paymentDate)} • ${pay.note}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = FormatUtils.formatMoney(pay.amount, currencySymbol),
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
    }
}

@Composable
private fun StatCol(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
