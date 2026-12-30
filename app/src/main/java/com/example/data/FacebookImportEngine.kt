package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

data class ImportedCarDraft(
    val draftId: String = UUID.randomUUID().toString(),
    val brand: String = "",
    val model: String = "",
    val year: Int = 2018,
    val priceDzd: Long = 0L,
    val mileageKm: Long = 0L,
    val fuelType: FuelType = FuelType.ESSENCE,
    val transmission: TransmissionType = TransmissionType.MANUAL,
    val condition: CarCondition = CarCondition.GOOD,
    val description: String = "",
    val publishedPhone: String? = null,
    val facebookPostUrl: String? = null,
    val facebookPostDate: String? = null,
    val photos: List<String> = emptyList(),
    val importSource: ImportSource = ImportSource.FACEBOOK_URL,
    val dedupeKey: String = ""
) {
    val fullTitle: String get() = "$brand $model".trim().ifBlank { "سيارة مستوردة" }

    fun toCar(published: Boolean = false, availabilityConfirmed: Boolean = false): Car {
        val computedKey = dedupeKey.ifBlank {
            DeduplicationUtil.buildDedupeKey(
                facebookPostUrl = facebookPostUrl,
                brand = brand,
                model = model,
                year = year,
                priceDzd = priceDzd,
                mileageKm = mileageKm
            )
        }
        return Car(
            brand = brand.trim().ifBlank { "غير محدد" },
            model = model.trim().ifBlank { "غير محدد" },
            year = year.coerceIn(1960, 2030),
            priceDzd = priceDzd.coerceIn(0L, 1_000_000_000L),
            mileageKm = mileageKm.coerceIn(0L, 2_000_000L),
            fuelType = fuelType.key,
            transmission = transmission.key,
            condition = condition.key,
            status = CarStatus.AVAILABLE.key,
            published = published,
            description = description.trim(),
            photos = photos.take(ZawaliRepository.MAX_PHOTOS),
            facebookPostUrl = DeduplicationUtil.normalizeFacebookUrl(facebookPostUrl),
            facebookPostDate = facebookPostDate?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
            publishedPhone = publishedPhone?.trim()?.take(25)?.takeIf { it.isNotEmpty() },
            importSource = importSource.key,
            dedupeKey = computedKey,
            availabilityConfirmed = availabilityConfirmed
        )
    }
}

object DeduplicationUtil {
    fun normalizeFacebookUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val noQuery = trimmed.substringBefore("?").substringBefore("#").trimEnd('/')
        val normalizedHost = noQuery
            .replace("https://m.facebook.com", "https://www.facebook.com", ignoreCase = true)
            .replace("https://mobile.facebook.com", "https://www.facebook.com", ignoreCase = true)
            .replace("https://fb.com", "https://www.facebook.com", ignoreCase = true)
            .replace("http://", "https://", ignoreCase = true)
        return normalizedHost.take(500)
    }

    fun buildDedupeKey(
        facebookPostUrl: String?,
        brand: String,
        model: String,
        year: Int,
        priceDzd: Long,
        mileageKm: Long
    ): String {
        val normalizedUrl = normalizeFacebookUrl(facebookPostUrl)
        if (!normalizedUrl.isNullOrBlank()) {
            return "fb:${normalizedUrl.lowercase(Locale.ROOT)}".take(200)
        }
        val b = brand.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), "_")
        val m = model.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), "_")
        return "spec:$b|$m|$year|$mileageKm|$priceDzd".take(200)
    }

    fun isDuplicate(candidate: Car, existingCars: List<Car>): Boolean {
        val candUrl = normalizeFacebookUrl(candidate.facebookPostUrl)?.lowercase(Locale.ROOT)
        val candKey = candidate.dedupeKey?.takeIf { it.isNotBlank() }
            ?: buildDedupeKey(
                candidate.facebookPostUrl,
                candidate.brand,
                candidate.model,
                candidate.year,
                candidate.priceDzd,
                candidate.mileageKm
            )

        return existingCars.any { existing ->
            val existUrl = normalizeFacebookUrl(existing.facebookPostUrl)?.lowercase(Locale.ROOT)
            val existKey = existing.dedupeKey?.takeIf { it.isNotBlank() }
                ?: buildDedupeKey(
                    existing.facebookPostUrl,
                    existing.brand,
                    existing.model,
                    existing.year,
                    existing.priceDzd,
                    existing.mileageKm
                )
            (!candUrl.isNullOrBlank() && candUrl == existUrl) ||
                candKey == existKey ||
                (existing.brand.equals(candidate.brand, ignoreCase = true) &&
                    existing.model.equals(candidate.model, ignoreCase = true) &&
                    existing.year == candidate.year &&
                    existing.mileageKm == candidate.mileageKm &&
                    existing.priceDzd == candidate.priceDzd)
        }
    }
}

