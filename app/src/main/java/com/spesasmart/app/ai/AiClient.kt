package com.spesasmart.app.ai

import android.util.Base64
import com.spesasmart.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AiMediaPart(
    val mimeType: String,
    val bytes: ByteArray
)

class AiClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(
        provider: AiProvider,
        model: String,
        apiKey: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val text = callModel(
                provider = provider,
                model = model,
                apiKey = apiKey,
                prompt = "Rispondi esclusivamente con questo JSON: {\"ok\": true, \"status\": \"connesso\"}",
                parts = emptyList()
            )
            if (text.contains("ok") || text.contains("connesso")) {
                "Connessione riuscita (${provider.label} · $model)"
            } else {
                "Risposta ricevuta: ${text.take(80)}"
            }
        }
    }

    suspend fun scanFridge(
        provider: AiProvider,
        model: String,
        apiKey: String,
        imageParts: List<AiMediaPart>
    ): Result<List<FridgeScanItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val prompt = """
                Analizza attentamente questa foto di frigorifero o dispensa.
                Elenca tutti gli ingredienti alimentari riconoscibili in italiano.
                Rispondi SOLO con JSON valido senza testo extra, con questa struttura esatta:
                {
                  "items": [
                    {
                      "name": "Nome ingrediente semplice (es. Zucchine, Uova, Latte)",
                      "qty": "stima sintetica (es. 3 pz, 1 L, 200 g)",
                      "aisle": "uno tra: Ortofrutta | Carne e Pesce | Latticini e Uova | Pasta, Riso e Pane | Dispensa e Conserve | Surgelati | Bevande e Altro",
                      "urgency": "alta | media | normale"
                    }
                  ]
                }
            """.trimIndent()

            val raw = callModel(provider, model, apiKey, prompt, imageParts)
            val json = parseCleanJson(raw)
            val arr = json.optJSONArray("items") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name", "").trim()
                    if (name.isEmpty()) continue
                    add(
                        FridgeScanItem(
                            name = name,
                            qty = o.optString("qty", "1 pz").trim(),
                            aisle = Aisles.normalize(o.optString("aisle", Aisles.PANTRY)),
                            urgency = o.optString("urgency", "normale").lowercase(),
                            selected = true
                        )
                    )
                }
            }
        }
    }

    suspend fun scanReceipt(
        provider: AiProvider,
        model: String,
        apiKey: String,
        imageParts: List<AiMediaPart>,
        knownStores: List<String>
    ): Result<ReceiptScanResult> = withContext(Dispatchers.IO) {
        runCatching {
            val storesStr = knownStores.joinToString(", ")
            val prompt = """
                Estrai i dati da questo scontrino di supermercato italiano.
                Catene preferite note: $storesStr. Se riconosci una di queste, usa quel nome esatto.
                Normalizza i nomi abbreviati in nomi leggibili italiani (es. "PETTO POLL AFF" -> "Petto di pollo").
                Rispondi SOLO con JSON valido senza testo extra:
                {
                  "supermarket": "Nome supermercato",
                  "date": "YYYY-MM-DD o data leggibile",
                  "total": 0.00,
                  "items": [
                    {
                      "name": "Nome ingrediente leggibile",
                      "qty": 1.0,
                      "unit": "g | ml | pz | lattina | conf",
                      "price": 2.49,
                      "aisle": "uno tra: Ortofrutta | Carne e Pesce | Latticini e Uova | Pasta, Riso e Pane | Dispensa e Conserve | Surgelati | Bevande e Altro"
                    }
                  ]
                }
                Nota: se lo scontrino indica peso in kg (es 0.450 kg), convertilo in g (qty=450, unit="g").
                Per "price" indica sempre il prezzo TOTALE pagato per quella riga in euro (numero decimale con punto).
            """.trimIndent()

            val raw = callModel(provider, model, apiKey, prompt, imageParts)
            val json = parseCleanJson(raw)
            val arr = json.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name", "").trim()
                    if (name.isEmpty()) continue
                    val price = o.optDouble("price", 0.0).coerceAtLeast(0.0)
                    add(
                        ReceiptScanItem(
                            name = name,
                            qty = o.optDouble("qty", 1.0).coerceAtLeast(0.1),
                            unit = o.optString("unit", "pz").trim().ifEmpty { "pz" },
                            price = price,
                            aisle = Aisles.normalize(o.optString("aisle", Aisles.PANTRY)),
                            selected = true
                        )
                    )
                }
            }
            val parsedTotal = json.optDouble("total", 0.0)
            ReceiptScanResult(
                supermarketName = json.optString("supermarket", knownStores.firstOrNull() ?: "Supermercato").trim(),
                dateText = json.optString("date", "").trim(),
                totalAmount = if (parsedTotal > 0.0) parsedTotal else items.sumOf { it.price },
                items = items
            )
        }
    }

    suspend fun scanFlyer(
        provider: AiProvider,
        model: String,
        apiKey: String,
        parts: List<AiMediaPart>,
        knownStores: List<String>,
        hintStore: String
    ): Result<FlyerScanResult> = withContext(Dispatchers.IO) {
        runCatching {
            val storesStr = knownStores.joinToString(", ")
            val prompt = """
                Analizza questo volantino di supermercato italiano (PDF o foto pagine).
                Estrai le principali offerte ALIMENTARI utili per cucinare e fare la spesa (ignora elettrodomestici, abbigliamento, casalinghi).
                Supermercato suggerito: $hintStore. Catene note: $storesStr.
                Estrai fino a 40 offerte alimentari chiare.
                Rispondi SOLO con JSON valido senza testo extra:
                {
                  "supermarket": "Nome catena",
                  "validity": "es. 18-24 dicembre",
                  "deals": [
                    {
                      "product": "Nome prodotto pulito (es. Petto di pollo, Passata di pomodoro)",
                      "promoPrice": 1.99,
                      "regularPrice": 3.49,
                      "discountPct": 43,
                      "loyaltyCard": false,
                      "aisle": "uno tra: Ortofrutta | Carne e Pesce | Latticini e Uova | Pasta, Riso e Pane | Dispensa e Conserve | Surgelati | Bevande e Altro"
                    }
                  ]
                }
                Usa null per regularPrice o discountPct se non indicati sul volantino.
            """.trimIndent()

            val raw = callModel(provider, model, apiKey, prompt, parts)
            val json = parseCleanJson(raw)
            val arr = json.optJSONArray("deals") ?: JSONArray()
            val deals = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val prod = o.optString("product", "").trim()
                    val promo = o.optDouble("promoPrice", -1.0)
                    if (prod.isEmpty() || promo <= 0.0) continue
                    val reg = if (o.isNull("regularPrice")) null else o.optDouble("regularPrice", -1.0).takeIf { it > 0 }
                    val pct = if (o.isNull("discountPct")) null else o.optInt("discountPct", 0).takeIf { it in 1..95 }
                    add(
                        FlyerScanItem(
                            productName = prod,
                            promoPrice = promo,
                            regularPrice = reg,
                            discountPct = pct,
                            loyaltyCard = o.optBoolean("loyaltyCard", false),
                            aisle = Aisles.normalize(o.optString("aisle", Aisles.PANTRY)),
                            selected = true
                        )
                    )
                }
            }
            FlyerScanResult(
                supermarketName = json.optString("supermarket", hintStore).trim().ifEmpty { hintStore },
                validityText = json.optString("validity", "").trim(),
                deals = deals
            )
        }
    }

    private fun callModel(
        provider: AiProvider,
        model: String,
        apiKey: String,
        prompt: String,
        parts: List<AiMediaPart>
    ): String {
        val key = apiKey.trim()
        require(key.isNotEmpty()) { "API Key mancante. Configurala in Profilo -> Motore AI." }
        return when (provider) {
            AiProvider.GEMINI -> callGemini(model.trim().ifEmpty { AiProvider.GEMINI.defaultModel }, key, prompt, parts)
            AiProvider.ANTHROPIC -> callAnthropic(model.trim().ifEmpty { AiProvider.ANTHROPIC.defaultModel }, key, prompt, parts)
        }
    }

    private fun callGemini(
        model: String,
        apiKey: String,
        prompt: String,
        parts: List<AiMediaPart>
    ): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
        val partsJson = JSONArray()
        parts.forEach { p ->
            partsJson.put(JSONObject().apply {
                put("inline_data", JSONObject().apply {
                    put("mime_type", p.mimeType)
                    put("data", Base64.encodeToString(p.bytes, Base64.NO_WRAP))
                })
            })
        }
        partsJson.put(JSONObject().put("text", prompt))

        // Compatibilità Gemini 3.5+: evitiamo temperature/top_p/top_k deprecati.
        val bodyJson = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("parts", partsJson)
            }))
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
            })
        }

        val req = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMedia))
            .build()

        http.newCall(req).execute().use { resp ->
            val respBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw mapHttpError("Gemini", resp.code, respBody)
            }
            val root = JSONObject(respBody)
            val candidates = root.optJSONArray("candidates")
                ?: throw IllegalStateException("Nessuna risposta restituita da Gemini.")
            val content = candidates.optJSONObject(0)?.optJSONObject("content")
            val outParts = content?.optJSONArray("parts")
                ?: throw IllegalStateException("Risposta Gemini vuota.")
            val sb = StringBuilder()
            for (i in 0 until outParts.length()) {
                val p = outParts.optJSONObject(i) ?: continue
                if (!p.optBoolean("thought", false)) {
                    val t = p.optString("text", "")
                    if (t.isNotEmpty()) sb.append(t)
                }
            }
            val text = sb.toString().trim()
            if (text.isEmpty()) throw IllegalStateException("Testo vuoto nella risposta Gemini.")
            return text
        }
    }

    private fun callAnthropic(
        model: String,
        apiKey: String,
        prompt: String,
        parts: List<AiMediaPart>
    ): String {
        val url = "https://api.anthropic.com/v1/messages"
        val contentArr = JSONArray()
        parts.forEach { p ->
            if (p.mimeType == "application/pdf") {
                contentArr.put(JSONObject().apply {
                    put("type", "document")
                    put("source", JSONObject().apply {
                        put("type", "base64")
                        put("media_type", "application/pdf")
                        put("data", Base64.encodeToString(p.bytes, Base64.NO_WRAP))
                    })
                })
            } else {
                contentArr.put(JSONObject().apply {
                    put("type", "image")
                    put("source", JSONObject().apply {
                        put("type", "base64")
                        put("media_type", p.mimeType)
                        put("data", Base64.encodeToString(p.bytes, Base64.NO_WRAP))
                    })
                })
            }
        }
        contentArr.put(JSONObject().apply {
            put("type", "text")
            put("text", prompt)
        })

        val bodyJson = JSONObject().apply {
            put("model", model)
            put("max_tokens", 4096)
            put("messages", JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("content", contentArr)
            }))
        }

        val req = Request.Builder()
            .url(url)
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMedia))
            .build()

        http.newCall(req).execute().use { resp ->
            val respBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw mapHttpError("Anthropic", resp.code, respBody)
            }
            val root = JSONObject(respBody)
            val blocks = root.optJSONArray("content")
                ?: throw IllegalStateException("Nessun contenuto restituito da Claude.")
            val sb = StringBuilder()
            for (i in 0 until blocks.length()) {
                val b = blocks.optJSONObject(i) ?: continue
                if (b.optString("type") == "text") {
                    sb.append(b.optString("text", ""))
                }
            }
            val text = sb.toString().trim()
            if (text.isEmpty()) throw IllegalStateException("Testo vuoto nella risposta Claude.")
            return text
        }
    }

    private fun mapHttpError(provider: String, code: Int, body: String): Exception {
        val hint = when (code) {
            400 -> "Richiesta non valida (controlla nome modello o formato file)."
            401, 403 -> "API Key non valida o senza permessi."
            404 -> "Modello non trovato: verifica l'ID del modello in Profilo -> Motore AI."
            413 -> "File troppo grande: prova a selezionare meno pagine del volantino."
            429 -> "Limite chiamate/quota raggiunto: attendi qualche secondo o controlla il piano API."
            else -> "Errore HTTP $code"
        }
        val shortDetail = body.replace(Regex("\\s+"), " ").take(180)
        return IllegalStateException("$provider ($code): $hint $shortDetail")
    }

    private fun parseCleanJson(raw: String): JSONObject {
        var cleaned = raw.trim()
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replace(Regex("^```[a-zA-Z]*\\s*"), "")
                .replace(Regex("\\s*```$"), "")
                .trim()
        }
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start >= 0 && end > start) {
            cleaned = cleaned.substring(start, end + 1)
        }
        return JSONObject(cleaned)
    }
}
