package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Car
import com.example.data.CarCondition
import com.example.data.CarFilterState
import com.example.data.CarStatus
import com.example.data.FuelType
import com.example.data.InquiryType
import com.example.data.StoreSettings
import com.example.data.TransmissionType
import com.example.data.UiState
import com.example.data.ZawaliRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CarSortOption(val labelAr: String) {
    NEWEST("الأحدث"),
    PRICE_LOW("الأقل سعراً"),
    PRICE_HIGH("الأعلى سعراً"),
    YEAR_NEW("الأحدث سنةً"),
    BRAND("حسب الماركة"),
    MILEAGE_LOW("الأقل مسافة"),
    STATUS("حسب الحالة")
}

class ShowroomViewModel(
    private val repository: ZawaliRepository
) : ViewModel() {

    private val _filterState = MutableStateFlow(CarFilterState())
    val filterState: StateFlow<CarFilterState> = _filterState.asStateFlow()

    private val _appliedFilter = MutableStateFlow(CarFilterState())
    val appliedFilter: StateFlow<CarFilterState> = _appliedFilter.asStateFlow()

    private val _sortOption = MutableStateFlow(CarSortOption.NEWEST)
    val sortOption: StateFlow<CarSortOption> = _sortOption.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val firestorePublishedCars: StateFlow<UiState<List<Car>>> = repository.observePublishedCars()
        .map<List<Car>, UiState<List<Car>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing published cars", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل السيارات حالياً"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val storeSettings: StateFlow<StoreSettings> = repository.observeStoreSettings()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing store settings", firestoreError ?: error)
            emit(StoreSettings())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = StoreSettings()
        )

    // On first launch before an admin has persisted/curated the catalog, display the 8 clearly badged
    // realistic demo listings so the showroom is never empty. Once persisted or cleared by Admin, Firestore is authoritative.
    val publishedCarsState: StateFlow<UiState<List<Car>>> = combine(
        firestorePublishedCars,
        storeSettings
    ) { carsUi, settings ->
        when (carsUi) {
            is UiState.Success -> {
                if (carsUi.data.isEmpty() && !settings.isDemoCatalogSeeded) {
                    UiState.Success(com.example.data.DemoCarCatalog.DEFAULT_DEMO_CARS)
                } else {
                    carsUi
                }
            }
            is UiState.Error -> {
                if (!settings.isDemoCatalogSeeded) {
                    UiState.Success(com.example.data.DemoCarCatalog.DEFAULT_DEMO_CARS)
                } else {
                    carsUi
                }
            }
            UiState.Loading -> UiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = UiState.Loading
    )

    val filteredCars: StateFlow<List<Car>> = combine(
        publishedCarsState,
        appliedFilter,
        sortOption
    ) { state, filter, sort ->
        val cars = (state as? UiState.Success)?.data.orEmpty()
        val matched = cars.filter { filter.matches(it) }
        when (sort) {
            CarSortOption.NEWEST -> matched
            CarSortOption.PRICE_LOW -> matched.sortedBy { if (it.priceDzd <= 0L) Long.MAX_VALUE else it.priceDzd }
            CarSortOption.PRICE_HIGH -> matched.sortedByDescending { it.priceDzd }
            CarSortOption.YEAR_NEW -> matched.sortedByDescending { it.year }
            CarSortOption.BRAND -> matched.sortedWith(compareBy({ it.brand.lowercase() }, { it.model.lowercase() }))
            CarSortOption.MILEAGE_LOW -> matched.sortedBy { it.mileageKm }
            CarSortOption.STATUS -> matched.sortedBy {
                when (it.statusEnum) {
                    CarStatus.AVAILABLE -> 0
                    CarStatus.RESERVED -> 1
                    CarStatus.SOLD -> 2
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    fun updateFilterDraft(transform: (CarFilterState) -> CarFilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun applySearchFilters() {
        _appliedFilter.value = _filterState.value
    }

    fun setQuickStatusFilter(status: CarStatus?) {
        _filterState.value = _filterState.value.copy(status = status)
        _appliedFilter.value = _appliedFilter.value.copy(status = status)
    }

    fun resetFilters() {
        _filterState.value = CarFilterState()
        _appliedFilter.value = CarFilterState()
    }

    fun updateSortOption(option: CarSortOption) {
        _sortOption.value = option
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun postFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun getCarById(carId: String): Car? {
        val cars = (publishedCarsState.value as? UiState.Success)?.data.orEmpty()
        return cars.firstOrNull { it.id == carId }
            ?: com.example.data.DemoCarCatalog.DEFAULT_DEMO_CARS.firstOrNull { it.id == carId }
    }

    fun isPersistedInFirestore(carId: String?): Boolean {
        if (carId.isNullOrBlank()) return false
        val persisted = (firestorePublishedCars.value as? UiState.Success)?.data.orEmpty()
        return persisted.any { it.id == carId }
    }

    fun submitSellRequest(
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
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.submitSellRequest(
                ownerName = "",
                ownerPhone = ownerPhone,
                brand = brand,
                model = model,
                year = year,
                askingPriceDzd = askingPriceDzd,
                mileageKm = mileageKm,
                fuelType = fuelType,
                transmission = transmission,
                condition = condition,
                description = description,
                photos = photos,
                acceptedTerms = acceptedTerms
            )
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "تم إرسال إعلان سيارتك بنجاح! الطلب الآن «بانتظار مراجعة الإدارة»."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر إرسال الطلب، يرجى التحقق من البيانات والمحاولة مجدداً."
            }
        }
    }

    fun submitInquiry(
        customerName: String,
        customerPhone: String,
        inquiryType: InquiryType,
        message: String,
        carId: String? = null,
        carTitle: String? = null,
        preferredDate: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val safeCarId = carId?.takeIf { isPersistedInFirestore(it) }
            val result = repository.submitInquiry(
                customerName = customerName,
                customerPhone = customerPhone,
                inquiryType = inquiryType,
                message = message,
                carId = safeCarId,
                carTitle = carTitle,
                preferredDate = preferredDate
            )
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "تم استلام طلبك بنجاح! سيتواصل معك فريق ZAWALI AUTO قريباً."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر إرسال الطلب، يرجى المحاولة مجدداً."
            }
        }
    }

    private companion object {
        const val TAG = "ShowroomVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
