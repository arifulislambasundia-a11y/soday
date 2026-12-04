package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale

private data class MapPresetCity(val nameBn: String, val lat: Double, val lng: Double)

private val BD_PRESETS = listOf(
    MapPresetCity("ঢাকা কেন্দ্র", 23.8103, 90.4125),
    MapPresetCity("মিরপুর", 23.8069, 90.3687),
    MapPresetCity("উত্তরা", 23.8759, 90.3795),
    MapPresetCity("চট্টগ্রাম", 22.3569, 91.7832),
    MapPresetCity("সিলেট", 24.8949, 91.8687),
    MapPresetCity("রাজশাহী", 24.3745, 88.6042),
    MapPresetCity("খুলনা", 22.8456, 89.5403),
    MapPresetCity("বরিশাল", 22.7010, 90.3535)
)

@Composable
fun OfflineMapPickerDialog(
    initialLat: Double?,
    initialLng: Double?,
    onConfirm: (Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    // Bangladesh bounding box: Lat 20.6..26.7, Lng 88.0..92.7
    val minLat = 20.6
    val maxLat = 26.7
    val minLng = 88.0
    val maxLng = 92.7

    var selectedLat by remember { mutableDoubleStateOf(initialLat ?: 23.8103) }
    var selectedLng by remember { mutableDoubleStateOf(initialLng ?: 90.4125) }
    var latText by remember { mutableStateOf(String.format(Locale.US, "%.5f", selectedLat)) }
    var lngText by remember { mutableStateOf(String.format(Locale.US, "%.5f", selectedLng)) }

    fun updateCoords(lat: Double, lng: Double) {
        selectedLat = lat.coerceIn(-89.9, 89.9)
        selectedLng = lng.coerceIn(-179.9, 179.9)
        latText = String.format(Locale.US, "%.5f", selectedLat)
        lngText = String.format(Locale.US, "%.5f", selectedLng)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ম্যাপ থেকে লোকেশন নির্বাচন",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "অফলাইন ম্যাপ গ্রিডে ট্যাপ করুন অথবা শহর বাছাই করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                // Quick BD location presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BD_PRESETS.forEach { city ->
                        AssistChip(
                            onClick = { updateCoords(city.lat, city.lng) },
                            label = { Text(city.nameBn) }
                        )
                    }
                }

                // Interactive offline coordinate map canvas
                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                val primaryColor = MaterialTheme.colorScheme.primary
                val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgColor)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val normX = (offset.x / size.width).coerceIn(0f, 1f)
                                val normY = (offset.y / size.height).coerceIn(0f, 1f)
                                val newLng = minLng + normX * (maxLng - minLng)
                                val newLat = maxLat - normY * (maxLat - minLat)
                                updateCoords(newLat, newLng)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Draw coordinate grid lines
                        val cols = 6
                        val rows = 6
                        for (i in 1 until cols) {
                            val x = size.width * i / cols
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                        }
                        for (j in 1 until rows) {
                            val y = size.height * j / rows
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                        }

                        // Map pin location
                        val normX = ((selectedLng - minLng) / (maxLng - minLng)).toFloat().coerceIn(0.05f, 0.95f)
                        val normY = ((maxLat - selectedLat) / (maxLat - minLat)).toFloat().coerceIn(0.05f, 0.95f)
                        val px = size.width * normX
                        val py = size.height * normY

                        drawCircle(
                            color = primaryColor.copy(alpha = 0.2f),
                            radius = 24.dp.toPx(),
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = primaryColor,
                            radius = 10.dp.toPx(),
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 4.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.4f", selectedLat)}, ${String.format(Locale.US, "%.4f", selectedLng)}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                // Exact coordinate inputs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = {
                            latText = it
                            it.toDoubleOrNull()?.let { v -> selectedLat = v }
                        },
                        label = { Text("Latitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = {
                            lngText = it
                            it.toDoubleOrNull()?.let { v -> selectedLng = v }
                        },
                        label = { Text("Longitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = { onConfirm(selectedLat, selectedLng) },
                        modifier = Modifier.testTag("confirm_map_location_button")
                    ) {
                        Text("লোকেশন নিশ্চিত করুন")
                    }
                }
            }
        }
    }
}
