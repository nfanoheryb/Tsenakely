package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProductEntity
import com.example.ui.TsenakelyUiState
import com.example.ui.components.ProductFormDialog
import com.example.ui.components.ProductQrLabelDialog
import com.example.ui.theme.LowStockAmber
import com.example.ui.theme.MonoFontFamily
import com.example.util.TsenakelyFormat

@Composable
fun EntanaScreen(
  uiState: TsenakelyUiState,
  onSaveProduct: (id: Long, name: String, code: String, priceAr: Long, stockQty: Int, category: String) -> Unit,
  onDeleteProduct: (ProductEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var showAddDialog by remember { mutableStateOf(false) }
  var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
  var qrLabelProduct by remember { mutableStateOf<ProductEntity?>(null) }
  var deletingProduct by remember { mutableStateOf<ProductEntity?>(null) }

  val filteredProducts =
    remember(uiState.products, searchQuery) {
      if (searchQuery.isBlank()) uiState.products
      else {
        uiState.products.filter {
          it.name.contains(searchQuery, ignoreCase = true) ||
            it.code.contains(searchQuery, ignoreCase = true) ||
            it.category.contains(searchQuery, ignoreCase = true)
        }
      }
    }

  if (showAddDialog) {
    ProductFormDialog(
      onSave = { name, code, priceAr, stockQty, category ->
        onSaveProduct(0L, name, code, priceAr, stockQty, category)
        showAddDialog = false
      },
      onDismiss = { showAddDialog = false },
    )
  }

  editingProduct?.let { prod ->
    ProductFormDialog(
      initialProduct = prod,
      onSave = { name, code, priceAr, stockQty, category ->
        onSaveProduct(prod.id, name, code, priceAr, stockQty, category)
        editingProduct = null
      },
      onDismiss = { editingProduct = null },
    )
  }

  qrLabelProduct?.let { prod ->
    ProductQrLabelDialog(product = prod, onDismiss = { qrLabelProduct = null })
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
      ExtendedFloatingActionButton(
        onClick = { showAddDialog = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text("Entana vaovao") },
        modifier = Modifier.testTag("add_product_fab"),
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(text = "Tahiry & Entana", style = MaterialTheme.typography.headlineMedium)
          Text(
            text = "${uiState.products.size} karazana entana",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Hitady entana na kaody QR...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      )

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
            Text(
              text = "Tsy misy entana hita",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Tsindrio ny \"Entana vaovao\" etsy ambany raha hampiditra.",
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
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = product.name,
                      style = MaterialTheme.typography.titleMedium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${product.category} • ${product.code}",
                      style = MaterialTheme.typography.bodySmall,
                      fontFamily = MonoFontFamily,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = TsenakelyFormat.formatAriary(product.priceAr),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color =
                      if (product.stockQty <= 5) MaterialTheme.colorScheme.tertiaryContainer
                      else MaterialTheme.colorScheme.primaryContainer,
                  ) {
                    Text(
                      text = "Tahiry: ${product.stockQty}",
                      style = MaterialTheme.typography.labelMedium,
                      color =
                        if (product.stockQty <= 5) LowStockAmber
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }

                  Row {
                    IconButton(
                      onClick = { qrLabelProduct = product },
                      modifier = Modifier.testTag("qr_product_${product.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = "Asehoy QR",
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                    IconButton(onClick = { editingProduct = product }) {
                      Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Hanova",
                      )
                    }
                    IconButton(onClick = { deletingProduct = product }) {
                      Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Fafao",
                        tint = MaterialTheme.colorScheme.error,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
