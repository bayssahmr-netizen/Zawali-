package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CarCondition
import com.example.data.FuelType
import com.example.data.ImageCompressionUtil
import com.example.data.PhotoUploadResult
import com.example.data.TransmissionType
import com.example.data.ZawaliRepository
import com.example.data.formatPriceCentimes
import com.example.ui.components.CarPhotoImage
import com.example.ui.theme.StatusAvailableColor
import kotlinx.coroutines.launch

@Composable
fun SellCarScreen(
    isSubmitting: Boolean,
    onSubmitSellRequest: (
        ownerPhone: String,
        brand: String,
        model: String,
        year: Int,
        askingPriceDzd: Long,
        mileageKm: Long,
        fuelType: FuelType,
        transmission: TransmissionType,
        condition: CarCondition,
        description: String,
        photos: List<String>,
        acceptedTerms: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onBrowseCarsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var yearText by remember { mutableStateOf("") }
    var priceDzdText by remember { mutableStateOf("") }
    var mileageText by remember { mutableStateOf("") }
    var fuelType by remember { mutableStateOf(FuelType.ESSENCE) }
    var transmission by remember { mutableStateOf(TransmissionType.MANUAL) }
    var condition by remember { mutableStateOf(CarCondition.VERY_GOOD) }
    var description by remember { mutableStateOf("") }
    var ownerPhone by remember { mutableStateOf("") }
    var acceptedTerms by remember { mutableStateOf(false) }
    val photos = remember { mutableStateListOf<String>() }

    var isProcessingPhotos by remember { mutableStateOf(false) }
    var photoStatusMessage by remember { mutableStateOf<String?>(null) }
    var photoStatusIsError by remember { mutableStateOf(false) }
    var replacingPhotoIndex by remember { mutableIntStateOf(-1) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var submittedSuccessfully by remember { mutableStateOf(false) }

    // Multi-photo uploader (accepts up to 8 images: JPG, JPEG, PNG, WEBP)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = ZawaliRepository.MAX_PHOTOS)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessingPhotos = true
            photoStatusMessage = null
            val remaining = (ZawaliRepository.MAX_PHOTOS - photos.size).coerceAtLeast(0)
            var addedCount = 0
            val errors = mutableListOf<String>()

            uris.take(remaining).forEach { uri ->
                when (val outcome = ImageCompressionUtil.validateAndCompressUri(context, uri)) {
                    is PhotoUploadResult.Success -> {
                        photos.add(outcome.dataUri)
                        addedCount++
                    }
                    is PhotoUploadResult.Failure -> {
                        errors.add(outcome.reasonAr)
                    }
                }
            }
            if (uris.size > remaining) {
                errors.add("تم بلوغ الحد الأقصى (${ZawaliRepository.MAX_PHOTOS} صور).")
            }

            isProcessingPhotos = false
            when {
                addedCount > 0 && errors.isEmpty() -> {
                    photoStatusIsError = false
                    photoStatusMessage = "تم رفع وتجهيز $addedCount صور بنجاح (الإجمالي: ${photos.size}/${ZawaliRepository.MAX_PHOTOS})."
                }
                addedCount > 0 && errors.isNotEmpty() -> {
                    photoStatusIsError = true
                    photoStatusMessage = "تم رفع $addedCount صور بنجاح، مع تنبيه: ${errors.first()}"
                }
                errors.isNotEmpty() -> {
                    photoStatusIsError = true
                    photoStatusMessage = errors.first()
                }
            }
        }
    }

    // Single photo replacement launcher
    val replacePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val idx = replacingPhotoIndex
        replacingPhotoIndex = -1
        if (uri == null || idx !in photos.indices) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessingPhotos = true
            when (val outcome = ImageCompressionUtil.validateAndCompressUri(context, uri)) {
                is PhotoUploadResult.Success -> {
                    photos[idx] = outcome.dataUri
                    photoStatusIsError = false
                    photoStatusMessage = "تم استبدال الصورة رقم ${idx + 1} بنجاح."
                }
                is PhotoUploadResult.Failure -> {
                    photoStatusIsError = true
                    photoStatusMessage = outcome.reasonAr
                }
            }
            isProcessingPhotos = false
        }
    }

    if (submittedSuccessfully) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "تم الإرسال",
                        tint = StatusAvailableColor,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "تم إرسال إعلان سيارتك بنجاح!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تم حفظ بيانات وصور سيارتك في قاعدة بيانات ZAWALI AUTO بحالة «بانتظار مراجعة الإدارة». لن يظهر الإعلان في المعروضات قبل التحقق والموافقة عليه.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onBrowseCarsClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("تصفح السيارات")
                        }
                        OutlinedButton(
                            onClick = {
                                submittedSuccessfully = false
                                brand = ""
                                model = ""
                                yearText = ""
                                priceDzdText = ""
                                mileageText = ""
                                description = ""
                                ownerPhone = ""
                                acceptedTerms = false
                                photoStatusMessage = null
                                photos.clear()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("إضافة سيارة أخرى")
                        }
                    }
                }
            }
        }
        return
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 680.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "اعرض سيارتك للبيع",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "أدخل مواصفات سيارتك ووصفها التفصيلي مع رفع 6 صور واضحة أو أكثر. يصل إعلانك مباشرة إلى لوحة تحكم إدارة ZAWALI AUTO للمراجعة قبل النشر في المعرض.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Section 1: Complete Car Specs + Detailed Description (Replaced ownerName with description)
            item(key = "car_specs_section") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "معلومات ومواصفات السيارة",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = brand,
                                onValueChange = { brand = it; validationError = null },
                                label = { Text("ماركة السيارة *") },
                                placeholder = { Text("مثال: Nissan, Renault") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sell_brand_input")
                            )
                            OutlinedTextField(
                                value = model,
                                onValueChange = { model = it; validationError = null },
                                label = { Text("الموديل *") },
                                placeholder = { Text("مثال: Sunny, Clio 4") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sell_model_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = yearText,
                                onValueChange = {
                                    yearText = it.filter { ch -> ch.isDigit() }.take(4)
                                    validationError = null
                                },
                                label = { Text("سنة الصنع *") },
                                placeholder = { Text("2018") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sell_year_input")
                            )
                            OutlinedTextField(
                                value = mileageText,
                                onValueChange = {
                                    mileageText = it.filter { ch -> ch.isDigit() }.take(7)
                                    validationError = null
                                },
                                label = { Text("عدد الكيلومترات *") },
                                placeholder = { Text("180000") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sell_mileage_input")
                            )
                        }

                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = priceDzdText,
                                    onValueChange = {
                                        priceDzdText = it.filter { ch -> ch.isDigit() }.take(10)
                                        validationError = null
                                    },
                                    label = { Text("السعر بالدينار الجزائري (دج) *") },
                                    placeholder = { Text("2250000") },
                                    supportingText = {
                                        val parsed = priceDzdText.toLongOrNull() ?: 0L
                                        val centimes = formatPriceCentimes(parsed)
                                        if (centimes.isNotEmpty()) {
                                            Text("يعادل: $centimes", color = MaterialTheme.colorScheme.primary)
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sell_price_input")
                                )
                                OutlinedTextField(
                                    value = ownerPhone,
                                    onValueChange = { ownerPhone = it; validationError = null },
                                    label = { Text("رقم الهاتف للتواصل (اختياري)") },
                                    placeholder = { Text("05 / 06 / 07 ...") },
                                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                                    supportingText = { Text("يظهر لإدارة ZAWALI AUTO فقط") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sell_owner_phone_input")
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = priceDzdText,
                                onValueChange = {
                                    priceDzdText = it.filter { ch -> ch.isDigit() }.take(10)
                                    validationError = null
                                },
                                label = { Text("السعر بالدينار الجزائري (دج) *") },
                                placeholder = { Text("مثال: 2250000 (= 225 مليون سنتيم)") },
                                supportingText = {
                                    val parsed = priceDzdText.toLongOrNull() ?: 0L
                                    val centimes = formatPriceCentimes(parsed)
                                    if (centimes.isNotEmpty()) {
                                        Text("يعادل تقريباً: $centimes", color = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sell_price_input")
                            )
                        }

                        Text("نوع الوقود", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FuelType.entries.forEach { fuel ->
                                FilterChip(
                                    selected = fuelType == fuel,
                                    onClick = { fuelType = fuel },
                                    label = { Text(fuel.labelAr) }
                                )
                            }
                        }

                        Text("نوع ناقل الحركة", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TransmissionType.entries.forEach { trans ->
                                FilterChip(
                                    selected = transmission == trans,
                                    onClick = { transmission = trans },
                                    label = { Text(trans.labelAr) }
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
                            CarCondition.entries.forEach { cond ->
                                FilterChip(
                                    selected = condition == cond,
                                    onClick = { condition = cond },
                                    label = { Text(cond.labelAr) }
                                )
                            }
                        }

                        // Prominent Detailed Car Description (replaces Owner Name)
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it; validationError = null },
                            label = { Text("وصف السيارة التفصيلي *") },
                            placeholder = { Text("اذكر حالة المحرك، الصبغة أو الرتوش، المكيف، الإطارات، الولاية، الوثائق...") },
                            supportingText = { Text("وصف واضح يساعد الإدارة والزبائن في تقييم السيارة بدقة") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sell_description_input")
                        )

                        if (!isWide) {
                            OutlinedTextField(
                                value = ownerPhone,
                                onValueChange = { ownerPhone = it; validationError = null },
                                label = { Text("رقم الهاتف للتواصل (اختياري — للإدارة فقط)") },
                                placeholder = { Text("05 / 06 / 07 ...") },
                                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sell_owner_phone_input")
                            )
                        }
                    }
                }
            }

            // Section 2: Real Multi-Photo Uploader (6+ photos up to 8, JPG/JPEG/PNG/WEBP validation, reorder, replace, primary select)
            item(key = "photos_section") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                    text = "صور السيارة (${photos.size} / ${ZawaliRepository.MAX_PHOTOS})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "يمكنك رفع 6 صور أو أكثر (حتى ${ZawaliRepository.MAX_PHOTOS} صور) بصيغ JPG و JPEG و PNG و WEBP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = photos.size < ZawaliRepository.MAX_PHOTOS && !isProcessingPhotos,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("sell_pick_photos_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("اختيار صور")
                            }
                        }

                        if (isProcessingPhotos) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("جاري التحقق من الصيغة وضغط الصور للرفع السحابي...", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        if (photoStatusMessage != null) {
                            Surface(
                                color = if (photoStatusIsError) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    StatusAvailableColor.copy(alpha = 0.14f)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (photoStatusIsError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = if (photoStatusIsError) MaterialTheme.colorScheme.error else StatusAvailableColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = photoStatusMessage!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (photoStatusIsError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (photos.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "لم تُرفع صور بعد",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "اضغط «اختيار صور» لرفع صور سيارتك مباشرة من الهاتف أو الجهاز (الواجهة، الخلفية، الجوانب، المقصورة، المحرك). يمكنك اختيار الصورة الرئيسية أو استبدالها أو ترتيبها قبل الإرسال.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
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
                                            modifier = Modifier.width(156.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(104.dp)
                                            ) {
                                                CarPhotoImage(
                                                    photoRef = photo,
                                                    contentDescription = "صورة مرفوعة ${idx + 1}",
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                if (idx == 0) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                                                        modifier = Modifier.align(Alignment.TopStart)
                                                    ) {
                                                        Text(
                                                            text = "رئيسية",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                } else {
                                                    IconButton(
                                                        onClick = {
                                                            val moved = photos.removeAt(idx)
                                                            photos.add(0, moved)
                                                            photoStatusIsError = false
                                                            photoStatusMessage = "تم تعيين الصورة كصورة رئيسية."
                                                        },
                                                        modifier = Modifier.align(Alignment.TopStart)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(Color.Black.copy(alpha = 0.68f)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Star,
                                                                contentDescription = "تعيين كصورة رئيسية",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                IconButton(
                                                    onClick = {
                                                        photos.removeAt(idx)
                                                        photoStatusIsError = false
                                                        photoStatusMessage = "تم حذف الصورة (المتبقي: ${photos.size})."
                                                    },
                                                    modifier = Modifier.align(Alignment.TopEnd)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.72f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Close,
                                                            contentDescription = "حذف الصورة",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            // Reorder & Replace toolbar (48.dp touch target IconButtons)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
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
                                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                        contentDescription = "تقديم الصورة",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }

                                                IconButton(
                                                    onClick = {
                                                        replacingPhotoIndex = idx
                                                        replacePhotoLauncher.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    },
                                                    enabled = !isProcessingPhotos
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.FindReplace,
                                                        contentDescription = "استبدال الصورة",
                                                        tint = MaterialTheme.colorScheme.primary,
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
                                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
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
            }

            // Section 3: Terms & Submit
            item(key = "submit_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = acceptedTerms,
                                onCheckedChange = { acceptedTerms = it; validationError = null },
                                modifier = Modifier.testTag("sell_terms_checkbox")
                            )
                            Text(
                                text = "أوافق على شروط نشر الإعلان في ZAWALI AUTO وأقرّ بصحة المعلومات، مع العلم أن الإعلان يخضع لمراجعة وموافقة الإدارة قبل ظهوره في المعروضات.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            val parsedYear = yearText.toIntOrNull()
                            val parsedPrice = priceDzdText.toLongOrNull()
                            val parsedMileage = mileageText.toLongOrNull()
                            val cleanPhone = ownerPhone.trim()
                            when {
                                brand.trim().isEmpty() -> validationError = "يرجى إدخال ماركة السيارة"
                                model.trim().isEmpty() -> validationError = "يرجى إدخال موديل السيارة"
                                parsedYear == null || parsedYear !in 1960..2030 -> validationError = "يرجى إدخال سنة صنع صحيحة (مثال: 2018)"
                                parsedPrice == null || parsedPrice <= 0L -> validationError = "يرجى إدخال السعر بالدينار الجزائري"
                                parsedMileage == null || parsedMileage < 0L -> validationError = "يرجى إدخال عدد الكيلومترات"
                                description.trim().length < 5 -> validationError = "يرجى كتابة وصف تفصيلي واضح للسيارة"
                                cleanPhone.isNotEmpty() && cleanPhone.length < 8 -> validationError = "رقم الهاتف غير مكتمل (أو اتركه فارغاً)"
                                !acceptedTerms -> validationError = "يجب الموافقة على شروط نشر الإعلان قبل الإرسال"
                                else -> {
                                    onSubmitSellRequest(
                                        cleanPhone,
                                        brand,
                                        model,
                                        parsedYear,
                                        parsedPrice,
                                        parsedMileage,
                                        fuelType,
                                        transmission,
                                        condition,
                                        description,
                                        photos.toList(),
                                        acceptedTerms
                                    ) {
                                        submittedSuccessfully = true
                                    }
                                }
                            }
                        },
                        enabled = !isSubmitting && !isProcessingPhotos,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("sell_submit_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("إرسال إعلان السيارة للمراجعة", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
