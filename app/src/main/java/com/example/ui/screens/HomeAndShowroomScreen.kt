package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Car
import com.example.data.CarCondition
import com.example.data.CarFilterState
import com.example.data.CarStatus
import com.example.data.FuelType
import com.example.data.POPULAR_CAR_BRANDS
import com.example.data.StoreSettings
import com.example.data.TransmissionType
import com.example.data.UiState
import com.example.ui.components.CarListingCard
import com.example.ui.components.CarPhotoImage
import com.example.ui.components.EmptyShowroomCard
import com.example.ui.components.ZawaliLogoMark
import com.example.ui.theme.StatusReservedColor
import com.example.ui.viewmodel.CarSortOption

@Composable
fun HomeScreen(
    carsState: UiState<List<Car>>,
    filteredCars: List<Car>,
    filterDraft: CarFilterState,
    appliedFilter: CarFilterState,
    settings: StoreSettings,
    onUpdateFilter: ((CarFilterState) -> CarFilterState) -> Unit,
    onApplySearch: () -> Unit,
    onResetFilters: () -> Unit,
    onExploreCarsClick: () -> Unit,
    onSellCarClick: () -> Unit,
    onCarClick: (Car) -> Unit,
    onInquireClick: (Car) -> Unit,
    modifier: Modifier = Modifier
) {
    var filtersExpanded by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val columns = when {
            maxWidth >= 1280.dp -> 4
            maxWidth >= 960.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }
        val displayCars = if (appliedFilter.hasActiveFilters) {
            filteredCars
        } else {
            (carsState as? UiState.Success)?.data.orEmpty().take(if (columns == 3) 9 else 8)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1440.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Hero Showroom Section
            item(key = "hero") {
                ShowroomHeroCard(
                    settings = settings,
                    onExploreCarsClick = onExploreCarsClick,
                    onSellCarClick = onSellCarClick
                )
            }

            // Practical Search & Filter Engine
            item(key = "search_panel") {
                SearchFilterPanel(
                    filterDraft = filterDraft,
                    expanded = filtersExpanded,
                    onToggleExpanded = { filtersExpanded = !filtersExpanded },
                    onUpdateFilter = onUpdateFilter,
                    onSearchClick = {
                        onApplySearch()
                        filtersExpanded = false
                    },
                    onResetClick = onResetFilters
                )
            }

            // Section Header: Latest Cars
            item(key = "latest_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (appliedFilter.hasActiveFilters) "نتائج البحث" else "أحدث السيارات المعروضة",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (appliedFilter.hasActiveFilters) {
                                "تم العثور على ${filteredCars.size} سيارة مطابقة"
                            } else {
                                "إعلانات موثقة ومراجعة من إدارة ZAWALI AUTO"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    TextButton(
                        onClick = onExploreCarsClick,
                        modifier = Modifier.testTag("view_all_cars_button")
                    ) {
                        Text("عرض الكل")
                    }
                }
            }

            when (carsState) {
                is UiState.Loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "error") {
                        EmptyShowroomCard(
                            title = "تعذر تحميل الإعلانات",
                            subtitle = carsState.message
                        )
                    }
                }

                is UiState.Success -> {
                    if (displayCars.isEmpty()) {
                        item(key = "empty") {
                            EmptyShowroomCard(
                                title = if (appliedFilter.hasActiveFilters) {
                                    "لا توجد سيارات مطابقة لمعايير البحث"
                                } else {
                                    "لا توجد سيارات منشورة حالياً"
                                },
                                subtitle = if (appliedFilter.hasActiveFilters) {
                                    "جرّب تعديل السعر أو الماركة أو إعادة ضبط التصفية لمشاهدة جميع السيارات."
                                } else {
                                    "جميع السيارات تُراجع من الإدارة قبل النشر لضمان المصداقية. يمكنك عرض سيارتك للبيع الآن!"
                                },
                                actionLabel = if (appliedFilter.hasActiveFilters) "إعادة ضبط البحث" else "اعرض سيارتك للبيع",
                                onActionClick = if (appliedFilter.hasActiveFilters) onResetFilters else onSellCarClick
                            )
                        }
                    } else if (columns > 1) {
                        val rows = displayCars.chunked(columns)
                        items(rows, key = { chunk -> chunk.joinToString("_") { it.id } }) { rowCars ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                rowCars.forEach { car ->
                                    CarListingCard(
                                        car = car,
                                        onDetailsClick = onCarClick,
                                        onInquireClick = onInquireClick,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowCars.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(displayCars, key = { it.id }) { car ->
                            CarListingCard(
                                car = car,
                                onDetailsClick = onCarClick,
                                onInquireClick = onInquireClick
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun ShowroomScreen(
    carsState: UiState<List<Car>>,
    filteredCars: List<Car>,
    filterDraft: CarFilterState,
    appliedFilter: CarFilterState,
    sortOption: CarSortOption,
    onUpdateFilter: ((CarFilterState) -> CarFilterState) -> Unit,
    onStatusFilterChange: (CarStatus?) -> Unit,
    onApplySearch: () -> Unit,
    onResetFilters: () -> Unit,
    onSortChange: (CarSortOption) -> Unit,
    onSellCarClick: () -> Unit,
    onCarClick: (Car) -> Unit,
    onInquireClick: (Car) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilters by remember { mutableStateOf(false) }
    val allPublished = (carsState as? UiState.Success)?.data.orEmpty()
    val availableCount = allPublished.count { it.statusEnum == CarStatus.AVAILABLE }
    val reservedCount = allPublished.count { it.statusEnum == CarStatus.RESERVED }
    val soldCount = allPublished.count { it.statusEnum == CarStatus.SOLD }
    val demoCount = allPublished.count { it.isDemoCar }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val columns = when {
            maxWidth >= 1280.dp -> 4
            maxWidth >= 960.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1440.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "showroom_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "السيارات المعروضة",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${filteredCars.size} سيارة مطابقة للعرض",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showFilters = !showFilters },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("toggle_showroom_filters_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FilterList,
                            contentDescription = "تصفية",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (showFilters) "إخفاء الفلتر" else "بحث وتصفية")
                    }
                }
            }

            // Quick Status Tabs (All / Available / Reserved / Sold)
            item(key = "status_tabs_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = appliedFilter.status == null,
                        onClick = { onStatusFilterChange(null) },
                        label = { Text("الكل (${allPublished.size})") },
                        modifier = Modifier.testTag("status_tab_all")
                    )
                    FilterChip(
                        selected = appliedFilter.status == CarStatus.AVAILABLE,
                        onClick = { onStatusFilterChange(CarStatus.AVAILABLE) },
                        label = { Text("متاحة ($availableCount)") },
                        modifier = Modifier.testTag("status_tab_available")
                    )
                    FilterChip(
                        selected = appliedFilter.status == CarStatus.RESERVED,
                        onClick = { onStatusFilterChange(CarStatus.RESERVED) },
                        label = { Text("محجوزة / قيد البيع ($reservedCount)") },
                        modifier = Modifier.testTag("status_tab_reserved")
                    )
                    FilterChip(
                        selected = appliedFilter.status == CarStatus.SOLD,
                        onClick = { onStatusFilterChange(CarStatus.SOLD) },
                        label = { Text("مباعة ($soldCount)") },
                        modifier = Modifier.testTag("status_tab_sold")
                    )
                }
            }

            // Sort chips (Newest, Price, Year, Brand, Mileage, Status)
            item(key = "sort_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CarSortOption.entries.forEach { option ->
                        FilterChip(
                            selected = sortOption == option,
                            onClick = { onSortChange(option) },
                            label = { Text(option.labelAr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            if (demoCount > 0) {
                item(key = "demo_notice_banner") {
                    Surface(
                        color = StatusReservedColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StatusReservedColor.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Science,
                                contentDescription = "معلومة أمثلة تجريبية",
                                tint = StatusReservedColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "الإعلانات التي تحمل شارة «مثال تجريبي» ($demoCount سيارة) هي نماذج عرض واقعية لتجربة المعرض، ويمكن للإدارة تعديلها أو استبدالها أو حذفها من لوحة التحكم.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item(key = "showroom_filters") {
                AnimatedVisibility(visible = showFilters) {
                    SearchFilterPanel(
                        filterDraft = filterDraft,
                        expanded = true,
                        onToggleExpanded = { showFilters = false },
                        onUpdateFilter = onUpdateFilter,
                        onSearchClick = {
                            onApplySearch()
                            showFilters = false
                        },
                        onResetClick = onResetFilters
                    )
                }
            }

            when (carsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        EmptyShowroomCard(
                            title = "خطأ في الاتصال بالمعرض",
                            subtitle = carsState.message
                        )
                    }
                }

                is UiState.Success -> {
                    if (filteredCars.isEmpty()) {
                        item {
                            EmptyShowroomCard(
                                title = if (appliedFilter.hasActiveFilters) {
                                    "لا توجد نتائج مطابقة"
                                } else {
                                    "المعرض قيد التحديث حالياً"
                                },
                                subtitle = if (appliedFilter.hasActiveFilters) {
                                    "أعد ضبط معايير البحث أو غيّر حالة التصنيف لمشاهدة السيارات المتوفرة."
                                } else {
                                    "لا توجد سيارات منشورة بعد. أضف سيارتك للبيع لتراجعها الإدارة وتنشرها في المعرض."
                                },
                                actionLabel = if (appliedFilter.hasActiveFilters) "مسح التصفية" else "أضف سيارتك للبيع",
                                onActionClick = if (appliedFilter.hasActiveFilters) onResetFilters else onSellCarClick
                            )
                        }
                    } else if (columns > 1) {
                        val rows = filteredCars.chunked(columns)
                        items(rows, key = { chunk -> chunk.joinToString("_") { it.id } }) { rowCars ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                rowCars.forEach { car ->
                                    CarListingCard(
                                        car = car,
                                        onDetailsClick = onCarClick,
                                        onInquireClick = onInquireClick,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowCars.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(filteredCars, key = { it.id }) { car ->
                            CarListingCard(
                                car = car,
                                onDetailsClick = onCarClick,
                                onInquireClick = onInquireClick
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ShowroomHeroCard(
    settings: StoreSettings,
    onExploreCarsClick: () -> Unit,
    onSellCarClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
        ) {
            CarPhotoImage(
                photoRef = "res://img_hero_showroom",
                contentDescription = "معرض ZAWALI AUTO للسيارات المستعملة",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC0B0D10),
                                Color(0x8814171E),
                                Color(0xEE0B0D10)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZawaliLogoMark(
                        logoImage = settings.logoImage,
                        modifier = Modifier
                            .width(86.dp)
                            .height(44.dp)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "وساطة وتسويق موثوق",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "تبحث عن سيارة؟ أو حاب تبيع سيارتك؟\nZAWALI AUTO يقرّبك من الاختيار المناسب.",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExploreCarsClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hero_explore_cars_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DirectionsCar,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "اكتشف السيارات",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = onSellCarClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hero_sell_car_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.4f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "اعرض سيارتك للبيع",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchFilterPanel(
    filterDraft: CarFilterState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onUpdateFilter: ((CarFilterState) -> CarFilterState) -> Unit,
    onSearchClick: () -> Unit,
    onResetClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "ابحث عن سيارتك",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                TextButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier.testTag("toggle_advanced_filters_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (expanded) "خيارات أقل" else "تصفية متقدمة")
                }
            }

            // Quick Brand & Model Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = filterDraft.brandQuery,
                    onValueChange = { v -> onUpdateFilter { it.copy(brandQuery = v) } },
                    label = { Text("الماركة") },
                    placeholder = { Text("مثال: Nissan") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("filter_brand_input")
                )
                OutlinedTextField(
                    value = filterDraft.modelQuery,
                    onValueChange = { v -> onUpdateFilter { it.copy(modelQuery = v) } },
                    label = { Text("الموديل") },
                    placeholder = { Text("مثال: Sunny") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("filter_model_input")
                )
            }

            // Popular Brand Quick Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                POPULAR_CAR_BRANDS.take(8).forEach { brand ->
                    val selected = filterDraft.brandQuery.equals(brand, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onUpdateFilter {
                                it.copy(brandQuery = if (selected) "" else brand)
                            }
                        },
                        label = { Text(brand) }
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = filterDraft.yearQuery,
                            onValueChange = { v ->
                                onUpdateFilter { it.copy(yearQuery = v.filter { ch -> ch.isDigit() }.take(4)) }
                            },
                            label = { Text("سنة الصنع") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = filterDraft.maxMileageKm,
                            onValueChange = { v ->
                                onUpdateFilter { it.copy(maxMileageKm = v.filter { ch -> ch.isDigit() }) }
                            },
                            label = { Text("أقصى كيلومترات") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = filterDraft.minPriceDzd,
                            onValueChange = { v ->
                                onUpdateFilter { it.copy(minPriceDzd = v.filter { ch -> ch.isDigit() }) }
                            },
                            label = { Text("السعر الأدنى (دج)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = filterDraft.maxPriceDzd,
                            onValueChange = { v ->
                                onUpdateFilter { it.copy(maxPriceDzd = v.filter { ch -> ch.isDigit() }) }
                            },
                            label = { Text("السعر الأعلى (دج)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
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
                                selected = filterDraft.fuelType == fuel,
                                onClick = {
                                    onUpdateFilter {
                                        it.copy(fuelType = if (it.fuelType == fuel) null else fuel)
                                    }
                                },
                                label = { Text(fuel.labelAr) }
                            )
                        }
                    }

                    Text("ناقل الحركة", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TransmissionType.entries.forEach { trans ->
                            FilterChip(
                                selected = filterDraft.transmission == trans,
                                onClick = {
                                    onUpdateFilter {
                                        it.copy(transmission = if (it.transmission == trans) null else trans)
                                    }
                                },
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
                                selected = filterDraft.condition == cond,
                                onClick = {
                                    onUpdateFilter {
                                        it.copy(condition = if (it.condition == cond) null else cond)
                                    }
                                },
                                label = { Text(cond.labelAr) }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSearchClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("search_cars_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("بحث", style = MaterialTheme.typography.labelLarge)
                }

                if (filterDraft.hasActiveFilters) {
                    OutlinedButton(
                        onClick = onResetClick,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("reset_filters_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "إعادة ضبط",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
