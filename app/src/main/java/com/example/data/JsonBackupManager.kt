package com.example.data

import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject

data class JsonImportSummary(
  val productsImported: Int,
  val salesImported: Int,
  val customersImported: Int,
  val expensesImported: Int,
) {
  val totalItems: Int
    get() = productsImported + salesImported + customersImported + expensesImported
}

/**
 * Tolerant JSON Backup Manager supporting both current Tsenakely backups and legacy
 * com.tsenakely.shop JSON tahiry exports with varying field names.
 */
object JsonBackupManager {

  suspend fun exportToJson(
    database: TsenakelyDatabase,
    shopSettings: ShopSettings,
  ): String {
    val products = database.productDao().getAllProducts()
    val sales = database.saleDao().getAllSalesWithItems()
    val customers = database.customerDao().getAllCustomersWithTransactions()
    val expenses = database.expenseDao().getAllExpenses()

    val root = JSONObject()
    root.put("app", "Tsenakely")
    root.put("version", 2)
    root.put("exportedAtMillis", System.currentTimeMillis())

    val settingsJson =
      JSONObject().apply {
        put("shopName", shopSettings.shopName)
        put("shopPhone", shopSettings.shopPhone)
        put("shopAddress", shopSettings.shopAddress)
        put("printerName", shopSettings.printerName)
        put("printerAddress", shopSettings.printerAddress)
        put("licenseKey", shopSettings.licenseKey)
      }
    root.put("shopSettings", settingsJson)

    val productsArr = JSONArray()
    products.forEach { p ->
      productsArr.put(
        JSONObject().apply {
          put("id", p.id)
          put("name", p.name)
          put("code", p.code)
          put("priceAr", p.priceAr)
          put("costPriceAr", p.costPriceAr)
          put("stockQty", p.stockQty)
          put("unit", p.unit)
          put("lowStockThreshold", p.lowStockThreshold)
          put("category", p.category)
          put("createdAtMillis", p.createdAtMillis)
        }
      )
    }
    root.put("products", productsArr)

    val salesArr = JSONArray()
    sales.forEach { sw ->
      val s = sw.sale
      val itemsArr = JSONArray()
      sw.items.forEach { item ->
        itemsArr.put(
          JSONObject().apply {
            put("productId", item.productId)
            put("productName", item.productName)
            put("productCode", item.productCode)
            put("unitPriceAr", item.unitPriceAr)
            put("unitCostAr", item.unitCostAr)
            put("quantity", item.quantity)
            put("subtotalAr", item.subtotalAr)
          }
        )
      }
      salesArr.put(
        JSONObject().apply {
          put("receiptNumber", s.receiptNumber)
          put("totalAr", s.totalAr)
          put("totalCostAr", s.totalCostAr)
          put("paidAr", s.paidAr)
          put("changeAr", s.changeAr)
          put("paymentMethod", s.paymentMethod)
          put("customerName", s.customerName)
          put("itemCount", s.itemCount)
          put("summaryText", s.summaryText)
          put("createdAtMillis", s.createdAtMillis)
          put("items", itemsArr)
        }
      )
    }
    root.put("sales", salesArr)

    val customersArr = JSONArray()
    customers.forEach { cw ->
      val txArr = JSONArray()
      cw.transactions.forEach { tx ->
        txArr.put(
          JSONObject().apply {
            put("type", tx.type)
            put("amountAr", tx.amountAr)
            put("note", tx.note)
            put("createdAtMillis", tx.createdAtMillis)
          }
        )
      }
      customersArr.put(
        JSONObject().apply {
          put("name", cw.customer.name)
          put("phone", cw.customer.phone)
          put("note", cw.customer.note)
          put("createdAtMillis", cw.customer.createdAtMillis)
          put("transactions", txArr)
        }
      )
    }
    root.put("customers", customersArr)

    val expensesArr = JSONArray()
    expenses.forEach { ex ->
      expensesArr.put(
        JSONObject().apply {
          put("title", ex.title)
          put("amountAr", ex.amountAr)
          put("category", ex.category)
          put("createdAtMillis", ex.createdAtMillis)
        }
      )
    }
    root.put("expenses", expensesArr)

    return root.toString(2)
  }

