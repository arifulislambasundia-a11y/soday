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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.presentation.SodoyViewModel
import com.example.ui.components.SodoyCard
import com.example.ui.theme.DueRed
import com.example.ui.theme.SuccessGreen
import com.example.utils.FormatUtils
import java.util.Calendar

private enum class PeriodPreset(val labelBn: String) {
    WEEKLY("সাপ্তাহিক (৭ দিন)"),
    MONTHLY("এই মাস"),
    CUSTOM("তারিখ সীমা")
}

private enum class ReportDimension(val labelBn: String, val code: String) {
    PRODUCT("পণ্যভিত্তিক", "PRODUCT"),
    SHOP("দোকানভিত্তিক", "SHOP"),
    ROUTE("রুটভিত্তিক", "ROUTE"),
    SR("SR ভিত্তিক", "SR")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedReportsScreen(
    currencySymbol: String,
    viewModel: SodoyViewModel,
    onBack: () -> Unit
) {
    val todayEpoch = remember { FormatUtils.todayEpochDay() }
    val monthStartEpoch = remember {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        FormatUtils.epochDayFromMillis(cal.timeInMillis)
    }

    var selectedPreset by remember { mutableStateOf(PeriodPreset.WEEKLY) }
    var selectedDimension by remember { mutableStateOf(ReportDimension.PRODUCT) }
    var customStartEpoch by remember { mutableLongStateOf(todayEpoch - 6L) }
    var customEndEpoch by remember { mutableLongStateOf(todayEpoch) }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val shops by viewModel.shops.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val visits by viewModel.shopVisits.collectAsStateWithLifecycle()

    val (startDay, endDay, rangeTitle) = remember(selectedPreset, customStartEpoch, customEndEpoch) {
        when (selectedPreset) {
            PeriodPreset.WEEKLY -> Triple(todayEpoch - 6L, todayEpoch, "সাপ্তাহিক সেলস রিপোর্ট (গত ৭ দিন)")
            PeriodPreset.MONTHLY -> Triple(monthStartEpoch, todayEpoch, "মাসিক সেলস রিপোর্ট (চলতি মাস)")
            PeriodPreset.CUSTOM -> {
                val s = minOf(customStartEpoch, customEndEpoch)
                val e = maxOf(customStartEpoch, customEndEpoch)
                Triple(s, e, "কাস্টম তারিখ সেলস রিপোর্ট")
            }
        }
    }

    val report = remember(rangeTitle, startDay, endDay, orders, shops, payments, visits) {
        viewModel.getPeriodReport(rangeTitle, startDay, endDay)
    }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("উন্নত সেলস রিপোর্ট ও বিশ্লেষণ") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.generatePeriodReportPdf(report, selectedDimension.code) },
                        modifier = Modifier.testTag("export_period_report_pdf_button")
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
                // Time Preset Filter
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("সময়কাল নির্বাচন করুন", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PeriodPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = selectedPreset == preset,
                                    onClick = { selectedPreset = preset },
                                    label = { Text(preset.labelBn) },
                                    modifier = Modifier.testTag("period_preset_${preset.name}")
                                )
                            }
                        }

                        if (selectedPreset == PeriodPreset.CUSTOM) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { pickingStartDate = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.DateRange, contentDescription = null)
                                    Text("শুরু: ${FormatUtils.formatEpochDay(customStartEpoch)}", modifier = Modifier.padding(start = 6.dp))
                                }
                                OutlinedButton(
                                    onClick = { pickingEndDate = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.DateRange, contentDescription = null)
                                    Text("শেষ: ${FormatUtils.formatEpochDay(customEndEpoch)}", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                }

                // Period KPI Card
                item {
                    SodoyCard {
                        Text(
                            text = "${FormatUtils.formatEpochDay(report.startEpochDay)} — ${FormatUtils.formatEpochDay(report.endEpochDay)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            PeriodStatCol("মোট অর্ডার", "${report.totalOrders} টি")
                            PeriodStatCol("নিট বিক্রি", FormatUtils.formatMoney(report.totalSales, currencySymbol), MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            PeriodStatCol("মোট আদায়", FormatUtils.formatMoney(report.totalCollection, currencySymbol), SuccessGreen)
                            PeriodStatCol("মোট বাকি", FormatUtils.formatMoney(report.totalDue, currencySymbol), DueRed)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            PeriodStatCol("ভিজিট/সক্রিয় দোকান", "${report.visitedShopsCount} টি")
                            PeriodStatCol("মোট ইউনিট", "${report.totalProductQuantity}")
                        }
                    }
                }

                // Dimension Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("রিপোর্টের ধরন", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReportDimension.entries.forEach { dim ->
                                FilterChip(
                                    selected = selectedDimension == dim,
                                    onClick = { selectedDimension = dim },
                                    label = { Text(dim.labelBn) },
                                    modifier = Modifier.testTag("report_dim_${dim.code}")
                                )
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = { viewModel.generatePeriodReportPdf(report, selectedDimension.code) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("advanced_report_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Text(
                            "${selectedDimension.labelBn} রিপোর্ট PDF এক্সপোর্ট",
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }

                // Dimension List
                when (selectedDimension) {
                    ReportDimension.PRODUCT -> {
                        if (report.productSummaries.isEmpty()) {
                            item { EmptyReportPlaceholder() }
                        } else {
                            items(report.productSummaries, key = { it.productId }) { p ->
                                SodoyCard(contentPadding = PaddingValues(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.productName, fontWeight = FontWeight.Bold)
                                            Text(
                                                "পরিমাণ: ${p.totalQuantity} ${p.unit} • ছাড়: ${FormatUtils.formatMoney(p.discountAmount, currencySymbol)}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Text(
                                            text = FormatUtils.formatMoney(p.totalAmount, currencySymbol),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    ReportDimension.SHOP -> {
                        if (report.shopSummaries.isEmpty()) {
                            item { EmptyReportPlaceholder() }
                        } else {
                            items(report.shopSummaries, key = { it.shopId }) { s ->
                                SodoyCard(contentPadding = PaddingValues(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.shopName, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${s.routeName} • অর্ডার: ${s.orderCount} টি",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                FormatUtils.formatMoney(s.totalSales, currencySymbol),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                "বাকি: ${FormatUtils.formatMoney(s.totalDue, currencySymbol)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (s.totalDue > 0) DueRed else SuccessGreen
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    ReportDimension.ROUTE -> {
                        items(report.routeSummaries, key = { it.routeName }) { r ->
                            SodoyCard(contentPadding = PaddingValues(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${r.routeNumber}: ${r.banglaName} (${r.routeName})", fontWeight = FontWeight.Bold)
                                        Text("দোকান: ${r.shopCount} • অর্ডার: ${r.orderCount}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            FormatUtils.formatMoney(r.totalSales, currencySymbol),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            "বাকি: ${FormatUtils.formatMoney(r.totalDue, currencySymbol)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (r.totalDue > 0) DueRed else SuccessGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                    ReportDimension.SR -> {
                        if (report.srSummaries.isEmpty()) {
                            item { EmptyReportPlaceholder() }
                        } else {
                            items(report.srSummaries, key = { it.srName }) { sr ->
                                SodoyCard(contentPadding = PaddingValues(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(sr.srName, fontWeight = FontWeight.Bold)
                                            Text(
                                                "অর্ডার: ${sr.orderCount} টি • দোকান: ${sr.visitedShopsCount} টি",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                FormatUtils.formatMoney(sr.totalSales, currencySymbol),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                "আদায়: ${FormatUtils.formatMoney(sr.totalPaid, currencySymbol)}",
                                                style = MaterialTheme.typography.labelSmall,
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
    }

    if (pickingStartDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = FormatUtils.millisFromEpochDay(customStartEpoch))
        DatePickerDialog(
            onDismissRequest = { pickingStartDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { customStartEpoch = FormatUtils.epochDayFromMillis(it) }
                    pickingStartDate = false
                }) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { pickingStartDate = false }) { Text("বাতিল") }
            }
        ) { DatePicker(state = state) }
    }

    if (pickingEndDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = FormatUtils.millisFromEpochDay(customEndEpoch))
        DatePickerDialog(
            onDismissRequest = { pickingEndDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { customEndEpoch = FormatUtils.epochDayFromMillis(it) }
                    pickingEndDate = false
                }) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { pickingEndDate = false }) { Text("বাতিল") }
            }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun EmptyReportPlaceholder() {
    SodoyCard {
        Text(
            text = "নির্বাচিত সময়কালে কোনো বিক্রয় তথ্য পাওয়া যায়নি।",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun PeriodStatCol(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    }
}
