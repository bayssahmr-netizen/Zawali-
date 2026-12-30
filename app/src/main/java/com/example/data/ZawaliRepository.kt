package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ZawaliRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireSignedInUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب الإدارة أولاً.")
    }

    // --- Admin Verification ---

    suspend fun verifyAdminAccess(user: FirebaseUser?): Boolean {
        if (user == null || user.uid.isBlank()) return false
        val email = user.email?.lowercase()?.trim()
        if (user.isEmailVerified && email != null && email in BOOTSTRAPPED_ADMIN_EMAILS) {
            return true
        }
        return try {
            val doc = db.collection(COLLECTION_ADMINS).document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "$COLLECTION_ADMINS/${user.uid}")
            false
        }
    }

    // --- Public Customer Streams (No account required) ---

    fun observePublishedCars(): Flow<List<Car>> =
        db.collection(COLLECTION_CARS)
            .whereEqualTo("published", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Car::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, COLLECTION_CARS)
                throw error
            }

    fun observeStoreSettings(): Flow<StoreSettings> =
        db.collection(COLLECTION_SETTINGS)
            .document(DOC_SETTINGS_MAIN)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        StoreSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: StoreSettings()
                } else {
                    StoreSettings()
                }
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(
                    firestoreError ?: error,
                    OperationType.GET,
                    "$COLLECTION_SETTINGS/$DOC_SETTINGS_MAIN"
                )
                throw error
            }

    // --- Public Customer Submissions (No account required) ---

    suspend fun submitSellRequest(
        ownerName: String = "",
        ownerPhone: String = "",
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
        acceptedTerms: Boolean
    ): Result<String> {
        val docRef = db.collection(COLLECTION_SELL_REQUESTS).document()
        return try {
            val cleanName = ownerName.trim().take(80)
            val cleanPhone = ownerPhone.trim().take(25)
            val cleanBrand = brand.trim()
            val cleanModel = model.trim()
            val cleanDescription = description.trim()
            if (cleanPhone.isNotEmpty()) {
                require(cleanPhone.length in 8..25) { "يرجى إدخال رقم هاتف صحيح أو تركه فارغاً" }
            }
            require(cleanBrand.length in 1..60) { "يرجى إدخال ماركة السيارة" }
            require(cleanModel.length in 1..80) { "يرجى إدخال موديل السيارة" }
            require(year in 1960..2030) { "سنة الصنع يجب أن تكون بين 1960 و 2030" }
            require(askingPriceDzd in 0L..1_000_000_000L) { "يرجى إدخال سعر صحيح" }
            require(mileageKm in 0L..2_000_000L) { "يرجى إدخال عدد كيلومترات صحيح" }
            require(cleanDescription.length in 5..3000) { "يرجى كتابة وصف تفصيلي واضح للسيارة (5 أحرف على الأقل)" }
            require(acceptedTerms) { "يجب الموافقة على شروط نشر الإعلان" }

            val sanitizedPhotos = photos.take(MAX_PHOTOS).filter { it.length <= MAX_PHOTO_LEN }
            val payload = mapOf<String, Any?>(
                "ownerName" to cleanName.takeIf { it.isNotEmpty() },
                "ownerPhone" to cleanPhone.takeIf { it.isNotEmpty() },
                "brand" to cleanBrand,
                "model" to cleanModel,
                "year" to year,
                "askingPriceDzd" to askingPriceDzd,
                "mileageKm" to mileageKm,
                "fuelType" to fuelType.key,
                "transmission" to transmission.key,
                "condition" to condition.key,
                "description" to cleanDescription.take(3000),
                "photos" to sanitizedPhotos,
                "acceptedTerms" to true,
                "status" to SellRequestStatus.PENDING_REVIEW.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitInquiry(
        customerName: String,
        customerPhone: String,
        inquiryType: InquiryType,
        message: String,
        carId: String? = null,
        carTitle: String? = null,
        preferredDate: String? = null
    ): Result<String> {
        val docRef = db.collection(COLLECTION_INQUIRIES).document()
        return try {
            val cleanName = customerName.trim()
            val cleanPhone = customerPhone.trim()
            val cleanMessage = message.trim()
            require(cleanName.length in 2..80) { "يرجى إدخال الاسم الكامل" }
            require(cleanPhone.length in 8..25) { "يرجى إدخال رقم هاتف صالح للتواصل" }
            require(cleanMessage.length in 2..1500) { "يرجى كتابة تفاصيل الطلب أو الاستفسار" }

            val rawMap = mapOf<String, Any?>(
                "customerName" to cleanName,
                "customerPhone" to cleanPhone,
                "inquiryType" to inquiryType.key,
                "message" to cleanMessage,
                "status" to InquiryStatus.NEW.key,
                "carId" to carId?.trim()?.takeIf { it.isNotEmpty() },
                "carTitle" to carTitle?.trim()?.take(140)?.takeIf { it.isNotEmpty() },
                "preferredDate" to preferredDate?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(rawMap).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Admin Streams (Strictly authenticated Admin only) ---

    fun observeAllCarsAdmin(): Flow<List<Car>> = flow {
        val uid = requireSignedInUid()
        emitAll(
            db.collection(COLLECTION_CARS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Car::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, COLLECTION_CARS)
                    }
                    throw error
                }
        )
    }

    fun observeSellRequestsAdmin(): Flow<List<SellRequest>> = flow {
        val uid = requireSignedInUid()
        emitAll(
            db.collection(COLLECTION_SELL_REQUESTS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SellRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(
                            firestoreError ?: error,
                            OperationType.LIST,
                            COLLECTION_SELL_REQUESTS
                        )
                    }
                    throw error
                }
        )
    }

    fun observeInquiriesAdmin(): Flow<List<Inquiry>> = flow {
        val uid = requireSignedInUid()
        emitAll(
            db.collection(COLLECTION_INQUIRIES)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Inquiry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(
                            firestoreError ?: error,
                            OperationType.LIST,
                            COLLECTION_INQUIRIES
                        )
                    }
                    throw error
                }
        )
    }

    // --- Admin Initial Seed (Settings + Initial Pending Nissan Sunny Review Entry) ---

    suspend fun ensureInitialAdminSeed(): Result<Unit> {
        return try {
            requireSignedInUid()
            val settingsRef = db.collection(COLLECTION_SETTINGS).document(DOC_SETTINGS_MAIN)
            val settingsSnap = settingsRef.get().await()
            val alreadySeededDemo = settingsSnap.getBoolean("demoCatalogSeeded") == true

            if (!settingsSnap.exists()) {
                val defaultSettings = mapOf(
                    "storeName" to StoreSettings.DEFAULT_STORE_NAME,
                    "phoneNumber" to "",
                    "whatsappNumber" to "",
                    "email" to StoreSettings.DEFAULT_EMAIL,
                    "facebookUrl" to StoreSettings.DEFAULT_FACEBOOK_URL,
                    "aboutDescription" to StoreSettings.DEFAULT_ABOUT_DESCRIPTION,
                    "demoCatalogSeeded" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                settingsRef.set(defaultSettings).await()
            } else if (!alreadySeededDemo) {
                settingsRef.update(
                    mapOf(
                        "demoCatalogSeeded" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Seed the 8 clearly badged realistic demo cars once so Admin can edit, convert, or delete them
            if (!alreadySeededDemo) {
                val batch = db.batch()
                var seededCount = 0
                for (demoCar in DemoCarCatalog.DEFAULT_DEMO_CARS) {
                    val carRef = db.collection(COLLECTION_CARS).document(demoCar.id)
                    if (!carRef.get().await().exists()) {
                        batch.set(carRef, buildCarCreateMap(demoCar))
                        seededCount++
                    }
                }
                if (seededCount > 0) {
                    batch.commit().await()
                }
            }

            // Initial Nissan Sunny entry placed strictly in "pending_review" (NOT published automatically)
            val initialRequestRef = db.collection(COLLECTION_SELL_REQUESTS).document(INITIAL_NISSAN_DOC_ID)
            if (!initialRequestRef.get().await().exists()) {
                val initialNissanPayload = mapOf(
                    "ownerName" to "إعلان أولي — Nissan Sunny",
                    "ownerPhone" to "0659811784",
                    "brand" to "Nissan",
                    "model" to "Sunny",
                    "year" to 2014,
                    "askingPriceDzd" to 2_250_000L, // 225 مليون سنتيم
                    "mileageKm" to 326_000L, // حوالي 326 ألف كلم
                    "fuelType" to FuelType.ESSENCE.key,
                    "transmission" to TransmissionType.MANUAL.key,
                    "condition" to CarCondition.GOOD.key,
                    "description" to "بيانات أولية قابلة للتعديل والمراجعة وفق الإعلان المرجعي (السعر 225 مليون سنتيم، المسافة المقطوعة حوالي 326 ألف كلم). يرجى التأكد من توفر السيارة وتحديث المواصفات قبل النشر للزوار.",
                    "photos" to listOf("res://img_nissan_sunny_ref"),
                    "acceptedTerms" to true,
                    "status" to SellRequestStatus.PENDING_REVIEW.key,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                initialRequestRef.set(initialNissanPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_SELL_REQUESTS/$INITIAL_NISSAN_DOC_ID")
            Result.failure(e)
        }
    }

    suspend fun deleteAllDemoCars(demoCarIds: List<String>): Result<Int> {
        return try {
            requireSignedInUid()
            if (demoCarIds.isEmpty()) return Result.success(0)
            val batch = db.batch()
            demoCarIds.forEach { id ->
                if (id.isNotBlank()) {
                    batch.delete(db.collection(COLLECTION_CARS).document(id))
                }
            }
            batch.commit().await()
            Result.success(demoCarIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, COLLECTION_CARS)
            Result.failure(e)
        }
    }

    suspend fun restoreDemoCars(): Result<Int> {
        return try {
            requireSignedInUid()
            val batch = db.batch()
            var restored = 0
            for (demoCar in DemoCarCatalog.DEFAULT_DEMO_CARS) {
                val carRef = db.collection(COLLECTION_CARS).document(demoCar.id)
                if (!carRef.get().await().exists()) {
                    batch.set(carRef, buildCarCreateMap(demoCar))
                    restored++
                }
            }
            if (restored > 0) {
                batch.commit().await()
            }
            Result.success(restored)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, COLLECTION_CARS)
            Result.failure(e)
        }
    }

    // --- Admin Cars CRUD ---

    suspend fun createCar(car: Car): Result<String> {
        val docRef = db.collection(COLLECTION_CARS).document()
        return try {
            requireSignedInUid()
            validateCarFields(car)
            val payload = buildCarCreateMap(car)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateCar(car: Car): Result<Unit> {
        val docPath = "$COLLECTION_CARS/${car.id}"
        return try {
            requireSignedInUid()
            require(car.id.isNotBlank()) { "معرّف السيارة غير صالح" }
            validateCarFields(car)
            val updateMap = buildCarUpdateMap(car)
            db.collection(COLLECTION_CARS).document(car.id).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCarStatus(carId: String, status: CarStatus): Result<Unit> {
        val docPath = "$COLLECTION_CARS/$carId"
        return try {
            requireSignedInUid()
            require(carId.isNotBlank()) { "معرّف السيارة غير صالح" }
            db.collection(COLLECTION_CARS).document(carId).update(
                mapOf(
                    "status" to status.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCarPublished(carId: String, published: Boolean): Result<Unit> {
        val docPath = "$COLLECTION_CARS/$carId"
        return try {
            requireSignedInUid()
            require(carId.isNotBlank()) { "معرّف السيارة غير صالح" }
            db.collection(COLLECTION_CARS).document(carId).update(
                mapOf(
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCar(carId: String): Result<Unit> {
        val docPath = "$COLLECTION_CARS/$carId"
        return try {
            requireSignedInUid()
            require(carId.isNotBlank()) { "معرّف السيارة غير صالح" }
            db.collection(COLLECTION_CARS).document(carId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin Sell Request Review & Publish ---

    suspend fun approveSellRequestAndPublish(
        requestId: String,
        carToPublish: Car,
        adminNotes: String = ""
    ): Result<String> {
        val carRef = db.collection(COLLECTION_CARS).document()
        val requestRef = db.collection(COLLECTION_SELL_REQUESTS).document(requestId)
        return try {
            requireSignedInUid()
            require(requestId.isNotBlank()) { "معرّف الطلب غير صالح" }
            val preparedCar = carToPublish.copy(
                published = true,
                sourceRequestId = requestId
            )
            validateCarFields(preparedCar)
            val batch = db.batch()
            batch.set(carRef, buildCarCreateMap(preparedCar))
            val requestUpdate = mapOf<String, Any?>(
                "status" to SellRequestStatus.APPROVED.key,
                "publishedCarId" to carRef.id,
                "adminNotes" to adminNotes.trim().take(1000).takeIf { it.isNotEmpty() },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.update(requestRef, requestUpdate)
            batch.commit().await()
            Result.success(carRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, requestRef.path)
            Result.failure(e)
        }
    }

    suspend fun rejectSellRequest(requestId: String, adminNotes: String = ""): Result<Unit> {
        val docPath = "$COLLECTION_SELL_REQUESTS/$requestId"
        return try {
            requireSignedInUid()
            require(requestId.isNotBlank()) { "معرّف الطلب غير صالح" }
            val updateMap = mapOf<String, Any?>(
                "status" to SellRequestStatus.REJECTED.key,
                "adminNotes" to adminNotes.trim().take(1000).takeIf { it.isNotEmpty() },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection(COLLECTION_SELL_REQUESTS).document(requestId).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSellRequest(requestId: String): Result<Unit> {
        val docPath = "$COLLECTION_SELL_REQUESTS/$requestId"
        return try {
            requireSignedInUid()
            require(requestId.isNotBlank()) { "معرّف الطلب غير صالح" }
            db.collection(COLLECTION_SELL_REQUESTS).document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin Inquiry Follow-up ---

    suspend fun updateInquiryStatus(
        inquiryId: String,
        status: InquiryStatus,
        adminNotes: String? = null
    ): Result<Unit> {
        val docPath = "$COLLECTION_INQUIRIES/$inquiryId"
        return try {
            requireSignedInUid()
            require(inquiryId.isNotBlank()) { "معرّف الاستفسار غير صالح" }
            val updateMap = mapOf<String, Any?>(
                "status" to status.key,
                "adminNotes" to adminNotes?.trim()?.take(1000)?.takeIf { it.isNotEmpty() },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection(COLLECTION_INQUIRIES).document(inquiryId).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin Store Settings ---

    suspend fun saveStoreSettings(settings: StoreSettings): Result<Unit> {
        val docRef = db.collection(COLLECTION_SETTINGS).document(DOC_SETTINGS_MAIN)
        return try {
            requireSignedInUid()
            val cleanName = settings.storeName.trim().ifEmpty { StoreSettings.DEFAULT_STORE_NAME }
            require(cleanName.length in 2..80) { "اسم المتجر غير صالح" }
            val payload = mapOf<String, Any?>(
                "storeName" to cleanName,
                "phoneNumber" to settings.phoneNumber.trim().take(25),
                "whatsappNumber" to settings.whatsappNumber.trim().take(25),
                "email" to settings.email.trim().take(120),
                "facebookUrl" to settings.facebookUrl.trim().take(250),
                "aboutDescription" to settings.aboutDescription.trim().take(2000),
                "address" to settings.address?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                "workingHours" to settings.workingHours?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
                "logoImage" to settings.logoImage?.takeIf { it.isNotEmpty() && it.length <= MAX_PHOTO_LEN },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun confirmCarAvailability(
        carId: String,
        confirmed: Boolean,
        publishNow: Boolean? = null,
        status: CarStatus? = null
    ): Result<Unit> {
        val docPath = "$COLLECTION_CARS/$carId"
        return try {
            requireSignedInUid()
            require(carId.isNotBlank()) { "معرّف السيارة غير صالح" }
            val updates = mutableMapOf<String, Any>(
                "availabilityConfirmed" to confirmed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (publishNow != null) updates["published"] = publishNow
            if (status != null) updates["status"] = status.key
            db.collection(COLLECTION_CARS).document(carId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    data class BatchImportResult(
        val importedCount: Int,
        val skippedDuplicatesCount: Int
    )

    suspend fun importCarsWithDeduplication(
        candidates: List<Car>,
        existingCars: List<Car>
    ): Result<BatchImportResult> {
        return try {
            requireSignedInUid()
            val seenPool = existingCars.toMutableList()
            var imported = 0
            var skipped = 0

            val batch = db.batch()
            for (candidate in candidates) {
                val prepared = candidate.copy(
                    dedupeKey = candidate.dedupeKey?.takeIf { it.isNotBlank() }
                        ?: DeduplicationUtil.buildDedupeKey(
                            candidate.facebookPostUrl,
                            candidate.brand,
                            candidate.model,
                            candidate.year,
                            candidate.priceDzd,
                            candidate.mileageKm
                        ),
                    facebookPostUrl = DeduplicationUtil.normalizeFacebookUrl(candidate.facebookPostUrl)
                )
                if (DeduplicationUtil.isDuplicate(prepared, seenPool)) {
                    skipped++
                    continue
                }
                validateCarFields(prepared)
                val docRef = db.collection(COLLECTION_CARS).document()
                batch.set(docRef, buildCarCreateMap(prepared))
                seenPool.add(prepared)
                imported++
            }
            if (imported > 0) {
                batch.commit().await()
            }
            Result.success(BatchImportResult(importedCount = imported, skippedDuplicatesCount = skipped))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, COLLECTION_CARS)
            Result.failure(e)
        }
    }

    // --- Helpers ---

    private fun validateCarFields(car: Car) {
        require(car.brand.trim().length in 1..60) { "يرجى إدخال ماركة السيارة" }
        require(car.model.trim().length in 1..80) { "يرجى إدخال موديل السيارة" }
        require(car.year in 1960..2030) { "سنة الصنع يجب أن تكون بين 1960 و 2030" }
        require(car.priceDzd in 0L..1_000_000_000L) { "السعر غير صالح" }
        require(car.mileageKm in 0L..2_000_000L) { "عدد الكيلومترات غير صالح" }
    }

    private fun buildCarCreateMap(car: Car): Map<String, Any> {
        val base = buildCarMutableFields(car).toMutableMap()
        base["createdAt"] = FieldValue.serverTimestamp()
        return base
    }

    private fun buildCarUpdateMap(car: Car): Map<String, Any> = buildCarMutableFields(car)

    private fun buildCarMutableFields(car: Car): Map<String, Any> {
        val sanitizedPhotos = car.photos.take(MAX_PHOTOS).filter { it.length <= MAX_PHOTO_LEN }
        val normalizedFbUrl = DeduplicationUtil.normalizeFacebookUrl(car.facebookPostUrl)
        val computedDedupeKey = car.dedupeKey?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            ?: DeduplicationUtil.buildDedupeKey(
                normalizedFbUrl,
                car.brand,
                car.model,
                car.year,
                car.priceDzd,
                car.mileageKm
            )
        @Suppress("UNCHECKED_CAST")
        return mapOf<String, Any?>(
            "brand" to car.brand.trim(),
            "model" to car.model.trim(),
            "year" to car.year,
            "priceDzd" to car.priceDzd,
            "mileageKm" to car.mileageKm,
            "fuelType" to FuelType.fromKey(car.fuelType).key,
            "transmission" to TransmissionType.fromKey(car.transmission).key,
            "condition" to CarCondition.fromKey(car.condition).key,
            "status" to CarStatus.fromKey(car.status).key,
            "published" to car.published,
            "description" to car.description.trim().take(3000),
            "photos" to sanitizedPhotos,
            "color" to car.color?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
            "location" to car.location?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
            "additionalInfo" to car.additionalInfo?.trim()?.take(1500)?.takeIf { it.isNotEmpty() },
            "sourceRequestId" to car.sourceRequestId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
            "facebookPostUrl" to normalizedFbUrl,
            "facebookPostDate" to car.facebookPostDate?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
            "publishedPhone" to car.publishedPhone?.trim()?.take(25)?.takeIf { it.isNotEmpty() },
            "importSource" to car.importSource?.let { ImportSource.fromKey(it).key },
            "dedupeKey" to computedDedupeKey,
            "availabilityConfirmed" to car.availabilityConfirmed,
            "demoListing" to car.demoListing,
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    companion object {
        const val COLLECTION_CARS = "cars"
        const val COLLECTION_SELL_REQUESTS = "sell_requests"
        const val COLLECTION_INQUIRIES = "inquiries"
        const val COLLECTION_SETTINGS = "store_settings"
        const val COLLECTION_ADMINS = "admins"
        const val DOC_SETTINGS_MAIN = "main"
        const val INITIAL_NISSAN_DOC_ID = "initial_nissan_sunny"
        const val MAX_PHOTOS = 8
        const val MAX_PHOTO_LEN = 120_000

        val BOOTSTRAPPED_ADMIN_EMAILS = setOf(
            "bayssahmr@gmail.com",
            "zawaliauto1@gmail.com"
        )
    }
}
