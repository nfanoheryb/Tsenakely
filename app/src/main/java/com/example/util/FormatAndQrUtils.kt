package com.example.util

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import com.example.data.TsenakelyRepository
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TsenakelyFormat {
  const val APK_DOWNLOAD_URL =
    "https://github.com/nfanoheryb/Tsenakely/releases/latest/download/Tsenakely.apk"
  const val DEVELOPER_WHATSAPP_NUMBER = "+261331602733"
  const val DEVELOPER_WHATSAPP_URL = "https://wa.me/261331602733"

  fun whatsappLicenseRequestUrl(deviceId: String, shopName: String): String {
    val msg =
      "Salama Tompoko, mangataka kaody lisansa Tsenakely aho.\nTsena: ${shopName.ifBlank { "Tsenakely" }}\nID Mpanjifa: $deviceId"
    return "$DEVELOPER_WHATSAPP_URL?text=${android.net.Uri.encode(msg)}"
  }

  private val ariaryFormatter: DecimalFormat by lazy {
    val symbols = DecimalFormatSymbols(Locale.FRANCE).apply { groupingSeparator = ' ' }
    DecimalFormat("#,###", symbols)
  }

  fun formatAriary(amount: Long): String = "${ariaryFormatter.format(amount)} Ar"

  fun formatPercent(part: Long, total: Long): String {
    if (total <= 0L) return "0%"
    val pct = (part * 100.0) / total
    val formatted = String.format(Locale.US, "%.1f", pct)
    return if (formatted.endsWith(".0")) "${formatted.dropLast(2)}%" else "$formatted%"
  }

  fun formatDateTime(millis: Long): String {
    val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return fmt.format(Date(millis))
  }

  fun formatRemainingDeleteWindow(
    createdAtMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    val remainingMillis =
      (TsenakelyRepository.SALE_DELETE_WINDOW_MILLIS - (nowMillis - createdAtMillis)).coerceAtLeast(0L)
    val totalMinutes = remainingMillis / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0) "${hours}o ${minutes}m sisa" else "${minutes}m sisa"
  }
}

object QrCodeGenerator {
  fun generateQrBitmap(
    content: String,
    sizePx: Int = 512,
    foregroundColor: Int = AndroidColor.parseColor("#0F241A"),
    backgroundColor: Int = AndroidColor.WHITE,
  ): Bitmap {
    val hints =
      mapOf(
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
        EncodeHintType.MARGIN to 2,
        EncodeHintType.CHARACTER_SET to "UTF-8",
      )
    val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val width = bitMatrix.width
    val height = bitMatrix.height
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
      val offset = y * width
      for (x in 0 until width) {
        pixels[offset + x] = if (bitMatrix[x, y]) foregroundColor else backgroundColor
      }
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
      setPixels(pixels, 0, width, 0, 0, width, height)
    }
  }
}
