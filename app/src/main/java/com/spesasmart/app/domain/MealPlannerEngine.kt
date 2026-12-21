package com.spesasmart.app.domain

import com.spesasmart.app.data.*
import kotlin.math.abs
import kotlin.math.round

data class RecipeCompatibility(
    val compatible: Boolean,
    val warnings: List<String>
)

object MealPlannerEngine {

    val dayNames = mapOf(
        1 to "Lun", 2 to "Mar", 3 to "Mer", 4 to "Gio",
        5 to "Ven", 6 to "Sab", 7 to "Dom"
    )

    val dayNamesFull = mapOf(
        1 to "Lunedì", 2 to "Martedì", 3 to "Mercoledì", 4 to "Giovedì",
        5 to "Venerdì", 6 to "Sabato", 7 to "Domenica"
    )

    fun totalPortionFactor(members: List<HouseholdMemberEntity>): Double {
        if (members.isEmpty()) return 2.0
        return members.sumOf { it.portionFactor.coerceAtLeast(0.2) }
    }

    fun checkCompatibility(
        recipe: RecipeEntity,
        members: List<HouseholdMemberEntity>
    ): RecipeCompatibility {
        if (members.isEmpty()) return RecipeCompatibility(true, emptyList())
        val warnings = mutableListOf<String>()
        val recAllergens = recipe.allergensCsv.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val recTags = recipe.dietTagsCsv.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val recText = (recipe.title + " " + recipe.ingredientsJson).lowercase()

        for (m in members) {
            val memberAllergens = m.allergensCsv.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            for (al in memberAllergens) {
                if (al in recAllergens) {
                    warnings.add("${m.name}: contiene $al")
                }
            }
            val disliked = m.dislikedFoodsCsv.split(",").map { it.trim().lowercase() }.filter { it.length >= 3 }
            for (d in disliked) {
                if (d in recText) {
                    warnings.add("${m.name}: evita \"$d\"")
                }
            }
            when (m.dietType) {
                DietTypes.VEGAN -> if ("vegano" !in recTags) warnings.add("${m.name}: non vegana")
                DietTypes.VEGETARIAN -> if ("vegetariano" !in recTags && "vegano" !in recTags) warnings.add("${m.name}: non vegetariana")
                DietTypes.PESCATARIAN -> if ("pescetariano" !in recTags && "vegetariano" !in recTags && "vegano" !in recTags) warnings.add("${m.name}: carne presente")
                DietTypes.GLUTEN_FREE -> if ("glutine" in recAllergens) warnings.add("${m.name}: contiene glutine")
                DietTypes.LACTOSE_FREE -> if ("lattosio" in recAllergens) warnings.add("${m.name}: contiene lattosio")
            }
        }
        return RecipeCompatibility(warnings.isEmpty(), warnings.distinct())
    }

    fun generateWeeklyPlan(
        recipes: List<RecipeEntity>,
        members: List<HouseholdMemberEntity>,
        settings: AppSettings
    ): List<MealPlanEntity> {
        if (recipes.isEmpty()) return emptyList()

        val compatible = recipes.filter { checkCompatibility(it, members).compatible }
        val basePool = if (compatible.isNotEmpty()) compatible else recipes
        val appliancePool = basePool.filter { it.appliance in settings.appliances }.ifEmpty { basePool }

        val usedIds = mutableSetOf<Long>()
        val result = mutableListOf<MealPlanEntity>()
        val slots = buildList {
            if (settings.includeLunch) add("PRANZO")
            if (settings.includeDinner) add("CENA")
            if (isEmpty()) add("CENA")
        }

        for (day in settings.cookDays.sorted()) {
            val isWeekend = day >= 6
            for (slot in slots) {
                val maxMin = if (isWeekend) 120 else settings.maxWeekdayMinutes
                var candidates = appliancePool.filter { it.prepMinutes <= maxMin }
                    .ifEmpty { appliancePool }

                val slotFiltered = candidates.filter {
                    it.mealType == "TUTTI" || it.mealType == slot
                }
                if (slotFiltered.isNotEmpty()) candidates = slotFiltered

                val fresh = candidates.filter { it.id !in usedIds }
                val pickPool = if (fresh.isNotEmpty()) fresh else candidates
                val chosen = pickPool.shuffled().first()
                usedIds.add(chosen.id)

                result.add(
                    MealPlanEntity(
                        dayOfWeek = day,
                        mealSlot = slot,
                        recipeId = chosen.id,
                        cooked = false
                    )
                )
            }
        }
        return result
    }

    private fun normalizeUnit(qty: Double, unit: String): Pair<Double, String> {
        return when (unit.lowercase().trim()) {
            "kg" -> qty * 1000.0 to "g"
            "l", "lt", "litri", "litro" -> qty * 1000.0 to "ml"
            else -> qty to unit.lowercase().trim()
        }
    }

