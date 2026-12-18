package com.example.presentation.feature.order

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.OrderWithDetails
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.ShopEntity
import com.example.data.repository.OrderDraftLine
import com.example.domain.model.RouteDay
import com.example.domain.model.SmartShopOrderContext
import com.example.presentation.SodoyViewModel
import com.example.ui.components.AdminPasswordDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalImageThumbnail
import com.example.ui.components.ProductImageZoomDialog
import com.example.ui.components.SodoyCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DueRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewOrderScreen(
    preselectedShopId: Long?,
    editOrder: OrderWithDetails?,
    shops: List<ShopEntity>,
    products: List<ProductEntity>,
    currencySymbol: String,
    viewModel: SodoyViewModel,
    onBack: () -> Unit,
    onOrderSavedGoDetail: (Long) -> Unit
) {
    val isEditMode = editOrder != null
    val todayRouteState by viewModel.todayRouteState.collectAsStateWithLifecycle()
    val activeRep by viewModel.activeSalesRep.collectAsStateWithLifecycle()
    val adminUnlocked by viewModel.adminUnlocked.collectAsStateWithLifecycle()
    val canApplyDiscount = (activeRep?.canGiveDiscount ?: true) || adminUnlocked

    var selectedShop by remember(editOrder, preselectedShopId, shops) {
        mutableStateOf(
            when {
                editOrder != null -> editOrder.shop
                preselectedShopId != null && preselectedShopId > 0 -> shops.firstOrNull { it.id == preselectedShopId }
                else -> null
            }
        )
    }

    var showShopPickerSheet by remember { mutableStateOf(false) }
    var shopSearchQuery by remember { mutableStateOf("") }
    var smartContext by remember { mutableStateOf<SmartShopOrderContext?>(null) }

    val quantities = remember { mutableStateMapOf<Long, Int>() }
    val customPrices = remember { mutableStateMapOf<Long, Double>() }
    var extraDiscountText by remember { mutableStateOf("0") }
    var paidAmountText by remember { mutableStateOf("0") }
    var orderNote by remember { mutableStateOf("") }

    var productSearch by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var zoomProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var priceEditProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var pendingPriceEditProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var createdOrderSuccess by remember { mutableStateOf<OrderWithDetails?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(editOrder?.order?.id) {
        if (editOrder != null) {
            quantities.clear()
            customPrices.clear()
            editOrder.items.forEach { item ->
                quantities[item.productId] = item.quantity
                customPrices[item.productId] = item.unitPrice
            }
            extraDiscountText = if (editOrder.order.discountAmount > 0) editOrder.order.discountAmount.toString() else "0"
            paidAmountText = editOrder.order.paidAmount.toString()
            orderNote = editOrder.order.note
        }
    }

    LaunchedEffect(selectedShop?.id) {
        val id = selectedShop?.id
        smartContext = if (id != null) viewModel.loadSmartOrderContext(id) else null
    }

    val activeProducts = remember(products, isEditMode, quantities.toMap()) {
        products.filter { it.isActive || (quantities[it.id] ?: 0) > 0 }
    }
    val categories = remember(activeProducts) {
        activeProducts.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filteredProducts = remember(activeProducts, productSearch, selectedCategory) {
        val q = productSearch.trim().lowercase()
        activeProducts.filter { p ->
            val matchQ = q.isBlank() || p.name.lowercase().contains(q) || p.sku.lowercase().contains(q)
            val matchCat = selectedCategory == null || p.category == selectedCategory
            matchQ && matchCat
        }
    }

    val draftLines = activeProducts.mapNotNull { prod ->
        val qty = quantities[prod.id] ?: 0
        if (qty > 0) {
            OrderDraftLine(
                productId = prod.id,
                productName = prod.name,
                unit = prod.unit,
                quantity = qty,
                unitPrice = customPrices[prod.id] ?: prod.price,
                discountPercent = prod.discountPercent
            )
        } else null
    }
    val subtotal = draftLines.sumOf { it.lineTotal }
    val discountAmt = (extraDiscountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val netTotal = (subtotal - discountAmt).coerceAtLeast(0.0)
    val paidAmt = (paidAmountText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val dueAmt = (netTotal - paidAmt).coerceAtLeast(0.0)

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isEditMode) "অর্ডার এডিট (${editOrder!!.order.orderNumber})"
                        else "নতুন অর্ডার নিন"
                    )
                },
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
                // Step 1: Select Shop
                item {
                    SodoyCard(
                        onClick = if (!isEditMode) {
                            { showShopPickerSheet = true }
                        } else null,
                        modifier = Modifier.testTag("order_select_shop_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.Storefront,
                                    contentDescription = "দোকান",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = selectedShop?.name ?: "১. দোকান নির্বাচন করুন *",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (selectedShop != null) {
                                            "${selectedShop!!.ownerName} • ${RouteDay.fromName(selectedShop!!.routeName).banglaName}"
                                        } else {
                                            "ট্যাপ করে তালিকা থেকে দোকান বাছাই করুন"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (!isEditMode) {
                                TextButton(onClick = { showShopPickerSheet = true }) {
                                    Text(if (selectedShop == null) "বাছাই করুন" else "পরিবর্তন")
                                }
                            }
                        }
                    }
                }

                // Wrong-Route / Holiday Safeguard Warning
                selectedShop?.let { shop ->
                    val isWrongRoute = !todayRouteState.isHoliday &&
                        shop.routeName != todayRouteState.activeRoute.routeName
                    if (todayRouteState.isHoliday || isWrongRoute) {
                        item {
                            SodoyCard(
                                containerColor = WarningAmberBg.copy(alpha = 0.55f),
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.WarningAmber,
                                        contentDescription = "সতর্কতা",
                                        tint = WarningAmber
                                    )
                                    Text(
                                        text = if (todayRouteState.isHoliday) {
                                            "আজ ছুটির দিন (${todayRouteState.warningMessage ?: "রুট নির্ধারিত নেই"})। তবুও চাইলে অর্ডার সংরক্ষণ করা যাবে।"
                                        } else {
                                            "সতর্কতা: '${shop.name}' ${RouteDay.fromName(shop.routeName).banglaName} রুটের দোকান, কিন্তু আজকের নির্ধারিত রুট ${todayRouteState.activeRoute.banglaName} (${todayRouteState.activeRoute.routeNumber})!"
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                // Smart Ordering Banner
                smartContext?.let { smart ->
                    if (smart.previousOrder != null) {
                        item {
                            SodoyCard(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "আগের অর্ডার: ${smart.previousOrder.order.orderNumber}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${FormatUtils.formatDate(smart.previousOrder.order.createdAt)} • মোট: ${FormatUtils.formatMoney(smart.previousOrder.order.netTotal, currencySymbol)}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            smart.previousOrder.items.forEach { prevItem ->
                                                quantities[prevItem.productId] = prevItem.quantity
                                                customPrices[prevItem.productId] = prevItem.unitPrice
                                            }
                                            viewModel.emitMessage("আগের অর্ডারের পণ্য ও পরিমাণ বসানো হয়েছে")
                                        },
                                        modifier = Modifier.testTag("repeat_previous_order_button")
                                    ) {
                                        Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Repeat Previous", modifier = Modifier.padding(start = 6.dp))
                                    }
                                }
                                if (smart.frequentProducts.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "বেশি নেওয়া পণ্য (ট্যাপ করে +১ করুন):",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        smart.frequentProducts.forEach { freq ->
                                            AssistChip(
                                                onClick = {
                                                    val cur = quantities[freq.productId] ?: 0
                                                    quantities[freq.productId] = cur + 1
                                                },
                                                label = { Text("${freq.productName} (${freq.orderCount}x)") }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Product Search & Category Filter
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = productSearch,
                            onValueChange = { productSearch = it },
                            placeholder = { Text("পণ্য খুঁজুন...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "সার্চ") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("order_product_search")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("সব") }
                            )
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }
                }

                if (activeProducts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Search,
                            title = "এখনো কোনো পণ্য যোগ করা হয়নি",
                            subtitle = "অর্ডার নেওয়ার আগে পণ্য তালিকা থেকে পণ্য যোগ করুন।"
                        )
                    }
                } else {
                    items(filteredProducts, key = { it.id }) { prod ->
                        val qty = quantities[prod.id] ?: 0
                        val unitPrice = customPrices[prod.id] ?: prod.price
                        val lineNet = qty * unitPrice * (1.0 - prod.discountPercent / 100.0)
                        val lastQty = smartContext?.lastPurchasedQtyByProduct?.get(prod.id)
                        val lastPrice = smartContext?.lastPriceByProduct?.get(prod.id)

                        SodoyCard(
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.testTag("order_product_card_${prod.id}")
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
                                        { zoomProduct = prod }
                                    } else null
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = prod.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val onAttemptPriceEdit = {
                                        if (adminUnlocked) {
                                            viewModel.touchAdminSession()
                                            priceEditProduct = prod
                                        } else {
                                            pendingPriceEditProduct = prod
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.clickable(onClick = onAttemptPriceEdit)
                                    ) {
                                        Text(
                                            text = "${FormatUtils.formatMoney(unitPrice, currencySymbol)} / ${prod.unit}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            if (!adminUnlocked) {
                                                Icon(
                                                    imageVector = Icons.Default.Lock,
                                                    contentDescription = "অ্যাডমিন অনুমোদন",
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                            Text(
                                                text = "দাম এডিট",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = "স্টক: ${prod.stock} ${prod.unit}" +
                                            (if (prod.unitsPerPack > 1) " • ১ ${prod.packUnitLabel} = ${prod.unitsPerPack} ${prod.unit}" else "") +
                                            (if (prod.discountPercent > 0) " • ছাড় ${prod.discountPercent.toInt()}%" else ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (lastQty != null || lastPrice != null) {
                                        Text(
                                            text = "আগে: ${lastQty ?: 0} ${prod.unit} @ ${FormatUtils.formatMoney(lastPrice ?: prod.price, currencySymbol)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(1, 5, 10).forEach { addVal ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    quantities[prod.id] = qty + addVal
                                                }
                                        ) {
                                            Text(
                                                text = "+$addVal",
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    if (prod.unitsPerPack > 1) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    quantities[prod.id] = qty + prod.unitsPerPack
                                                }
                                        ) {
                                            Text(
                                                text = "+১ ${prod.packUnitLabel}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (qty > 0) quantities[prod.id] = qty - 1
                                        },
                                        modifier = Modifier.testTag("qty_minus_${prod.id}")
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "কমান")
                                    }
                                    Text(
                                        text = "$qty",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    IconButton(
                                        onClick = { quantities[prod.id] = qty + 1 },
                                        modifier = Modifier.testTag("qty_plus_${prod.id}")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "বাড়ান")
                                    }
                                }
                            }

                            if (qty > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (prod.unitsPerPack > 1) {
                                        val packs = qty / prod.unitsPerPack
                                        val rem = qty % prod.unitsPerPack
                                        val packInfo = buildString {
                                            if (packs > 0) append("$packs ${prod.packUnitLabel}")
                                            if (packs > 0 && rem > 0) append(" + ")
                                            if (rem > 0) append("$rem ${prod.unit}")
                                        }
                                        Text(
                                            text = packInfo,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Spacer(Modifier.size(1.dp))
                                    }
                                    Text(
                                        text = "মোট: ${FormatUtils.formatMoney(lineNet, currencySymbol)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Order Summary & Payment Section
                item {
                    SodoyCard(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = "অর্ডার হিসাব ও পেমেন্ট",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        SummaryRow("নির্বাচিত পণ্য", "${draftLines.size} আইটেম (${draftLines.sumOf { it.quantity }} পিস)")
                        SummaryRow("সাবটোটাল", FormatUtils.formatMoney(subtotal, currencySymbol))

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = extraDiscountText,
                                onValueChange = { if (canApplyDiscount) extraDiscountText = it },
                                enabled = canApplyDiscount,
                                label = {
                                    Text(if (canApplyDiscount) "অতিরিক্ত ছাড় ($currencySymbol)" else "ছাড় (অনুমতি নেই)")
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = paidAmountText,
                                onValueChange = { paidAmountText = it },
                                label = { Text("জমা টাকা ($currencySymbol)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("order_paid_input")
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(
                                onClick = { paidAmountText = netTotal.toInt().toString() },
                                label = { Text("সম্পূর্ণ পরিশোধ") }
                            )
                            AssistChip(
                                onClick = { paidAmountText = "0" },
                                label = { Text("সব বাকি") }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        SummaryRow(
                            "নিট মোট (Net Total)",
                            FormatUtils.formatMoney(netTotal, currencySymbol),
                            bold = true
                        )
                        SummaryRow(
                            "বাকি (Due)",
                            FormatUtils.formatMoney(dueAmt, currencySymbol),
                            bold = true,
                            valueColor = if (dueAmt > 0) DueRed else SuccessGreen
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = orderNote,
                            onValueChange = { orderNote = it },
                            label = { Text("অর্ডার নোট (ঐচ্ছিক)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (validationError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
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
                                val paidInput = paidAmountText.toDoubleOrNull() ?: 0.0
                                val discInput = if (canApplyDiscount) (extraDiscountText.toDoubleOrNull() ?: 0.0) else 0.0
                                when {
                                    shop == null -> validationError = "অনুগ্রহ করে দোকান নির্বাচন করুন"
                                    draftLines.isEmpty() -> validationError = "অন্তত একটি পণ্যের পরিমাণ ১ বা তার বেশি দিন"
                                    discInput < 0.0 -> validationError = "ডিসকাউন্ট ঋণাত্মক হতে পারবে না"
                                    paidInput < 0.0 -> validationError = "জমা টাকা ঋণাত্মক হতে পারবে না"
                                    paidInput > netTotal + 0.01 -> validationError = "জমা টাকা মোট বিলের চেয়ে বেশি হতে পারবে না"
                                    else -> {
                                        validationError = null
                                        if (isEditMode && editOrder != null) {
                                            viewModel.updateOrder(
                                                orderId = editOrder.order.id,
                                                newLines = draftLines,
                                                newDiscountAmount = discInput,
                                                newPaidAmount = paidInput,
                                                newNote = orderNote
                                            ) { updated ->
                                                onOrderSavedGoDetail(updated.order.id)
                                            }
                                        } else {
                                            viewModel.createOrder(
                                                shopId = shop.id,
                                                lines = draftLines,
                                                extraDiscountAmount = discInput,
                                                paidAmount = paidInput,
                                                note = orderNote
                                            ) { created ->
                                                createdOrderSuccess = created
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_order_button")
                        ) {
                            Text(if (isEditMode) "অর্ডার আপডেট করুন" else "অর্ডার সংরক্ষণ করুন")
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(32.dp)) }
            }
        }
    }

    // Shop Picker Modal Sheet
    if (showShopPickerSheet) {
        ModalBottomSheet(onDismissRequest = { showShopPickerSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("দোকান নির্বাচন করুন", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = shopSearchQuery,
                    onValueChange = { shopSearchQuery = it },
                    placeholder = { Text("দোকান, ফোন বা রুট খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val q = shopSearchQuery.trim().lowercase()
                val matchingShops = shops.filter {
                    it.isActive && (q.isBlank() || it.name.lowercase().contains(q) || it.phone.contains(q) || it.routeName.lowercase().contains(q))
                }
                LazyColumn(
                    modifier = Modifier.height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(matchingShops, key = { it.id }) { shop ->
                        SodoyCard(
                            onClick = {
                                selectedShop = shop
                                showShopPickerSheet = false
                            },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(shop.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${shop.ownerName} • ${shop.phone}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadge(
                                    text = RouteDay.fromName(shop.routeName).banglaName,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    pendingPriceEditProduct?.let { prod ->
        AdminPasswordDialog(
            subtitle = "অর্ডারে '${prod.name}'-এর দাম পরিবর্তন করতে অ্যাডমিন পাসওয়ার্ড দিন।",
            onVerify = { viewModel.verifyAdminPassword(it) },
            onUnlocked = {
                priceEditProduct = prod
                pendingPriceEditProduct = null
            },
            onDismiss = { pendingPriceEditProduct = null }
        )
    }

    priceEditProduct?.let { prod ->
        var priceInput by remember(prod.id) { mutableStateOf((customPrices[prod.id] ?: prod.price).toString()) }
        AlertDialog(
            onDismissRequest = { priceEditProduct = null },
            title = { Text("দাম পরিবর্তন — ${prod.name}") },
            text = {
                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { priceInput = it },
                    label = { Text("ইউনিট মূল্য ($currencySymbol)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val v = priceInput.toDoubleOrNull()
                    if (v != null && v > 0) {
                        customPrices[prod.id] = v
                    }
                    priceEditProduct = null
                }) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { priceEditProduct = null }) { Text("বাতিল") }
            }
        )
    }

    zoomProduct?.let { prod ->
        prod.imagePath?.let { path ->
            ProductImageZoomDialog(
                imagePath = path,
                title = prod.name,
                onDismiss = { zoomProduct = null }
            )
        }
    }

    createdOrderSuccess?.let { created ->
        AlertDialog(
            onDismissRequest = {
                createdOrderSuccess = null
                onOrderSavedGoDetail(created.order.id)
            },
            icon = {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = { Text("অর্ডার সম্পন্ন!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("অর্ডার নং: ${created.order.orderNumber}", fontWeight = FontWeight.Bold)
                    Text("দোকান: ${created.shop.name}")
                    Text("মোট বিল: ${FormatUtils.formatMoney(created.order.netTotal, currencySymbol)}")
                    Text("জমা: ${FormatUtils.formatMoney(created.order.paidAmount, currencySymbol)}")
                    Text(
                        "বাকি: ${FormatUtils.formatMoney(created.order.dueAmount, currencySymbol)}",
                        color = if (created.order.dueAmount > 0) DueRed else SuccessGreen
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.generateOrderPdf(created)
                        createdOrderSuccess = null
                        onOrderSavedGoDetail(created.order.id)
                    },
                    modifier = Modifier.testTag("generate_pdf_memo_dialog_button")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("PDF মেমো তৈরি করুন", modifier = Modifier.padding(start = 6.dp))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        createdOrderSuccess = null
                        onOrderSavedGoDetail(created.order.id)
                    }
                ) { Text("বিস্তারিত দেখুন") }
            }
        )
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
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
            color = valueColor
        )
    }
}
