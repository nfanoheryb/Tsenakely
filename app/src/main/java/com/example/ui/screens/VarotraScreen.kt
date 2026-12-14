package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.CustomerEntity
import com.example.data.ProductEntity
import com.example.ui.TsenakelyUiState
import com.example.ui.components.ProductFormDialog
import com.example.ui.components.QrScannerDialog
import com.example.ui.theme.LowStockAmber
import com.example.ui.theme.MonoFontFamily
import com.example.util.TsenakelyFormat

@Composable
fun VarotraScreen(
  uiState: TsenakelyUiState,
  onScanCode: (String) -> ProductEntity?,
  onAddToCart: (ProductEntity) -> Unit,
  onDecrementCart: (Long) -> Unit,
  onSetCartQuantity: (Long, Int) -> Unit,
  onRemoveCartItem: (Long) -> Unit,
  onClearCart: () -> Unit,
  onCompleteSale: (paidAr: Long, paymentMethod: String, customer: CustomerEntity?) -> Unit,
  onCompleteQuickSale: (description: String, amountAr: Long, paidAr: Long) -> Unit,
  onCreateAndAddProduct: (
    name: String,
    code: String,
    priceAr: Long,
    costPriceAr: Long,
    stockQty: Int,
    unit: String,
    lowStockThreshold: Int,
    category: String,
  ) -> Unit,
  onOpenStockAlerts: () -> Unit,
  onNavigateToEntana: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("Rehetra") }
  var showScanner by remember { mutableStateOf(false) }
  var unknownScannedCode by remember { mutableStateOf<String?>(null) }
  var showCheckoutSheet by remember { mutableStateOf(false) }
  var showQuickSaleDialog by remember { mutableStateOf(false) }

  val categories =
    remember(uiState.products) {
      val existing = uiState.products.map { it.category }.distinct().sorted()
      (listOf("Rehetra", "Sakafo", "Zava-pisotro", "Fidiovana") + existing).distinct()
    }

  val filteredProducts =
    remember(uiState.products, searchQuery, selectedCategory) {
      uiState.products.filter { p ->
        val matchesCategory = selectedCategory == "Rehetra" || p.category == selectedCategory
        val matchesQuery =
          searchQuery.isBlank() ||
            p.name.contains(searchQuery, ignoreCase = true) ||
            p.code.contains(searchQuery, ignoreCase = true)
        matchesCategory && matchesQuery
      }
    }

  if (showScanner) {
    QrScannerDialog(
      title = "Varotra — Scan QR",
      subtitle = "Entana 1 ihany isaky ny scan. Misy feo fanamafisana ary mikatona ho azy.",
      resolveProductName = { scannedCode ->
        uiState.products.firstOrNull { it.code.equals(scannedCode.trim(), ignoreCase = true) }?.name
      },
      onCodeCaptured = { scannedCode ->
        val matched = onScanCode(scannedCode)
        if (matched == null) {
          unknownScannedCode = scannedCode
        }
      },
      onDismiss = { showScanner = false },
    )
  }

  if (unknownScannedCode != null) {
    ProductFormDialog(
      prefilledCode = unknownScannedCode!!,
      title = "Tsy mbola ao ny kaody (${unknownScannedCode})",
      onSave = { name, code, priceAr, costPriceAr, stockQty, unit, threshold, category ->
        onCreateAndAddProduct(name, code, priceAr, costPriceAr, stockQty, unit, threshold, category)
        unknownScannedCode = null
      },
      onDismiss = { unknownScannedCode = null },
    )
  }

  if (showQuickSaleDialog) {
    QuickSaleDialog(
      onConfirm = { desc, amountAr, paidAr ->
        onCompleteQuickSale(desc, amountAr, paidAr)
        showQuickSaleDialog = false
      },
      onDismiss = { showQuickSaleDialog = false },
    )
  }

  if (showCheckoutSheet && uiState.cartItems.isNotEmpty()) {
    CheckoutBottomSheet(
      uiState = uiState,
      onAdd = onAddToCart,
      onDecrement = onDecrementCart,
      onSetQuantity = onSetCartQuantity,
      onRemove = onRemoveCartItem,
      onClear = {
        onClearCart()
        showCheckoutSheet = false
      },
      onConfirmSale = { paidAr, method, customer ->
        onCompleteSale(paidAr, method, customer)
        showCheckoutSheet = false
      },
      onDismiss = { showCheckoutSheet = false },
    )
  }

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Spacer(modifier = Modifier.height(6.dp))

      // Top Header matching screenshot: "Tsenakely Caisse" + "Anio: ..." + "Varotra tsotra" button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          val shopTitle =
            uiState.shopSettings.shopName.takeIf { it.isNotBlank() && it != "Tsenakely" }
              ?.let { "$it Caisse" } ?: "Tsenakely Caisse"
          Text(
            text = shopTitle,
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              "Anio: ${TsenakelyFormat.formatAriary(uiState.todayRevenueAr)} (${uiState.todaySalesCount} varotra)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
          )
        }

        Surface(
          onClick = { showQuickSaleDialog = true },
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.testTag("quick_sale_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Bolt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Varotra tsotra",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      // Low/out-of-stock alert banner matching screenshot
      if (uiState.alertStockCount > 0) {
        Surface(
          onClick = onOpenStockAlerts,
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth().testTag("stock_alert_banner"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistAddCheck,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text =
                  "Lisitry ny lany: ${uiState.outOfStockCount} lany, ${uiState.lowStockCount} kely sisa",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = "Sokafy",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onErrorContainer,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Search input + circular QR scan button matching screenshot
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Hitady entana amidy...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.weight(1f).testTag("varotra_search_input"),
        )

        Surface(
          onClick = { showScanner = true },
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          shadowElevation = 2.dp,
          modifier = Modifier.size(52.dp).testTag("scan_qr_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.QrCodeScanner,
              contentDescription = "Scan QR",
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(26.dp),
            )
          }
        }
      }

      // Category chips
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(categories) { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = cat },
            label = { Text(cat) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
          )
        }
      }

      // 2-Column Product Grid matching screenshot
      if (filteredProducts.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(
            imageVector = Icons.Rounded.Inventory2,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            modifier = Modifier.size(64.dp),
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text =
              if (uiState.products.isEmpty()) "Tsy mbola misy entana ao amin'ny tahiry"
              else "Tsy misy entana mifanaraka amin'ny fikarohana",
            style = MaterialTheme.typography.titleMedium,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Midira ao amin'ny Tahiry na ampiasao ny Scan QR sy JSON backup.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (uiState.products.isEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(
              onClick = onNavigateToEntana,
              modifier = Modifier.height(48.dp).testTag("go_to_entana_button"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Hampiditra entana")
            }
          }
        }
      } else {
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 156.dp),
          modifier = Modifier.fillMaxSize(),
          contentPadding =
            PaddingValues(bottom = if (uiState.cartItems.isNotEmpty()) 96.dp else 20.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(filteredProducts, key = { it.id }) { product ->
            val inCartQty = uiState.cartItems.find { it.product.id == product.id }?.quantity ?: 0
            VarotraGridProductCard(
              product = product,
              inCartQty = inCartQty,
              onAdd = { onAddToCart(product) },
            )
          }
        }
      }
    }

    // Floating Cart Checkout Bar
    AnimatedVisibility(
      visible = uiState.cartItems.isNotEmpty(),
      modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
    ) {
      Surface(
        onClick = { showCheckoutSheet = true },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth().testTag("open_cart_bar"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = Color.White.copy(alpha = 0.22f),
              modifier = Modifier.size(40.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.ShoppingBag,
                  contentDescription = null,
                  tint = Color.White,
                )
              }
            }
            Column {
              Text(
                text = "${uiState.cartCount} entana ao anaty harona",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
              )
              Text(
                text = "Tsindrio raha handoa na hanao trosa",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f),
              )
            }
          }
          Text(
            text = TsenakelyFormat.formatAriary(uiState.cartTotalAr),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
        }
      }
    }
  }
}

