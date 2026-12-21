package com.smartdiet.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartdiet.app.data.*
import com.smartdiet.app.domain.MealPlannerEngine
import com.smartdiet.app.ui.MainUiState
import com.smartdiet.app.ui.components.ObsidianCard
import com.smartdiet.app.ui.components.PillBadge
import com.smartdiet.app.ui.theme.BrandColors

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
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                Button(
                    onClick = onRegenerate,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandColors.Emerald,
                        contentColor = BrandColors.SurfaceDark
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rigenera", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Card Riepilogo Budget & Confronto Supermercati stile WisprFood
        item {
            ObsidianCard(borderColor = BrandColors.Border) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        PillBadge(
                            text = activeStore?.name ?: "Supermercato",
                            bg = BrandColors.EmeraldSoft,
                            fg = BrandColors.Emerald
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            formatEuro(activeTotal),
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeTotal <= state.settings.weeklyBudget) BrandColors.TextPrimary else BrandColors.Rose
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "Budget ${formatEuro(state.settings.weeklyBudget)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(6.dp))
                        val badgeText = if (activeReceiptBacked > 0) {
                            "$activeReceiptBacked reali · $activeEstCount stime"
                        } else {
                            "Stime iniziali"
                        }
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
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (activeTotal <= state.settings.weeklyBudget) BrandColors.Emerald else BrandColors.Rose,
                    trackColor = BrandColors.SurfaceElevated
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BrandColors.SurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCompare = !showCompare }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Confronta i ${state.supermarkets.size} supermercati",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandColors.TextPrimary
                        )
                        Icon(
                            if (showCompare) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = BrandColors.TextMuted
                        )
                    }
                }

                if (showCompare && comparisons.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    comparisons.forEach { cmp ->
                        val isCurrent = cmp.supermarket.id == activeStore?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isCurrent) BrandColors.EmeraldSoft.copy(alpha = 0.65f) else BrandColors.SurfaceDark)
                                .clickable { onSelectStore(cmp.supermarket.id) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    cmp.supermarket.name,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = BrandColors.TextPrimary
                                )
                                if (cmp.isCheapest) {
                                    Spacer(Modifier.width(6.dp))
                                    PillBadge("Più conveniente", BrandColors.EmeraldSoft, BrandColors.Emerald)
                                } else if (isCurrent) {
                                    Spacer(Modifier.width(6.dp))
                                    PillBadge("Attivo", BrandColors.SurfaceElevated, BrandColors.Sky)
                                }
                            }
                            Text(
                                formatEuro(cmp.estimatedTotal),
                                fontWeight = FontWeight.Bold,
                                color = if (cmp.isCheapest) BrandColors.Emerald else BrandColors.TextPrimary
                            )
                        }
                    }
                    Text(
                        "I prezzi sono stime finché non scansioni gli scontrini reali. Tocca un negozio per attivarlo.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        // Banner Offerte / Invito AI
        if (activeDeals.isNotEmpty() && matchedDealsCount > 0) {
            item {
                ObsidianCard(
                    backgroundColor = BrandColors.AmberSoft,
                    borderColor = BrandColors.Amber.copy(alpha = 0.35f)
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
                            Text("Controlla i badge OFFERTA nella Lista della spesa.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        } else if (state.receipts.isEmpty() && state.flyerDeals.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrandColors.EmeraldSoft.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, BrandColors.Emerald.copy(alpha = 0.25f)),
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
                            Text("Scansiona frigo, scontrini o volantino nella scheda AI.", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = BrandColors.Emerald)
                    }
                }
            }
        }

        // Elenco Pasti compatto stile WisprFood (Lun - Dom)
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
                    backgroundColor = if (mp.cooked) BrandColors.SurfaceElevated else BrandColors.SurfaceDark,
                    borderColor = when {
                        !compat.compatible -> BrandColors.Amber.copy(alpha = 0.5f)
                        dealHit != null -> BrandColors.Amber.copy(alpha = 0.45f)
                        mp.cooked -> BrandColors.Emerald.copy(alpha = 0.35f)
                        else -> BrandColors.Border
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Pillola giorno stile colonna "Lun / Mar" di WisprFood
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (mp.cooked) BrandColors.EmeraldSoft else BrandColors.SurfaceElevated)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    MealPlannerEngine.dayNames[mp.dayOfWeek] ?: "G",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (mp.cooked) BrandColors.Emerald else BrandColors.TextPrimary
                                )
                                Text(
                                    if (mp.mealSlot == "PRANZO") "Pranzo" else "Cena",
                                    fontSize = 10.sp,
                                    color = BrandColors.TextMuted
                                )
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                recipe.title,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (mp.cooked) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (mp.cooked) BrandColors.TextMuted else BrandColors.TextPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "${recipe.prepMinutes} min · ${recipe.cuisine}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (dealHit != null) {
                                    PillBadge("OFFERTA", BrandColors.AmberSoft, BrandColors.Amber)
                                }
                            }
                            if (!compat.compatible) {
                                Text(
                                    "⚠️ ${compat.warnings.joinToString(" · ")}",
                                    fontSize = 11.sp,
                                    color = BrandColors.Amber,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                formatEuro(estCost),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandColors.Emerald
                            )
                            Text(
                                "per ${state.household.size}",
                                fontSize = 10.sp,
                                color = BrandColors.TextMuted
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = BrandColors.Border)
                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = { onOpenRecipe(recipe) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Cucina", fontSize = 12.sp)
                            }
                            TextButton(
                                onClick = { swapTarget = mp },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Cambia", fontSize = 12.sp)
                            }
                        }
                        IconButton(
                            onClick = { onToggleCooked(mp) },
                            modifier = Modifier.size(34.dp)
                        ) {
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
