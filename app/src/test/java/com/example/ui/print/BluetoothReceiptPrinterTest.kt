package com.example.ui.print

import com.example.data.local.PaymentMethods
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BluetoothReceiptPrinterTest {

    private fun sampleReceipt(): ReceiptData = ReceiptData(
        saleId = 15L,
        shopName = "Tsena Ravaka",
        createdAt = 1_700_000_000_000L,
        paymentMethod = PaymentMethods.CASH,
        customerName = null,
        items = listOf(
            ReceiptLine(
                name = "Vary Makalioka tsara kalitao",
                unit = "kg",
                quantity = 2.5,
                unitPriceAr = 3200L,
                lineTotalAr = 8000L
            ),
            ReceiptLine(
                name = "Menaka Hita",
                unit = "L",
                quantity = 1.0,
                unitPriceAr = 8800L,
                lineTotalAr = 8800L
            )
        ),
        totalAr = 16800L,
        cashGivenAr = 20000L
    )

    @Test
    fun `58mm preview fits 32 columns per line`() {
        val preview = BluetoothReceiptPrinter.buildPreviewText(sampleReceipt(), ReceiptPaperWidth.MM_58)
        val lines = preview.lines().filter { it.isNotEmpty() }
        assertTrue(lines.isNotEmpty())
        assertTrue(lines.all { it.length <= 32 })
        assertTrue(preview.contains("TSENA RAVAKA"))
        assertTrue(preview.contains("FITAMBARANY"))
        assertTrue(preview.contains("Famerim-bola:"))
    }

    @Test
    fun `78mm preview fits 46 columns per line`() {
        val preview = BluetoothReceiptPrinter.buildPreviewText(sampleReceipt(), ReceiptPaperWidth.MM_78)
        val lines = preview.lines().filter { it.isNotEmpty() }
        assertTrue(lines.isNotEmpty())
        assertTrue(lines.all { it.length <= 46 })
        assertTrue(lines.any { it.contains("-") && it.length == 46 })
    }

    @Test
    fun `esc pos bytes start with ESC initialize and end with cut`() {
        val bytes = BluetoothReceiptPrinter.buildEscPosBytes(sampleReceipt(), ReceiptPaperWidth.MM_58)
        assertEquals(0x1B.toByte(), bytes[0])
        assertEquals(0x40.toByte(), bytes[1])
        assertEquals(0x1D.toByte(), bytes[bytes.size - 4])
        assertEquals(0x56.toByte(), bytes[bytes.size - 3])
    }
}
