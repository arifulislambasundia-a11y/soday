package com.example.presentation.feature.product

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.ProductEntity
import com.example.presentation.SodoyViewModel
import com.example.ui.components.CameraXCaptureDialog
import com.example.ui.components.ImageCropDialog
import com.example.ui.components.LocalImageThumbnail
import com.example.ui.components.ProductImageZoomDialog
import com.example.ui.components.SodoyCard
import com.example.ui.theme.DueRed
import com.example.ui.theme.SuccessGreen
import com.example.utils.FormatUtils
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductFormScreen(
    productId: Long?,
    existingProduct: ProductEntity?,
    defaultDiscount: Double,
    viewModel: SodoyViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    lockOnExit: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val adminUnlocked by viewModel.adminUnlocked.collectAsStateWithLifecycle()
    val isImagePickerInProgress by viewModel.isImagePickerInProgress.collectAsStateWithLifecycle()
    val isEdit = productId != null && productId > 0 && existingProduct != null

    fun exitForm() {
        if (lockOnExit) {
            viewModel.endProtectedEditSession()
        }
        onBack()
    }

    LaunchedEffect(Unit) {
        viewModel.checkAdminSession()
    }

    BackHandler { exitForm() }

    // Hoisted ABOVE lock gate so form inputs and ActivityResultLaunchers stay registered & intact
    // across Gallery/Camera external activities and state restoration.
    var initializedForId by rememberSaveable { mutableStateOf<Long?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var sku by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("মুদি পণ্য") }
    var unit by rememberSaveable { mutableStateOf("পিস") }
    var priceText by rememberSaveable { mutableStateOf("") }
    var purchasePriceText by rememberSaveable { mutableStateOf("0") }
    var unitsPerPackText by rememberSaveable { mutableStateOf("1") }
    var packUnitLabel by rememberSaveable { mutableStateOf("কার্টন") }
    var discountText by rememberSaveable { mutableStateOf(defaultDiscount.toString()) }
    var stockText by rememberSaveable { mutableStateOf("0") }
    var minStockText by rememberSaveable { mutableStateOf("5") }
    var description by rememberSaveable { mutableStateOf("") }
    var imagePath by rememberSaveable { mutableStateOf<String?>(null) }
    var isActive by rememberSaveable { mutableStateOf(true) }

    var showCameraDialog by remember { mutableStateOf(false) }
    var cameraTempPath by rememberSaveable { mutableStateOf<String?>(null) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var editableBitmapForCrop by remember { mutableStateOf<Bitmap?>(null) }
    var showZoomDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existingProduct?.id) {
        if (existingProduct != null && initializedForId != existingProduct.id) {
            initializedForId = existingProduct.id
            name = existingProduct.name
            sku = existingProduct.sku
            category = existingProduct.category
            unit = existingProduct.unit
            priceText = existingProduct.price.toString()
            purchasePriceText = existingProduct.purchasePrice.toString()
            unitsPerPackText = existingProduct.unitsPerPack.toString()
            packUnitLabel = existingProduct.packUnitLabel
            discountText = existingProduct.discountPercent.toString()
            stockText = existingProduct.stock.toString()
            minStockText = existingProduct.minStock.toString()
            description = existingProduct.description
            imagePath = existingProduct.imagePath
            isActive = existingProduct.isActive
        }
    }

    fun handlePickedUriForCrop(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            isProcessingImage = true
            val bmp = viewModel.loadEditableBitmap(uri)
            isProcessingImage = false
            if (bmp != null) {
                editableBitmapForCrop = bmp
            } else {
                isProcessingImage = true
                val saved = viewModel.compressPickedImage(uri, isProduct = true, oldPath = imagePath)
                isProcessingImage = false
                if (saved != null) {
                    imagePath = saved
                    viewModel.emitMessage("ছবি যুক্ত করা হয়েছে")
                } else {
                    viewModel.emitMessage("ছবি পড়া বা সংরক্ষণ করা যায়নি", isError = true)
                }
            }
        }
    }

    fun handleCapturedFileForCrop(file: File) {
        scope.launch {
            isProcessingImage = true
            val bmp = viewModel.loadEditableBitmapFromFile(file)
            isProcessingImage = false
            if (bmp != null) {
                runCatching { file.delete() }
                editableBitmapForCrop = bmp
            } else {
                isProcessingImage = true
                val saved = viewModel.compressCameraFile(file, isProduct = true, oldPath = imagePath)
                isProcessingImage = false
                if (saved != null) {
                    imagePath = saved
                    viewModel.emitMessage("ক্যামেরা থেকে ছবি যুক্ত হয়েছে")
                } else {
                    viewModel.emitMessage("ক্যামেরার ছবি সংরক্ষণ করা যায়নি", isError = true)
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        viewModel.endExternalPickerSession()
        handlePickedUriForCrop(uri)
    }

    val documentImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.endExternalPickerSession()
        handlePickedUriForCrop(uri)
    }

    val systemCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.endExternalPickerSession()
        val path = cameraTempPath
        if (success && !path.isNullOrBlank()) {
            handleCapturedFileForCrop(File(path))
        }
    }

    fun launchSystemCamera() {
        val tempFile = viewModel.imageStorage.createTempCameraFile()
        cameraTempPath = tempFile.absolutePath
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
        viewModel.beginExternalPickerSession()
        runCatching { systemCameraLauncher.launch(uri) }
            .onFailure {
                viewModel.endExternalPickerSession()
                viewModel.emitMessage("ক্যামেরা অ্যাপ খোলা যায়নি", isError = true)
            }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.endExternalPickerSession()
        if (granted) {
            val file = viewModel.imageStorage.createTempCameraFile()
            cameraTempPath = file.absolutePath
            showCameraDialog = true
        } else {
            viewModel.emitMessage("ক্যামেরা অনুমতি প্রয়োজন", isError = true)
        }
    }

    if (!adminUnlocked) {
        AdminProductLockGate(
            isEdit = productId != null && productId > 0,
            onVerify = { input -> viewModel.verifyAdminPassword(input) },
            onBack = { exitForm() }
        )
        return
    }

    if (productId != null && productId > 0 && existingProduct == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("পণ্য এডিট করুন") },
                    navigationIcon = {
                        IconButton(onClick = { exitForm() }) {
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
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text("পণ্যের তথ্য লোড হচ্ছে...")
                }
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "পণ্য এডিট করুন" else "নতুন পণ্য যোগ করুন") },
                navigationIcon = {
                    IconButton(onClick = { exitForm() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    if (isEdit) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_product_button")
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "পণ্য মুছুন",
                                tint = MaterialTheme.colorScheme.error
                            )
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
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (validationError != null) {
                    SodoyCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                // Permanent Local Image + Interactive Crop/Rotate/Resize
                SodoyCard {
                    Text("পণ্যের ছবি (স্থায়ী লোকাল স্টোরেজ ও ক্রপ)", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            LocalImageThumbnail(
                                imagePath = imagePath,
                                contentDescription = name.ifBlank { "পণ্যের ছবি" },
                                modifier = Modifier.size(84.dp),
                                onClick = if (!imagePath.isNullOrBlank()) {
                                    { showZoomDialog = true }
                                } else null
                            )
                            if (isProcessingImage || isImagePickerInProgress) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.beginExternalPickerSession()
                                        runCatching {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }.onFailure {
                                            runCatching { documentImageLauncher.launch(arrayOf("image/*")) }
                                                .onFailure {
                                                    viewModel.endExternalPickerSession()
                                                    viewModel.emitMessage("গ্যালারি খোলা যায়নি", isError = true)
                                                }
                                        }
                                    },
                                    modifier = Modifier.testTag("product_pick_gallery_button")
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("গ্যালারি", modifier = Modifier.padding(start = 6.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.beginExternalPickerSession()
                                        runCatching { documentImageLauncher.launch(arrayOf("image/*")) }
                                            .onFailure {
                                                viewModel.endExternalPickerSession()
                                                viewModel.emitMessage("ফাইল পিকার খোলা যায়নি", isError = true)
                                            }
                                    },
                                    modifier = Modifier.testTag("product_pick_file_button")
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("ফাইল", modifier = Modifier.padding(start = 6.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            val file = viewModel.imageStorage.createTempCameraFile()
                                            cameraTempPath = file.absolutePath
                                            showCameraDialog = true
                                        } else {
                                            viewModel.beginExternalPickerSession()
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    modifier = Modifier.testTag("product_camera_button")
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("ক্যামেরা", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                            if (!imagePath.isNullOrBlank()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                isProcessingImage = true
                                                val bmp = viewModel.loadEditableBitmapFromFile(File(imagePath!!))
                                                isProcessingImage = false
                                                if (bmp != null) editableBitmapForCrop = bmp
                                            }
                                        },
                                        modifier = Modifier.testTag("product_recrop_image_button")
                                    ) {
                                        Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("ক্রপ/রোটেট", modifier = Modifier.padding(start = 4.dp))
                                    }
                                    TextButton(
                                        onClick = {
                                            viewModel.deleteImageFile(imagePath)
                                            imagePath = null
                                        },
                                        modifier = Modifier.testTag("product_remove_image_button")
                                    ) {
                                        Text("মুছুন", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("পণ্যের নাম *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it },
                        label = { Text("SKU / কোড *") },
                        placeholder = { Text("SDY-101") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_sku_input")
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("ক্যাটাগরি *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = purchasePriceText,
                        onValueChange = { purchasePriceText = it },
                        label = { Text("ক্রয়মূল্য (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_purchase_price_input")
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("বিক্রয় মূল্য (৳) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_price_input")
                    )
                }

                val buyP = purchasePriceText.toDoubleOrNull() ?: 0.0
                val sellP = priceText.toDoubleOrNull() ?: 0.0
                if (sellP > 0 && buyP > 0) {
                    val profit = sellP - buyP
                    val marginPct = (profit / sellP) * 100.0
                    Text(
                        text = "প্রতি ইউনিট লাভ: ${FormatUtils.formatMoney(profit)} (${String.format(java.util.Locale.US, "%.1f", marginPct)}% মার্জিন)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (profit >= 0) SuccessGreen else DueRed
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("খুচরা ইউনিট (পিস/কেজি) *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = packUnitLabel,
                        onValueChange = { packUnitLabel = it },
                        label = { Text("প্যাকেট/কার্টন নাম") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unitsPerPackText,
                        onValueChange = { unitsPerPackText = it },
                        label = { Text("প্রতি প্যাকেটে পিস") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.9f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = { Text("ছাড় (%)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = { Text("বর্তমান স্টক *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_stock_input")
                    )
                    OutlinedTextField(
                        value = minStockText,
                        onValueChange = { minStockText = it },
                        label = { Text("সর্বনিম্ন স্টক") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("বিবরণ (ঐচ্ছিক)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isActive) "অবস্থা: Active (অর্ডারযোগ্য)" else "অবস্থা: Inactive",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }

                Button(
                    onClick = {
                        val price = priceText.toDoubleOrNull()
                        val purchasePrice = purchasePriceText.toDoubleOrNull() ?: 0.0
                        val unitsPerPack = (unitsPerPackText.toIntOrNull() ?: 1).coerceAtLeast(1)
                        val discount = discountText.toDoubleOrNull() ?: 0.0
                        val stock = stockText.toIntOrNull()
                        val minStock = minStockText.toIntOrNull() ?: 5

                        when {
                            name.isBlank() -> validationError = "পণ্যের নাম লিখুন"
                            sku.isBlank() -> validationError = "প্রোডাক্ট SKU কোড লিখুন"
                            category.isBlank() -> validationError = "ক্যাটাগরি লিখুন"
                            unit.isBlank() -> validationError = "ইউনিট লিখুন"
                            purchasePrice < 0.0 -> validationError = "ক্রয়মূল্য ঋণাত্মক হতে পারবে না"
                            price == null || price <= 0.0 -> validationError = "সঠিক বিক্রয় মূল্য দিন (০-এর বেশি)"
                            discount < 0.0 || discount > 100.0 -> validationError = "ডিসকাউন্ট ০ থেকে ১০০%-এর মধ্যে দিন"
                            stock == null || stock < 0 -> validationError = "সঠিক স্টক সংখ্যা দিন"
                            minStock < 0 -> validationError = "ন্যূনতম স্টক ০ বা তার বেশি হতে হবে"
                            else -> {
                                validationError = null
                                val entity = (existingProduct ?: ProductEntity(
                                    name = "",
                                    sku = "",
                                    category = "",
                                    unit = "",
                                    price = 0.0,
                                    stock = 0
                                )).copy(
                                    name = name.trim(),
                                    sku = sku.trim().uppercase(),
                                    category = category.trim(),
                                    unit = unit.trim(),
                                    price = price,
                                    purchasePrice = purchasePrice,
                                    unitsPerPack = unitsPerPack,
                                    packUnitLabel = packUnitLabel.trim().ifBlank { "কার্টন" },
                                    discountPercent = discount,
                                    stock = stock,
                                    minStock = minStock,
                                    description = description.trim(),
                                    imagePath = imagePath,
                                    isActive = isActive
                                )
                                viewModel.saveProduct(entity) { savedId ->
                                    if (lockOnExit) {
                                        viewModel.endProtectedEditSession()
                                    }
                                    onSaved(savedId)
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_product_button")
                ) {
                    Text(if (isEdit) "পণ্য আপডেট করুন" else "পণ্য সংরক্ষণ করুন")
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    editableBitmapForCrop?.let { bmp ->
        ImageCropDialog(
            bitmap = bmp,
            onDismiss = {
                editableBitmapForCrop = null
            },
            onConfirm = { cropSquare, zoom, offsetX, offsetY, rotationDegrees, maxDim ->
                scope.launch {
                    isProcessingImage = true
                    val saved = viewModel.saveEditedImage(
                        bitmap = bmp,
                        isProduct = true,
                        cropSquare = cropSquare,
                        zoom = zoom,
                        offsetFractionX = offsetX,
                        offsetFractionY = offsetY,
                        rotationDegrees = rotationDegrees,
                        maxOutputDim = maxDim,
                        oldPath = imagePath
                    )
                    isProcessingImage = false
                    editableBitmapForCrop = null
                    if (saved != null) {
                        imagePath = saved
                        viewModel.emitMessage("ছবি স্থায়ীভাবে সংরক্ষিত হয়েছে")
                    } else {
                        viewModel.emitMessage("ছবি সংরক্ষণ করা যায়নি", isError = true)
                    }
                }
            }
        )
    }

    if (showCameraDialog && cameraTempPath != null) {
        CameraXCaptureDialog(
            outputFile = File(cameraTempPath!!),
            onCaptured = { file ->
                showCameraDialog = false
                handleCapturedFileForCrop(file)
            },
            onFallbackToSystemCamera = {
                showCameraDialog = false
                launchSystemCamera()
            },
            onError = { msg ->
                showCameraDialog = false
                viewModel.emitMessage(msg, isError = true)
            },
            onDismiss = { showCameraDialog = false }
        )
    }

    if (showZoomDialog && !imagePath.isNullOrBlank()) {
        ProductImageZoomDialog(
            imagePath = imagePath!!,
            title = name.ifBlank { "পণ্যের ছবি" },
            onDismiss = { showZoomDialog = false }
        )
    }

    if (showDeleteConfirm && existingProduct != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("পণ্য মুছে ফেলবেন?") },
            text = { Text("${existingProduct.name} মুছে ফেলা হবে (যদি কোনো অর্ডারে ব্যবহার না হয়ে থাকে)।") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteProduct(existingProduct) {
                            if (lockOnExit) {
                                viewModel.endProtectedEditSession()
                            }
                            onBack()
                        }
                    }
                ) { Text("মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("বাতিল") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminProductLockGate(
    isEdit: Boolean,
    onVerify: (String) -> Boolean,
    onBack: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "পণ্য এডিট (লক করা)" else "নতুন পণ্য (লক করা)") },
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
                .padding(innerPadding)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            SodoyCard(modifier = Modifier.widthIn(max = 420.dp)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "অ্যাডমিন অনুমোদন প্রয়োজন",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "পণ্য যোগ, এডিট বা দাম পরিবর্তন করতে অ্যাডমিন পাসওয়ার্ড দিন।",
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
                            .testTag("product_admin_password_input")
                    )
                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(
                        onClick = {
                            if (!onVerify(password)) {
                                errorMsg = "পাসওয়ার্ড সঠিক নয়। আবার চেষ্টা করুন।"
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("product_admin_unlock_button")
                    ) {
                        Text("আনলক করুন")
                    }
                }
            }
        }
    }
}
