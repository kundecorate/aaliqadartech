package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.HtOfficePaymentUtils
import com.example.model.Validators
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PdfTextSpan(
    val text: String,
    val xStart: Float,
    val xEnd: Float,
    val yBaseline: Float,
    val fontSize: Float,
    val pageIndex: Int
)

data class ExtractedPdfPaymentRow(
    val rowId: String,
    val pageNumber: Int,
    val refId: String,
    val artisanName: String,
    val accountNo: String,
    val paymentDateText: String,
    val paymentDateMillis: Long,
    val amount: Double,
    val isValid: Boolean,
    val validationNote: String = ""
)

data class ExtractedPdfPaymentDocument(
    val fileName: String,
    val pageCount: Int,
    val mouze: String,
    val rows: List<ExtractedPdfPaymentRow>,
    val detectedHeaders: List<String>
)

/**
 * Pure-Kotlin coordinate table parser for digital text PDFs containing HT Payment Received tables
 * (columns: Ref ID, Name, A/C Number, Date, Sum of Amount, plus optional top Mouze metadata).
 */
object PdfPaymentTableParser {

    private data class CellChunk(
        val text: String,
        val xStart: Float,
        val xEnd: Float
    ) {
        val centerX: Float get() = (xStart + xEnd) / 2f
    }

    private data class VisualLine(
        val pageIndex: Int,
        val yBaseline: Float,
        val chunks: List<CellChunk>
    )

    private data class HeaderColumnSpec(
        val role: ColumnRole,
        val label: String,
        val xStart: Float,
        val xEnd: Float,
        val centerX: Float
    )

    private enum class ColumnRole {
        REF_ID,
        NAME,
        ACCOUNT_NO,
        DATE,
        AMOUNT,
        OTHER
    }

    fun parseSpans(
        fileName: String,
        pageCount: Int,
        spans: List<PdfTextSpan>,
        preferDayFirstDate: Boolean = true
    ): ExtractedPdfPaymentDocument {
        val nonBlankSpans = spans.filter { it.text.isNotBlank() }
        if (nonBlankSpans.isEmpty()) {
            return ExtractedPdfPaymentDocument(
                fileName = fileName,
                pageCount = pageCount,
                mouze = "",
                rows = emptyList(),
                detectedHeaders = emptyList()
            )
        }

        val visualLines = buildVisualLines(nonBlankSpans)
        var detectedMouze = ""
        var activeColumns: List<HeaderColumnSpec>? = null
        val detectedHeaders = mutableListOf<String>()
        val extractedRows = mutableListOf<ExtractedPdfPaymentRow>()
        var rowCounter = 0

        for (line in visualLines) {
            val headerCandidate = detectHeaderColumns(line.chunks)
            if (headerCandidate != null) {
                activeColumns = headerCandidate
                if (detectedHeaders.isEmpty()) {
                    detectedHeaders += headerCandidate.map { it.label }
                }
                continue
            }

            // Capture top metadata lines like "Mouze   RAJKOT (QUTBI MOHALLA)" before table starts
            if (activeColumns == null) {
                val mouzeCandidate = extractMouzeFromLine(line.chunks)
                if (mouzeCandidate.isNotBlank()) {
                    detectedMouze = mouzeCandidate
                }
                continue
            }

            // Skip summary/total/footer lines
            if (isSummaryOrFooterLine(line.chunks)) {
                continue
            }

            val mapped = mapLineToColumns(line.chunks, activeColumns)
            val refId = HtOfficePaymentUtils.normalizeRefId(mapped[ColumnRole.REF_ID].orEmpty())
            val name = mapped[ColumnRole.NAME].orEmpty().trim()
            val accountNo = mapped[ColumnRole.ACCOUNT_NO].orEmpty().trim()
            val dateText = mapped[ColumnRole.DATE].orEmpty().trim()
            val amountRaw = mapped[ColumnRole.AMOUNT].orEmpty().trim()

            // Skip lines that don't represent a payment row (e.g., stray page footer numbers)
            if (refId.isBlank() && accountNo.isBlank() && amountRaw.isBlank()) continue
            if (refId.isBlank() && name.isBlank()) continue

            val parsedAmount = parseAmount(amountRaw)
            val parsedDateMillis = parseDateMillis(dateText, preferDayFirstDate)
            val errors = buildList {
                if (refId.isBlank()) add("Missing Ref ID")
                if (name.isBlank()) add("Missing Name")
                if (HtOfficePaymentUtils.normalizeAccountNo(accountNo).isBlank()) add("Missing A/C Number")
                if (parsedDateMillis == null || dateText.isBlank()) add("Invalid Date")
                if (parsedAmount == null || parsedAmount <= 0.0) add("Invalid Amount")
            }

            rowCounter++
            extractedRows += ExtractedPdfPaymentRow(
                rowId = "pdf_row_${rowCounter}_${refId.ifBlank { "blank" }}",
                pageNumber = line.pageIndex,
                refId = refId,
                artisanName = name,
                accountNo = accountNo,
                paymentDateText = dateText,
                paymentDateMillis = parsedDateMillis ?: 0L,
                amount = parsedAmount ?: 0.0,
                isValid = errors.isEmpty(),
                validationNote = errors.joinToString(", ")
            )
        }

        return ExtractedPdfPaymentDocument(
            fileName = fileName,
            pageCount = pageCount,
            mouze = detectedMouze,
            rows = extractedRows,
            detectedHeaders = detectedHeaders
        )
    }

