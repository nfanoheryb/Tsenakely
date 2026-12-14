package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CartItem
import com.example.data.CustomerEntity
import com.example.data.CustomerWithTransactions
import com.example.data.DeleteSaleResult
import com.example.data.ExpenseEntity
import com.example.data.JsonBackupManager
import com.example.data.ProductEntity
import com.example.data.SaleWithItems
import com.example.data.ShopPreferencesRepository
import com.example.data.ShopSettings
import com.example.data.TsenakelyDatabase
import com.example.data.TsenakelyRepository
import com.example.util.BluetoothReceiptPrinter
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainNavTab {
  VAROTRA,
  TAHIRY,
  TROSA,
  TATITRA,
}

enum class TatitraSubTab {
  VAROTRA,
  ISAN_JATO,
  FANDANIANA,
  LISANSA_TSENA,
}

enum class ReportPeriod {
  ANDRO,
  VOLANA,
  TAONA,
}

data class TsenakelyUiState(
  val products: List<ProductEntity> = emptyList(),
  val sales: List<SaleWithItems> = emptyList(),
  val customers: List<CustomerWithTransactions> = emptyList(),
  val expenses: List<ExpenseEntity> = emptyList(),
  val shopSettings: ShopSettings = ShopSettings(),
  val cartItems: List<CartItem> = emptyList(),
  val activeReceipt: SaleWithItems? = null,
  val snackbarMessage: String? = null,
  val isPrinting: Boolean = false,
) {
  val cartTotalAr: Long
    get() = cartItems.sumOf { it.subtotalAr }

  val cartCount: Int
    get() = cartItems.sumOf { it.quantity }

  val outOfStockCount: Int
    get() = products.count { it.isOutOfStock }

  val lowStockCount: Int
    get() = products.count { it.isLowStock }

  val alertStockCount: Int
    get() = outOfStockCount + lowStockCount

  val totalInventoryValueAr: Long
    get() = products.sumOf { it.priceAr * it.stockQty.coerceAtLeast(0) }

  val totalUnpaidDebtAr: Long
    get() = customers.sumOf { it.balanceAr }

  val todayRevenueAr: Long
    get() {
      val startOfDay = startOfTodayMillis()
      return sales.filter { it.sale.createdAtMillis >= startOfDay }.sumOf { it.sale.totalAr }
    }

  val todaySalesCount: Int
    get() {
      val startOfDay = startOfTodayMillis()
      return sales.count { it.sale.createdAtMillis >= startOfDay }
    }

  private fun startOfTodayMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
  }
}