@Composable
private fun VarotraGridProductCard(
  product: ProductEntity,
  inCartQty: Int,
  onAdd: () -> Unit,
) {
  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onAdd)
        .testTag("varotra_product_${product.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = if (inCartQty > 0) 2.dp else 1.dp,
        color =
          if (inCartQty > 0) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outlineVariant,
      ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Category,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(12.dp),
            )
            Text(
              text = product.category,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }
        }

        val stockBg =
          when {
            product.isOutOfStock -> MaterialTheme.colorScheme.errorContainer
            product.isLowStock -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.primaryContainer
          }
        val stockFg =
          when {
            product.isOutOfStock -> MaterialTheme.colorScheme.onErrorContainer
            product.isLowStock -> LowStockAmber
            else -> MaterialTheme.colorScheme.onPrimaryContainer
          }

        Surface(shape = RoundedCornerShape(8.dp), color = stockBg) {
          Text(
            text = "${product.stockQty} ${product.unit}",
            style = MaterialTheme.typography.labelSmall,
            color = stockFg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = product.name,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (inCartQty > 0) {
          Spacer(modifier = Modifier.width(6.dp))
          Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
            Text(
              text = "$inCartQty",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
        }
      }

      Column {
        Text(
          text = TsenakelyFormat.formatAriary(product.priceAr),
          style = MaterialTheme.typography.titleMedium,
          fontFamily = MonoFontFamily,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "/ ${product.unit}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun QuickSaleDialog(
  onConfirm: (description: String, amountAr: Long, paidAr: Long) -> Unit,
  onDismiss: () -> Unit,
) {
  var description by remember { mutableStateOf("") }
  var amountText by remember { mutableStateOf("") }
  var paidText by remember { mutableStateOf("") }

  val amountAr = amountText.toLongOrNull() ?: 0L
  val paidAr = paidText.toLongOrNull() ?: amountAr

  Dialog(onDismissRequest = onDismiss) {
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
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
            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Varotra tsotra", style = MaterialTheme.typography.titleLarge)
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Akatona")
          }
        }

        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Antony / Entana") },
          placeholder = { Text("Ohatra: Entana madinika") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = amountText,
          onValueChange = { input -> amountText = input.filter { it.isDigit() } },
          label = { Text("Totaliny (Ar) *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = paidText,
          onValueChange = { input -> paidText = input.filter { it.isDigit() } },
          label = { Text("Vola omena (tsy voatery)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Button(
          onClick = { onConfirm(description, amountAr, paidAr) },
          enabled = amountAr > 0L,
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("Vita ny varotra")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutBottomSheet(
  uiState: TsenakelyUiState,
  onAdd: (ProductEntity) -> Unit,
  onDecrement: (Long) -> Unit,
  onSetQuantity: (Long, Int) -> Unit,
  onRemove: (Long) -> Unit,
  onClear: () -> Unit,
  onConfirmSale: (paidAr: Long, paymentMethod: String, customer: CustomerEntity?) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val focusManager = LocalFocusManager.current
  var paymentMethod by remember { mutableStateOf("CASH") }
  var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
  var paidText by remember(uiState.cartTotalAr, paymentMethod) {
    mutableStateOf(if (paymentMethod == "TROSA") "0" else uiState.cartTotalAr.toString())
  }
  val paidAr = paidText.toLongOrNull() ?: 0L
  val changeAr = if (paymentMethod == "CASH") (paidAr - uiState.cartTotalAr).coerceAtLeast(0L) else 0L

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = "Harona & Fandoavana", style = MaterialTheme.typography.headlineSmall)
        OutlinedButton(onClick = onClear) { Text("Fafao daholo") }
      }

      uiState.cartItems.forEach { item ->
        var qtyText by remember(item.product.id) {
          mutableStateOf(item.quantity.toString())
        }
        androidx.compose.runtime.LaunchedEffect(item.quantity) {
          if (qtyText.toIntOrNull() != item.quantity) {
            qtyText = item.quantity.toString()
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = item.product.name,
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                "${TsenakelyFormat.formatAriary(item.product.priceAr)} x ${item.quantity} = ${TsenakelyFormat.formatAriary(item.subtotalAr)}",
              style = MaterialTheme.typography.bodySmall,
              fontFamily = MonoFontFamily,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { onDecrement(item.product.id) },
              modifier = Modifier.size(40.dp),
            ) {
              Icon(Icons.Rounded.Remove, contentDescription = "Ahena")
            }
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.widthIn(min = 50.dp, max = 68.dp).height(38.dp),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                BasicTextField(
                  value = qtyText,
                  onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(5)
                    qtyText = filtered
                    val parsed = filtered.toIntOrNull()
                    if (parsed != null && parsed > 0) {
                      onSetQuantity(item.product.id, parsed)
                    }
                  },
                  singleLine = true,
                  textStyle =
                    MaterialTheme.typography.titleMedium.copy(
                      fontFamily = MonoFontFamily,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                      textAlign = TextAlign.Center,
                    ),
                  cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                  keyboardOptions =
                    KeyboardOptions(
                      keyboardType = KeyboardType.Number,
                      imeAction = ImeAction.Done,
                    ),
                  keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                  modifier =
                    Modifier.fillMaxWidth()
                      .onFocusChanged { focusState ->
                        if (!focusState.isFocused && qtyText.isBlank()) {
                          qtyText = item.quantity.toString()
                        }
                      }
                      .testTag("cart_qty_input_${item.product.id}"),
                )
              }
            }
            IconButton(
              onClick = { onAdd(item.product) },
              modifier = Modifier.size(40.dp),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "Ampiana")
            }
            IconButton(
              onClick = { onRemove(item.product.id) },
              modifier = Modifier.size(40.dp),
            ) {
              Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = "Esory",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      HorizontalDivider()

      // Cash vs Trosa toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = paymentMethod == "CASH",
          onClick = { paymentMethod = "CASH" },
          label = { Text("Varotra Cash") },
          modifier = Modifier.weight(1f),
        )
        FilterChip(
          selected = paymentMethod == "TROSA",
          onClick = { paymentMethod = "TROSA" },
          label = { Text("Varotra Trosa") },
          modifier = Modifier.weight(1f),
        )
      }

      if (paymentMethod == "TROSA") {
        if (uiState.customers.isEmpty()) {
          Text(
            text = "Tsy mbola misy mpanjifa ao amin'ny Karnety Trosa. Manampia mpanjifa ao amin'ny tabilao Trosa aloha.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        } else {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(uiState.customers) { cw ->
              FilterChip(
                selected = selectedCustomer?.id == cw.customer.id,
                onClick = { selectedCustomer = cw.customer },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(cw.customer.name) },
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(text = "TOTALINY", style = MaterialTheme.typography.titleMedium)
        Text(
          text = TsenakelyFormat.formatAriary(uiState.cartTotalAr),
          style = MaterialTheme.typography.headlineSmall,
          fontFamily = MonoFontFamily,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
      }

      OutlinedTextField(
        value = paidText,
        onValueChange = { input -> paidText = input.filter { it.isDigit() } },
        label = { Text(if (paymentMethod == "TROSA") "Avance aloa (Ar)" else "Vola omen'ny mpanjifa (Ar)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("paid_amount_input"),
      )

      if (paymentMethod == "CASH") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val quickAmounts =
            listOf(uiState.cartTotalAr, 5000L, 10000L, 20000L, 50000L).distinct()
          items(quickAmounts) { amt ->
            FilterChip(
              selected = paidAr == amt,
              onClick = { paidText = amt.toString() },
              label = { Text(TsenakelyFormat.formatAriary(amt)) },
            )
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = if (paymentMethod == "TROSA") "Trosa tavela:" else "Sisa averina:",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text =
              if (paymentMethod == "TROSA") {
                TsenakelyFormat.formatAriary((uiState.cartTotalAr - paidAr).coerceAtLeast(0L))
              } else {
                TsenakelyFormat.formatAriary(changeAr)
              },
            style = MaterialTheme.typography.titleLarge,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }

      val canComplete =
        if (paymentMethod == "TROSA") selectedCustomer != null else paidAr >= uiState.cartTotalAr

      Button(
        onClick = { onConfirmSale(paidAr, paymentMethod, selectedCustomer) },
        enabled = canComplete,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("complete_sale_button"),
      ) {
        Icon(Icons.Rounded.PointOfSale, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Vita ny Varotra", style = MaterialTheme.typography.titleMedium)
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