    private fun buildVisualLines(spans: List<PdfTextSpan>): List<VisualLine> {
        val sortedFontSizes = spans.map { it.fontSize.takeIf { f -> f > 1f } ?: 10f }.sorted()
        val medianFontSize = sortedFontSizes[sortedFontSizes.size / 2]
        val yTolerance = max(2.8f, medianFontSize * 0.45f)

        val result = mutableListOf<VisualLine>()
        val byPage = spans.groupBy { it.pageIndex }.toSortedMap()

        for ((pageIndex, pageSpans) in byPage) {
            val sortedY = pageSpans.sortedWith(compareBy<PdfTextSpan> { it.yBaseline }.thenBy { it.xStart })
            val lineGroups = mutableListOf<MutableList<PdfTextSpan>>()
            for (span in sortedY) {
                val targetGroup = lineGroups.lastOrNull()?.takeIf { grp ->
                    val avgY = grp.map { it.yBaseline }.average().toFloat()
                    abs(span.yBaseline - avgY) <= yTolerance
                }
                if (targetGroup != null) {
                    targetGroup += span
                } else {
                    lineGroups += mutableListOf(span)
                }
            }

            for (group in lineGroups) {
                val ordered = group.sortedBy { it.xStart }
                val chunks = mergeAdjacentLineSpans(ordered, medianFontSize)
                if (chunks.isNotEmpty()) {
                    result += VisualLine(
                        pageIndex = pageIndex,
                        yBaseline = group.map { it.yBaseline }.average().toFloat(),
                        chunks = chunks
                    )
                }
            }
        }
        return result
    }

    private fun mergeAdjacentLineSpans(
        ordered: List<PdfTextSpan>,
        medianFontSize: Float
    ): List<CellChunk> {
        if (ordered.isEmpty()) return emptyList()
        val chunks = mutableListOf<CellChunk>()
        var currentText = StringBuilder(ordered.first().text.trim())
        var currentStart = ordered.first().xStart
        var currentEnd = ordered.first().xEnd
        var currentFont = ordered.first().fontSize.takeIf { it > 1f } ?: medianFontSize

        for (i in 1 until ordered.size) {
            val next = ordered[i]
            val nextText = next.text.trim()
            if (nextText.isEmpty()) continue
            val gap = next.xStart - currentEnd
            val gapThreshold = max(currentFont * 0.55f, 5.2f)
            if (gap <= gapThreshold) {
                if (gap > currentFont * 0.14f && currentText.isNotEmpty() && !currentText.endsWith(" ")) {
                    currentText.append(' ')
                }
                currentText.append(nextText)
                currentEnd = max(currentEnd, next.xEnd)
            } else {
                val finalized = currentText.toString().trim()
                if (finalized.isNotEmpty()) {
                    chunks += CellChunk(finalized, currentStart, currentEnd)
                }
                currentText = StringBuilder(nextText)
                currentStart = next.xStart
                currentEnd = next.xEnd
                currentFont = next.fontSize.takeIf { it > 1f } ?: medianFontSize
            }
        }
        val last = currentText.toString().trim()
        if (last.isNotEmpty()) {
            chunks += CellChunk(last, currentStart, currentEnd)
        }
        return chunks
    }