object FacebookPostParser {
    private val BRAND_ALIASES: List<Pair<String, List<String>>> = listOf(
        "Nissan" to listOf("nissan", "نيسان"),
        "Renault" to listOf("renault", "رونو", "رينو", "clio", "كليو", "symbol", "سيمبول", "megane", "ميغان", "kangoo", "كانغو"),
        "Peugeot" to listOf("peugeot", "بيجو", "208", "207", "301", "308", "2008", "3008", "partner"),
        "Volkswagen" to listOf("volkswagen", "vw", "فولكسفاغن", "فولكس", "golf", "غولف", "polo", "بولو", "caddy", "كادي", "tiguan", "passat"),
        "Hyundai" to listOf("hyundai", "هيونداي", "هونداي", "accent", "أكسنت", "i10", "i20", "i30", "tucson", "elantra"),
        "Kia" to listOf("kia", "كيا", "picanto", "بيكانتو", "rio", "ريو", "sportage", "cerato"),
        "Toyota" to listOf("toyota", "تويوتا", "yaris", "ياريس", "corolla", "كورولا", "hilux", "هايلكس"),
        "Dacia" to listOf("dacia", "داسيا", "logan", "لوغان", "sandero", "سانديرو", "stepway", "ستيبواي", "duster", "داستر"),
        "Seat" to listOf("seat", "سيات", "ibiza", "إيبيزا", "ابيزا", "leon", "ليون", "arona"),
        "Skoda" to listOf("skoda", "سكودا", "fabia", "فابيا", "octavia", "أوكتافيا", "rapid"),
        "Suzuki" to listOf("suzuki", "سوزوكي", "swift", "سويفت", "maruti", "alto", "celerio", "baleno"),
        "Fiat" to listOf("fiat", "فيات", "tipo", "تيبو", "500", "doblo", "دوبلو", "punto"),
        "Citroen" to listOf("citroen", "citroën", "سيتروين", "c3", "c4", "c-elysee", "berlingo"),
        "Opel" to listOf("opel", "أوبل", "اوبل", "corsa", "astra"),
        "Ford" to listOf("ford", "فورد", "fiesta", "focus"),
        "Chevrolet" to listOf("chevrolet", "شيفروليه", "شفرولي", "spark", "aveo", "sail", "cruze"),
        "Mercedes" to listOf("mercedes", "مرسيدس"),
        "BMW" to listOf("bmw", "بي ام", "بي إم"),
        "Audi" to listOf("audi", "أودي", "اودي"),
        "Chery" to listOf("chery", "شيري", "tiggo", "qq"),
        "Geely" to listOf("geely", "جيلي", "gx3")
    )

    private val KNOWN_MODELS: List<Pair<String, List<String>>> = listOf(
        "Sunny" to listOf("sunny", "صاني", "ساني"),
        "Micra" to listOf("micra", "ميكرا"),
        "Qashqai" to listOf("qashqai", "قاشقاي"),
        "Clio" to listOf("clio", "كليو"),
        "Symbol" to listOf("symbol", "سيمبول"),
        "Megane" to listOf("megane", "mégane", "ميغان"),
        "Kangoo" to listOf("kangoo", "كانغو"),
        "Golf" to listOf("golf", "غولف"),
        "Polo" to listOf("polo", "بولو"),
        "Caddy" to listOf("caddy", "كادي"),
        "208" to listOf("208"),
        "207" to listOf("207"),
        "301" to listOf("301"),
        "308" to listOf("308"),
        "Accent" to listOf("accent", "أكسنت", "اكسنت"),
        "i10" to listOf("i10"),
        "i20" to listOf("i20"),
        "Picanto" to listOf("picanto", "بيكانتو"),
        "Rio" to listOf("rio", "ريو"),
        "Yaris" to listOf("yaris", "ياريس"),
        "Corolla" to listOf("corolla", "كورولا"),
        "Hilux" to listOf("hilux", "هايلكس"),
        "Logan" to listOf("logan", "لوغان"),
        "Sandero" to listOf("sandero", "سانديرو"),
        "Stepway" to listOf("stepway", "ستيبواي"),
        "Duster" to listOf("duster", "داستر"),
        "Ibiza" to listOf("ibiza", "إيبيزا", "ابيزا"),
        "Leon" to listOf("leon", "ليون"),
        "Fabia" to listOf("fabia", "فابيا"),
        "Octavia" to listOf("octavia", "أوكتافيا", "اوكتافيا"),
        "Swift" to listOf("swift", "سويفت"),
        "Tipo" to listOf("tipo", "تيبو"),
        "Doblo" to listOf("doblo", "دوبلو"),
        "Spark" to listOf("spark", "سبارك")
    )

