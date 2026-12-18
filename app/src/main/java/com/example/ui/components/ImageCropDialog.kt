package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.PhotoSizeSelectLarge
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageCropDialog(
    bitmap: Bitmap,
    onDismiss: () -> Unit,
    onConfirm: (
        cropSquare: Boolean,
        zoom: Float,
        offsetFractionX: Float,
        offsetFractionY: Float,
        rotationDegrees: Int,
        maxOutputDim: Int
    ) -> Unit
) {
    var rotationDegrees by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var cropSquare by remember { mutableStateOf(true) }
    var maxOutputDim by remember { mutableIntStateOf(800) }

    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ছবি ক্রপ, রোটেট ও রিসাইজ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("crop_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.85f))
                        .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                        .pointerInput(zoom) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val sensitivity = 0.005f
                                offsetX = (offsetX + dragAmount.x * sensitivity).coerceIn(-1f, 1f)
                                offsetY = (offsetY + dragAmount.y * sensitivity).coerceIn(-1f, 1f)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = "ছবি প্রিভিউ",
                        contentScale = if (cropSquare) ContentScale.Crop else ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                rotationZ = rotationDegrees.toFloat()
                                translationX = offsetX * size.width * 0.25f
                                translationY = offsetY * size.height * 0.25f
                            }
                    )

                    // Rule-of-thirds overlay grid
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val gridColor = Color.White.copy(alpha = 0.35f)
                        drawLine(
                            color = gridColor,
                            start = Offset(size.width / 3f, 0f),
                            end = Offset(size.width / 3f, size.height),
                            strokeWidth = 1f
                        )
                        drawLine(
                            color = gridColor,
                            start = Offset(size.width * 2f / 3f, 0f),
                            end = Offset(size.width * 2f / 3f, size.height),
                            strokeWidth = 1f
                        )
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, size.height / 3f),
                            end = Offset(size.width, size.height / 3f),
                            strokeWidth = 1f
                        )
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, size.height * 2f / 3f),
                            end = Offset(size.width, size.height * 2f / 3f),
                            strokeWidth = 1f
                        )
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "জুম: ${String.format(java.util.Locale.US, "%.1f", zoom)}x (টেনে অবস্থান ঠিক করুন)",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "রোটেট: $rotationDegrees°",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 1f..3f,
                        modifier = Modifier.testTag("crop_zoom_slider")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = cropSquare,
                        onClick = { cropSquare = true },
                        label = { Text("১:১ বর্গ") },
                        leadingIcon = { Icon(Icons.Default.CropSquare, contentDescription = null) },
                        modifier = Modifier.testTag("crop_square_chip")
                    )
                    FilterChip(
                        selected = !cropSquare,
                        onClick = { cropSquare = false },
                        label = { Text("মূল অনুপাত") },
                        leadingIcon = { Icon(Icons.Default.PhotoSizeSelectLarge, contentDescription = null) },
                        modifier = Modifier.testTag("crop_original_chip")
                    )
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { rotationDegrees = (rotationDegrees + 90) % 360 },
                        modifier = Modifier.testTag("crop_rotate_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "৯০ ডিগ্রি ঘোরান")
                        Spacer(Modifier.width(4.dp))
                        Text("৯০°")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "সাইজ:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    listOf(600, 800, 1024).forEach { dim ->
                        FilterChip(
                            selected = maxOutputDim == dim,
                            onClick = { maxOutputDim = dim },
                            label = { Text("${dim}px") },
                            modifier = Modifier.testTag("crop_size_$dim")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("crop_cancel_button")
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            onConfirm(
                                cropSquare,
                                zoom,
                                offsetX,
                                offsetY,
                                rotationDegrees,
                                maxOutputDim
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("crop_confirm_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("সংরক্ষণ")
                    }
                }
            }
        }
    }
}