    fun resolveIngredientPrice(
        name: String,
        qty: Double,
        unit: String,
        storeId: Long,
        storeMultiplier: Double,
        ingredientsByKey: Map<String, IngredientEntity>,
        pricesByKey: Map<Pair<Long, Long>, StorePriceEntity>
    ): Pair<Double, Boolean> {
        val key = normalizeIngredientKey(name)
        val matched = ingredientsByKey[key]
            ?: ingredientsByKey.entries.firstOrNull { (k, _) ->
                k.length >= 4 && (key.contains(k) || k.contains(key))
            }?.value

        val (normQty, normUnit) = normalizeUnit(qty, unit)

        if (matched == null) {
            val rough = when (normUnit) {
                "g", "ml" -> normQty * 0.005 * storeMultiplier
                else -> normQty * 1.20 * storeMultiplier
            }
            return (round(rough * 100.0) / 100.0) to false
        }

        val storePrice = pricesByKey[matched.id to storeId]
        val unitPrice = storePrice?.pricePerUnit ?: (matched.basePricePerUnit * storeMultiplier)
        val isReceipt = storePrice?.source == "RECEIPT"

        val (_, baseUnit) = normalizeUnit(1.0, matched.defaultUnit)
        val total = if (normUnit == baseUnit) {
            normQty * unitPrice
        } else if (baseUnit == "g" && normUnit == "pz") {
            normQty * 120.0 * unitPrice
        } else if (baseUnit == "pz" && normUnit == "g") {
            (normQty / 120.0) * unitPrice
        } else {
            normQty * unitPrice
        }
        return (round(total.coerceAtLeast(0.05) * 100.0) / 100.0) to isReceipt
    }

    fun estimateRecipeCost(
        recipe: RecipeEntity,
        portionFactor: Double,
        store: SupermarketEntity,
        ingredients: List<IngredientEntity>,
        storePrices: List<StorePriceEntity>
    ): Double {
        val ingMap = ingredients.associateBy { it.normalizedKey }
        val priceMap = storePrices.associateBy { it.ingredientId to it.supermarketId }
        val scale = portionFactor / recipe.servingsBase.coerceAtLeast(1).toDouble()
        val items = parseRecipeIngredients(recipe.ingredientsJson)
        val total = items.filter { !it.optional }.sumOf { ri ->
            resolveIngredientPrice(ri.name, ri.qty * scale, ri.unit, store.id, store.priceMultiplier, ingMap, priceMap).first
        }
        return round(total * 100.0) / 100.0
    }

    fun buildShoppingList(
        plan: List<MealPlanEntity>,
        recipes: List<RecipeEntity>,
        members: List<HouseholdMemberEntity>,
        store: SupermarketEntity,
        ingredients: List<IngredientEntity>,
        storePrices: List<StorePriceEntity>,
        deals: List<FlyerDealEntity>
    ): List<ShoppingItemEntity> {
        val recipeMap = recipes.associateBy { it.id }
        val ingMap = ingredients.associateBy { it.normalizedKey }
        val priceMap = storePrices.associateBy { it.ingredientId to it.supermarketId }
        val factor = totalPortionFactor(members)

        class Acc(var name: String, var aisle: String, var qty: Double, var unit: String)
        val grouped = linkedMapOf<String, Acc>()

        for (mp in plan) {
            val recipe = recipeMap[mp.recipeId] ?: continue
            val scale = factor / recipe.servingsBase.coerceAtLeast(1).toDouble()
            for (ri in parseRecipeIngredients(recipe.ingredientsJson)) {
                val (nQty, nUnit) = normalizeUnit(ri.qty * scale, ri.unit)
                val key = "${normalizeIngredientKey(ri.name)}|$nUnit"
                val existing = grouped[key]
                if (existing == null) {
                    grouped[key] = Acc(ri.name, ri.aisle, nQty, nUnit)
                } else {
                    existing.qty += nQty
                }
            }
        }

        val activeDeals = deals.filter { it.supermarketId == store.id }
            .ifEmpty { deals }

        return grouped.entries.map { (_, acc) ->
            val nKey = normalizeIngredientKey(acc.name)
            val (price, isReceipt) = resolveIngredientPrice(
                acc.name, acc.qty, acc.unit, store.id, store.priceMultiplier, ingMap, priceMap
            )
            val deal = findMatchingDeal(nKey, activeDeals)
            val badgeNote = if (deal != null) {
                val pct = deal.discountPct?.let { "-$it% " } ?: ""
                val card = if (deal.requiresLoyaltyCard) " (carta)" else ""
                "$pct${deal.productName} a ${formatEuro(deal.promoPrice)}$card"
            } else ""
            val roundedQty = if (acc.unit in listOf("g", "ml")) round(acc.qty) else round(acc.qty * 10.0) / 10.0
            ShoppingItemEntity(
                name = acc.name,
                normalizedKey = nKey,
                aisle = acc.aisle,
                qty = roundedQty.coerceAtLeast(0.5),
                unit = acc.unit,
                estimatedPrice = price,
                isReceiptPriced = isReceipt,
                isChecked = false,
                isManual = false,
                onSaleBadge = deal != null,
                saleNote = badgeNote
            )
        }.sortedWith(compareBy({ Aisles.ordered.indexOf(it.aisle).let { i -> if (i < 0) 99 else i } }, { it.name }))
    }

