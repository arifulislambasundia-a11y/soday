package com.example.presentation.feature.shop

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.local.entity.ShopEntity
import com.example.domain.model.RouteDay
import com.example.presentation.SodoyViewModel
import com.example.ui.components.CameraXCaptureDialog
import com.example.ui.components.LocalImageThumbnail
import com.example.ui.components.OfflineMapPickerDialog
import com.example.ui.components.SodoyCard
import com.example.utils.FormatUtils
import com.example.utils.LocationHelper
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShopFormScreen(
    shopId: Long?,
    existingShop: ShopEntity?,
    viewModel: SodoyViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEdit = shopId != null && shopId > 0 && existingShop != null

    var initializedForId by rememberSaveable { mutableStateOf<Long?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var ownerName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var altPhone by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var selectedRouteName by rememberSaveable { mutableStateOf(viewModel.selectedRoute.value.routeName) }
    var openingDueText by rememberSaveable { mutableStateOf("0") }
    var notes by rememberSaveable { mutableStateOf("") }
    var isActive by rememberSaveable { mutableStateOf(true) }
    var latitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var longitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedRoute = RouteDay.fromName(selectedRouteName)

    var routeExpanded by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }
    var showCameraDialog by remember { mutableStateOf(false) }
    var cameraTempPath by rememberSaveable { mutableStateOf<String?>(null) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var fetchingLocation by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existingShop?.id) {
        if (existingShop != null && initializedForId != existingShop.id) {
            initializedForId = existingShop.id
            name = existingShop.name
            ownerName = existingShop.ownerName
            phone = existingShop.phone
            altPhone = existingShop.altPhone
            address = existingShop.address
            selectedRouteName = existingShop.routeName
            openingDueText = existingShop.openingDue.toString()
            notes = existingShop.notes
            isActive = existingShop.isActive
            latitude = existingShop.latitude
            longitude = existingShop.longitude
            photoPath = existingShop.photoPath
        }
    }

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            isProcessingImage = true
            val saved = viewModel.compressPickedImage(uri, isProduct = false, oldPath = photoPath)
            isProcessingImage = false
            if (saved != null) {
                photoPath = saved
                viewModel.emitMessage("ছবি যুক্ত করা হয়েছে")
            } else {
                viewModel.emitMessage("ছবি প্রসেস করা যায়নি", isError = true)
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        viewModel.endExternalPickerSession()
        handlePickedUri(uri)
    }

    val documentImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.endExternalPickerSession()
        handlePickedUri(uri)
    }

    val systemCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.endExternalPickerSession()
        val path = cameraTempPath
        if (success && !path.isNullOrBlank()) {
            scope.launch {
                isProcessingImage = true
                val saved = viewModel.compressCameraFile(File(path), isProduct = false, oldPath = photoPath)
                isProcessingImage = false
                if (saved != null) {
                    photoPath = saved
                    viewModel.emitMessage("ক্যামেরা থেকে ছবি যুক্ত হয়েছে")
                } else {
                    viewModel.emitMessage("ক্যামেরার ছবি সংরক্ষণ করা যায়নি", isError = true)
                }
            }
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

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        viewModel.endExternalPickerSession()
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                fetchingLocation = true
                val coords = LocationHelper.getCurrentLocation(context)
                fetchingLocation = false
                if (coords != null) {
                    latitude = coords.latitude
                    longitude = coords.longitude
                    viewModel.emitMessage("বর্তমান GPS লোকেশন সংরক্ষিত হয়েছে")
                } else {
                    viewModel.emitMessage("GPS সিগন্যাল পাওয়া যায়নি — ম্যাপ থেকে নির্বাচন করুন", isError = true)
                }
            }
        } else {
            viewModel.emitMessage("লোকেশন অনুমতি দেওয়া হয়নি", isError = true)
        }
    }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "দোকান এডিট করুন" else "নতুন দোকান যোগ করুন") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    if (isEdit) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_shop_button")
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "দোকান মুছুন",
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

                // Shop Photo Optional
                SodoyCard {
                    Text("দোকানের ছবি (ঐচ্ছিক)", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            LocalImageThumbnail(
                                imagePath = photoPath,
                                contentDescription = "দোকানের ছবি",
                                fallbackIcon = Icons.Default.Storefront,
                                modifier = Modifier.size(72.dp)
                            )
                            if (isProcessingImage) {
                                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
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
                                    }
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
                                    }
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("ফাইল", modifier = Modifier.padding(start = 6.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) {
                                            val file = viewModel.imageStorage.createTempCameraFile()
                                            cameraTempPath = file.absolutePath
                                            showCameraDialog = true
                                        } else {
                                            viewModel.beginExternalPickerSession()
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("ক্যামেরা", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                            if (!photoPath.isNullOrBlank()) {
                                TextButton(
                                    onClick = {
                                        viewModel.deleteImageFile(photoPath)
                                        photoPath = null
                                    }
                                ) {
                                    Text("ছবি সরান", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("দোকানের নাম *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_name_input")
                )

                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("মালিকের নাম *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_owner_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("মোবাইল নম্বর *") },
                        placeholder = { Text("017XXXXXXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shop_phone_input")
                    )
                    OutlinedTextField(
                        value = altPhone,
                        onValueChange = { altPhone = it },
                        label = { Text("বিকল্প নম্বর") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("পূর্ণ ঠিকানা *") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_address_input")
                )

                // Exact 6 Routes Dropdown
                ExposedDropdownMenuBox(
                    expanded = routeExpanded,
                    onExpandedChange = { routeExpanded = it }
                ) {
                    OutlinedTextField(
                        value = "${selectedRoute.banglaName} (${selectedRoute.routeName})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("রুট নির্বাচন *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = routeExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("shop_route_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = routeExpanded,
                        onDismissRequest = { routeExpanded = false }
                    ) {
                        RouteDay.ALL_ROUTES.forEach { day ->
                            DropdownMenuItem(
                                text = { Text("${day.banglaName} (${day.routeName})") },
                                onClick = {
                                    selectedRouteName = day.routeName
                                    routeExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = openingDueText,
                    onValueChange = { openingDueText = it },
                    label = { Text("পূর্বের বাকি (Opening Due)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                // Location Picker Card
                SodoyCard {
                    Text("দোকানের লোকেশন (অফলাইন সেভ)", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (latitude != null && longitude != null) {
                            "সংরক্ষিত: ${String.format(Locale.US, "%.5f", latitude)}, ${String.format(Locale.US, "%.5f", longitude)}"
                        } else {
                            "এখনো কোনো লোকেশন যুক্ত করা হয়নি"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (LocationHelper.hasLocationPermission(context)) {
                                    scope.launch {
                                        fetchingLocation = true
                                        val coords = LocationHelper.getCurrentLocation(context)
                                        fetchingLocation = false
                                        if (coords != null) {
                                            latitude = coords.latitude
                                            longitude = coords.longitude
                                            viewModel.emitMessage("বর্তমান লোকেশন সংরক্ষিত হয়েছে")
                                        } else {
                                            viewModel.emitMessage("লোকেশন পাওয়া যায়নি, ম্যাপ থেকে বাছাই করুন", isError = true)
                                        }
                                    }
                                } else {
                                    viewModel.beginExternalPickerSession()
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("get_current_location_button")
                        ) {
                            if (fetchingLocation) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Text("বর্তমান লোকেশন", modifier = Modifier.padding(start = 6.dp), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showMapPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_on_map_button")
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("ম্যাপে বাছাই", modifier = Modifier.padding(start = 6.dp), maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("নোট (ঐচ্ছিক)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isActive) "দোকানের অবস্থা: Active (চালু)" else "দোকানের অবস্থা: Inactive (বন্ধ)",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }

                Button(
                    onClick = {
                        val openingDue = openingDueText.toDoubleOrNull()
                        when {
                            name.isBlank() -> validationError = "দোকানের নাম ফাঁকা রাখা যাবে না"
                            ownerName.isBlank() -> validationError = "মালিকের নাম লিখুন"
                            !FormatUtils.isValidBdPhone(phone) ->
                                validationError = "সঠিক বাংলাদেশি মোবাইল নম্বর দিন (যেমন: 01711223344)"
                            address.isBlank() -> validationError = "দোকানের ঠিকানা লিখুন"
                            openingDue == null || openingDue < 0.0 ->
                                validationError = "পূর্বের বাকি ০ বা তার বেশি সঠিক সংখ্যা দিন"
                            else -> {
                                validationError = null
                                val entity = (existingShop ?: ShopEntity(
                                    shopCode = "",
                                    name = "",
                                    ownerName = "",
                                    phone = "",
                                    address = "",
                                    routeName = selectedRoute.routeName
                                )).copy(
                                    name = name.trim(),
                                    ownerName = ownerName.trim(),
                                    phone = FormatUtils.normalizeBdPhone(phone),
                                    altPhone = altPhone.trim(),
                                    address = address.trim(),
                                    routeName = selectedRoute.routeName,
                                    latitude = latitude,
                                    longitude = longitude,
                                    notes = notes.trim(),
                                    openingDue = openingDue,
                                    isActive = isActive,
                                    photoPath = photoPath
                                )
                                viewModel.saveShop(entity, onSaved)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_shop_button")
                ) {
                    Text(if (isEdit) "দোকান আপডেট করুন" else "দোকান সংরক্ষণ করুন")
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showMapPicker) {
        OfflineMapPickerDialog(
            initialLat = latitude,
            initialLng = longitude,
            onConfirm = { lat, lng ->
                latitude = lat
                longitude = lng
                showMapPicker = false
            },
            onDismiss = { showMapPicker = false }
        )
    }

    if (showCameraDialog && cameraTempPath != null) {
        CameraXCaptureDialog(
            outputFile = File(cameraTempPath!!),
            onCaptured = { file ->
                showCameraDialog = false
                scope.launch {
                    isProcessingImage = true
                    val saved = viewModel.compressCameraFile(file, isProduct = false, oldPath = photoPath)
                    isProcessingImage = false
                    if (saved != null) {
                        photoPath = saved
                        viewModel.emitMessage("ছবি যুক্ত করা হয়েছে")
                    } else {
                        viewModel.emitMessage("ছবি সংরক্ষণ করা যায়নি", isError = true)
                    }
                }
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

    if (showDeleteConfirm && existingShop != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("দোকান মুছে ফেলবেন?") },
            text = { Text("${existingShop.name} স্থায়ীভাবে মুছে ফেলা হবে (যদি কোনো অর্ডার না থাকে)।") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteShop(existingShop) { onBack() }
                    }
                ) { Text("মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("বাতিল") }
            }
        )
    }
}
