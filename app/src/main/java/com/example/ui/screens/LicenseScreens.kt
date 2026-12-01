package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.licensing.ActivationResult
import com.example.data.licensing.LicenseStatus
import com.example.data.licensing.LicenseUiState
import com.example.ui.model.Formatters
import kotlinx.coroutines.launch

@Composable
fun LicenseGateScreen(
    licenseState: LicenseUiState,
    onActivateCode: (String) -> ActivationResult,
    onExportBackupUri: (Uri) -> Unit,
    onRefreshClock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var codeInput by remember { mutableStateOf("") }
    var feedbackError by remember { mutableStateOf<String?>(null) }
    var showQrScanner by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackupUri(uri)
            scope.launch {
                snackbarHostState.showSnackbar("Voatahiry ny kopian'ny angona!")
            }
        }
    }

    val isClockTampered = licenseState.status == LicenseStatus.CLOCK_TAMPERED

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero header card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_shop_hero),
                        contentDescription = stringResource(R.string.desc_shop_hero),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x881F1A17), Color(0xEC1F1A17))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isClockTampered) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isClockTampered) Icons.Rounded.WarningAmber else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (isClockTampered) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isClockTampered) "Diso ny daty/ora" else licenseState.planLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isClockTampered) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    }
                                )
                            }
                        }

                        Column {
                            Text(
                                text = licenseState.shopName,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isClockTampered) {
                                    "Naverina tany aoriana ny daty/ora. Ahitsio ao amin'ny telefaona aloha."
                                } else {
                                    "Ampidiro ny kaody fidirana (1 volana na maharitra) mba hanohizana."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }

                if (isClockTampered) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Hamarino ny daty sy ora",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Rehefa tafaverina amin'ny daty marina ny telefaona dia tsindrio ny bokotra eto ambany.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Button(
                                onClick = onRefreshClock,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("refresh_clock_button")
                            ) {
                                Text("Hamarino indray ny ora")
                            }
                        }
                    }
                }

                // Device ID Card
                DeviceIdCard(
                    deviceId = licenseState.deviceId,
                    shopName = licenseState.shopName,
                    onCopied = {
                        scope.launch {
                            snackbarHostState.showSnackbar("Nadika ny ID: ${licenseState.deviceId}")
                        }
                    }
                )

                // Activation Entry Card
                if (!isClockTampered) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Kaody fidirana",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Alefaso any amin'ny mpamorona ny ID fitaovana etsy ambony, avy eo apetaho na scan-eo ny kaody voaray.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = {
                                    codeInput = it
                                    feedbackError = null
                                },
                                label = { Text("Kaody (ohatra: TSK1-...)") },
                                singleLine = false,
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("license_code_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val pasted = readClipboardText(context)
                                        if (!pasted.isNullOrBlank()) {
                                            codeInput = pasted.trim()
                                            feedbackError = null
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Tsy misy soratra nadika tao amin'ny clipboard.")
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("paste_license_code_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentPaste,
                                        contentDescription = stringResource(R.string.desc_paste_code),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Apetaka")
                                }
                                FilledTonalButton(
                                    onClick = { showQrScanner = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("scan_license_qr_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCodeScanner,
                                        contentDescription = stringResource(R.string.desc_scan_qr),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Scan QR")
                                }
                            }

                            if (!feedbackError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = feedbackError ?: "",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    val res = onActivateCode(codeInput)
                                    if (res.success) {
                                        codeInput = ""
                                        feedbackError = null
                                    } else {
                                        feedbackError = res.message
                                    }
                                },
                                enabled = codeInput.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("activate_license_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Hamoha ny Tsenakely")
                            }
                        }
                    }
                }

                // Data Safety + Always-accessible Backup Export
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Voatahiry tsara ny angonao",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Tsy voafafa ny tahiry, varotra ary trosa. Azonao tehirizina ho kopia (Backup) koa izany amin'ny fotoana rehetra.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { exportLauncher.launch(Formatters.suggestedBackupFileName()) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("gate_export_backup_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Hitahiry kopia (Backup JSON)")
                        }
                    }
                }
            }
        }
    }

    if (showQrScanner) {
        QrScannerDialog(
            title = "Scan Kaody Fidirana",
            subtitle = "Tariho manoloana ny QR kaody fidirana ny fakantsary.",
            lastScannedFeedback = feedbackError,
            onScanned = { scanned ->
                val res = onActivateCode(scanned)
                if (res.success) {
                    showQrScanner = false
                    codeInput = ""
                    feedbackError = null
                } else {
                    codeInput = scanned
                    feedbackError = res.message
                }
            },
            onDismiss = { showQrScanner = false }
        )
    }
}

