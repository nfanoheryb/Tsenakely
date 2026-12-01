package com.example.ui.print

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.local.PaymentMethods
import com.example.data.local.SaleWithItems
import com.example.ui.model.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.text.Normalizer
import java.util.UUID

enum class ReceiptPaperWidth(
    val shortLabel: String,
    val detailLabel: String,
    val cols: Int
) {
    MM_58(shortLabel = "58 mm", detailLabel = "58 mm (32 litera)", cols = 32),
    MM_78(shortLabel = "78 / 80 mm", detailLabel = "78 / 80 mm (46 litera)", cols = 46)
}

data class ReceiptLine(
    val name: String,
    val unit: String,
    val quantity: Double,
    val unitPriceAr: Long,
    val lineTotalAr: Long
)

data class ReceiptData(
    val saleId: Long,
    val shopName: String,
    val createdAt: Long,
    val paymentMethod: String,
    val customerName: String?,
    val items: List<ReceiptLine>,
    val totalAr: Long,
    val cashGivenAr: Long? = null
) {
    companion object {
        fun fromSaleWithItems(saleWithItems: SaleWithItems, shopName: String): ReceiptData {
            val s = saleWithItems.sale
            val lines = if (saleWithItems.items.isNotEmpty()) {
                saleWithItems.items.map { item ->
                    ReceiptLine(
                        name = item.productName,
                        unit = item.unit,
                        quantity = item.quantity,
                        unitPriceAr = item.unitPriceAr,
                        lineTotalAr = kotlin.math.round(item.unitPriceAr * item.quantity).toLong()
                    )
                }
            } else {
                listOf(
                    ReceiptLine(
                        name = s.summaryText.ifBlank { "Varotra" },
                        unit = "isa",
                        quantity = 1.0,
                        unitPriceAr = s.totalAr,
                        lineTotalAr = s.totalAr
                    )
                )
            }
            return ReceiptData(
                saleId = s.id,
                shopName = shopName,
                createdAt = s.createdAt,
                paymentMethod = s.paymentMethod,
                customerName = s.customerName,
                items = lines,
                totalAr = s.totalAr,
                cashGivenAr = null
            )
        }

        fun sampleTestReceipt(shopName: String): ReceiptData = ReceiptData(
            saleId = 0L,
            shopName = shopName,
            createdAt = System.currentTimeMillis(),
            paymentMethod = PaymentMethods.CASH,
            customerName = null,
            items = listOf(
                ReceiptLine(
                    name = "Fitsapana imprimante Bluetooth",
                    unit = "isa",
                    quantity = 1.0,
                    unitPriceAr = 5000L,
                    lineTotalAr = 5000L
                )
            ),
            totalAr = 5000L,
            cashGivenAr = 10000L
        )
    }
}

data class PairedPrinter(
    val name: String,
    val address: String
)

data class PrinterPrefs(
    val savedAddress: String?,
    val savedName: String?,
    val paperWidth: ReceiptPaperWidth
)

sealed class PrintResult {
    data class Success(val message: String) : PrintResult()
    data class Error(val message: String) : PrintResult()
}

