package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.SaleWithItems
import com.example.data.ShopSettings
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PairedBluetoothPrinter(
  val name: String,
  val address: String,
)

object BluetoothReceiptPrinter {
  private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

  fun hasBluetoothConnectPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  private fun getAdapter(context: Context): BluetoothAdapter? {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    return manager?.adapter
  }

  @SuppressLint("MissingPermission")
  fun getPairedPrinters(context: Context): List<PairedBluetoothPrinter> {
    if (!hasBluetoothConnectPermission(context)) return emptyList()
    val adapter = getAdapter(context) ?: return emptyList()
    return try {
      adapter.bondedDevices
        ?.map { device: BluetoothDevice ->
          PairedBluetoothPrinter(
            name = device.name?.takeIf { it.isNotBlank() } ?: "Mpanonta tsy fantatra",
            address = device.address,
          )
        }
        ?.sortedBy { it.name.lowercase() }
        ?: emptyList()
    } catch (_: SecurityException) {
      emptyList()
    }
  }

  fun buildReceiptText(saleWithItems: SaleWithItems, settings: ShopSettings): String {
    val sale = saleWithItems.sale
    val shopName = settings.shopName.ifBlank { "Tsenakely" }
    val sb = StringBuilder()
    sb.appendLine(shopName.uppercase())
    if (settings.shopPhone.isNotBlank()) {
      sb.appendLine("Finday: ${settings.shopPhone}")
    }
    if (settings.shopAddress.isNotBlank()) {
      sb.appendLine(settings.shopAddress)
    }
    sb.appendLine("--------------------------------")
    sb.appendLine("Rosia : ${sale.receiptNumber}")
    sb.appendLine("Daty  : ${TsenakelyFormat.formatDateTime(sale.createdAtMillis)}")
    if (sale.paymentMethod == "TROSA" && sale.customerName.isNotBlank()) {
      sb.appendLine("Trosa : ${sale.customerName}")
    }
    sb.appendLine("--------------------------------")
    saleWithItems.items.forEach { item ->
      sb.appendLine(item.productName)
      val left = "  ${item.quantity} x ${TsenakelyFormat.formatAriary(item.unitPriceAr)}"
      val right = TsenakelyFormat.formatAriary(item.subtotalAr)
      val spaces = (32 - left.length - right.length).coerceAtLeast(1)
      sb.append(left).append(" ".repeat(spaces)).appendLine(right)
    }
    sb.appendLine("--------------------------------")
    sb.appendLine(formatLine("TOTALINY:", TsenakelyFormat.formatAriary(sale.totalAr)))
    sb.appendLine(formatLine("VOLA OMENA:", TsenakelyFormat.formatAriary(sale.paidAr)))
    if (sale.paymentMethod == "TROSA") {
      val debtLeft = (sale.totalAr - sale.paidAr).coerceAtLeast(0L)
      sb.appendLine(formatLine("TROSA SISA:", TsenakelyFormat.formatAriary(debtLeft)))
    } else {
      sb.appendLine(formatLine("SISA AVERINA:", TsenakelyFormat.formatAriary(sale.changeAr)))
    }
    sb.appendLine("--------------------------------")
    sb.appendLine("Misaotra tamin'ny fividianana!")
    sb.appendLine("Tongasoa indray ao amin'ny $shopName")
    return sb.toString()
  }

  private fun formatLine(label: String, value: String): String {
    val spaces = (32 - label.length - value.length).coerceAtLeast(1)
    return label + " ".repeat(spaces) + value
  }

