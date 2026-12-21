package com.spesasmart.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.spesasmart.app.data.*
import com.spesasmart.app.domain.MealPlannerEngine
import com.spesasmart.app.ui.MainUiState
import com.spesasmart.app.ui.components.ObsidianCard
import com.spesasmart.app.ui.components.PillBadge
import com.spesasmart.app.ui.theme.BrandColors

@Composable
fun ProfileScreen(
    state: MainUiState,
    onSelectStore: (Long) -> Unit,
    onSaveStore: (SupermarketEntity) -> Unit,
    onDeleteStore: (SupermarketEntity) -> Unit,
    onSaveMember: (HouseholdMemberEntity) -> Unit,
    onDeleteMember: (HouseholdMemberEntity) -> Unit,
    onSaveKitchenPrefs: (Double, Int, Boolean, Boolean, Set<Int>, Set<String>) -> Unit,
    onSaveAiConfig: (AiProvider, String, String, String?) -> Unit,
    onClearAiKey: (AiProvider) -> Unit,
    onTestAiConnection: (AiProvider, String, String?) -> Unit,
    onReadApiKey: suspend (AiProvider) -> String,
    onUpdateManualPrice: (Long, Long, Double) -> Unit
) {
    var memberDialogTarget by remember { mutableStateOf<HouseholdMemberEntity?>(null) }
    var showMemberDialog by remember { mutableStateOf(false) }
    var showAddStoreDialog by remember { mutableStateOf(false) }
    var showPriceBookDialog by remember { mutableStateOf(false) }

    // Kitchen prefs state
    var budgetText by remember(state.settings.weeklyBudget) {
        mutableStateOf(state.settings.weeklyBudget.toInt().toString())
    }
    var maxMinText by remember(state.settings.maxWeekdayMinutes) {
        mutableStateOf(state.settings.maxWeekdayMinutes.toString())
    }
    var incLunch by remember(state.settings.includeLunch) { mutableStateOf(state.settings.includeLunch) }
    var incDinner by remember(state.settings.includeDinner) { mutableStateOf(state.settings.includeDinner) }
    var cookDays by remember(state.settings.cookDays) { mutableStateOf(state.settings.cookDays) }
    var appliances by remember(state.settings.appliances) { mutableStateOf(state.settings.appliances) }

    // AI Config state
    var provider by remember(state.settings.aiProvider) { mutableStateOf(state.settings.aiProvider) }
    var geminiModel by remember(state.settings.geminiModel) { mutableStateOf(state.settings.geminiModel) }
    var anthropicModel by remember(state.settings.anthropicModel) { mutableStateOf(state.settings.anthropicModel) }
    var apiKeyInput by remember { mutableStateOf("") }
    var showApiKey by remember { mutableStateOf(false) }
    var keyLoadedFor by remember { mutableStateOf<AiProvider?>(null) }

    LaunchedEffect(provider) {
        if (keyLoadedFor != provider) {
            apiKeyInput = onReadApiKey(provider)
            keyLoadedFor = provider
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Profilo & Impostazioni", style = MaterialTheme.typography.headlineSmall)
                Text("Dati salvati localmente sul dispositivo. Chiavi AI cifrate con Android Keystore.", style = MaterialTheme.typography.bodySmall)
            }
        }

        // 1. SUPERMARKETS (5 preset)
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Store, contentDescription = null, tint = BrandColors.Emerald)
                        Spacer(Modifier.width(8.dp))
                        Text("Supermercati (${state.supermarkets.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = { showAddStoreDialog = true }) { Text("+ Aggiungi") }
                }
                state.supermarkets.forEach { st ->
                    val isSel = st.id == state.activeStore?.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectStore(st.id) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = isSel, onClick = { onSelectStore(st.id) })
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(st.name, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
                                if (isSel) PillBadge("Attivo", BrandColors.EmeraldSoft, BrandColors.Emerald)
                            }
                            Text(
                                "Indice iniziale: ${String.format(java.util.Locale.ITALY, "%.2f", st.priceMultiplier)}x",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (state.supermarkets.size > 1) {
                            IconButton(onClick = { onDeleteStore(st) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = BrandColors.TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                HorizontalDivider(color = BrandColors.Border, modifier = Modifier.padding(vertical = 6.dp))
                TextButton(onClick = { showPriceBookDialog = true }) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Apri / modifica listino prezzi personale")
                }
            }
        }

        // 2. HOUSEHOLD & DIETARY RESTRICTIONS
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.People, contentDescription = null, tint = BrandColors.Sky)
                        Spacer(Modifier.width(8.dp))
                        Text("Nucleo familiare (${state.household.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = {
                        memberDialogTarget = HouseholdMemberEntity(name = "", isChild = false, portionFactor = 1.0)
                        showMemberDialog = true
                    }) { Text("+ Persona") }
                }
                state.household.forEach { m ->
                    Surface(
                        color = BrandColors.SurfaceElevated,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                memberDialogTarget = m
                                showMemberDialog = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(m.name, fontWeight = FontWeight.SemiBold)
                                    PillBadge(
                                        if (m.isChild) "Bambino (${m.portionFactor}x)" else "Adulto (${m.portionFactor}x)",
                                        BrandColors.SurfaceDark,
                                        BrandColors.Sky
                                    )
                                }
                                Text("Dieta: ${m.dietType}", style = MaterialTheme.typography.bodySmall)
                                if (m.allergensCsv.isNotBlank()) {
                                    Text("Allergie: ${m.allergensCsv}", style = MaterialTheme.typography.bodySmall, color = BrandColors.Amber)
                                }
                                if (m.dislikedFoodsCsv.isNotBlank()) {
                                    Text("Evita: ${m.dislikedFoodsCsv}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            IconButton(onClick = { onDeleteMember(m) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Rimuovi", tint = BrandColors.TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 3. KITCHEN PREFS
        item {
            ObsidianCard {
                Text("Preferenze cucina & settimana", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it },
                        label = { Text("Budget (€/sett.)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxMinText,
                        onValueChange = { maxMinText = it },
                        label = { Text("Max min feriali") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = incLunch, onClick = { incLunch = !incLunch }, label = { Text("Pranzo") })
                    FilterChip(selected = incDinner, onClick = { incDinner = !incDinner }, label = { Text("Cena") })
                }
                Spacer(Modifier.height(6.dp))
                Text("Giorni da pianificare", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (1..7).forEach { d ->
                        val sel = d in cookDays
                        FilterChip(
                            selected = sel,
                            onClick = {
                                val next = cookDays.toMutableSet()
                                if (sel && next.size > 1) next.remove(d) else next.add(d)
                                cookDays = next
                            },
                            label = { Text(MealPlannerEngine.dayNames[d] ?: "$d") }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Elettrodomestici disponibili", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Appliances.all.forEach { a ->
                        val sel = a in appliances
                        FilterChip(
                            selected = sel,
                            onClick = {
                                val next = appliances.toMutableSet()
                                if (sel && next.size > 1) next.remove(a) else next.add(a)
                                appliances = next
                            },
                            label = { Text(a) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSaveKitchenPrefs(
                            budgetText.replace(",", ".").toDoubleOrNull() ?: 90.0,
                            maxMinText.toIntOrNull() ?: 35,
                            incLunch,
                            incDinner,
                            cookDays,
                            appliances
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Salva preferenze cucina")
                }
            }
        }

        // 4. AI ENGINE (BYOK)
        item {
            ObsidianCard(borderColor = BrandColors.Emerald.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrandColors.Emerald)
                    Spacer(Modifier.width(8.dp))
                    Text("Motore AI (BYOK)", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Usi direttamente la tua API Key personale (nessun server intermedio). La chiave è cifrata in locale con Android Keystore.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiProvider.entries.forEach { p ->
                        FilterChip(
                            selected = provider == p,
                            onClick = { provider = p },
                            label = { Text(p.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (provider == AiProvider.GEMINI) {
                    OutlinedTextField(
                        value = geminiModel,
                        onValueChange = { geminiModel = it },
                        label = { Text("Modello Gemini") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("gemini-3.5-flash-lite", "gemini-helium", "gemini-3.8-flash").forEach { m ->
                            AssistChip(onClick = { geminiModel = m }, label = { Text(m) })
                        }
                    }
                    Text(
                        "Chiave gratuita (con limiti di quota): creala su aistudio.google.com → API Keys.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandColors.Sky
                    )
                } else {
                    OutlinedTextField(
                        value = anthropicModel,
                        onValueChange = { anthropicModel = it },
                        label = { Text("Modello Anthropic") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("claude-sonnet-5-5", "claude-haiku-5-5").forEach { m ->
                            AssistChip(onClick = { anthropicModel = m }, label = { Text(m) })
                        }
                    }
                    Text(
                        "Chiave a consumo su console.anthropic.com → API Keys.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandColors.Sky
                    )
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("API Key (${provider.label})") },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Mostra/Nascondi"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveAiConfig(provider, geminiModel, anthropicModel, apiKeyInput) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Salva AI") }
                    OutlinedButton(
                        onClick = {
                            val mdl = if (provider == AiProvider.GEMINI) geminiModel else anthropicModel
                            onTestAiConnection(provider, mdl, apiKeyInput)
                        },
                        enabled = !state.testConnectionBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (state.testConnectionBusy) "Test..." else "Test API")
                    }
                }
                if (apiKeyInput.isNotBlank()) {
                    TextButton(onClick = {
                        apiKeyInput = ""
                        onClearAiKey(provider)
                    }) {
                        Text("Rimuovi chiave ${provider.label}", color = BrandColors.Rose)
                    }
                }
                state.testConnectionMsg?.let { msg ->
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (msg.startsWith("OK")) BrandColors.Emerald else BrandColors.Rose
                    )
                }
            }
        }

        // 5. DISCLAIMER
        item {
            ObsidianCard {
                Text("Avvertenze su allergie e prezzi", style = MaterialTheme.typography.titleMedium)
                Text(
                    "SpesaSmart è uno strumento di organizzazione personale e non un servizio medico. Le letture AI di frigo, scontrini e volantini e i filtri allergeni possono contenere errori: controlla sempre etichette reali e scontrini.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    if (showMemberDialog && memberDialogTarget != null) {
        HouseholdMemberDialog(
            initial = memberDialogTarget!!,
            onDismiss = { showMemberDialog = false },
            onSave = {
                onSaveMember(it)
                showMemberDialog = false
            }
        )
    }

    if (showAddStoreDialog) {
        var name by remember { mutableStateOf("") }
        var mult by remember { mutableStateOf("1.00") }
        AlertDialog(
            onDismissRequest = { showAddStoreDialog = false },
            containerColor = BrandColors.SurfaceDark,
            title = { Text("Aggiungi supermercato") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome catena (es. Carrefour, Aldi)") }, singleLine = true)
                    OutlinedTextField(value = mult, onValueChange = { mult = it }, label = { Text("Moltiplicatore iniziale (es. 0.90 / 1.00)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onSaveStore(
                            SupermarketEntity(
                                name = name.trim(),
                                priceMultiplier = mult.replace(",", ".").toDoubleOrNull()?.coerceIn(0.4, 2.5) ?: 1.0
                            )
                        )
                    }
                    showAddStoreDialog = false
                }) { Text("Salva") }
            },
            dismissButton = {
                TextButton(onClick = { showAddStoreDialog = false }) { Text("Annulla") }
            }
        )
    }

    if (showPriceBookDialog) {
        state.activeStore?.let { currentStore ->
            PriceBookDialog(
                store = currentStore,
                ingredients = state.ingredients,
                prices = state.storePrices.filter { it.supermarketId == currentStore.id },
                onDismiss = { showPriceBookDialog = false },
                onUpdatePrice = { ingId, newUnitPrice ->
                    onUpdateManualPrice(ingId, currentStore.id, newUnitPrice)
                }
            )
        }
    }
}

@Composable
private fun HouseholdMemberDialog(
    initial: HouseholdMemberEntity,
    onDismiss: () -> Unit,
    onSave: (HouseholdMemberEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var isChild by remember { mutableStateOf(initial.isChild) }
    var factorStr by remember { mutableStateOf(initial.portionFactor.toString()) }
    var diet by remember { mutableStateOf(initial.dietType) }
    val selectedAllergens = remember {
        mutableStateListOf<String>().apply {
            addAll(initial.allergensCsv.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() })
        }
    }
    var dislikes by remember { mutableStateOf(initial.dislikedFoodsCsv) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BrandColors.SurfaceDark,
        title = { Text(if (initial.id == 0L) "Nuova persona" else "Modifica ${initial.name}") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = !isChild,
                            onClick = { isChild = false; factorStr = "1.0" },
                            label = { Text("Adulto (1.0x)") }
                        )
                        FilterChip(
                            selected = isChild,
                            onClick = { isChild = true; factorStr = "0.6" },
                            label = { Text("Bambino (0.6x)") }
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = factorStr,
                        onValueChange = { factorStr = it },
                        label = { Text("Fattore porzione") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("Regime alimentare", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DietTypes.all.forEach { d ->
                            FilterChip(selected = diet == d, onClick = { diet = d }, label = { Text(d) })
                        }
                    }
                }
                item {
                    Text("Allergie / intolleranze", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Allergens.all.forEach { al ->
                            val sel = al in selectedAllergens
                            FilterChip(
                                selected = sel,
                                onClick = { if (sel) selectedAllergens.remove(al) else selectedAllergens.add(al) },
                                label = { Text(al) }
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = dislikes,
                        onValueChange = { dislikes = it },
                        label = { Text("Altri cibi da evitare (separati da virgola)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        name = name.trim().ifEmpty { "Persona" },
                        isChild = isChild,
                        portionFactor = factorStr.replace(",", ".").toDoubleOrNull()?.coerceIn(0.2, 2.5) ?: 1.0,
                        dietType = diet,
                        allergensCsv = selectedAllergens.joinToString(", "),
                        dislikedFoodsCsv = dislikes.trim()
                    )
                )
            }) { Text("Salva") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        }
    )
}

@Composable
private fun PriceBookDialog(
    store: SupermarketEntity,
    ingredients: List<IngredientEntity>,
    prices: List<StorePriceEntity>,
    onDismiss: () -> Unit,
    onUpdatePrice: (Long, Double) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var editingIng by remember { mutableStateOf<IngredientEntity?>(null) }
    val priceMap = remember(prices) { prices.associateBy { it.ingredientId } }
    val list = remember(ingredients, query) {
        ingredients.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BrandColors.SurfaceDark,
        title = { Text("Listino ${store.name}") },
        text = {
            Column(modifier = Modifier.heightIn(max = 420.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filtra ingrediente...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(list, key = { it.id }) { ing ->
                        val sp = priceMap[ing.id]
                        val unitVal = sp?.pricePerUnit ?: (ing.basePricePerUnit * store.priceMultiplier)
                        val displayScale = if (ing.defaultUnit == "g" || ing.defaultUnit == "ml") 1000.0 else 1.0
                        val displayUnit = when (ing.defaultUnit) {
                            "g" -> "€/kg"
                            "ml" -> "€/L"
                            else -> "€/${ing.defaultUnit}"
                        }
                        Surface(
                            color = BrandColors.SurfaceElevated,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingIng = ing }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ing.name, fontWeight = FontWeight.Medium)
                                    Text(
                                        if (sp?.source == "RECEIPT") "Reale (scontrino)" else "Stima",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sp?.source == "RECEIPT") BrandColors.Emerald else BrandColors.TextMuted
                                    )
                                }
                                Text("${String.format(java.util.Locale.ITALY, "%.2f", unitVal * displayScale)} $displayUnit", color = BrandColors.Sky)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Chiudi") }
        }
    )

    editingIng?.let { ing ->
        val sp = priceMap[ing.id]
        val displayScale = if (ing.defaultUnit == "g" || ing.defaultUnit == "ml") 1000.0 else 1.0
        val currentDisp = (sp?.pricePerUnit ?: (ing.basePricePerUnit * store.priceMultiplier)) * displayScale
        val unitLbl = when (ing.defaultUnit) { "g" -> "€/kg"; "ml" -> "€/L"; else -> "€/${ing.defaultUnit}" }
        var valStr by remember(ing) { mutableStateOf(String.format(java.util.Locale.US, "%.2f", currentDisp)) }
        AlertDialog(
            onDismissRequest = { editingIng = null },
            containerColor = BrandColors.SurfaceDark,
            title = { Text("${ing.name} (${store.name})") },
            text = {
                OutlinedTextField(value = valStr, onValueChange = { valStr = it }, label = { Text("Prezzo ($unitLbl)") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    val v = valStr.replace(",", ".").toDoubleOrNull()
                    if (v != null && v > 0) {
                        onUpdatePrice(ing.id, v / displayScale)
                    }
                    editingIng = null
                }) { Text("Aggiorna") }
            },
            dismissButton = {
                TextButton(onClick = { editingIng = null }) { Text("Annulla") }
            }
        )
    }
}
