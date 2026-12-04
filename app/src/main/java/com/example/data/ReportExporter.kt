package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.toColorInt
import com.example.model.ReportGroupBy
import com.example.model.ReportPeriodFilter
import com.example.model.ReportSummary
import com.example.model.formatDate
import com.example.model.formatInr
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    fun exportPdf(
        context: Context,
        summary: ReportSummary,
        periodFilter: ReportPeriodFilter,
        groupBy: ReportGroupBy
    ): Result<Uri> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "crochetcraft_report_${System.currentTimeMillis()}.pdf")

        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = "#0F766E".toColorInt()
            textSize = 20f
            isFakeBoldText = true
        }
        val subtitlePaint = Paint().apply {
            color = "#4B5563".toColorInt()
            textSize = 11f
        }
        val headerPaint = Paint().apply {
            color = "#1F2937".toColorInt()
            textSize = 12f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = "#1F2937".toColorInt()
            textSize = 10.5f
        }
        val accentPaint = Paint().apply {
            color = "#F97316".toColorInt()
            strokeWidth = 2f
        }
        val dividerPaint = Paint().apply {
            color = "#D6C7B8".toColorInt()
            strokeWidth = 1f
        }

        var y = 48f
        canvas.drawText("Crochet Craft Foundation Production Report", 40f, y, titlePaint)
        y += 20f
        canvas.drawText(
            "Period: ${periodFilter.label} (${formatDate(summary.periodStartMillis)} - ${formatDate(summary.periodEndMillis)})  |  Group: ${groupBy.label}",
            40f,
            y,
            subtitlePaint
        )
        y += 14f
        canvas.drawLine(40f, y, 555f, y, accentPaint)
        y += 24f

        canvas.drawText("Summary Metrics", 40f, y, headerPaint)
        y += 18f
        canvas.drawText("Total Ordered Qty: ${summary.totalOrderedQty}", 40f, y, bodyPaint)
        canvas.drawText("Total Dispatched Qty: ${summary.totalDispatchedQty}", 220f, y, bodyPaint)
        canvas.drawText("Pending Qty: ${summary.totalPendingQty}", 410f, y, bodyPaint)
        y += 16f
        canvas.drawText("Fulfillment Rate: ${"%.1f".format(summary.fulfillmentPercent)}%", 40f, y, bodyPaint)
        canvas.drawText("Estimated Order Value: ${formatInr(summary.totalOrderedValueInr)}", 220f, y, bodyPaint)
        canvas.drawText("Courier Charges: ${formatInr(summary.totalCourierChargesInr)}", 410f, y, bodyPaint)
        y += 24f
        canvas.drawLine(40f, y, 555f, y, dividerPaint)
        y += 20f

        fun drawTableHeader(targetCanvas: Canvas, startY: Float): Float {
            targetCanvas.drawText(groupBy.label.removeSuffix("-wise"), 40f, startY, headerPaint)
            targetCanvas.drawText("Ordered", 240f, startY, headerPaint)
            targetCanvas.drawText("Dispatched", 310f, startY, headerPaint)
            targetCanvas.drawText("Pending", 395f, startY, headerPaint)
            targetCanvas.drawText("Value", 470f, startY, headerPaint)
            targetCanvas.drawLine(40f, startY + 6f, 555f, startY + 6f, dividerPaint)
            return startY + 22f
        }

        y = drawTableHeader(canvas, y)
        summary.rows.forEach { row ->
            if (y > 785f) {
                document.finishPage(page)
                pageNum++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = drawTableHeader(canvas, 48f)
            }
            val label = if (row.groupName.length > 28) row.groupName.take(26) + ".." else row.groupName
            canvas.drawText(label, 40f, y, bodyPaint)
            canvas.drawText(row.orderedQty.toString(), 245f, y, bodyPaint)
            canvas.drawText(row.dispatchedQty.toString(), 320f, y, bodyPaint)
            canvas.drawText(row.pendingQty.toString(), 400f, y, bodyPaint)
            canvas.drawText(formatInr(row.estimatedValueInr), 470f, y, bodyPaint)
            y += 18f
        }

        if (summary.artisanCompletionTimes.isNotEmpty()) {
            y += 12f
            if (y > 740f) {
                document.finishPage(page)
                pageNum++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
            canvas.drawLine(40f, y, 555f, y, dividerPaint)
            y += 18f
            canvas.drawText("Average Toy Completion Time per Artisan (Days)", 40f, y, headerPaint)
            y += 18f
            canvas.drawText("Artisan", 40f, y, headerPaint)
            canvas.drawText("Toys Done", 250f, y, headerPaint)
            canvas.drawText("Avg Days", 335f, y, headerPaint)
            canvas.drawText("Fastest", 420f, y, headerPaint)
            canvas.drawText("Slowest", 495f, y, headerPaint)
            canvas.drawLine(40f, y + 6f, 555f, y + 6f, dividerPaint)
            y += 22f

            summary.artisanCompletionTimes.forEach { metric ->
                if (y > 785f) {
                    document.finishPage(page)
                    pageNum++
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = 48f
                }
                val label = if (metric.artisanName.length > 28) metric.artisanName.take(26) + ".." else metric.artisanName
                canvas.drawText(label, 40f, y, bodyPaint)
                canvas.drawText(metric.completedToysQty.toString(), 260f, y, bodyPaint)
                canvas.drawText("${"%.1f".format(metric.averageCompletionDays)} d", 340f, y, bodyPaint)
                canvas.drawText("${"%.1f".format(metric.fastestDays)} d", 422f, y, bodyPaint)
                canvas.drawText("${"%.1f".format(metric.slowestDays)} d", 497f, y, bodyPaint)
                y += 18f
            }
        }

        document.finishPage(page)
        FileOutputStream(file).use { out -> document.writeTo(out) }
        document.close()

        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun exportCsv(
        context: Context,
        summary: ReportSummary,
        periodFilter: ReportPeriodFilter,
        groupBy: ReportGroupBy
    ): Result<Uri> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "crochetcraft_report_${System.currentTimeMillis()}.csv")

        val sb = StringBuilder()
        // UTF-8 BOM for clean Microsoft Excel opening
        sb.append('\uFEFF')
        sb.appendLine("Crochet Craft Foundation Report")
        sb.appendLine("Period,${periodFilter.label},${formatDate(summary.periodStartMillis)} - ${formatDate(summary.periodEndMillis)}")
        sb.appendLine("Group By,${groupBy.label}")
        sb.appendLine("Total Ordered,${summary.totalOrderedQty},Total Dispatched,${summary.totalDispatchedQty},Pending,${summary.totalPendingQty},Fulfillment %,${"%.1f".format(summary.fulfillmentPercent)},Total Courier Charges (INR),${"%.2f".format(summary.totalCourierChargesInr)}")
        sb.appendLine()
        sb.appendLine("${groupBy.label.removeSuffix("-wise")},Ordered Qty,Dispatched Qty,Pending Qty,Fulfillment %,Estimated Value (INR)")
        summary.rows.forEach { row ->
            val safeName = "\"${row.groupName.replace("\"", "\"\"")}\""
            sb.appendLine("$safeName,${row.orderedQty},${row.dispatchedQty},${row.pendingQty},${"%.1f".format(row.fulfillmentPercent)},${"%.2f".format(row.estimatedValueInr)}")
        }

        if (summary.artisanCompletionTimes.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Average Toy Completion Time per Artisan")
            sb.appendLine("Artisan,Completed Toys,Avg Completion Days,Fastest (Days),Slowest (Days)")
            summary.artisanCompletionTimes.forEach { metric ->
                val safeName = "\"${metric.artisanName.replace("\"", "\"\"")}\""
                sb.appendLine("$safeName,${metric.completedToysQty},${"%.1f".format(metric.averageCompletionDays)},${"%.1f".format(metric.fastestDays)},${"%.1f".format(metric.slowestDays)}")
            }
        }

        file.writeText(sb.toString(), Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun shareExportedFile(context: Context, uri: Uri, mimeType: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
