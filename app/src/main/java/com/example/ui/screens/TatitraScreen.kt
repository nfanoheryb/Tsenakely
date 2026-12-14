package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExpenseEntity
import com.example.data.SaleWithItems
import com.example.data.TsenakelyRepository
import com.example.ui.ReportPeriod
import com.example.ui.TatitraSubTab
import com.example.ui.TsenakelyUiState
import com.example.ui.theme.LowStockAmber
import com.example.ui.theme.MonoFontFamily
import com.example.util.TsenakelyFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TatitraScreen(
  uiState: TsenakelyUiState,
  selectedSubTab: TatitraSubTab,
  onSelectSubTab: (TatitraSubTab) -> Unit,
  onOpenReceipt: (SaleWithItems) -> Unit,
  onDeleteSale: (Long) -> Unit,
  onAddExpense: (title: String, amountAr: Long, category: String) -> Unit,
  onDeleteExpense: (ExpenseEntity) -> Unit,
  onSaveShopProfile: (name: String, phone: String, address: String) -> Unit,
  onSelectBluetoothPrinter: (name: String, address: String) -> Unit,
  onSaveLicenseKey: (String) -> Unit,
  onExportJson: (Uri) -> Unit,
  onImportJson: (Uri) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var period by remember { mutableStateOf(ReportPeriod.ANDRO) }
  var periodOffset by remember { mutableIntStateOf(0) }
  var showAddExpense by remember { mutableStateOf(false) }
  var showBackupDialog by remember { mutableStateOf(false) }

  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) onExportJson(uri)
    }

  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) onImportJson(uri)
    }

  val (rangeStart, rangeEnd, rangeLabel) =
    remember(period, periodOffset) { computePeriodBounds(period, periodOffset) }

  val periodSales =
    remember(uiState.sales, rangeStart, rangeEnd) {
      uiState.sales.filter { it.sale.createdAtMillis in rangeStart..rangeEnd }
    }
  val periodExpenses =
    remember(uiState.expenses, rangeStart, rangeEnd) {
      uiState.expenses.filter { it.createdAtMillis in rangeStart..rangeEnd }
    }
  val periodDebtPayments =
    remember(uiState.customers, rangeStart, rangeEnd) {
      uiState.customers.sumOf { cw ->
        cw.transactions
          .filter { it.type == "PAYMENT" && it.createdAtMillis in rangeStart..rangeEnd }
          .sumOf { it.amountAr }
      }
    }

  val totalSalesAr = periodSales.sumOf { it.sale.totalAr }
  val totalProfitAr = periodSales.sumOf { it.sale.profitAr }
  val cashSalesAr = periodSales.filter { it.sale.paymentMethod == "CASH" }.sumOf { it.sale.totalAr }
  val creditSalesAr =
    periodSales.filter { it.sale.paymentMethod == "TROSA" }.sumOf { it.sale.totalAr }
  val totalExpensesAr = periodExpenses.sumOf { it.amountAr }
  val netCashAr = (cashSalesAr + periodDebtPayments - totalExpensesAr).coerceAtLeast(0L)

  if (showAddExpense) {
    AddExpenseDialog(
      onConfirm = { title, amount, cat ->
        onAddExpense(title, amount, cat)
        showAddExpense = false
      },
      onDismiss = { showAddExpense = false },
    )
  }

  if (showBackupDialog) {
    AlertDialog(
      onDismissRequest = { showBackupDialog = false },
      title = { Text("Tahiry JSON (Backup & Import)") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Azonao ampidirina eto ny rakitra tahiry JSON taloha (Entana, Varotra, Trosa, Fandaniana) na manao tahiry vaovao.",
            style = MaterialTheme.typography.bodyMedium,
          )
          Button(
            onClick = {
              showBackupDialog = false
              val dateTag = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
              exportLauncher.launch("tsenakely-tahiry-$dateTag.json")
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_json_button"),
          ) {
            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tahiry JSON vaovao (Export)")
          }
          OutlinedButton(
            onClick = {
              showBackupDialog = false
              importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_json_button"),
          ) {
            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Hampiditra JSON taloha (Import)")
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showBackupDialog = false }) { Text("Akatona") }
      },
    )
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Top Header matching Screenshot 3: "Tatitra & Caisse" + JSON Backup button + "+ Fandaniana"
    item {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Tatitra &\nCaisse",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f),
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              onClick = { showBackupDialog = true },
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(46.dp).testTag("json_backup_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = "Tahiry JSON",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(11.dp),
              )
            }

            Surface(
              onClick = { showAddExpense = true },
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.testTag("add_expense_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Fandaniana",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
          }
        }

        // Period selector: Andro | Volana | Taona
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          val periods =
            listOf(
              ReportPeriod.ANDRO to "Andro",
              ReportPeriod.VOLANA to "Volana",
              ReportPeriod.TAONA to "Taona",
            )
          periods.forEachIndexed { index, (p, label) ->
            SegmentedButton(
              selected = period == p,
              onClick = {
                period = p
                periodOffset = 0
              },
              shape = SegmentedButtonDefaults.itemShape(index = index, count = periods.size),
              label = { Text(label) },
            )
          }
        }

        // Date navigation pill
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(onClick = { periodOffset -= 1 }) {
              Icon(Icons.Rounded.ChevronLeft, contentDescription = "Teo aloha")
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = rangeLabel,
                style = MaterialTheme.typography.titleSmall,
              )
            }
            IconButton(onClick = { if (periodOffset < 0) periodOffset += 1 }) {
              Icon(Icons.Rounded.ChevronRight, contentDescription = "Manaraka")
            }
          }
        }

        // Shop Hero Summary Banner matching Screenshot 3
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(172.dp)
              .clip(RoundedCornerShape(22.dp)),
        ) {
          Image(
            painter = painterResource(id = R.drawable.tsenakely_shop_banner_1797232618176),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.72f))
                  )
                )
                .padding(18.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = Color.White.copy(alpha = 0.22f),
                ) {
                  Text(
                    text = rangeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
                Text(
                  text = "${periodSales.size} varotra",
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
              ) {
                Column {
                  Text(
                    text = "Varotra (Lafo)",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                  )
                  Text(
                    text = TsenakelyFormat.formatAriary(totalSalesAr),
                    style = MaterialTheme.typography.displaySmall,
                    fontFamily = MonoFontFamily,
                    color = Color.White,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = "Tombony",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                  )
                  Text(
                    text = TsenakelyFormat.formatAriary(totalProfitAr),
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF6EE7B7),
                  )
                }
              }
            }
          }
        }

        // 4 KPI Cards matching Screenshot 3
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CaisseMiniKpiCard(
            title = "Vola madio tavela",
            value = TsenakelyFormat.formatAriary(netCashAr),
            valueColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          CaisseMiniKpiCard(
            title = "Varotra Cash",
            value = TsenakelyFormat.formatAriary(cashSalesAr),
            valueColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CaisseMiniKpiCard(
            title = "Trosa voaloa",
            value = TsenakelyFormat.formatAriary(periodDebtPayments),
            valueColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          CaisseMiniKpiCard(
            title = "Varotra Trosa",
            value = TsenakelyFormat.formatAriary(creditSalesAr),
            valueColor = LowStockAmber,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // Sub-tabs: Varotra (X) | Isan-jato (%) | Fandaniana (X) | Lisansa & Tsena
    item {
      PrimaryScrollableTabRow(
        selectedTabIndex = selectedSubTab.ordinal,
        edgePadding = 16.dp,
      ) {
        Tab(
          selected = selectedSubTab == TatitraSubTab.VAROTRA,
          onClick = { onSelectSubTab(TatitraSubTab.VAROTRA) },
          text = { Text("Varotra (${periodSales.size})") },
          modifier = Modifier.testTag("tab_tatitra_varotra"),
        )
        Tab(
          selected = selectedSubTab == TatitraSubTab.ISAN_JATO,
          onClick = { onSelectSubTab(TatitraSubTab.ISAN_JATO) },
          text = { Text("Isan-jato (%)") },
          modifier = Modifier.testTag("tab_tatitra_isanjato"),
        )
        Tab(
          selected = selectedSubTab == TatitraSubTab.FANDANIANA,
          onClick = { onSelectSubTab(TatitraSubTab.FANDANIANA) },
          text = { Text("Fandaniana (${periodExpenses.size})") },
          modifier = Modifier.testTag("tab_tatitra_fandaniana"),
        )
        Tab(
          selected = selectedSubTab == TatitraSubTab.LISANSA_TSENA,
          onClick = { onSelectSubTab(TatitraSubTab.LISANSA_TSENA) },
          text = { Text("Lisansa & Tsena") },
          modifier = Modifier.testTag("tab_tatitra_lisansa"),
        )
      }
    }

    when (selectedSubTab) {
      TatitraSubTab.VAROTRA -> {
        if (periodSales.isEmpty()) {
          item {
            EmptyTatitraCard(
              message = "Tsy nisy varotra tamin'io fotoana io",
            )
          }
        } else {
          items(periodSales, key = { it.sale.id }) { saleWithItems ->
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
              SaleReportCard(
                saleWithItems = saleWithItems,
                onOpenReceipt = onOpenReceipt,
                onDeleteSale = onDeleteSale,
              )
            }
          }
        }
      }

      TatitraSubTab.ISAN_JATO -> {
        item {
          IsanJatoSection(
            periodSales = periodSales,
            totalSalesAr = totalSalesAr,
            totalProfitAr = totalProfitAr,
            totalExpensesAr = totalExpensesAr,
          )
        }
      }

      TatitraSubTab.FANDANIANA -> {
        if (periodExpenses.isEmpty()) {
          item {
            EmptyTatitraCard(
              message = "Tsy nisy fandaniana tamin'io fotoana io",
            )
          }
        } else {
          items(periodExpenses, key = { it.id }) { exp ->
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(text = exp.title, style = MaterialTheme.typography.titleMedium)
                  Text(
                    text = "${exp.category} • ${TsenakelyFormat.formatDateTime(exp.createdAtMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = "-${TsenakelyFormat.formatAriary(exp.amountAr)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                  )
                  IconButton(onClick = { onDeleteExpense(exp) }) {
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

      TatitraSubTab.LISANSA_TSENA -> {
        item {
          LisansaTsenaContent(
            shopSettings = uiState.shopSettings,
            onSaveShopProfile = onSaveShopProfile,
            onSelectBluetoothPrinter = onSelectBluetoothPrinter,
            onSaveLicenseKey = onSaveLicenseKey,
            onOpenBackupDialog = { showBackupDialog = true },
            onShowMessage = onShowMessage,
          )
        }
      }
    }
  }
}

@Composable
private fun CaisseMiniKpiCard(
  title: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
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
        color = valueColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun EmptyTatitraCard(message: String) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.ReceiptLong,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
        modifier = Modifier.size(44.dp),
      )
      Text(
        text = message,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun SaleReportCard(
  saleWithItems: SaleWithItems,
  onOpenReceipt: (SaleWithItems) -> Unit,
  onDeleteSale: (Long) -> Unit,
) {
  var showDeleteConfirm by remember { mutableStateOf(false) }
  val sale = saleWithItems.sale
  val nowMillis = System.currentTimeMillis()
  val isWithin24Hours =
    TsenakelyRepository.isSaleWithinDeleteWindow(sale.createdAtMillis, nowMillis)

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Hamafa varotra?") },
      text = {
        Text(
          "Hofafana ve ny rosia ${sale.receiptNumber} (${TsenakelyFormat.formatAriary(sale.totalAr)})? Hiverina amin'ny tahiry ny entana."
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteSale(sale.id)
            showDeleteConfirm = false
          }
        ) {
          Text("Fafao", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Aoka ihany") }
      },
    )
  }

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
            text = "${sale.receiptNumber} • ${if (sale.paymentMethod == "TROSA") "Trosa (${sale.customerName})" else "Cash"}",
            style = MaterialTheme.typography.titleSmall,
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

      Text(text = sale.summaryText, style = MaterialTheme.typography.bodyMedium)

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
            onClick = { showDeleteConfirm = true },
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

@Composable
private fun IsanJatoSection(
  periodSales: List<SaleWithItems>,
  totalSalesAr: Long,
  totalProfitAr: Long,
  totalExpensesAr: Long,
) {
  val totalCostAr = remember(periodSales) { periodSales.sumOf { it.sale.totalCostAr } }
  val profitPctText = TsenakelyFormat.formatPercent(totalProfitAr, totalSalesAr)
  val profitRatio =
    if (totalSalesAr > 0L) (totalProfitAr.toFloat() / totalSalesAr.toFloat()).coerceIn(0f, 1f)
    else 0f
  val expensePctText = TsenakelyFormat.formatPercent(totalExpensesAr, totalSalesAr)
  val netProfitAr = totalProfitAr - totalExpensesAr
  val netProfitPctText = TsenakelyFormat.formatPercent(netProfitAr, totalSalesAr)

  val productStats =
    remember(periodSales) {
      periodSales
        .flatMap { it.items }
        .groupBy { it.productName }
        .map { (name, list) ->
          val rev = list.sumOf { it.subtotalAr }
          val cost = list.sumOf { it.unitCostAr * it.quantity }
          val profit = (rev - cost).coerceAtLeast(0L)
          val qty = list.sumOf { it.quantity }
          ProductMarginStat(
            name = name,
            quantity = qty,
            revenueAr = rev,
            costAr = cost,
            profitAr = profit,
          )
        }
        .sortedByDescending { it.revenueAr }
        .take(10)
    }

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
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
              text = "Vola lafo & Isan-jaton'ny tombony",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                if (totalSalesAr > 0L) {
                  "Amin'ny ${TsenakelyFormat.formatAriary(totalSalesAr)} lafo dia ${TsenakelyFormat.formatAriary(totalProfitAr)} ($profitPctText) ny tombony"
                } else {
                  "Tsy mbola misy varotra tamin'io fotoana io"
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = profitPctText,
              style = MaterialTheme.typography.titleLarge,
              fontFamily = MonoFontFamily,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        LinearProgressIndicator(
          progress = { profitRatio },
          modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
        )

        IsanJatoStatRow(
          label = "Vola lafo (Varotra)",
          value = TsenakelyFormat.formatAriary(totalSalesAr),
          valueColor = MaterialTheme.colorScheme.onSurface,
        )
        IsanJatoStatRow(
          label = "Mason-karena (Nividianana)",
          value = TsenakelyFormat.formatAriary(totalCostAr),
          valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IsanJatoStatRow(
          label = "Tombony ($profitPctText amin'ny vola lafo)",
          value = TsenakelyFormat.formatAriary(totalProfitAr),
          valueColor = MaterialTheme.colorScheme.primary,
        )
        IsanJatoStatRow(
          label = "Fandaniana ($expensePctText amin'ny vola lafo)",
          value = "-${TsenakelyFormat.formatAriary(totalExpensesAr)}",
          valueColor = MaterialTheme.colorScheme.error,
        )
        IsanJatoStatRow(
          label = "Tombony madio ($netProfitPctText amin'ny vola lafo)",
          value = TsenakelyFormat.formatAriary(netProfitAr),
          valueColor =
            if (netProfitAr >= 0L) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.error,
        )
      }
    }

    if (productStats.isNotEmpty()) {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Vola lafo sy Tombony isaky ny entana",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          productStats.forEach { stat ->
            val pctText =
              if (stat.costAr > 0L) TsenakelyFormat.formatPercent(stat.profitAr, stat.revenueAr)
              else "-"
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${stat.name} (x${stat.quantity})",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    if (stat.costAr > 0L) "$pctText tombony"
                    else TsenakelyFormat.formatAriary(stat.revenueAr),
                  style = MaterialTheme.typography.labelLarge,
                  fontFamily = MonoFontFamily,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
              }
              Text(
                text =
                  if (stat.costAr > 0L) {
                    "Lafo: ${TsenakelyFormat.formatAriary(stat.revenueAr)} • Tombony: ${TsenakelyFormat.formatAriary(stat.profitAr)}"
                  } else {
                    "Lafo: ${TsenakelyFormat.formatAriary(stat.revenueAr)} (tsy misy vidin'ny fividianana)"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (stat.costAr > 0L && stat.revenueAr > 0L) {
                LinearProgressIndicator(
                  progress = { (stat.profitAr.toFloat() / stat.revenueAr.toFloat()).coerceIn(0f, 1f) },
                  modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                )
              }
            }
          }
        }
      }
    }
  }
}

private data class ProductMarginStat(
  val name: String,
  val quantity: Int,
  val revenueAr: Long,
  val costAr: Long,
  val profitAr: Long,
)

@Composable
private fun IsanJatoStatRow(
  label: String,
  value: String,
  valueColor: Color,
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
      modifier = Modifier.weight(1f),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontFamily = MonoFontFamily,
      fontWeight = FontWeight.Bold,
      color = valueColor,
    )
  }
}

@Composable
private fun AddExpenseDialog(
  onConfirm: (title: String, amountAr: Long, category: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var amountText by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("Fandaniana") }
  val amount = amountText.toLongOrNull() ?: 0L

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("+ Fandaniana vaovao") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Antony *") },
          placeholder = { Text("Ohatra: Jiro / Rano / Saran-dalana") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = amountText,
          onValueChange = { input -> amountText = input.filter { it.isDigit() } },
          label = { Text("Vola mivoaka (Ar) *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = category,
          onValueChange = { category = it },
          label = { Text("Sokajy") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(title, amount, category) },
        enabled = title.isNotBlank() && amount > 0L,
      ) {
        Text("Tehirizo")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Aoka ihany") }
    },
  )
}

private fun computePeriodBounds(
  period: ReportPeriod,
  offset: Int,
): Triple<Long, Long, String> {
  val cal = Calendar.getInstance()
  when (period) {
    ReportPeriod.ANDRO -> cal.add(Calendar.DAY_OF_YEAR, offset)
    ReportPeriod.VOLANA -> cal.add(Calendar.MONTH, offset)
    ReportPeriod.TAONA -> cal.add(Calendar.YEAR, offset)
  }

  val startCal = (cal.clone() as Calendar).apply {
    when (period) {
      ReportPeriod.ANDRO -> Unit
      ReportPeriod.VOLANA -> set(Calendar.DAY_OF_MONTH, 1)
      ReportPeriod.TAONA -> set(Calendar.DAY_OF_YEAR, 1)
    }
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }

  val endCal = (cal.clone() as Calendar).apply {
    when (period) {
      ReportPeriod.ANDRO -> Unit
      ReportPeriod.VOLANA -> set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
      ReportPeriod.TAONA -> set(Calendar.DAY_OF_YEAR, getActualMaximum(Calendar.DAY_OF_YEAR))
    }
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
  }

  val locale = Locale("mg", "MG")
  val label =
    when (period) {
      ReportPeriod.ANDRO -> SimpleDateFormat("EEEE dd MMMM yyyy", locale).format(startCal.time)
        .replaceFirstChar { it.uppercase() }
      ReportPeriod.VOLANA -> SimpleDateFormat("MMMM yyyy", locale).format(startCal.time)
        .replaceFirstChar { it.uppercase() }
      ReportPeriod.TAONA -> SimpleDateFormat("yyyy", locale).format(startCal.time)
    }

  return Triple(startCal.timeInMillis, endCal.timeInMillis, label)
}