    private fun extractMouzeFromLine(chunks: List<CellChunk>): String {
        val joined = chunks.joinToString(" ") { it.text }.trim()
        if (chunks.size >= 2 && chunks[0].text.contains("mouze", ignoreCase = true)) {
            return chunks.drop(1).joinToString(" ") { it.text }.trim()
        }
        val regex = Regex("^(?:mouze|center|centre)\\s*[:\\-]?\\s*(.+)$", RegexOption.IGNORE_CASE)
        val match = regex.matchEntire(joined)
        return match?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    private fun detectHeaderColumns(chunks: List<CellChunk>): List<HeaderColumnSpec>? {
        if (chunks.size < 4) return null
        val specs = chunks.map { chunk ->
            val lower = chunk.text.lowercase(Locale.US)
            val role = when {
                lower.contains("ref") -> ColumnRole.REF_ID
                lower.contains("name") || lower.contains("artisan") -> ColumnRole.NAME
                lower.contains("a/c") || lower.contains("acc") || lower.contains("bank") -> ColumnRole.ACCOUNT_NO
                lower.contains("date") -> ColumnRole.DATE
                lower.contains("amount") || lower.contains("amt") || lower.contains("sum") -> ColumnRole.AMOUNT
                else -> ColumnRole.OTHER
            }
            HeaderColumnSpec(
                role = role,
                label = chunk.text,
                xStart = chunk.xStart,
                xEnd = chunk.xEnd,
                centerX = chunk.centerX
            )
        }
        val roles = specs.map { it.role }.toSet()
        val hasRequiredColumns = ColumnRole.REF_ID in roles &&
            ColumnRole.ACCOUNT_NO in roles &&
            (ColumnRole.AMOUNT in roles || ColumnRole.DATE in roles)
        return if (hasRequiredColumns) specs else null
    }

    private fun isSummaryOrFooterLine(chunks: List<CellChunk>): Boolean {
        val combined = chunks.joinToString(" ") { it.text }.lowercase(Locale.US).trim()
        if (combined.startsWith("grand total") || combined.startsWith("total amount")) return true
        if (chunks.firstOrNull()?.text?.trim()?.equals("total", ignoreCase = true) == true) return true
        if (combined.startsWith("page ") && combined.contains(" of ")) return true
        return false
    }

    private fun mapLineToColumns(
        chunks: List<CellChunk>,
        columns: List<HeaderColumnSpec>
    ): Map<ColumnRole, String> {
        val mapped = mutableMapOf<ColumnRole, String>()
        if (chunks.size == columns.size) {
            chunks.forEachIndexed { idx, chunk ->
                val role = columns[idx].role
                if (role != ColumnRole.OTHER) {
                    val prev = mapped[role]
                    mapped[role] = if (prev.isNullOrBlank()) chunk.text else "$prev ${chunk.text}"
                }
            }
            return mapped
        }

        val boundaries = buildList {
            add(Float.NEGATIVE_INFINITY)
            for (i in 0 until columns.size - 1) {
                val mid = (columns[i].xEnd + columns[i + 1].xStart) / 2f
                add(mid)
            }
            add(Float.POSITIVE_INFINITY)
        }

        for (chunk in chunks) {
            val center = chunk.centerX
            var colIdx = (0 until columns.size).firstOrNull { idx ->
                center >= boundaries[idx] && center < boundaries[idx + 1]
            }
            if (colIdx == null) {
                colIdx = columns.indices.minByOrNull { idx -> abs(center - columns[idx].centerX) } ?: 0
            }
            val role = columns[colIdx].role
            if (role != ColumnRole.OTHER) {
                val prev = mapped[role]
                mapped[role] = if (prev.isNullOrBlank()) chunk.text else "$prev ${chunk.text}"
            }
        }
        return mapped
    }

    fun parseAmount(raw: String): Double? {
        val cleaned = raw
            .replace("₹", "")
            .replace("Rs.", "", ignoreCase = true)
            .replace("Rs", "", ignoreCase = true)
            .replace("INR", "", ignoreCase = true)
            .replace(",", "")
            .trim()
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        return Validators.roundCurrency(value).takeIf { it > 0.0 }
    }

    fun parseDateMillis(raw: String, preferDayFirst: Boolean = true): Long? {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isEmpty()) return null

        val patterns = if (preferDayFirst) {
            listOf(
                "dd/MM/yyyy",
                "d/M/yyyy",
                "dd-MM-yyyy",
                "d-M-yyyy",
                "yyyy-MM-dd",
                "dd MMM yyyy",
                "d MMM yyyy",
                "dd-MMM-yyyy",
                "MM/dd/yyyy",
                "M/d/yyyy"
            )
        } else {
            listOf(
                "MM/dd/yyyy",
                "M/d/yyyy",
                "MM-dd-yyyy",
                "M-d-yyyy",
                "yyyy-MM-dd",
                "MMM dd, yyyy",
                "dd/MM/yyyy",
                "d/M/yyyy"
            )
        }

        val utc = TimeZone.getTimeZone("UTC")
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = utc
                    isLenient = false
                }
                val parsed = sdf.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next supported pattern
            }
        }
        return null
    }
}

