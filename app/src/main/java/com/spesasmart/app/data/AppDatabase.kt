package com.spesasmart.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Dao
interface SupermarketDao {
    @Query("SELECT * FROM supermarkets ORDER BY id ASC")
    fun observeAll(): Flow<List<SupermarketEntity>>

    @Query("SELECT * FROM supermarkets ORDER BY id ASC")
    suspend fun getAll(): List<SupermarketEntity>

    @Query("SELECT COUNT(*) FROM supermarkets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SupermarketEntity): Long

    @Update
    suspend fun update(item: SupermarketEntity)

    @Delete
    suspend fun delete(item: SupermarketEntity)
}

@Dao
interface HouseholdDao {
    @Query("SELECT * FROM household_members ORDER BY id ASC")
    fun observeAll(): Flow<List<HouseholdMemberEntity>>

    @Query("SELECT * FROM household_members ORDER BY id ASC")
    suspend fun getAll(): List<HouseholdMemberEntity>

    @Query("SELECT COUNT(*) FROM household_members")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: HouseholdMemberEntity): Long

    @Update
    suspend fun update(item: HouseholdMemberEntity)

    @Delete
    suspend fun delete(item: HouseholdMemberEntity)
}

@Dao
interface IngredientDao {
    @Query("SELECT * FROM ingredients ORDER BY name ASC")
    fun observeAll(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM ingredients ORDER BY name ASC")
    suspend fun getAll(): List<IngredientEntity>

    @Query("SELECT COUNT(*) FROM ingredients")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: IngredientEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<IngredientEntity>): List<Long>
}

@Dao
interface StorePriceDao {
    @Query("SELECT * FROM store_prices")
    fun observeAll(): Flow<List<StorePriceEntity>>

    @Query("SELECT * FROM store_prices")
    suspend fun getAll(): List<StorePriceEntity>

    @Query("SELECT * FROM store_prices WHERE supermarketId = :storeId")
    suspend fun getForStore(storeId: Long): List<StorePriceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: StorePriceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<StorePriceEntity>)
}

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes ORDER BY favorite DESC, title ASC")
    fun observeAll(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes ORDER BY title ASC")
    suspend fun getAll(): List<RecipeEntity>

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RecipeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RecipeEntity>)

    @Update
    suspend fun update(item: RecipeEntity)

    @Delete
    suspend fun delete(item: RecipeEntity)
}

@Dao
interface MealPlanDao {
    @Query("SELECT * FROM meal_plan ORDER BY dayOfWeek ASC, mealSlot ASC")
    fun observeAll(): Flow<List<MealPlanEntity>>

    @Query("SELECT * FROM meal_plan ORDER BY dayOfWeek ASC, mealSlot ASC")
    suspend fun getAll(): List<MealPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MealPlanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MealPlanEntity>)

    @Update
    suspend fun update(item: MealPlanEntity)

    @Query("DELETE FROM meal_plan")
    suspend fun clearAll()

    @Delete
    suspend fun delete(item: MealPlanEntity)
}

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping_items ORDER BY isChecked ASC, aisle ASC, name ASC")
    fun observeAll(): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items")
    suspend fun getAll(): List<ShoppingItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ShoppingItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ShoppingItemEntity>)

    @Update
    suspend fun update(item: ShoppingItemEntity)

    @Delete
    suspend fun delete(item: ShoppingItemEntity)

    @Query("DELETE FROM shopping_items WHERE isManual = 0")
    suspend fun clearGenerated()

    @Query("DELETE FROM shopping_items WHERE isChecked = 1")
    suspend fun clearChecked()
}

@Dao
interface PantryDao {
    @Query("SELECT * FROM pantry_items ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<PantryItemEntity>>

    @Query("SELECT * FROM pantry_items")
    suspend fun getAll(): List<PantryItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PantryItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PantryItemEntity>)

    @Delete
    suspend fun delete(item: PantryItemEntity)

    @Query("DELETE FROM pantry_items")
    suspend fun clearAll()
}

@Dao
interface FlyerDealDao {
    @Query("SELECT * FROM flyer_deals ORDER BY addedAt DESC, discountPct DESC")
    fun observeAll(): Flow<List<FlyerDealEntity>>

    @Query("SELECT * FROM flyer_deals")
    suspend fun getAll(): List<FlyerDealEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FlyerDealEntity>)

    @Delete
    suspend fun delete(item: FlyerDealEntity)

    @Query("DELETE FROM flyer_deals WHERE supermarketId = :storeId")
    suspend fun clearForStore(storeId: Long)

    @Query("DELETE FROM flyer_deals")
    suspend fun clearAll()
}

@Dao
interface ReceiptDao {
    @Query("SELECT * FROM receipts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ReceiptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ReceiptEntity): Long

    @Delete
    suspend fun delete(item: ReceiptEntity)
}

@Database(
    entities = [
        SupermarketEntity::class,
        HouseholdMemberEntity::class,
        IngredientEntity::class,
        StorePriceEntity::class,
        RecipeEntity::class,
        MealPlanEntity::class,
        ShoppingItemEntity::class,
        PantryItemEntity::class,
        FlyerDealEntity::class,
        ReceiptEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun supermarketDao(): SupermarketDao
    abstract fun householdDao(): HouseholdDao
    abstract fun ingredientDao(): IngredientDao
    abstract fun storePriceDao(): StorePriceDao
    abstract fun recipeDao(): RecipeDao
    abstract fun mealPlanDao(): MealPlanDao
    abstract fun shoppingDao(): ShoppingDao
    abstract fun pantryDao(): PantryDao
    abstract fun flyerDealDao(): FlyerDealDao
    abstract fun receiptDao(): ReceiptDao

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            if (supermarketDao().count() == 0) {
                val stores = SeedData.defaultSupermarkets()
                stores.forEach { supermarketDao().insert(it) }
            }
            if (householdDao().count() == 0) {
                SeedData.defaultHousehold().forEach { householdDao().insert(it) }
            }
            if (ingredientDao().count() == 0) {
                val allStores = supermarketDao().getAll()
                val ingList = SeedData.defaultIngredients()
                val ids = ingredientDao().insertAll(ingList)
                val prices = mutableListOf<StorePriceEntity>()
                ingList.forEachIndexed { idx, ing ->
                    val ingId = ids[idx]
                    allStores.forEach { store ->
                        val est = kotlin.math.round(ing.basePricePerUnit * store.priceMultiplier * 100.0) / 100.0
                        prices.add(
                            StorePriceEntity(
                                ingredientId = ingId,
                                supermarketId = store.id,
                                pricePerUnit = est,
                                source = "ESTIMATED"
                            )
                        )
                    }
                }
                storePriceDao().upsertAll(prices)
            }
            if (recipeDao().count() == 0) {
                recipeDao().insertAll(SeedData.defaultRecipes())
            }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        private val seedMutex = Mutex()

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "spesasmart.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
