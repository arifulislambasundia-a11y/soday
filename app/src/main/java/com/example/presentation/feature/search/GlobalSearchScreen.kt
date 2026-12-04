package com.example.presentation.feature.search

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.ProductEntity
import com.example.domain.model.RouteDay
import com.example.presentation.SodoyViewModel
import com.example.ui.components.AdminPasswordDialog
import com.example.ui.components.AdminQuickPriceEditDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.ProductReadOnlyDetailDialog
import com.example.ui.components.SodoyCard
import com.example.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(
    currencySymbol: String,
    viewModel: SodoyViewModel,
    onBack: () -> Unit,
    onShopClick: (Long) -> Unit,
    onProductClick: (Long) -> Unit,
    onOrderClick: (Long) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val adminUnlocked by viewModel.adminUnlocked.collectAsStateWithLifecycle()
    val shops by viewModel.shops.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val result = remember(query, shops, products, orders) {
        viewModel.searchGlobal(query)
    }

    var detailProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var quickPriceEditProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var pendingPriceEditProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var pendingFullEditProductId by remember { mutableStateOf<Long?>(null) }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("গ্লোবাল সার্চ") },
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
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("দোকান, পণ্য, অর্ডার ID, ফোন লিখুন...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "মুছুন")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (query.isBlank()) {
                    EmptyStateCard(
                        icon = Icons.Default.Search,
                        title = "তাৎক্ষণিক সার্চ",
                        subtitle = "দোকানের নাম, মোবাইল নম্বর, পণ্যের নাম, SKU অথবা অর্ডার ID (যেমন ORD-1001) লিখে খুঁজুন।"
                    )
                } else if (result.shops.isEmpty() && result.products.isEmpty() && result.orders.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.Search,
                        title = "কোনো ফলাফল পাওয়া যায়নি",
                        subtitle = "'$query' এর সাথে মিল এমন কোনো দোকান, পণ্য বা অর্ডার নেই।"
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (result.shops.isNotEmpty()) {
                            item {
                                Text("দোকান (${result.shops.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            items(result.shops, key = { "shop_${it.id}" }) { shop ->
                                SodoyCard(onClick = { onShopClick(shop.id) }, contentPadding = PaddingValues(12.dp)) {
                                    Text(shop.name, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${shop.ownerName} • ${shop.phone} • ${RouteDay.fromName(shop.routeName).banglaName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (result.products.isNotEmpty()) {
                            item {
                                Text("পণ্য (${result.products.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            items(result.products, key = { "prod_${it.id}" }) { prod ->
                                SodoyCard(onClick = { detailProduct = prod }, contentPadding = PaddingValues(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(prod.name, fontWeight = FontWeight.Bold)
                                            Text("SKU: ${prod.sku} • স্টক: ${prod.stock} ${prod.unit}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            FormatUtils.formatMoney(prod.price, currencySymbol),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        if (result.orders.isNotEmpty()) {
                            item {
                                Text("অর্ডার (${result.orders.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            items(result.orders, key = { "ord_${it.order.id}" }) { ow ->
                                SodoyCard(onClick = { onOrderClick(ow.order.id) }, contentPadding = PaddingValues(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${ow.order.orderNumber} • ${ow.shop.name}", fontWeight = FontWeight.Bold)
                                            Text(
                                                "${FormatUtils.formatDate(ow.order.createdAt)} • ${FormatUtils.formatMoney(ow.order.netTotal, currencySymbol)}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        OrderStatusBadge(ow.order.status)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    detailProduct?.let { prod ->
        ProductReadOnlyDetailDialog(
            product = prod,
            currencySymbol = currencySymbol,
            isAdminUnlocked = adminUnlocked,
            onEditPriceClick = {
                detailProduct = null
                if (adminUnlocked) {
                    viewModel.touchAdminSession()
                    quickPriceEditProduct = prod
                } else {
                    pendingPriceEditProduct = prod
                }
            },
            onFullEditClick = {
                detailProduct = null
                if (adminUnlocked) {
                    viewModel.touchAdminSession()
                    onProductClick(prod.id)
                } else {
                    pendingFullEditProductId = prod.id
                }
            },
            onDismiss = { detailProduct = null }
        )
    }

    quickPriceEditProduct?.let { prod ->
        AdminQuickPriceEditDialog(
            product = prod,
            currencySymbol = currencySymbol,
            onSavePrice = { newPrice, newDiscount ->
                viewModel.updateProductPrice(prod.id, newPrice, newDiscount)
                quickPriceEditProduct = null
            },
            onDismiss = { quickPriceEditProduct = null }
        )
    }

    pendingPriceEditProduct?.let { prod ->
        AdminPasswordDialog(
            subtitle = "পণ্যের দাম পরিবর্তন করতে অ্যাডমিন পাসওয়ার্ড দিন।",
            onVerify = { viewModel.verifyAdminPassword(it) },
            onUnlocked = {
                quickPriceEditProduct = prod
                pendingPriceEditProduct = null
            },
            onDismiss = { pendingPriceEditProduct = null }
        )
    }

    pendingFullEditProductId?.let { pid ->
        AdminPasswordDialog(
            subtitle = "পণ্য এডিট করতে অ্যাডমিন পাসওয়ার্ড দিন।",
            onVerify = { viewModel.verifyAdminPassword(it) },
            onUnlocked = {
                pendingFullEditProductId = null
                onProductClick(pid)
            },
            onDismiss = { pendingFullEditProductId = null }
        )
    }
}
