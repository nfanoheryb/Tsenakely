package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProductEntity
import com.example.ui.TsenakelyUiState
import com.example.ui.components.ProductFormDialog
import com.example.ui.components.QrScannerDialog
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LowStockAmber
import com.example.ui.theme.MonoFontFamily
import com.example.util.TsenakelyFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VarotraScreen(
  uiState: TsenakelyUiState,
  onScanCode: (String) -> ProductEntity?,
  onAddToCart: (ProductEntity) -> Unit,
  onDecrementCart: (Long) -> Unit,
  onRemoveCartItem: (Long) -> Unit,
  onClearCart: () -> Unit,
  onCompleteSale: (Long) -> Unit,
  onCreateAndAddProduct: (name: String, code: String, priceAr: Long, stockQty: Int, category: String) -> Unit,
  onNavigateToEntana: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("Rehetra") }
  var showScanner by remember { mutableStateOf(false) }
  var unknownScannedCode by remember { mutableStateOf<String?>(null) }
  var showCheckoutSheet by remember { mutableStateOf(false) }

  val categories =
    remember(uiState.products) {
      listOf("Rehetra") + uiState.products.map { it.category }.distinct().sorted()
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
      onSave = { name, code, priceAr, stockQty, category ->
        onCreateAndAddProduct(name, code, priceAr, stockQty, category)
        unknownScannedCode = null
      },
      onDismiss = { unknownScannedCode = null },
    )
  }

  if (showCheckoutSheet && uiState.cartItems.isNotEmpty()) {
    CheckoutBottomSheet(
      uiState = uiState,
      onAdd = onAddToCart,
      onDecrement = onDecrementCart,
      onRemove = onRemoveCartItem,
      onClear = {
        onClearCart()
        showCheckoutSheet = false
      },
      onConfirmSale = { paidAr ->
        onCompleteSale(paidAr)
        showCheckoutSheet = false
      },
      onDismiss = { showCheckoutSheet = false },
    )
  }

  Box(modifier = modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Bright Emerald Shop Header Banner
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(
              Brush.linearGradient(
                colors = listOf(EmeraldDeep, EmeraldPrimary, EmeraldBright)
              )
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
              Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.size(42.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = Color.White,
                  )
                }
              }
              Column {
                Text(
                  text = uiState.shopSettings.shopName.ifBlank { "Tsenakely" },
                  style = MaterialTheme.typography.titleLarge,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Androany: ${TsenakelyFormat.formatAriary(uiState.todayRevenueAr)} (${uiState.todaySalesCount} varotra)",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.9f),
                )
              }
            }
          }

          // Primary Emerald Scan QR Action Card
          Surface(
            onClick = { showScanner = true },
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth().testTag("scan_qr_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.size(44.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Rounded.QrCodeScanner,
                      contentDescription = "Scan QR",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(26.dp),
                    )
                  }
                }
                Column {
                  Text(
                    text = "Scan QR Entana",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "1 isaky ny scan • Feo & mikatona ho azy",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary,
              ) {
                Text(
                  text = "SCAN",
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      }

      // Search & Filter Bar
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Tadiavo entana na kaody...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("varotra_search_input"),
        )

        if (categories.size > 1) {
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
        }
      }

      // Product list
      if (filteredProducts.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxSize().padding(32.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(
            imageVector = Icons.Rounded.Inventory2,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            modifier = Modifier.size(64.dp),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text =
              if (uiState.products.isEmpty()) "Tsy mbola misy entana ao amin'ny tahiry"
              else "Tsy misy entana mifanaraka amin'ny fikarohana",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Midira ao amin'ny Entana na tsindrio ny Scan QR hampidirana entana voalohany.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (uiState.products.isEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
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
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding =
            PaddingValues(
              start = 16.dp,
              end = 16.dp,
              top = 4.dp,
              bottom = if (uiState.cartItems.isNotEmpty()) 104.dp else 24.dp,
            ),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(filteredProducts, key = { it.id }) { product ->
            val cartQty = uiState.cartItems.find { it.product.id == product.id }?.quantity ?: 0
            VarotraProductCard(
              product = product,
              inCartQty = cartQty,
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
                text = "Tsindrio raha handoa vola",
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
private fun VarotraProductCard(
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
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = product.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (inCartQty > 0) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primary,
            ) {
              Text(
                text = "x$inCartQty",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = product.code,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = MonoFontFamily,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "Tahiry: ${product.stockQty}",
            style = MaterialTheme.typography.bodySmall,
            color =
              if (product.stockQty <= 5) LowStockAmber
              else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (product.stockQty <= 5) FontWeight.SemiBold else FontWeight.Normal,
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = TsenakelyFormat.formatAriary(product.priceAr),
          style = MaterialTheme.typography.titleMedium,
          fontFamily = MonoFontFamily,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(42.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.AddShoppingCart,
              contentDescription = "Ampidiro ${product.name}",
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(20.dp),
            )
          }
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
  onRemove: (Long) -> Unit,
  onClear: () -> Unit,
  onConfirmSale: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var paidText by remember(uiState.cartTotalAr) {
    mutableStateOf(uiState.cartTotalAr.toString())
  }
  val paidAr = paidText.toLongOrNull() ?: 0L
  val changeAr = (paidAr - uiState.cartTotalAr).coerceAtLeast(0L)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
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
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(text = item.product.name, style = MaterialTheme.typography.titleSmall)
            Text(
              text =
                "${TsenakelyFormat.formatAriary(item.product.priceAr)} x ${item.quantity} = ${TsenakelyFormat.formatAriary(item.subtotalAr)}",
              style = MaterialTheme.typography.bodySmall,
              fontFamily = MonoFontFamily,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onDecrement(item.product.id) }) {
              Icon(Icons.Rounded.Remove, contentDescription = "Ahena")
            }
            Text(
              text = item.quantity.toString(),
              style = MaterialTheme.typography.titleMedium,
              fontFamily = MonoFontFamily,
            )
            IconButton(onClick = { onAdd(item.product) }) {
              Icon(Icons.Rounded.Add, contentDescription = "Ampiana")
            }
            IconButton(onClick = { onRemove(item.product.id) }) {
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
        label = { Text("Vola omen'ny mpanjifa (Ar)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("paid_amount_input"),
      )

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
            text = "Sisa averina:",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = TsenakelyFormat.formatAriary(changeAr),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }

      Button(
        onClick = { onConfirmSale(paidAr) },
        enabled = paidAr >= uiState.cartTotalAr,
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
