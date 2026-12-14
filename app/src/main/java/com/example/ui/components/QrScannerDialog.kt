package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.ScanSuccessGreen
import com.example.util.BeepFeedbackHelper
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay

/**
 * Single-item QR/Barcode scanner dialog:
 * - Captures at most ONE code per scan session using an AtomicBoolean lock.
 * - Plays confirmation beep via ToneGenerator.
 * - Flashes bright green with confirmation state, pauses briefly (~550ms), and closes automatically.
 */
@Composable
fun QrScannerDialog(
  title: String = "Scan QR (1 isaky ny entana)",
  subtitle: String = "Atolory eo amin'ny QR ny fakantsary. Mikatona ho azy rehefa voaray.",
  resolveProductName: ((String) -> String?)? = null,
  onCodeCaptured: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCameraPermission = granted
    }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  val scanLock = remember { AtomicBoolean(false) }
  var capturedCode by remember { mutableStateOf<String?>(null) }
  var manualCode by remember { mutableStateOf("") }

  fun triggerSingleCapture(rawCode: String) {
    val clean = rawCode.trim()
    if (clean.isBlank()) return
    if (scanLock.compareAndSet(false, true)) {
      BeepFeedbackHelper.playScanBeep()
      capturedCode = clean
    }
  }

  LaunchedEffect(capturedCode) {
    val code = capturedCode ?: return@LaunchedEffect
    delay(550)
    onCodeCaptured(code)
    onDismiss()
  }

  val frameBorderColor by
    animateColorAsState(
      targetValue = if (capturedCode != null) ScanSuccessGreen else MaterialTheme.colorScheme.primary,
      animationSpec = tween(180),
      label = "scanner_frame_color",
    )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCodeScanner,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = title,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_scanner_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Akatona",
            )
          }
        }

        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
          modifier = Modifier.fillMaxWidth().aspectRatio(1.15f),
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(4.dp, frameBorderColor),
          color = Color(0xFF0A1B13),
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            if (hasCameraPermission) {
              CameraQrPreview(
                onBarcodeDetected = { raw -> triggerSingleCapture(raw) },
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
              )
            } else {
              Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = "Mila alalana fakantsary (Camera) hanaovana scan QR.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White,
                  textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                  onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                  modifier = Modifier.testTag("grant_camera_button"),
                ) {
                  Text("Omeo alalana fakantsary")
                }
              }
            }

            if (capturedCode != null) {
              val matchedLabel = resolveProductName?.invoke(capturedCode!!) ?: capturedCode!!
              Box(
                modifier = Modifier.fillMaxSize().background(ScanSuccessGreen.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center,
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.padding(16.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Voaray",
                    tint = Color.White,
                    modifier = Modifier.size(64.dp),
                  )
                  Text(
                    text = "Voaray (+1 entana)",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = matchedLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.95f),
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          }
        }

        // Manual fallback for damaged QR codes or emulator testing
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = manualCode,
            onValueChange = { manualCode = it },
            label = { Text("Na soraty ny kaody QR") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { triggerSingleCapture(manualCode) }),
            modifier = Modifier.weight(1f).testTag("manual_qr_input"),
          )
          Button(
            onClick = { triggerSingleCapture(manualCode) },
            enabled = manualCode.isNotBlank() && capturedCode == null,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.height(56.dp).testTag("manual_qr_submit"),
          ) {
            Text("Ampidiro")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraQrPreview(
  onBarcodeDetected: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
  val barcodeScanner = remember { BarcodeScanning.getClient() }
  var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

  DisposableEffect(Unit) {
    onDispose {
      try {
        cameraProvider?.unbindAll()
      } catch (_: Throwable) {
      }
      barcodeScanner.close()
      analysisExecutor.shutdown()
    }
  }

  AndroidView(
    modifier = modifier,
    factory = { ctx ->
      val previewView =
        PreviewView(ctx).apply {
          layoutParams =
            ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            )
          scaleType = PreviewView.ScaleType.FILL_CENTER
        }

      val providerFuture = ProcessCameraProvider.getInstance(ctx)
      providerFuture.addListener(
        {
          try {
            val provider = providerFuture.get()
            cameraProvider = provider
            val preview =
              Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
              }
            val analysis =
              ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { imageAnalysis ->
                  imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    val mediaImage = imageProxy.image
                    if (mediaImage != null) {
                      val inputImage =
                        InputImage.fromMediaImage(
                          mediaImage,
                          imageProxy.imageInfo.rotationDegrees,
                        )
                      barcodeScanner
                        .process(inputImage)
                        .addOnSuccessListener { barcodes ->
                          val firstCode =
                            barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                          if (!firstCode.isNullOrBlank()) {
                            onBarcodeDetected(firstCode)
                          }
                        }
                        .addOnCompleteListener { imageProxy.close() }
                    } else {
                      imageProxy.close()
                    }
                  }
                }

            provider.unbindAll()
            provider.bindToLifecycle(
              lifecycleOwner,
              CameraSelector.DEFAULT_BACK_CAMERA,
              preview,
              analysis,
            )
          } catch (_: Throwable) {
            // Gracefully ignore if emulator/device has no back camera
          }
        },
        ContextCompat.getMainExecutor(ctx),
      )
      previewView
    },
  )
}