    fun parsePost(
        rawText: String,
        facebookPostUrl: String? = null,
        facebookPostDate: String? = null,
        photos: List<String> = emptyList(),
        importSource: ImportSource = ImportSource.FACEBOOK_URL
    ): ImportedCarDraft {
        val normalized = rawText.trim()
        val lower = normalized.lowercase(Locale.ROOT)

        val brand = BRAND_ALIASES.firstOrNull { (_, keywords) ->
            keywords.any { kw -> lower.contains(kw) }
        }?.first ?: ""

        val model = KNOWN_MODELS.firstOrNull { (_, keywords) ->
            keywords.any { kw -> lower.contains(kw) }
        }?.first ?: ""

        val year = Regex("\\b(19[89]\\d|20[0-2]\\d|2030)\\b")
            .find(normalized)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull() ?: 2018

        val priceDzd = extractPriceDzd(normalized)
        val mileageKm = extractMileageKm(normalized)
        val fuel = extractFuel(lower)
        val transmission = extractTransmission(lower)
        val phone = extractAlgerianPhone(normalized)

        val cleanUrl = DeduplicationUtil.normalizeFacebookUrl(facebookPostUrl)
        val dedupeKey = DeduplicationUtil.buildDedupeKey(
            facebookPostUrl = cleanUrl,
            brand = brand,
            model = model,
            year = year,
            priceDzd = priceDzd,
            mileageKm = mileageKm
        )

        return ImportedCarDraft(
            brand = brand,
            model = model,
            year = year,
            priceDzd = priceDzd,
            mileageKm = mileageKm,
            fuelType = fuel,
            transmission = transmission,
            condition = CarCondition.GOOD,
            description = normalized.take(2800),
            publishedPhone = phone,
            facebookPostUrl = cleanUrl,
            facebookPostDate = facebookPostDate?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
            photos = photos.take(ZawaliRepository.MAX_PHOTOS),
            importSource = importSource,
            dedupeKey = dedupeKey
        )
    }

    fun extractPriceDzd(text: String): Long {
        // Match Algerian "مليون" / "millions" / "M" centimes format (1 million centimes = 10,000 DZD)
        val millionRegex = Regex(
            """(\d{2,4}(?:[.,]\d{1,2})?)\s*(?:مليون|ملايين|مليون\s*سنتيم|millions?|m\s*centimes)""",
            RegexOption.IGNORE_CASE
        )
        millionRegex.find(text)?.groupValues?.getOrNull(1)?.let { num ->
            val millions = num.replace(",", ".").toDoubleOrNull()
            if (millions != null && millions in 10.0..5000.0) {
                return (millions * 10_000.0).toLong()
            }
        }

        // Match DZD / DA format (e.g. "2 250 000 دج" or "2250000 DA")
        val dzdRegex = Regex(
            """(\d[\d\s,.]{4,12})\s*(?:دج|د\.ج|dzd|da)\b""",
            RegexOption.IGNORE_CASE
        )
        dzdRegex.find(text)?.groupValues?.getOrNull(1)?.let { raw ->
            val digits = raw.filter { it.isDigit() }.toLongOrNull()
            if (digits != null && digits in 50_000L..1_000_000_000L) {
                return digits
            }
        }
        return 0L
    }

