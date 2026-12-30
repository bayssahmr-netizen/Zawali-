package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Car
import com.example.data.CarStatus
import com.example.data.ImageCompressionUtil
import com.example.data.Inquiry
import com.example.data.InquiryStatus
import com.example.data.SellRequest
import com.example.data.SellRequestStatus
import com.example.data.StoreSettings
import com.example.data.UiState
import com.example.data.formatMileageKm
import com.example.data.formatPriceCentimes
import com.example.data.formatPriceDzd
import com.example.data.formatTimestampAr
import com.example.ui.components.CarPhotoImage
import com.example.ui.components.CarStatusBadge
import com.example.ui.components.DemoListingBadge
import com.example.ui.components.EmptyShowroomCard
import com.example.ui.components.ExternalActions
import com.example.ui.components.GenericStatusChip
import com.example.ui.components.PendingStatusBadgeColor
import com.example.ui.components.ZawaliLogoMark
import com.example.ui.theme.StatusAvailableColor
import com.example.ui.theme.StatusReservedColor
import com.example.ui.theme.StatusSoldColor
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.viewmodel.AdminDashboardStats
import kotlinx.coroutines.launch

private enum class AdminCarFilter(val labelAr: String) {
    ALL("الكل"),
    DEMO("أمثلة تجريبية"),
    UNCONFIRMED("بانتظار التأكيد"),
    PUBLISHED("منشورة"),
    HIDDEN("مخفية"),
    SOLD("مباعة")
}