object BluetoothReceiptPrinter {
    private const val PREFS_NAME = "tsenakely_printer_prefs"
    private const val KEY_PRINTER_ADDRESS = "printer_address"
    private const val KEY_PRINTER_NAME = "printer_name"
    private const val KEY_PAPER_WIDTH = "paper_width"

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBluetoothEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter?.isEnabled == true
    }

    @SuppressLint("MissingPermission")
    fun getPairedPrinters(context: Context): List<PairedPrinter> {
        if (!hasConnectPermission(context)) return emptyList()
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = manager?.adapter ?: return emptyList()
        return runCatching {
            adapter.bondedDevices
                .orEmpty()
                .map { device ->
                    PairedPrinter(
                        name = device.name?.takeIf { it.isNotBlank() } ?: "Imprimante Bluetooth",
                        address = device.address
                    )
                }
                .sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun loadPrefs(context: Context): PrinterPrefs {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val widthName = prefs.getString(KEY_PAPER_WIDTH, ReceiptPaperWidth.MM_58.name)
        val width = ReceiptPaperWidth.entries.firstOrNull { it.name == widthName } ?: ReceiptPaperWidth.MM_58
        return PrinterPrefs(
            savedAddress = prefs.getString(KEY_PRINTER_ADDRESS, null),
            savedName = prefs.getString(KEY_PRINTER_NAME, null),
            paperWidth = width
        )
    }

    fun savePaperWidth(context: Context, width: ReceiptPaperWidth) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PAPER_WIDTH, width.name)
            .apply()
    }

    fun saveSelectedPrinter(context: Context, printer: PairedPrinter) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PRINTER_ADDRESS, printer.address)
            .putString(KEY_PRINTER_NAME, printer.name)
            .apply()
    }

    fun buildPreviewText(receipt: ReceiptData, width: ReceiptPaperWidth): String {
        val cols = width.cols
        val divider = "-".repeat(cols)
        val sb = StringBuilder()
        sb.appendLine(centerText(toAscii(receipt.shopName).uppercase(), cols))
        sb.appendLine(centerText("ROSIA VAROTRA", cols))
        if (receipt.saleId > 0L) {
            sb.appendLine(centerText("Laharana #${receipt.saleId}", cols))
        }
        sb.appendLine(centerText(toAscii(Formatters.formatDateTime(receipt.createdAt)), cols))
        sb.appendLine(divider)
        sb.appendLine(padLeftRight("Entana", "Sandany", cols))
        sb.appendLine(divider)
        receipt.items.forEach { item ->
            wrapText(toAscii(item.name), cols).forEach { line ->
                sb.appendLine(line)
            }
            val qtyPart = "  ${Formatters.formatQty(item.quantity, item.unit)} x ${Formatters.formatAriary(item.unitPriceAr)}"
            val totalPart = Formatters.formatAriary(item.lineTotalAr)
            sb.appendLine(padLeftRight(toAscii(qtyPart), toAscii(totalPart), cols))
        }
        sb.appendLine(divider)
        sb.appendLine(padLeftRight("FITAMBARANY", toAscii(Formatters.formatAriary(receipt.totalAr)), cols))

        val paymentLabel = if (receipt.paymentMethod == PaymentMethods.CREDIT) {
            "Trosa (${toAscii(receipt.customerName ?: "Mpanjifa")})"
        } else {
            "Vola (Cash)"
        }
        sb.appendLine(padLeftRight("Fandoavana:", paymentLabel, cols))

        val cashGiven = receipt.cashGivenAr
        if (cashGiven != null && cashGiven > 0L && receipt.paymentMethod == PaymentMethods.CASH) {
            sb.appendLine(padLeftRight("Vola nomena:", toAscii(Formatters.formatAriary(cashGiven)), cols))
            if (cashGiven >= receipt.totalAr) {
                sb.appendLine(
                    padLeftRight(
                        "Famerim-bola:",
                        toAscii(Formatters.formatAriary(cashGiven - receipt.totalAr)),
                        cols
                    )
                )
            }
        }
        sb.appendLine(divider)
        sb.appendLine(centerText("Misaotra betsaka!", cols))
        sb.appendLine(centerText("Tongava indray!", cols))
        return sb.toString()
    }

    fun buildEscPosBytes(receipt: ReceiptData, width: ReceiptPaperWidth): ByteArray {
        val cols = width.cols
        val divider = "-".repeat(cols)
        val out = ByteArrayOutputStream()

        fun writeRaw(vararg bytes: Int) {
            bytes.forEach { out.write(it and 0xFF) }
        }

        fun writeLine(text: String = "") {
            out.write(toAscii(text).toByteArray(Charsets.US_ASCII))
            out.write('\n'.code)
        }

        // Initialize + PC437
        writeRaw(0x1B, 0x40)
        writeRaw(0x1B, 0x74, 0x00)

        // Centered bold large header
        writeRaw(0x1B, 0x61, 0x01) // Align center
        writeRaw(0x1B, 0x45, 0x01) // Bold on
        writeRaw(0x1D, 0x21, 0x11) // Double width & height
        writeLine(toAscii(receipt.shopName).uppercase())

        writeRaw(0x1D, 0x21, 0x00) // Normal size
        writeLine("ROSIA VAROTRA")
        writeRaw(0x1B, 0x45, 0x00) // Bold off
        if (receipt.saleId > 0L) {
            writeLine("Laharana #${receipt.saleId}")
        }
        writeLine(Formatters.formatDateTime(receipt.createdAt))

        // Left-aligned body
        writeRaw(0x1B, 0x61, 0x00) // Align left
        writeLine(divider)
        writeRaw(0x1B, 0x45, 0x01)
        writeLine(padLeftRight("Entana", "Sandany", cols))
        writeRaw(0x1B, 0x45, 0x00)
        writeLine(divider)

        receipt.items.forEach { item ->
            wrapText(toAscii(item.name), cols).forEach { line ->
                writeLine(line)
            }
            val qtyPart = "  ${Formatters.formatQty(item.quantity, item.unit)} x ${Formatters.formatAriary(item.unitPriceAr)}"
            val totalPart = Formatters.formatAriary(item.lineTotalAr)
            writeLine(padLeftRight(toAscii(qtyPart), toAscii(totalPart), cols))
        }

        writeLine(divider)
        writeRaw(0x1B, 0x45, 0x01) // Bold on
        writeRaw(0x1D, 0x21, 0x01) // Double height
        writeLine(padLeftRight("FITAMBARANY", Formatters.formatAriary(receipt.totalAr), cols))
        writeRaw(0x1D, 0x21, 0x00) // Normal size
        writeRaw(0x1B, 0x45, 0x00) // Bold off

        val paymentLabel = if (receipt.paymentMethod == PaymentMethods.CREDIT) {
            "Trosa (${toAscii(receipt.customerName ?: "Mpanjifa")})"
        } else {
            "Vola (Cash)"
        }
        writeLine(padLeftRight("Fandoavana:", paymentLabel, cols))

        val cashGiven = receipt.cashGivenAr
        if (cashGiven != null && cashGiven > 0L && receipt.paymentMethod == PaymentMethods.CASH) {
            writeLine(padLeftRight("Vola nomena:", Formatters.formatAriary(cashGiven), cols))
            if (cashGiven >= receipt.totalAr) {
                writeLine(
                    padLeftRight(
                        "Famerim-bola:",
                        Formatters.formatAriary(cashGiven - receipt.totalAr),
                        cols
                    )
                )
            }
        }

        writeLine(divider)
        writeRaw(0x1B, 0x61, 0x01) // Align center
        writeLine("Misaotra betsaka!")
        writeLine("Tongava indray!")
        writeLine("")
        writeLine("")
        writeLine("")

        // Partial paper cut (ignored cleanly by printers without cutter)
        writeRaw(0x1D, 0x56, 0x42, 0x00)
        return out.toByteArray()
    }

    @SuppressLint("MissingPermission")
    suspend fun printReceipt(
        context: Context,
        printerAddress: String,
        receipt: ReceiptData,
        width: ReceiptPaperWidth
    ): PrintResult = withContext(Dispatchers.IO) {
        if (!hasConnectPermission(context)) {
            return@withContext PrintResult.Error("Ilaina ny alalana Bluetooth (Nearby devices).")
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter = manager?.adapter
            ?: return@withContext PrintResult.Error("Tsy manohana Bluetooth ity fitaovana ity.")
        if (!adapter.isEnabled) {
            return@withContext PrintResult.Error("Alefaso aloha ny Bluetooth ao amin'ny telefaona.")
        }

        val device: BluetoothDevice = try {
            adapter.getRemoteDevice(printerAddress)
        } catch (_: IllegalArgumentException) {
            return@withContext PrintResult.Error("Adiresy imprimante Bluetooth tsy mety.")
        }

        val escPosBytes = buildEscPosBytes(receipt, width)
        var socket: BluetoothSocket? = null
        try {
            runCatching { adapter.cancelDiscovery() }
            socket = connectSocketWithFallback(device)
            val stream = socket.outputStream
            // Send in chunks to avoid buffer overflow on compact 58mm thermal printers
            val chunkSize = 512
            var offset = 0
            while (offset < escPosBytes.size) {
                val len = minOf(chunkSize, escPosBytes.size - offset)
                stream.write(escPosBytes, offset, len)
                stream.flush()
                offset += len
                if (offset < escPosBytes.size) delay(35L)
            }
            delay(250L)
            PrintResult.Success("Vita ny fanontana (${width.shortLabel})!")
        } catch (e: IOException) {
            PrintResult.Error("Tsy afaka nifandray tamin'ny imprimante. Hamarino raha mirehitra sy akaiky izy.")
        } catch (e: SecurityException) {
            PrintResult.Error("Tsy manana alalana hifandray amin'ny Bluetooth.")
        } catch (e: Exception) {
            PrintResult.Error("Hadisoana tamin'ny fanontana: ${e.localizedMessage ?: "Tsy fantatra"}")
        } finally {
            runCatching { socket?.close() }
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectSocketWithFallback(device: BluetoothDevice): BluetoothSocket {
        val primary = device.createRfcommSocketToServiceRecord(SPP_UUID)
        return try {
            primary.connect()
            primary
        } catch (firstError: IOException) {
            runCatching { primary.close() }
            try {
                val createMethod = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                val fallback = createMethod.invoke(device, 1) as BluetoothSocket
                fallback.connect()
                fallback
            } catch (_: Exception) {
                throw firstError
            }
        }
    }

    internal fun padLeftRight(left: String, right: String, cols: Int): String {
        val cleanLeft = left
        val cleanRight = right
        if (cleanLeft.length + 1 + cleanRight.length <= cols) {
            val spaces = cols - cleanLeft.length - cleanRight.length
            return cleanLeft + " ".repeat(spaces) + cleanRight
        }
        val maxLeft = (cols - cleanRight.length - 1).coerceAtLeast(1)
        val trimmedLeft = if (cleanLeft.length > maxLeft) cleanLeft.take(maxLeft) else cleanLeft
        val spaces = (cols - trimmedLeft.length - cleanRight.length).coerceAtLeast(1)
        return trimmedLeft + " ".repeat(spaces) + cleanRight
    }

    internal fun centerText(text: String, cols: Int): String {
        if (text.length >= cols) return text.take(cols)
        val leftPad = (cols - text.length) / 2
        return " ".repeat(leftPad) + text
    }

    internal fun wrapText(text: String, cols: Int): List<String> {
        if (text.length <= cols) return listOf(text)
        val lines = mutableListOf<String>()
        var remaining = text.trim()
        while (remaining.length > cols) {
            var split = remaining.lastIndexOf(' ', cols)
            if (split <= 0) split = cols
            lines.add(remaining.substring(0, split).trimEnd())
            remaining = remaining.substring(split).trimStart()
        }
        if (remaining.isNotEmpty()) lines.add(remaining)
        return lines
    }

    internal fun toAscii(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
        val sb = StringBuilder(normalized.length)
        for (ch in normalized) {
            if (Character.getType(ch) == Character.NON_SPACING_MARK.toInt()) continue
            if (ch.code in 32..126) {
                sb.append(ch)
            } else if (ch == '\n' || ch == '\t') {
                sb.append(' ')
            } else {
                sb.append(' ')
            }
        }
        return sb.toString()
    }
}
