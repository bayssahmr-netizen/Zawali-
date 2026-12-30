package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

enum class FuelType(val key: String, val labelAr: String) {
    ESSENCE("essence", "بنزين"),
    DIESEL("diesel", "مازوت (ديزل)"),
    GPL("gpl", "غاز (GPL)"),
    HYBRID("hybrid", "هجين"),
    ELECTRIC("electric", "كهربائي");

    companion object {
        fun fromKey(raw: String?): FuelType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: ESSENCE
    }
}

enum class TransmissionType(val key: String, val labelAr: String) {
    MANUAL("manual", "يدوي"),
    AUTOMATIC("automatic", "أوتوماتيك");

    companion object {
        fun fromKey(raw: String?): TransmissionType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MANUAL
    }
}

enum class CarCondition(val key: String, val labelAr: String) {
    EXCELLENT("excellent", "ممتازة"),
    VERY_GOOD("very_good", "جيدة جداً"),
    GOOD("good", "جيدة"),
    NEEDS_WORK("needs_work", "تحتاج مراجعة");

    companion object {
        fun fromKey(raw: String?): CarCondition =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: GOOD
    }
}

enum class CarStatus(val key: String, val labelAr: String) {
    AVAILABLE("available", "متاحة"),
    RESERVED("reserved", "قيد البيع"),
    SOLD("sold", "مباعة");

    companion object {
        fun fromKey(raw: String?): CarStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: AVAILABLE
    }
}

enum class SellRequestStatus(val key: String, val labelAr: String) {
    PENDING_REVIEW("pending_review", "بانتظار تأكيد الإدارة"),
    APPROVED("approved", "تم القبول والنشر"),
    REJECTED("rejected", "مرفوض");

    companion object {
        fun fromKey(raw: String?): SellRequestStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: PENDING_REVIEW
    }
}

enum class InquiryType(val key: String, val labelAr: String) {
    VIEWING("viewing", "طلب معاينة سيارة"),
    CAR_QUESTION("car_question", "استفسار عن سيارة"),
    GENERAL("general", "تواصل عام");

    companion object {
        fun fromKey(raw: String?): InquiryType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: GENERAL
    }
}

enum class InquiryStatus(val key: String, val labelAr: String) {
    NEW("new", "جديد"),
    CONTACTED("contacted", "قيد التواصل"),
    COMPLETED("completed", "مكتمل");

    companion object {
        fun fromKey(raw: String?): InquiryStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: NEW
    }
}

enum class ImportSource(val key: String, val labelAr: String) {
    MANUAL("manual", "إدخال يدوي"),
    SELL_REQUEST("sell_request", "طلب زبون"),
    FACEBOOK_URL("facebook_url", "رابط Facebook"),
    FACEBOOK_GRAPH("facebook_graph", "Meta Graph API"),
    CSV_EXCEL("csv_excel", "ملف CSV / Excel");

    companion object {
        fun fromKey(raw: String?): ImportSource =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MANUAL
    }
}

@Keep
@IgnoreExtraProperties
data class Car(
    @DocumentId val id: String = "",
    val brand: String = "",
    val model: String = "",
    val year: Int = 2020,
    val priceDzd: Long = 0L,
    val mileageKm: Long = 0L,
    val fuelType: String = FuelType.ESSENCE.key,
    val transmission: String = TransmissionType.MANUAL.key,
    val condition: String = CarCondition.GOOD.key,
    val status: String = CarStatus.AVAILABLE.key,
    val published: Boolean = true,
    val description: String = "",
    val photos: List<String> = emptyList(),
    val color: String? = null,
    val location: String? = null,
    val additionalInfo: String? = null,
    val sourceRequestId: String? = null,
    val facebookPostUrl: String? = null,
    val facebookPostDate: String? = null,
    val publishedPhone: String? = null,
    val importSource: String? = null,
    val dedupeKey: String? = null,
    val availabilityConfirmed: Boolean? = null,
    val demoListing: Boolean? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val fullTitle: String get() = "$brand $model".trim()
    val fuelEnum: FuelType get() = FuelType.fromKey(fuelType)
    val transmissionEnum: TransmissionType get() = TransmissionType.fromKey(transmission)
    val conditionEnum: CarCondition get() = CarCondition.fromKey(condition)
    val statusEnum: CarStatus get() = CarStatus.fromKey(status)
    val importSourceEnum: ImportSource get() = ImportSource.fromKey(importSource)
    val hasConfirmedAvailability: Boolean get() = availabilityConfirmed == true
    val isDemoCar: Boolean get() = demoListing == true
}

@Keep
@IgnoreExtraProperties
data class SellRequest(
    @DocumentId val id: String = "",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val brand: String = "",
    val model: String = "",
    val year: Int = 2020,
    val askingPriceDzd: Long = 0L,
    val mileageKm: Long = 0L,
    val fuelType: String = FuelType.ESSENCE.key,
    val transmission: String = TransmissionType.MANUAL.key,
    val condition: String = CarCondition.GOOD.key,
    val description: String = "",
    val photos: List<String> = emptyList(),
    val acceptedTerms: Boolean = true,
    val status: String = SellRequestStatus.PENDING_REVIEW.key,
    val adminNotes: String? = null,
    val publishedCarId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val fullTitle: String get() = "$brand $model".trim()
    val statusEnum: SellRequestStatus get() = SellRequestStatus.fromKey(status)
    val fuelEnum: FuelType get() = FuelType.fromKey(fuelType)
    val transmissionEnum: TransmissionType get() = TransmissionType.fromKey(transmission)
    val conditionEnum: CarCondition get() = CarCondition.fromKey(condition)
}

