package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.MonthConfig
import com.example.data.model.MonthlySummary
import com.example.data.model.OvertimeEntry
import com.example.util.BengaliFormatters
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PayslipPdfGenerator {
    private const val PAGE_WIDTH = 595 // A4 points (72 dpi)
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    fun generatePayslipPdf(
        context: Context,
        config: MonthConfig,
        summary: MonthlySummary,
        entries: List<OvertimeEntry>,
        userEmail: String,
    ): File {
        val outDir = File(context.cacheDir, "payslips").apply { mkdirs() }
        val outFile = File(outDir, "PaySlip_${config.monthKey}.pdf")

        val bengaliTypeface: Typeface = try {
            ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
        val boldTypeface = Typeface.create(bengaliTypeface, Typeface.BOLD)

        val document = PdfDocument()
        try {
            var pageNumber = 1
            var page = document.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            var canvas = page.canvas
            var y = drawHeader(canvas, config, userEmail, bengaliTypeface, boldTypeface)
            y = drawSummaryTable(canvas, config, summary, y, bengaliTypeface, boldTypeface)

            val sortedEntries = entries.sortedBy { it.date }
            if (sortedEntries.isNotEmpty()) {
                if (y > PAGE_HEIGHT - 160f) {
                    drawFooter(canvas, pageNumber, bengaliTypeface)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(
                        PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    )
                    canvas = page.canvas
                    y = MARGIN + 10f
                }

                y = drawEntriesSectionHeader(canvas, y, boldTypeface)
                y = drawEntriesTableHeader(canvas, y, boldTypeface)

                for (entry in sortedEntries) {
                    if (y > PAGE_HEIGHT - 84f) {
                        drawFooter(canvas, pageNumber, bengaliTypeface)
                        document.finishPage(page)
                        pageNumber++
                        page = document.startPage(
                            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                        )
                        canvas = page.canvas
                        y = MARGIN + 10f
                        y = drawEntriesTableHeader(canvas, y, boldTypeface)
                    }
                    y = drawEntryRow(canvas, entry, y, bengaliTypeface, boldTypeface)
                }
            }

            if (y > PAGE_HEIGHT - 105f) {
                drawFooter(canvas, pageNumber, bengaliTypeface)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = page.canvas
                y = MARGIN + 20f
            }

            drawSignatures(canvas, y + 24f, bengaliTypeface)
            drawFooter(canvas, pageNumber, bengaliTypeface)
            document.finishPage(page)

            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }
        return outFile
    }

    fun renderPdfPreviewPages(file: File, maxWidthPx: Int = 1080): List<Bitmap> {
        if (!file.exists()) return emptyList()
        val bitmaps = mutableListOf<Bitmap>()
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val scale = maxWidthPx.toFloat() / page.width.coerceAtLeast(1)
                        val width = maxWidthPx
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val c = Canvas(bmp)
                        c.drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    }
                }
            }
        }
        return bitmaps
    }

    fun getShareUri(context: Context, pdfFile: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
    }

    private fun drawHeader(
        canvas: Canvas,
        config: MonthConfig,
        userEmail: String,
        regular: Typeface,
        bold: Typeface,
    ): Float {
        // Dark obsidian top banner
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141923")
        }
        val bannerRect = RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 82f)
        canvas.drawRoundRect(bannerRect, 10f, 10f, headerPaint)

        // Gold accent bar on left
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5B800")
        }
        canvas.drawRoundRect(
            RectF(MARGIN, MARGIN, MARGIN + 8f, MARGIN + 82f),
            4f,
            4f,
            accentPaint
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5B800")
            textSize = 18f
            typeface = bold
        }
        canvas.drawText("মাসিক বেতন ও ওভারটাইম পে-স্লিপ", MARGIN + 20f, MARGIN + 30f, titlePaint)

        val subTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3E8F0")
            textSize = 11f
            typeface = regular
        }
        val monthTitle = BengaliFormatters.getBengaliMonthTitle(config.monthKey)
        canvas.drawText("মাস: $monthTitle  |  MONTHLY SALARY PAYSLIP", MARGIN + 20f, MARGIN + 50f, subTitlePaint)

        val dateGenerated = BengaliFormatters.toBengaliDigits(
            SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())
        )
        canvas.drawText("তৈরির তারিখ: $dateGenerated", MARGIN + 20f, MARGIN + 68f, subTitlePaint)

        // Employee Info Box
        val infoTop = MARGIN + 94f
        val infoBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F6F7FA")
        }
        val infoBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D5DCE6")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val infoRect = RectF(MARGIN, infoTop, PAGE_WIDTH - MARGIN, infoTop + 56f)
        canvas.drawRoundRect(infoRect, 8f, 8f, infoBoxPaint)
        canvas.drawRoundRect(infoRect, 8f, 8f, infoBorderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10.5f
            typeface = regular
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11.5f
            typeface = bold
        }

        val nameDisplay = config.employeeName.ifBlank { "কর্মচারী" }
        val roleDisplay = config.designation.ifBlank { "সাধারণ কর্মী" }
        canvas.drawText("নাম: $nameDisplay", MARGIN + 14f, infoTop + 21f, valuePaint)
        canvas.drawText("পদবি: $roleDisplay", MARGIN + 290f, infoTop + 21f, labelPaint)
        canvas.drawText("ইমেইল: ${userEmail.ifBlank { "—" }}", MARGIN + 14f, infoTop + 42f, labelPaint)

        return infoTop + 70f
    }

    private fun drawSummaryTable(
        canvas: Canvas,
        config: MonthConfig,
        summary: MonthlySummary,
        startY: Float,
        regular: Typeface,
        bold: Typeface,
    ): Float {
        var y = startY
        val sectionTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = bold
        }
        canvas.drawText("বেতন ও ভাতার সারসংক্ষেপ (Earnings Breakdown)", MARGIN, y, sectionTitle)
        y += 10f

        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
        val headerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f
            typeface = bold
        }
        val rowBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val altRowBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        val cellText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
            typeface = regular
        }
        val amountText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            typeface = bold
            textAlign = Paint.Align.RIGHT
        }

        val rowHeight = 24f
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, headerBg)
        canvas.drawText("আয়ের খাত", MARGIN + 10f, y + 16f, headerText)
        canvas.drawText("পরিমাণ / বিবরণ", MARGIN + 275f, y + 16f, headerText)
        canvas.drawText("টাকা (BDT)", PAGE_WIDTH - MARGIN - 10f, y + 16f, Paint(headerText).apply {
            textAlign = Paint.Align.RIGHT
        })
        y += rowHeight

        val rows = listOf(
            Triple(
                "মূল / মাসিক বেতন",
                "নির্ধারিত বেতন",
                BengaliFormatters.formatTaka(summary.baseSalary)
            ),
            Triple(
                "ওভারটাইম বিল",
                "${BengaliFormatters.formatHours(summary.totalOtHours)} ঘণ্টা × ${BengaliFormatters.formatInt(config.otRate)} ৳",
                BengaliFormatters.formatTaka(summary.totalOtAmount)
            ),
            Triple(
                "আয়রন ঝুঁকি ভাতা",
                "${BengaliFormatters.formatInt(summary.jhukiCount.toLong())} দিন × ${BengaliFormatters.formatInt(config.jhukiRate)} ৳",
                BengaliFormatters.formatTaka(summary.totalJhukiAmount)
            ),
            Triple(
                "নাইট বিল",
                "${BengaliFormatters.formatInt(summary.nightCount.toLong())} দিন × ${BengaliFormatters.formatInt(config.nightRate)} ৳",
                BengaliFormatters.formatTaka(summary.totalNightAmount)
            ),
            Triple(
                "টিফিন বিল",
                "${BengaliFormatters.formatInt(summary.tiffinCount.toLong())} দিন × ${BengaliFormatters.formatInt(config.tiffinRate)} ৳",
                BengaliFormatters.formatTaka(summary.totalTiffinAmount)
            ),
            Triple(
                "হাজিরা বোনাস",
                "${BengaliFormatters.formatInt(summary.bonusCount.toLong())} বার × ${BengaliFormatters.formatInt(config.bonusRate)} ৳",
                BengaliFormatters.formatTaka(summary.totalBonusAmount)
            ),
            Triple(
                "লাঞ্চ বিল",
                "${BengaliFormatters.formatInt(summary.lunchCount.toLong())} দিন × ${BengaliFormatters.formatInt(config.lunchRate)} ৳",
                BengaliFormatters.formatTaka(summary.totalLunchAmount)
            ),
        )

        rows.forEachIndexed { idx, (title, detail, amount) ->
            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, altRowBg)
            }
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, rowBorder)
            canvas.drawText(title, MARGIN + 10f, y + 16f, cellText)
            canvas.drawText(detail, MARGIN + 275f, y + 16f, cellText)
            canvas.drawText(amount, PAGE_WIDTH - MARGIN - 10f, y + 16f, amountText)
            y += rowHeight
        }

        // Grand total highlight row
        val totalBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF3C7") }
        val totalBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D97706")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#92400E")
            textSize = 12.5f
            typeface = bold
        }
        val totalAmountPaint = Paint(totalPaint).apply { textAlign = Paint.Align.RIGHT }

        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 30f, totalBg)
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 30f, totalBorder)
        canvas.drawText("সর্বমোট প্রদেয় বেতন (Net Payable Salary)", MARGIN + 10f, y + 20f, totalPaint)
        canvas.drawText(
            BengaliFormatters.formatTaka(summary.grandTotalSalary),
            PAGE_WIDTH - MARGIN - 10f,
            y + 20f,
            totalAmountPaint
        )

        return y + 48f
    }

    private fun drawEntriesSectionHeader(canvas: Canvas, y: Float, bold: Typeface): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12.5f
            typeface = bold
        }
        canvas.drawText("দৈনিক ওভারটাইম ও ভাতার বিবরণ (Daily Register)", MARGIN, y, paint)
        return y + 10f
    }

    private fun drawEntriesTableHeader(canvas: Canvas, y: Float, bold: Typeface): Float {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#334155") }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9f
            typeface = bold
        }
        val h = 20f
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + h, bg)

        canvas.drawText("তারিখ", MARGIN + 6f, y + 13f, text)
        canvas.drawText("বার", MARGIN + 72f, y + 13f, text)
        canvas.drawText("ওভারটাইম", MARGIN + 138f, y + 13f, text)
        canvas.drawText("ঝুঁকি", MARGIN + 225f, y + 13f, text)
        canvas.drawText("নাইট", MARGIN + 270f, y + 13f, text)
        canvas.drawText("টিফিন", MARGIN + 318f, y + 13f, text)
        canvas.drawText("বোনাস", MARGIN + 368f, y + 13f, text)
        canvas.drawText("লাঞ্চ", MARGIN + 420f, y + 13f, text)
        canvas.drawText("মোট", PAGE_WIDTH - MARGIN - 6f, y + 13f, Paint(text).apply {
            textAlign = Paint.Align.RIGHT
        })
        return y + h
    }

    private fun drawEntryRow(
        canvas: Canvas,
        entry: OvertimeEntry,
        y: Float,
        regular: Typeface,
        bold: Typeface,
    ): Float {
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 8.8f
            typeface = regular
        }
        val rightBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9f
            typeface = bold
            textAlign = Paint.Align.RIGHT
        }

        val h = 19f
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + h, border)

        val shortDate = BengaliFormatters.formatShortDisplayDate(entry.date)
        val otText = "${BengaliFormatters.formatHours(entry.otHours)}ঘ (${BengaliFormatters.formatInt(entry.otAmount)}৳)"

        canvas.drawText(shortDate, MARGIN + 6f, y + 13f, text)
        canvas.drawText(entry.dayName, MARGIN + 72f, y + 13f, text)
        canvas.drawText(otText, MARGIN + 138f, y + 13f, text)
        canvas.drawText(if (entry.jhukiAmount > 0) BengaliFormatters.formatInt(entry.jhukiAmount) else "—", MARGIN + 225f, y + 13f, text)
        canvas.drawText(if (entry.nightAmount > 0) BengaliFormatters.formatInt(entry.nightAmount) else "—", MARGIN + 270f, y + 13f, text)
        canvas.drawText(if (entry.tiffinAmount > 0) BengaliFormatters.formatInt(entry.tiffinAmount) else "—", MARGIN + 318f, y + 13f, text)
        canvas.drawText(if (entry.bonusAmount > 0) BengaliFormatters.formatInt(entry.bonusAmount) else "—", MARGIN + 368f, y + 13f, text)
        canvas.drawText(if (entry.lunchAmount > 0) BengaliFormatters.formatInt(entry.lunchAmount) else "—", MARGIN + 420f, y + 13f, text)
        canvas.drawText(
            BengaliFormatters.formatTaka(entry.totalDayAmount),
            PAGE_WIDTH - MARGIN - 6f,
            y + 13f,
            rightBold
        )
        return y + h
    }

    private fun drawSignatures(canvas: Canvas, y: Float, regular: Typeface) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            strokeWidth = 0.9f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10f
            typeface = regular
        }
        canvas.drawLine(MARGIN + 10f, y, MARGIN + 170f, y, linePaint)
        canvas.drawText("কর্মচারীর স্বাক্ষর", MARGIN + 48f, y + 15f, labelPaint)

        canvas.drawLine(PAGE_WIDTH - MARGIN - 170f, y, PAGE_WIDTH - MARGIN - 10f, y, linePaint)
        canvas.drawText("কর্তৃপক্ষের স্বাক্ষর", PAGE_WIDTH - MARGIN - 130f, y + 15f, labelPaint)
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int, regular: Typeface) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 8.5f
            typeface = regular
        }
        canvas.drawText(
            "বেতন ও ওভারটাইম অ্যাপ দ্বারা প্রস্তুতকৃত",
            MARGIN,
            PAGE_HEIGHT - 18f,
            footerPaint
        )
        canvas.drawText(
            "পৃষ্ঠা ${BengaliFormatters.formatInt(pageNumber.toLong())}",
            PAGE_WIDTH - MARGIN - 45f,
            PAGE_HEIGHT - 18f,
            footerPaint
        )
    }
}
