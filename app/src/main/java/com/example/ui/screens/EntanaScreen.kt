package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProductEntity
import com.example.ui.TsenakelyUiState
import com.example.ui.components.ProductFormDialog
import com.example.ui.components.ProductQrLabelDialog
import com.example.ui.components.QrScannerDialog
import com.example.ui.components.StockAlertFilter
import com.example.ui.components.StockAlertsBottomSheet
import com.example.ui.theme.LowStockAmber
import com.example.ui.theme.MonoFontFamily
import com.example.util.TsenakelyFormat

@Composable
fun EntanaScreen(
  uiState: TsenakelyUiState,
  alertFilterOnly: Boolean,
  onClearAlertFilter: () -> Unit,
  onSaveProduct: (
    id: Long,
    name: String,
    code: String,
    priceAr: Long,
    costPriceAr: Long,
    stockQty: Int,
    unit: String,
    lowStockThreshold: Int,
    category: String,
  ) -> Unit,
  onRestockProduct: (ProductEntity, Int) -> Unit,
  onDeleteProduct: (ProductEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedFilter by remember { mutableStateOf("Rehetra") }
  var showAddDialog by remember { mutableStateOf(false) }
  var showScanLookup by remember { mutableStateOf(false) }
  var prefilledNewCode by remember { mutableStateOf("") }
  var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
  var qrLabelProduct by remember { mutableStateOf<ProductEntity?>(null) }
  var deletingProduct by remember { mutableStateOf<ProductEntity?>(null) }
  var restockTarget by remember { mutableStateOf<ProductEntity?>(null) }
  var showAlertsSheet by remember { mutableStateOf(false) }
  var initialAlertTab by remember { mutableStateOf(StockAlertFilter.ALL) }

  LaunchedEffect(alertFilterOnly) {
    if (alertFilterOnly) {
      selectedFilter = "Kely / Lany"
      initialAlertTab = StockAlertFilter.ALL
      showAlertsSheet = true
      onClearAlertFilter()
    }
  }

  val dynamicCategories =
    remember(uiState.products) {
      val base = listOf("Sakafo", "Zava-pisotro", "Fidiovana", "Hafa")
      (base + uiState.products.map { it.category }).distinct()
    }

  val filterChips =
    remember(uiState.products) {
      listOf(
        "Rehetra",
        "Kely / Lany (${uiState.alertStockCount})",
        "Kely sisa (${uiState.lowStockCount})",
        "Lany (${uiState.outOfStockCount})",
      ) + dynamicCategories
    }

  val filteredProducts =
    remember(uiState.products, searchQuery, selectedFilter) {
      uiState.products.filter { p ->
        val matchesFilter =
          when {
            selectedFilter == "Rehetra" -> true
            selectedFilter == "Kely / Lany" || selectedFilter.startsWith("Kely / Lany") ->
              p.isLowStock || p.isOutOfStock
            selectedFilter.startsWith("Kely sisa") -> p.isLowStock
            selectedFilter.startsWith("Lany") -> p.isOutOfStock
            else -> p.category == selectedFilter
          }
        val matchesQuery =
          searchQuery.isBlank() ||
            p.name.contains(searchQuery, ignoreCase = true) ||
            p.code.contains(searchQuery, ignoreCase = true) ||
            p.category.contains(searchQuery, ignoreCase = true)
        matchesFilter && matchesQuery
      }
    }

  if (showScanLookup) {
    QrScannerDialog(
      title = "Scan QR Tahiry",
      subtitle = "Hitady entana na hampiditra kaody vaovao.",
      onCodeCaptured = { scanned ->
        val existing = uiState.products.firstOrNull { it.code.equals(scanned, ignoreCase = true) }
        if (existing != null) {
          editingProduct = existing
        } else {
          prefilledNewCode = scanned
          showAddDialog = true
        }
      },
      onDismiss = { showScanLookup = false },
    )
  }

  if (showAddDialog) {
    ProductFormDialog(
      prefilledCode = prefilledNewCode,
      onSave = { name, code, priceAr, costPriceAr, stockQty, unit, threshold, category ->
        onSaveProduct(0L, name, code, priceAr, costPriceAr, stockQty, unit, threshold, category)
        prefilledNewCode = ""
        showAddDialog = false
      },
      onDismiss = {
        prefilledNewCode = ""
        showAddDialog = false
      },
    )
  }

  editingProduct?.let { prod ->
    ProductFormDialog(
      initialProduct = prod,
      onSave = { name, code, priceAr, costPriceAr, stockQty, unit, threshold, category ->
        onSaveProduct(prod.id, name, code, priceAr, costPriceAr, stockQty, unit, threshold, category)
        editingProduct = null
      },
      onDismiss = { editingProduct = null },
    )
  }

  qrLabelProduct?.let { prod ->
    ProductQrLabelDialog(product = prod, onDismiss = { qrLabelProduct = null })
  }

  restockTarget?.let { prod ->
    RestockDialog(
      product = prod,
      onConfirm = { added ->
        onRestockProduct(prod, added)
        restockTarget = null
      },
      onDismiss = { restockTarget = null },
    )
  }

  if (showAlertsSheet) {
    StockAlertsBottomSheet(
      products = uiState.products,
      initialFilter = initialAlertTab,
      onRestockProduct = { prod -> restockTarget = prod },
      onEditProduct = { prod ->
        showAlertsSheet = false
        editingProduct = prod
      },
      onDismiss = { showAlertsSheet = false },
    )
  }

  deletingProduct?.let { prod ->
    AlertDialog(
      onDismissRequest = { deletingProduct = null },
      title = { Text("Hamafa entana?") },
      text = { Text("Tena hofafana ve ny entana \"${prod.name}\"?") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteProduct(prod)
            deletingProduct = null
          }
        ) {
          Text("Fafao", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingProduct = null }) { Text("Aoka ihany") }
      },
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAddDialog = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("add_product_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "Entana vaovao")
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Spacer(modifier = Modifier.height(6.dp))

      // Header matching Screenshot 1: "Tahiry & Entana" + QR button + "Lany (X)"
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Tahiry & Entana",
          style = MaterialTheme.typography.headlineMedium,
          modifier = Modifier.weight(1f),
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            onClick = { showScanLookup = true },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(44.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCodeScanner,
              contentDescription = "Scan QR Tahiry",
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(10.dp),
            )
          }

          Surface(
            onClick = {
              selectedFilter = "Kely / Lany"
              initialAlertTab =
                if (uiState.outOfStockCount > 0) StockAlertFilter.OUT_OF_STOCK
                else StockAlertFilter.ALL
              showAlertsSheet = true
            },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.testTag("tahiry_lany_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistAddCheck,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Lany (${uiState.alertStockCount})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }
      }

      // 3 KPI Summary Cards: Karazany | Kely / Lany -> Sokafy | Sandan'ny tahiry
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TahiryKpiCard(
          label = "Karazany",
          value = uiState.products.size.toString(),
          valueColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(0.9f),
        )
        TahiryKpiCard(
          label = "Kely / Lany",
          actionLabel = "Sokafy",
          value = uiState.alertStockCount.toString(),
          valueColor = MaterialTheme.colorScheme.error,
          onClick = {
            selectedFilter = "Kely / Lany"
            initialAlertTab = StockAlertFilter.ALL
            showAlertsSheet = true
          },
          modifier = Modifier.weight(1f).testTag("tahiry_kely_lany_kpi"),
        )
        TahiryKpiCard(
          label = "Sandan'ny tahiry",
          value = TsenakelyFormat.formatAriary(uiState.totalInventoryValueAr),
          valueColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1.35f),
        )
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Hitady entana ao amin'ny tahiry...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      )

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(filterChips) { chip ->
          val isSelected =
            selectedFilter == chip ||
              (selectedFilter == "Kely / Lany" && chip.startsWith("Kely / Lany"))
          FilterChip(
            selected = isSelected,
            onClick = { selectedFilter = chip },
            label = { Text(chip) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
          )
        }
      }

      if (filteredProducts.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Rounded.Inventory2,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
              modifier = Modifier.size(64.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = "Tsy misy entana hita", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "Tsindrio ny + raha hampiditra entana vaovao.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 88.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(filteredProducts, key = { it.id }) { product ->
            TahiryProductCard(
              product = product,
              onShowQr = { qrLabelProduct = product },
              onEdit = { editingProduct = product },
              onDelete = { deletingProduct = product },
              onRestock = { restockTarget = product },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TahiryKpiCard(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onClick: (() -> Unit)? = null,
) {
  Card(
    modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (actionLabel != null) {
          Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Bold,
          )
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.Bold,
        color = valueColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun TahiryProductCard(
  product: ProductEntity,
  onShowQr: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onRestock: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(42.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Category,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(10.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = product.name,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${product.category} • / ${product.unit} • ${product.code}",
              style = MaterialTheme.typography.bodySmall,
              fontFamily = MonoFontFamily,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onShowQr,
            modifier = Modifier.testTag("qr_product_${product.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCode2,
              contentDescription = "Asehoy QR",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          Box {
            IconButton(onClick = { menuExpanded = true }) {
              Icon(imageVector = Icons.Rounded.MoreVert, contentDescription = "Safidy")
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
              DropdownMenuItem(
                text = { Text("Hanova") },
                onClick = {
                  menuExpanded = false
                  onEdit()
                },
              )
              DropdownMenuItem(
                text = { Text("Fafao", color = MaterialTheme.colorScheme.error) },
                onClick = {
                  menuExpanded = false
                  onDelete()
                },
              )
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Amidy: ${TsenakelyFormat.formatAriary(product.priceAr)}",
          style = MaterialTheme.typography.titleSmall,
          fontFamily = MonoFontFamily,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
        if (product.costPriceAr > 0L) {
          Text(
            text =
              "Nividianana: ${TsenakelyFormat.formatAriary(product.costPriceAr)} • Tombony: ${TsenakelyFormat.formatAriary(product.profitPerUnitAr)} (${product.profitPercent}%)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color =
            when {
              product.isOutOfStock -> MaterialTheme.colorScheme.errorContainer
              product.isLowStock -> MaterialTheme.colorScheme.tertiaryContainer
              else -> MaterialTheme.colorScheme.primaryContainer
            },
        ) {
          Text(
            text = "Tahiry: ${product.stockQty} ${product.unit}",
            style = MaterialTheme.typography.labelMedium,
            color =
              when {
                product.isOutOfStock -> MaterialTheme.colorScheme.onErrorContainer
                product.isLowStock -> LowStockAmber
                else -> MaterialTheme.colorScheme.onPrimaryContainer
              },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }

        Surface(
          onClick = onRestock,
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.testTag("restock_product_${product.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AddBox,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "+ Tahiry",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RestockDialog(
  product: ProductEntity,
  onConfirm: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var qtyText by remember { mutableStateOf("10") }
  val qty = qtyText.toIntOrNull() ?: 0

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Ampiana tahiry: ${product.name}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Tahiry ankehitriny: ${product.stockQty} ${product.unit}")
        OutlinedTextField(
          value = qtyText,
          onValueChange = { input -> qtyText = input.filter { it.isDigit() } },
          label = { Text("Isa ampiana (${product.unit})") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(onClick = { onConfirm(qty) }, enabled = qty > 0) {
        Text("Ampio")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Aoka ihany") }
    },
  )
}