@Keep
@IgnoreExtraProperties
data class Inquiry(
    @DocumentId val id: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val inquiryType: String = InquiryType.GENERAL.key,
    val message: String = "",
    val status: String = InquiryStatus.NEW.key,
    val carId: String? = null,
    val carTitle: String? = null,
    val preferredDate: String? = null,
    val adminNotes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: InquiryType get() = InquiryType.fromKey(inquiryType)
    val statusEnum: InquiryStatus get() = InquiryStatus.fromKey(status)
}

@Keep
@IgnoreExtraProperties
data class StoreSettings(
    @DocumentId val id: String = "main",
    val storeName: String = DEFAULT_STORE_NAME,
    val phoneNumber: String = "",
    val whatsappNumber: String = "",
    val email: String = DEFAULT_EMAIL,
    val facebookUrl: String = DEFAULT_FACEBOOK_URL,
    val aboutDescription: String = DEFAULT_ABOUT_DESCRIPTION,
    val address: String? = null,
    val workingHours: String? = null,
    val logoImage: String? = null,
    val demoCatalogSeeded: Boolean? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isDemoCatalogSeeded: Boolean get() = demoCatalogSeeded == true

    companion object {
        const val DEFAULT_STORE_NAME = "ZAWALI AUTO"
        const val DEFAULT_EMAIL = "zawaliauto1@gmail.com"
        const val DEFAULT_FACEBOOK_URL = "https://www.facebook.com/Zawaliauto"
        const val DEFAULT_ABOUT_DESCRIPTION =
            "ZAWALI AUTO هو معرض ووسيط إلكتروني متخصص في تسويق وبيع السيارات المستعملة في الجزائر، " +
                "نرافقك لاختيار سيارتك المناسبة أو بيع سيارتك بكل شفافية وموثوقية مع معاينة حقيقية وتواصل مباشر."
    }
}

data class CarFilterState(
    val brandQuery: String = "",
    val modelQuery: String = "",
    val yearQuery: String = "",
    val minPriceDzd: String = "",
    val maxPriceDzd: String = "",
    val fuelType: FuelType? = null,
    val transmission: TransmissionType? = null,
    val maxMileageKm: String = "",
    val condition: CarCondition? = null,
    val status: CarStatus? = null
) {
    val hasActiveFilters: Boolean
        get() = brandQuery.isNotBlank() ||
            modelQuery.isNotBlank() ||
            yearQuery.isNotBlank() ||
            minPriceDzd.isNotBlank() ||
            maxPriceDzd.isNotBlank() ||
            fuelType != null ||
            transmission != null ||
            maxMileageKm.isNotBlank() ||
            condition != null ||
            status != null

    fun matches(car: Car): Boolean {
        if (status != null && car.statusEnum != status) {
            return false
        }
        if (brandQuery.isNotBlank() && !car.brand.contains(brandQuery.trim(), ignoreCase = true)) {
            return false
        }
        if (modelQuery.isNotBlank() && !car.model.contains(modelQuery.trim(), ignoreCase = true)) {
            return false
        }
        val yearFilter = yearQuery.trim().toIntOrNull()
        if (yearFilter != null && car.year != yearFilter) {
            return false
        }
        val minPrice = parsePriceInputToDzd(minPriceDzd)
        if (minPrice != null && car.priceDzd < minPrice) {
            return false
        }
        val maxPrice = parsePriceInputToDzd(maxPriceDzd)
        if (maxPrice != null && car.priceDzd > maxPrice) {
            return false
        }
        if (fuelType != null && car.fuelEnum != fuelType) {
            return false
        }
        if (transmission != null && car.transmissionEnum != transmission) {
            return false
        }
        val maxKm = maxMileageKm.trim().replace(" ", "").toLongOrNull()
        if (maxKm != null && car.mileageKm > maxKm) {
            return false
        }
        if (condition != null && car.conditionEnum != condition) {
            return false
        }
        return true
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// --- Algerian Automotive Formatting Utilities ---

fun parsePriceInputToDzd(raw: String): Long? {
    val cleaned = raw.trim().replace(" ", "").replace(",", "")
    if (cleaned.isEmpty()) return null
    return cleaned.toLongOrNull()
}

fun formatPriceDzd(priceDzd: Long): String {
    if (priceDzd <= 0L) return "السعر عند التواصل"
    val formatted = NumberFormat.getNumberInstance(Locale.US).format(priceDzd)
    return "$formatted دج"
}

fun formatPriceCentimes(priceDzd: Long): String {
    if (priceDzd <= 0L) return ""
    val millions = priceDzd / 10_000.0
    return if (millions >= 1.0) {
        val rounded = if (millions % 1.0 == 0.0) {
            millions.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", millions)
        }
        "$rounded مليون سنتيم"
    } else {
        ""
    }
}

fun formatMileageKm(mileageKm: Long): String {
    val formatted = NumberFormat.getNumberInstance(Locale.US).format(mileageKm)
    return "$formatted كم"
}

fun formatTimestampAr(timestamp: Timestamp?): String {
    val ts = timestamp ?: Timestamp.now()
    val sdf = SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale.US)
    return sdf.format(ts.toDate())
}

val POPULAR_CAR_BRANDS = listOf(
    "Nissan", "Renault", "Volkswagen", "Peugeot", "Hyundai", "Kia",
    "Toyota", "Dacia", "Seat", "Skoda", "Suzuki", "Fiat", "Mercedes", "BMW", "Audi", "Chery"
)
