package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CartItem
import com.example.data.DeleteSaleResult
import com.example.data.ProductEntity
import com.example.data.SaleWithItems
import com.example.data.ShopPreferencesRepository
import com.example.data.ShopSettings
import com.example.data.TsenakelyDatabase
import com.example.data.TsenakelyRepository
import com.example.util.BluetoothReceiptPrinter
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainNavTab {
  VAROTRA,
  ENTANA,
  TATITRA,
}

enum class TatitraSubTab {
  FAMINTINANA,
  VAROTRA,
  LISANSA_TSENA,
}

data class TsenakelyUiState(
  val products: List<ProductEntity> = emptyList(),
  val sales: List<SaleWithItems> = emptyList(),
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

  val allTimeRevenueAr: Long
    get() = sales.sumOf { it.sale.totalAr }

  val lowStockProducts: List<ProductEntity>
    get() = products.filter { it.stockQty <= 5 }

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

  private val _tatitraSubTab = MutableStateFlow(TatitraSubTab.FAMINTINANA)
  val tatitraSubTab: StateFlow<TatitraSubTab> = _tatitraSubTab.asStateFlow()

  val uiState: StateFlow<TsenakelyUiState> =
    combine(
      repository.products,
      repository.salesWithItems,
      prefsRepository.settingsFlow,
      _cart,
      _activeReceipt,
    ) { products, sales, settings, cart, receipt ->
      TsenakelyUiState(
        products = products,
        sales = sales,
        shopSettings = settings,
        cartItems = cart,
        activeReceipt = receipt,
        snackbarMessage = _snackbarMessage.value,
        isPrinting = _isPrinting.value,
      )
    }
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

  fun completeSale(paidAr: Long) {
    val currentCart = _cart.value
    if (currentCart.isEmpty()) return
    viewModelScope.launch {
      try {
        val saleWithItems = repository.completeSale(currentCart, paidAr)
        _cart.value = emptyList()
        _activeReceipt.value = saleWithItems
        showMessage("Voarakitra ny varotra ${saleWithItems.sale.receiptNumber}")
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
    stockQty: Int,
    category: String,
    alsoAddOneToCart: Boolean = false,
  ) {
    if (name.isBlank() || priceAr < 0) return
    viewModelScope.launch {
      val finalCode =
        code.trim().ifBlank { "TSN-${(System.currentTimeMillis() % 1_000_000L)}" }
      val savedId =
        repository.saveProduct(
          ProductEntity(
            id = id,
            name = name.trim(),
            code = finalCode,
            priceAr = priceAr,
            stockQty = stockQty.coerceAtLeast(0),
            category = category.trim().ifBlank { "Ankapobeny" },
          )
        )
      if (alsoAddOneToCart) {
        addToCart(
          ProductEntity(
            id = savedId,
            name = name.trim(),
            code = finalCode,
            priceAr = priceAr,
            stockQty = stockQty.coerceAtLeast(0),
            category = category.trim().ifBlank { "Ankapobeny" },
          )
        )
      }
      showMessage("Voatahiry ny entana: ${name.trim()}")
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

  fun saveLicenseKey(key: String) {
    viewModelScope.launch {
      prefsRepository.updateLicenseKey(key)
      showMessage("Voatahiry ny kaody lisansa")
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
}
