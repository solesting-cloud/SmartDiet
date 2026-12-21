package com.spesasmart.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.spesasmart.app.SpesaSmartApp
import com.spesasmart.app.ai.AiClient
import com.spesasmart.app.ai.AiMediaPart
import com.spesasmart.app.ai.MediaHelper
import com.spesasmart.app.data.*
import com.spesasmart.app.domain.MealPlannerEngine
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.round

sealed class AiScanUiState {
    data object Idle : AiScanUiState()
    data class Loading(val message: String) : AiScanUiState()
    data class PreviewFridge(val items: List<FridgeScanItem>) : AiScanUiState()
    data class PreviewReceipt(val result: ReceiptScanResult) : AiScanUiState()
    data class PreviewFlyer(val result: FlyerScanResult) : AiScanUiState()
    data class PdfPagePicker(
        val uri: Uri,
        val pageCount: Int,
        val sizeMb: Double,
        val selectedPages: Set<Int>
    ) : AiScanUiState()
    data class Error(val message: String) : AiScanUiState()
}

data class MainUiState(
    val initialized: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val supermarkets: List<SupermarketEntity> = emptyList(),
    val household: List<HouseholdMemberEntity> = emptyList(),
    val ingredients: List<IngredientEntity> = emptyList(),
    val storePrices: List<StorePriceEntity> = emptyList(),
    val recipes: List<RecipeEntity> = emptyList(),
    val mealPlan: List<MealPlanEntity> = emptyList(),
    val shoppingList: List<ShoppingItemEntity> = emptyList(),
    val pantry: List<PantryItemEntity> = emptyList(),
    val flyerDeals: List<FlyerDealEntity> = emptyList(),
    val receipts: List<ReceiptEntity> = emptyList(),
    val aiState: AiScanUiState = AiScanUiState.Idle,
    val nutritionResults: List<NutritionInfo> = emptyList(),
    val nutritionLoading: Boolean = false,
    val nutritionError: String? = null,
    val testConnectionMsg: String? = null,
    val testConnectionBusy: Boolean = false,
    val recipeFilterOverride: String? = null
) {
    val activeStore: SupermarketEntity?
        get() = supermarkets.firstOrNull { it.id == settings.selectedSupermarketId }
            ?: supermarkets.firstOrNull()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SpesaSmartApp
    private val db = app.database
    private val prefs = app.prefs
    private val aiClient = AiClient()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            db.ensureSeeded()
            val stores = db.supermarketDao().getAll()
            val settings = prefs.getSettings()
            if (stores.isNotEmpty() && stores.none { it.id == settings.selectedSupermarketId }) {
                prefs.setSelectedStore(stores.first().id)
            }
            // Genera un menu iniziale alla prima apertura se vuoto
            if (db.mealPlanDao().getAll().isEmpty()) {
                val recipes = db.recipeDao().getAll()
                val members = db.householdDao().getAll()
                val refreshedSettings = prefs.getSettings()
                val plan = MealPlannerEngine.generateWeeklyPlan(recipes, members, refreshedSettings)
                db.mealPlanDao().insertAll(plan)
                rebuildShoppingListInternal()
            }
            _uiState.update { it.copy(initialized = true) }
        }

        // Observe Room + DataStore streams reactively
        viewModelScope.launch { prefs.settingsFlow.collect { s -> _uiState.update { it.copy(settings = s) } } }
        viewModelScope.launch { db.supermarketDao().observeAll().collect { l -> _uiState.update { it.copy(supermarkets = l) } } }
        viewModelScope.launch { db.householdDao().observeAll().collect { l -> _uiState.update { it.copy(household = l) } } }
        viewModelScope.launch { db.ingredientDao().observeAll().collect { l -> _uiState.update { it.copy(ingredients = l) } } }
        viewModelScope.launch { db.storePriceDao().observeAll().collect { l -> _uiState.update { it.copy(storePrices = l) } } }
        viewModelScope.launch { db.recipeDao().observeAll().collect { l -> _uiState.update { it.copy(recipes = l) } } }
        viewModelScope.launch { db.mealPlanDao().observeAll().collect { l -> _uiState.update { it.copy(mealPlan = l) } } }
        viewModelScope.launch { db.shoppingDao().observeAll().collect { l -> _uiState.update { it.copy(shoppingList = l) } } }
        viewModelScope.launch { db.pantryDao().observeAll().collect { l -> _uiState.update { it.copy(pantry = l) } } }
        viewModelScope.launch { db.flyerDealDao().observeAll().collect { l -> _uiState.update { it.copy(flyerDeals = l) } } }
        viewModelScope.launch { db.receiptDao().observeAll().collect { l -> _uiState.update { it.copy(receipts = l) } } }
    }

    private suspend fun emitMsg(msg: String) = _events.emit(msg)

    private suspend fun rebuildShoppingListInternal() {
        val plan = db.mealPlanDao().getAll()
        val recipes = db.recipeDao().getAll()
        val members = db.householdDao().getAll()
        val stores = db.supermarketDao().getAll()
        val settings = prefs.getSettings()
        val store = stores.firstOrNull { it.id == settings.selectedSupermarketId } ?: stores.firstOrNull() ?: return
        val ingredients = db.ingredientDao().getAll()
        val storePrices = db.storePriceDao().getAll()
        val deals = db.flyerDealDao().getAll()

        val generated = MealPlannerEngine.buildShoppingList(
            plan = plan,
            recipes = recipes,
            members = members,
            store = store,
            ingredients = ingredients,
            storePrices = storePrices,
            deals = deals
        )
        db.shoppingDao().clearGenerated()
        db.shoppingDao().insertAll(generated)
    }

    // ---------- WEEK & MEAL PLAN ----------
    fun regenerateWeek() {
        viewModelScope.launch {
            val recipes = db.recipeDao().getAll()
            val members = db.householdDao().getAll()
            val settings = prefs.getSettings()
            val plan = MealPlannerEngine.generateWeeklyPlan(recipes, members, settings)
            db.mealPlanDao().clearAll()
            db.mealPlanDao().insertAll(plan)
            rebuildShoppingListInternal()
            emitMsg("Menu settimanale rigenerato e lista aggiornata!")
        }
    }

    fun swapMeal(planItem: MealPlanEntity, newRecipeId: Long) {
        viewModelScope.launch {
            db.mealPlanDao().update(planItem.copy(recipeId = newRecipeId, cooked = false))
            rebuildShoppingListInternal()
            emitMsg("Pasto sostituito: totale e lista aggiornati.")
        }
    }

    fun toggleMealCooked(planItem: MealPlanEntity) {
        viewModelScope.launch {
            db.mealPlanDao().update(planItem.copy(cooked = !planItem.cooked))
        }
    }

    fun selectSupermarket(storeId: Long) {
        viewModelScope.launch {
            prefs.setSelectedStore(storeId)
            rebuildShoppingListInternal()
            val storeName = db.supermarketDao().getAll().firstOrNull { it.id == storeId }?.name ?: ""
            if (storeName.isNotEmpty()) emitMsg("Supermercato attivo: $storeName")
        }
    }

    // ---------- SHOPPING LIST ----------
    fun rebuildShoppingList() {
        viewModelScope.launch {
            rebuildShoppingListInternal()
            emitMsg("Lista della spesa aggiornata dal menu settimanale.")
        }
    }

    fun toggleShoppingChecked(item: ShoppingItemEntity) {
        viewModelScope.launch {
            db.shoppingDao().update(item.copy(isChecked = !item.isChecked))
        }
    }

    fun updateShoppingPrice(item: ShoppingItemEntity, newPrice: Double) {
        viewModelScope.launch {
            db.shoppingDao().update(item.copy(estimatedPrice = newPrice.coerceAtLeast(0.0)))
        }
    }

    fun addManualShoppingItem(name: String, qty: Double, unit: String, aisle: String, price: Double) {
        if (name.isBlank()) return
        viewModelScope.launch {
            db.shoppingDao().insert(
                ShoppingItemEntity(
                    name = name.trim(),
                    normalizedKey = normalizeIngredientKey(name),
                    aisle = aisle,
                    qty = qty.coerceAtLeast(0.1),
                    unit = unit.ifBlank { "pz" },
                    estimatedPrice = price.coerceAtLeast(0.0),
                    isManual = true
                )
            )
            emitMsg("Aggiunto \"$name\" alla lista.")
        }
    }

    fun deleteShoppingItem(item: ShoppingItemEntity) {
        viewModelScope.launch { db.shoppingDao().delete(item) }
    }

    fun clearCheckedShoppingItems() {
        viewModelScope.launch {
            db.shoppingDao().clearChecked()
            emitMsg("Voci spuntate rimosse.")
        }
    }

    // ---------- RECIPES ----------
    fun setRecipeFilterOverride(filter: String?) {
        _uiState.update { it.copy(recipeFilterOverride = filter) }
    }

    fun toggleFavoriteRecipe(recipe: RecipeEntity) {
        viewModelScope.launch {
            db.recipeDao().update(recipe.copy(favorite = !recipe.favorite))
        }
    }

    fun addCustomRecipe(
        title: String,
        cuisine: String,
        prepMinutes: Int,
        appliance: String,
        dietTags: List<String>,
        allergens: List<String>,
        ingredientsText: String,
        stepsText: String
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val ingList = ingredientsText.lines().mapNotNull { line ->
                val t = line.trim()
                if (t.isEmpty()) return@mapNotNull null
                val parts = t.split(",").map { it.trim() }
                val name = parts.getOrNull(0).orEmpty()
                if (name.isEmpty()) return@mapNotNull null
                val qty = parts.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull() ?: 1.0
                val unit = parts.getOrNull(2)?.ifEmpty { "pz" } ?: "pz"
                val aisle = parts.getOrNull(3)?.let { Aisles.normalize(it) } ?: Aisles.PANTRY
                RecipeIngredient(name, qty, unit, aisle)
            }.ifEmpty { listOf(RecipeIngredient("Ingredienti vari", 1.0, "pz", Aisles.PANTRY)) }

            val stepList = stepsText.lines().mapNotNull { line ->
                val t = line.trim()
                if (t.isEmpty()) null else RecipeStep(t, 0)
            }.ifEmpty { listOf(RecipeStep("Prepara e servi secondo le tue indicazioni.", 0)) }

            db.recipeDao().insert(
                RecipeEntity(
                    title = title.trim(),
                    cuisine = cuisine.trim().ifEmpty { "Casa" },
                    mealType = "TUTTI",
                    prepMinutes = prepMinutes.coerceIn(5, 240),
                    appliance = appliance,
                    servingsBase = 2,
                    dietTagsCsv = dietTags.joinToString(","),
                    allergensCsv = allergens.joinToString(","),
                    ingredientsJson = ingList.toJson(),
                    stepsJson = stepList.stepsToJson(),
                    isCustom = true
                )
            )
            emitMsg("Ricetta \"$title\" salvata!")
        }
    }

    fun deleteRecipe(recipe: RecipeEntity) {
        viewModelScope.launch {
            db.recipeDao().delete(recipe)
            emitMsg("Ricetta eliminata.")
        }
    }

    // ---------- PANTRY ----------
    fun addManualPantryItem(name: String, qty: String, aisle: String, urgency: String = "normale") {
        if (name.isBlank()) return
        viewModelScope.launch {
            db.pantryDao().insert(
                PantryItemEntity(
                    name = name.trim(),
                    normalizedKey = normalizeIngredientKey(name),
                    qtyText = qty.trim().ifEmpty { "1 pz" },
                    aisle = aisle,
                    urgency = urgency,
                    source = "MANUALE"
                )
            )
            emitMsg("Aggiunto \"$name\" in dispensa.")
        }
    }

    fun deletePantryItem(item: PantryItemEntity) {
        viewModelScope.launch { db.pantryDao().delete(item) }
    }

    fun clearPantry() {
        viewModelScope.launch {
            db.pantryDao().clearAll()
            emitMsg("Dispensa svuotata.")
        }
    }

    // ---------- DEALS & RECEIPTS ----------
    fun deleteFlyerDeal(deal: FlyerDealEntity) {
        viewModelScope.launch {
            db.flyerDealDao().delete(deal)
            rebuildShoppingListInternal()
        }
    }

    fun clearAllDeals() {
        viewModelScope.launch {
            db.flyerDealDao().clearAll()
            rebuildShoppingListInternal()
            emitMsg("Offerte volantino rimosse.")
        }
    }

    fun deleteReceipt(receipt: ReceiptEntity) {
        viewModelScope.launch { db.receiptDao().delete(receipt) }
    }

    // ---------- HOUSEHOLD & SUPERMARKETS ----------
    fun saveHouseholdMember(member: HouseholdMemberEntity) {
        viewModelScope.launch {
            if (member.id == 0L) db.householdDao().insert(member)
            else db.householdDao().update(member)
            rebuildShoppingListInternal()
            emitMsg("Profilo \"${member.name}\" salvato.")
        }
    }

    fun deleteHouseholdMember(member: HouseholdMemberEntity) {
        viewModelScope.launch {
            if (db.householdDao().count() <= 1) {
                emitMsg("Mantieni almeno una persona nel nucleo familiare.")
                return@launch
            }
            db.householdDao().delete(member)
            rebuildShoppingListInternal()
            emitMsg("Rimosso \"${member.name}\".")
        }
    }

    fun addOrUpdateSupermarket(store: SupermarketEntity) {
        viewModelScope.launch {
            if (store.id == 0L) {
                val id = db.supermarketDao().insert(store)
                // Popola stime base per la nuova catena
                val ings = db.ingredientDao().getAll()
                val prices = ings.map { ing ->
                    StorePriceEntity(
                        ingredientId = ing.id,
                        supermarketId = id,
                        pricePerUnit = round(ing.basePricePerUnit * store.priceMultiplier * 100.0) / 100.0,
                        source = "ESTIMATED"
                    )
                }
                db.storePriceDao().upsertAll(prices)
                emitMsg("Supermercato \"${store.name}\" aggiunto!")
            } else {
                db.supermarketDao().update(store)
                emitMsg("Supermercato \"${store.name}\" aggiornato!")
            }
        }
    }

    fun deleteSupermarket(store: SupermarketEntity) {
        viewModelScope.launch {
            if (db.supermarketDao().count() <= 1) {
                emitMsg("Mantieni almeno un supermercato.")
                return@launch
            }
            db.supermarketDao().delete(store)
            val current = prefs.getSettings().selectedSupermarketId
            if (current == store.id) {
                val next = db.supermarketDao().getAll().firstOrNull()
                if (next != null) prefs.setSelectedStore(next.id)
            }
            rebuildShoppingListInternal()
        }
    }

    fun updateManualStorePrice(ingredientId: Long, storeId: Long, newPricePerUnit: Double) {
        viewModelScope.launch {
            db.storePriceDao().upsert(
                StorePriceEntity(
                    ingredientId = ingredientId,
                    supermarketId = storeId,
                    pricePerUnit = newPricePerUnit.coerceAtLeast(0.0),
                    source = "RECEIPT",
                    updatedAt = System.currentTimeMillis()
                )
            )
            rebuildShoppingListInternal()
            emitMsg("Prezzo aggiornato nel listino personale.")
        }
    }

    fun saveKitchenPrefs(
        weeklyBudget: Double,
        maxWeekdayMinutes: Int,
        includeLunch: Boolean,
        includeDinner: Boolean,
        cookDays: Set<Int>,
        appliances: Set<String>
    ) {
        viewModelScope.launch {
            prefs.updateKitchenPrefs(
                weeklyBudget = weeklyBudget,
                maxWeekdayMinutes = maxWeekdayMinutes,
                includeLunch = includeLunch,
                includeDinner = includeDinner,
                cookDays = cookDays,
                appliances = appliances
            )
            emitMsg("Preferenze cucina salvate.")
        }
    }

    // ---------- AI SETTINGS ----------
    fun saveAiConfig(provider: AiProvider, geminiModel: String, anthropicModel: String, newKey: String?) {
        viewModelScope.launch {
            prefs.updateAiSettings(provider, geminiModel, anthropicModel)
            if (newKey != null) {
                prefs.saveApiKey(provider, newKey)
            }
            emitMsg("Impostazioni AI salvate sul dispositivo (chiave cifrata).")
        }
    }

    fun clearAiKey(provider: AiProvider) {
        viewModelScope.launch {
            prefs.saveApiKey(provider, "")
            emitMsg("API Key ${provider.label} rimossa.")
        }
    }

    suspend fun readDecryptedApiKey(provider: AiProvider): String = prefs.getApiKey(provider)

    fun testAiConnection(provider: AiProvider, model: String, candidateKey: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(testConnectionBusy = true, testConnectionMsg = null) }
            val key = if (!candidateKey.isNullOrBlank()) candidateKey.trim() else prefs.getApiKey(provider)
            val res = aiClient.testConnection(provider, model, key)
            _uiState.update {
                it.copy(
                    testConnectionBusy = false,
                    testConnectionMsg = res.fold(
                        onSuccess = { msg -> "OK: $msg" },
                        onFailure = { e -> "ERRORE: ${e.message ?: "sconosciuto"}" }
                    )
                )
            }
        }
    }

    // ---------- AI SCANNERS ----------
    fun resetAiState() {
        _uiState.update { it.copy(aiState = AiScanUiState.Idle) }
    }

    private suspend fun requireAiCredentials(): Triple<AiProvider, String, String>? {
        val settings = prefs.getSettings()
        val provider = settings.aiProvider
        val model = if (provider == AiProvider.GEMINI) settings.geminiModel else settings.anthropicModel
        val key = prefs.getApiKey(provider)
        if (key.isBlank()) {
            _uiState.update {
                it.copy(aiState = AiScanUiState.Error("Configura prima la tua API Key (${provider.label}) in Profilo → Motore AI."))
            }
            return null
        }
        return Triple(provider, model, key)
    }

    fun analyzeFridgeImage(uri: Uri) {
        viewModelScope.launch {
            val creds = requireAiCredentials() ?: return@launch
            _uiState.update { it.copy(aiState = AiScanUiState.Loading("Analisi foto frigo con ${creds.first.label}...")) }
            val bytesRes = runCatching { MediaHelper.loadCompressedJpeg(app, uri, maxSidePx = 1280, quality = 78) }
            if (bytesRes.isFailure) {
                _uiState.update { it.copy(aiState = AiScanUiState.Error("Errore lettura immagine: ${bytesRes.exceptionOrNull()?.message}")) }
                return@launch
            }
            val scanRes = aiClient.scanFridge(
                creds.first, creds.second, creds.third,
                listOf(AiMediaPart("image/jpeg", bytesRes.getOrThrow()))
            )
            scanRes.fold(
                onSuccess = { items ->
                    if (items.isEmpty()) {
                        _uiState.update { it.copy(aiState = AiScanUiState.Error("Nessun ingrediente riconosciuto. Prova una foto più luminosa.")) }
                    } else {
                        _uiState.update { it.copy(aiState = AiScanUiState.PreviewFridge(items)) }
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(aiState = AiScanUiState.Error(e.message ?: "Errore AI")) }
                }
            )
        }
    }

    fun updateFridgePreview(items: List<FridgeScanItem>) {
        _uiState.update { it.copy(aiState = AiScanUiState.PreviewFridge(items)) }
    }

    fun confirmFridgeScan(items: List<FridgeScanItem>) {
        viewModelScope.launch {
            val selected = items.filter { it.selected && it.name.isNotBlank() }
            if (selected.isNotEmpty()) {
                val entities = selected.map {
                    PantryItemEntity(
                        name = it.name.trim(),
                        normalizedKey = normalizeIngredientKey(it.name),
                        qtyText = it.qty.trim(),
                        aisle = it.aisle,
                        urgency = it.urgency,
                        source = "AI_FRIGO"
                    )
                }
                db.pantryDao().insertAll(entities)
            }
            _uiState.update { it.copy(aiState = AiScanUiState.Idle, recipeFilterOverride = "Dal frigo") }
            emitMsg("${selected.size} ingredienti salvati in dispensa!")
        }
    }

    fun analyzeReceiptImage(uri: Uri) {
        viewModelScope.launch {
            val creds = requireAiCredentials() ?: return@launch
            _uiState.update { it.copy(aiState = AiScanUiState.Loading("Lettura scontrino e prezzi con ${creds.first.label}...")) }
            val bytesRes = runCatching { MediaHelper.loadCompressedJpeg(app, uri, maxSidePx = 1480, quality = 85) }
            if (bytesRes.isFailure) {
                _uiState.update { it.copy(aiState = AiScanUiState.Error("Errore lettura immagine: ${bytesRes.exceptionOrNull()?.message}")) }
                return@launch
            }
            val knownStores = db.supermarketDao().getAll().map { it.name }
            val scanRes = aiClient.scanReceipt(
                creds.first, creds.second, creds.third,
                listOf(AiMediaPart("image/jpeg", bytesRes.getOrThrow())),
                knownStores
            )
            scanRes.fold(
                onSuccess = { result ->
                    if (result.items.isEmpty()) {
                        _uiState.update { it.copy(aiState = AiScanUiState.Error("Nessuna riga riconosciuta nello scontrino. Prova a fotografare più dritto e vicino.")) }
                    } else {
                        _uiState.update { it.copy(aiState = AiScanUiState.PreviewReceipt(result)) }
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(aiState = AiScanUiState.Error(e.message ?: "Errore AI")) }
                }
            )
        }
    }

    fun updateReceiptPreview(result: ReceiptScanResult) {
        _uiState.update { it.copy(aiState = AiScanUiState.PreviewReceipt(result)) }
    }

    fun confirmReceiptScan(result: ReceiptScanResult) {
        viewModelScope.launch {
            val selected = result.items.filter { it.selected && it.name.isNotBlank() && it.price > 0.0 }
            val allStores = db.supermarketDao().getAll()
            val matchedStore = allStores.firstOrNull {
                result.supermarketName.lowercase().contains(it.name.lowercase()) ||
                    it.name.lowercase().contains(result.supermarketName.lowercase())
            } ?: _uiState.value.activeStore ?: allStores.first()

            val ingList = db.ingredientDao().getAll().toMutableList()
            var updatedPricesCount = 0

            for (item in selected) {
                val nKey = normalizeIngredientKey(item.name)
                var ing = ingList.firstOrNull { it.normalizedKey == nKey }
                    ?: ingList.firstOrNull { it.normalizedKey.length >= 4 && (nKey.contains(it.normalizedKey) || it.normalizedKey.contains(nKey)) }

                val normalizedQty = when (item.unit.lowercase()) {
                    "kg" -> item.qty * 1000.0
                    "l", "lt", "litri", "litro" -> item.qty * 1000.0
                    else -> item.qty
                }.coerceAtLeast(0.1)

                val normalizedUnit = when (item.unit.lowercase()) {
                    "kg" -> "g"
                    "l", "lt", "litri", "litro" -> "ml"
                    else -> item.unit.lowercase()
                }

                val unitPrice = item.price / normalizedQty

                if (ing == null) {
                    val newIng = IngredientEntity(
                        name = item.name.trim(),
                        normalizedKey = nKey,
                        aisle = item.aisle,
                        defaultUnit = normalizedUnit,
                        basePricePerUnit = unitPrice
                    )
                    val newId = db.ingredientDao().insert(newIng)
                    ing = newIng.copy(id = newId)
                    ingList.add(ing)
                }

                // Se unità compatibile aggiorniamo il listino reale per quella catena
                val ingUnitNorm = when (ing.defaultUnit.lowercase()) {
                    "kg" -> "g"
                    "l", "lt" -> "ml"
                    else -> ing.defaultUnit.lowercase()
                }
                val finalUnitPrice = if (ingUnitNorm == normalizedUnit) {
                    unitPrice
                } else if (ingUnitNorm == "g" && normalizedUnit == "pz") {
                    item.price / (normalizedQty * 150.0)
                } else {
                    unitPrice
                }

                db.storePriceDao().upsert(
                    StorePriceEntity(
                        ingredientId = ing.id,
                        supermarketId = matchedStore.id,
                        pricePerUnit = finalUnitPrice,
                        source = "RECEIPT",
                        updatedAt = System.currentTimeMillis()
                    )
                )
                updatedPricesCount++
            }

            val arr = JSONArray()
            selected.forEach {
                arr.put(JSONObject().apply {
                    put("name", it.name)
                    put("qty", it.qty)
                    put("unit", it.unit)
                    put("price", it.price)
                })
            }
            db.receiptDao().insert(
                ReceiptEntity(
                    supermarketId = matchedStore.id,
                    supermarketName = matchedStore.name,
                    dateText = result.dateText.ifBlank { LocalDate.now().toString() },
                    totalAmount = selected.sumOf { it.price },
                    itemCount = selected.size,
                    itemsJson = arr.toString()
                )
            )
            rebuildShoppingListInternal()
            _uiState.update { it.copy(aiState = AiScanUiState.Idle) }
            emitMsg("Scontrino salvato: $updatedPricesCount prezzi reali aggiornati per ${matchedStore.name}!")
        }
    }

    fun prepareFlyerPdf(uri: Uri) {
        viewModelScope.launch {
            if (requireAiCredentials() == null) return@launch
            _uiState.update { it.copy(aiState = AiScanUiState.Loading("Lettura pagine PDF volantino...")) }
            val infoRes = runCatching { MediaHelper.getPdfInfoAndSize(app, uri) }
            infoRes.fold(
                onSuccess = { (pageCount, bytes) ->
                    val sizeMb = bytes.toDouble() / (1024.0 * 1024.0)
                    if (pageCount <= 4 && bytes < 3_800_000L) {
                        analyzeFlyerPdfDirect(uri)
                    } else {
                        val preselect = (0 until minOf(pageCount, 4)).toSet()
                        _uiState.update {
                            it.copy(
                                aiState = AiScanUiState.PdfPagePicker(
                                    uri = uri,
                                    pageCount = pageCount,
                                    sizeMb = sizeMb,
                                    selectedPages = preselect
                                )
                            )
                        }
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(aiState = AiScanUiState.Error("PDF non leggibile: ${e.message}")) }
                }
            )
        }
    }

    fun toggleFlyerPdfPage(pageIdx: Int) {
        val cur = _uiState.value.aiState
        if (cur !is AiScanUiState.PdfPagePicker) return
        val next = cur.selectedPages.toMutableSet()
        if (pageIdx in next) next.remove(pageIdx)
        else if (next.size < 6) next.add(pageIdx)
        _uiState.update { it.copy(aiState = cur.copy(selectedPages = next)) }
    }

    fun analyzeFlyerPdfDirect(uri: Uri) {
        viewModelScope.launch {
            val creds = requireAiCredentials() ?: return@launch
            _uiState.update { it.copy(aiState = AiScanUiState.Loading("Estrazione offerte volantino PDF...")) }
            val rawPdf = runCatching { MediaHelper.readRawPdfBytesIfSmall(app, uri, 3_800_000L) }.getOrNull()
            if (rawPdf == null) {
                _uiState.update { it.copy(aiState = AiScanUiState.Error("PDF oltre 3,8 MB: scegli le singole pagine dal selettore.")) }
                return@launch
            }
            val stores = db.supermarketDao().getAll().map { it.name }
            val hint = _uiState.value.activeStore?.name ?: stores.firstOrNull() ?: ""
            val res = aiClient.scanFlyer(
                creds.first, creds.second, creds.third,
                listOf(AiMediaPart("application/pdf", rawPdf)),
                stores, hint
            )
            handleFlyerResult(res)
        }
    }

    fun analyzeSelectedFlyerPdfPages(uri: Uri, pages: Set<Int>) {
        if (pages.isEmpty()) return
        viewModelScope.launch {
            val creds = requireAiCredentials() ?: return@launch
            _uiState.update { it.copy(aiState = AiScanUiState.Loading("Conversione e analisi di ${pages.size} pagine...")) }
            val jpegsRes = runCatching {
                MediaHelper.renderPdfPagesToJpeg(app, uri, pages.sorted(), maxSidePx = 1350, quality = 76)
            }
            if (jpegsRes.isFailure) {
                _uiState.update { it.copy(aiState = AiScanUiState.Error("Errore conversione pagine: ${jpegsRes.exceptionOrNull()?.message}")) }
                return@launch
            }
            val parts = jpegsRes.getOrThrow().map { AiMediaPart("image/jpeg", it) }
            val stores = db.supermarketDao().getAll().map { it.name }
            val hint = _uiState.value.activeStore?.name ?: stores.firstOrNull() ?: ""
            val res = aiClient.scanFlyer(creds.first, creds.second, creds.third, parts, stores, hint)
            handleFlyerResult(res)
        }
    }

    fun analyzeFlyerImage(uri: Uri) {
        viewModelScope.launch {
            val creds = requireAiCredentials() ?: return@launch
            _uiState.update { it.copy(aiState = AiScanUiState.Loading("Estrazione offerte dalla foto del volantino...")) }
            val bytesRes = runCatching { MediaHelper.loadCompressedJpeg(app, uri, maxSidePx = 1480, quality = 82) }
            if (bytesRes.isFailure) {
                _uiState.update { it.copy(aiState = AiScanUiState.Error("Errore lettura immagine: ${bytesRes.exceptionOrNull()?.message}")) }
                return@launch
            }
            val stores = db.supermarketDao().getAll().map { it.name }
            val hint = _uiState.value.activeStore?.name ?: stores.firstOrNull() ?: ""
            val res = aiClient.scanFlyer(
                creds.first, creds.second, creds.third,
                listOf(AiMediaPart("image/jpeg", bytesRes.getOrThrow())),
                stores, hint
            )
            handleFlyerResult(res)
        }
    }

    private fun handleFlyerResult(res: Result<FlyerScanResult>) {
        res.fold(
            onSuccess = { data ->
                if (data.deals.isEmpty()) {
                    _uiState.update { it.copy(aiState = AiScanUiState.Error("Nessuna offerta alimentare rilevata nelle pagine scelte.")) }
                } else {
                    _uiState.update { it.copy(aiState = AiScanUiState.PreviewFlyer(data)) }
                }
            },
            onFailure = { e ->
                _uiState.update { it.copy(aiState = AiScanUiState.Error(e.message ?: "Errore AI")) }
            }
        )
    }

    fun updateFlyerPreview(result: FlyerScanResult) {
        _uiState.update { it.copy(aiState = AiScanUiState.PreviewFlyer(result)) }
    }

    fun confirmFlyerScan(result: FlyerScanResult, replacePreviousForStore: Boolean) {
        viewModelScope.launch {
            val selected = result.deals.filter { it.selected && it.productName.isNotBlank() && it.promoPrice > 0.0 }
            val allStores = db.supermarketDao().getAll()
            val store = allStores.firstOrNull {
                result.supermarketName.lowercase().contains(it.name.lowercase()) ||
                    it.name.lowercase().contains(result.supermarketName.lowercase())
            } ?: _uiState.value.activeStore ?: allStores.first()

            if (replacePreviousForStore) {
                db.flyerDealDao().clearForStore(store.id)
            }
            val entities = selected.map {
                FlyerDealEntity(
                    supermarketId = store.id,
                    supermarketName = store.name,
                    productName = it.productName.trim(),
                    normalizedKey = normalizeIngredientKey(it.productName),
                    promoPrice = it.promoPrice,
                    regularPrice = it.regularPrice,
                    discountPct = it.discountPct,
                    validityText = result.validityText,
                    requiresLoyaltyCard = it.loyaltyCard,
                    aisle = it.aisle
                )
            }
            db.flyerDealDao().insertAll(entities)
            rebuildShoppingListInternal()
            _uiState.update { it.copy(aiState = AiScanUiState.Idle) }
            emitMsg("${entities.size} offerte ${store.name} salvate e incrociate con la lista!")
        }
    }

    // ---------- OPEN FOOD FACTS ----------
    fun searchNutrition(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(nutritionLoading = true, nutritionError = null) }
            val res = MediaHelper.lookupOpenFoodFacts(query)
            res.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            nutritionLoading = false,
                            nutritionResults = list,
                            nutritionError = if (list.isEmpty()) "Nessun risultato trovato su Open Food Facts." else null
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            nutritionLoading = false,
                            nutritionError = e.message ?: "Errore connessione Open Food Facts."
                        )
                    }
                }
            )
        }
    }
}
