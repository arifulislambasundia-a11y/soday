package com.example.presentation.feature.report

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.RouteDay
import com.example.domain.model.SalesChartPoint
import com.example.presentation.SodoyViewModel
import com.example.ui.components.SalesBarChart
import com.example.ui.components.SodoyCard
import com.example.ui.theme.DueRed
import com.example.ui.theme.SuccessGreen
import com.example.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteReportScreen(
    initialRoute: RouteDay,
    currencySymbol: String,
    viewModel: SodoyViewModel,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedRoute by remember { mutableStateOf(initialRoute) }

    val allRouteReports = remember(viewModel.shops.value, viewModel.orders.value, viewModel.payments.value) {
        RouteDay.ALL_ROUTES.map { viewModel.getRouteReport(it) }
    }
    val currentReport = remember(selectedRoute, allRouteReports) {
        allRouteReports.first { it.routeName == selectedRoute.routeName }
    }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("রুট রিপোর্ট ও তুলনা") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    if (selectedTab == 0) {
                        IconButton(
                            onClick = { viewModel.generateRouteReportPdf(currentReport) },
                            modifier = Modifier.testTag("export_route_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF এক্সপোর্ট")
                        }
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
                        onClick = { selectedTab = 0 },
                        text = { Text("রুট রিপোর্ট") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("রুট তুলনা (৬ দিন)") }
                    )
                }

                if (selectedTab == 0) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RouteDay.ALL_ROUTES.forEach { day ->
                                    FilterChip(
                                        selected = selectedRoute == day,
                                        onClick = { selectedRoute = day },
                                        label = { Text("${day.banglaName} (${day.routeName})") }
                                    )
                                }
                            }
                        }

                        item {
                            SodoyCard {
                                Text(
                                    text = "${currentReport.banglaName} (${currentReport.routeName}) রিপোর্ট",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    MetricItem("মোট দোকান", "${currentReport.totalShops} টি")
                                    MetricItem("মোট অর্ডার", "${currentReport.totalOrders} টি")
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    MetricItem("মোট বিক্রি", FormatUtils.formatMoney(currentReport.totalSales, currencySymbol), MaterialTheme.colorScheme.primary)
                                    MetricItem("মোট আদায়", FormatUtils.formatMoney(currentReport.totalCollection, currencySymbol), SuccessGreen)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    MetricItem("মোট বাকি", FormatUtils.formatMoney(currentReport.totalDue, currencySymbol), DueRed)
                                    MetricItem("গড় অর্ডার মূল্য", FormatUtils.formatMoney(currentReport.averageOrderValue, currencySymbol))
                                }
                            }
                        }

                        item {
                            Button(
                                onClick = { viewModel.generateRouteReportPdf(currentReport) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                Text("${currentReport.banglaName} রিপোর্ট PDF", modifier = Modifier.padding(start = 8.dp))
                            }
                        }

                        item {
                            Text(
                                text = "শীর্ষ পণ্যসমূহ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (currentReport.topProducts.isEmpty()) {
                            item {
                                SodoyCard {
                                    Text("এই রুটে এখনো কোনো অর্ডার হয়নি।", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        } else {
                            items(currentReport.topProducts) { prod ->
                                SodoyCard(contentPadding = PaddingValues(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(prod.productName, fontWeight = FontWeight.SemiBold)
                                            Text("পরিমাণ: ${prod.totalQuantity} ${prod.unit}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            text = FormatUtils.formatMoney(prod.totalAmount, currencySymbol),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Route Comparison Tab
                    val chartPoints = allRouteReports.map {
                        SalesChartPoint(label = it.banglaName.take(3), amount = it.totalSales)
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            SodoyCard {
                                Text(
                                    text = "শনিবার — বৃহস্পতিবার বিক্রি তুলনা",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                SalesBarChart(points = chartPoints, currencySymbol = currencySymbol)
                            }
                        }

                        items(allRouteReports, key = { it.routeName }) { rep ->
                            SodoyCard(
                                onClick = {
                                    selectedRoute = RouteDay.fromName(rep.routeName)
                                    selectedTab = 0
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${rep.banglaName} (${rep.routeName})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${rep.totalShops} দোকান • ${rep.totalOrders} অর্ডার", style = MaterialTheme.typography.labelMedium)
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("বিক্রি: ${FormatUtils.formatMoney(rep.totalSales, currencySymbol)}", fontWeight = FontWeight.SemiBold)
                                    Text("আদায়: ${FormatUtils.formatMoney(rep.totalCollection, currencySymbol)}", color = SuccessGreen)
                                    Text("বাকি: ${FormatUtils.formatMoney(rep.totalDue, currencySymbol)}", color = DueRed)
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
private fun MetricItem(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    }
}
