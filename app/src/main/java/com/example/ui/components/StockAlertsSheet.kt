package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.ui.theme.LowStockAmber
import com.example.ui.theme.MonoFontFamily
import com.example.util.TsenakelyFormat

enum class StockAlertFilter {
  ALL,
  OUT_OF_STOCK,
  LOW_STOCK,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockAlertsBottomSheet(
  products: List<ProductEntity>,
  initialFilter: StockAlertFilter = StockAlertFilter.ALL,
  onRestockProduct: (ProductEntity) -> Unit,
  onEditProduct: (ProductEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember(initialFilter) { mutableStateOf(initialFilter) }

  val outOfStock = remember(products) { products.filter { it.isOutOfStock }.sortedBy { it.name } }
  val lowStock = remember(products) { products.filter { it.isLowStock }.sortedBy { it.stockQty } }
  val visibleList =
    remember(outOfStock, lowStock, selectedTab) {
      when (selectedTab) {
        StockAlertFilter.ALL -> outOfStock + lowStock
        StockAlertFilter.OUT_OF_STOCK -> outOfStock
        StockAlertFilter.LOW_STOCK -> lowStock
      }
    }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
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
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
          )
          Text(
            text = "Entana Lany & Kely sisa",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Akatona")
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = selectedTab == StockAlertFilter.ALL,
          onClick = { selectedTab = StockAlertFilter.ALL },
          label = { Text("Rehetra (${outOfStock.size + lowStock.size})") },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
          modifier = Modifier.testTag("alert_sheet_tab_all"),
        )
        FilterChip(
          selected = selectedTab == StockAlertFilter.OUT_OF_STOCK,
          onClick = { selectedTab = StockAlertFilter.OUT_OF_STOCK },
          label = { Text("Lany (${outOfStock.size})") },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
          modifier = Modifier.testTag("alert_sheet_tab_out"),
        )
        FilterChip(
          selected = selectedTab == StockAlertFilter.LOW_STOCK,
          onClick = { selectedTab = StockAlertFilter.LOW_STOCK },
          label = { Text("Kely sisa (${lowStock.size})") },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
              selectedLabelColor = LowStockAmber,
            ),
          modifier = Modifier.testTag("alert_sheet_tab_low"),
        )
      }

      if (visibleList.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(40.dp),
            )
            Text(
              text = "Tsy misy entana lany na kely sisa!",
              style = MaterialTheme.typography.titleMedium,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
          contentPadding = PaddingValues(bottom = 8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(visibleList, key = { it.id }) { product ->
            val bg =
              if (product.isOutOfStock) MaterialTheme.colorScheme.errorContainer
              else MaterialTheme.colorScheme.tertiaryContainer
            val fg =
              if (product.isOutOfStock) MaterialTheme.colorScheme.onErrorContainer
              else LowStockAmber
            val statusText =
              if (product.isOutOfStock) "LANY (0 ${product.unit})"
              else "Kely sisa: ${product.stockQty} / ${product.lowStockThreshold} ${product.unit}"

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text =
                      "${product.category} • Amidy ${TsenakelyFormat.formatAriary(product.priceAr)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                    Text(
                      text = statusText,
                      style = MaterialTheme.typography.labelSmall,
                      color = fg,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                  horizontalAlignment = Alignment.End,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Surface(
                    onClick = { onRestockProduct(product) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.AddBox,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = "+ Tahiry",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                  TextButton(
                    onClick = { onEditProduct(product) },
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                  ) {
                    Text("Hanova", style = MaterialTheme.typography.labelSmall)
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