@Composable
fun AdminOverviewTab(
    stats: AdminDashboardStats,
    settings: StoreSettings,
    onJumpToTab: (Int) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (settings.phoneNumber.isBlank() || settings.whatsappNumber.isBlank()) {
                item(key = "phone_reminder") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "أرقام الهاتف وواتساب غير مضبوطة بعد",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "انتقل إلى إعدادات المتجر لإضافة رقم الهاتف وواتساب الرسميين لتفعيل أزرار التواصل للزبائن.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            TextButton(onClick = { onJumpToTab(5) }) {
                                Text("ضبط الآن")
                            }
                        }
                    }
                }
            }

            item(key = "kpi_row_1") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KpiStatCard(
                        title = "إجمالي السيارات",
                        value = stats.totalCars.toString(),
                        icon = Icons.Filled.DirectionsCar,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onJumpToTab(1) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "السيارات المتاحة",
                        value = stats.availableCars.toString(),
                        icon = Icons.Filled.CheckCircle,
                        accent = StatusAvailableColor,
                        onClick = { onJumpToTab(1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "kpi_row_2") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KpiStatCard(
                        title = "مستوردة من Facebook",
                        value = stats.facebookImportedCount.toString(),
                        icon = Icons.Filled.CloudDownload,
                        accent = PendingStatusBadgeColor,
                        onClick = { onJumpToTab(2) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "بانتظار تأكيد التوفر",
                        value = stats.unconfirmedCarsCount.toString(),
                        icon = Icons.Filled.Verified,
                        accent = StatusReservedColor,
                        onClick = { onJumpToTab(1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "kpi_row_3") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KpiStatCard(
                        title = "السيارات المباعة",
                        value = stats.soldCars.toString(),
                        icon = Icons.Filled.Sell,
                        accent = StatusSoldColor,
                        onClick = { onJumpToTab(1) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "طلبات عرض بانتظار المراجعة",
                        value = stats.pendingReviewCount.toString(),
                        icon = Icons.Filled.HourglassTop,
                        accent = StatusReservedColor,
                        onClick = { onJumpToTab(3) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "kpi_row_4") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KpiStatCard(
                        title = "استفسارات الزبائن",
                        value = "${stats.totalInquiries} (${stats.newInquiries} جديد)",
                        icon = Icons.Filled.QuestionAnswer,
                        accent = PendingStatusBadgeColor,
                        onClick = { onJumpToTab(4) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "إجمالي طلبات العرض",
                        value = stats.totalSellRequests.toString(),
                        icon = Icons.Filled.Inbox,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onJumpToTab(3) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AdminCarsTab(
    carsState: UiState<List<Car>>,
    onAddCarClick: () -> Unit,
    onImportFacebookClick: () -> Unit,
    onEditCarClick: (Car) -> Unit,
    onConvertDemoToReal: (Car) -> Unit,
    onUpdateStatus: (String, CarStatus) -> Unit,
    onConfirmAvailability: (String, Boolean, Boolean?, CarStatus?) -> Unit,
    onTogglePublished: (String, Boolean) -> Unit,
    onDeleteCar: (String) -> Unit,
    onDeleteAllDemoCars: () -> Unit,
    onRestoreDemoCars: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    var carToDelete by remember { mutableStateOf<Car?>(null) }
    var confirmDeleteAllDemos by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(AdminCarFilter.ALL) }

    val allCars = (carsState as? UiState.Success)?.data.orEmpty()
    val demoCarsCount = allCars.count { it.isDemoCar }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val columns = when {
            maxWidth >= 1200.dp -> 3
            maxWidth >= 800.dp -> 2
            else -> 1
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1360.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "add_car_cta") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddCarClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("admin_add_car_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة سيارة", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onImportFacebookClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("admin_jump_fb_import_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("استيراد Facebook", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item(key = "admin_car_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminCarFilter.entries.forEach { filter ->
                        val suffix = if (filter == AdminCarFilter.DEMO && demoCarsCount > 0) " ($demoCarsCount)" else ""
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text("${filter.labelAr}$suffix") }
                        )
                    }
                }
            }

            if (carsState is UiState.Success) {
                item(key = "demo_management_bar") {
                    Surface(
                        color = StatusReservedColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StatusReservedColor.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Science,
                                    contentDescription = null,
                                    tint = StatusReservedColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (demoCarsCount > 0) {
                                        "يوجد $demoCarsCount أمثلة تجريبية — يمكنك تعديلها، تحويلها لإعلان فعلي، أو حذفها دفعة واحدة."
                                    } else {
                                        "تم تنظيف الأمثلة التجريبية. يمكنك استعادتها في أي وقت للمعاينة."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (demoCarsCount > 0) {
                                OutlinedButton(
                                    onClick = { confirmDeleteAllDemos = true },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("admin_delete_all_demos_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteSweep,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("حذف التجريبية", color = MaterialTheme.colorScheme.error)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onRestoreDemoCars,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("admin_restore_demos_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("استعادة الأمثلة")
                                }
                            }
                        }
                    }
                }
            }

            when (carsState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        EmptyShowroomCard(title = "تعذر تحميل السيارات", subtitle = carsState.message)
                    }
                }

                is UiState.Success -> {
                    val filtered = carsState.data.filter { car ->
                        when (selectedFilter) {
                            AdminCarFilter.ALL -> true
                            AdminCarFilter.DEMO -> car.isDemoCar
                            AdminCarFilter.UNCONFIRMED -> car.availabilityConfirmed == false || !car.published
                            AdminCarFilter.PUBLISHED -> car.published
                            AdminCarFilter.HIDDEN -> !car.published
                            AdminCarFilter.SOLD -> car.statusEnum == CarStatus.SOLD
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyShowroomCard(
                                title = "لا توجد سيارات ضمن هذا التصنيف",
                                subtitle = "يمكنك إضافة سيارة جديدة أو استيراد إعلانات صفحة Facebook من تبويب «استيراد Facebook»."
                            )
                        }
                    } else if (columns == 1) {
                        items(filtered, key = { it.id }) { car ->
                            AdminCarManagementCard(
                                car = car,
                                onEdit = { onEditCarClick(car) },
                                onConvertDemoToReal = { onConvertDemoToReal(car) },
                                onUpdateStatus = { st -> onUpdateStatus(car.id, st) },
                                onConfirmAndPublish = {
                                    onConfirmAvailability(car.id, true, true, CarStatus.AVAILABLE)
                                },
                                onTogglePublish = { onTogglePublished(car.id, !car.published) },
                                onDelete = { carToDelete = car },
                                onShowMessage = onShowMessage
                            )
                        }
                    } else {
                        val rows = filtered.chunked(columns)
                        items(rows, key = { chunk -> chunk.joinToString("_") { it.id } }) { chunk ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                chunk.forEach { car ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        AdminCarManagementCard(
                                            car = car,
                                            onEdit = { onEditCarClick(car) },
                                            onConvertDemoToReal = { onConvertDemoToReal(car) },
                                            onUpdateStatus = { st -> onUpdateStatus(car.id, st) },
                                            onConfirmAndPublish = {
                                                onConfirmAvailability(car.id, true, true, CarStatus.AVAILABLE)
                                            },
                                            onTogglePublish = { onTogglePublished(car.id, !car.published) },
                                            onDelete = { carToDelete = car },
                                            onShowMessage = onShowMessage
                                        )
                                    }
                                }
                                repeat(columns - chunk.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingDelete = carToDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { carToDelete = null },
            title = { Text("تأكيد حذف الإعلان") },
            text = { Text("هل أنت متأكد من حذف إعلان «${pendingDelete.fullTitle}» نهائياً من قاعدة البيانات؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCar(pendingDelete.id)
                        carToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف نهائي")
                }
            },
            dismissButton = {
                TextButton(onClick = { carToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (confirmDeleteAllDemos) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAllDemos = false },
            title = { Text("حذف جميع الأمثلة التجريبية") },
            text = { Text("سيتم حذف جميع الإعلانات التجريبية ($demoCarsCount سيارة) مع الإبقاء على إعلاناتك الحقيقية كما هي. هل تريد المتابعة؟") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteAllDemos = false
                        onDeleteAllDemoCars()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف جميع التجريبية")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAllDemos = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun AdminCarManagementCard(
    car: Car,
    onEdit: () -> Unit,
    onConvertDemoToReal: () -> Unit,
    onUpdateStatus: (CarStatus) -> Unit,
    onConfirmAndPublish: () -> Unit,
    onTogglePublish: () -> Unit,
    onDelete: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val needsConfirmation = !car.isDemoCar && (car.availabilityConfirmed == false || !car.published)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (needsConfirmation || car.isDemoCar) StatusReservedColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarPhotoImage(
                    photoRef = car.photos.firstOrNull(),
                    contentDescription = car.fullTitle,
                    modifier = Modifier
                        .size(width = 92.dp, height = 72.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (car.isDemoCar) {
                            DemoListingBadge()
                        }
                        CarStatusBadge(status = car.statusEnum)
                        GenericStatusChip(
                            label = if (car.published) "منشورة" else "مخفية",
                            color = if (car.published) StatusAvailableColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!car.isDemoCar && car.availabilityConfirmed == false) {
                            GenericStatusChip(
                                label = "بانتظار تأكيد التوفر",
                                color = StatusReservedColor
                            )
                        } else if (!car.isDemoCar && car.availabilityConfirmed == true) {
                            GenericStatusChip(
                                label = "التوفر مؤكد",
                                color = StatusAvailableColor
                            )
                        }
                    }
                    Text(
                        text = "${car.fullTitle} (${car.year})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${formatPriceDzd(car.priceDzd)} • ${formatMileageKm(car.mileageKm)} • ${car.photos.size} صور",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (!car.facebookPostUrl.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Filled.Link,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    TextButton(
                        onClick = { ExternalActions.openUrl(context, car.facebookPostUrl, onShowMessage) },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = "مصدر الإعلان: منشور Facebook${car.facebookPostDate?.let { " ($it)" } ?: ""}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            if (car.isDemoCar) {
                Button(
                    onClick = onConvertDemoToReal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("convert_demo_car_${car.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تحويل لإعلان حقيقي موثّق")
                }
            } else if (needsConfirmation || car.statusEnum == CarStatus.SOLD) {
                Button(
                    onClick = onConfirmAndPublish,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusAvailableColor,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = if (car.statusEnum == CarStatus.SOLD) Icons.Filled.Refresh else Icons.Filled.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (car.statusEnum == CarStatus.SOLD) {
                            "إعادة نشر السيارة كمتاحة مجدداً"
                        } else {
                            "تأكيد التوفر ونشر الإعلان للزوار"
                        }
                    )
                }
            }

            // Status quick switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CarStatus.entries.forEach { st ->
                    FilterChip(
                        selected = car.statusEnum == st,
                        onClick = { onUpdateStatus(st) },
                        label = { Text(st.labelAr) }
                    )
                }
            }

            // Actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تعديل")
                }

                OutlinedButton(
                    onClick = onTogglePublish,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = if (car.published) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (car.published) "إخفاء" else "نشر")
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "حذف الإعلان",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun AdminSellRequestsTab(
    requestsState: UiState<List<SellRequest>>,
    onApproveClick: (SellRequest) -> Unit,
    onRejectClick: (SellRequest) -> Unit,
    onDeleteRequest: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var requestToDelete by remember { mutableStateOf<SellRequest?>(null) }
    var zoomedPhotoRef by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val columns = if (maxWidth >= 900.dp) 2 else 1

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1120.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (requestsState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        EmptyShowroomCard(title = "تعذر تحميل طلبات العرض", subtitle = requestsState.message)
                    }
                }

                is UiState.Success -> {
                    if (requestsState.data.isEmpty()) {
                        item {
                            EmptyShowroomCard(
                                title = "لا توجد طلبات عرض سيارات حالياً",
                                subtitle = "أي سيارة يرسلها زبون من نموذج «اعرض سيارتك للبيع» ستظهر هنا للمراجعة ولا تُنشر إلا بعد موافقتك."
                            )
                        }
                    } else if (columns == 1) {
                        items(requestsState.data, key = { it.id }) { req ->
                            AdminSellRequestCard(
                                req = req,
                                onApproveClick = { onApproveClick(req) },
                                onRejectClick = { onRejectClick(req) },
                                onDeleteClick = { requestToDelete = req },
                                onZoomPhoto = { zoomedPhotoRef = it },
                                onCallPhone = { phone -> ExternalActions.dialPhone(context, phone, onShowMessage) },
                                onWhatsAppPhone = { phone ->
                                    ExternalActions.openWhatsApp(
                                        context = context,
                                        rawNumber = phone,
                                        message = "السلام عليكم، نتواصل معك من إدارة ZAWALI AUTO بخصوص طلب عرض سيارتك ${req.fullTitle}.",
                                        onUnavailable = onShowMessage
                                    )
                                }
                            )
                        }
                    } else {
                        val rows = requestsState.data.chunked(2)
                        items(rows, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { req ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        AdminSellRequestCard(
                                            req = req,
                                            onApproveClick = { onApproveClick(req) },
                                            onRejectClick = { onRejectClick(req) },
                                            onDeleteClick = { requestToDelete = req },
                                            onZoomPhoto = { zoomedPhotoRef = it },
                                            onCallPhone = { phone -> ExternalActions.dialPhone(context, phone, onShowMessage) },
                                            onWhatsAppPhone = { phone ->
                                                ExternalActions.openWhatsApp(
                                                    context = context,
                                                    rawNumber = phone,
                                                    message = "السلام عليكم، نتواصل معك من إدارة ZAWALI AUTO بخصوص طلب عرض سيارتك ${req.fullTitle}.",
                                                    onUnavailable = onShowMessage
                                                )
                                            }
                                        )
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingDelete = requestToDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { requestToDelete = null },
            title = { Text("تأكيد حذف الطلب") },
            text = { Text("هل أنت متأكد من حذف طلب عرض سيارة «${pendingDelete.fullTitle}» نهائياً؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRequest(pendingDelete.id)
                        requestToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف نهائي")
                }
            },
            dismissButton = {
                TextButton(onClick = { requestToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    val previewPhoto = zoomedPhotoRef
    if (previewPhoto != null) {
        Dialog(
            onDismissRequest = { zoomedPhotoRef = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { zoomedPhotoRef = null }
            ) {
                CarPhotoImage(
                    photoRef = previewPhoto,
                    contentDescription = "معاينة الصورة بالحجم الكامل",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                )
                IconButton(
                    onClick = { zoomedPhotoRef = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق المعاينة",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminSellRequestCard(
    req: SellRequest,
    onApproveClick: () -> Unit,
    onRejectClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onZoomPhoto: (String) -> Unit,
    onCallPhone: (String) -> Unit,
    onWhatsAppPhone: (String) -> Unit
) {
    val statusColor = when (req.statusEnum) {
        SellRequestStatus.PENDING_REVIEW -> StatusReservedColor
        SellRequestStatus.APPROVED -> StatusAvailableColor
        SellRequestStatus.REJECTED -> StatusSoldColor
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GenericStatusChip(label = req.statusEnum.labelAr, color = statusColor)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatTimestampAr(req.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("delete_request_${req.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "حذف الطلب",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Text(
                text = "${req.fullTitle} (${req.year})",
                style = MaterialTheme.typography.titleLarge
            )

            val centimes = formatPriceCentimes(req.askingPriceDzd)
            Text(
                text = "${formatPriceDzd(req.askingPriceDzd)} ${if (centimes.isNotEmpty()) "($centimes)" else ""} • ${formatMileageKm(req.mileageKm)}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "${req.fuelEnum.labelAr} • ${req.transmissionEnum.labelAr} • الحالة: ${req.conditionEnum.labelAr}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (req.photos.isNotEmpty()) {
                Text(
                    text = "${req.photos.size} صور مرفقة (اضغط على أي صورة للتكبير)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(req.photos) { photo ->
                        CarPhotoImage(
                            photoRef = photo,
                            contentDescription = req.fullTitle,
                            modifier = Modifier
                                .size(width = 124.dp, height = 88.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onZoomPhoto(photo) }
                        )
                    }
                }
            }

            if (req.description.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "وصف السيارة",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = req.description,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            val hasPhone = req.ownerPhone.isNotBlank()
            val hasOwnerName = req.ownerName.isNotBlank()
            if (hasPhone || hasOwnerName) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (hasOwnerName) {
                                Text(
                                    text = "مرسل الطلب: ${req.ownerName}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(
                                text = if (hasPhone) "هاتف التواصل: ${req.ownerPhone}" else "لم يُرفق رقم هاتف",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (hasPhone) {
                            Row {
                                IconButton(onClick = { onCallPhone(req.ownerPhone) }) {
                                    Icon(
                                        Icons.Filled.Call,
                                        contentDescription = "اتصال بصاحب السيارة",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onWhatsAppPhone(req.ownerPhone) }) {
                                    Icon(
                                        Icons.Filled.Chat,
                                        contentDescription = "واتساب صاحب السيارة",
                                        tint = WhatsAppGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (req.statusEnum == SellRequestStatus.PENDING_REVIEW) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onApproveClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("approve_request_${req.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusAvailableColor,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مراجعة ونشر")
                    }

                    OutlinedButton(
                        onClick = onRejectClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reject_request_${req.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("رفض")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminInquiriesTab(
    inquiriesState: UiState<List<Inquiry>>,
    onUpdateStatus: (String, InquiryStatus) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        when (inquiriesState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    EmptyShowroomCard(title = "تعذر تحميل الاستفسارات", subtitle = inquiriesState.message)
                }
            }

            is UiState.Success -> {
                if (inquiriesState.data.isEmpty()) {
                    item {
                        EmptyShowroomCard(
                            title = "لا توجد استفسارات زبائن بعد",
                            subtitle = "ستظهر هنا جميع طلبات معاينة السيارات والرسائل الواردة من الزوار."
                        )
                    }
                } else {
                    items(inquiriesState.data, key = { it.id }) { inq ->
                        val statusColor = when (inq.statusEnum) {
                            InquiryStatus.NEW -> PendingStatusBadgeColor
                            InquiryStatus.CONTACTED -> StatusReservedColor
                            InquiryStatus.COMPLETED -> StatusAvailableColor
                        }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GenericStatusChip(label = inq.statusEnum.labelAr, color = statusColor)
                                    Text(
                                        text = formatTimestampAr(inq.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Text(
                                    text = inq.typeEnum.labelAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                if (!inq.carTitle.isNullOrBlank()) {
                                    Text(
                                        text = "السيارة: ${inq.carTitle}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }

                                if (!inq.preferredDate.isNullOrBlank()) {
                                    Text(
                                        text = "الموعد المقترح: ${inq.preferredDate}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Text(text = inq.message, style = MaterialTheme.typography.bodyMedium)

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(inq.customerName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                inq.customerPhone,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    ExternalActions.dialPhone(context, inq.customerPhone, onShowMessage)
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Filled.Call,
                                                    contentDescription = "اتصال بالزبون",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    ExternalActions.openWhatsApp(
                                                        context = context,
                                                        rawNumber = inq.customerPhone,
                                                        message = "السلام عليكم ${inq.customerName}، نتواصل معك من ZAWALI AUTO بخصوص استفسارك.",
                                                        onUnavailable = onShowMessage
                                                    )
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Filled.Chat,
                                                    contentDescription = "واتساب الزبون",
                                                    tint = WhatsAppGreen
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    InquiryStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = inq.statusEnum == st,
                                            onClick = { onUpdateStatus(inq.id, st) },
                                            label = { Text(st.labelAr) }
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
}

@Composable
fun AdminSettingsTab(
    settings: StoreSettings,
    isBusy: Boolean,
    onSaveSettings: (StoreSettings) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var storeName by remember { mutableStateOf(settings.storeName) }
    var phone by remember { mutableStateOf(settings.phoneNumber) }
    var whatsapp by remember { mutableStateOf(settings.whatsappNumber) }
    var email by remember { mutableStateOf(settings.email) }
    var facebookUrl by remember { mutableStateOf(settings.facebookUrl) }
    var aboutDescription by remember { mutableStateOf(settings.aboutDescription) }
    var address by remember { mutableStateOf(settings.address.orEmpty()) }
    var workingHours by remember { mutableStateOf(settings.workingHours.orEmpty()) }
    var logoImage by remember { mutableStateOf(settings.logoImage) }

    LaunchedEffect(settings) {
        storeName = settings.storeName
        phone = settings.phoneNumber
        whatsapp = settings.whatsappNumber
        email = settings.email
        facebookUrl = settings.facebookUrl
        aboutDescription = settings.aboutDescription
        address = settings.address.orEmpty()
        workingHours = settings.workingHours.orEmpty()
        logoImage = settings.logoImage
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = ImageCompressionUtil.compressUriToDataUri(context, uri)
                if (encoded != null) logoImage = encoded
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        item(key = "logo_section") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ZawaliLogoMark(
                        logoImage = logoImage,
                        modifier = Modifier
                            .width(96.dp)
                            .height(54.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("شعار المتجر", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    logoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تغيير")
                            }
                            if (!logoImage.isNullOrBlank()) {
                                IconButton(onClick = { logoImage = null }) {
                                    Icon(Icons.Filled.Restore, contentDescription = "استعادة الشعار الأصلي")
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "fields_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("اسم المتجر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف الرسمي") },
                    placeholder = { Text("أدخل رقم الهاتف الرسمي للوسيط") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_phone_input")
                )
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("رقم واتساب") },
                    placeholder = { Text("مثال: 06XXXXXXXX أو 2136XXXXXXXX") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_whatsapp_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("البريد الإلكتروني") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = facebookUrl,
                    onValueChange = { facebookUrl = it },
                    label = { Text("رابط صفحة فيسبوك") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("العنوان / الولاية (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = workingHours,
                    onValueChange = { workingHours = it },
                    label = { Text("أوقات العمل (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = aboutDescription,
                    onValueChange = { aboutDescription = it },
                    label = { Text("وصف المتجر (من نحن)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(6.dp))

                Button(
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                storeName = storeName.trim(),
                                phoneNumber = phone.trim(),
                                whatsappNumber = whatsapp.trim(),
                                email = email.trim(),
                                facebookUrl = facebookUrl.trim(),
                                address = address.trim().ifEmpty { null },
                                workingHours = workingHours.trim().ifEmpty { null },
                                aboutDescription = aboutDescription.trim(),
                                logoImage = logoImage
                            )
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_store_settings_button"),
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
                        Text("حفظ إعدادات المتجر", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
    }
}
