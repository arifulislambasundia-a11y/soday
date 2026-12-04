package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ProductEntity
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.utils.FormatUtils

@Composable
fun AdminPasswordDialog(
    title: String = "অ্যাডমিন পাসওয়ার্ড প্রয়োজন",
    subtitle: String = "পণ্য বা দাম পরিবর্তন করতে অ্যাডমিন পাসওয়ার্ড দিন।",
    onVerify: (String) -> Boolean,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMsg = null
                    },
                    label = { Text("অ্যাডমিন পাসওয়ার্ড") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "পাসওয়ার্ড দেখুন/লুকান"
                            )
                        }
                    },
                    isError = errorMsg != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_dialog_password_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onVerify(password)) {
                        onUnlocked()
                    } else {
                        errorMsg = "পাসওয়ার্ড সঠিক নয়। আবার চেষ্টা করুন।"
                    }
                },
                modifier = Modifier.testTag("admin_dialog_unlock_button")
            ) {
                Text("আনলক করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
fun AdminQuickPriceEditDialog(
    product: ProductEntity,
    currencySymbol: String,
    onSavePrice: (Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    var priceText by remember(product.id) { mutableStateOf(product.price.toString()) }
    var discountText by remember(product.id) { mutableStateOf(product.discountPercent.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.PriceChange,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("দাম এডিট — ${product.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "বর্তমান মূল্য: ${FormatUtils.formatMoney(product.price, currencySymbol)} / ${product.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it
                        errorMsg = null
                    },
                    label = { Text("নতুন বিক্রয় মূল্য ($currencySymbol) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_price_input")
                )
                OutlinedTextField(
                    value = discountText,
                    onValueChange = {
                        discountText = it
                        errorMsg = null
                    },
                    label = { Text("ছাড় (%)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_discount_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull()
                    val discount = discountText.toDoubleOrNull() ?: 0.0
                    when {
                        price == null || price <= 0.0 -> errorMsg = "সঠিক দাম দিন (০-এর বেশি)"
                        discount < 0.0 || discount > 100.0 -> errorMsg = "ছাড় ০ থেকে ১০০%-এর মধ্যে হতে হবে"
                        else -> onSavePrice(price, discount)
                    }
                },
                modifier = Modifier.testTag("save_quick_price_button")
            ) {
                Text("দাম আপডেট করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
fun ProductReadOnlyDetailDialog(
    product: ProductEntity,
    currencySymbol: String,
    isAdminUnlocked: Boolean,
    onEditPriceClick: () -> Unit,
    onFullEditClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val isLow = product.stock <= product.minStock
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(product.name, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LocalImageThumbnail(
                        imagePath = product.imagePath,
                        contentDescription = product.name,
                        modifier = Modifier.size(68.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "SKU: ${product.sku}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "ক্যাটাগরি: ${product.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${FormatUtils.formatMoney(product.price, currencySymbol)} / ${product.unit}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(
                        text = if (isLow) "কম স্টক: ${product.stock} ${product.unit}" else "স্টক: ${product.stock} ${product.unit}",
                        containerColor = if (isLow) DueRedBg else SuccessGreenBg,
                        contentColor = if (isLow) DueRed else SuccessGreen
                    )
                    if (product.discountPercent > 0) {
                        StatusBadge(
                            text = "${product.discountPercent.toInt()}% ছাড়",
                            containerColor = WarningAmberBg,
                            contentColor = WarningAmber
                        )
                    }
                }

                if (product.description.isNotBlank()) {
                    Text(
                        text = product.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onEditPriceClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_edit_price_button")
                    ) {
                        Icon(
                            imageVector = if (isAdminUnlocked) Icons.Default.PriceChange else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("দাম এডিট", modifier = Modifier.padding(start = 6.dp), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onFullEditClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_full_edit_button")
                    ) {
                        Icon(
                            imageVector = if (isAdminUnlocked) Icons.Default.Edit else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("পণ্য এডিট", modifier = Modifier.padding(start = 6.dp), maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("বন্ধ করুন")
            }
        }
    )
}
