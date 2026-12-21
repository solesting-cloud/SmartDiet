package com.spesasmart.app.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spesasmart.app.data.*
import com.spesasmart.app.domain.MealPlannerEngine
import com.spesasmart.app.ui.MainUiState
import com.spesasmart.app.ui.components.ObsidianCard
import com.spesasmart.app.ui.components.PillBadge
import com.spesasmart.app.ui.theme.BrandColors
import kotlinx.coroutines.delay

@Composable
fun RecipesScreen(
    state: MainUiState,
    selectedRecipeToOpen: RecipeEntity?,
    onSelectRecipe: (RecipeEntity?) -> Unit,
    onToggleFavorite: (RecipeEntity) -> Unit,
    onClearFilterOverride: () -> Unit,
    onAddRecipe: (String, String, Int, String, List<String>, List<String>, String, String) -> Unit,
    onDeleteRecipe: (RecipeEntity) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("Tutte") }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.recipeFilterOverride) {
        state.recipeFilterOverride?.let {
            activeFilter = it
            onClearFilterOverride()
        }
    }

    val filters = listOf("Tutte", "Dal frigo", "Veloci ≤25'", "Vegetariane", "Vegane", "Senza glutine", "Air Fryer", "Preferite")
    val portionFactor = remember(state.household) { MealPlannerEngine.totalPortionFactor(state.household) }

    val filtered = remember(state.recipes, search, activeFilter, state.pantry) {
        state.recipes.filter { r ->
            val qOk = search.isBlank() ||
                r.title.contains(search, ignoreCase = true) ||
                r.cuisine.contains(search, ignoreCase = true) ||
                r.ingredientsJson.contains(search, ignoreCase = true)
            val tags = r.dietTagsCsv.lowercase()
            val fOk = when (activeFilter) {
                "Dal frigo" -> MealPlannerEngine.fridgeMatchPercent(r, state.pantry).first > 0
                "Veloci ≤25'" -> r.prepMinutes <= 25
                "Vegetariane" -> "vegetariano" in tags || "vegano" in tags
                "Vegane" -> "vegano" in tags
                "Senza glutine" -> "glutine" !in r.allergensCsv.lowercase()
                "Air Fryer" -> r.appliance.contains("Friggitrice", ignoreCase = true)
                "Preferite" -> r.favorite
                else -> true
            }
            qOk && fOk
        }.let { list ->
            if (activeFilter == "Dal frigo") {
                list.sortedByDescending { MealPlannerEngine.fridgeMatchPercent(it, state.pantry).first }
            } else list
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Ricette", style = MaterialTheme.typography.headlineSmall)
                    Text("${filtered.size} di ${state.recipes.size} ricette disponibili", style = MaterialTheme.typography.bodySmall)
                }
                FilledTonalButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nuova")
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Cerca ricetta o ingrediente...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Pulisci") }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filters.forEach { f ->
                    FilterChip(
                        selected = activeFilter == f,
                        onClick = { activeFilter = f },
                        label = { Text(f) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                ObsidianCard {
                    Text("Nessuna ricetta corrisponde al filtro.", style = MaterialTheme.typography.titleMedium)
                    if (activeFilter == "Dal frigo" && state.pantry.isEmpty()) {
                        Text("Aggiungi prima qualche ingrediente in dispensa o usa la scansione frigo nella scheda AI.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { rec ->
            val compat = MealPlannerEngine.checkCompatibility(rec, state.household)
            val (matchPct, _) = MealPlannerEngine.fridgeMatchPercent(rec, state.pantry)
            val cost = state.activeStore?.let {
                MealPlannerEngine.estimateRecipeCost(rec, portionFactor, it, state.ingredients, state.storePrices)
            } ?: 0.0

            ObsidianCard(modifier = Modifier.clickable { onSelectRecipe(rec) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rec.title, style = MaterialTheme.typography.titleMedium)
                        Text("${rec.cuisine} · ${rec.prepMinutes} min · ${rec.appliance}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PillBadge(formatEuro(cost), BrandColors.EmeraldSoft, BrandColors.Emerald)
                            if (matchPct > 0) {
                                PillBadge("Frigo $matchPct%", BrandColors.SurfaceElevated, BrandColors.Sky)
                            }
                            if (!compat.compatible) {
                                PillBadge("Allergene/Dieta", BrandColors.AmberSoft, BrandColors.Amber)
                            }
                        }
                    }
                    IconButton(onClick = { onToggleFavorite(rec) }) {
                        Icon(
                            if (rec.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Preferita",
                            tint = if (rec.favorite) BrandColors.Rose else BrandColors.TextMuted
                        )
                    }
                }
            }
        }
    }

    selectedRecipeToOpen?.let { recipe ->
        RecipeDetailDialog(
            recipe = recipe,
            portionFactor = portionFactor,
            household = state.household,
            onDismiss = { onSelectRecipe(null) },
            onDelete = if (recipe.isCustom) {
                {
                    onDeleteRecipe(recipe)
                    onSelectRecipe(null)
                }
            } else null
        )
    }

    if (showAddDialog) {
        AddRecipeDialog(
            onDismiss = { showAddDialog = false },
            onSave = { t, c, m, a, d, al, ing, st ->
                onAddRecipe(t, c, m, a, d, al, ing, st)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun RecipeDetailDialog(
    recipe: RecipeEntity,
    portionFactor: Double,
    household: List<HouseholdMemberEntity>,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    val scale = portionFactor / recipe.servingsBase.coerceAtLeast(1).toDouble()
    val ingredients = remember(recipe) { parseRecipeIngredients(recipe.ingredientsJson) }
    val steps = remember(recipe) { parseRecipeSteps(recipe.stepsJson) }
    val compat = remember(recipe, household) { MealPlannerEngine.checkCompatibility(recipe, household) }

    var activeTimerSec by remember { mutableStateOf(0) }
    var activeTimerLabel by remember { mutableStateOf("") }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning, activeTimerSec) {
        if (timerRunning && activeTimerSec > 0) {
            delay(1000L)
            activeTimerSec -= 1
            if (activeTimerSec == 0) {
                timerRunning = false
                vibrateDone(context)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BrandColors.SurfaceDark,
        title = {
            Column {
                Text(recipe.title, style = MaterialTheme.typography.titleLarge)
                Text("${recipe.cuisine} · ${recipe.prepMinutes} min · ${recipe.appliance}", style = MaterialTheme.typography.bodySmall)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!compat.compatible) {
                    item {
                        Surface(color = BrandColors.AmberSoft, shape = MaterialTheme.shapes.small) {
                            Text(
                                "Verifica etichette/sostituzioni: ${compat.warnings.joinToString("; ")}",
                                color = BrandColors.Amber,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
                if (activeTimerSec > 0) {
                    item {
                        val m = activeTimerSec / 60
                        val s = activeTimerSec % 60
                        Surface(color = BrandColors.EmeraldSoft, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(activeTimerLabel.ifBlank { "Timer cucina" }, fontSize = 11.sp, color = BrandColors.Emerald)
                                    Text(String.format("%02d:%02d", m, s), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BrandColors.TextPrimary)
                                }
                                Row {
                                    IconButton(onClick = { timerRunning = !timerRunning }) {
                                        Icon(if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = BrandColors.Emerald)
                                    }
                                    IconButton(onClick = { timerRunning = false; activeTimerSec = 0 }) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = BrandColors.TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        "INGREDIENTI (dosi per ${String.format(java.util.Locale.ITALY, "%.1f", portionFactor)} porzioni)",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandColors.Sky
                    )
                }
                items(ingredients) { ri ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(ri.name + if (ri.optional) " (opz.)" else "", color = BrandColors.TextPrimary)
                        Text(MealPlannerEngine.formatQty(ri.qty * scale, ri.unit), color = BrandColors.Emerald, fontWeight = FontWeight.Medium)
                    }
                }
                item {
                    Spacer(Modifier.height(4.dp))
                    Text("PROCEDIMENTO (modalità cucina)", style = MaterialTheme.typography.labelSmall, color = BrandColors.Sky)
                }
                items(steps.size) { idx ->
                    val st = steps[idx]
                    Surface(color = BrandColors.SurfaceElevated, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("${idx + 1}. ${st.text}", style = MaterialTheme.typography.bodyMedium)
                            if (st.timerMinutes > 0) {
                                Spacer(Modifier.height(4.dp))
                                TextButton(
                                    onClick = {
                                        activeTimerLabel = "Passo ${idx + 1}"
                                        activeTimerSec = st.timerMinutes * 60
                                        timerRunning = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Avvia timer ${st.timerMinutes} min")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Chiudi") }
        },
        dismissButton = {
            if (onDelete != null) {
                TextButton(onClick = onDelete) { Text("Elimina", color = BrandColors.Rose) }
            }
        }
    )
}

@Suppress("DEPRECATION")
private fun vibrateDone(context: Context) {
    runCatching {
        val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300), -1))
        } else {
            vib.vibrate(600)
        }
    }
}

@Composable
private fun AddRecipeDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, List<String>, List<String>, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var cuisine by remember { mutableStateOf("Italiana") }
    var minutes by remember { mutableStateOf("25") }
    var appliance by remember { mutableStateOf("Fornelli") }
    var ingText by remember { mutableStateOf("Spaghetti, 200, g, Pasta\nPomodorini, 250, g, Ortofrutta") }
    var stepText by remember { mutableStateOf("Lessa la pasta in acqua salata.\nSalta con il condimento e servi.") }
    val selectedDiets = remember { mutableStateListOf<String>() }
    val selectedAllergens = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BrandColors.SurfaceDark,
        title = { Text("Nuova ricetta personale") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Titolo") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cuisine, onValueChange = { cuisine = it }, label = { Text("Cucina") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minutes, onValueChange = { minutes = it }, label = { Text("Minuti") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Text("Elettrodomestico", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Appliances.all.forEach { a ->
                            FilterChip(selected = appliance == a, onClick = { appliance = a }, label = { Text(a) })
                        }
                    }
                }
                item {
                    Text("Tag dieta", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DietTypes.all.filter { it != DietTypes.OMNIVORE }.forEach { d ->
                            val sel = d in selectedDiets
                            FilterChip(
                                selected = sel,
                                onClick = { if (sel) selectedDiets.remove(d) else selectedDiets.add(d) },
                                label = { Text(d) }
                            )
                        }
                    }
                }
                item {
                    Text("Allergeni presenti", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Allergens.all.take(7).forEach { al ->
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
                        value = ingText,
                        onValueChange = { ingText = it },
                        label = { Text("Ingredienti (nome, qtà, unità, reparto per riga)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = stepText,
                        onValueChange = { stepText = it },
                        label = { Text("Passaggi (uno per riga)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    title,
                    cuisine,
                    minutes.toIntOrNull() ?: 25,
                    appliance,
                    selectedDiets.toList(),
                    selectedAllergens.toList(),
                    ingText,
                    stepText
                )
            }) { Text("Salva") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        }
    )
}
