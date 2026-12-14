package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ShopSettings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WhatsAppGreen
import com.example.util.BluetoothReceiptPrinter
import com.example.util.PairedBluetoothPrinter
import com.example.util.QrCodeGenerator
import com.example.util.TsenakelyFormat

@Composable
fun LisansaTsenaTab(
  shopSettings: ShopSettings,
  onSaveShopProfile: (name: String, phone: String, address: String) -> Unit,
  onSelectBluetoothPrinter: (name: String, address: String) -> Unit,
  onSaveLicenseKey: (String) -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current

  var shopName by remember(shopSettings.shopName) { mutableStateOf(shopSettings.shopName) }
  var shopPhone by remember(shopSettings.shopPhone) { mutableStateOf(shopSettings.shopPhone) }
  var shopAddress by remember(shopSettings.shopAddress) { mutableStateOf(shopSettings.shopAddress) }
  var licenseKey by remember(shopSettings.licenseKey) { mutableStateOf(shopSettings.licenseKey) }

  var showPrinterDialog by remember { mutableStateOf(false) }
  var pairedPrinters by remember { mutableStateOf<List<PairedBluetoothPrinter>>(emptyList()) }

  val btPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
      val granted = result.values.all { it }
      if (granted) {
        pairedPrinters = BluetoothReceiptPrinter.getPairedPrinters(context)
        showPrinterDialog = true
      } else {
        onShowMessage("Mila alalana Bluetooth hahitana ny mpanonta rosia.")
      }
    }

  val apkQrBitmap: Bitmap = remember {
    QrCodeGenerator.generateQrBitmap(TsenakelyFormat.APK_DOWNLOAD_URL, 540)
  }

  if (showPrinterDialog) {
    AlertDialog(
      onDismissRequest = { showPrinterDialog = false },
      title = { Text("Fidio mpanonta Bluetooth") },
      text = {
        if (pairedPrinters.isEmpty()) {
          Text(
            "Tsy nahitana fitaovana Bluetooth mifandray (paired). Ampifandraiso ao amin'ny Paramètres Bluetooth an'ny finday aloha ny mpanonta rosia."
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            pairedPrinters.forEach { device ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier =
                  Modifier.fillMaxWidth().clickable {
                    onSelectBluetoothPrinter(device.name, device.address)
                    showPrinterDialog = false
                  },
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(text = device.name, style = MaterialTheme.typography.titleSmall)
                  Text(
                    text = device.address,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showPrinterDialog = false }) { Text("Akatona") }
      },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Shop Name & Phone (appears on Bluetooth Receipt)
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Storefront,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text(text = "Mombamomba ny Tsena", style = MaterialTheme.typography.titleLarge)
              Text(
                text = "Miseho eo amin'ny lohany rosia Bluetooth",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          OutlinedTextField(
            value = shopName,
            onValueChange = { shopName = it },
            label = { Text("Anaran'ny tsena") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("shop_name_input"),
          )

          OutlinedTextField(
            value = shopPhone,
            onValueChange = { shopPhone = it },
            label = { Text("Laharana findain'ny tsena") },
            placeholder = { Text("Ohatra: 034 12 345 67") },
            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("shop_phone_input"),
          )

          OutlinedTextField(
            value = shopAddress,
            onValueChange = { shopAddress = it },
            label = { Text("Toerana / Adiresy (tsy voatery)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("shop_address_input"),
          )

          Button(
            onClick = { onSaveShopProfile(shopName, shopPhone, shopAddress) },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_shop_profile_button"),
          ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tehirizo ny mombamomba ny tsena")
          }
        }
      }
    }

    // 2. Bluetooth Printer Selection
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Bluetooth,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(text = "Mpanonta Rosia Bluetooth", style = MaterialTheme.typography.titleLarge)
          }

          Text(
            text =
              if (shopSettings.printerAddress.isNotBlank()) {
                "Mpanonta ankehitriny: ${shopSettings.printerName} (${shopSettings.printerAddress})"
              } else {
                "Tsy mbola misy mpanonta Bluetooth voafidy."
              },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          OutlinedButton(
            onClick = {
              if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                  !BluetoothReceiptPrinter.hasBluetoothConnectPermission(context)
              ) {
                btPermissionLauncher.launch(
                  arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                  )
                )
              } else {
                pairedPrinters = BluetoothReceiptPrinter.getPairedPrinters(context)
                showPrinterDialog = true
              }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("select_bt_printer_button"),
          ) {
            Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Fidio ny mpanonta Bluetooth")
          }
        }
      }
    }

    // 3. Lisansa
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(text = "Lisansa Tsenakely", style = MaterialTheme.typography.titleLarge)
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Text(
                text = if (shopSettings.isProLicense) "PRO" else "MAIMAIMPOANA",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          OutlinedTextField(
            value = licenseKey,
            onValueChange = { licenseKey = it },
            label = { Text("Kaody lisansa (tsy voatery)") },
            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("license_key_input"),
          )

          OutlinedButton(
            onClick = { onSaveLicenseKey(licenseKey) },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_license_button"),
          ) {
            Text("Ampiharo ny kaody lisansa")
          }
        }
      }
    }

    // 4. Developer Contact: WhatsApp +261331602733
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Chat,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Column {
              Text(
                text = "Fifandraisana amin'ny Mpamorona",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = "WhatsApp ${TsenakelyFormat.DEVELOPER_WHATSAPP_NUMBER}",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }

          Text(
            text = "Raha mila fanampiana, fanavaozana, na kaody lisansa dia mifandraisa mivantana amin'ny mpamorona.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = {
                val intent =
                  Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(TsenakelyFormat.DEVELOPER_WHATSAPP_URL),
                  )
                try {
                  context.startActivity(intent)
                } catch (_: Exception) {
                  clipboard.setText(AnnotatedString(TsenakelyFormat.DEVELOPER_WHATSAPP_NUMBER))
                  onShowMessage("Tsy misy WhatsApp; nadika ny laharana ${TsenakelyFormat.DEVELOPER_WHATSAPP_NUMBER}")
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
              modifier = Modifier.weight(1f).height(48.dp).testTag("open_whatsapp_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Chat,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("WhatsApp", color = Color.White)
            }

            OutlinedButton(
              onClick = {
                clipboard.setText(AnnotatedString(TsenakelyFormat.DEVELOPER_WHATSAPP_NUMBER))
                onShowMessage("Nadika ny laharana: ${TsenakelyFormat.DEVELOPER_WHATSAPP_NUMBER}")
              },
              modifier = Modifier.weight(1f).height(48.dp).testTag("copy_whatsapp_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Adika")
            }
          }
        }
      }
    }

    // 5. QR Code for Tsenakely APK Download
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCode2,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text(text = "Zarao ny Tsenakely APK", style = MaterialTheme.typography.titleLarge)
              Text(
                text = "Asivo olona haka ny app amin'ity QR Code ity",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer),
          ) {
            Image(
              bitmap = apkQrBitmap.asImageBitmap(),
              contentDescription = "QR Code fampidinana Tsenakely APK",
              modifier = Modifier.size(210.dp).padding(12.dp).testTag("apk_qr_image"),
            )
          }

          Text(
            text = TsenakelyFormat.APK_DOWNLOAD_URL,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = MonoFontFamily,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = {
                clipboard.setText(AnnotatedString(TsenakelyFormat.APK_DOWNLOAD_URL))
                onShowMessage("Nadika ny rohy Tsenakely APK")
              },
              modifier = Modifier.weight(1f).height(48.dp).testTag("copy_apk_link_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Adika rohy")
            }

            Button(
              onClick = {
                val shareIntent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Tsenakely APK")
                    putExtra(
                      Intent.EXTRA_TEXT,
                      "Alaivo eto ny Tsenakely APK: ${TsenakelyFormat.APK_DOWNLOAD_URL}",
                    )
                  }
                context.startActivity(Intent.createChooser(shareIntent, "Zarao ny rohy Tsenakely"))
              },
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
              modifier = Modifier.weight(1f).height(48.dp).testTag("share_apk_link_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Zaraina")
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}