@Composable
fun LicenseSettingsDialog(
    licenseState: LicenseUiState,
    onUpdateShopName: (String) -> Unit,
    onActivateCode: (String) -> ActivationResult,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var shopNameInput by remember(licenseState.shopName) { mutableStateOf(licenseState.shopName) }
    var codeInput by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackSuccess by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Lisansa & Tsena")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status summary badge
                val statusContainerColor = when (licenseState.status) {
                    LicenseStatus.PERMANENT_ACTIVE -> MaterialTheme.colorScheme.secondaryContainer
                    LicenseStatus.PAID_ACTIVE -> MaterialTheme.colorScheme.primaryContainer
                    LicenseStatus.TRIAL_ACTIVE -> MaterialTheme.colorScheme.tertiaryContainer
                    LicenseStatus.EXPIRED, LicenseStatus.CLOCK_TAMPERED -> MaterialTheme.colorScheme.errorContainer
                }
                val statusContentColor = when (licenseState.status) {
                    LicenseStatus.PERMANENT_ACTIVE -> MaterialTheme.colorScheme.onSecondaryContainer
                    LicenseStatus.PAID_ACTIVE -> MaterialTheme.colorScheme.onPrimaryContainer
                    LicenseStatus.TRIAL_ACTIVE -> MaterialTheme.colorScheme.onTertiaryContainer
                    LicenseStatus.EXPIRED, LicenseStatus.CLOCK_TAMPERED -> MaterialTheme.colorScheme.onErrorContainer
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = statusContainerColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = statusContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sata: ${licenseState.planLabel}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusContentColor
                            )
                        }
                        val detailLine = when (licenseState.status) {
                            LicenseStatus.PERMANENT_ACTIVE -> "Lisansa feno tsy manam-pahataperana."
                            LicenseStatus.PAID_ACTIVE, LicenseStatus.TRIAL_ACTIVE ->
                                "${licenseState.daysRemaining} andro sisa (hatramin'ny ${Formatters.formatDate(licenseState.expiresAtMs)})"
                            LicenseStatus.EXPIRED -> "Tapitra ny fotoana."
                            LicenseStatus.CLOCK_TAMPERED -> "Ahitsio ny ora sy datin'ny telefaona."
                        }
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusContentColor
                        )
                    }
                }

                // Editable Shop Name
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Anaran'ny tsena",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = shopNameInput,
                            onValueChange = { shopNameInput = it },
                            placeholder = { Text("Tsenakely") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = null
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shop_name_input")
                        )
                        FilledTonalButton(
                            onClick = {
                                onUpdateShopName(shopNameInput)
                                onNotify("Voatahiry ny anaran'ny tsena")
                            },
                            enabled = shopNameInput.trim() != licenseState.shopName && shopNameInput.isNotBlank(),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("save_shop_name_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Ovay")
                        }
                    }
                }

                HorizontalDivider()

                // Device ID Card
                DeviceIdCard(
                    deviceId = licenseState.deviceId,
                    shopName = licenseState.shopName,
                    onCopied = { onNotify("Nadika ny ID: ${licenseState.deviceId}") }
                )

                // Enter new code / upgrade (even while active)
                if (licenseState.status != LicenseStatus.PERMANENT_ACTIVE) {
                    HorizontalDivider()
                    Text(
                        text = "Hampiditra kaody (1 volana / maharitra)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = {
                            codeInput = it
                            feedbackMessage = null
                        },
                        label = { Text("Kaody TSK1-...") },
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_license_code_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val pasted = readClipboardText(context)
                                if (!pasted.isNullOrBlank()) {
                                    codeInput = pasted.trim()
                                    feedbackMessage = null
                                } else {
                                    onNotify("Tsy misy soratra ao amin'ny clipboard.")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.desc_paste_code),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Apetaka")
                        }
                        FilledTonalIconButton(
                            onClick = { showQrScanner = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = stringResource(R.string.desc_scan_qr)
                            )
                        }
                        Button(
                            onClick = {
                                val res = onActivateCode(codeInput)
                                feedbackSuccess = res.success
                                feedbackMessage = res.message
                                if (res.success) {
                                    codeInput = ""
                                }
                            },
                            enabled = codeInput.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dialog_activate_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Alefa")
                        }
                    }

                    if (!feedbackMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (feedbackSuccess) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = feedbackMessage ?: "",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (feedbackSuccess) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                },
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Hikatona")
            }
        }
    )

    if (showQrScanner) {
        QrScannerDialog(
            title = "Scan Kaody Lisansa",
            subtitle = "Tariho manoloana ny QR kaody fidirana ny fakantsary.",
            lastScannedFeedback = feedbackMessage,
            onScanned = { scanned ->
                val res = onActivateCode(scanned)
                feedbackSuccess = res.success
                feedbackMessage = res.message
                if (res.success) {
                    codeInput = ""
                    showQrScanner = false
                } else {
                    codeInput = scanned
                }
            },
            onDismiss = { showQrScanner = false }
        )
    }
}

@Composable
private fun DeviceIdCard(
    deviceId: String,
    shopName: String,
    onCopied: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ID Fitaovana",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = deviceId,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("device_id_text")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = {
                        copyTextToClipboard(context, "Tsenakely ID", deviceId)
                        onCopied()
                    },
                    modifier = Modifier.testTag("copy_device_id_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.desc_copy_id),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = {
                        val msg = "Salama, ity ny ID fitaovana Tsenakely ($shopName): $deviceId"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, msg)
                        }
                        context.startActivity(Intent.createChooser(intent, "Handefa ID"))
                    },
                    modifier = Modifier.testTag("share_device_id_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.desc_share_id),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

private fun copyTextToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun readClipboardText(context: Context): String? {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = cm.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}