    fun extractMileageKm(text: String): Long {
        // Match "326 ألف كلم" / "326 الف كم" / "326k km"
        val thousandRegex = Regex(
            """(\d{1,4})\s*(?:ألف|الف|الاف|آلاف|k)\s*(?:كلم|كم|كيلومتر|km)?""",
            RegexOption.IGNORE_CASE
        )
        thousandRegex.find(text)?.groupValues?.getOrNull(1)?.let { raw ->
            val k = raw.toLongOrNull()
            if (k != null && k in 1L..1999L) {
                return k * 1000L
            }
        }

        // Match explicit km e.g. "326000 km" / "180 000 كم"
        val exactRegex = Regex(
            """(\d[\d\s,.]{2,8})\s*(?:كلم|كم|كيلومتر|km)\b""",
            RegexOption.IGNORE_CASE
        )
        exactRegex.find(text)?.groupValues?.getOrNull(1)?.let { raw ->
            val km = raw.filter { it.isDigit() }.toLongOrNull()
            if (km != null && km in 0L..2_000_000L) {
                return km
            }
        }
        return 0L
    }

    fun extractFuel(lower: String): FuelType = when {
        listOf("gpl", "غاز", "gaz", "sirghaz", "سيرغاز").any { lower.contains(it) } -> FuelType.GPL
        listOf("diesel", "مازوت", "ديزل", "hdi", "dci", "tdi", "crdi", "mazout").any { lower.contains(it) } -> FuelType.DIESEL
        listOf("hybrid", "هجين").any { lower.contains(it) } -> FuelType.HYBRID
        listOf("electric", "électrique", "كهربائي", "كهرباء").any { lower.contains(it) } -> FuelType.ELECTRIC
        else -> FuelType.ESSENCE
    }

    fun extractTransmission(lower: String): TransmissionType = when {
        listOf("automatic", "automatique", "أوتوماتيك", "اوتوماتيك", "bva", "dsg", "auto").any { lower.contains(it) } ->
            TransmissionType.AUTOMATIC
        else -> TransmissionType.MANUAL
    }

    fun extractAlgerianPhone(text: String): String? {
        val phoneRegex = Regex("""(?:\+213|00213|0)[\s.-]*[567](?:[\s.-]*\d){8}""")
        return phoneRegex.find(text)?.value?.replace(Regex("[^+\\d]"), "")?.take(20)
    }
}

object CsvAndExcelImporter {
    data class ParseOutcome(
        val drafts: List<ImportedCarDraft>,
        val skippedRows: Int
    )

