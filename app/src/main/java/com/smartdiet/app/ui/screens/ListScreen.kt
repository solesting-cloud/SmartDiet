package com.smartdiet.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import com.smartdiet.app.data.*
import com.smartdiet.app.domain.MealPlannerEngine
import com.smartdiet.app.ui.MainUiState
import com.smartdiet.app.ui.components.ObsidianCard
import com.smartdiet.app.ui.components.PillBadge
import com.smartdiet.app.ui.theme.BrandColors

@Composable
fun ListScreen(
    state: MainUiState,
    onToggleChecked: (ShoppingItemEntity) -> Unit,
    onUpdatePrice: (ShoppingItemEntity, Double) -> Unit,
    onAddManual: (String, Double, String, String, Double) -> Unit,
    onDeleteItem: (ShoppingItemEntity) -> Unit,
    onRebuild: () -> Unit,
    onClearChecked: () -> Unit
) {
    val context = LocalContext.current
    val total = state.shoppingList.sumOf { it.estimatedPrice }
    val remaining = state.shoppingList.filter { !it.isChecked }.sumOf { it.estimatedPrice }
    val checkedCount = state.shoppingList.count { it.isChecked }
    val receiptCount = state.shoppingList.count { it.isReceiptPriced }
    val saleCount = state.shoppingList.count { it.onSaleBadge }

    var showAddDialog by remember { mutableStateOf(false) }
    var editPriceTarget by remember { mutableStateOf<ShoppingItemEntity?>(null) }

    val grouped = remember(state.shoppingList) {
        val map = state.shoppingList.groupBy { it.aisle }
        Aisles.ordered.mapNotNull { aisle ->
            map[aisle]?.takeIf { it.isNotEmpty() }?.let { aisle to it }
        } + map.entries.filter { it.key !in Aisles.ordered }.map { it.key to it.value }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Lista della spesa", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${state.activeStore?.name ?: "Supermercato"} · ${state.shoppingList.size} prodotti ($checkedCount presi)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        val txt = MealPlannerEngine.formatShoppingListText(
                            state.shoppingList,
                            state.activeStore?.name ?: "Supermercato",
                            state.settings.weeklyBudget
                        )
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, txt)
                        }
                        context.startActivity(Intent.createChooser(send, "Condividi lista della spesa"))
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = BrandColors.EmeraldSoft,
                        contentColor = BrandColors.Emerald
                    )
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Condividi")
                }
            }
        }

        // Card Riepilogo Carrello stile WisprFood
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Nel carrello / totale", style = MaterialTheme.typography.bodySmall)
                        Text(
                            formatEuro(total),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (total <= state.settings.weeklyBudget) BrandColors.Emerald else BrandColors.Rose
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Restano: ${formatEuro(remaining)}", style = MaterialTheme.typography.labelMedium)
                        Text("Budget: ${formatEuro(state.settings.weeklyBudget)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(8.dp))
                val pct = (total / state.settings.weeklyBudget.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { pct },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (total <= state.settings.weeklyBudget) BrandColors.Emerald else BrandColors.Rose,
                    trackColor = BrandColors.SurfaceElevated
                )
                if (receiptCount > 0 || saleCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (receiptCount > 0) {
                            PillBadge("$receiptCount da scontrino", BrandColors.EmeraldSoft, BrandColors.Emerald)
                        }
                        if (saleCount > 0) {
                            PillBadge("$saleCount in offerta", BrandColors.AmberSoft, BrandColors.Amber)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Aggiungi")
                    }
                    OutlinedButton(
                        onClick = onRebuild,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Da menu")
                    }
                    if (checkedCount > 0) {
                        IconButton(onClick = onClearChecked) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Svuota presi", tint = BrandColors.Rose)
                        }
                    }
                }
            }
        }

        if (grouped.isEmpty()) {
            item {
                ObsidianCard {
                    Text("La lista è vuota", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tocca \"Da menu\" per generare gli ingredienti dalla settimana o aggiungi prodotti manualmente.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Una card pulita per ogni reparto con righe separate da divisori sottili
        grouped.forEach { (aisle, aisleItems) ->
            item(key = "aisle_$aisle") {
                val pendingInAisle = aisleItems.count { !it.isChecked }
                ObsidianCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            aisle,
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandColors.Sky
                        )
                        PillBadge(
                            text = "$pendingInAisle da prendere",
                            bg = BrandColors.SurfaceElevated,
                            fg = BrandColors.TextMuted
                        )
                    }

                    aisleItems.forEachIndexed { idx, item ->
                        if (idx > 0) {
                            HorizontalDivider(
                                color = BrandColors.Border,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleChecked(item) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.isChecked,
                                onCheckedChange = { onToggleChecked(item) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = BrandColors.Emerald,
                                    checkmarkColor = BrandColors.SurfaceDark
                                )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        item.name,
                                        fontWeight = FontWeight.Medium,
                                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (item.isChecked) BrandColors.TextMuted else BrandColors.TextPrimary
                                    )
                                    if (item.onSaleBadge) {
                                        PillBadge("OFFERTA", BrandColors.AmberSoft, BrandColors.Amber)
                                    }
                                }
                                Text(
                                    MealPlannerEngine.formatQty(item.qty, item.unit) +
                                        if (item.isReceiptPriced) " · reale" else " · stima",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (item.saleNote.isNotBlank()) {
                                    Text(
                                        item.saleNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandColors.Amber
                                    )
                                }
                            }
                            Text(
                                formatEuro(item.estimatedPrice),
                                fontWeight = FontWeight.SemiBold,
                                color = if (item.isChecked) BrandColors.TextMuted else BrandColors.Emerald,
                                modifier = Modifier
                                    .clickable { editPriceTarget = item }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            if (item.isManual) {
                                IconButton(
                                    onClick = { onDeleteItem(item) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Rimuovi",
                                        tint = BrandColors.TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("1") }
        var unit by remember { mutableStateOf("pz") }
        var price by remember { mutableStateOf("2.00") }
        var aisle by remember { mutableStateOf(Aisles.PANTRY) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = BrandColors.SurfaceDark,
            title = { Text("Aggiungi prodotto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Prodotto") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Qtà") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unità") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Prezzo stimato (€)") }, singleLine = true)
                    Text("Reparto", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(Aisles.PRODUCE, Aisles.DAIRY, Aisles.PANTRY).forEach { a ->
                            FilterChip(
                                selected = aisle == a,
                                onClick = { aisle = a },
                                label = { Text(a.split(" ").first()) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddManual(
                        name,
                        qty.replace(",", ".").toDoubleOrNull() ?: 1.0,
                        unit,
                        aisle,
                        price.replace(",", ".").toDoubleOrNull() ?: 0.0
                    )
                    showAddDialog = false
                }) { Text("Salva") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Annulla") }
            }
        )
    }

    editPriceTarget?.let { target ->
        var priceStr by remember(target) { mutableStateOf(String.format(java.util.Locale.US, "%.2f", target.estimatedPrice)) }
        AlertDialog(
            onDismissRequest = { editPriceTarget = null },
            containerColor = BrandColors.SurfaceDark,
            title = { Text("Modifica prezzo: ${target.name}") },
            text = {
                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it },
                    label = { Text("Importo (€)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdatePrice(target, priceStr.replace(",", ".").toDoubleOrNull() ?: target.estimatedPrice)
                    editPriceTarget = null
                }) { Text("Aggiorna") }
            },
            dismissButton = {
                TextButton(onClick = { editPriceTarget = null }) { Text("Annulla") }
            }
        )
    }
}
