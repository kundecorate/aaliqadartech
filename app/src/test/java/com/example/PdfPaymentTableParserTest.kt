package com.example

import com.example.data.PdfPaymentTableParser
import com.example.data.PdfTextSpan
import com.example.model.HtOfficePayment
import com.example.model.HtOfficePaymentUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfPaymentTableParserTest {

    @Test
    fun `parseSpans extracts Mouze and exact Rajkot PDF table columns cleanly`() {
        val spans = listOf(
            // Top Mouze metadata line
            PdfTextSpan("Mouze", 52.8f, 84.0f, 68.2f, 10f, 1),
            PdfTextSpan("RAJKOT (QUTBI MOHALLA)", 101.2f, 232.0f, 68.2f, 10f, 1),

            // Table header line
            PdfTextSpan("Ref ID", 52.8f, 84.0f, 94.6f, 10f, 1),
            PdfTextSpan("Name", 101.2f, 130.0f, 94.6f, 10f, 1),
            PdfTextSpan("A/C Number", 309.0f, 365.0f, 94.6f, 10f, 1),
            PdfTextSpan("Date", 389.6f, 412.0f, 94.6f, 10f, 1),
            PdfTextSpan("Sum of Amount", 450.1f, 520.0f, 94.6f, 10f, 1),

            // Data Row 1
            PdfTextSpan("20875", 62.0f, 88.0f, 110.2f, 10f, 1),
            PdfTextSpan("BHARMAL ALIFIYABEN MAHMADBHAI", 101.2f, 290.0f, 110.2f, 10f, 1),
            PdfTextSpan("43247177376", 312.0f, 365.0f, 110.2f, 10f, 1),
            PdfTextSpan("05/11/2026", 389.6f, 438.0f, 110.2f, 10f, 1),
            PdfTextSpan("1165", 498.0f, 520.0f, 110.2f, 10f, 1),

            // Data Row 2
            PdfTextSpan("21139", 62.0f, 88.0f, 125.8f, 10f, 1),
            PdfTextSpan("BHARMAL ALIFIYABEN MAHMADBHAI", 101.2f, 290.0f, 125.8f, 10f, 1),
            PdfTextSpan("43247177376", 312.0f, 365.0f, 125.8f, 10f, 1),
            PdfTextSpan("05/11/2026", 389.6f, 438.0f, 125.8f, 10f, 1),
            PdfTextSpan("525", 502.0f, 520.0f, 125.8f, 10f, 1),

            // Data Row 3
            PdfTextSpan("21307", 62.0f, 88.0f, 141.4f, 10f, 1),
            PdfTextSpan("BHARMAL ALIFIYABEN MAHMADBHAI", 101.2f, 290.0f, 141.4f, 10f, 1),
            PdfTextSpan("43247177376", 312.0f, 365.0f, 141.4f, 10f, 1),
            PdfTextSpan("05/11/2026", 389.6f, 438.0f, 141.4f, 10f, 1),
            PdfTextSpan("525", 502.0f, 520.0f, 141.4f, 10f, 1)
        )

        val doc = PdfPaymentTableParser.parseSpans(
            fileName = "RAJKOT (QUTBI MOHALLA).pdf",
            pageCount = 1,
            spans = spans,
            preferDayFirstDate = true
        )

        assertEquals("RAJKOT (QUTBI MOHALLA)", doc.mouze)
        assertEquals(3, doc.rows.size)
        assertTrue(doc.rows.all { it.isValid })

        assertEquals("20875", doc.rows[0].refId)
        assertEquals("BHARMAL ALIFIYABEN MAHMADBHAI", doc.rows[0].artisanName)
        assertEquals("43247177376", doc.rows[0].accountNo)
        assertEquals("05/11/2026", doc.rows[0].paymentDateText)
        assertEquals(1165.0, doc.rows[0].amount, 0.001)

        assertEquals("21139", doc.rows[1].refId)
        assertEquals(525.0, doc.rows[1].amount, 0.001)
        assertEquals("21307", doc.rows[2].refId)
        assertEquals(525.0, doc.rows[2].amount, 0.001)
    }

    @Test
    fun `HtOfficePaymentUtils sorts descending and generates stable dedup keys`() {
        val older = HtOfficePayment(
            id = "p1",
            refId = "20875",
            accountNo = "4324-7177-376",
            paymentDateText = "05/11/2026",
            paymentDateMillis = 1793836800000L, // 2026-11-05
            amount = 1165.0
        )
        val sameDayHigherRef = HtOfficePayment(
            id = "p2",
            refId = "21307",
            accountNo = "43247177376",
            paymentDateText = "05/11/2026",
            paymentDateMillis = 1793836800000L,
            amount = 525.0
        )
        val newerDate = HtOfficePayment(
            id = "p3",
            refId = "10500",
            accountNo = "43247177376",
            paymentDateText = "12/11/2026",
            paymentDateMillis = 1794441600000L,
            amount = 900.0
        )

        val sorted = HtOfficePaymentUtils.sortDescending(listOf(older, sameDayHigherRef, newerDate))
        assertEquals(listOf("10500", "21307", "20875"), sorted.map { it.refId })

        assertEquals(
            HtOfficePaymentUtils.dedupKey("20875", "4324-7177-376"),
            HtOfficePaymentUtils.dedupKey(" 20875 ", "43247177376")
        )
        assertEquals(
            HtOfficePaymentUtils.deterministicDocId("20875", "4324-7177-376"),
            HtOfficePaymentUtils.deterministicDocId("20875", "43247177376")
        )
    }
}
