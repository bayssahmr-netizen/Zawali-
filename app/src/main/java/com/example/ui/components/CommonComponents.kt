package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Car
import com.example.data.CarStatus
import com.example.data.ImageCompressionUtil
import com.example.data.StoreSettings
import com.example.data.formatMileageKm
import com.example.data.formatPriceCentimes
import com.example.data.formatPriceDzd
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.StatusAvailableColor
import com.example.ui.theme.StatusPendingColor
import com.example.ui.theme.StatusReservedColor
import com.example.ui.theme.StatusSoldColor
import com.example.ui.theme.WhatsAppGreen

fun resolveLocalDrawableRes(photoRef: String): Int? = when (photoRef) {
    "res://img_nissan_sunny_ref" -> R.drawable.img_nissan_sunny_ref_1798588495086
    "res://img_hero_showroom" -> R.drawable.img_hero_showroom_1798588496365
    "res://img_zawali_logo" -> R.drawable.img_zawali_logo
    "res://img_zawali_banner" -> R.drawable.img_zawali_banner
    "res://img_demo_dacia_logan" -> R.drawable.img_demo_dacia_logan_1798596910097
    "res://img_demo_renault_clio4" -> R.drawable.img_demo_renault_clio4_1798596909990
    "res://img_demo_vw_golf7" -> R.drawable.img_demo_vw_golf7_1798596909327
    "res://img_demo_peugeot_208" -> R.drawable.img_demo_peugeot_208_1798596911477
    "res://img_demo_hyundai_tucson" -> R.drawable.img_demo_hyundai_tucson_1798596948652
    "res://img_demo_seat_ibiza" -> R.drawable.img_demo_seat_ibiza_1798596948059
    "res://img_demo_kia_picanto" -> R.drawable.img_demo_kia_picanto_1798596947892
    "res://img_detail_interior_cockpit" -> R.drawable.img_detail_interior_cockpit_1798596949464
    "res://img_detail_engine_bay" -> R.drawable.img_detail_engine_bay_1798596950171
    "res://img_detail_cabin_rear" -> R.drawable.img_detail_cabin_rear_1798596948876
    "res://img_detail_dashboard_cluster" -> R.drawable.img_detail_dashboard_cluster_1798596975092
    "res://img_detail_alloy_wheel" -> R.drawable.img_detail_alloy_wheel_1798596976051
    else -> null
}

