package com.spesasmart.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spesasmart.app.data.*
import com.spesasmart.app.ui.AiScanUiState
import com.spesasmart.app.ui.MainUiState
import com.spesasmart.app.ui.components.ObsidianCard
import com.spesasmart.app.ui.components.PillBadge
import com.spesasmart.app.ui.theme.BrandColors

enum class ScanTarget { FRIDGE, RECEIPT, FLYER }

@Composable
fun AiHubScreen(
    state: MainUiState,
    onLaunchCamera: (ScanTarget) -> Unit,
    onLaunchGallery: (ScanTarget) -> Unit,
    onLaunchFlyerPdf: () -> Unit,
    onResetAiState: () -> Unit,
    onUpdateFridgePreview: (List<FridgeScanItem>) -> Unit,
    onConfirmFridge: (List<FridgeScanItem>) -> Unit,
    onUpdateReceiptPreview: (ReceiptScanResult) -> Unit,
    onConfirmReceipt: (ReceiptScanResult) -> Unit,
    onUpdateFlyerPreview: (FlyerScanResult) -> Unit,
    onConfirmFlyer: (FlyerScanResult, Boolean) -> Unit,
    onTogglePdfPage: (Int) -> Unit,
    onAnalyzePdfPages: (Uri, Set<Int>) -> Unit,
    onAddManualPantry: (String, String, String, String) -> Unit,
    onDeletePantry: (PantryItemEntity) -> Unit,
    onClearPantry: () -> Unit,
    onDeleteDeal: (FlyerDealEntity) -> Unit,
    onClearDeals: () -> Unit,
    onDeleteReceipt: (ReceiptEntity) -> Unit,
    onSearchNutrition: (String) -> Unit,
    onGoToRecipesFromFridge: () -> Unit,
    onGoToAiSettings: () -> Unit
) {
    var subTab by remember { mutableStateOf(0) }
    var showAddPantryDialog by remember { mutableStateOf(false) }
    var replaceOldFlyer by remember { mutableStateOf(true) }
    var nutQuery by remember { mutableStateOf("") }

    val hasActiveKey = when (state.settings.aiProvider) {
        AiProvider.GEMINI -> state.settings.hasGeminiKey
        AiProvider.ANTHROPIC -> state.settings.hasAnthropicKey
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("AI & Dispensa", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Motore attivo: ${state.settings.aiProvider.label} · " +
                        if (state.settings.aiProvider == AiProvider.GEMINI) state.settings.geminiModel else state.settings.anthropicModel,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (!hasActiveKey) {
            item {
                ObsidianCard(
                    backgroundColor = BrandColors.AmberSoft.copy(alpha = 0.45f),
                    borderColor = BrandColors.Amber
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = BrandColors.Amber)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("API Key AI non ancora impostata", fontWeight = FontWeight.SemiBold, color = BrandColors.Amber)
                            Text(
                                "Inserisci la tua chiave personale Gemini (disponibile anche con tier gratuito) o Anthropic in Profilo.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onGoToAiSettings,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandColors.Amber, contentColor = BrandColors.Obsidian)
                    ) {
                        Text("Configura API Key")
                    }
                }
            }
        }

        // 3 Scanner action cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScannerActionCard(
                    icon = Icons.Rounded.Kitchen,
                    title = "Scansiona Frigo / Dispensa",
                    subtitle = "Riconosce gli ingredienti e propone ricette compatibili col nucleo",
                    accent = BrandColors.Emerald,
                    onCamera = { onLaunchCamera(ScanTarget.FRIDGE) },
                    onGallery = { onLaunchGallery(ScanTarget.FRIDGE) }
                )
                ScannerActionCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "Scansiona Scontrino",
                    subtitle = "Legge i prezzi pagati e aggiorna il listino reale del supermercato",
                    accent = BrandColors.Sky,
                    onCamera = { onLaunchCamera(ScanTarget.RECEIPT) },
                    onGallery = { onLaunchGallery(ScanTarget.RECEIPT) }
                )
                ObsidianCard(borderColor = BrandColors.Amber.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = BrandColors.Amber)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Analizza Volantino Offerte", style = MaterialTheme.typography.titleMedium)
                            Text("Carica un PDF (anche multi-pagina) o fotografa le pagine in offerta", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onLaunchFlyerPdf,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("File PDF", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onLaunchCamera(ScanTarget.FLYER) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Foto", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onLaunchGallery(ScanTarget.FLYER) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Galleria", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Dynamic AI Scan state card
        when (val ai = state.aiState) {
            is AiScanUiState.Idle -> Unit
            is AiScanUiState.Loading -> {
                item {
                    ObsidianCard(borderColor = BrandColors.Emerald) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp), color = BrandColors.Emerald, strokeWidth = 3.dp)
                            Column {
                                Text("Elaborazione AI in corso...", style = MaterialTheme.typography.titleMedium)
                                Text(ai.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            is AiScanUiState.Error -> {
                item {
                    ObsidianCard(borderColor = BrandColors.Rose, backgroundColor = BrandColors.RoseSoft.copy(alpha = 0.35f)) {
                        Text("Operazione non riuscita", color = BrandColors.Rose, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(ai.message, style = MaterialTheme.typography.bodySmall, color = BrandColors.TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onResetAiState) { Text("Chiudi") }
                            if (!hasActiveKey) {
                                Button(onClick = onGoToAiSettings) { Text("Imposta API Key") }
                            }
                        }
                    }
                }
            }
            is AiScanUiState.PdfPagePicker -> {
                item {
                    ObsidianCard(borderColor = BrandColors.Amber) {
                        Text("Seleziona pagine del volantino (max 6)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Il PDF ha ${ai.pageCount} pagine (${String.format(java.util.Locale.ITALY, "%.1f", ai.sizeMb)} MB). Scegli solo le pagine alimentari per risparmiare token ed errori.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (0 until ai.pageCount).forEach { idx ->
                                FilterChip(
                                    selected = idx in ai.selectedPages,
                                    onClick = { onTogglePdfPage(idx) },
                                    label = { Text("Pag ${idx + 1}") }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onAnalyzePdfPages(ai.uri, ai.selectedPages) },
                                enabled = ai.selectedPages.isNotEmpty(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Analizza ${ai.selectedPages.size} pagine")
                            }
                            TextButton(onClick = onResetAiState) { Text("Annulla") }
                        }
                    }
                }
            }
            is AiScanUiState.PreviewFridge -> {
                item {
                    ObsidianCard(borderColor = BrandColors.Emerald) {
                        Text("Ingredienti riconosciuti (${ai.items.count { it.selected }}/${ai.items.size})", style = MaterialTheme.typography.titleMedium)
                        Text("Controlla e deseleziona eventuali errori prima di salvare in dispensa.", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        ai.items.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.selected,
                                    onCheckedChange = { checked ->
                                        val next = ai.items.toMutableList()
                                        next[idx] = item.copy(selected = checked)
                                        onUpdateFridgePreview(next)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.Medium)
                                    Text("${item.qty} · ${item.aisle}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (item.urgency == "alta") {
                                    PillBadge("Consumare prima", BrandColors.AmberSoft, BrandColors.Amber)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onConfirmFridge(ai.items) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Salva & vedi ricette")
                            }
                            TextButton(onClick = onResetAiState) { Text("Annulla") }
                        }
                    }
                }
            }
            is AiScanUiState.PreviewReceipt -> {
                val res = ai.result
                item {
                    ObsidianCard(borderColor = BrandColors.Sky) {
                        Text("Anteprima scontrino", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = res.supermarketName,
                            onValueChange = {
                                onUpdateReceiptPreview(res.copy(supermarketName = it))
                            },
                            label = { Text("Supermercato rilevato") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Data: ${res.dateText.ifBlank { "oggi" }} · Totale selezionato: ${formatEuro(res.items.filter { it.selected }.sumOf { it.price })}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(6.dp))
                        res.items.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.selected,
                                    onCheckedChange = { checked ->
                                        val next = res.items.toMutableList()
                                        next[idx] = item.copy(selected = checked)
                                        onUpdateReceiptPreview(res.copy(items = next))
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.Medium)
                                    Text("${item.qty} ${item.unit} · ${item.aisle}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(formatEuro(item.price), color = BrandColors.Emerald, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onConfirmReceipt(res) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Salva & aggiorna prezzi") }
                            TextButton(onClick = onResetAiState) { Text("Annulla") }
                        }
                    }
                }
            }
            is AiScanUiState.PreviewFlyer -> {
                val res = ai.result
                item {
                    ObsidianCard(borderColor = BrandColors.Amber) {
                        Text("Offerte trovate (${res.deals.count { it.selected }}/${res.deals.size})", style = MaterialTheme.typography.titleMedium)
                        Text("${res.supermarketName} · ${res.validityText.ifBlank { "validità non rilevata" }}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = replaceOldFlyer, onCheckedChange = { replaceOldFlyer = it })
                            Text("Sostituisci vecchie offerte di ${res.supermarketName}", style = MaterialTheme.typography.bodySmall)
                        }
                        res.deals.forEachIndexed { idx, d ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = d.selected,
                                    onCheckedChange = { checked ->
                                        val next = res.deals.toMutableList()
                                        next[idx] = d.copy(selected = checked)
                                        onUpdateFlyerPreview(res.copy(deals = next))
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(d.productName, fontWeight = FontWeight.Medium)
                                    val extra = buildList {
                                        d.discountPct?.let { add("-$it%") }
                                        if (d.loyaltyCard) add("carta fedeltà")
                                    }.joinToString(" · ")
                                    Text(if (extra.isNotBlank()) extra else d.aisle, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(formatEuro(d.promoPrice), color = BrandColors.Amber, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onConfirmFlyer(res, replaceOldFlyer) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Salva offerte") }
                            TextButton(onClick = onResetAiState) { Text("Annulla") }
                        }
                    }
                }
            }
        }

        // Sub-tabs
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Dispensa (${state.pantry.size})",
                    "Offerte (${state.flyerDeals.size})",
                    "Scontrini (${state.receipts.size})",
                    "Nutrizione"
                ).forEachIndexed { i, lbl ->
                    FilterChip(
                        selected = subTab == i,
                        onClick = { subTab = i },
                        label = { Text(lbl) }
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { showAddPantryDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Aggiungi a mano")
                        }
                        if (state.pantry.isNotEmpty()) {
                            OutlinedButton(onClick = onGoToRecipesFromFridge, modifier = Modifier.weight(1f)) {
                                Text("Ricette dal frigo")
                            }
                            IconButton(onClick = onClearPantry) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Svuota", tint = BrandColors.Rose)
                            }
                        }
                    }
                }
                if (state.pantry.isEmpty()) {
                    item {
                        ObsidianCard {
                            Text("Dispensa vuota", style = MaterialTheme.typography.titleMedium)
                            Text("Scansiona una foto del frigo o aggiungi ingredienti a mano.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else {
                    items(state.pantry, key = { it.id }) { p ->
                        ObsidianCard {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(p.name, fontWeight = FontWeight.Medium)
                                        if (p.urgency == "alta") PillBadge("Priorità", BrandColors.AmberSoft, BrandColors.Amber)
                                    }
                                    Text("${p.qtyText} · ${p.aisle}", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { onDeletePantry(p) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = BrandColors.TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                if (state.flyerDeals.isNotEmpty()) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onClearDeals) {
                                Text("Rimuovi tutte le offerte", color = BrandColors.Rose)
                            }
                        }
                    }
                }
                if (state.flyerDeals.isEmpty()) {
                    item {
                        ObsidianCard {
                            Text("Nessuna offerta caricata", style = MaterialTheme.typography.titleMedium)
                            Text("Carica un volantino PDF o foto per evidenziare automaticamente gli sconti nella Lista.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else {
                    items(state.flyerDeals, key = { it.id }) { d ->
                        ObsidianCard {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(d.productName, fontWeight = FontWeight.Medium)
                                        d.discountPct?.let {
                                            PillBadge("-$it%", BrandColors.AmberSoft, BrandColors.Amber)
                                        }
                                    }
                                    Text(
                                        "${d.supermarketName}" +
                                            (if (d.validityText.isNotBlank()) " · ${d.validityText}" else "") +
                                            (if (d.requiresLoyaltyCard) " · carta fedeltà" else ""),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Text(formatEuro(d.promoPrice), color = BrandColors.Emerald, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { onDeleteDeal(d) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Elimina", tint = BrandColors.TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                if (state.receipts.isEmpty()) {
                    item {
                        ObsidianCard {
                            Text("Nessuno scontrino salvato", style = MaterialTheme.typography.titleMedium)
                            Text("Ogni scontrino confermato aggiorna automaticamente i prezzi reali del supermercato nel database locale.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else {
                    items(state.receipts, key = { it.id }) { r ->
                        ObsidianCard {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.supermarketName, style = MaterialTheme.typography.titleMedium)
                                    Text("${r.dateText} · ${r.itemCount} righe usate per prezzi reali", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(formatEuro(r.totalAmount), color = BrandColors.Sky, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { onDeleteReceipt(r) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = BrandColors.TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    ObsidianCard {
                        Text("Valori nutrizionali (Open Food Facts)", style = MaterialTheme.typography.titleMedium)
                        Text("Database pubblico gratuito, nessuna API key richiesta.", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = nutQuery,
                                onValueChange = { nutQuery = it },
                                placeholder = { Text("es. pasta barilla, yogurt greco") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = { onSearchNutrition(nutQuery) }, enabled = !state.nutritionLoading) {
                                Text("Cerca")
                            }
                        }
                        if (state.nutritionLoading) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        state.nutritionError?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, color = BrandColors.Amber, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                items(state.nutritionResults) { n ->
                    ObsidianCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(n.productName, fontWeight = FontWeight.SemiBold)
                                if (n.brand.isNotBlank()) Text(n.brand, style = MaterialTheme.typography.bodySmall)
                            }
                            if (n.nutriScore != "—") {
                                PillBadge("Nutri-Score ${n.nutriScore}", BrandColors.EmeraldSoft, BrandColors.Emerald)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Per 100g: ${n.kcal} · P: ${n.proteins} · C: ${n.carbs} · G: ${n.fats} · Fibre: ${n.fiber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandColors.TextPrimary
                        )
                    }
                }
            }
        }
    }

    if (showAddPantryDialog) {
        var name by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("1 pz") }
        var aisle by remember { mutableStateOf(Aisles.PRODUCE) }
        AlertDialog(
            onDismissRequest = { showAddPantryDialog = false },
            containerColor = BrandColors.SurfaceDark,
            title = { Text("Aggiungi in dispensa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ingrediente") }, singleLine = true)
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantità") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(Aisles.PRODUCE, Aisles.DAIRY, Aisles.MEAT_FISH, Aisles.PANTRY).forEach { a ->
                            FilterChip(selected = aisle == a, onClick = { aisle = a }, label = { Text(a.split(" ").first()) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddManualPantry(name, qty, aisle, "normale")
                    showAddPantryDialog = false
                }) { Text("Salva") }
            },
            dismissButton = {
                TextButton(onClick = { showAddPantryDialog = false }) { Text("Annulla") }
            }
        )
    }
}

@Composable
private fun ScannerActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    onCamera: () -> Unit,
    onGallery: () -> Unit
) {
    ObsidianCard(borderColor = accent.copy(alpha = 0.45f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = accent)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onCamera, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Scatta foto")
            }
            OutlinedButton(onClick = onGallery, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Galleria")
            }
        }
    }
}
