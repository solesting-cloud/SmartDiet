package com.spesasmart.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "spesasmart_prefs")

object ApiKeyCipher {
    private const val KEY_ALIAS = "spesasmart_api_key_aes"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    fun encrypt(plain: String): String {
        if (plain.isBlank()) return ""
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val enc = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(enc, Base64.NO_WRAP)
            "$ivB64:$dataB64"
        }.getOrDefault("")
    }

    fun decrypt(stored: String): String {
        if (stored.isBlank() || ":" !in stored) return ""
        return runCatching {
            val parts = stored.split(":", limit = 2)
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val enc = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(enc), Charsets.UTF_8)
        }.getOrDefault("")
    }
}

class PrefsManager(private val context: Context) {
    private object Keys {
        val SELECTED_STORE_ID = longPreferencesKey("selected_store_id")
        val WEEKLY_BUDGET = doublePreferencesKey("weekly_budget")
        val MAX_WEEKDAY_MIN = intPreferencesKey("max_weekday_min")
        val INCLUDE_LUNCH = booleanPreferencesKey("include_lunch")
        val INCLUDE_DINNER = booleanPreferencesKey("include_dinner")
        val COOK_DAYS = stringPreferencesKey("cook_days")
        val APPLIANCES = stringPreferencesKey("appliances")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val ANTHROPIC_MODEL = stringPreferencesKey("anthropic_model")
        val GEMINI_KEY_ENC = stringPreferencesKey("gemini_key_enc")
        val ANTHROPIC_KEY_ENC = stringPreferencesKey("anthropic_key_enc")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { p ->
        val days = (p[Keys.COOK_DAYS] ?: "1,2,3,4,5,6,7")
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
            .ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }

        val apps = (p[Keys.APPLIANCES] ?: "Fornelli,Forno,Friggitrice ad aria,Microonde")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
            .ifEmpty { setOf("Fornelli") }

        AppSettings(
            selectedSupermarketId = p[Keys.SELECTED_STORE_ID] ?: 1L,
            weeklyBudget = p[Keys.WEEKLY_BUDGET] ?: 90.0,
            maxWeekdayMinutes = p[Keys.MAX_WEEKDAY_MIN] ?: 35,
            includeLunch = p[Keys.INCLUDE_LUNCH] ?: false,
            includeDinner = p[Keys.INCLUDE_DINNER] ?: true,
            cookDays = days,
            appliances = apps,
            aiProvider = AiProvider.fromId(p[Keys.AI_PROVIDER] ?: AiProvider.GEMINI.id),
            geminiModel = p[Keys.GEMINI_MODEL] ?: AiProvider.GEMINI.defaultModel,
            anthropicModel = p[Keys.ANTHROPIC_MODEL] ?: AiProvider.ANTHROPIC.defaultModel,
            hasGeminiKey = !p[Keys.GEMINI_KEY_ENC].isNullOrBlank(),
            hasAnthropicKey = !p[Keys.ANTHROPIC_KEY_ENC].isNullOrBlank()
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun setSelectedStore(id: Long) {
        context.dataStore.edit { it[Keys.SELECTED_STORE_ID] = id }
    }

    suspend fun updateKitchenPrefs(
        weeklyBudget: Double,
        maxWeekdayMinutes: Int,
        includeLunch: Boolean,
        includeDinner: Boolean,
        cookDays: Set<Int>,
        appliances: Set<String>
    ) {
        context.dataStore.edit {
            it[Keys.WEEKLY_BUDGET] = weeklyBudget.coerceAtLeast(10.0)
            it[Keys.MAX_WEEKDAY_MIN] = maxWeekdayMinutes.coerceIn(10, 120)
            it[Keys.INCLUDE_LUNCH] = includeLunch
            it[Keys.INCLUDE_DINNER] = includeDinner
            it[Keys.COOK_DAYS] = cookDays.sorted().joinToString(",")
            it[Keys.APPLIANCES] = appliances.joinToString(",")
        }
    }

    suspend fun updateAiSettings(
        provider: AiProvider,
        geminiModel: String,
        anthropicModel: String
    ) {
        context.dataStore.edit {
            it[Keys.AI_PROVIDER] = provider.id
            it[Keys.GEMINI_MODEL] = geminiModel.trim().ifEmpty { AiProvider.GEMINI.defaultModel }
            it[Keys.ANTHROPIC_MODEL] = anthropicModel.trim().ifEmpty { AiProvider.ANTHROPIC.defaultModel }
        }
    }

    suspend fun saveApiKey(provider: AiProvider, plainKey: String) {
        val enc = if (plainKey.isBlank()) "" else ApiKeyCipher.encrypt(plainKey.trim())
        context.dataStore.edit {
            when (provider) {
                AiProvider.GEMINI -> it[Keys.GEMINI_KEY_ENC] = enc
                AiProvider.ANTHROPIC -> it[Keys.ANTHROPIC_KEY_ENC] = enc
            }
        }
    }

    suspend fun getApiKey(provider: AiProvider): String {
        val p = context.dataStore.data.first()
        val enc = when (provider) {
            AiProvider.GEMINI -> p[Keys.GEMINI_KEY_ENC] ?: ""
            AiProvider.ANTHROPIC -> p[Keys.ANTHROPIC_KEY_ENC] ?: ""
        }
        return ApiKeyCipher.decrypt(enc)
    }
}
