package com.example.presentation.feature.product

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.StockMovementWithProduct
import com.example.ui.components.AdminPasswordDialog
import com.example.ui.components.AdminQuickPriceEditDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalImageThumbnail
import com.example.ui.components.ProductImageZoomDialog
import com.example.ui.components.ProductReadOnlyDetailDialog
import com.example.ui.components.SodoyCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.utils.FormatUtils

private sealed interface PendingAdminProductAction {
    data object AddProduct : PendingAdminProductAction
    data class EditProduct(val productId: Long) : PendingAdminProductAction
    data class EditPrice(val product: ProductEntity) : PendingAdminProductAction
    data class AdjustStock(val product: ProductEntity) : PendingAdminProductAction
}

private enum class ProductSort(val labelBn: String) {
    NAME("নাম"),
    PRICE_LOW("কম দাম"),
    PRICE_HIGH("বেশি দাম"),
    STOCK_LOW("কম স্টক")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    products: List<ProductEntity>,
    stockMovements: List<StockMovementWithProduct>,
    currencySymbol: String,
    isAdminUnlocked: Boolean,
    onVerifyAdminPassword: (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onAddProduct: () -> Unit,
    onEditProduct: (Long) -> Unit,
    onUpdateProductPrice: (Long, Double, Double) -> Unit,
    onAdjustStock: (Long, Int, String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var sortBy by remember { mutableStateOf(ProductSort.NAME) }
    var onlyLowStock by remember { mutableStateOf(false) }

    var zoomImageProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var detailProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var quickPriceEditProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var stockDialogProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var pendingAdminAction by remember { mutableStateOf<PendingAdminProductAction?>(null) }
    var showStockHistorySheet by remember { mutableStateOf(false) }

    fun runOrPromptAdmin(action: PendingAdminProductAction) {
        if (isAdminUnlocked) {
            when (action) {
                is PendingAdminProductAction.AddProduct -> onAddProduct()
                is PendingAdminProductAction.EditProduct -> onEditProduct(action.productId)
                is PendingAdminProductAction.EditPrice -> quickPriceEditProduct = action.product
                is PendingAdminProductAction.AdjustStock -> stockDialogProduct = action.product
            }
        } else {
            pendingAdminAction = action
        }
    }

    val categories = remember(products) {
        products.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filteredProducts = remember(products, searchQuery, selectedCategory, sortBy, onlyLowStock) {
        val q = searchQuery.trim().lowercase()
        val list = products.filter { p ->
            val matchQ = q.isBlank() ||
                p.name.lowercase().contains(q) ||
                p.sku.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            val matchCat = selectedCategory == null || p.category == selectedCategory
            val matchLow = !onlyLowStock || p.stock <= p.minStock
            matchQ && matchCat && matchLow
        }
        when (sortBy) {
            ProductSort.NAME -> list.sortedBy { it.name.lowercase() }
            ProductSort.PRICE_LOW -> list.sortedBy { it.price }
            ProductSort.PRICE_HIGH -> list.sortedByDescending { it.price }
            ProductSort.STOCK_LOW -> list.sortedBy { it.stock }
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "পণ্য ও স্টক",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isAdminUnlocked) {
                            "মোট ${products.size} টি পণ্য • অ্যাডমিন আনলকড"
                        } else {
                            "মোট ${products.size} টি পণ্য • এডিটে অ্যাডমিন পাসওয়ার্ড লাগবে"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isAdminUnlocked) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isAdminUnlocked) {
                        IconButton(
                            onClick = onLockAdmin,
                            modifier = Modifier.testTag("products_lock_admin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockOpen,
                                contentDescription = "অ্যাডমিন লক করুন",
                                tint = SuccessGreen
                            )
                        }
                    }
                    IconButton(
                        onClick = { showStockHistorySheet = true },
                        modifier = Modifier.testTag("stock_history_button")
                    ) {
                        Icon(Icons.Default.History, contentDescription = "স্টক ইতিহাস")
                    }
                    FilledTonalButton(
                        onClick = { runOrPromptAdmin(PendingAdminProductAction.AddProduct) },
                        modifier = Modifier.testTag("add_product_button")
                    ) {
                        Icon(
                            imageVector = if (isAdminUnlocked) Icons.Default.Add else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("পণ্য যোগ", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("পণ্যের নাম, SKU বা ক্যাটাগরি খুঁজুন...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "সার্চ") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Category chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("সব ক্যাটাগরি") }
                )
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat) }
                    )
                }
            }

            // Sort & Low Stock chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = onlyLowStock,
                    onClick = { onlyLowStock = !onlyLowStock },
                    label = { Text("কম স্টক") }
                )
                ProductSort.entries.forEach { s ->
                    FilterChip(
                        selected = sortBy == s,
                        onClick = { sortBy = s },
                        label = { Text(s.labelBn) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (products.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Inventory2,
                    title = "এখনো কোনো পণ্য যোগ করা হয়নি",
                    subtitle = "আপনার পণ্যের ছবি, দাম এবং স্টক যোগ করে অর্ডার নেওয়া শুরু করুন।",
                    actionLabel = "পণ্য যোগ করুন",
                    onAction = { runOrPromptAdmin(PendingAdminProductAction.AddProduct) },
                    actionTestTag = "empty_add_product_button"
                )
            } else if (filteredProducts.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Search,
                    title = "কোনো পণ্য পাওয়া যায়নি",
                    subtitle = "সার্চ বা ফিল্টার পরিবর্তন করে আবার দেখুন।",
                    actionLabel = "ফিল্টার রিসেট",
                    onAction = {
                        searchQuery = ""
                        selectedCategory = null
                        onlyLowStock = false
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredProducts, key = { it.id }) { prod ->
                        val isLow = prod.stock <= prod.minStock
                        SodoyCard(
                            onClick = { detailProduct = prod },
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.testTag("product_card_${prod.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LocalImageThumbnail(
                                    imagePath = prod.imagePath,
                                    contentDescription = prod.name,
                                    modifier = Modifier.size(64.dp),
                                    onClick = if (!prod.imagePath.isNullOrBlank()) {
                                        { zoomImageProduct = prod }
                                    } else null
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = prod.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "SKU: ${prod.sku} • ${prod.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${FormatUtils.formatMoney(prod.price, currencySymbol)} / ${prod.unit}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (prod.discountPercent > 0) {
                                            StatusBadge(
                                                text = "${prod.discountPercent.toInt()}% ছাড়",
                                                containerColor = WarningAmberBg,
                                                contentColor = WarningAmber
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge(
                                        text = if (isLow) "কম স্টক: ${prod.stock} ${prod.unit}" else "স্টক: ${prod.stock} ${prod.unit}",
                                        containerColor = if (isLow) DueRedBg else SuccessGreenBg,
                                        contentColor = if (isLow) DueRed else SuccessGreen
                                    )
                                    if (!prod.isActive) {
                                        StatusBadge(
                                            text = "Inactive",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { runOrPromptAdmin(PendingAdminProductAction.AdjustStock(prod)) },
                                        modifier = Modifier.testTag("adjust_stock_${prod.id}")
                                    ) {
                                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("স্টক", modifier = Modifier.padding(start = 4.dp))
                                    }
                                    IconButton(
                                        onClick = { runOrPromptAdmin(PendingAdminProductAction.EditProduct(prod.id)) },
                                        modifier = Modifier.testTag("edit_product_${prod.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isAdminUnlocked) Icons.Default.Edit else Icons.Default.Lock,
                                            contentDescription = if (isAdminUnlocked) "এডিট" else "অ্যাডমিন এডিট (লক করা)"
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

    zoomImageProduct?.let { prod ->
        prod.imagePath?.let { path ->
            ProductImageZoomDialog(
                imagePath = path,
                title = prod.name,
                onDismiss = { zoomImageProduct = null }
            )
        }
    }

    detailProduct?.let { prod ->
        ProductReadOnlyDetailDialog(
            product = prod,
            currencySymbol = currencySymbol,
            isAdminUnlocked = isAdminUnlocked,
            onEditPriceClick = {
                detailProduct = null
                runOrPromptAdmin(PendingAdminProductAction.EditPrice(prod))
            },
            onFullEditClick = {
                detailProduct = null
                runOrPromptAdmin(PendingAdminProductAction.EditProduct(prod.id))
            },
            onDismiss = { detailProduct = null }
        )
    }

    quickPriceEditProduct?.let { prod ->
        AdminQuickPriceEditDialog(
            product = prod,
            currencySymbol = currencySymbol,
            onSavePrice = { newPrice, newDiscount ->
                onUpdateProductPrice(prod.id, newPrice, newDiscount)
                quickPriceEditProduct = null
            },
            onDismiss = {
                quickPriceEditProduct = null
                onLockAdmin()
            }
        )
    }

    pendingAdminAction?.let { action ->
        val subtitle = when (action) {
            is PendingAdminProductAction.AddProduct -> "নতুন পণ্য যোগ করতে অ্যাডমিন পাসওয়ার্ড দিন।"
            is PendingAdminProductAction.EditProduct -> "পণ্য এডিট ও দাম পরিবর্তন করতে অ্যাডমিন পাসওয়ার্ড দিন।"
            is PendingAdminProductAction.EditPrice -> "পণ্যের দাম পরিবর্তন করতে অ্যাডমিন পাসওয়ার্ড দিন।"
            is PendingAdminProductAction.AdjustStock -> "স্টক সমন্বয় করতে অ্যাডমিন পাসওয়ার্ড দিন।"
        }
        AdminPasswordDialog(
            subtitle = subtitle,
            onVerify = onVerifyAdminPassword,
            onUnlocked = {
                pendingAdminAction = null
                when (action) {
                    is PendingAdminProductAction.AddProduct -> onAddProduct()
                    is PendingAdminProductAction.EditProduct -> onEditProduct(action.productId)
                    is PendingAdminProductAction.EditPrice -> quickPriceEditProduct = action.product
                    is PendingAdminProductAction.AdjustStock -> stockDialogProduct = action.product
                }
            },
            onDismiss = { pendingAdminAction = null }
        )
    }

    stockDialogProduct?.let { prod ->
        StockAdjustmentDialog(
            product = prod,
            onConfirm = { delta, note ->
                onAdjustStock(prod.id, delta, note)
                stockDialogProduct = null
            },
            onDismiss = {
                stockDialogProduct = null
                onLockAdmin()
            }
        )
    }

    if (showStockHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showStockHistorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "স্টক পরিবর্তনের ইতিহাস",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (stockMovements.isEmpty()) {
                    Text("এখনো কোনো স্টক পরিবর্তনের রেকর্ড নেই।", modifier = Modifier.padding(vertical = 20.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.height(360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(stockMovements, key = { it.movement.id }) { item ->
                            val m = item.movement
                            val sign = if (m.changeQuantity >= 0) "+${m.changeQuantity}" else "${m.changeQuantity}"
                            SodoyCard(contentPadding = PaddingValues(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.product.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "${m.reason} (${m.referenceId}) • ${FormatUtils.formatDateTime(m.createdAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = sign,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (m.changeQuantity >= 0) SuccessGreen else DueRed
                                        )
                                        Text(
                                            text = "${m.previousStock} → ${m.newStock}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StockAdjustmentDialog(
    product: ProductEntity,
    onConfirm: (Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var qtyText by remember { mutableStateOf("") }
    var isAdd by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("স্টক সমন্বয় — ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("বর্তমান স্টক: ${product.stock} ${product.unit}")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isAdd,
                        onClick = { isAdd = true },
                        label = { Text("স্টক যোগ (+)") }
                    )
                    FilterChip(
                        selected = !isAdd,
                        onClick = { isAdd = false },
                        label = { Text("স্টক কমান (-)") }
                    )
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("পরিমাণ (${product.unit})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("কারণ / নোট") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toIntOrNull() ?: 0
                    if (qty > 0) {
                        val delta = if (isAdd) qty else -qty
                        onConfirm(delta, note.ifBlank { if (isAdd) "রিস্টক" else "সমন্বয়" })
                    }
                }
            ) { Text("আপডেট করুন") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