  fun buildEscPosBytes(saleWithItems: SaleWithItems, settings: ShopSettings): ByteArray {
    val sale = saleWithItems.sale
    val shopName = settings.shopName.ifBlank { "Tsenakely" }
    val charset = Charset.forName("UTF-8")
    val out = ByteArrayOutputStream()

    out.write(byteArrayOf(0x1B, 0x40))
    out.write(byteArrayOf(0x1B, 0x61, 0x01))
    out.write(byteArrayOf(0x1B, 0x45, 0x01))
    out.write(byteArrayOf(0x1D, 0x21, 0x11))
    out.write("$shopName\n".toByteArray(charset))
    out.write(byteArrayOf(0x1D, 0x21, 0x00))
    out.write(byteArrayOf(0x1B, 0x45, 0x00))

    if (settings.shopPhone.isNotBlank()) {
      out.write("Finday: ${settings.shopPhone}\n".toByteArray(charset))
    }
    if (settings.shopAddress.isNotBlank()) {
      out.write("${settings.shopAddress}\n".toByteArray(charset))
    }

    out.write(byteArrayOf(0x1B, 0x61, 0x00))
    out.write("--------------------------------\n".toByteArray(charset))
    out.write("Rosia : ${sale.receiptNumber}\n".toByteArray(charset))
    out.write("Daty  : ${TsenakelyFormat.formatDateTime(sale.createdAtMillis)}\n".toByteArray(charset))
    if (sale.paymentMethod == "TROSA" && sale.customerName.isNotBlank()) {
      out.write("Trosa : ${sale.customerName}\n".toByteArray(charset))
    }
    out.write("--------------------------------\n".toByteArray(charset))

    saleWithItems.items.forEach { item ->
      out.write("${item.productName}\n".toByteArray(charset))
      val left = "  ${item.quantity} x ${TsenakelyFormat.formatAriary(item.unitPriceAr)}"
      val right = TsenakelyFormat.formatAriary(item.subtotalAr)
      val spaces = (32 - left.length - right.length).coerceAtLeast(1)
      out.write((left + " ".repeat(spaces) + right + "\n").toByteArray(charset))
    }

    out.write("--------------------------------\n".toByteArray(charset))
    out.write(byteArrayOf(0x1B, 0x45, 0x01))
    out.write((formatLine("TOTALINY:", TsenakelyFormat.formatAriary(sale.totalAr)) + "\n").toByteArray(charset))
    out.write(byteArrayOf(0x1B, 0x45, 0x00))
    out.write((formatLine("VOLA OMENA:", TsenakelyFormat.formatAriary(sale.paidAr)) + "\n").toByteArray(charset))
    if (sale.paymentMethod == "TROSA") {
      val debtLeft = (sale.totalAr - sale.paidAr).coerceAtLeast(0L)
      out.write((formatLine("TROSA SISA:", TsenakelyFormat.formatAriary(debtLeft)) + "\n").toByteArray(charset))
    } else {
      out.write((formatLine("SISA AVERINA:", TsenakelyFormat.formatAriary(sale.changeAr)) + "\n").toByteArray(charset))
    }
    out.write("--------------------------------\n".toByteArray(charset))
    out.write(byteArrayOf(0x1B, 0x61, 0x01))
    out.write("Misaotra tamin'ny fividianana!\n".toByteArray(charset))
    out.write("$shopName\n\n\n".toByteArray(charset))
    out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
    return out.toByteArray()
  }

  @SuppressLint("MissingPermission")
  suspend fun printReceipt(
    context: Context,
    printerAddress: String,
    saleWithItems: SaleWithItems,
    settings: ShopSettings,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      if (printerAddress.isBlank()) {
        return@withContext Result.failure(
          IllegalStateException("Tsy mbola misy mpanonta Bluetooth voafidy ao amin'ny Lisansa & Tsena.")
        )
      }
      if (!hasBluetoothConnectPermission(context)) {
        return@withContext Result.failure(
          SecurityException("Mila alalana Bluetooth Connect aloha.")
        )
      }
      val adapter =
        getAdapter(context)
          ?: return@withContext Result.failure(
            IllegalStateException("Tsy manana Bluetooth ity fitaovana ity.")
          )
      if (!adapter.isEnabled) {
        return@withContext Result.failure(
          IllegalStateException("Alefaso aloha ny Bluetooth.")
        )
      }

      val device =
        try {
          adapter.getRemoteDevice(printerAddress)
        } catch (_: IllegalArgumentException) {
          return@withContext Result.failure(
            IllegalArgumentException("Adiresy Bluetooth tsy manankery.")
          )
        }

      try {
        adapter.cancelDiscovery()
        device.createRfcommSocketToServiceRecord(SPP_UUID).use { socket ->
          socket.connect()
          val bytes = buildEscPosBytes(saleWithItems, settings)
          socket.outputStream.write(bytes)
          socket.outputStream.flush()
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(
            "Tsy tafiditra tamin'ny mpanonta Bluetooth: ${e.localizedMessage ?: "Hadisoana"}"
          )
        )
      }
    }
}
