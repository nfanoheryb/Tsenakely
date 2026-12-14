package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainNavTab
import com.example.ui.TsenakelyViewModel
import com.example.ui.components.LicenseExpiredGate
import com.example.ui.components.ReceiptDialog
import com.example.ui.screens.EntanaScreen
import com.example.ui.screens.TatitraScreen
import com.example.ui.screens.TrosaScreen
import com.example.ui.screens.VarotraScreen
import com.example.ui.theme.TsenakelyTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      TsenakelyTheme {
        TsenakelyApp()
      }
    }
  }
}

@Composable
fun TsenakelyApp(
  viewModel: TsenakelyViewModel = viewModel(),
) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
  val tatitraSubTab by viewModel.tatitraSubTab.collectAsStateWithLifecycle()
  val tahiryAlertFilterOnly by viewModel.tahiryAlertFilterOnly.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.ensureTrialStarted()
  }

  LaunchedEffect(uiState.snackbarMessage) {
    val msg = uiState.snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearSnackbar()
  }

  val hasActiveAccess = uiState.shopSettings.isAccessActive()

  if (hasActiveAccess && selectedTab != MainNavTab.VAROTRA) {
    BackHandler { viewModel.selectTab(MainNavTab.VAROTRA) }
  }

  uiState.activeReceipt?.let { receipt ->
    ReceiptDialog(
      saleWithItems = receipt,
      shopSettings = uiState.shopSettings,
      isPrinting = uiState.isPrinting,
      onPrintBluetooth = { viewModel.printReceiptViaBluetooth(context, receipt) },
      onDismiss = viewModel::dismissReceipt,
    )
  }

  val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600
  val alertCount = uiState.alertStockCount

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    bottomBar = {
      if (hasActiveAccess && !isWideScreen) {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
          NavigationBarItem(
            selected = selectedTab == MainNavTab.VAROTRA,
            onClick = { viewModel.selectTab(MainNavTab.VAROTRA) },
            icon = {
              Icon(
                imageVector =
                  if (selectedTab == MainNavTab.VAROTRA) Icons.Rounded.PointOfSale
                  else Icons.Outlined.PointOfSale,
                contentDescription = "Varotra",
              )
            },
            label = { Text("Varotra") },
            modifier = Modifier.testTag("nav_varotra"),
          )
          NavigationBarItem(
            selected = selectedTab == MainNavTab.TAHIRY,
            onClick = { viewModel.selectTab(MainNavTab.TAHIRY) },
            icon = {
              BadgedBox(
                badge = {
                  if (alertCount > 0) {
                    Badge { Text(alertCount.toString()) }
                  }
                }
              ) {
                Icon(
                  imageVector =
                    if (selectedTab == MainNavTab.TAHIRY) Icons.Rounded.Inventory2
                    else Icons.Outlined.Inventory2,
                  contentDescription = "Tahiry",
                )
              }
            },
            label = { Text("Tahiry") },
            modifier = Modifier.testTag("nav_tahiry"),
          )
          NavigationBarItem(
            selected = selectedTab == MainNavTab.TROSA,
            onClick = { viewModel.selectTab(MainNavTab.TROSA) },
            icon = {
              Icon(
                imageVector =
                  if (selectedTab == MainNavTab.TROSA) Icons.AutoMirrored.Rounded.MenuBook
                  else Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = "Trosa",
              )
            },
            label = { Text("Trosa") },
            modifier = Modifier.testTag("nav_trosa"),
          )
          NavigationBarItem(
            selected = selectedTab == MainNavTab.TATITRA,
            onClick = { viewModel.selectTab(MainNavTab.TATITRA) },
            icon = {
              Icon(
                imageVector =
                  if (selectedTab == MainNavTab.TATITRA) Icons.Rounded.Assessment
                  else Icons.Outlined.Assessment,
                contentDescription = "Tatitra",
              )
            },
            label = { Text("Tatitra") },
            modifier = Modifier.testTag("nav_tatitra"),
          )
        }
      }
    },
  ) { innerPadding ->
    if (!hasActiveAccess) {
      LicenseExpiredGate(
        shopName = uiState.shopSettings.shopName,
        deviceId = uiState.shopSettings.deviceId,
        onActivateKey = viewModel::saveLicenseKey,
        onExportJson = { uri -> viewModel.exportJsonToUri(context, uri) },
        onImportJson = { uri -> viewModel.importJsonFromUri(context, uri) },
        onShowMessage = viewModel::showMessage,
        modifier = Modifier.padding(innerPadding),
      )
      return@Scaffold
    }

    Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      if (isWideScreen) {
        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
          NavigationRailItem(
            selected = selectedTab == MainNavTab.VAROTRA,
            onClick = { viewModel.selectTab(MainNavTab.VAROTRA) },
            icon = { Icon(Icons.Rounded.PointOfSale, contentDescription = "Varotra") },
            label = { Text("Varotra") },
          )
          NavigationRailItem(
            selected = selectedTab == MainNavTab.TAHIRY,
            onClick = { viewModel.selectTab(MainNavTab.TAHIRY) },
            icon = {
              BadgedBox(
                badge = {
                  if (alertCount > 0) {
                    Badge { Text(alertCount.toString()) }
                  }
                }
              ) {
                Icon(Icons.Rounded.Inventory2, contentDescription = "Tahiry")
              }
            },
            label = { Text("Tahiry") },
          )
          NavigationRailItem(
            selected = selectedTab == MainNavTab.TROSA,
            onClick = { viewModel.selectTab(MainNavTab.TROSA) },
            icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = "Trosa") },
            label = { Text("Trosa") },
          )
          NavigationRailItem(
            selected = selectedTab == MainNavTab.TATITRA,
            onClick = { viewModel.selectTab(MainNavTab.TATITRA) },
            icon = { Icon(Icons.Rounded.Assessment, contentDescription = "Tatitra") },
            label = { Text("Tatitra") },
          )
        }
      }

      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
      ) {
        Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
          when (selectedTab) {
            MainNavTab.VAROTRA ->
              VarotraScreen(
                uiState = uiState,
                onScanCode = viewModel::handleScannedCodeForSale,
                onAddToCart = viewModel::addToCart,
                onDecrementCart = viewModel::decrementCartItem,
                onSetCartQuantity = viewModel::setCartItemQuantity,
                onRemoveCartItem = viewModel::removeCartItem,
                onClearCart = viewModel::clearCart,
                onCompleteSale = viewModel::completeSale,
                onCompleteQuickSale = viewModel::completeQuickSale,
                onCreateAndAddProduct = { name, code, priceAr, costPriceAr, stockQty, unit, threshold, category ->
                  viewModel.saveProduct(
                    id = 0L,
                    name = name,
                    code = code,
                    priceAr = priceAr,
                    costPriceAr = costPriceAr,
                    stockQty = stockQty,
                    unit = unit,
                    lowStockThreshold = threshold,
                    category = category,
                    alsoAddOneToCart = true,
                  )
                },
                onOpenStockAlerts = viewModel::openTahiryAlerts,
                onNavigateToEntana = { viewModel.selectTab(MainNavTab.TAHIRY) },
              )
            MainNavTab.TAHIRY ->
              EntanaScreen(
                uiState = uiState,
                alertFilterOnly = tahiryAlertFilterOnly,
                onClearAlertFilter = viewModel::clearTahiryAlertFilter,
                onSaveProduct = { id, name, code, priceAr, costPriceAr, stockQty, unit, threshold, category ->
                  viewModel.saveProduct(
                    id = id,
                    name = name,
                    code = code,
                    priceAr = priceAr,
                    costPriceAr = costPriceAr,
                    stockQty = stockQty,
                    unit = unit,
                    lowStockThreshold = threshold,
                    category = category,
                  )
                },
                onRestockProduct = viewModel::restockProduct,
                onDeleteProduct = viewModel::deleteProduct,
              )
            MainNavTab.TROSA ->
              TrosaScreen(
                uiState = uiState,
                onSaveCustomer = viewModel::saveCustomer,
                onRecordPayment = viewModel::recordDebtPayment,
                onAddManualDebt = viewModel::addManualDebt,
                onDeleteCustomer = viewModel::deleteCustomer,
              )
            MainNavTab.TATITRA ->
              TatitraScreen(
                uiState = uiState,
                selectedSubTab = tatitraSubTab,
                onSelectSubTab = viewModel::selectTatitraSubTab,
                onOpenReceipt = viewModel::openReceipt,
                onDeleteSale = viewModel::deleteSale,
                onAddExpense = viewModel::addExpense,
                onDeleteExpense = viewModel::deleteExpense,
                onSaveShopProfile = viewModel::saveShopProfile,
                onSelectBluetoothPrinter = viewModel::selectBluetoothPrinter,
                onSaveLicenseKey = viewModel::saveLicenseKey,
                onExportJson = { uri -> viewModel.exportJsonToUri(context, uri) },
                onImportJson = { uri -> viewModel.importJsonFromUri(context, uri) },
                onShowMessage = viewModel::showMessage,
              )
          }
        }
      }
    }
  }
}
