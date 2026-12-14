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
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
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
import com.example.ui.components.ReceiptDialog
import com.example.ui.screens.EntanaScreen
import com.example.ui.screens.TatitraScreen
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
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.snackbarMessage) {
    val msg = uiState.snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearSnackbar()
  }

  if (selectedTab != MainNavTab.VAROTRA) {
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

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    bottomBar = {
      if (!isWideScreen) {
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
            selected = selectedTab == MainNavTab.ENTANA,
            onClick = { viewModel.selectTab(MainNavTab.ENTANA) },
            icon = {
              Icon(
                imageVector =
                  if (selectedTab == MainNavTab.ENTANA) Icons.Rounded.Inventory2
                  else Icons.Outlined.Inventory2,
                contentDescription = "Entana",
              )
            },
            label = { Text("Entana") },
            modifier = Modifier.testTag("nav_entana"),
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
            selected = selectedTab == MainNavTab.ENTANA,
            onClick = { viewModel.selectTab(MainNavTab.ENTANA) },
            icon = { Icon(Icons.Rounded.Inventory2, contentDescription = "Entana") },
            label = { Text("Entana") },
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
        Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
          when (selectedTab) {
            MainNavTab.VAROTRA ->
              VarotraScreen(
                uiState = uiState,
                onScanCode = viewModel::handleScannedCodeForSale,
                onAddToCart = viewModel::addToCart,
                onDecrementCart = viewModel::decrementCartItem,
                onRemoveCartItem = viewModel::removeCartItem,
                onClearCart = viewModel::clearCart,
                onCompleteSale = viewModel::completeSale,
                onCreateAndAddProduct = { name, code, priceAr, stockQty, category ->
                  viewModel.saveProduct(
                    id = 0L,
                    name = name,
                    code = code,
                    priceAr = priceAr,
                    stockQty = stockQty,
                    category = category,
                    alsoAddOneToCart = true,
                  )
                },
                onNavigateToEntana = { viewModel.selectTab(MainNavTab.ENTANA) },
              )
            MainNavTab.ENTANA ->
              EntanaScreen(
                uiState = uiState,
                onSaveProduct = { id, name, code, priceAr, stockQty, category ->
                  viewModel.saveProduct(
                    id = id,
                    name = name,
                    code = code,
                    priceAr = priceAr,
                    stockQty = stockQty,
                    category = category,
                  )
                },
                onDeleteProduct = viewModel::deleteProduct,
              )
            MainNavTab.TATITRA ->
              TatitraScreen(
                uiState = uiState,
                selectedSubTab = tatitraSubTab,
                onSelectSubTab = viewModel::selectTatitraSubTab,
                onOpenReceipt = viewModel::openReceipt,
                onDeleteSale = viewModel::deleteSale,
                onSaveShopProfile = viewModel::saveShopProfile,
                onSelectBluetoothPrinter = viewModel::selectBluetoothPrinter,
                onSaveLicenseKey = viewModel::saveLicenseKey,
                onShowMessage = viewModel::showMessage,
              )
          }
        }
      }
    }
  }
}
