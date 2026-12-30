package com.example

import com.example.data.Car
import com.example.data.CarCondition
import com.example.data.CarFilterState
import com.example.data.CarStatus
import com.example.data.CsvAndExcelImporter
import com.example.data.DeduplicationUtil
import com.example.data.DemoCarCatalog
import com.example.data.FacebookPostParser
import com.example.data.FuelType
import com.example.data.ImageCompressionUtil
import com.example.data.ImportSource
import com.example.data.SellRequestStatus
import com.example.data.TransmissionType
import com.example.data.formatMileageKm
import com.example.data.formatPriceCentimes
import com.example.data.formatPriceDzd
import com.example.ui.components.ExternalActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZawaliDomainTest {

    @Test
    fun formatsAlgerianPriceAndCentimesAccurately() {
        assertEquals("2,250,000 دج", formatPriceDzd(2_250_000L))
        assertEquals("225 مليون سنتيم", formatPriceCentimes(2_250_000L))
        assertEquals("326,000 كم", formatMileageKm(326_000L))
    }

    @Test
    fun normalizesAlgerianPhoneForWhatsApp() {
        assertEquals("213659811784", ExternalActions.formatAlgerianWhatsAppNumber("0659811784"))
        assertEquals("213659811784", ExternalActions.formatAlgerianWhatsAppNumber("+213 659 81 17 84"))
        assertEquals("", ExternalActions.formatAlgerianWhatsAppNumber("   "))
    }

    @Test
    fun filterMatchesMultiCriteriaCarSearch() {
        val nissanSunny = Car(
            id = "car_1",
            brand = "Nissan",
            model = "Sunny",
            year = 2014,
            priceDzd = 2_250_000L,
            mileageKm = 326_000L,
            fuelType = FuelType.ESSENCE.key,
            transmission = TransmissionType.MANUAL.key,
            condition = CarCondition.GOOD.key,
            status = CarStatus.AVAILABLE.key,
            published = true
        )

        val matchingFilter = CarFilterState(
            brandQuery = "nissan",
            modelQuery = "sunny",
            yearQuery = "2014",
            minPriceDzd = "2000000",
            maxPriceDzd = "2500000",
            fuelType = FuelType.ESSENCE,
            transmission = TransmissionType.MANUAL,
            maxMileageKm = "350000",
            condition = CarCondition.GOOD
        )
        assertTrue(matchingFilter.matches(nissanSunny))

        val tooCheapFilter = matchingFilter.copy(maxPriceDzd = "1800000")
        assertFalse(tooCheapFilter.matches(nissanSunny))

        val wrongFuelFilter = matchingFilter.copy(fuelType = FuelType.DIESEL)
        assertFalse(wrongFuelFilter.matches(nissanSunny))
    }

    @Test
    fun filterMatchesQuickStatusTabs() {
        val availableCar = Car(id = "c1", brand = "Nissan", model = "Sunny", status = CarStatus.AVAILABLE.key)
        val reservedCar = Car(id = "c2", brand = "Renault", model = "Clio", status = CarStatus.RESERVED.key)
        val soldCar = Car(id = "c3", brand = "Peugeot", model = "208", status = CarStatus.SOLD.key)

        val onlyAvailable = CarFilterState(status = CarStatus.AVAILABLE)
        assertTrue(onlyAvailable.matches(availableCar))
        assertFalse(onlyAvailable.matches(reservedCar))
        assertFalse(onlyAvailable.matches(soldCar))

        val allStatuses = CarFilterState(status = null)
        assertTrue(allStatuses.matches(availableCar))
        assertTrue(allStatuses.matches(reservedCar))
        assertTrue(allStatuses.matches(soldCar))
    }

    @Test
    fun facebookPostParserExtractsArabicCarListingDetails() {
        val rawPost = """
            للبيع نيسان صاني 2014 ماشية 326 ألف كلم بنزين عادي حالة جيدة
            السعر 225 مليون سنتيم
            الهاتف: 0659 81 17 84
        """.trimIndent()

        val draft = FacebookPostParser.parsePost(
            rawText = rawPost,
            facebookPostUrl = "https://m.facebook.com/Zawaliauto/posts/123456789?mibextid=abc123",
            facebookPostDate = "2026-03-10",
            importSource = ImportSource.FACEBOOK_URL
        )

        assertEquals("Nissan", draft.brand)
        assertEquals("Sunny", draft.model)
        assertEquals(2014, draft.year)
        assertEquals(2_250_000L, draft.priceDzd)
        assertEquals(326_000L, draft.mileageKm)
        assertEquals(FuelType.ESSENCE, draft.fuelType)
        assertEquals(TransmissionType.MANUAL, draft.transmission)
        assertEquals("0659811784", draft.publishedPhone)
        assertEquals("https://www.facebook.com/Zawaliauto/posts/123456789", draft.facebookPostUrl)
        assertEquals("2026-03-10", draft.facebookPostDate)

        val car = draft.toCar()
        assertFalse(car.published)
        assertEquals(false, car.availabilityConfirmed)
        assertFalse(car.hasConfirmedAvailability)
    }

    @Test
    fun deduplicationNormalizesFacebookUrlsAndCatchesDuplicates() {
        val normalizedMobile = DeduplicationUtil.normalizeFacebookUrl(
            "https://m.facebook.com/Zawaliauto/posts/998877/?ref=share#top"
        )
        val normalizedWeb = DeduplicationUtil.normalizeFacebookUrl(
            "https://www.facebook.com/Zawaliauto/posts/998877"
        )
        assertEquals("https://www.facebook.com/Zawaliauto/posts/998877", normalizedMobile)
        assertEquals(normalizedWeb, normalizedMobile)

        val existing = listOf(
            Car(
                id = "car_1",
                brand = "Nissan",
                model = "Sunny",
                year = 2014,
                priceDzd = 2_250_000L,
                mileageKm = 326_000L,
                facebookPostUrl = normalizedWeb
            ),
            Car(
                id = "car_2",
                brand = "Renault",
                model = "Clio",
                year = 2019,
                priceDzd = 2_900_000L,
                mileageKm = 120_000L
            )
        )

        val sameUrlCandidate = Car(
            brand = "Nissan",
            model = "Sunny",
            year = 2014,
            priceDzd = 2_200_000L,
            mileageKm = 326_000L,
            facebookPostUrl = "https://mobile.facebook.com/Zawaliauto/posts/998877?utm_source=fb"
        )
        assertTrue(DeduplicationUtil.isDuplicate(sameUrlCandidate, existing))

        val sameSpecCandidate = Car(
            brand = "renault",
            model = "clio",
            year = 2019,
            priceDzd = 2_900_000L,
            mileageKm = 120_000L
        )
        assertTrue(DeduplicationUtil.isDuplicate(sameSpecCandidate, existing))

        val distinctCandidate = Car(
            brand = "Peugeot",
            model = "208",
            year = 2020,
            priceDzd = 3_100_000L,
            mileageKm = 85_000L
        )
        assertFalse(DeduplicationUtil.isDuplicate(distinctCandidate, existing))
    }

    @Test
    fun csvImporterHandlesCommaAndSemicolonAndArabicHeaders() {
        val arabicSemicolonCsv = """
            الماركة;الموديل;السنة;السعر;الكيلومترات;الوقود;ناقل الحركة;الهاتف;رابط المنشور;الوصف
            Nissan;Sunny;2014;225;326000;بنزين;يدوي;0659811784;https://fb.com/Zawaliauto/posts/555;سيارة نظيفة
            ;;;;;;;;;
        """.trimIndent()

        val rows = CsvAndExcelImporter.parseCsvText(arabicSemicolonCsv)
        val outcome = CsvAndExcelImporter.rowsToDrafts(rows)

        assertEquals(1, outcome.drafts.size)
        assertEquals(0, outcome.skippedRows)
        val first = outcome.drafts.first()
        assertEquals("Nissan", first.brand)
        assertEquals("Sunny", first.model)
        assertEquals(2014, first.year)
        assertEquals(2_250_000L, first.priceDzd)
        assertEquals(326_000L, first.mileageKm)
        assertEquals(FuelType.ESSENCE, first.fuelType)
        assertEquals(TransmissionType.MANUAL, first.transmission)
        assertEquals("0659811784", first.publishedPhone)
        assertEquals("https://www.facebook.com/Zawaliauto/posts/555", first.facebookPostUrl)

        val englishCommaCsv = """
            brand,model,year,price,mileage,fuel,transmission,description
            Volkswagen,Golf,2018,3400000,145000,Diesel,Automatic,"Clean car, full options"
        """.trimIndent()
        val engOutcome = CsvAndExcelImporter.rowsToDrafts(CsvAndExcelImporter.parseCsvText(englishCommaCsv))
        assertEquals(1, engOutcome.drafts.size)
        val golf = engOutcome.drafts.first()
        assertEquals("Volkswagen", golf.brand)
        assertEquals("Golf", golf.model)
        assertEquals(3_400_000L, golf.priceDzd)
        assertEquals(FuelType.DIESEL, golf.fuelType)
        assertEquals(TransmissionType.AUTOMATIC, golf.transmission)
        assertEquals("Clean car, full options", golf.description)
    }

    @Test
    fun enumDeserializationHandlesUnknownValuesSafely() {
        assertEquals(FuelType.ESSENCE, FuelType.fromKey("unknown_fuel"))
        assertEquals(CarStatus.AVAILABLE, CarStatus.fromKey("unexpected"))
        assertEquals(SellRequestStatus.PENDING_REVIEW, SellRequestStatus.fromKey(null))
    }

    @Test
    fun demoCarCatalogHasEightDiverseUniqueCarsWithSixPhotosEach() {
        val demos = DemoCarCatalog.DEFAULT_DEMO_CARS
        assertTrue("Expected at least 8 demo cars", demos.size >= 8)

        val uniqueIds = demos.map { it.id }.toSet()
        assertEquals("Every demo car must have a unique ID", demos.size, uniqueIds.size)

        val uniquePrimaryPhotos = demos.mapNotNull { it.photos.firstOrNull() }.toSet()
        assertEquals("Every demo car must have a unique hero photo", demos.size, uniquePrimaryPhotos.size)

        demos.forEach { car ->
            assertTrue("Demo car ${car.id} must be flagged as demoListing", car.isDemoCar)
            assertTrue("Demo car ${car.id} must have at least 6 photos", car.photos.size >= 6)
            assertTrue("Demo car ${car.id} must have a non-blank description", car.description.isNotBlank())
            assertTrue("Demo car ${car.id} must have a valid DZD price", car.priceDzd > 0L)
        }
    }

    @Test
    fun imageFormatValidationAcceptsJpgPngWebpAndRejectsUnsupportedTypes() {
        assertTrue(ImageCompressionUtil.isSupportedFormat("image/jpeg", "car.jpg"))
        assertTrue(ImageCompressionUtil.isSupportedFormat("image/jpg", "car.jpeg"))
        assertTrue(ImageCompressionUtil.isSupportedFormat("image/png", "photo.PNG"))
        assertTrue(ImageCompressionUtil.isSupportedFormat("image/webp", "front.webp"))
        assertTrue(ImageCompressionUtil.isSupportedFormat(null, "upload.jpeg"))

        assertFalse(ImageCompressionUtil.isSupportedFormat("image/gif", "anim.gif"))
        assertFalse(ImageCompressionUtil.isSupportedFormat("application/pdf", "doc.pdf"))
        assertFalse(ImageCompressionUtil.isSupportedFormat("text/plain", "notes.txt"))
        assertFalse(ImageCompressionUtil.isSupportedFormat(null, "archive.zip"))
    }
}
