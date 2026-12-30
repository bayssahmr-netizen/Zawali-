package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Car
import com.example.data.CarStatus
import com.example.data.CsvAndExcelImporter
import com.example.data.DeduplicationUtil
import com.example.data.FacebookPostParser
import com.example.data.ImportSource
import com.example.data.ImportedCarDraft
import com.example.data.Inquiry
import com.example.data.InquiryStatus
import com.example.data.MetaGraphApiClient
import com.example.data.SellRequest
import com.example.data.SellRequestStatus
import com.example.data.StoreSettings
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

data class AdminDashboardStats(
    val totalCars: Int = 0,
    val availableCars: Int = 0,
    val soldCars: Int = 0,
    val demoCarsCount: Int = 0,
    val unconfirmedCarsCount: Int = 0,
    val facebookImportedCount: Int = 0,
    val pendingReviewCount: Int = 0,
    val totalInquiries: Int = 0,
    val newInquiries: Int = 0,
    val totalSellRequests: Int = 0
)

class AdminViewModel(
    private val repository: ZawaliRepository,
    private val adminUid: String
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _importDrafts = MutableStateFlow<List<ImportedCarDraft>>(emptyList())
    val importDrafts: StateFlow<List<ImportedCarDraft>> = _importDrafts.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _importNotice = MutableStateFlow<String?>(null)
    val importNotice: StateFlow<String?> = _importNotice.asStateFlow()

    val allCarsState: StateFlow<UiState<List<Car>>> = repository.observeAllCarsAdmin()
        .map<List<Car>, UiState<List<Car>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Admin cars stream error for $adminUid", firestoreError ?: error)
            emit(UiState.Error(firestoreError?.localizedMessage ?: "تعذر تحميل السيارات"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val sellRequestsState: StateFlow<UiState<List<SellRequest>>> = repository.observeSellRequestsAdmin()
        .map<List<SellRequest>, UiState<List<SellRequest>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Admin sell requests stream error for $adminUid", firestoreError ?: error)
            emit(UiState.Error(firestoreError?.localizedMessage ?: "تعذر تحميل طلبات عرض السيارات"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val inquiriesState: StateFlow<UiState<List<Inquiry>>> = repository.observeInquiriesAdmin()
        .map<List<Inquiry>, UiState<List<Inquiry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Admin inquiries stream error for $adminUid", firestoreError ?: error)
            emit(UiState.Error(firestoreError?.localizedMessage ?: "تعذر تحميل الاستفسارات"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val storeSettings: StateFlow<StoreSettings> = repository.observeStoreSettings()
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            emit(StoreSettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StoreSettings())

    val stats: StateFlow<AdminDashboardStats> = combine(
        allCarsState,
        sellRequestsState,
        inquiriesState
    ) { carsUi, reqsUi, inqsUi ->
        val cars = (carsUi as? UiState.Success)?.data.orEmpty()
        val reqs = (reqsUi as? UiState.Success)?.data.orEmpty()
        val inqs = (inqsUi as? UiState.Success)?.data.orEmpty()
        AdminDashboardStats(
            totalCars = cars.size,
            availableCars = cars.count { it.statusEnum == CarStatus.AVAILABLE && it.published },
            soldCars = cars.count { it.statusEnum == CarStatus.SOLD },
            demoCarsCount = cars.count { it.isDemoCar },
            unconfirmedCarsCount = cars.count { it.availabilityConfirmed == false || !it.published },
            facebookImportedCount = cars.count {
                !it.facebookPostUrl.isNullOrBlank() ||
                    it.importSourceEnum == ImportSource.FACEBOOK_GRAPH ||
                    it.importSourceEnum == ImportSource.FACEBOOK_URL
            },
            pendingReviewCount = reqs.count { it.statusEnum == SellRequestStatus.PENDING_REVIEW },
            totalInquiries = inqs.size,
            newInquiries = inqs.count { it.statusEnum == InquiryStatus.NEW },
            totalSellRequests = reqs.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AdminDashboardStats())

    init {
        viewModelScope.launch {
            repository.ensureInitialAdminSeed()
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearImportNotice() {
        _importNotice.value = null
    }

    fun saveCar(car: Car, isEdit: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (isEdit) {
                repository.updateCar(car).map { car.id }
            } else {
                val existing = (allCarsState.value as? UiState.Success)?.data.orEmpty()
                if (DeduplicationUtil.isDuplicate(car, existing)) {
                    Result.failure(IllegalStateException("هذه السيارة موجودة مسبقاً في قاعدة البيانات (تم منع التكرار)."))
                } else {
                    repository.createCar(car)
                }
            }
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = if (isEdit) "تم تحديث بيانات السيارة بنجاح" else "تمت إضافة السيارة بنجاح"
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر حفظ بيانات السيارة"
            }
        }
    }

    fun updateCarStatus(carId: String, status: CarStatus) {
        viewModelScope.launch {
            repository.updateCarStatus(carId, status).onSuccess {
                _feedbackMessage.value = "تم تغيير حالة السيارة إلى «${status.labelAr}»"
            }.onFailure {
                _feedbackMessage.value = "تعذر تحديث حالة السيارة"
            }
        }
    }

    fun confirmCarAvailability(
        carId: String,
        confirmed: Boolean,
        publishNow: Boolean? = null,
        status: CarStatus? = null
    ) {
        viewModelScope.launch {
            repository.confirmCarAvailability(carId, confirmed, publishNow, status).onSuccess {
                _feedbackMessage.value = when {
                    confirmed && publishNow == true -> "تم تأكيد توفر السيارة ونشرها في المتجر!"
                    confirmed -> "تم تأكيد توفر السيارة"
                    else -> "تم إلغاء تأكيد التوفر"
                }
            }.onFailure {
                _feedbackMessage.value = "تعذر تحديث حالة التوفر"
            }
        }
    }

    fun toggleCarPublished(carId: String, published: Boolean) {
        viewModelScope.launch {
            repository.toggleCarPublished(carId, published).onSuccess {
                _feedbackMessage.value = if (published) "تم نشر الإعلان في الواجهة العامة" else "تم إخفاء الإعلان من الواجهة العامة"
            }.onFailure {
                _feedbackMessage.value = "تعذر تغيير حالة النشر"
            }
        }
    }

    fun deleteCar(carId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteCar(carId)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "تم حذف الإعلان بنجاح"
            }.onFailure {
                _feedbackMessage.value = "تعذر حذف الإعلان"
            }
        }
    }

    fun deleteAllDemoCars() {
        val demoIds = (allCarsState.value as? UiState.Success)
            ?.data
            .orEmpty()
            .filter { it.isDemoCar }
            .map { it.id }
        if (demoIds.isEmpty()) {
            _feedbackMessage.value = "لا توجد أمثلة تجريبية لحذفها حالياً"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteAllDemoCars(demoIds)
            _isBusy.value = false
            result.onSuccess { count ->
                _feedbackMessage.value = "تم حذف جميع الأمثلة التجريبية ($count سيارات) بنجاح"
            }.onFailure {
                _feedbackMessage.value = "تعذر حذف الأمثلة التجريبية"
            }
        }
    }

    fun restoreDemoCars() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.restoreDemoCars()
            _isBusy.value = false
            result.onSuccess { count ->
                _feedbackMessage.value = "تمت استعادة الأمثلة التجريبية ($count سيارات) بنجاح"
            }.onFailure {
                _feedbackMessage.value = "تعذر استعادة الأمثلة التجريبية"
            }
        }
    }

    // --- Facebook, CSV/Excel & Photo Folder Import Pipeline ---

    fun importFromMetaGraph(pageIdOrHandle: String, pageAccessToken: String) {
        viewModelScope.launch {
            _isImporting.value = true
            _importNotice.value = null
            val result = MetaGraphApiClient.fetchPagePosts(pageIdOrHandle, pageAccessToken)
            _isImporting.value = false
            result.onSuccess { fetched ->
                mergeIntoStagingQueue(fetched)
                _importNotice.value = "تم جلب ${fetched.size} منشوراً عبر Meta Graph API بنجاح. راجعها وأكّد توفر كل سيارة قبل النشر."
            }.onFailure { err ->
                _importNotice.value = err.message ?: "تعذر الاتصال بـ Meta Graph API"
            }
        }
    }

    fun parseAndStageFacebookPost(
        rawText: String,
        postUrl: String?,
        postDate: String?,
        photos: List<String>
    ): Boolean {
        val cleanText = rawText.trim()
        val cleanUrl = postUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanText.isBlank() && cleanUrl.isNullOrBlank()) {
            _importNotice.value = "يرجى إدخال رابط منشور Facebook أو لصق نص الإعلان أولاً."
            return false
        }
        val draft = FacebookPostParser.parsePost(
            rawText = cleanText,
            facebookPostUrl = cleanUrl,
            facebookPostDate = postDate?.trim()?.takeIf { it.isNotEmpty() },
            photos = photos,
            importSource = ImportSource.FACEBOOK_URL
        )
        mergeIntoStagingQueue(listOf(draft))
        _importNotice.value = "تم استخراج بيانات الإعلان وإضافته إلى قائمة المعاينة أدناه."
        return true
    }

    fun importSpreadsheetUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isImporting.value = true
            _importNotice.value = null
            val result = CsvAndExcelImporter.parseDocumentUri(context, uri)
            _isImporting.value = false
            result.onSuccess { outcome ->
                mergeIntoStagingQueue(outcome.drafts)
                val skippedText = if (outcome.skippedRows > 0) " (تم تجاهل ${outcome.skippedRows} صفوف فارغة)" else ""
                _importNotice.value = "تم استخراج ${outcome.drafts.size} إعلاناً من الملف$skippedText. راجعها في قائمة المعاينة أدناه."
            }.onFailure { err ->
                _importNotice.value = err.message ?: "تعذر قراءة الملف المختار"
            }
        }
    }

    fun attachPhotosToDraft(draftId: String, newPhotos: List<String>, replaceExisting: Boolean = false) {
        if (newPhotos.isEmpty()) return
        _importDrafts.value = _importDrafts.value.map { draft ->
            if (draft.draftId == draftId) {
                val merged = if (replaceExisting) {
                    newPhotos.take(ZawaliRepository.MAX_PHOTOS)
                } else {
                    (draft.photos + newPhotos).distinct().take(ZawaliRepository.MAX_PHOTOS)
                }
                draft.copy(photos = merged)
            } else {
                draft
            }
        }
        _feedbackMessage.value = "تم إرفاق ${newPhotos.size} صور بالمسودة"
    }

    fun removeImportDraft(draftId: String) {
        _importDrafts.value = _importDrafts.value.filterNot { it.draftId == draftId }
    }

    fun clearImportDrafts() {
        _importDrafts.value = emptyList()
    }

    fun saveSingleDraft(draftId: String, editedCar: Car, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val existing = (allCarsState.value as? UiState.Success)?.data.orEmpty()
            if (DeduplicationUtil.isDuplicate(editedCar, existing)) {
                _feedbackMessage.value = "تم منع التكرار: هذه السيارة أو رابط منشورها موجود مسبقاً في المتجر."
                return@launch
            }
            _isBusy.value = true
            val result = repository.createCar(editedCar)
            _isBusy.value = false
            result.onSuccess {
                removeImportDraft(draftId)
                _feedbackMessage.value = if (editedCar.published) {
                    "تم تأكيد ونشر السيارة المستوردة في المعرض!"
                } else {
                    "تم حفظ السيارة المستوردة كمسودة بانتظار تأكيد التوفر."
                }
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر حفظ الإعلان المستورد"
            }
        }
    }

    fun saveAllNonDuplicateDraftsAsHidden() {
        val currentDrafts = _importDrafts.value
        if (currentDrafts.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            val existing = (allCarsState.value as? UiState.Success)?.data.orEmpty()
            // Always import batch cars as unpublished & unconfirmed until Admin verifies real availability
            val candidates = currentDrafts.map { it.toCar(published = false, availabilityConfirmed = false) }
            val result = repository.importCarsWithDeduplication(candidates, existing)
            _isBusy.value = false
            result.onSuccess { outcome ->
                _importDrafts.value = emptyList()
                _feedbackMessage.value = if (outcome.importedCount > 0) {
                    "تم حفظ ${outcome.importedCount} سيارة كمسودات بانتظار تأكيد التوفر" +
                        if (outcome.skippedDuplicatesCount > 0) " (وتجاهل ${outcome.skippedDuplicatesCount} مكررة)" else ""
                } else {
                    "جميع السيارات في القائمة موجودة مسبقاً (تم تجاهل ${outcome.skippedDuplicatesCount} مكررة)."
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر استيراد الدفعة"
            }
        }
    }

    private fun mergeIntoStagingQueue(incoming: List<ImportedCarDraft>) {
        val current = _importDrafts.value.toMutableList()
        val seenKeys = current.map { it.dedupeKey }.toMutableSet()
        for (item in incoming) {
            if (item.dedupeKey.isBlank() || seenKeys.add(item.dedupeKey)) {
                current.add(0, item)
            }
        }
        _importDrafts.value = current
    }

    fun approveSellRequestAndPublish(
        requestId: String,
        carToPublish: Car,
        adminNotes: String = "",
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.approveSellRequestAndPublish(requestId, carToPublish, adminNotes)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "تم قبول الطلب ونشر السيارة في المتجر مباشرة!"
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر قبول ونشر الطلب"
            }
        }
    }

    fun rejectSellRequest(requestId: String, adminNotes: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.rejectSellRequest(requestId, adminNotes)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "تم رفض الطلب وحفظ الحالة"
            }.onFailure {
                _feedbackMessage.value = "تعذر رفض الطلب"
            }
        }
    }

    fun deleteSellRequest(requestId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteSellRequest(requestId)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "تم حذف طلب عرض السيارة نهائياً"
            }.onFailure {
                _feedbackMessage.value = "تعذر حذف طلب عرض السيارة"
            }
        }
    }

    fun updateInquiryStatus(inquiryId: String, status: InquiryStatus, adminNotes: String? = null) {
        viewModelScope.launch {
            repository.updateInquiryStatus(inquiryId, status, adminNotes).onSuccess {
                _feedbackMessage.value = "تم تحديث حالة المتابعة إلى «${status.labelAr}»"
            }.onFailure {
                _feedbackMessage.value = "تعذر تحديث حالة الاستفسار"
            }
        }
    }

    fun saveStoreSettings(settings: StoreSettings) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveStoreSettings(settings)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "تم حفظ إعدادات المتجر وتحديثها فوراً للزوار"
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر حفظ الإعدادات"
            }
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "AdminVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
