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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val shops by viewModel.shops.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val visits by viewModel.shopVisits.collectAsStateWithLifecycle()
    val savedReports by viewModel.savedDailyReports.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshSavedDailyReports()
    }

    val report: DailyReport = remember(selectedEpochDay, orders, shops, payments, visits) {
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
                        Text(
                            text = "SR: ${report.salesRepName}" +
                                if (report.routeLabel.isNotBlank()) " • ${report.routeLabel}" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ReportStat("মোট অর্ডার", "${report.totalOrders} টি")
                            ReportStat("মোট নিট বিক্রি", FormatUtils.formatMoney(report.totalSales, currencySymbol), MaterialTheme.colorScheme.primary)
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

                // Top Product Highlight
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

                // Generate PDF CTA
                item {
                    Button(
                        onClick = { viewModel.generateDailyReportPdf(report) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("daily_report_pdf_cta")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Text(
                            "পণ্যভিত্তিক দৈনিক রিপোর্ট PDF তৈরি ও সংরক্ষণ",
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }

                // Product-wise Summary Table
                item {
                    SodoyCard {
                        Text(
                            text = "পণ্যভিত্তিক বিক্রয় সারসংক্ষেপ (${report.topProducts.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (report.topProducts.isEmpty()) {
                            Text(
                                text = "এই তারিখে কোনো পণ্য বিক্রি হয়নি।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("পণ্য", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f))
                                Text("পরিমাণ", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                                Text("মোট", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            report.topProducts.forEachIndexed { idx, prod ->
                                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = prod.productName,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1.4f)
                                    )
                                    Text(
                                        text = "${prod.totalQuantity} ${prod.unit}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(0.8f)
                                    )
                                    Text(
                                        text = FormatUtils.formatMoney(prod.totalAmount, currencySymbol),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Orders on Selected Date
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

                // Saved Internal Daily Report Archive
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "সংরক্ষিত পূর্ববর্তী ডেইলি রিপোর্ট (${savedReports.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (savedReports.isEmpty()) {
                    item {
                        SodoyCard {
                            Text(
                                text = "এখনো কোনো ডেইলি PDF রিপোর্ট সংরক্ষিত হয়নি। উপরের বাটনে ক্লিক করে সংরক্ষণ করুন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(savedReports, key = { it.filePath }) { saved ->
                        SodoyCard(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = saved.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "তারিখ: ${saved.dateLabel} • ${(saved.sizeBytes / 1024).coerceAtLeast(1)} KB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { viewModel.openSavedDailyReport(saved.filePath) },
                                        modifier = Modifier.testTag("open_saved_report_${saved.dateLabel}")
                                    ) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = "খুলুন", modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.reExportSavedDailyReportToDownloads(saved.filePath) },
                                        modifier = Modifier.testTag("download_saved_report_${saved.dateLabel}")
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = "ডাউনলোড করুন", modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.shareSavedDailyReport(saved.filePath) },
                                        modifier = Modifier.testTag("share_saved_report_${saved.dateLabel}")
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = "শেয়ার করুন", modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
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
