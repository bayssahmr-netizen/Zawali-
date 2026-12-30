package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Car
import com.example.data.CarCondition
import com.example.data.CarStatus
import com.example.data.FolderPhotoLoader
import com.example.data.FuelType
import com.example.data.ImageCompressionUtil
import com.example.data.PhotoUploadResult
import com.example.data.TransmissionType
import com.example.data.ZawaliRepository
import com.example.data.formatPriceCentimes
import com.example.ui.components.CarPhotoImage
import com.example.ui.theme.StatusAvailableColor
import com.example.ui.theme.StatusReservedColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCarEditorDialog(
    title: String,
    submitLabel: String,
    initialCar: Car,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Car) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var brand by remember { mutableStateOf(initialCar.brand) }
    var model by remember { mutableStateOf(initialCar.model) }
    var yearText by remember { mutableStateOf(initialCar.year.toString()) }
    var priceText by remember { mutableStateOf(if (initialCar.priceDzd > 0) initialCar.priceDzd.toString() else "") }
    var mileageText by remember { mutableStateOf(initialCar.mileageKm.toString()) }
    var fuelType by remember { mutableStateOf(initialCar.fuelEnum) }
    var transmission by remember { mutableStateOf(initialCar.transmissionEnum) }
    var condition by remember { mutableStateOf(initialCar.conditionEnum) }
    var status by remember { mutableStateOf(initialCar.statusEnum) }
    var published by remember { mutableStateOf(initialCar.published) }
    var availabilityConfirmed by remember { mutableStateOf(initialCar.availabilityConfirmed ?: initialCar.published) }
    var demoListing by remember { mutableStateOf(initialCar.isDemoCar) }
    var color by remember { mutableStateOf(initialCar.color.orEmpty()) }
    var location by remember { mutableStateOf(initialCar.location.orEmpty()) }
    var description by remember { mutableStateOf(initialCar.description) }
    var additionalInfo by remember { mutableStateOf(initialCar.additionalInfo.orEmpty()) }
    var facebookPostUrl by remember { mutableStateOf(initialCar.facebookPostUrl.orEmpty()) }
    var facebookPostDate by remember { mutableStateOf(initialCar.facebookPostDate.orEmpty()) }
    var publishedPhone by remember { mutableStateOf(initialCar.publishedPhone.orEmpty()) }
    val photos = remember { mutableStateListOf<String>().apply { addAll(initialCar.photos) } }

    var isProcessingPhotos by remember { mutableStateOf(false) }
    var replaceTargetIndex by remember { mutableStateOf<Int?>(null) }
    var photoStatusMessage by remember { mutableStateOf<String?>(null) }
    var photoStatusIsError by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = ZawaliRepository.MAX_PHOTOS)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessingPhotos = true
            val remaining = (ZawaliRepository.MAX_PHOTOS - photos.size).coerceAtLeast(0)
            var added = 0
            var firstErr: String? = null
            uris.take(remaining).forEach { uri ->
                when (val res = ImageCompressionUtil.validateAndCompressUri(context, uri)) {
                    is PhotoUploadResult.Success -> {
                        photos.add(res.dataUri)
                        added++
                    }
                    is PhotoUploadResult.Failure -> {
                        if (firstErr == null) firstErr = res.reasonAr
                    }
                }
            }
            isProcessingPhotos = false
            when {
                added > 0 && firstErr == null -> {
                    photoStatusMessage = "تم رفع $added صور بنجاح."
                    photoStatusIsError = false
                }
                added > 0 && firstErr != null -> {
                    photoStatusMessage = "تم رفع $added صور، وتعذر رفع بعضها: $firstErr"
                    photoStatusIsError = true
                }
                firstErr != null -> {
                    photoStatusMessage = firstErr
                    photoStatusIsError = true
                }
            }
        }
    }

    val singleReplacePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val idx = replaceTargetIndex
        replaceTargetIndex = null
        if (uri == null || idx == null || idx !in photos.indices) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessingPhotos = true
            when (val res = ImageCompressionUtil.validateAndCompressUri(context, uri)) {
                is PhotoUploadResult.Success -> {
                    photos[idx] = res.dataUri
                    photoStatusMessage = "تم استبدال الصورة رقم ${idx + 1} بنجاح."
                    photoStatusIsError = false
                }
                is PhotoUploadResult.Failure -> {
                    photoStatusMessage = res.reasonAr
                    photoStatusIsError = true
                }
            }
            isProcessingPhotos = false
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessingPhotos = true
            val remaining = (ZawaliRepository.MAX_PHOTOS - photos.size).coerceAtLeast(0)
            val loaded = FolderPhotoLoader.loadCompressedPhotosFromFolder(context, treeUri, remaining)
            photos.addAll(loaded)
            isProcessingPhotos = false
            photoStatusMessage = if (loaded.isNotEmpty()) {
                "تم تحميل ${loaded.size} صور من المجلد."
            } else {
                "لم يتم العثور على صور صالحة (JPG / PNG / WEBP) داخل المجلد."
            }
            photoStatusIsError = loaded.isEmpty()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "إغلاق")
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
                        .fillMaxSize()
                        .widthIn(max = 820.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                item(key = "basic_fields") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = brand,
                                onValueChange = { brand = it; errorMsg = null },
                                label = { Text("الماركة *") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_car_brand_input")
                            )
                            OutlinedTextField(
                                value = model,
                                onValueChange = { model = it; errorMsg = null },
                                label = { Text("الموديل *") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_car_model_input")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = yearText,
                                onValueChange = { yearText = it.filter { c -> c.isDigit() }.take(4) },
                                label = { Text("سنة الصنع *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = mileageText,
                                onValueChange = { mileageText = it.filter { c -> c.isDigit() }.take(7) },
                                label = { Text("الكيلومترات *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { c -> c.isDigit() }.take(10) },
                            label = { Text("السعر بالدينار الجزائري (دج) *") },
                            supportingText = {
                                val c = formatPriceCentimes(priceText.toLongOrNull() ?: 0L)
                                if (c.isNotEmpty()) Text("يعادل: $c", color = MaterialTheme.colorScheme.primary)
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_car_price_input")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = color,
                                onValueChange = { color = it },
                                label = { Text("اللون (اختياري)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = location,
                                onValueChange = { location = it },
                                label = { Text("الولاية / الموقع") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item(key = "chips_fields") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("نوع الوقود", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FuelType.entries.forEach { item ->
                                FilterChip(
                                    selected = fuelType == item,
                                    onClick = { fuelType = item },
                                    label = { Text(item.labelAr) }
                                )
                            }
                        }

                        Text("ناقل الحركة", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TransmissionType.entries.forEach { item ->
                                FilterChip(
                                    selected = transmission == item,
                                    onClick = { transmission = item },
                                    label = { Text(item.labelAr) }
                                )
                            }
                        }

                        Text("حالة السيارة", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CarCondition.entries.forEach { item ->
                                FilterChip(
                                    selected = condition == item,
                                    onClick = { condition = item },
                                    label = { Text(item.labelAr) }
                                )
                            }
                        }

                        Text("حالة الإعلان", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CarStatus.entries.forEach { item ->
                                FilterChip(
                                    selected = status == item,
                                    onClick = { status = item },
                                    label = { Text(item.labelAr) }
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("تأكيد توفر السيارة فعلياً", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (availabilityConfirmed) "تم التأكد من توفر السيارة من طرف الإدارة" else "لم يتم تأكيد التوفر بعد (مستوردة / قيد التحقق)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = availabilityConfirmed,
                                    onCheckedChange = { availabilityConfirmed = it }
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("نشر الإعلان في واجهة الزبائن", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (published) "ظاهر للزوار الآن" else "مخفي (مسودة للإدارة فقط)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = published,
                                    onCheckedChange = {
                                        published = it
                                        if (it && !availabilityConfirmed && !demoListing) {
                                            availabilityConfirmed = true
                                        }
                                    }
                                )
                            }
                        }

                        if (initialCar.isDemoCar || demoListing) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = StatusReservedColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, StatusReservedColor.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("إعلان تجريبي (مثال للعرض)", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = if (demoListing) {
                                                "يحمل شارة «مثال تجريبي». أوقِفه لتحويله إلى إعلان حقيقي موثّق."
                                            } else {
                                                "سيُحفظ الآن كإعلان حقيقي رسمي في المتجر!"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = demoListing,
                                        onCheckedChange = {
                                            demoListing = it
                                            if (!it) {
                                                availabilityConfirmed = true
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "photos_manager") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "إدارة وترتيب الصور (${photos.size}/${ZawaliRepository.MAX_PHOTOS})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    picker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = photos.size < ZawaliRepository.MAX_PHOTOS && !isProcessingPhotos,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("إضافة صور")
                            }
                            OutlinedButton(
                                onClick = { folderPicker.launch(null) },
                                enabled = photos.size < ZawaliRepository.MAX_PHOTOS && !isProcessingPhotos,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("مجلد صور")
                            }
                        }

                        if (isProcessingPhotos) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        }

                        if (photoStatusMessage != null) {
                            Surface(
                                color = if (photoStatusIsError) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    StatusAvailableColor.copy(alpha = 0.14f)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = photoStatusMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (photoStatusIsError) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        if (photos.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(photos) { idx, photo ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            width = if (idx == 0) 2.dp else 1.dp,
                                            color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.width(172.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(104.dp)
                                            ) {
                                                CarPhotoImage(
                                                    photoRef = photo,
                                                    contentDescription = "صورة ${idx + 1}",
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                if (idx == 0) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                                                        modifier = Modifier.align(Alignment.TopStart)
                                                    ) {
                                                        Text(
                                                            "رئيسية",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { photos.removeAt(idx) },
                                                    modifier = Modifier.align(Alignment.TopEnd)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.7f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            Icons.Filled.Close,
                                                            contentDescription = "حذف الصورة",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            // Primary, Replace, & Reorder controls (48.dp touch target IconButtons)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceEvenly
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        if (idx > 0) {
                                                            val chosen = photos.removeAt(idx)
                                                            photos.add(0, chosen)
                                                        }
                                                    },
                                                    enabled = idx > 0
                                                ) {
                                                    Icon(
                                                        imageVector = if (idx == 0) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                                        contentDescription = "تعيين كرئيسية",
                                                        tint = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        replaceTargetIndex = idx
                                                        singleReplacePicker.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    },
                                                    enabled = !isProcessingPhotos
                                                ) {
                                                    Icon(
                                                        Icons.Filled.FindReplace,
                                                        contentDescription = "استبدال الصورة",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (idx > 0) {
                                                            val tmp = photos[idx - 1]
                                                            photos[idx - 1] = photos[idx]
                                                            photos[idx] = tmp
                                                        }
                                                    },
                                                    enabled = idx > 0
                                                ) {
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.ArrowForward,
                                                        contentDescription = "تقديم الصورة",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (idx < photos.lastIndex) {
                                                            val tmp = photos[idx + 1]
                                                            photos[idx + 1] = photos[idx]
                                                            photos[idx] = tmp
                                                        }
                                                    },
                                                    enabled = idx < photos.lastIndex
                                                ) {
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.ArrowBack,
                                                        contentDescription = "تأخير الصورة",
                                                        modifier = Modifier.size(18.dp)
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

                item(key = "descriptions") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("وصف تفصيلي لحالة السيارة") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = additionalInfo,
                            onValueChange = { additionalInfo = it },
                            label = { Text("معلومات إضافية (صبغة، محرك، وثائق...)") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = facebookPostUrl,
                            onValueChange = { facebookPostUrl = it },
                            label = { Text("رابط منشور Facebook الأصلي (اختياري)") },
                            placeholder = { Text("https://www.facebook.com/Zawaliauto/posts/...") },
                            leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = publishedPhone,
                                onValueChange = { publishedPhone = it },
                                label = { Text("هاتف منشور بالإعلان") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = facebookPostDate,
                                onValueChange = { facebookPostDate = it },
                                label = { Text("تاريخ الإعلان") },
                                placeholder = { Text("2025-02-15") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item(key = "save_btn") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (errorMsg != null) {
                            Text(
                                text = errorMsg!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(
                            onClick = {
                                val yr = yearText.toIntOrNull()
                                val pr = priceText.toLongOrNull() ?: 0L
                                val km = mileageText.toLongOrNull() ?: 0L
                                when {
                                    brand.trim().isEmpty() -> errorMsg = "يرجى إدخال الماركة"
                                    model.trim().isEmpty() -> errorMsg = "يرجى إدخال الموديل"
                                    yr == null || yr !in 1960..2030 -> errorMsg = "سنة الصنع غير صالحة"
                                    pr < 0L -> errorMsg = "السعر غير صالح"
                                    km < 0L -> errorMsg = "الكيلومترات غير صالحة"
                                    else -> {
                                        onSave(
                                            initialCar.copy(
                                                brand = brand.trim(),
                                                model = model.trim(),
                                                year = yr,
                                                priceDzd = pr,
                                                mileageKm = km,
                                                fuelType = fuelType.key,
                                                transmission = transmission.key,
                                                condition = condition.key,
                                                status = status.key,
                                                published = published,
                                                availabilityConfirmed = availabilityConfirmed,
                                                demoListing = demoListing,
                                                color = color.trim().ifEmpty { null },
                                                location = location.trim().ifEmpty { null },
                                                description = description.trim(),
                                                additionalInfo = additionalInfo.trim().ifEmpty { null },
                                                facebookPostUrl = facebookPostUrl.trim().ifEmpty { null },
                                                facebookPostDate = facebookPostDate.trim().ifEmpty { null },
                                                publishedPhone = publishedPhone.trim().ifEmpty { null },
                                                photos = photos.toList()
                                            )
                                        )
                                    }
                                }
                            },
                            enabled = !isBusy && !isProcessingPhotos,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("admin_car_save_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(submitLabel, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
            }
        }
    }
}