    suspend fun parseDocumentUri(context: Context, uri: Uri): Result<ParseOutcome> =
        withContext(Dispatchers.IO) {
            try {
                val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
                val name = uri.lastPathSegment.orEmpty().lowercase(Locale.ROOT)
                val isXlsx = mime.contains("spreadsheetml") || name.endsWith(".xlsx")

                val rows: List<List<String>> = context.contentResolver.openInputStream(uri)?.use { stream ->
                    if (isXlsx) parseXlsxRows(stream) else parseCsvRows(stream)
                } ?: return@withContext Result.failure(IllegalStateException("تعذر فتح الملف المختار"))

                val outcome = rowsToDrafts(rows)
                if (outcome.drafts.isEmpty()) {
                    Result.failure(
                        IllegalArgumentException("لم يتم العثور على صفوف سيارات صالحة في الملف. تأكد من وجود أعمدة الماركة والموديل.")
                    )
                } else {
                    Result.success(outcome)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun rowsToDrafts(rows: List<List<String>>): ParseOutcome {
        val nonEmpty = rows.filter { row -> row.any { it.isNotBlank() } }
        if (nonEmpty.size < 2) return ParseOutcome(emptyList(), 0)

        val headers = nonEmpty.first().map { normalizeHeader(it) }
        val drafts = mutableListOf<ImportedCarDraft>()
        var skipped = 0

        for (row in nonEmpty.drop(1)) {
            fun col(vararg aliases: String): String {
                val idx = headers.indexOfFirst { h -> aliases.any { alias -> h == alias || h.contains(alias) } }
                return if (idx in row.indices) row[idx].trim() else ""
            }

            val brand = col("brand", "marque", "الماركة", "ماركة")
            val model = col("model", "modele", "modèle", "الموديل", "موديل")
            val desc = col("description", "desc", "الوصف", "وصف", "ملاحظات")
            val fbUrl = col("facebook", "post_url", "permalink", "url", "الرابط", "رابط")
            val postDate = col("date", "created_time", "تاريخ")
            val phone = col("phone", "tel", "الهاتف", "هاتف", "رقم")
            val yearStr = col("year", "annee", "année", "السنة", "سنة")
            val priceStr = col("price", "prix", "السعر", "سعر")
            val kmStr = col("mileage", "km", "kilometrage", "الكيلومترات", "المسافة")
            val fuelStr = col("fuel", "carburant", "الوقود", "وقود")
            val transStr = col("transmission", "boite", "ناقل", "السرعة")
            val photosStr = col("photos", "images", "image", "الصور", "صور")

            if (brand.isBlank() && model.isBlank() && desc.isBlank()) {
                skipped++
                continue
            }

            val parsedFallback = FacebookPostParser.parsePost(
                rawText = "$brand $model $yearStr $priceStr $kmStr $desc",
                facebookPostUrl = fbUrl.ifBlank { null },
                facebookPostDate = postDate.ifBlank { null },
                importSource = ImportSource.CSV_EXCEL
            )

            val resolvedBrand = brand.ifBlank { parsedFallback.brand }.ifBlank { "غير محدد" }
            val resolvedModel = model.ifBlank { parsedFallback.model }.ifBlank { "غير محدد" }
            val resolvedYear = yearStr.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1960, 2030)
                ?: parsedFallback.year
            val resolvedPrice = parseFlexiblePrice(priceStr).takeIf { it > 0 } ?: parsedFallback.priceDzd
            val resolvedKm = parseFlexibleKm(kmStr).takeIf { it > 0 } ?: parsedFallback.mileageKm
            val resolvedFuel = if (fuelStr.isNotBlank()) FacebookPostParser.extractFuel(fuelStr.lowercase(Locale.ROOT)) else parsedFallback.fuelType
            val resolvedTrans = if (transStr.isNotBlank()) FacebookPostParser.extractTransmission(transStr.lowercase(Locale.ROOT)) else parsedFallback.transmission
            val resolvedPhone = phone.ifBlank { parsedFallback.publishedPhone.orEmpty() }.ifBlank { null }
            val photoUrls = photosStr
                .split("|", ";", "\n")
                .map { it.trim() }
                .filter { it.startsWith("http://") || it.startsWith("https://") || it.startsWith("res://") }
                .take(ZawaliRepository.MAX_PHOTOS)

            val cleanUrl = DeduplicationUtil.normalizeFacebookUrl(fbUrl)
            drafts.add(
                ImportedCarDraft(
                    brand = resolvedBrand,
                    model = resolvedModel,
                    year = resolvedYear,
                    priceDzd = resolvedPrice,
                    mileageKm = resolvedKm,
                    fuelType = resolvedFuel,
                    transmission = resolvedTrans,
                    condition = CarCondition.GOOD,
                    description = desc.ifBlank { parsedFallback.description },
                    publishedPhone = resolvedPhone,
                    facebookPostUrl = cleanUrl,
                    facebookPostDate = postDate.ifBlank { null },
                    photos = photoUrls,
                    importSource = ImportSource.CSV_EXCEL,
                    dedupeKey = DeduplicationUtil.buildDedupeKey(
                        cleanUrl, resolvedBrand, resolvedModel, resolvedYear, resolvedPrice, resolvedKm
                    )
                )
            )
        }
        return ParseOutcome(drafts, skipped)
    }

    private fun parseFlexiblePrice(raw: String): Long {
        if (raw.isBlank()) return 0L
        val extracted = FacebookPostParser.extractPriceDzd(raw)
        if (extracted > 0L) return extracted
        val digits = raw.filter { it.isDigit() }.toLongOrNull() ?: return 0L
        // If seller wrote "225" (meaning 225 million centimes), convert to DZD; if >= 10000 keep as DZD
        return if (digits in 15L..5000L) digits * 10_000L else digits
    }

    private fun parseFlexibleKm(raw: String): Long {
        if (raw.isBlank()) return 0L
        val extracted = FacebookPostParser.extractMileageKm(raw)
        if (extracted > 0L) return extracted
        return raw.filter { it.isDigit() }.toLongOrNull() ?: 0L
    }

    private fun normalizeHeader(raw: String): String =
        raw.trim().removePrefix("\uFEFF").lowercase(Locale.ROOT)

    fun parseCsvText(csvContent: String): List<List<String>> {
        val cleaned = csvContent.removePrefix("\uFEFF")
        val firstLine = cleaned.lineSequence().firstOrNull().orEmpty()
        val delimiter = when {
            firstLine.count { it == ';' } > firstLine.count { it == ',' } -> ';'
            firstLine.count { it == '\t' } > firstLine.count { it == ',' } -> '\t'
            else -> ','
        }
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < cleaned.length) {
            val ch = cleaned[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < cleaned.length && cleaned[i + 1] == '"') {
                            cell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        cell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == delimiter -> {
                    currentRow.add(cell.toString())
                    cell.clear()
                }
                ch == '\r' -> Unit
                ch == '\n' -> {
                    currentRow.add(cell.toString())
                    cell.clear()
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }

    private fun parseCsvRows(stream: InputStream): List<List<String>> {
        val content = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
        return parseCsvText(content)
    }

    private fun parseXlsxRows(stream: InputStream): List<List<String>> {
        val sharedStrings = mutableListOf<String>()
        var sheetXmlBytes: ByteArray? = null
        var sharedXmlBytes: ByteArray? = null

        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val entryName = entry.name.lowercase(Locale.ROOT)
                if (entryName == "xl/sharedstrings.xml") {
                    sharedXmlBytes = zis.readBytes()
                } else if (entryName == "xl/worksheets/sheet1.xml" || (sheetXmlBytes == null && entryName.startsWith("xl/worksheets/sheet") && entryName.endsWith(".xml"))) {
                    sheetXmlBytes = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        sharedXmlBytes?.let { bytes ->
            val parser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(bytes.inputStream(), "UTF-8")
            var event = parser.eventType
            var insideSi = false
            val currentText = StringBuilder()
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name == "si") {
                            insideSi = true
                            currentText.clear()
                        } else if (insideSi && parser.name == "t") {
                            currentText.append(parser.nextText())
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "si") {
                            sharedStrings.add(currentText.toString())
                            insideSi = false
                        }
                    }
                }
                event = parser.next()
            }
        }

        val rows = mutableListOf<List<String>>()
        sheetXmlBytes?.let { bytes ->
            val parser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(bytes.inputStream(), "UTF-8")
            var event = parser.eventType
            var currentRow = mutableListOf<String>()
            var cellType = ""
            var cellColIndex = 0
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name) {
                            "row" -> currentRow = mutableListOf()
                            "c" -> {
                                cellType = parser.getAttributeValue(null, "t").orEmpty()
                                val ref = parser.getAttributeValue(null, "r").orEmpty()
                                cellColIndex = columnRefToIndex(ref, currentRow.size)
                            }
                            "v", "t" -> {
                                val rawVal = parser.nextText()
                                val resolved = if (cellType == "s") {
                                    rawVal.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                                } else {
                                    rawVal
                                }
                                while (currentRow.size < cellColIndex) currentRow.add("")
                                if (cellColIndex < currentRow.size) {
                                    currentRow[cellColIndex] = resolved
                                } else {
                                    currentRow.add(resolved)
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "row" && currentRow.isNotEmpty()) {
                            rows.add(currentRow.toList())
                        }
                    }
                }
                event = parser.next()
            }
        }
        return rows
    }

    private fun columnRefToIndex(ref: String, fallback: Int): Int {
        val letters = ref.takeWhile { it.isLetter() }.uppercase(Locale.ROOT)
        if (letters.isEmpty()) return fallback
        var col = 0
        for (c in letters) {
            col = col * 26 + (c - 'A' + 1)
        }
        return (col - 1).coerceAtLeast(0)
    }
}

