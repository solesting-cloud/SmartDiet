package com.spesasmart.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spesasmart.app.data.*
import com.spesasmart.app.domain.MealPlannerEngine
import com.spesasmart.app.ui.MainUiState
import com.spesasmart.app.ui.components.ObsidianCard
import com.spesasmart.app.ui.components.PillBadge
import com.spesasmart.app.ui.theme.BrandColors

@Composable
fun WeekScreen(
    state: MainUiState,
    onRegenerate: () -> Unit,
    onSelectStore: (Long) -> Unit,
    onSwapMeal: (MealPlanEntity, Long) -> Unit,
    onToggleCooked: (MealPlanEntity) -> Unit,
    onOpenRecipe: (RecipeEntity) -> Unit,
    onGoToAi: () -> Unit
) {
    val activeStore = state.activeStore
    val recipeMap = remember(state.recipes) { state.recipes.associateBy { it.id } }
    val portionFactor = remember(state.household) { MealPlannerEngine.totalPortionFactor(state.household) }
    val comparisons = remember(state.mealPlan, state.recipes, state.household, state.supermarkets, state.ingredients, state.storePrices) {
        MealPlannerEngine.compareSupermarkets(
            state.mealPlan, state.recipes, state.household, state.supermarkets, state.ingredients, state.storePrices
        )
    }
    val activeTotal = comparisons.firstOrNull { it.supermarket.id == activeStore?.id }?.estimatedTotal
        ?: comparisons.firstOrNull()?.estimatedTotal ?: 0.0
    val activeReceiptBacked = comparisons.firstOrNull { it.supermarket.id == activeStore?.id }?.receiptBackedCount ?: 0
    val activeEstCount = comparisons.firstOrNull { it.supermarket.id == activeStore?.id }?.estimatedItemCount ?: 0

    var showCompare by remember { mutableStateOf(false) }
    var swapTarget by remember { mutableStateOf<MealPlanEntity?>(null) }

    val activeDeals = remember(state.flyerDeals, activeStore) {
        val storeDeals = state.flyerDeals.filter { it.supermarketId == activeStore?.id }
        storeDeals.ifEmpty { state.flyerDeals }
    }

    val matchedDealsCount = remember(state.mealPlan, state.recipes, activeDeals) {
        var hits = 0
        state.mealPlan.forEach { mp ->
            val r = recipeMap[mp.recipeId] ?: return@forEach
            val found = parseRecipeIngredients(r.ingredientsJson).any {
                MealPlannerEngine.findMatchingDeal(normalizeIngredientKey(it.name), activeDeals) != null
            }
            if (found) hits++
        }
        hits
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("La tua settimana", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${state.household.size} persone · ${String.format(java.util.Locale.ITALY, "%.1f", portionFactor)} porzioni equiv.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                FilledTonalButton(
                    onClick = onRegenerate,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = BrandColors.EmeraldSoft,
                        contentColor = BrandColors.Emerald
                    )
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rigenera")
                }
            }
        }

        // Hero Budget Card
        item {
            ObsidianCard(borderColor = BrandColors.Emerald.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            activeStore?.name?.uppercase() ?: "SUPERMERCATO",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandColors.Emerald
                        )
                        Text(
                            formatEuro(activeTotal),
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeTotal <= state.settings.weeklyBudget) BrandColors.TextPrimary else BrandColors.Rose
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Budget: ${formatEuro(state.settings.weeklyBudget)}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                        val badgeText = if (activeReceiptBacked > 0) "$activeReceiptBacked reali · $activeEstCount stime" else "Solo stime iniziali"
                        PillBadge(
                            text = badgeText,
                            bg = if (activeReceiptBacked > 0) BrandColors.EmeraldSoft else BrandColors.SurfaceElevated,
                            fg = if (activeReceiptBacked > 0) BrandColors.Emerald else BrandColors.TextMuted
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                val progress = (activeTotal / state.settings.weeklyBudget.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = if (activeTotal <= state.settings.weeklyBudget) BrandColors.Emerald else BrandColors.Rose,
                    trackColor = BrandColors.SurfaceElevated
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCompare = !showCompare },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Confronta i ${state.supermarkets.size} supermercati",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandColors.Sky
                    )
                    Icon(
                        if (showCompare) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = BrandColors.Sky
                    )
                }

                if (showCompare && comparisons.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = BrandColors.Border)
                    Spacer(Modifier.height(8.dp))
                    comparisons.forEach { cmp ->
                        val isCurrent = cmp.supermarket.id == activeStore?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectStore(cmp.supermarket.id) }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    cmp.supermarket.name,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) BrandColors.Emerald else BrandColors.TextPrimary
                                )
                                if (cmp.isCheapest) {
                                    Spacer(Modifier.width(6.dp))
                                    PillBadge("Più conveniente", BrandColors.EmeraldSoft, BrandColors.Emerald)
                                }
                                if (isCurrent) {
                                    Spacer(Modifier.width(6.dp))
                                    PillBadge("Attivo", BrandColors.SurfaceElevated, BrandColors.Sky)
                                }
                            }
                            Text(
                                formatEuro(cmp.estimatedTotal),
                                fontWeight = FontWeight.SemiBold,
                                color = BrandColors.TextPrimary
                            )
                        }
                    }
                    Text(
                        "Nota: i prezzi sono stime indicative finché non scansioni gli scontrini reali. Tocca un negozio per attivarlo.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // Offers banner
        if (activeDeals.isNotEmpty() && matchedDealsCount > 0) {
            item {
                ObsidianCard(
                    backgroundColor = BrandColors.AmberSoft.copy(alpha = 0.45f),
                    borderColor = BrandColors.Amber.copy(alpha = 0.55f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = BrandColors.Amber)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "$matchedDealsCount pasti incrociano offerte volantino",
                                fontWeight = FontWeight.SemiBold,
                                color = BrandColors.Amber
                            )
                            Text("Controlla i badge IN OFFERTA nella Lista della spesa.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        } else if (state.receipts.isEmpty() && state.flyerDeals.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandColors.SurfaceElevated,
                    border = BorderStroke(1.dp, BrandColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onGoToAi() }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrandColors.Emerald)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Affina prezzi e offerte con AI", style = MaterialTheme.typography.labelMedium)
                            Text("Scansiona frigo, scontrini o volantino PDF nella scheda AI.", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = BrandColors.TextMuted)
                    }
                }
            }
        }

        // Meals list
        items(state.mealPlan, key = { it.id }) { mp ->
            val recipe = recipeMap[mp.recipeId]
            if (recipe != null) {
                val estCost = activeStore?.let {
                    MealPlannerEngine.estimateRecipeCost(recipe, portionFactor, it, state.ingredients, state.storePrices)
                } ?: 0.0
                val compat = MealPlannerEngine.checkCompatibility(recipe, state.household)
                val dealHit = parseRecipeIngredients(recipe.ingredientsJson).firstOrNull {
                    MealPlannerEngine.findMatchingDeal(normalizeIngredientKey(it.name), activeDeals) != null
                }

                ObsidianCard(
                    modifier = Modifier.clickable { onOpenRecipe(recipe) },
                    borderColor = if (!compat.compatible) BrandColors.Amber.copy(alpha = 0.6f)
                    else if (mp.cooked) BrandColors.Emerald.copy(alpha = 0.35f)
                    else BrandColors.Border
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillBadge(
                                    "${MealPlannerEngine.dayNames[mp.dayOfWeek] ?: "G"} · ${if (mp.mealSlot == "PRANZO") "Pranzo" else "Cena"}",
                                    BrandColors.SurfaceElevated,
                                    BrandColors.Sky
                                )
                                if (dealHit != null) {
                                    PillBadge("IN OFFERTA", BrandColors.AmberSoft, BrandColors.Amber)
                                }
                                if (mp.cooked) {
                                    PillBadge("Cucinato", BrandColors.EmeraldSoft, BrandColors.Emerald)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                recipe.title,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (mp.cooked) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                "${recipe.cuisine} · ${recipe.prepMinutes} min · ${recipe.appliance}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (!compat.compatible) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Attenzione: ${compat.warnings.joinToString(" · ")}",
                                    fontSize = 11.sp,
                                    color = BrandColors.Amber
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatEuro(estCost), fontWeight = FontWeight.Bold, color = BrandColors.Emerald)
                            Text("tot. nucleo", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenRecipe(recipe) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cucina", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { swapTarget = mp },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cambia", fontSize = 12.sp)
                        }
                        IconButton(onClick = { onToggleCooked(mp) }) {
                            Icon(
                                if (mp.cooked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Segna cucinato",
                                tint = if (mp.cooked) BrandColors.Emerald else BrandColors.TextMuted
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog sostituzione pasto
    swapTarget?.let { target ->
        val candidates = remember(state.recipes, state.household, target) {
            state.recipes
                .filter { it.id != target.recipeId }
                .sortedByDescending { MealPlannerEngine.checkCompatibility(it, state.household).compatible }
        }
        AlertDialog(
            onDismissRequest = { swapTarget = null },
            containerColor = BrandColors.SurfaceDark,
            title = {
                Text("Sostituisci ${MealPlannerEngine.dayNamesFull[target.dayOfWeek] ?: ""}")
            },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(candidates, key = { it.id }) { rec ->
                        val compat = MealPlannerEngine.checkCompatibility(rec, state.household)
                        val cost = activeStore?.let {
                            MealPlannerEngine.estimateRecipeCost(rec, portionFactor, it, state.ingredients, state.storePrices)
                        } ?: 0.0
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BrandColors.SurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSwapMeal(target, rec.id)
                                    swapTarget = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.title, fontWeight = FontWeight.SemiBold, color = BrandColors.TextPrimary)
                                    Text(
                                        "${rec.prepMinutes} min · ${rec.appliance}" + if (!compat.compatible) " · ⚠️" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (!compat.compatible) BrandColors.Amber else BrandColors.TextMuted
                                    )
                                }
                                Text(formatEuro(cost), color = BrandColors.Emerald, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { swapTarget = null }) { Text("Chiudi") }
            }
        )
    }
}
