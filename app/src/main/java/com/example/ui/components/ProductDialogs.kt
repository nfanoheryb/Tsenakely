package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ProductEntity
import com.example.ui.theme.MonoFontFamily
import com.example.util.QrCodeGenerator
import com.example.util.TsenakelyFormat

private val DEFAULT_CATEGORIES = listOf("Sakafo", "Zava-pisotro", "Fidiovana", "Hafa")
private val DEFAULT_UNITS = listOf("isa", "kg", "L", "fonosana", "boaty")

@Composable
fun ProductFormDialog(
  initialProduct: ProductEntity? = null,
  prefilledCode: String = "",
  title: String = if (initialProduct == null) "Entana vaovao" else "Hanova entana",
  onSave: (
    name: String,
    code: String,
    priceAr: Long,
    costPriceAr: Long,
    stockQty: Int,
    unit: String,
    lowStockThreshold: Int,
    category: String,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf(initialProduct?.name.orEmpty()) }
  var category by remember { mutableStateOf(initialProduct?.category ?: "Sakafo") }
  var unit by remember { mutableStateOf(initialProduct?.unit ?: "isa") }
  var costText by remember {
    mutableStateOf(
      initialProduct?.costPriceAr?.takeIf { it > 0L }?.toString().orEmpty()
    )
  }
  var priceText by remember { mutableStateOf(initialProduct?.priceAr?.toString().orEmpty()) }
  var stockText by remember { mutableStateOf(initialProduct?.stockQty?.toString() ?: "") }
  var thresholdText by remember {
    mutableStateOf(initialProduct?.lowStockThreshold?.toString() ?: "5")
  }
  var code by remember { mutableStateOf(initialProduct?.code ?: prefilledCode) }
  var showInlineScanner by remember { mutableStateOf(false) }

  if (showInlineScanner) {
    QrScannerDialog(
      title = "Scan kaody entana",
      subtitle = "Atolory eo amin'ny barcode na QR code ny fakantsary.",
      onCodeCaptured = { scanned -> code = scanned },
      onDismiss = { showInlineScanner = false },
    )
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      shape = RoundedCornerShape(26.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(text = title, style = MaterialTheme.typography.headlineSmall)
          IconButton(onClick = onDismiss) {
            Icon(imageVector = Icons.Rounded.Close, contentDescription = "Akatona")
          }
        }

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Anaran'ny entana") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("product_name_input"),
        )

        Text(
          text = "Sokajy",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(DEFAULT_CATEGORIES) { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
          }
        }

        Text(
          text = "Fandrefesana",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(DEFAULT_UNITS) { u ->
            FilterChip(
              selected = unit == u,
              onClick = { unit = u },
              label = { Text(u) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = costText,
            onValueChange = { input -> costText = input.filter { it.isDigit() } },
            label = { Text("Nividianana") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("product_cost_input"),
          )
          OutlinedTextField(
            value = priceText,
            onValueChange = { input -> priceText = input.filter { it.isDigit() } },
            label = { Text("Amidy") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("product_price_input"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = stockText,
            onValueChange = { input -> stockText = input.filter { it.isDigit() } },
            label = { Text("Tahiry ($unit)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("product_stock_input"),
          )
          OutlinedTextField(
            value = thresholdText,
            onValueChange = { input -> thresholdText = input.filter { it.isDigit() } },
            label = { Text("Fampitandremana") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("product_threshold_input"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            label = { Text("Kaody QR / Barcode (tsy voatery)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).testTag("product_code_input"),
          )
          Surface(
            onClick = { showInlineScanner = true },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(50.dp).testTag("scan_product_code_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCodeScanner,
              contentDescription = "Scan kaody",
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        val priceVal = priceText.toLongOrNull() ?: -1L
        val costVal = costText.toLongOrNull() ?: 0L
        val stockVal = stockText.toIntOrNull() ?: 0
        val thresholdVal = (thresholdText.toIntOrNull() ?: 5).coerceAtLeast(1)
        val canSave = name.isNotBlank() && priceVal >= 0L

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("Aoka ihany")
          }
          Button(
            onClick = {
              onSave(name, code, priceVal, costVal, stockVal, unit, thresholdVal, category)
            },
            enabled = canSave,
            modifier = Modifier.weight(1f).height(48.dp).testTag("save_product_button"),
          ) {
            Text("Tehirizo")
          }
        }
      }
    }
  }
}

@Composable
fun ProductQrLabelDialog(
  product: ProductEntity,
  onDismiss: () -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  val bitmap: Bitmap = remember(product.code) { QrCodeGenerator.generateQrBitmap(product.code, 520) }

  Dialog(onDismissRequest = onDismiss) {
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCode2,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(text = "QR Code Entana", style = MaterialTheme.typography.titleLarge)
          }
          IconButton(onClick = onDismiss) {
            Icon(imageVector = Icons.Rounded.Close, contentDescription = "Akatona")
          }
        }

        Text(
          text = product.name,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${TsenakelyFormat.formatAriary(product.priceAr)} / ${product.unit}",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          fontFamily = MonoFontFamily,
        )

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color.White,
          tonalElevation = 2.dp,
        ) {
          Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "QR Code ho an'ny ${product.name}",
            modifier = Modifier.size(220.dp).padding(12.dp),
          )
        }

        Text(
          text = product.code,
          style = MaterialTheme.typography.bodyMedium,
          fontFamily = MonoFontFamily,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedButton(
          onClick = { clipboard.setText(AnnotatedString(product.code)) },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("Adika ny kaody")
        }
      }
    }
  }
}
