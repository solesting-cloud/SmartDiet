package com.spesasmart.app.data

import org.json.JSONArray
import org.json.JSONObject

object Aisles {
    const val PRODUCE = "Ortofrutta"
    const val MEAT_FISH = "Carne e Pesce"
    const val DAIRY = "Latticini e Uova"
    const val PASTA_BAKERY = "Pasta, Riso e Pane"
    const val PANTRY = "Dispensa e Conserve"
    const val FROZEN = "Surgelati"
    const val OTHER = "Bevande e Altro"

    val ordered = listOf(PRODUCE, MEAT_FISH, DAIRY, PASTA_BAKERY, PANTRY, FROZEN, OTHER)

    fun normalize(raw: String): String {
        val s = raw.lowercase()
        return when {
            "frutta" in s || "verdur" in s || "orto" in s -> PRODUCE
            "carne" in s || "pesce" in s || "poll" in s || "mace" in s -> MEAT_FISH
            "latt" in s || "uov" in s || "formagg" in s || "fresch" in s -> DAIRY
            "pasta" in s || "riso" in s || "pane" in s || "farina" in s || "forno" in s -> PASTA_BAKERY
            "surgel" in s || "congel" in s -> FROZEN
            "dispens" in s || "conserv" in s || "scatola" in s || "spezi" in s || "olio" in s -> PANTRY
            "bevand" in s || "acqua" in s -> OTHER
            else -> PANTRY
        }
    }
}

object DietTypes {
    const val OMNIVORE = "Onnivoro"
    const val VEGETARIAN = "Vegetariano"
    const val VEGAN = "Vegano"
    const val PESCATARIAN = "Pescetariano"
    const val GLUTEN_FREE = "Senza glutine"
    const val LACTOSE_FREE = "Senza lattosio"

    val all = listOf(OMNIVORE, VEGETARIAN, VEGAN, PESCATARIAN, GLUTEN_FREE, LACTOSE_FREE)
}

object Allergens {
    val all = listOf(
        "glutine", "lattosio", "uova", "frutta a guscio", "arachidi",
        "pesce", "crostacei", "soia", "sesamo", "sedano", "senape", "nichel"
    )
}

object Appliances {
    val all = listOf(
        "Fornelli", "Forno", "Friggitrice ad aria", "Microonde",
        "Pentola a pressione", "Robot / Bimby"
    )
}

enum class AiProvider(val id: String, val label: String, val defaultModel: String) {
    GEMINI("GEMINI", "Google Gemini", "gemini-3.5-flash-lite"),
    ANTHROPIC("ANTHROPIC", "Anthropic Claude", "claude-sonnet-5-5");

    companion object {
        fun fromId(id: String): AiProvider = entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

data class RecipeIngredient(
    val name: String,
    val qty: Double,
    val unit: String,
    val aisle: String,
    val optional: Boolean = false
)

data class RecipeStep(
    val text: String,
    val timerMinutes: Int = 0
)

fun List<RecipeIngredient>.toJson(): String {
    val arr = JSONArray()
    forEach {
        arr.put(JSONObject().apply {
            put("name", it.name)
            put("qty", it.qty)
            put("unit", it.unit)
            put("aisle", it.aisle)
            put("optional", it.optional)
        })
    }
    return arr.toString()
}

fun parseRecipeIngredients(json: String): List<RecipeIngredient> = runCatching {
    val arr = JSONArray(json)
    buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                RecipeIngredient(
                    name = o.optString("name", ""),
                    qty = o.optDouble("qty", 1.0),
                    unit = o.optString("unit", "pz"),
                    aisle = o.optString("aisle", Aisles.PANTRY),
                    optional = o.optBoolean("optional", false)
                )
            )
        }
    }
}.getOrDefault(emptyList())

fun List<RecipeStep>.stepsToJson(): String {
    val arr = JSONArray()
    forEach {
        arr.put(JSONObject().apply {
            put("text", it.text)
            put("timerMinutes", it.timerMinutes)
        })
    }
    return arr.toString()
}

fun parseRecipeSteps(json: String): List<RecipeStep> = runCatching {
    val arr = JSONArray(json)
    buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                RecipeStep(
                    text = o.optString("text", ""),
                    timerMinutes = o.optInt("timerMinutes", 0)
                )
            )
        }
    }
}.getOrDefault(emptyList())

data class StoreComparison(
    val supermarket: SupermarketEntity,
    val estimatedTotal: Double,
    val receiptBackedCount: Int,
    val estimatedItemCount: Int,
    val isCheapest: Boolean = false
)

data class FridgeScanItem(
    val name: String,
    val qty: String,
    val aisle: String,
    val urgency: String = "normale",
    val selected: Boolean = true
)

data class ReceiptScanItem(
    val name: String,
    val qty: Double,
    val unit: String,
    val price: Double,
    val aisle: String,
    val selected: Boolean = true
)

data class ReceiptScanResult(
    val supermarketName: String,
    val dateText: String,
    val totalAmount: Double,
    val items: List<ReceiptScanItem>
)

data class FlyerScanItem(
    val productName: String,
    val promoPrice: Double,
    val regularPrice: Double?,
    val discountPct: Int?,
    val loyaltyCard: Boolean,
    val aisle: String,
    val selected: Boolean = true
)

data class FlyerScanResult(
    val supermarketName: String,
    val validityText: String,
    val deals: List<FlyerScanItem>
)

data class NutritionInfo(
    val productName: String,
    val brand: String,
    val kcal: String,
    val proteins: String,
    val carbs: String,
    val fats: String,
    val fiber: String,
    val nutriScore: String
)

data class AppSettings(
    val selectedSupermarketId: Long = 1L,
    val weeklyBudget: Double = 90.0,
    val maxWeekdayMinutes: Int = 35,
    val includeLunch: Boolean = false,
    val includeDinner: Boolean = true,
    val cookDays: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val appliances: Set<String> = setOf("Fornelli", "Forno", "Friggitrice ad aria", "Microonde"),
    val aiProvider: AiProvider = AiProvider.GEMINI,
    val geminiModel: String = AiProvider.GEMINI.defaultModel,
    val anthropicModel: String = AiProvider.ANTHROPIC.defaultModel,
    val hasGeminiKey: Boolean = false,
    val hasAnthropicKey: Boolean = false
)

fun normalizeIngredientKey(raw: String): String {
    var s = raw.lowercase().trim()
    val accents = mapOf(
        'à' to 'a', 'è' to 'e', 'é' to 'e', 'ì' to 'i',
        'ò' to 'o', 'ù' to 'u'
    )
    accents.forEach { (k, v) -> s = s.replace(k, v) }
    s = s.replace(Regex("[^a-z0-9 ]"), " ")
    s = s.replace(Regex("\\s+"), " ").trim()
    return s
}

fun formatEuro(value: Double): String {
    return String.format(java.util.Locale.ITALY, "%.2f €", value)
}
