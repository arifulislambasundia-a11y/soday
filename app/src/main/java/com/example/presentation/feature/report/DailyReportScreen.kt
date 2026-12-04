package com.example.presentation.feature.report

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.DailyReport
import com.example.presentation.SodoyViewModel
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.SodoyCard
import com.example.ui.theme.DueRed
import com.example.ui.theme.SuccessGreen
import com.example.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyReportScreen(
    currencySymbol: String,
    viewModel: SodoyViewModel,
    onBack: () -> Unit,
    onOrderClick: (Long) -> Unit
) {
    var selectedEpochDay by remember { mutableLongStateOf(FormatUtils.todayEpochDay()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val report: DailyReport = remember(selectedEpochDay, viewModel.orders.value, viewModel.shops.value, viewModel.payments.value) {
        viewModel.getDailyReport(selectedEpochDay)
    }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("দৈনিক সেলস রিপোর্ট") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.generateDailyReportPdf(report) },
                        modifier = Modifier.testTag("export_daily_report_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF এক্সপোর্ট")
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
                // Date switcher
                item {
                    SodoyCard(contentPadding = PaddingValues(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { selectedEpochDay -= 1 }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "আগের দিন")
                            }
                            TextButton(onClick = { showDatePicker = true }) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null)
                                Text(
                                    text = FormatUtils.formatEpochDay(selectedEpochDay),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                            IconButton(onClick = { selectedEpochDay += 1 }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "পরের দিন")
                            }
                        }
                    }
                }

                // Metrics
                item {
                    SodoyCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ReportStat("মোট অর্ডার", "${report.totalOrders} টি")
                            ReportStat("মোট বিক্রি", FormatUtils.formatMoney(report.totalSales, currencySymbol), MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ReportStat("মোট জমা", FormatUtils.formatMoney(report.totalPaid, currencySymbol), SuccessGreen)
                            ReportStat("মোট বাকি", FormatUtils.formatMoney(report.totalDue, currencySymbol), DueRed)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ReportStat("ভিজিট / মোট দোকান", "${report.visitedShops} / ${report.totalShops}")
                            ReportStat("পণ্যের পরিমাণ", "${report.totalProductQuantity} ইউনিট")
                        }
                    }
                }

                // Top Product
                report.topProduct?.let { top ->
                    item {
                        SodoyCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
                            Text("আজকের শীর্ষ বিক্রিত পণ্য", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(top.productName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "পরিমাণ: ${top.totalQuantity} ${top.unit} • বিক্রি: ${FormatUtils.formatMoney(top.totalAmount, currencySymbol)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = { viewModel.generateDailyReportPdf(report) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("daily_report_pdf_cta")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Text("দৈনিক রিপোর্ট PDF হিসেবে সেভ / শেয়ার", modifier = Modifier.padding(start = 8.dp))
                    }
                }

                item {
                    Text(
                        text = "এই দিনের অর্ডারসমূহ (${report.orders.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (report.orders.isEmpty()) {
                    item {
                        SodoyCard {
                            Text("নির্বাচিত তারিখে কোনো অর্ডার পাওয়া যায়নি।", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    items(report.orders, key = { it.order.id }) { ow ->
                        SodoyCard(onClick = { onOrderClick(ow.order.id) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${ow.order.orderNumber} • ${ow.shop.name}", fontWeight = FontWeight.Bold)
                                    Text(
                                        "মোট: ${FormatUtils.formatMoney(ow.order.netTotal, currencySymbol)} | জমা: ${FormatUtils.formatMoney(ow.order.paidAmount, currencySymbol)} | বাকি: ${FormatUtils.formatMoney(ow.order.dueAmount, currencySymbol)}",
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

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = FormatUtils.millisFromEpochDay(selectedEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            selectedEpochDay = FormatUtils.epochDayFromMillis(it)
                        }
                        showDatePicker = false
                    }
                ) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("বাতিল") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun ReportStat(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    }
}