@Composable
fun CarPhotoImage(
    photoRef: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val isInspection = LocalInspectionMode.current
    if (photoRef.isNullOrBlank()) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.DirectionsCar,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(44.dp)
            )
        }
        return
    }

    val localRes = resolveLocalDrawableRes(photoRef)
    val model: Any? = remember(photoRef, localRes) {
        when {
            localRes != null -> localRes
            photoRef.startsWith("data:image/") -> ImageCompressionUtil.decodeDataUriToBytes(photoRef)
            else -> photoRef
        }
    }

    val previewPainter = if (isInspection && localRes != null) painterResource(localRes) else null
    if (model == null) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.DirectionsCar,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(44.dp)
            )
        }
    } else {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun ZawaliLogoMark(
    logoImage: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        CarPhotoImage(
            photoRef = logoImage?.takeIf { it.isNotBlank() } ?: "res://img_zawali_logo",
            contentDescription = "شعار ZAWALI AUTO",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ZawaliTopHeader(
    settings: StoreSettings,
    onWhatsAppClick: () -> Unit,
    onAdminClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1280.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ZawaliLogoMark(
                        logoImage = settings.logoImage,
                        modifier = Modifier
                            .width(70.dp)
                            .height(38.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.storeName.ifBlank { StoreSettings.DEFAULT_STORE_NAME },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "معرض السيارات المستعملة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = onWhatsAppClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("header_whatsapp_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Chat,
                            contentDescription = "واتساب",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "واتساب",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = onAdminClick,
                        modifier = Modifier.testTag("header_admin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = "لوحة تحكم الإدارة",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CarStatusBadge(
    status: CarStatus,
    modifier: Modifier = Modifier
) {
    val bgColor = when (status) {
        CarStatus.AVAILABLE -> StatusAvailableColor
        CarStatus.RESERVED -> StatusReservedColor
        CarStatus.SOLD -> StatusSoldColor
    }
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = status.labelAr,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun GenericStatusChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun DemoListingBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = StatusReservedColor,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Science,
                contentDescription = "مثال تجريبي",
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "مثال تجريبي",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun CarListingCard(
    car: Car,
    onDetailsClick: (Car) -> Unit,
    onInquireClick: ((Car) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val centimesLabel = formatPriceCentimes(car.priceDzd)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("car_card_${car.id}")
            .clickable { onDetailsClick(car) },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (car.isDemoCar) StatusReservedColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Zawali Auto Post-Style Header (inspired by Facebook showroom reference)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(36.dp)
                    ) {
                        CarPhotoImage(
                            photoRef = "res://img_zawali_logo",
                            contentDescription = "شعار ZAWALI AUTO",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ZAWALI AUTO",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = car.location?.takeIf { it.isNotBlank() } ?: "الجزائر • ${car.year}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (car.isDemoCar) {
                        DemoListingBadge()
                    } else {
                        CarStatusBadge(status = car.statusEnum)
                    }
                }
            }

            // Title + Concise Arabic Description Snippet (like Zawali Auto Facebook showcase)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${car.fullTitle} • ${car.year}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!car.isDemoCar && car.hasConfirmedAvailability && car.statusEnum == CarStatus.AVAILABLE) {
                        Spacer(Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "متوفرة ومؤكدة",
                                tint = StatusAvailableColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "مؤكدة",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusAvailableColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (car.description.isNotBlank()) {
                    Text(
                        text = car.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Multi-Photo Collage (2 top + 3 bottom with +N overlay, inspired by Zawali Auto FB posts)
            Box(modifier = Modifier.fillMaxWidth()) {
                CarPhotoCollage(
                    photos = car.photos,
                    carTitle = car.fullTitle
                )

                // Signature Zawali Auto High-Contrast Centimes Price Tag
                if (centimesLabel.isNotEmpty()) {
                    Surface(
                        color = Color(0xE6111317),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = centimesLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Photo count badge + Facebook source pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!car.facebookPostUrl.isNullOrBlank()) {
                        Surface(
                            color = FacebookBlue.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Public,
                                    contentDescription = "مصدر Facebook",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Facebook",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    if (car.photos.size > 1) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoLibrary,
                                    contentDescription = "عدد الصور",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${car.photos.size} صور",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Pricing + Specs + Dual Actions Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatPriceDzd(car.priceDzd),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "الحالة: ${car.conditionEnum.labelAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = "سنة الصنع",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = car.year.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SpecMiniPill(
                        icon = Icons.Filled.Speed,
                        text = formatMileageKm(car.mileageKm),
                        modifier = Modifier.weight(1f)
                    )
                    SpecMiniPill(
                        icon = Icons.Filled.LocalGasStation,
                        text = car.fuelEnum.labelAr,
                        modifier = Modifier.weight(1f)
                    )
                    SpecMiniPill(
                        icon = Icons.Filled.Settings,
                        text = car.transmissionEnum.labelAr,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onDetailsClick(car) },
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("car_details_button_${car.id}"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "عرض التفاصيل",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (onInquireClick != null) {
                                onInquireClick(car)
                            } else {
                                onDetailsClick(car)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("car_inquire_button_${car.id}"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Chat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "استفسار",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CarPhotoCollage(
    photos: List<String>,
    carTitle: String
) {
    when {
        photos.size >= 5 -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CarPhotoImage(
                        photoRef = photos[0],
                        contentDescription = "$carTitle - صورة 1",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    )
                    CarPhotoImage(
                        photoRef = photos[1],
                        contentDescription = "$carTitle - صورة 2",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CarPhotoImage(
                        photoRef = photos[2],
                        contentDescription = "$carTitle - صورة 3",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    )
                    CarPhotoImage(
                        photoRef = photos[3],
                        contentDescription = "$carTitle - صورة 4",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        CarPhotoImage(
                            photoRef = photos[4],
                            contentDescription = "$carTitle - صورة 5",
                            modifier = Modifier.fillMaxSize()
                        )
                        val extra = photos.size - 5
                        if (extra > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.56f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+$extra",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        photos.size in 3..4 -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                CarPhotoImage(
                    photoRef = photos[0],
                    contentDescription = "$carTitle - صورة 1",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    photos.drop(1).forEachIndexed { idx, photo ->
                        CarPhotoImage(
                            photoRef = photo,
                            contentDescription = "$carTitle - صورة ${idx + 2}",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                }
            }
        }

        photos.size == 2 -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .background(Color.Black),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                CarPhotoImage(
                    photoRef = photos[0],
                    contentDescription = "$carTitle - صورة 1",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                )
                CarPhotoImage(
                    photoRef = photos[1],
                    contentDescription = "$carTitle - صورة 2",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                )
            }
        }

        else -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            ) {
                CarPhotoImage(
                    photoRef = photos.firstOrNull(),
                    contentDescription = carTitle,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.35f)
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun SpecMiniPill(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyShowroomCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.DirectionsCar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

// --- Real External Intents (Phone, WhatsApp, Facebook, Email) ---

object ExternalActions {
    fun formatAlgerianWhatsAppNumber(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") && digits.length == 10 -> "213${digits.drop(1)}"
            else -> digits
        }
    }

    fun openWhatsApp(
        context: Context,
        rawNumber: String,
        message: String,
        onUnavailable: (String) -> Unit
    ) {
        val formatted = formatAlgerianWhatsAppNumber(rawNumber)
        if (formatted.isBlank()) {
            onUnavailable("رقم واتساب لم يُضبط بعد من لوحة الإدارة. يمكنك مراسلتنا عبر فيسبوك أو نموذج الاستفسار.")
            return
        }
        val encodedMsg = Uri.encode(message)
        val uri = Uri.parse("https://wa.me/$formatted?text=$encodedMsg")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            onUnavailable("تعذر فتح واتساب على هذا الجهاز")
        }
    }

    fun dialPhone(
        context: Context,
        rawNumber: String,
        onUnavailable: (String) -> Unit
    ) {
        val cleaned = rawNumber.trim()
        if (cleaned.isBlank()) {
            onUnavailable("رقم الهاتف لم يُضبط بعد من لوحة الإدارة. يرجى استخدام نموذج طلب المعاينة أو فيسبوك.")
            return
        }
        try {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")))
        } catch (_: Exception) {
            onUnavailable("تعذر فتح تطبيق الاتصال")
        }
    }

    fun openUrl(
        context: Context,
        url: String,
        onUnavailable: (String) -> Unit
    ) {
        val target = url.trim().ifBlank { StoreSettings.DEFAULT_FACEBOOK_URL }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
        } catch (_: Exception) {
            onUnavailable("تعذر فتح الرابط الخارجي")
        }
    }

    fun sendEmail(
        context: Context,
        email: String,
        subject: String,
        onUnavailable: (String) -> Unit
    ) {
        val target = email.trim().ifBlank { StoreSettings.DEFAULT_EMAIL }
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:$target?subject=${Uri.encode(subject)}")
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            onUnavailable("تعذر فتح تطبيق البريد الإلكتروني")
        }
    }
}

val PendingStatusBadgeColor = StatusPendingColor
