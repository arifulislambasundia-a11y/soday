package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.entity.OrderWithDetails
import com.example.domain.model.BusinessSettings
import com.example.domain.model.DailyReport
import com.example.domain.model.RouteDay
import com.example.domain.model.RouteReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class GeneratedPdfResult(
    val uri: Uri,
    val fileName: String,
    val displayPath: String
)

class PdfGenerator(private val context: Context) {

    private val banglaTypeface: Typeface by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.noto_sans_bengali) }.getOrNull()
            ?: Typeface.DEFAULT
    }

    suspend fun generateOrderMemoPdf(
        orderDetails: OrderWithDetails,
        settings: BusinessSettings
    ): Result<GeneratedPdfResult> = withContext(Dispatchers.IO) {
        runCatching {
            val order = orderDetails.order
            val shop = orderDetails.shop
            val items = orderDetails.items
            val dateStr = FormatUtils.formatFileDate(order.createdAt)
            val fileName = "Sodoy_Order_${order.orderNumber}_$dateStr.pdf"

            val pageWidth = 595
            val pageHeight = 842
            val margin = 36f
            val contentWidth = (pageWidth - margin * 2).toInt()

            val pdf = PdfDocument()
            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas = page.canvas
            var y = margin

            val headerBgPaint = Paint().apply { color = Color.rgb(11, 110, 79) }
            val lightCardPaint = Paint().apply { color = Color.rgb(242, 247, 245) }
            val dividerPaint = Paint().apply {
                color = Color.rgb(210, 222, 217)
                strokeWidth = 1f
            }
            val tableHeaderPaint = Paint().apply { color = Color.rgb(230, 242, 237) }

            val titlePaint = createTextPaint(22f, Color.WHITE, bold = true)
            val subHeaderPaint = createTextPaint(11f, Color.rgb(220, 245, 236), bold = false)
            val labelBoldPaint = createTextPaint(11.5f, Color.rgb(20, 35, 30), bold = true)
            val bodyPaint = createTextPaint(10.5f, Color.rgb(35, 50, 45), bold = false)
            val mutedPaint = createTextPaint(9.5f, Color.rgb(95, 110, 105), bold = false)
            val amountBoldPaint = createTextPaint(12f, Color.rgb(11, 110, 79), bold = true)
            val duePaint = createTextPaint(12f, Color.rgb(185, 28, 28), bold = true)

            // Header Banner
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + 74f, 10f, 10f, headerBgPaint)
            drawTextBlock(canvas, settings.companyName.ifBlank { "সদয়" }, titlePaint, margin + 16f, y + 12f, contentWidth / 2)
            drawTextBlock(canvas, "সেলস অর্ডার মেমো / ইনভয়েস", subHeaderPaint, margin + 16f, y + 44f, contentWidth / 2)

            val orderMeta = "অর্ডার নং: ${order.orderNumber}\nতারিখ: ${FormatUtils.formatDate(order.createdAt)}\nসময়: ${FormatUtils.formatTime(order.createdAt)}"
            drawTextBlock(
                canvas,
                orderMeta,
                createTextPaint(10.5f, Color.WHITE, bold = false),
                pageWidth / 2f + 10f,
                y + 12f,
                contentWidth / 2 - 26,
                Layout.Alignment.ALIGN_OPPOSITE
            )
            y += 88f

            // Shop Info Box
            val routeLabel = RouteDay.fromName(order.routeName).let { "${it.banglaName} (${it.routeName})" }
            val shopInfoText = buildString {
                appendLine("দোকান: ${shop.name}")
                appendLine("মালিক: ${shop.ownerName}   |   ফোন: ${shop.phone}")
                appendLine("ঠিকানা: ${shop.address}")
                append("রুট: $routeLabel")
            }
            val shopHeight = measureTextHeight(shopInfoText, bodyPaint, contentWidth - 24) + 20f
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + shopHeight, 8f, 8f, lightCardPaint)
            drawTextBlock(canvas, shopInfoText, bodyPaint, margin + 12f, y + 10f, contentWidth - 24)
            y += shopHeight + 14f

            // Table Header
            fun drawTableHeader(targetCanvas: Canvas, topY: Float): Float {
                targetCanvas.drawRect(margin, topY, pageWidth - margin, topY + 26f, tableHeaderPaint)
                drawTextBlock(targetCanvas, "পণ্য", labelBoldPaint, margin + 8f, topY + 6f, 220)
                drawTextBlock(targetCanvas, "পরিমাণ", labelBoldPaint, margin + 235f, topY + 6f, 70, Layout.Alignment.ALIGN_CENTER)
                drawTextBlock(targetCanvas, "দর", labelBoldPaint, margin + 310f, topY + 6f, 70, Layout.Alignment.ALIGN_OPPOSITE)
                drawTextBlock(targetCanvas, "ছাড়%", labelBoldPaint, margin + 385f, topY + 6f, 50, Layout.Alignment.ALIGN_OPPOSITE)
                drawTextBlock(targetCanvas, "মোট", labelBoldPaint, margin + 440f, topY + 6f, (contentWidth - 448), Layout.Alignment.ALIGN_OPPOSITE)
                return topY + 30f
            }

            y = drawTableHeader(canvas, y)

            val sym = settings.currencySymbol.ifBlank { "৳" }
            for (item in items) {
                val itemNameText = "${item.productNameSnapshot} (${item.unitSnapshot})"
                val rowH = maxOf(24f, measureTextHeight(itemNameText, bodyPaint, 220) + 10f)
                if (y + rowH > pageHeight - 170f) {
                    pdf.finishPage(page)
                    pageNumber += 1
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = margin
                    y = drawTableHeader(canvas, y)
                }

                drawTextBlock(canvas, itemNameText, bodyPaint, margin + 8f, y + 3f, 220)
                drawTextBlock(canvas, "${item.quantity}", bodyPaint, margin + 235f, y + 3f, 70, Layout.Alignment.ALIGN_CENTER)
                drawTextBlock(canvas, FormatUtils.formatMoney(item.unitPrice, sym), bodyPaint, margin + 310f, y + 3f, 70, Layout.Alignment.ALIGN_OPPOSITE)
                drawTextBlock(canvas, "${item.discountPercent.toInt()}%", bodyPaint, margin + 385f, y + 3f, 50, Layout.Alignment.ALIGN_OPPOSITE)
                drawTextBlock(canvas, FormatUtils.formatMoney(item.lineTotal, sym), labelBoldPaint, margin + 440f, y + 3f, contentWidth - 448, Layout.Alignment.ALIGN_OPPOSITE)
                y += rowH
                canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
                y += 4f
            }

            y += 12f
            if (y > pageHeight - 170f) {
                pdf.finishPage(page)
                pageNumber += 1
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin
            }

            // Summary Card
            val summaryBoxTop = y
            val summaryLeft = pageWidth / 2f + 10f
            val summaryWidth = (pageWidth - margin - summaryLeft).toInt()
            canvas.drawRoundRect(summaryLeft - 10f, summaryBoxTop, pageWidth - margin, summaryBoxTop + 118f, 8f, 8f, lightCardPaint)

            var sy = summaryBoxTop + 10f
            fun drawSummaryRow(label: String, value: String, valuePaint: TextPaint = labelBoldPaint) {
                drawTextBlock(canvas, label, bodyPaint, summaryLeft, sy, summaryWidth / 2)
                drawTextBlock(canvas, value, valuePaint, summaryLeft + summaryWidth / 2f - 4f, sy, summaryWidth / 2 - 4, Layout.Alignment.ALIGN_OPPOSITE)
                sy += 20f
            }
            drawSummaryRow("সাবটোটাল:", FormatUtils.formatMoney(order.subtotal, sym))
            drawSummaryRow("ছাড়:", "- ${FormatUtils.formatMoney(order.discountAmount, sym)}")
            drawSummaryRow("নিট মোট:", FormatUtils.formatMoney(order.netTotal, sym), amountBoldPaint)
            drawSummaryRow("জমা (Paid):", FormatUtils.formatMoney(order.paidAmount, sym), amountBoldPaint)
            drawSummaryRow("বাকি (Due):", FormatUtils.formatMoney(order.dueAmount, sym), if (order.dueAmount > 0) duePaint else amountBoldPaint)

            if (order.note.isNotBlank()) {
                drawTextBlock(
                    canvas,
                    "নোট: ${order.note}",
                    mutedPaint,
                    margin,
                    summaryBoxTop + 8f,
                    (summaryLeft - margin - 24f).toInt()
                )
            }

            // Footer
            val footerY = pageHeight - margin - 42f
            canvas.drawLine(margin, footerY, pageWidth - margin, footerY, dividerPaint)
            drawTextBlock(
                canvas,
                settings.invoiceFooter.ifBlank { "সদয়-এর সাথে ব্যবসা করার জন্য ধন্যবাদ!" },
                labelBoldPaint,
                margin,
                footerY + 10f,
                contentWidth,
                Layout.Alignment.ALIGN_CENTER
            )
            drawTextBlock(
                canvas,
                "Powered by সদয় অফলাইন সেলস অ্যাপ",
                mutedPaint,
                margin,
                footerY + 28f,
                contentWidth,
                Layout.Alignment.ALIGN_CENTER
            )

            pdf.finishPage(page)
            savePdfToDownloads(pdf, fileName)
        }
    }

    suspend fun generateDailyReportPdf(
        report: DailyReport,
        settings: BusinessSettings
    ): Result<GeneratedPdfResult> = withContext(Dispatchers.IO) {
        runCatching {
            val dateMillis = FormatUtils.millisFromEpochDay(report.dateEpochDay)
            val fileName = "Sodoy_Daily_Report_${FormatUtils.formatFileDate(dateMillis)}.pdf"
            val sym = settings.currencySymbol.ifBlank { "৳" }

            val lines = buildList {
                add("দৈনিক সেলস রিপোর্ট — ${FormatUtils.formatDate(dateMillis)}")
                add("মোট অর্ডার: ${report.totalOrders} টি")
                add("মোট বিক্রি: ${FormatUtils.formatMoney(report.totalSales, sym)}")
                add("মোট জমা: ${FormatUtils.formatMoney(report.totalPaid, sym)}")
                add("মোট বাকি: ${FormatUtils.formatMoney(report.totalDue, sym)}")
                add("মোট দোকান: ${report.totalShops} টি | ভিজিট হয়েছে: ${report.visitedShops} টি")
                add("মোট পণ্য পরিমাণ: ${report.totalProductQuantity} ইউনিট")
                report.topProduct?.let {
                    add("সর্বোচ্চ বিক্রিত পণ্য: ${it.productName} (${it.totalQuantity} ${it.unit} - ${FormatUtils.formatMoney(it.totalAmount, sym)})")
                }
                add("")
                add("অর্ডার তালিকা:")
                report.orders.forEach { ow ->
                    add("• ${ow.order.orderNumber} | ${ow.shop.name} | মোট: ${FormatUtils.formatMoney(ow.order.netTotal, sym)} | জমা: ${FormatUtils.formatMoney(ow.order.paidAmount, sym)} | বাকি: ${FormatUtils.formatMoney(ow.order.dueAmount, sym)}")
                }
            }
            writeSimpleReportPdf(settings.companyName.ifBlank { "সদয়" }, "দৈনিক রিপোর্ট", lines, fileName)
        }
    }

    suspend fun generateRouteReportPdf(
        report: RouteReport,
        settings: BusinessSettings
    ): Result<GeneratedPdfResult> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "Sodoy_Route_${report.routeName}_${FormatUtils.formatFileDate()}.pdf"
            val sym = settings.currencySymbol.ifBlank { "৳" }

            val lines = buildList {
                add("রুট রিপোর্ট — ${report.banglaName} (${report.routeName})")
                add("মোট দোকান: ${report.totalShops} টি")
                add("মোট অর্ডার: ${report.totalOrders} টি")
                add("মোট বিক্রি: ${FormatUtils.formatMoney(report.totalSales, sym)}")
                add("মোট আদায়/জমা: ${FormatUtils.formatMoney(report.totalCollection, sym)}")
                add("মোট বাকি: ${FormatUtils.formatMoney(report.totalDue, sym)}")
                add("গড় অর্ডার মূল্য: ${FormatUtils.formatMoney(report.averageOrderValue, sym)}")
                add("")
                add("শীর্ষ পণ্যসমূহ:")
                if (report.topProducts.isEmpty()) {
                    add("কোনো বিক্রিত পণ্য নেই")
                } else {
                    report.topProducts.forEachIndexed { idx, p ->
                        add("${idx + 1}. ${p.productName} — ${p.totalQuantity} ${p.unit} (${FormatUtils.formatMoney(p.totalAmount, sym)})")
                    }
                }
            }
            writeSimpleReportPdf(settings.companyName.ifBlank { "সদয়" }, "রুট সেলস রিপোর্ট", lines, fileName)
        }
    }

    private fun writeSimpleReportPdf(
        company: String,
        subtitle: String,
        lines: List<String>,
        fileName: String
    ): GeneratedPdfResult {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = (pageWidth - margin * 2).toInt()
        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        val headerBg = Paint().apply { color = Color.rgb(11, 110, 79) }
        val titlePaint = createTextPaint(20f, Color.WHITE, bold = true)
        val subPaint = createTextPaint(11f, Color.rgb(220, 245, 236), bold = false)
        val bodyPaint = createTextPaint(11f, Color.rgb(30, 45, 40), bold = false)

        canvas.drawRoundRect(margin, margin, pageWidth - margin, margin + 62f, 10f, 10f, headerBg)
        drawTextBlock(canvas, company, titlePaint, margin + 16f, margin + 10f, contentWidth - 32)
        drawTextBlock(canvas, subtitle, subPaint, margin + 16f, margin + 38f, contentWidth - 32)

        var y = margin + 80f
        for (line in lines) {
            val h = measureTextHeight(line.ifEmpty { " " }, bodyPaint, contentWidth) + 6f
            if (y + h > pageHeight - margin) {
                pdf.finishPage(page)
                pageNum += 1
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = margin
            }
            if (line.isNotEmpty()) {
                drawTextBlock(canvas, line, bodyPaint, margin, y, contentWidth)
            }
            y += h
        }
        pdf.finishPage(page)
        return savePdfToDownloads(pdf, fileName)
    }

    private fun savePdfToDownloads(pdf: PdfDocument, fileName: String): GeneratedPdfResult {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relativePath = Environment.DIRECTORY_DOWNLOADS + "/Sodoy/PDF"
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("MediaStore PDF ফাইল তৈরি করতে পারেনি")

                resolver.openOutputStream(uri)?.use { out ->
                    pdf.writeTo(out)
                } ?: throw IllegalStateException("PDF আউটপুট স্ট্রিম খোলা যায়নি")

                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)

                return GeneratedPdfResult(
                    uri = uri,
                    fileName = fileName,
                    displayPath = "Downloads/Sodoy/PDF/$fileName"
                )
            } else {
                @Suppress("DEPRECATION")
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val targetDir = File(downloadsDir, "Sodoy/PDF").apply { if (!exists()) mkdirs() }
                val outFile = File(targetDir, fileName)
                FileOutputStream(outFile).use { out ->
                    pdf.writeTo(out)
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                return GeneratedPdfResult(
                    uri = uri,
                    fileName = fileName,
                    displayPath = "Downloads/Sodoy/PDF/$fileName"
                )
            }
        } catch (e: Exception) {
            // Internal fallback if public external storage permission wasn't granted on API <= 28
            val internalDir = File(context.filesDir, "Sodoy/PDF").apply { if (!exists()) mkdirs() }
            val outFile = File(internalDir, fileName)
            FileOutputStream(outFile).use { out ->
                pdf.writeTo(out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            return GeneratedPdfResult(
                uri = uri,
                fileName = fileName,
                displayPath = outFile.absolutePath
            )
        } finally {
            pdf.close()
        }
    }

    fun sharePdf(uri: Uri, title: String = "সদয় অর্ডার মেমো শেয়ার করুন") {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun openPdf(uri: Uri) {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(viewIntent) }
    }

    private fun createTextPaint(sizeSp: Float, colorInt: Int, bold: Boolean): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizeSp
            color = colorInt
            typeface = if (bold) Typeface.create(banglaTypeface, Typeface.BOLD) else banglaTypeface
        }
    }

    private fun drawTextBlock(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ) {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(20))
            .setAlignment(alignment)
            .setLineSpacing(2f, 1.05f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun measureTextHeight(text: String, paint: TextPaint, width: Int): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(20))
            .setLineSpacing(2f, 1.05f)
            .build()
        return layout.height.toFloat()
    }
}