class PdfBoxPaymentExtractor(context: Context) {
    private val appContext = context.applicationContext

    companion object {
        @Volatile
        private var resourceLoaderInitialized = false
    }

    private fun ensurePdfBoxInitialized() {
        if (!resourceLoaderInitialized) {
            synchronized(this) {
                if (!resourceLoaderInitialized) {
                    PDFBoxResourceLoader.init(appContext)
                    resourceLoaderInitialized = true
                }
            }
        }
    }

    suspend fun extractFromUri(
        uri: Uri,
        preferDayFirstDate: Boolean = true
    ): Result<ExtractedPdfPaymentDocument> = withContext(Dispatchers.IO) {
        runCatching {
            ensurePdfBoxInitialized()
            val fileName = resolveDisplayName(uri) ?: "payment_records.pdf"
            val spans = mutableListOf<PdfTextSpan>()
            var pageCount = 0

            val inputStream = appContext.contentResolver.openInputStream(uri)
                ?: error("Unable to open the selected PDF file.")

            inputStream.use { stream ->
                PDDocument.load(stream).use { doc ->
                    pageCount = doc.numberOfPages
                    val stripper = object : PDFTextStripper() {
                        init {
                            sortByPosition = true
                        }

                        override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                            if (textPositions.isNullOrEmpty()) return
                            var curText = StringBuilder()
                            var startX = Float.MAX_VALUE
                            var endX = Float.MIN_VALUE
                            var sumY = 0f
                            var count = 0
                            var maxFont = 0f
                            var prevEndX = Float.NaN

                            for (pos in textPositions) {
                                val ch = pos.unicode ?: continue
                                if (ch.isBlank() && curText.isEmpty()) continue
                                val posX = pos.xDirAdj
                                val posEndX = pos.xDirAdj + pos.widthDirAdj
                                val fontPt = pos.fontSizeInPt.takeIf { it > 1f } ?: 10f
                                val wordGapThreshold = max(pos.widthOfSpace * 1.45f, fontPt * 0.45f)

                                if (!prevEndX.isNaN() && (posX - prevEndX) > wordGapThreshold && curText.isNotEmpty()) {
                                    val finalized = curText.toString().trim()
                                    if (finalized.isNotEmpty()) {
                                        spans += PdfTextSpan(
                                            text = finalized,
                                            xStart = startX,
                                            xEnd = endX,
                                            yBaseline = sumY / count.coerceAtLeast(1),
                                            fontSize = maxFont,
                                            pageIndex = currentPageNo
                                        )
                                    }
                                    curText = StringBuilder()
                                    startX = Float.MAX_VALUE
                                    endX = Float.MIN_VALUE
                                    sumY = 0f
                                    count = 0
                                    maxFont = 0f
                                }

                                curText.append(ch)
                                if (ch.isNotBlank()) {
                                    if (posX < startX) startX = posX
                                    if (posEndX > endX) endX = posEndX
                                    sumY += pos.yDirAdj
                                    count++
                                    if (fontPt > maxFont) maxFont = fontPt
                                }
                                prevEndX = posEndX
                            }

                            val trailing = curText.toString().trim()
                            if (trailing.isNotEmpty() && count > 0) {
                                spans += PdfTextSpan(
                                    text = trailing,
                                    xStart = startX,
                                    xEnd = endX,
                                    yBaseline = sumY / count.coerceAtLeast(1),
                                    fontSize = maxFont,
                                    pageIndex = currentPageNo
                                )
                            }
                        }
                    }
                    stripper.getText(doc)
                }
            }

            PdfPaymentTableParser.parseSpans(
                fileName = fileName,
                pageCount = pageCount,
                spans = spans,
                preferDayFirstDate = preferDayFirstDate
            )
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull() ?: uri.lastPathSegment
    }
}
