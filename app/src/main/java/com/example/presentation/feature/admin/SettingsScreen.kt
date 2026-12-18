package com.example.presentation.feature.admin

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RestorePage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.RouteDay
import com.example.domain.model.ThemeMode
import com.example.presentation.SodoyViewModel
import com.example.ui.components.SodoyCard
import com.example.utils.FormatUtils
import com.example.utils.NotificationHelper

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    selectedRoute: RouteDay,
    notificationsEnabled: Boolean,
    dueReminderEnabled: Boolean,
    lowStockAlertEnabled: Boolean,
    lastBackupAt: Long,
    viewModel: SodoyViewModel,
    onOpenAdminPanel: () -> Unit,
    onOpenDueCollection: () -> Unit,
    onOpenAdvancedReports: () -> Unit = {}
) {
    val context = LocalContext.current
    var showClearDemoDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.triggerLocalSummaryNotification(context)
        } else {
            viewModel.emitMessage("নোটিফিকেশন অনুমতি দেওয়া হয়নি", isError = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "সেটিংস",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Admin Panel Entry (Password Protected)
            item {
                SodoyCard(
                    onClick = onOpenAdminPanel,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.testTag("open_admin_panel_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "অ্যাডমিন প্যানেল",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Column {
                                Text(
                                    text = "অ্যাডমিন প্যানেল (Admin Panel)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "পণ্য, দোকান, রিপোর্ট, ব্যাকআপ/রিস্টোর ও ব্যবসায়িক সেটিংস (পাসওয়ার্ড সুরক্ষিত)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }

            // Theme Selection
            item {
                SodoyCard {
                    Text("থিম নির্বাচন (Light / Dark)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.labelBn) },
                                modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Active Route Selection
            item {
                SodoyCard {
                    Text("বর্তমান সক্রিয় রুট (৬ দিন)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RouteDay.ALL_ROUTES.chunked(3).forEach { rowRoutes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowRoutes.forEach { day ->
                                    FilterChip(
                                        selected = selectedRoute == day,
                                        onClick = { viewModel.selectRoute(day) },
                                        label = { Text(day.banglaName) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Offline Notifications
            item {
                SodoyCard {
                    Text("অফলাইন নোটিফিকেশন ও রিমাইন্ডার", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingSwitchRow(
                        title = "লোকাল নোটিফিকেশন",
                        subtitle = "ইন্টারনেট ছাড়াই দৈনিক বিক্রয় ও রিমাইন্ডার",
                        checked = notificationsEnabled,
                        onCheckedChange = { viewModel.setNotificationsEnabled(it) }
                    )
                    SettingSwitchRow(
                        title = "বাকি আদায় রিমাইন্ডার",
                        subtitle = "দোকানের বকেয়া টাকার সতর্কতা",
                        checked = dueReminderEnabled,
                        onCheckedChange = { viewModel.setDueReminderEnabled(it) }
                    )
                    SettingSwitchRow(
                        title = "কম স্টক সতর্কতা",
                        subtitle = "ন্যূনতম স্টকের নিচে নামলে সতর্ক করবে",
                        checked = lowStockAlertEnabled,
                        onCheckedChange = { viewModel.setLowStockAlertEnabled(it) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.triggerLocalSummaryNotification(context)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null)
                        Text("এখনই রিমাইন্ডার নোটিফিকেশন দেখুন", modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }

            // Quick Due Collection Link
            item {
                SodoyCard(onClick = onOpenDueCollection) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("বাকি আদায় ও পেমেন্ট হিস্ট্রি", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("দোকানের বকেয়া সংগ্রহ ও জমার হিসাব", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }

            // Advanced Reports Link
            item {
                SodoyCard(onClick = onOpenAdvancedReports, modifier = Modifier.testTag("settings_advanced_reports_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("উন্নত সেলস রিপোর্ট (Analytics)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("সাপ্তাহিক, মাসিক, কাস্টম তারিখ, পণ্য, দোকান ও SR রিপোর্ট", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }

            // Demo Data & Backup Info
            item {
                SodoyCard {
                    Text("ডেটা ও ডেমো ম্যানেজমেন্ট", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (lastBackupAt > 0L) "সর্বশেষ ব্যাকআপ: ${FormatUtils.formatDateTime(lastBackupAt)}"
                        else "এখনো কোনো ব্যাকআপ নেওয়া হয়নি (অ্যাডমিন প্যানেল থেকে ব্যাকআপ নিন)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showClearDemoDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("clear_demo_data_button")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Clear Demo Data", modifier = Modifier.padding(start = 4.dp))
                        }
                        OutlinedButton(
                            onClick = { viewModel.restoreDemoData() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.RestorePage, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("নমুনা যোগ", modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }

            item {
                Text(
                    text = "সদয় (Sodoy) • ১০০% অফলাইন-ফার্স্ট সেলস অ্যাপ • v1.0",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }

    if (showClearDemoDialog) {
        AlertDialog(
            onDismissRequest = { showClearDemoDialog = false },
            title = { Text("সব ডেমো/বর্তমান ডাটা মুছবেন?") },
            text = { Text("এতে সব দোকান, পণ্য, অর্ডার ও পেমেন্ট মুছে যাবে (শুধু ৬টি রুট ও সেটিংস থাকবে)। প্রয়োজনে আগে ব্যাকআপ নিন।") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showClearDemoDialog = false
                        viewModel.clearDemoData()
                    }
                ) { Text("হ্যাঁ, মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDemoDialog = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
