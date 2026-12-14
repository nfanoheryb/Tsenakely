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
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import com.example.data.SaleWithItems
import com.example.data.TsenakelyRepository
import com.example.ui.TatitraSubTab
import com.example.ui.TsenakelyUiState
import com.example.ui.theme.LowStockAmber
import com.example.ui.theme.MonoFontFamily
import com.example.util.TsenakelyFormat

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TatitraScreen(
  uiState: TsenakelyUiState,
  selectedSubTab: TatitraSubTab,
  onSelectSubTab: (TatitraSubTab) -> Unit,
  onOpenReceipt: (SaleWithItems) -> Unit,
  onDeleteSale: (Long) -> Unit,
  onSaveShopProfile: (name: String, phone: String, address: String) -> Unit,
  onSelectBluetoothPrinter: (name: String, address: String) -> Unit,
  onSaveLicenseKey: (String) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
      Text(text = "Tatitra & Tsena", style = MaterialTheme.typography.headlineMedium)
    }

    PrimaryTabRow(selectedTabIndex = selectedSubTab.ordinal) {
      Tab(
        selected = selectedSubTab == TatitraSubTab.FAMINTINANA,
        onClick = { onSelectSubTab(TatitraSubTab.FAMINTINANA) },
        text = { Text("Famintinana", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.testTag("tab_tatitra_famintinana"),
      )
      Tab(
        selected = selectedSubTab == TatitraSubTab.VAROTRA,
        onClick = { onSelectSubTab(TatitraSubTab.VAROTRA) },
        text = { Text("Varotra", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.testTag("tab_tatitra_varotra"),
      )
      Tab(
        selected = selectedSubTab == TatitraSubTab.LISANSA_TSENA,
        onClick = { onSelectSubTab(TatitraSubTab.LISANSA_TSENA) },
        text = { Text("Lisansa & Tsena", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.testTag("tab_tatitra_lisansa"),
      )
    }

    when (selectedSubTab) {
      TatitraSubTab.FAMINTINANA -> FamintinanaTab(uiState = uiState)
      TatitraSubTab.VAROTRA ->
        TatitraVarotraTab(
          sales = uiState.sales,
          onOpenReceipt = onOpenReceipt,
          onDeleteSale = onDeleteSale,
        )
      TatitraSubTab.LISANSA_TSENA ->
        LisansaTsenaTab(
          shopSettings = uiState.shopSettings,
          onSaveShopProfile = onSaveShopProfile,
          onSelectBluetoothPrinter = onSelectBluetoothPrinter,
          onSaveLicenseKey = onSaveLicenseKey,
          onShowMessage = onShowMessage,
        )
    }
  }
}

@Composable
private fun FamintinanaTab(uiState: TsenakelyUiState) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.TrendingUp,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimary,
            )
            Text(
              text = "Vola miditra androany",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
            )
          }
          Text(
            text = TsenakelyFormat.formatAriary(uiState.todayRevenueAr),
            style = MaterialTheme.typography.displaySmall,
            fontFamily = MonoFontFamily,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Text(
            text = "${uiState.todaySalesCount} varotra tontosa androany",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
          )
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        KpiCard(
          title = "Totaly hatrizay",
          value = TsenakelyFormat.formatAriary(uiState.allTimeRevenueAr),
          subtitle = "${uiState.sales.size} rosia",
          modifier = Modifier.weight(1f),
        )
        KpiCard(
          title = "Karazana entana",
          value = uiState.products.size.toString(),
          subtitle = "${uiState.lowStockProducts.size} kely tahiry",
          modifier = Modifier.weight(1f),
        )
      }
    }

    if (uiState.lowStockProducts.isNotEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = LowStockAmber,
              )
              Text(
                text = "Entana kely tahiry (<= 5)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
            uiState.lowStockProducts.take(6).forEach { prod ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = prod.name,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                  text = "Sisa: ${prod.stockQty}",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                  color = LowStockAmber,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun KpiCard(
  title: String,
  value: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun TatitraVarotraTab(
  sales: List<SaleWithItems>,
  onOpenReceipt: (SaleWithItems) -> Unit,
  onDeleteSale: (Long) -> Unit,
) {
  var salePendingDelete by remember { mutableStateOf<SaleWithItems?>(null) }

  salePendingDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { salePendingDelete = null },
      title = { Text("Hamafa varotra?") },
      text = {
        Text(
          "Hofafana ve ny rosia ${target.sale.receiptNumber} (${TsenakelyFormat.formatAriary(target.sale.totalAr)})? Hiverina amin'ny tahiry ny entana."
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteSale(target.sale.id)
            salePendingDelete = null
          }
        ) {
          Text("Fafao", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { salePendingDelete = null }) { Text("Aoka ihany") }
      },
    )
  }

  if (sales.isEmpty()) {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
          imageVector = Icons.Rounded.Assessment,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
          modifier = Modifier.size(64.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Tsy mbola misy lisitry ny entana lafo",
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = "Rehefa mahavita varotra ao amin'ny Varotra ianao dia hiseho eto ny rosia sy ny antsipiriany.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  } else {
    val nowMillis = System.currentTimeMillis()
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(sales, key = { it.sale.id }) { saleWithItems ->
        val sale = saleWithItems.sale
        val isWithin24Hours =
          TsenakelyRepository.isSaleWithinDeleteWindow(sale.createdAtMillis, nowMillis)

        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = sale.receiptNumber,
                  style = MaterialTheme.typography.titleMedium,
                  fontFamily = MonoFontFamily,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = TsenakelyFormat.formatDateTime(sale.createdAtMillis),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = TsenakelyFormat.formatAriary(sale.totalAr),
                style = MaterialTheme.typography.titleLarge,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }

            Text(
              text = sale.summaryText,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            // 24-hour delete rule enforcement & status badge
            if (isWithin24Hours) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text =
                      "Azo fafana ao anatin'ny 24 ora (${TsenakelyFormat.formatRemainingDeleteWindow(sale.createdAtMillis, nowMillis)})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            } else {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.testTag("sale_expired_label_${sale.id}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "Tsy azo fafana intsony (dila 24 ora)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = { onOpenReceipt(saleWithItems) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("open_receipt_${sale.id}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ReceiptLong,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Rosia BT")
              }

              if (isWithin24Hours) {
                OutlinedButton(
                  onClick = { salePendingDelete = saleWithItems },
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("delete_sale_${sale.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Fafao",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Fafao", color = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }
  }
}