class TsenakelyViewModel @JvmOverloads constructor(
  application: Application,
) : AndroidViewModel(application) {
  private val database = TsenakelyDatabase.getInstance(application)
  private val repository = TsenakelyRepository(database)
  private val prefsRepository = ShopPreferencesRepository(application)

  private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
  private val _activeReceipt = MutableStateFlow<SaleWithItems?>(null)
  private val _snackbarMessage = MutableStateFlow<String?>(null)
  private val _isPrinting = MutableStateFlow(false)

  private val _selectedTab = MutableStateFlow(MainNavTab.VAROTRA)
  val selectedTab: StateFlow<MainNavTab> = _selectedTab.asStateFlow()

  private val _tatitraSubTab = MutableStateFlow(TatitraSubTab.VAROTRA)
  val tatitraSubTab: StateFlow<TatitraSubTab> = _tatitraSubTab.asStateFlow()

  private val _tahiryAlertFilterOnly = MutableStateFlow(false)
  val tahiryAlertFilterOnly: StateFlow<Boolean> = _tahiryAlertFilterOnly.asStateFlow()

  val uiState: StateFlow<TsenakelyUiState> =
    combine(
      repository.products,
      repository.salesWithItems,
      repository.customersWithTransactions,
      repository.expenses,
      prefsRepository.settingsFlow,
    ) { products, sales, customers, expenses, settings ->
      TsenakelyUiState(
        products = products,
        sales = sales,
        customers = customers,
        expenses = expenses,
        shopSettings = settings,
      )
    }
      .combine(_cart) { state, cart -> state.copy(cartItems = cart) }
      .combine(_activeReceipt) { state, receipt -> state.copy(activeReceipt = receipt) }
      .combine(_snackbarMessage) { state, message -> state.copy(snackbarMessage = message) }
      .combine(_isPrinting) { state, printing -> state.copy(isPrinting = printing) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TsenakelyUiState(),
      )

  fun selectTab(tab: MainNavTab) {
    _selectedTab.value = tab
  }

  fun openTahiryAlerts() {
    _tahiryAlertFilterOnly.value = true
    _selectedTab.value = MainNavTab.TAHIRY
  }

  fun clearTahiryAlertFilter() {
    _tahiryAlertFilterOnly.value = false
  }

  fun selectTatitraSubTab(subTab: TatitraSubTab) {
    _tatitraSubTab.value = subTab
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun showMessage(message: String) {
    _snackbarMessage.value = message
  }

  fun addToCart(product: ProductEntity) {
    _cart.update { current ->
      val existing = current.find { it.product.id == product.id }
      if (existing != null) {
        current.map {
          if (it.product.id == product.id) it.copy(quantity = it.quantity + 1) else it
        }
      } else {
        current + CartItem(product = product, quantity = 1)
      }
    }
  }

  fun decrementCartItem(productId: Long) {
    _cart.update { current ->
      current.mapNotNull { item ->
        if (item.product.id == productId) {
          if (item.quantity > 1) item.copy(quantity = item.quantity - 1) else null
        } else {
          item
        }
      }
    }
  }

  fun setCartItemQuantity(productId: Long, quantity: Int) {
    if (quantity <= 0) {
      removeCartItem(productId)
      return
    }
    _cart.update { current ->
      current.map { item ->
        if (item.product.id == productId) item.copy(quantity = quantity) else item
      }
    }
  }

  fun removeCartItem(productId: Long) {
    _cart.update { current -> current.filterNot { it.product.id == productId } }
  }

  fun clearCart() {
    _cart.value = emptyList()
  }

  fun handleScannedCodeForSale(code: String): ProductEntity? {
    val clean = code.trim()
    if (clean.isBlank()) return null
    val match = uiState.value.products.firstOrNull { it.code.equals(clean, ignoreCase = true) }
    if (match != null) {
      addToCart(match)
      showMessage("Voaray (+1): ${match.name}")
    }
    return match
  }

  fun completeSale(
    paidAr: Long,
    paymentMethod: String = "CASH",
    customer: CustomerEntity? = null,
  ) {
    val currentCart = _cart.value
    if (currentCart.isEmpty()) return
    viewModelScope.launch {
      try {
        val saleWithItems =
          repository.completeSale(
            cartItems = currentCart,
            paidAr = paidAr,
            paymentMethod = paymentMethod,
            customer = customer,
          )
        _cart.value = emptyList()
        _activeReceipt.value = saleWithItems
        showMessage("Voarakitra ny varotra ${saleWithItems.sale.receiptNumber}")
      } catch (e: Exception) {
        showMessage("Hadisoana: ${e.localizedMessage ?: "Tsy tontosa ny varotra"}")
      }
    }
  }

  fun completeQuickSale(description: String, amountAr: Long, paidAr: Long) {
    viewModelScope.launch {
      try {
        val saleWithItems = repository.completeQuickSale(description, amountAr, paidAr)
        _activeReceipt.value = saleWithItems
        showMessage("Voarakitra ny varotra tsotra ${saleWithItems.sale.receiptNumber}")
      } catch (e: Exception) {
        showMessage("Hadisoana: ${e.localizedMessage ?: "Tsy tontosa ny varotra"}")
      }
    }
  }

  fun openReceipt(saleWithItems: SaleWithItems) {
    _activeReceipt.value = saleWithItems
  }

  fun dismissReceipt() {
    _activeReceipt.value = null
  }

  fun saveProduct(
    id: Long = 0L,
    name: String,
    code: String,
    priceAr: Long,
    costPriceAr: Long,
    stockQty: Int,
    unit: String,
    lowStockThreshold: Int,
    category: String,
    alsoAddOneToCart: Boolean = false,
  ) {
    if (name.isBlank() || priceAr < 0L) return
    viewModelScope.launch {
      val finalCode =
        code.trim().ifBlank { "TSK-${(System.currentTimeMillis() % 100_000L)}" }
      val entity =
        ProductEntity(
          id = id,
          name = name.trim(),
          code = finalCode,
          priceAr = priceAr,
          costPriceAr = costPriceAr.coerceAtLeast(0L),
          stockQty = stockQty.coerceAtLeast(0),
          unit = unit.trim().ifBlank { "isa" },
          lowStockThreshold = lowStockThreshold.coerceAtLeast(1),
          category = category.trim().ifBlank { "Hafa" },
        )
      val savedId = repository.saveProduct(entity)
      if (alsoAddOneToCart) {
        addToCart(entity.copy(id = savedId))
      }
      showMessage("Voatahiry ny entana: ${name.trim()}")
    }
  }

  fun restockProduct(product: ProductEntity, addedQty: Int) {
    if (addedQty <= 0) return
    viewModelScope.launch {
      repository.adjustStock(product.id, addedQty)
      showMessage("Nampiana +$addedQty ${product.unit} ny tahiry ${product.name}")
    }
  }

  fun deleteProduct(product: ProductEntity) {
    viewModelScope.launch {
      repository.deleteProduct(product)
      removeCartItem(product.id)
      showMessage("Voafafa ny entana: ${product.name}")
    }
  }

  fun deleteSale(saleId: Long) {
    viewModelScope.launch {
      when (repository.deleteSaleIfWithin24Hours(saleId)) {
        DeleteSaleResult.Success ->
          showMessage("Voafafa ny varotra ary naverina ny tahiry")
        DeleteSaleResult.Expired24Hours ->
          showMessage("Tsy azo fafana intsony (dila 24 ora)")
        DeleteSaleResult.NotFound ->
          showMessage("Tsy hita ilay varotra")
      }
    }
  }

  fun saveCustomer(name: String, phone: String, note: String = "") {
    if (name.isBlank()) return
    viewModelScope.launch {
      repository.saveCustomer(name, phone, note)
      showMessage("Voatahiry ny mpanjifa: ${name.trim()}")
    }
  }

  fun recordDebtPayment(customerId: Long, amountAr: Long, note: String) {
    if (amountAr <= 0L) return
    viewModelScope.launch {
      repository.addDebtTransaction(
        customerId = customerId,
        type = "PAYMENT",
        amountAr = amountAr,
        note = note.ifBlank { "Fandoavana trosa" },
      )
      showMessage("Voarakitra ny fandoavana trosa")
    }
  }

  fun addManualDebt(customerId: Long, amountAr: Long, note: String) {
    if (amountAr <= 0L) return
    viewModelScope.launch {
      repository.addDebtTransaction(
        customerId = customerId,
        type = "TROSA",
        amountAr = amountAr,
        note = note.ifBlank { "Trosa vaovao" },
      )
      showMessage("Voarakitra ny trosa")
    }
  }

  fun deleteCustomer(customer: CustomerEntity) {
    viewModelScope.launch {
      repository.deleteCustomer(customer)
      showMessage("Voafafa ny mpanjifa ${customer.name}")
    }
  }

  fun addExpense(title: String, amountAr: Long, category: String = "Fandaniana") {
    if (title.isBlank() || amountAr <= 0L) return
    viewModelScope.launch {
      repository.addExpense(title, amountAr, category)
      showMessage("Voarakitra ny fandaniana: ${title.trim()}")
    }
  }

  fun deleteExpense(expense: ExpenseEntity) {
    viewModelScope.launch {
      repository.deleteExpense(expense)
      showMessage("Voafafa ny fandaniana")
    }
  }

  fun saveShopProfile(name: String, phone: String, address: String) {
    viewModelScope.launch {
      prefsRepository.updateShopProfile(name, phone, address)
      showMessage("Voatahiry ny mombamomba ny tsena")
    }
  }

  fun selectBluetoothPrinter(name: String, address: String) {
    viewModelScope.launch {
      prefsRepository.updateBluetoothPrinter(name, address)
      showMessage("Voafidy ny mpanonta: $name")
    }
  }

  fun ensureTrialStarted() {
    viewModelScope.launch { prefsRepository.ensureTrialStarted() }
  }

  fun saveLicenseKey(key: String) {
    viewModelScope.launch {
      when (val res = prefsRepository.activateLicenseKey(key)) {
        is com.example.util.LicenseActivationResult.Success -> {
          val usesLabel =
            if (res.parsed.maxUses >= 3) "3 fampiasana" else "indray ampiasaina"
          showMessage("Lisansa voamarina: ${res.parsed.plan.labelMg} ($usesLabel)")
        }
        com.example.util.LicenseActivationResult.AlreadyUsed ->
          showMessage("Efa nampiasaina teto amin'ity finday ity io kaody io")
        com.example.util.LicenseActivationResult.InvalidKey ->
          showMessage("Kaody tsy manankery na tsy mifanaraka amin'ity ID Mpanjifa ity")
      }
    }
  }

  fun printReceiptViaBluetooth(context: Context, saleWithItems: SaleWithItems) {
    val settings = uiState.value.shopSettings
    viewModelScope.launch {
      _isPrinting.value = true
      val result =
        BluetoothReceiptPrinter.printReceipt(
          context = context,
          printerAddress = settings.printerAddress,
          saleWithItems = saleWithItems,
          settings = settings,
        )
      _isPrinting.value = false
      result.fold(
        onSuccess = { showMessage("Tontosa ny fanontana rosia Bluetooth!") },
        onFailure = { err -> showMessage(err.message ?: "Tsy tafavoaka ny rosia Bluetooth") },
      )
    }
  }

  fun exportJsonToUri(context: Context, uri: Uri) {
    viewModelScope.launch {
      try {
        val json = JsonBackupManager.exportToJson(database, uiState.value.shopSettings)
        withContext(Dispatchers.IO) {
          context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(json.toByteArray(Charsets.UTF_8))
          } ?: error("Tsy afaka manoratra ao amin'ny rakitra")
        }
        showMessage("Voatahiry ny tahiry JSON!")
      } catch (e: Exception) {
        showMessage("Tsy nahomby ny fitahirizana JSON: ${e.localizedMessage ?: "Hadisoana"}")
      }
    }
  }

  fun importJsonFromUri(context: Context, uri: Uri) {
    viewModelScope.launch {
      try {
        val content =
          withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
              it.readText()
            } ?: error("Tsy afaka mamaky ny rakitra")
          }
        val summary = JsonBackupManager.importFromJson(content, database, prefsRepository)
        showMessage(
          "Tafiditra: ${summary.productsImported} entana, ${summary.salesImported} varotra, ${summary.customersImported} mpanjifa"
        )
      } catch (e: Exception) {
        showMessage("Tsy tafiditra ny JSON: ${e.localizedMessage ?: "Endrika tsy mety"}")
      }
    }
  }
}