    fun findMatchingDeal(normalizedIngKey: String, deals: List<FlyerDealEntity>): FlyerDealEntity? {
        if (normalizedIngKey.length < 3) return null
        val ingTokens = normalizedIngKey.split(" ").filter { it.length >= 4 }
        return deals.firstOrNull { d ->
            val dk = d.normalizedKey
            dk.contains(normalizedIngKey) ||
                normalizedIngKey.contains(dk) ||
                ingTokens.any { tok -> dk.contains(tok) }
        }
    }

    fun compareSupermarkets(
        plan: List<MealPlanEntity>,
        recipes: List<RecipeEntity>,
        members: List<HouseholdMemberEntity>,
        stores: List<SupermarketEntity>,
        ingredients: List<IngredientEntity>,
        storePrices: List<StorePriceEntity>
    ): List<StoreComparison> {
        if (stores.isEmpty() || plan.isEmpty()) return emptyList()
        val recipeMap = recipes.associateBy { it.id }
        val ingMap = ingredients.associateBy { it.normalizedKey }
        val priceMap = storePrices.associateBy { it.ingredientId to it.supermarketId }
        val factor = totalPortionFactor(members)

        val raw = stores.map { store ->
            var sum = 0.0
            var receiptCount = 0
            var estCount = 0
            for (mp in plan) {
                val r = recipeMap[mp.recipeId] ?: continue
                val scale = factor / r.servingsBase.coerceAtLeast(1).toDouble()
                for (ri in parseRecipeIngredients(r.ingredientsJson)) {
                    val (p, isRec) = resolveIngredientPrice(
                        ri.name, ri.qty * scale, ri.unit, store.id, store.priceMultiplier, ingMap, priceMap
                    )
                    sum += p
                    if (isRec) receiptCount++ else estCount++
                }
            }
            StoreComparison(
                supermarket = store,
                estimatedTotal = round(sum * 100.0) / 100.0,
                receiptBackedCount = receiptCount,
                estimatedItemCount = estCount
            )
        }.sortedBy { it.estimatedTotal }

        val minVal = raw.firstOrNull()?.estimatedTotal ?: 0.0
        return raw.map { it.copy(isCheapest = abs(it.estimatedTotal - minVal) < 0.01) }
    }

    fun fridgeMatchPercent(recipe: RecipeEntity, pantry: List<PantryItemEntity>): Pair<Int, Int> {
        val recItems = parseRecipeIngredients(recipe.ingredientsJson).filter { !it.optional }
        if (recItems.isEmpty() || pantry.isEmpty()) return 0 to recItems.size
        val pantryKeys = pantry.map { it.normalizedKey }
        var matched = 0
        for (ri in recItems) {
            val rk = normalizeIngredientKey(ri.name)
            val tokens = rk.split(" ").filter { it.length >= 4 }
            val hit = pantryKeys.any { pk ->
                pk.contains(rk) || rk.contains(pk) || tokens.any { pk.contains(it) }
            }
            if (hit) matched++
        }
        val pct = ((matched.toDouble() / recItems.size.toDouble()) * 100.0).toInt()
        return pct to recItems.size
    }

    fun formatQty(qty: Double, unit: String): String {
        val qStr = if (abs(qty - qty.toLong()) < 0.05) qty.toLong().toString()
        else String.format(java.util.Locale.ITALY, "%.1f", qty)
        return "$qStr $unit"
    }

    fun formatShoppingListText(items: List<ShoppingItemEntity>, storeName: String, budget: Double): String {
        val sb = StringBuilder()
        sb.appendLine("Lista della spesa - $storeName")
        sb.appendLine("Totale stimato: ${formatEuro(items.sumOf { it.estimatedPrice })} / Budget ${formatEuro(budget)}")
        sb.appendLine()
        val byAisle = items.filter { !it.isChecked }.groupBy { it.aisle }
        for (aisle in Aisles.ordered) {
            val list = byAisle[aisle] ?: continue
            sb.appendLine("[$aisle]")
            list.forEach {
                val sale = if (it.onSaleBadge) " (IN OFFERTA)" else ""
                sb.appendLine("• ${it.name}: ${formatQty(it.qty, it.unit)} (~${formatEuro(it.estimatedPrice)})$sale")
            }
            sb.appendLine()
        }
        return sb.toString().trim()
    }
}
