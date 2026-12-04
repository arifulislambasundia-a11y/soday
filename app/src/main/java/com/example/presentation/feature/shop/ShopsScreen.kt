package com.example.presentation.feature.shop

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ShopEntity
import com.example.domain.model.RouteDay
import com.example.domain.model.ShopStats
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalImageThumbnail
import com.example.ui.components.SodoyCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.utils.FormatUtils

private enum class ShopSortOption(val labelBn: String) {
    NAME("নাম অনুযায়ী"),
    DUE_HIGH("সর্বোচ্চ বাকি"),
    SALES_HIGH("মোট বিক্রি")
}

@Composable
fun ShopsScreen(
    shops: List<ShopEntity>,
    shopStatsMap: Map<Long, ShopStats>,
    currencySymbol: String,
    initialRouteFilter: String? = null,
    onAddShop: () -> Unit,
    onShopClick: (Long) -> Unit,
    onCreateOrderForShop: (Long) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedRoute by remember { mutableStateOf(initialRouteFilter) }
    var onlyDue by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf<Boolean?>(true) } // true=Active, null=All, false=Inactive
    var sortOption by remember { mutableStateOf(ShopSortOption.NAME) }

    val filteredShops = remember(shops, shopStatsMap, searchQuery, selectedRoute, onlyDue, activeFilter, sortOption) {
        val q = searchQuery.trim().lowercase()
        val list = shops.filter { shop ->
            val matchesQuery = q.isBlank() ||
                shop.name.lowercase().contains(q) ||
                shop.ownerName.lowercase().contains(q) ||
                shop.phone.lowercase().contains(q) ||
                shop.address.lowercase().contains(q) ||
                shop.shopCode.lowercase().contains(q)

            val matchesRoute = selectedRoute == null || shop.routeName == selectedRoute
            val matchesActive = activeFilter == null || shop.isActive == activeFilter
            val due = shopStatsMap[shop.id]?.totalDue ?: shop.openingDue
            val matchesDue = !onlyDue || due > 0.01

            matchesQuery && matchesRoute && matchesActive && matchesDue
        }
        when (sortOption) {
            ShopSortOption.NAME -> list.sortedBy { it.name.lowercase() }
            ShopSortOption.DUE_HIGH -> list.sortedByDescending { shopStatsMap[it.id]?.totalDue ?: it.openingDue }
            ShopSortOption.SALES_HIGH -> list.sortedByDescending { shopStatsMap[it.id]?.totalSales ?: 0.0 }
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
                        text = "দোকান তালিকা",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "মোট ${shops.size} টি দোকান",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onAddShop,
                    modifier = Modifier.testTag("add_shop_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("দোকান যোগ", modifier = Modifier.padding(start = 6.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("দোকান, মালিক, ফোন বা ঠিকানা খুঁজুন...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "সার্চ") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shop_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Route Filter Chips (Exact 6 routes)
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
                        onClick = {
                            selectedRoute = if (selectedRoute == day.routeName) null else day.routeName
                        },
                        label = { Text(day.banglaName) }
                    )
                }
            }

            // Secondary Filter & Sort row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = onlyDue,
                    onClick = { onlyDue = !onlyDue },
                    label = { Text("বাকি আছে") }
                )
                FilterChip(
                    selected = activeFilter == true,
                    onClick = { activeFilter = if (activeFilter == true) null else true },
                    label = { Text("সক্রিয় (Active)") }
                )
                FilterChip(
                    selected = activeFilter == false,
                    onClick = { activeFilter = if (activeFilter == false) null else false },
                    label = { Text("নিষ্ক্রিয়") }
                )
                ShopSortOption.entries.forEach { opt ->
                    FilterChip(
                        selected = sortOption == opt,
                        onClick = { sortOption = opt },
                        label = { Text(opt.labelBn) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (shops.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Storefront,
                    title = "এখনো কোনো দোকান যোগ করা হয়নি",
                    subtitle = "নতুন দোকান যোগ করে রুট অনুযায়ী অর্ডার ও বাকি হিসাব শুরু করুন।",
                    actionLabel = "দোকান যোগ করুন",
                    onAction = onAddShop,
                    actionTestTag = "empty_add_shop_button"
                )
            } else if (filteredShops.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Search,
                    title = "কোনো দোকান পাওয়া যায়নি",
                    subtitle = "আপনার সার্চ বা ফিল্টারের সাথে কোনো দোকান মেলেনি।",
                    actionLabel = "ফিল্টার রিসেট",
                    onAction = {
                        searchQuery = ""
                        selectedRoute = null
                        onlyDue = false
                        activeFilter = null
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredShops, key = { it.id }) { shop ->
                        val stats = shopStatsMap[shop.id]
                        val routeBn = RouteDay.fromName(shop.routeName).banglaName
                        val totalDue = stats?.totalDue ?: shop.openingDue

                        SodoyCard(
                            onClick = { onShopClick(shop.id) },
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.testTag("shop_card_${shop.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LocalImageThumbnail(
                                    imagePath = shop.photoPath,
                                    contentDescription = shop.name,
                                    fallbackIcon = Icons.Default.Storefront,
                                    modifier = Modifier.size(60.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = shop.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        StatusBadge(
                                            text = routeBn,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Text(
                                        text = "মালিক: ${shop.ownerName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Phone,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = shop.phone,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (shop.latitude != null && shop.longitude != null) {
                                            Icon(
                                                Icons.Default.LocationOn,
                                                contentDescription = "লোকেশন সংরক্ষিত",
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.primary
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
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusBadge(
                                        text = if (totalDue > 0) "বাকি: ${FormatUtils.formatMoney(totalDue, currencySymbol)}" else "বাকি নেই",
                                        containerColor = if (totalDue > 0) DueRedBg else SuccessGreenBg,
                                        contentColor = if (totalDue > 0) DueRed else SuccessGreen
                                    )
                                    if (!shop.isActive) {
                                        StatusBadge(
                                            text = "Inactive",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { onCreateOrderForShop(shop.id) },
                                    modifier = Modifier.testTag("shop_quick_order_${shop.id}")
                                ) {
                                    Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("অর্ডার নিন", modifier = Modifier.padding(start = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