  suspend fun importFromJson(
    jsonString: String,
    database: TsenakelyDatabase,
    prefsRepository: ShopPreferencesRepository? = null,
  ): JsonImportSummary {
    val trimmed = jsonString.trim()
    require(trimmed.isNotEmpty()) { "Tsy misy angona ao amin'ny rakitra JSON" }

    val root: JSONObject =
      if (trimmed.startsWith("[")) {
        JSONObject().put("products", JSONArray(trimmed))
      } else {
        JSONObject(trimmed)
      }

    // Optional inner "data" wrapper in some backups
    val payload = root.optJSONObject("data") ?: root

    val productDao = database.productDao()
    val saleDao = database.saleDao()
    val customerDao = database.customerDao()
    val expenseDao = database.expenseDao()

    var productsCount = 0
    var salesCount = 0
    var customersCount = 0
    var expensesCount = 0

    // Optional settings restore
    val settingsObj =
      payload.optFirstObject("shopSettings", "settings", "tsena", "shop", "config")
    if (settingsObj != null && prefsRepository != null) {
      val name = settingsObj.optFirstString("shopName", "name", "anarana", "tsenaName")
      val phone = settingsObj.optFirstString("shopPhone", "phone", "finday", "tel")
      val address = settingsObj.optFirstString("shopAddress", "address", "adiresy", "toerana")
      if (name.isNotBlank() || phone.isNotBlank()) {
        prefsRepository.updateShopProfile(name.ifBlank { "Tsenakely" }, phone, address)
      }
      val license = settingsObj.optFirstString("licenseKey", "license", "lisansa")
      if (license.isNotBlank()) {
        prefsRepository.restoreLicenseFromBackup(license)
      }
    }

    database.withTransaction {
      // 1. Products (Entana / Tahiry)
      val productsArray =
        payload.optFirstArray("products", "entana", "items", "tahiry", "catalog", "articles")
      if (productsArray != null) {
        for (i in 0 until productsArray.length()) {
          val obj = productsArray.optJSONObject(i) ?: continue
          val name =
            obj.optFirstString("name", "anarana", "productName", "title", "label").trim()
          if (name.isBlank()) continue
          val rawCode =
            obj.optFirstString("code", "kaody", "qrCode", "barcode", "sku", "qr").trim()
          val code = rawCode.ifBlank { "TSK-${100 + i}" }
          val priceAr =
            obj.optFirstLong(
              "priceAr",
              "sellPrice",
              "sellingPrice",
              "amidy",
              "vidyAmidy",
              "price",
              "prixVente",
            )
          val costAr =
            obj.optFirstLong(
              "costPriceAr",
              "costPrice",
              "purchasePrice",
              "nividianana",
              "vidyNividianana",
              "buyPrice",
              "cost",
              "prixAchat",
            )
          val stockQty =
            obj.optFirstInt(
              "stockQty",
              "stock",
              "tahiry",
              "quantity",
              "qty",
              "isa",
              "sisa",
            )
          val unit =
            obj.optFirstString("unit", "fandrefesana", "unite").ifBlank { "isa" }
          val lowStock =
            obj.optFirstInt(
              "lowStockThreshold",
              "minStock",
              "fampitandremana",
              "alertThreshold",
              "threshold",
            ).let { if (it > 0) it else 5 }
          val category =
            obj.optFirstString("category", "sokajy", "categorie").ifBlank { "Hafa" }
          val created =
            obj.optFirstLong("createdAtMillis", "createdAt", "timestamp", "dateMillis")
              .let { if (it > 0L) it else System.currentTimeMillis() }

          val existing =
            (if (rawCode.isNotBlank()) productDao.findByCode(code) else null)
              ?: productDao.findByName(name)
          if (existing != null) {
            productDao.updateProduct(
              existing.copy(
                name = name,
                code = code,
                priceAr = priceAr,
                costPriceAr = costAr,
                stockQty = stockQty.coerceAtLeast(0),
                unit = unit,
                lowStockThreshold = lowStock,
                category = category,
              )
            )
          } else {
            productDao.insertProduct(
              ProductEntity(
                name = name,
                code = code,
                priceAr = priceAr,
                costPriceAr = costAr,
                stockQty = stockQty.coerceAtLeast(0),
                unit = unit,
                lowStockThreshold = lowStock,
                category = category,
                createdAtMillis = created,
              )
            )
          }
          productsCount++
        }
      }

      // 2. Customers & Trosa (Karnety Trosa)
      val customersArray =
        payload.optFirstArray("customers", "trosa", "credits", "mpanjifa", "clients", "debts")
      if (customersArray != null) {
        for (i in 0 until customersArray.length()) {
          val obj = customersArray.optJSONObject(i) ?: continue
          val name =
            obj.optFirstString("name", "anarana", "customerName", "clientName").trim()
          if (name.isBlank()) continue
          val phone = obj.optFirstString("phone", "finday", "tel", "telephone")
          val note = obj.optFirstString("note", "fanamarihana")
          val created =
            obj.optFirstLong("createdAtMillis", "createdAt", "timestamp")
              .let { if (it > 0L) it else System.currentTimeMillis() }

          val existingCustomer = customerDao.findByName(name)
          val customerId =
            existingCustomer?.id
              ?: customerDao.insertCustomer(
                CustomerEntity(
                  name = name,
                  phone = phone,
                  note = note,
                  createdAtMillis = created,
                )
              )

          val txArray = obj.optFirstArray("transactions", "history", "movements")
          if (txArray != null) {
            for (j in 0 until txArray.length()) {
              val tx = txArray.optJSONObject(j) ?: continue
              val amount = tx.optFirstLong("amountAr", "amount", "vola", "montant")
              if (amount <= 0L) continue
              val rawType = tx.optFirstString("type", "karazany").uppercase()
              val type =
                if (rawType.contains("PAY") || rawType.contains("VOALOA") || rawType.contains("REMB")) {
                  "PAYMENT"
                } else {
                  "TROSA"
                }
              val txNote = tx.optFirstString("note", "description", "fanamarihana")
              val txTime =
                tx.optFirstLong("createdAtMillis", "createdAt", "timestamp")
                  .let { if (it > 0L) it else created }
              customerDao.insertDebtTransaction(
                DebtTransactionEntity(
                  customerId = customerId,
                  type = type,
                  amountAr = amount,
                  note = txNote,
                  createdAtMillis = txTime,
                )
              )
            }
          } else {
            // Legacy flat debt balance field
            val balance =
              obj.optFirstLong("balanceAr", "balance", "debt", "trosa", "amount", "totalDebt")
            if (balance > 0L && existingCustomer == null) {
              customerDao.insertDebtTransaction(
                DebtTransactionEntity(
                  customerId = customerId,
                  type = "TROSA",
                  amountAr = balance,
                  note = "Trosa avy amin'ny tahiry JSON",
                  createdAtMillis = created,
                )
              )
            }
          }
          customersCount++
        }
      }

      // 3. Sales (Varotra)
      val salesArray =
        payload.optFirstArray("sales", "varotra", "salesHistory", "transactions", "ventes")
      if (salesArray != null) {
        for (i in 0 until salesArray.length()) {
          val obj = salesArray.optJSONObject(i) ?: continue
          val totalAr = obj.optFirstLong("totalAr", "total", "totalAmount", "amount", "montant")
          if (totalAr <= 0L) continue
          val costAr = obj.optFirstLong("totalCostAr", "costAr", "totalCost", "cost")
          val paidAr =
            obj.optFirstLong("paidAr", "paid", "volaOmena").let { if (it > 0L) it else totalAr }
          val changeAr = obj.optFirstLong("changeAr", "change", "sisa")
          val created =
            obj.optFirstLong("createdAtMillis", "createdAt", "timestamp", "dateMillis")
              .let { if (it > 0L) it else System.currentTimeMillis() }
          val receiptNumber =
            obj.optFirstString("receiptNumber", "receipt", "rosia", "id")
              .ifBlank { "TSN-IMP-${i + 1}" }
          val paymentMethod =
            obj.optFirstString("paymentMethod", "method", "mode")
              .uppercase()
              .let { if (it.contains("TROSA") || it.contains("CREDIT")) "TROSA" else "CASH" }
          val customerName = obj.optFirstString("customerName", "mpanjifa", "client")

          val itemsArr = obj.optFirstArray("items", "entana", "products", "lines")
          val parsedItems = mutableListOf<SaleItemEntity>()
          if (itemsArr != null) {
            for (j in 0 until itemsArr.length()) {
              val itemObj = itemsArr.optJSONObject(j) ?: continue
              val pName =
                itemObj.optFirstString("productName", "name", "anarana").ifBlank { "Entana" }
              val pCode = itemObj.optFirstString("productCode", "code", "kaody")
              val qty = itemObj.optFirstInt("quantity", "qty", "isa").coerceAtLeast(1)
              val uPrice =
                itemObj.optFirstLong("unitPriceAr", "unitPrice", "price", "amidy")
              val uCost =
                itemObj.optFirstLong("unitCostAr", "unitCost", "cost", "nividianana")
              val sub =
                itemObj.optFirstLong("subtotalAr", "subtotal", "total")
                  .let { if (it > 0L) it else uPrice * qty }
              parsedItems.add(
                SaleItemEntity(
                  saleId = 0L,
                  productId = itemObj.optFirstLong("productId"),
                  productName = pName,
                  productCode = pCode,
                  unitPriceAr = uPrice,
                  unitCostAr = uCost,
                  quantity = qty,
                  subtotalAr = sub,
                )
              )
            }
          }

          val summary =
            obj.optFirstString("summaryText", "summary", "description")
              .ifBlank {
                if (parsedItems.isNotEmpty()) {
                  parsedItems.joinToString(", ") { "${it.productName} x${it.quantity}" }
                } else {
                  "Varotra JSON ($receiptNumber)"
                }
              }
          val itemCount =
            obj.optFirstInt("itemCount", "count")
              .let { if (it > 0) it else parsedItems.sumOf { item -> item.quantity }.coerceAtLeast(1) }

          val insertedSaleId =
            saleDao.insertSale(
              SaleEntity(
                receiptNumber = receiptNumber,
                totalAr = totalAr,
                totalCostAr = costAr,
                paidAr = paidAr,
                changeAr = changeAr,
                paymentMethod = paymentMethod,
                customerName = customerName,
                itemCount = itemCount,
                summaryText = summary,
                createdAtMillis = created,
              )
            )
          if (parsedItems.isNotEmpty()) {
            saleDao.insertSaleItems(parsedItems.map { it.copy(saleId = insertedSaleId) })
          }
          salesCount++
        }
      }

      // 4. Expenses (Fandaniana)
      val expensesArray =
        payload.optFirstArray("expenses", "fandaniana", "depenses", "charges")
      if (expensesArray != null) {
        for (i in 0 until expensesArray.length()) {
          val obj = expensesArray.optJSONObject(i) ?: continue
          val title =
            obj.optFirstString("title", "name", "anarana", "description", "label").trim()
          val amount = obj.optFirstLong("amountAr", "amount", "vola", "montant")
          if (title.isBlank() || amount <= 0L) continue
          val category =
            obj.optFirstString("category", "sokajy").ifBlank { "Fandaniana" }
          val created =
            obj.optFirstLong("createdAtMillis", "createdAt", "timestamp")
              .let { if (it > 0L) it else System.currentTimeMillis() }
          expenseDao.insertExpense(
            ExpenseEntity(
              title = title,
              amountAr = amount,
              category = category,
              createdAtMillis = created,
            )
          )
          expensesCount++
        }
      }
    }

    return JsonImportSummary(
      productsImported = productsCount,
      salesImported = salesCount,
      customersImported = customersCount,
      expensesImported = expensesCount,
    )
  }

  private fun JSONObject.optFirstObject(vararg keys: String): JSONObject? {
    for (k in keys) {
      val obj = optJSONObject(k)
      if (obj != null) return obj
    }
    return null
  }

  private fun JSONObject.optFirstArray(vararg keys: String): JSONArray? {
    for (k in keys) {
      val arr = optJSONArray(k)
      if (arr != null) return arr
    }
    return null
  }

  private fun JSONObject.optFirstString(vararg keys: String): String {
    for (k in keys) {
      if (has(k) && !isNull(k)) {
        val v = optString(k, "").trim()
        if (v.isNotEmpty() && v != "null") return v
      }
    }
    return ""
  }

  private fun JSONObject.optFirstLong(vararg keys: String): Long {
    for (k in keys) {
      if (has(k) && !isNull(k)) {
        val raw = opt(k)
        when (raw) {
          is Number -> return raw.toLong()
          is String -> raw.trim().replace(" ", "").toDoubleOrNull()?.let { return it.toLong() }
        }
      }
    }
    return 0L
  }

  private fun JSONObject.optFirstInt(vararg keys: String): Int {
    return optFirstLong(*keys).toInt()
  }
}