object FolderPhotoLoader {
    suspend fun loadCompressedPhotosFromFolder(
        context: Context,
        treeUri: Uri,
        maxPhotos: Int = ZawaliRepository.MAX_PHOTOS
    ): List<String> = withContext(Dispatchers.IO) {
        val results = mutableListOf<String>()
        try {
            val resolver = context.contentResolver
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext() && results.size < maxPhotos) {
                    val childId = cursor.getString(idIdx) ?: continue
                    val mime = cursor.getString(mimeIdx).orEmpty()
                    if (mime.startsWith("image/")) {
                        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        val compressed = ImageCompressionUtil.compressUriToDataUri(context, fileUri)
                        if (compressed != null) {
                            results.add(compressed)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Return whatever photos were successfully compressed
        }
        results
    }
}

object MetaGraphApiClient {
    suspend fun fetchPagePosts(
        pageIdOrHandle: String,
        pageAccessToken: String,
        limit: Int = 20
    ): Result<List<ImportedCarDraft>> = withContext(Dispatchers.IO) {
        val cleanPage = pageIdOrHandle.trim()
            .removePrefix("https://www.facebook.com/")
            .removePrefix("https://facebook.com/")
            .removePrefix("https://m.facebook.com/")
            .trim('/')
        val cleanToken = pageAccessToken.trim()

        if (cleanPage.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى إدخال معرّف صفحة Facebook (مثل Zawaliauto)"))
        }
        if (cleanToken.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException(
                    "يتطلب الاتصال الرسمي بـ Meta Graph API رمز وصول الصفحة (Page Access Token) المصرح به من مالك الصفحة. إذا لم يتوفر الرمز حالياً، استخدم الاستيراد عبر رابط المنشور أو ملف CSV/Excel أدناه."
                )
            )
        }

        var connection: HttpURLConnection? = null
        try {
            val fields = URLEncoder.encode(
                "id,message,created_time,permalink_url,attachments{media,subattachments}",
                "UTF-8"
            )
            val endpoint = "https://graph.facebook.com/v21.0/${URLEncoder.encode(cleanPage, "UTF-8")}/posts?fields=$fields&limit=${limit.coerceIn(1, 50)}"
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Authorization", "Bearer $cleanToken")
                setRequestProperty("Accept", "application/json")
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val apiError = try {
                    JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                } catch (_: Exception) {
                    ""
                }
                val friendly = if (apiError.isNotBlank()) {
                    "تعذر الوصول إلى Meta Graph API ($code): $apiError. استخدم الاستيراد عبر الرابط أو ملف CSV/Excel كبديل مباشر."
                } else {
                    "رفضت منصة Facebook الطلب (رمز $code). تأكد من صلاحيات pages_read_engagement ورمز الصفحة، أو استخدم الاستيراد عبر الرابط والملفات."
                }
                return@withContext Result.failure(IllegalStateException(friendly))
            }

            val root = JSONObject(body)
            val dataArray = root.optJSONArray("data")
            val drafts = mutableListOf<ImportedCarDraft>()

            if (dataArray != null) {
                for (i in 0 until dataArray.length()) {
                    val post = dataArray.optJSONObject(i) ?: continue
                    val message = post.optString("message").trim()
                    val permalink = post.optString("permalink_url").trim().ifBlank { null }
                    val createdTime = post.optString("created_time").trim().take(10).ifBlank { null }
                    val photos = extractGraphAttachmentImages(post)

                    if (message.isBlank() && photos.isEmpty()) continue

                    drafts.add(
                        FacebookPostParser.parsePost(
                            rawText = message,
                            facebookPostUrl = permalink,
                            facebookPostDate = createdTime,
                            photos = photos,
                            importSource = ImportSource.FACEBOOK_GRAPH
                        )
                    )
                }
            }

            if (drafts.isEmpty()) {
                Result.failure(IllegalStateException("لم تُرجع الصفحة أي منشورات قابلة للاستيراد. تحقق من صلاحيات الرمز أو استخدم الاستيراد عبر الروابط والملفات."))
            } else {
                Result.success(drafts)
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "تعذر الاتصال بـ Meta Graph API: ${e.localizedMessage ?: "خطأ في الشبكة"}. يمكنك الاستيراد مباشرة عبر روابط المنشورات أو ملفات CSV/Excel."
                )
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractGraphAttachmentImages(post: JSONObject): List<String> {
        val urls = mutableListOf<String>()
        val attachments = post.optJSONObject("attachments")?.optJSONArray("data") ?: return urls
        for (i in 0 until attachments.length()) {
            val att = attachments.optJSONObject(i) ?: continue
            val directSrc = att.optJSONObject("media")?.optJSONObject("image")?.optString("src").orEmpty()
            if (directSrc.startsWith("https://")) urls.add(directSrc)

            val subs = att.optJSONObject("subattachments")?.optJSONArray("data") ?: continue
            for (j in 0 until subs.length()) {
                val sub = subs.optJSONObject(j) ?: continue
                val subSrc = sub.optJSONObject("media")?.optJSONObject("image")?.optString("src").orEmpty()
                if (subSrc.startsWith("https://") && subSrc !in urls) urls.add(subSrc)
            }
        }
        return urls.take(ZawaliRepository.MAX_PHOTOS)
    }
}
