package com.example.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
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

@Composable
fun ProductFormDialog(
  initialProduct: ProductEntity? = null,
  prefilledCode: String = "",
  title: String = if (initialProduct == null) "Hampiditra Entana" else "Hanova Entana",
  onSave: (name: String, code: String, priceAr: Long, stockQty: Int, category: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf(initialProduct?.name.orEmpty()) }
  var code by remember {
    mutableStateOf(
      initialProduct?.code ?: prefilledCode.ifBlank { "" }
    )
  }
  var priceText by remember {
    mutableStateOf(initialProduct?.priceAr?.toString().orEmpty())
  }
  var stockText by remember {
    mutableStateOf(initialProduct?.stockQty?.toString() ?: "10")
  }
  var category by remember {
    mutableStateOf(initialProduct?.category ?: "Sakafo")
  }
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
      shape = RoundedCornerShape(24.dp),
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
          Text(text = title, style = MaterialTheme.typography.titleLarge)
          IconButton(onClick = onDismiss) {
            Icon(imageVector = Icons.Rounded.Close, contentDescription = "Akatona")
          }
        }

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Anaran'ny entana *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("product_name_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            label = { Text("Kaody QR / Barcode") },
            placeholder = { Text("Avela banga raha hamorona ho azy") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("product_code_input"),
          )
          IconButton(
            onClick = { showInlineScanner = true },
            modifier = Modifier.size(48.dp).testTag("scan_product_code_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCodeScanner,
              contentDescription = "Scan kaody",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = priceText,
            onValueChange = { input -> priceText = input.filter { it.isDigit() } },
            label = { Text("Vidiny (Ar) *") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("product_price_input"),
          )
          OutlinedTextField(
            value = stockText,
            onValueChange = { input -> stockText = input.filter { it.isDigit() } },
            label = { Text("Tahiry (Isa)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("product_stock_input"),
          )
        }

        OutlinedTextField(
          value = category,
          onValueChange = { category = it },
          label = { Text("Sokajy") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("product_category_input"),
        )

        val priceVal = priceText.toLongOrNull() ?: -1L
        val stockVal = stockText.toIntOrNull() ?: 0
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
            onClick = { onSave(name, code, priceVal, stockVal, category) },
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
          text = TsenakelyFormat.formatAriary(product.priceAr),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          fontFamily = MonoFontFamily,
        )

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = androidx.compose.ui.graphics.Color.White,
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
