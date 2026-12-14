package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CustomerEntity
import com.example.data.CustomerWithTransactions
import com.example.ui.TsenakelyUiState
import com.example.ui.theme.LowStockAmber
import com.example.ui.theme.MonoFontFamily
import com.example.util.TsenakelyFormat

@Composable
fun TrosaScreen(
  uiState: TsenakelyUiState,
  onSaveCustomer: (name: String, phone: String, note: String) -> Unit,
  onRecordPayment: (customerId: Long, amountAr: Long, note: String) -> Unit,
  onAddManualDebt: (customerId: Long, amountAr: Long, note: String) -> Unit,
  onDeleteCustomer: (CustomerEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedFilter by remember { mutableStateOf("Rehetra") }
  var showAddCustomer by remember { mutableStateOf(false) }
  var paymentTarget by remember { mutableStateOf<CustomerWithTransactions?>(null) }
  var debtTarget by remember { mutableStateOf<CustomerWithTransactions?>(null) }
  var deleteTarget by remember { mutableStateOf<CustomerEntity?>(null) }

  val filteredCustomers =
    remember(uiState.customers, searchQuery, selectedFilter) {
      uiState.customers.filter { cw ->
        val matchesFilter =
          when (selectedFilter) {
            "Misy trosa" -> cw.balanceAr > 0L
            "Voaloa" -> cw.balanceAr == 0L
            else -> true
          }
        val matchesQuery =
          searchQuery.isBlank() ||
            cw.customer.name.contains(searchQuery, ignoreCase = true) ||
            cw.customer.phone.contains(searchQuery, ignoreCase = true)
        matchesFilter && matchesQuery
      }
    }

  if (showAddCustomer) {
    AddCustomerDialog(
      onConfirm = { name, phone, note ->
        onSaveCustomer(name, phone, note)
        showAddCustomer = false
      },
      onDismiss = { showAddCustomer = false },
    )
  }

  paymentTarget?.let { cw ->
    DebtAmountDialog(
      title = "Fandoavana trosa (${cw.customer.name})",
      amountLabel = "Vola aloa (Ar)",
      defaultAmount = cw.balanceAr.takeIf { it > 0L }?.toString().orEmpty(),
      confirmLabel = "Voaray ny vola",
      onConfirm = { amt, note ->
        onRecordPayment(cw.customer.id, amt, note)
        paymentTarget = null
      },
      onDismiss = { paymentTarget = null },
    )
  }

  debtTarget?.let { cw ->
    DebtAmountDialog(
      title = "Trosa vaovao (${cw.customer.name})",
      amountLabel = "Sandan'ny trosa (Ar)",
      defaultAmount = "",
      confirmLabel = "Ampidiro ny trosa",
      onConfirm = { amt, note ->
        onAddManualDebt(cw.customer.id, amt, note)
        debtTarget = null
      },
      onDismiss = { debtTarget = null },
    )
  }

  deleteTarget?.let { cust ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Hamafa mpanjifa?") },
      text = { Text("Hofafana ao amin'ny karnety trosa ve i ${cust.name}?") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteCustomer(cust)
            deleteTarget = null
          }
        ) {
          Text("Fafao", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("Aoka ihany") }
      },
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAddCustomer = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("add_customer_fab"),
      ) {
        Icon(Icons.Rounded.PersonAdd, contentDescription = "Hanampy mpanjifa")
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(text = "Karnety Trosa", style = MaterialTheme.typography.headlineMedium)

      // Top summary card matching Screenshot 2
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Trosa mbola tsy voaloa",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
              text = TsenakelyFormat.formatAriary(uiState.totalUnpaidDebtAr),
              style = MaterialTheme.typography.headlineMedium,
              fontFamily = MonoFontFamily,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
          ) {
            Text(
              text = "${uiState.customers.size} mpanjifa",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
        }
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Hitady anaran'ny mpanjifa...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Rehetra", "Misy trosa", "Voaloa").forEach { chip ->
          FilterChip(
            selected = selectedFilter == chip,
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

      if (filteredCustomers.isEmpty()) {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.tsenakely_shop_banner_1797232618176),
              contentDescription = "Karnety Trosa Tsenakely",
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.fillMaxWidth().height(165.dp).clip(RoundedCornerShape(16.dp)),
            )
            Text(
              text =
                if (uiState.customers.isEmpty()) "Mbola tsy misy karnety trosa"
                else "Tsy misy mpanjifa hita",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "Soraty eto ny mpanjifa maka entana trosa mba tsy ho hadino ny kaonty sy ny fandoavana.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Button(
              onClick = { showAddCustomer = true },
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_first_customer_button"),
            ) {
              Text("Hanampy mpanjifa voalohany")
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 88.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(filteredCustomers, key = { it.customer.id }) { cw ->
            CustomerDebtCard(
              cw = cw,
              onRecordPayment = { paymentTarget = cw },
              onAddDebt = { debtTarget = cw },
              onDelete = { deleteTarget = cw.customer },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CustomerDebtCard(
  cw: CustomerWithTransactions,
  onRecordPayment: () -> Unit,
  onAddDebt: () -> Unit,
  onDelete: () -> Unit,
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
          Text(text = cw.customer.name, style = MaterialTheme.typography.titleMedium)
          if (cw.customer.phone.isNotBlank()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Phone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = cw.customer.phone,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = TsenakelyFormat.formatAriary(cw.balanceAr),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            color =
              if (cw.balanceAr > 0L) LowStockAmber
              else MaterialTheme.colorScheme.primary,
          )
          Text(
            text = if (cw.balanceAr > 0L) "Misy trosa" else "Voaloa daholo",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = onAddDebt,
          modifier = Modifier.weight(1f).height(44.dp),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Trosa")
        }

        Button(
          onClick = onRecordPayment,
          enabled = cw.balanceAr > 0L,
          modifier = Modifier.weight(1f).height(44.dp),
        ) {
          Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Mandoa")
        }

        IconButton(onClick = onDelete) {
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

@Composable
private fun AddCustomerDialog(
  onConfirm: (name: String, phone: String, note: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Hanampy mpanjifa") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Anaran'ny mpanjifa *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("customer_name_input"),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Finday (tsy voatery)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Fanamarihana") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(name, phone, note) },
        enabled = name.isNotBlank(),
        modifier = Modifier.testTag("save_customer_button"),
      ) {
        Text("Tehirizo")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Aoka ihany") }
    },
  )
}

@Composable
private fun DebtAmountDialog(
  title: String,
  amountLabel: String,
  defaultAmount: String,
  confirmLabel: String,
  onConfirm: (Long, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var amountText by remember { mutableStateOf(defaultAmount) }
  var note by remember { mutableStateOf("") }
  val amount = amountText.toLongOrNull() ?: 0L

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = amountText,
          onValueChange = { input -> amountText = input.filter { it.isDigit() } },
          label = { Text(amountLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Fanamarihana (tsy voatery)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(onClick = { onConfirm(amount, note) }, enabled = amount > 0L) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Aoka ihany") }
    },
  )
}
