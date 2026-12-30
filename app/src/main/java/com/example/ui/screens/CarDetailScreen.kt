package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Car
import com.example.data.StoreSettings
import com.example.data.formatMileageKm
import com.example.data.formatPriceCentimes
import com.example.data.formatPriceDzd
import com.example.ui.components.CarPhotoImage
import com.example.ui.components.CarStatusBadge
import com.example.ui.components.DemoListingBadge
import com.example.ui.components.ExternalActions
import com.example.ui.components.GenericStatusChip
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.StatusAvailableColor
import com.example.ui.theme.StatusReservedColor
import com.example.ui.theme.WhatsAppGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarDetailScreen(
    car: Car?,
    settings: StoreSettings,
    isSubmitting: Boolean,
    openViewingInitially: Boolean = false,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSubmitViewingRequest: (
        customerName: String,
        customerPhone: String,
        preferredDate: String,
        message: String,
        onDone: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showViewingSheet by remember(car?.id, openViewingInitially) { mutableStateOf(openViewingInitially) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = car?.fullTitle ?: "تفاصيل السيارة",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("car_detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        if (car == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "لم يتم العثور على هذه السيارة أو لم تعد متوفرة للعرض.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }

        val photos = car.photos.ifEmpty { listOf("") }
        val pagerState = rememberPagerState(pageCount = { photos.size })
        val effectivePhone = settings.phoneNumber.ifBlank { car.publishedPhone.orEmpty() }
        val effectiveWhatsApp = settings.whatsappNumber
            .ifBlank { settings.phoneNumber }
            .ifBlank { car.publishedPhone.orEmpty() }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isWideTwoPane = maxWidth >= 840.dp

            if (isWideTwoPane) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1280.dp)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Left/Start Pane: Gallery + Facebook Source
                    LazyColumn(
                        modifier = Modifier.weight(1.05f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = "wide_gallery") {
                            CarGallerySection(
                                car = car,
                                photos = photos,
                                pagerState = pagerState,
                                onSelectThumb = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
                                rounded = true
                            )
                        }
                        if (!car.facebookPostUrl.isNullOrBlank()) {
                            item(key = "wide_fb_source") {
                                FacebookProvenanceCard(
                                    postUrl = car.facebookPostUrl,
                                    postDate = car.facebookPostDate,
                                    onOpenPost = { ExternalActions.openUrl(context, car.facebookPostUrl, onShowMessage) }
                                )
                            }
                        }
                    }

                    // Right/End Pane: Demo Notice + Price + Specs + Description + Privacy
                    LazyColumn(
                        modifier = Modifier.weight(0.95f),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        if (car.isDemoCar) {
                            item(key = "wide_demo_notice") { DemoCarDetailBanner() }
                        }
                        item(key = "wide_price") { CarPriceHeaderCard(car = car) }
                        item(key = "wide_specs") { CarSpecsCard(car = car) }
                        item(key = "wide_desc") { CarDescriptionCard(car = car) }
                        item(key = "wide_privacy") { CarPrivacyNoticeCard() }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 780.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "gallery") {
                        CarGallerySection(
                            car = car,
                            photos = photos,
                            pagerState = pagerState,
                            onSelectThumb = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
                            rounded = false
                        )
                    }

                    if (car.isDemoCar) {
                        item(key = "demo_notice") {
                            DemoCarDetailBanner(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }

                    item(key = "price_card") {
                        CarPriceHeaderCard(
                            car = car,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    if (!car.facebookPostUrl.isNullOrBlank()) {
                        item(key = "fb_source_card") {
                            FacebookProvenanceCard(
                                postUrl = car.facebookPostUrl,
                                postDate = car.facebookPostDate,
                                onOpenPost = { ExternalActions.openUrl(context, car.facebookPostUrl, onShowMessage) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    item(key = "specs_card") {
                        CarSpecsCard(
                            car = car,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    item(key = "description_card") {
                        CarDescriptionCard(
                            car = car,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    item(key = "privacy_badge") {
                        CarPrivacyNoticeCard(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }

        // Bottom Contact & Viewing Action Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1280.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                ExternalActions.dialPhone(
                                    context = context,
                                    rawNumber = effectivePhone,
                                    onUnavailable = onShowMessage
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("car_call_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("اتصال هاتفي")
                        }

                        Button(
                            onClick = {
                                ExternalActions.openWhatsApp(
                                    context = context,
                                    rawNumber = effectiveWhatsApp,
                                    message = "السلام عليكم، أستفسر عن سيارة ${car.fullTitle} (${car.year}) المعروضة في ZAWALI AUTO بسعر ${formatPriceDzd(car.priceDzd)}.",
                                    onUnavailable = onShowMessage
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppGreen,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("car_whatsapp_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("واتساب")
                        }
                    }

                    Button(
                        onClick = { showViewingSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("car_request_viewing_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("طلب معاينة السيارة", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showViewingSheet && car != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var customerName by remember { mutableStateOf("") }
        var customerPhone by remember { mutableStateOf("") }
        var preferredDate by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("أرغب في تحديد موعد لمعاينة سيارة ${car.fullTitle} (${car.year}).") }
        var localError by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showViewingSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "طلب معاينة: ${car.fullTitle}",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "أدخل معلوماتك وسيتصل بك فريق ZAWALI AUTO لتأكيد موعد المعاينة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it; localError = null },
                    label = { Text("الاسم الكامل *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("viewing_name_input")
                )

                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it; localError = null },
                    label = { Text("رقم الهاتف *") },
                    placeholder = { Text("05 / 06 / 07 ...") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("viewing_phone_input")
                )

                OutlinedTextField(
                    value = preferredDate,
                    onValueChange = { preferredDate = it },
                    label = { Text("التاريخ أو الوقت المناسب (اختياري)") },
                    placeholder = { Text("مثال: السبت صباحاً") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it; localError = null },
                    label = { Text("رسالتك أو استفسارك *") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                if (localError != null) {
                    Text(
                        text = localError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = {
                        when {
                            customerName.trim().length < 2 -> localError = "يرجى إدخال اسمك الكامل"
                            customerPhone.trim().length < 8 -> localError = "يرجى إدخال رقم هاتف صحيح"
                            notes.trim().length < 2 -> localError = "يرجى كتابة رسالة قصيرة"
                            else -> {
                                onSubmitViewingRequest(
                                    customerName,
                                    customerPhone,
                                    preferredDate,
                                    notes
                                ) {
                                    showViewingSheet = false
                                }
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_viewing_request_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("إرسال طلب المعاينة", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun CarGallerySection(
    car: Car,
    photos: List<String>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onSelectThumb: (Int) -> Unit,
    rounded: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 11f)
                .then(if (rounded) Modifier.clip(RoundedCornerShape(20.dp)) else Modifier)
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                CarPhotoImage(
                    photoRef = photos[page],
                    contentDescription = "${car.fullTitle} - صورة ${page + 1}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarStatusBadge(status = car.statusEnum)
                if (car.isDemoCar) {
                    DemoListingBadge()
                }
            }

            if (photos.size > 1) {
                if (pagerState.currentPage > 0) {
                    IconButton(
                        onClick = { onSelectThumb(pagerState.currentPage - 1) },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = 6.dp)
                            .testTag("gallery_prev_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.62f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "الصورة السابقة",
                                tint = Color.White
                            )
                        }
                    }
                }
                if (pagerState.currentPage < photos.lastIndex) {
                    IconButton(
                        onClick = { onSelectThumb(pagerState.currentPage + 1) },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(horizontal = 6.dp)
                            .testTag("gallery_next_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.62f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "الصورة التالية",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
            ) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${photos.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        if (photos.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = if (rounded) 0.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(photos) { idx, photo ->
                    val selected = pagerState.currentPage == idx
                    CarPhotoImage(
                        photoRef = photo,
                        contentDescription = "مصغرة ${idx + 1}",
                        modifier = Modifier
                            .size(width = 76.dp, height = 56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectThumb(idx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CarPriceHeaderCard(
    car: Car,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${car.brand} • ${car.year}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (!car.isDemoCar && car.hasConfirmedAvailability) {
                    GenericStatusChip(
                        label = "التوفر مؤكد من الإدارة",
                        color = StatusAvailableColor
                    )
                } else if (car.isDemoCar) {
                    DemoListingBadge()
                }
            }
            Text(
                text = car.fullTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = formatPriceDzd(car.priceDzd),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                val centimes = formatPriceCentimes(car.priceDzd)
                if (centimes.isNotEmpty()) {
                    Text(
                        text = "($centimes)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!car.facebookPostDate.isNullOrBlank()) {
                Text(
                    text = "تاريخ الإعلان: ${car.facebookPostDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FacebookProvenanceCard(
    postUrl: String,
    postDate: String?,
    onOpenPost: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, FacebookBlue.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = "منشور Facebook",
                    tint = FacebookBlue,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "إعلان منقول من صفحة ZAWALI AUTO",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = postDate?.let { "تاريخ المنشور الأصلي: $it" } ?: "يمكنك معاينة المنشور الأصلي على Facebook",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onOpenPost,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("المنشور الأصلي")
            }
        }
    }
}

@Composable
private fun CarSpecsCard(
    car: Car,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "المواصفات التقنية",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            val specRows = buildList {
                add(Triple(Icons.Filled.DirectionsCar, "الماركة والموديل", car.fullTitle))
                add(Triple(Icons.Filled.CalendarMonth, "سنة الصنع", car.year.toString()))
                add(Triple(Icons.Filled.Speed, "المسافة المقطوعة", formatMileageKm(car.mileageKm)))
                add(Triple(Icons.Filled.LocalGasStation, "نوع الوقود", car.fuelEnum.labelAr))
                add(Triple(Icons.Filled.Settings, "ناقل الحركة", car.transmissionEnum.labelAr))
                add(Triple(Icons.Filled.CheckCircle, "حالة السيارة", car.conditionEnum.labelAr))
                if (!car.color.isNullOrBlank()) {
                    add(Triple(Icons.Filled.Palette, "اللون", car.color))
                }
                if (!car.location.isNullOrBlank()) {
                    add(Triple(Icons.Filled.LocationOn, "الموقع", car.location))
                }
            }

            specRows.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SpecGridTile(
                        icon = pair[0].first,
                        label = pair[0].second,
                        value = pair[0].third,
                        modifier = Modifier.weight(1f)
                    )
                    if (pair.size > 1) {
                        SpecGridTile(
                            icon = pair[1].first,
                            label = pair[1].second,
                            value = pair[1].third,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CarDescriptionCard(
    car: Car,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "وصف تفصيلي لحالة السيارة",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = car.description.ifBlank { "سيارة مفحوصة عبر ZAWALI AUTO — يرجى التواصل معنا لمزيد من التفاصيل." },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!car.additionalInfo.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "معلومات إضافية",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Text(
                    text = car.additionalInfo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DemoCarDetailBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StatusReservedColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, StatusReservedColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Science,
                contentDescription = "مثال تجريبي",
                tint = StatusReservedColor,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "مثال تجريبي — للعرض فقط",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "هذا الإعلان نموذج تجريبي يوضّح طريقة عرض السيارات في معرض ZAWALI AUTO وليس سيارة حقيقية معروضة للبيع حالياً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CarPrivacyNoticeCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "تتم المعاملة والمعاينة عبر وساطة ZAWALI AUTO المباشرة حفاظاً على خصوصية المالك والمشتري.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SpecGridTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
