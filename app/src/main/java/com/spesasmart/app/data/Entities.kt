package com.spesasmart.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "supermarkets")
data class SupermarketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val accentHex: String = "#10B981",
    val priceMultiplier: Double = 1.0,
    val isDefault: Boolean = false,
    val notes: String = ""
)

@Entity(tableName = "household_members")
data class HouseholdMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isChild: Boolean = false,
    val portionFactor: Double = 1.0,
    val dietType: String = DietTypes.OMNIVORE,
    val allergensCsv: String = "",
    val dislikedFoodsCsv: String = ""
)

@Entity(tableName = "ingredients")
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedKey: String,
    val aisle: String,
    val defaultUnit: String,
    val basePricePerUnit: Double,
    val allergensCsv: String = ""
)

@Entity(
    tableName = "store_prices",
    primaryKeys = ["ingredientId", "supermarketId"]
)
data class StorePriceEntity(
    val ingredientId: Long,
    val supermarketId: Long,
    val pricePerUnit: Double,
    val source: String = "ESTIMATED", // "ESTIMATED" or "RECEIPT"
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val cuisine: String,
    val mealType: String = "CENA", // "CENA", "PRANZO", "TUTTI"
    val prepMinutes: Int,
    val appliance: String = "Fornelli",
    val servingsBase: Int = 2,
    val dietTagsCsv: String = "",
    val allergensCsv: String = "",
    val ingredientsJson: String,
    val stepsJson: String,
    val isCustom: Boolean = false,
    val favorite: Boolean = false
)

@Entity(tableName = "meal_plan")
data class MealPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int, // 1=Lun .. 7=Dom
    val mealSlot: String, // "PRANZO" | "CENA"
    val recipeId: Long,
    val cooked: Boolean = false
)

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedKey: String,
    val aisle: String,
    val qty: Double,
    val unit: String,
    val estimatedPrice: Double,
    val isReceiptPriced: Boolean = false,
    val isChecked: Boolean = false,
    val isManual: Boolean = false,
    val onSaleBadge: Boolean = false,
    val saleNote: String = ""
)

@Entity(tableName = "pantry_items")
data class PantryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedKey: String,
    val qtyText: String = "",
    val aisle: String = Aisles.PANTRY,
    val urgency: String = "normale", // "alta", "media", "normale"
    val source: String = "MANUALE",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "flyer_deals")
data class FlyerDealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val supermarketId: Long,
    val supermarketName: String,
    val productName: String,
    val normalizedKey: String,
    val promoPrice: Double,
    val regularPrice: Double? = null,
    val discountPct: Int? = null,
    val validityText: String = "",
    val requiresLoyaltyCard: Boolean = false,
    val aisle: String = Aisles.PANTRY,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "receipts")
data class ReceiptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val supermarketId: Long,
    val supermarketName: String,
    val dateText: String,
    val totalAmount: Double,
    val itemCount: Int,
    val itemsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)
