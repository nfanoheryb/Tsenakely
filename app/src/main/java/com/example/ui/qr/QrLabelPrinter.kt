package com.example.ui.qr

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.ProductEntity
import com.example.ui.model.Formatters
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

object QrLabelPrinter {

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    fun renderSingleLabelBitmap(product: ProductEntity): Bitmap {
        val width = 640
        val height = 780
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6CFC7")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(16f, 16f, width - 16f, height - 16f, 28f, 28f, borderPaint)

        val shopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B34720")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("TSENAKELY", width / 2f, 64f, shopPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F1A17")
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val title = ellipsizeText(titlePaint, product.name, width - 80f)
        canvas.drawText(title, width / 2f, 118f, titlePaint)

        val qrSize = 440
        val qrBitmap = generateQrBitmap(product.effectiveQrCode(), qrSize)
        val qrLeft = (width - qrSize) / 2f
        val qrTop = 148f
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)

        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F1A17")
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "${Formatters.formatAriary(product.sellPriceAr)} / ${product.unit}",
            width / 2f,
            654f,
            pricePaint
        )

        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D655E")
            textSize = 24f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(product.effectiveQrCode(), width / 2f, 706f, codePaint)

        return bitmap
    }

    fun shareSingleQrLabelImage(context: Context, product: ProductEntity) {
        val dir = File(context.cacheDir, "qr_exports").apply { mkdirs() }
        val safeName = product.name.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24).ifEmpty { "entana" }
        val file = File(dir, "qr_${safeName}_${product.id}.png")
        val bitmap = renderSingleLabelBitmap(product)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "QR Code - ${product.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Zarao na tahirizo ny sary QR"))
    }

    fun shareQrLabelsPdf(context: Context, products: List<ProductEntity>, title: String = "Tsenakely QR") {
        val dir = File(context.cacheDir, "qr_exports").apply { mkdirs() }
        val file = File(dir, Formatters.suggestedQrPdfFileName())
        val pdf = buildA4PdfDocument(products)
        try {
            FileOutputStream(file).use { out ->
                pdf.writeTo(out)
            }
        } finally {
            pdf.close()
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Zarao na alefaso hatao impression (PDF)"))
    }

    fun writeQrLabelsPdfToUri(context: Context, uri: Uri, products: List<ProductEntity>) {
        val pdf = buildA4PdfDocument(products)
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                pdf.writeTo(out)
                out.flush()
            } ?: throw IllegalStateException("Tsy azo nosokafana ny rakitra PDF.")
        } finally {
            pdf.close()
        }
    }

    fun printQrLabels(context: Context, products: List<ProductEntity>, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            private var printedPdf: PrintedPdfDocument? = null
            private var totalPages = 1

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                printedPdf = PrintedPdfDocument(context, newAttributes)
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val perPage = 15 // 3 cols x 5 rows
                totalPages = ((products.size.coerceAtLeast(1) + perPage - 1) / perPage)
                val info = PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(totalPages)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pdf = printedPdf ?: run {
                    callback.onWriteFailed("Tsy voaomana ny antontan-taratasy.")
                    return
                }
                try {
                    val perPage = 15
                    for (pageIndex in 0 until totalPages) {
                        if (cancellationSignal?.isCanceled == true) {
                            callback.onWriteCancelled()
                            return
                        }
                        val page = pdf.startPage(pageIndex)
                        val start = pageIndex * perPage
                        val end = minOf(start + perPage, products.size)
                        val slice = if (start < end) products.subList(start, end) else emptyList()
                        drawGridPage(
                            canvas = page.canvas,
                            pageWidth = page.info.pageWidth.toFloat(),
                            pageHeight = page.info.pageHeight.toFloat(),
                            products = slice,
                            pageNumber = pageIndex + 1,
                            totalPages = totalPages
                        )
                        pdf.finishPage(page)
                    }
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage ?: "Hadisoana teo am-panontana")
                } finally {
                    pdf.close()
                    printedPdf = null
                }
            }
        }

        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    private fun buildA4PdfDocument(products: List<ProductEntity>): PdfDocument {
        // Standard A4 in points (72 dpi): 595 x 842
        val pageWidth = 595
        val pageHeight = 842
        val perPage = 15 // 3 cols x 5 rows
        val totalPages = ((products.size.coerceAtLeast(1) + perPage - 1) / perPage)
        val document = PdfDocument()

        for (pageIndex in 0 until totalPages) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
            val page = document.startPage(pageInfo)
            val start = pageIndex * perPage
            val end = minOf(start + perPage, products.size)
            val slice = if (start < end) products.subList(start, end) else emptyList()
            drawGridPage(
                canvas = page.canvas,
                pageWidth = pageWidth.toFloat(),
                pageHeight = pageHeight.toFloat(),
                products = slice,
                pageNumber = pageIndex + 1,
                totalPages = totalPages
            )
            document.finishPage(page)
        }
        return document
    }

    private fun drawGridPage(
        canvas: Canvas,
        pageWidth: Float,
        pageHeight: Float,
        products: List<ProductEntity>,
        pageNumber: Int,
        totalPages: Int
    ) {
        canvas.drawColor(Color.WHITE)

        val marginX = pageWidth * 0.045f
        val marginTop = pageHeight * 0.055f
        val marginBottom = pageHeight * 0.04f

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B34720")
            textSize = (pageWidth * 0.022f).coerceIn(11f, 16f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Tsenakely — Kaody QR Entana", marginX, marginTop * 0.65f, headerPaint)

        val pageNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D655E")
            textSize = (pageWidth * 0.017f).coerceIn(9f, 12f)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Pejy $pageNumber / $totalPages", pageWidth - marginX, marginTop * 0.65f, pageNumPaint)

        val cols = 3
        val rows = 5
        val gap = pageWidth * 0.018f
        val cellW = (pageWidth - 2 * marginX - gap * (cols - 1)) / cols
        val cellH = (pageHeight - marginTop - marginBottom - gap * (rows - 1)) / rows

        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C2BBB4")
            style = Paint.Style.STROKE
            strokeWidth = 1f
            pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F1A17")
            textSize = (cellH * 0.095f).coerceIn(9f, 14f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B34720")
            textSize = (cellH * 0.092f).coerceIn(9f, 14f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D655E")
            textSize = (cellH * 0.068f).coerceIn(7f, 10f)
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }

        products.forEachIndexed { idx, product ->
            val col = idx % cols
            val row = idx / cols
            val left = marginX + col * (cellW + gap)
            val top = marginTop + row * (cellH + gap)
            val right = left + cellW
            val bottom = top + cellH
            val centerX = (left + right) / 2f

            canvas.drawRoundRect(left, top, right, bottom, 8f, 8f, dashPaint)

            val labelName = ellipsizeText(namePaint, product.name, cellW - 14f)
            canvas.drawText(labelName, centerX, top + cellH * 0.14f, namePaint)

            val qrSide = minOf(cellW * 0.64f, cellH * 0.56f).toInt().coerceAtLeast(64)
            val qrBitmap = generateQrBitmap(product.effectiveQrCode(), qrSide)
            val qrLeft = (centerX - qrSide / 2f).toInt()
            val qrTop = (top + cellH * 0.20f).toInt()
            val destRect = Rect(qrLeft, qrTop, qrLeft + qrSide, qrTop + qrSide)
            canvas.drawBitmap(qrBitmap, null, destRect, null)

            canvas.drawText(
                "${Formatters.formatAriary(product.sellPriceAr)}/${product.unit}",
                centerX,
                bottom - cellH * 0.14f,
                pricePaint
            )
            canvas.drawText(
                ellipsizeText(codePaint, product.effectiveQrCode(), cellW - 12f),
                centerX,
                bottom - cellH * 0.05f,
                codePaint
            )
        }
    }

    private fun ellipsizeText(paint: Paint, text: String, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.isNotEmpty() && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return if (trimmed.isEmpty()) text.take(1) else "$trimmed…"
    }
}
