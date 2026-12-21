package com.spesasmart.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.spesasmart.app.data.NutritionInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

object MediaHelper {

    fun createCameraImageUri(context: Context): Uri {
        val dir = File(context.cacheDir, "scans").apply { mkdirs() }
        val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun loadCompressedJpeg(
        context: Context,
        uri: Uri,
        maxSidePx: Int = 1280,
        quality: Int = 80
    ): ByteArray = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        var sampleSize = 1
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        while (maxDim / sampleSize > maxSidePx * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: throw IllegalStateException("Impossibile aprire l'immagine selezionata.")

        val rotation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        val curMax = max(rawBitmap.width, rawBitmap.height).toFloat()
        val scale = if (curMax > maxSidePx) maxSidePx / curMax else 1f
        val matrix = Matrix().apply {
            if (rotation != 0f) postRotate(rotation)
            if (scale < 1f) postScale(scale, scale)
        }
        val finalBitmap = if (rotation != 0f || scale < 1f) {
            Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                .also { if (it !== rawBitmap) rawBitmap.recycle() }
        } else rawBitmap

        val out = ByteArrayOutputStream()
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        finalBitmap.recycle()
        out.toByteArray()
    }

    suspend fun getPdfInfoAndSize(context: Context, uri: Uri): Pair<Int, Long> = withContext(Dispatchers.IO) {
        val temp = copyUriToTempPdf(context, uri)
        val sizeBytes = temp.length()
        val pages = ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { it.pageCount }
        }
        temp.delete()
        pages to sizeBytes
    }

    suspend fun readRawPdfBytesIfSmall(
        context: Context,
        uri: Uri,
        maxBytes: Long = 4_000_000L
    ): ByteArray? = withContext(Dispatchers.IO) {
        val temp = copyUriToTempPdf(context, uri)
        val res = if (temp.length() in 1..maxBytes) temp.readBytes() else null
        temp.delete()
        res
    }

    suspend fun renderPdfPagesToJpeg(
        context: Context,
        uri: Uri,
        pageIndices: List<Int>,
        maxSidePx: Int = 1400,
        quality: Int = 78
    ): List<ByteArray> = withContext(Dispatchers.IO) {
        val temp = copyUriToTempPdf(context, uri)
        val results = mutableListOf<ByteArray>()
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (idx in pageIndices) {
                        if (idx !in 0 until renderer.pageCount) continue
                        renderer.openPage(idx).use { page ->
                            val scale = (maxSidePx.toFloat() / max(page.width, page.height).toFloat()).coerceAtMost(2.5f)
                            val w = (page.width * scale).roundToInt().coerceAtLeast(1)
                            val h = (page.height * scale).roundToInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val out = ByteArrayOutputStream()
                            bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
                            bmp.recycle()
                            results.add(out.toByteArray())
                        }
                    }
                }
            }
        } finally {
            temp.delete()
        }
        results
    }

    private fun copyUriToTempPdf(context: Context, uri: Uri): File {
        val dir = File(context.cacheDir, "scans").apply { mkdirs() }
        val temp = File(dir, "flyer_${System.currentTimeMillis()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            temp.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Impossibile aprire il file PDF.")
        return temp
    }

    private val offHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun lookupOpenFoodFacts(query: String): Result<List<NutritionInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://world.openfoodfacts.org/cgi/search.pl?search_terms=$encoded&search_simple=1&action=process&json=1&page_size=6&lc=it&cc=it"
            val req = Request.Builder()
                .url(url)
                .addHeader("User-Agent", "SpesaSmart/1.0 (Personal Android App)")
                .build()
            offHttp.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Open Food Facts HTTP ${resp.code}")
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("products") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val p = arr.optJSONObject(i) ?: continue
                        val name = p.optString("product_name_it").ifBlank { p.optString("product_name") }.trim()
                        if (name.isEmpty()) continue
                        val nut = p.optJSONObject("nutriments")
                        val kcal = nut?.optDouble("energy-kcal_100g", -1.0)?.takeIf { it >= 0 }
                            ?.let { "${it.roundToInt()} kcal" } ?: "—"
                        val prot = nut?.optDouble("proteins_100g", -1.0)?.takeIf { it >= 0 }
                            ?.let { String.format(java.util.Locale.ITALY, "%.1f g", it) } ?: "—"
                        val carb = nut?.optDouble("carbohydrates_100g", -1.0)?.takeIf { it >= 0 }
                            ?.let { String.format(java.util.Locale.ITALY, "%.1f g", it) } ?: "—"
                        val fat = nut?.optDouble("fat_100g", -1.0)?.takeIf { it >= 0 }
                            ?.let { String.format(java.util.Locale.ITALY, "%.1f g", it) } ?: "—"
                        val fib = nut?.optDouble("fiber_100g", -1.0)?.takeIf { it >= 0 }
                            ?.let { String.format(java.util.Locale.ITALY, "%.1f g", it) } ?: "—"
                        val score = p.optString("nutriscore_grade", "").uppercase().ifBlank { "—" }
                        add(
                            NutritionInfo(
                                productName = name,
                                brand = p.optString("brands", "").trim(),
                                kcal = kcal,
                                proteins = prot,
                                carbs = carb,
                                fats = fat,
                                fiber = fib,
                                nutriScore = score
                            )
                        )
                    }
                }
            }
        }
    }
}
