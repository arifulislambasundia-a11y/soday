package com.example.presentation.feature.order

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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.OrderWithDetails
import com.example.domain.model.RouteDay
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.SodoyCard
import com.example.ui.theme.DueRed
import com.example.ui.theme.SuccessGreen
import com.example.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    orderDetails: OrderWithDetails?,
    auditLogs: List<AuditLogEntity>,
    currencySymbol: String,
    onBack: () -> Unit,
    onEditOrder: (Long) -> Unit,
    onGeneratePdf: (OrderWithDetails) -> Unit
) {
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(orderDetails?.order?.orderNumber ?: "অর্ডার বিবরণ") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    if (orderDetails != null) {
                        IconButton(
                            onClick = { onEditOrder(orderDetails.order.id) },
                            modifier = Modifier.testTag("order_detail_edit_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "অর্ডার এডিট করুন")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (orderDetails == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("অর্ডার পাওয়া যায়নি")
            }
            return@Scaffold
        }

        val order = orderDetails.order
        val shop = orderDetails.shop
        val routeLabel = RouteDay.fromName(order.routeName).let { "${it.banglaName} (${it.routeName})" }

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
                // Header & Shop Info
                item {
                    SodoyCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(order.orderNumber, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "${FormatUtils.formatDate(order.createdAt)} • ${FormatUtils.formatTime(order.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OrderStatusBadge(order.status)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("দোকান: ${shop.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("মালিক: ${shop.ownerName} • ফোন: ${shop.phone}", style = MaterialTheme.typography.bodySmall)
                        Text("ঠিকানা: ${shop.address}", style = MaterialTheme.typography.bodySmall)
                        Text("রুট: $routeLabel • SR: ${order.salesRepName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        if (order.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("নোট: ${order.note}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (order.motivationalQuote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "মেমো উক্তি: “${order.motivationalQuote}”",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Actions: PDF & Edit
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onGeneratePdf(orderDetails) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("order_detail_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("PDF মেমো / শেয়ার", modifier = Modifier.padding(start = 6.dp))
                        }
                        OutlinedButton(
                            onClick = { onEditOrder(order.id) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("order_detail_edit_action")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("অর্ডার এডিট", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }

                // Order Items
                item {
                    SodoyCard {
                        Text(
                            text = "পণ্যের তালিকা (${orderDetails.items.size}টি)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        orderDetails.items.forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.productNameSnapshot, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${item.quantity} ${item.unitSnapshot} × ${FormatUtils.formatMoney(item.unitPrice, currencySymbol)}" +
                                            if (item.discountPercent > 0) " (${item.discountPercent.toInt()}% ছাড়)" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = FormatUtils.formatMoney(item.lineTotal, currencySymbol),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Financial Totals
                item {
                    SodoyCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                        TotalLine("সাবটোটাল", FormatUtils.formatMoney(order.subtotal, currencySymbol))
                        TotalLine("ডিসকাউন্ট", "- ${FormatUtils.formatMoney(order.discountAmount, currencySymbol)}")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        TotalLine("নিট মোট", FormatUtils.formatMoney(order.netTotal, currencySymbol), bold = true)
                        TotalLine("জমা (Paid)", FormatUtils.formatMoney(order.paidAmount, currencySymbol), color = SuccessGreen, bold = true)
                        TotalLine(
                            "বাকি (Due)",
                            FormatUtils.formatMoney(order.dueAmount, currencySymbol),
                            color = if (order.dueAmount > 0) DueRed else SuccessGreen,
                            bold = true
                        )
                    }
                }

                // Edit History / Audit Log
                if (auditLogs.isNotEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "অর্ডার এডিট ইতিহাস (${auditLogs.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    items(auditLogs, key = { it.id }) { log ->
                        SodoyCard(contentPadding = PaddingValues(12.dp)) {
                            Text(
                                text = "${log.fieldChanged} পরিবর্তন • ${FormatUtils.formatDateTime(log.timestamp)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "আগে: ${log.previousValue}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DueRed
                            )
                            Text(
                                text = "নতুন: ${log.newValue}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SuccessGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TotalLine(
    label: String,
    value: String,
    bold: Boolean = false,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = color
        )
    }
}
