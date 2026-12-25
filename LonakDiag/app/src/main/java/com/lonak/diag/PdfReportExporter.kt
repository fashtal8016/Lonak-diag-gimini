package com.lonak.diag

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportExporter {
    fun exportLiveReportToUri(
        context: Context,
        uri: Uri,
        vehicleInfo: VehicleInfo,
        pids: List<PidSpec>,
        liveValues: Map<String, Float>
    ): Result<String> {
        return try {
            val doc = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 32f
            val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

            var pageNum = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            var page = doc.startPage(pageInfo)
            var canvas = page.canvas
            var y = 36f

            val bgPaint = Paint().apply { color = Color.WHITE }
            val linePaint = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }
            val headerBoxPaint = Paint().apply { color = Color.rgb(13, 20, 28) }
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                isFakeBoldText = true
            }
            val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(20, 25, 30)
                textSize = 11f
            }
            val paramPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(25, 30, 38)
                textSize = 10.5f
                isFakeBoldText = true
            }
            val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(0, 145, 70)
                textSize = 10.5f
                isFakeBoldText = true
            }
            val stdPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(20, 100, 200)
                textSize = 10f
            }

            fun drawStatic(text: String, paint: TextPaint, x: Float, top: Float, width: Int, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): Float {
                val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                    .setAlignment(align)
                    .build()
                canvas.save()
                canvas.translate(x, top)
                layout.draw(canvas)
                canvas.restore()
                return layout.height.toFloat()
            }

            fun drawHeader() {
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)
                canvas.drawRect(margin, 24f, pageWidth - margin, 74f, headerBoxPaint)
                drawStatic("lonak diag  |  گزارش پارامترهای زنده خودرو", titlePaint, margin + 12f, 38f, (pageWidth - 2 * margin - 24f).toInt(), Layout.Alignment.ALIGN_CENTER)
                y = 86f
                val infoText = "تاریخ: $dateStr   |   ECU: ${vehicleInfo.ecuName}   |   VIN: ${vehicleInfo.vin}   |   پروتکل: ${vehicleInfo.protocol}"
                y += drawStatic(infoText, subHeaderPaint, margin, y, (pageWidth - 2 * margin).toInt(), Layout.Alignment.ALIGN_NORMAL) + 12f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 10f
                drawStatic("نام پارامتر", paramPaint, margin, y, 210)
                drawStatic("مقدار ECU", valuePaint, margin + 220f, y, 110, Layout.Alignment.ALIGN_CENTER)
                drawStatic("مقدار استاندارد", stdPaint, margin + 340f, y, 190)
                y += 20f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 8f
            }

            drawHeader()

            pids.forEach { spec ->
                if (y > pageHeight - 60f) {
                    doc.finishPage(page)
                    pageNum++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                    page = doc.startPage(pageInfo)
                    canvas = page.canvas
                    drawHeader()
                }
                val v = liveValues[spec.id]
                val vText = if (v != null) String.format(Locale.US, "%.2f %s", v, spec.unit) else "--"
                val h1 = drawStatic(spec.name, paramPaint, margin, y, 210)
                val h2 = drawStatic(vText, valuePaint, margin + 220f, y, 110, Layout.Alignment.ALIGN_CENTER)
                val h3 = drawStatic(spec.standard, stdPaint, margin + 340f, y, 190)
                val rowH = maxOf(h1, h2, h3, 18f)
                y += rowH + 6f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 6f
            }

            doc.finishPage(page)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                doc.writeTo(out)
            } ?: throw IllegalStateException("خطا در باز کردن فایل خروجی")
            doc.close()
            Result.success("گزارش PDF با موفقیت ذخیره شد (${pids.size} پارامتر).")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
