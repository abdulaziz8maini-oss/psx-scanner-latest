package com.example.psxscanner.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class GitHubSyncConfig(
    val url: String = PsxRepository.DEFAULT_GITHUB_RAW_URL,
    val autoRefreshEnabled: Boolean = true,
    val lastSyncedAtMillis: Long = 0L
)

class PsxRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val cacheFile = File(context.filesDir, CACHE_FILE_NAME)

    fun loadSyncConfig(): GitHubSyncConfig {
        val savedUrl = prefs.getString(KEY_GITHUB_URL, DEFAULT_GITHUB_RAW_URL)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_GITHUB_RAW_URL
        return GitHubSyncConfig(
            url = savedUrl,
            autoRefreshEnabled = prefs.getBoolean(KEY_AUTO_REFRESH, true),
            lastSyncedAtMillis = prefs.getLong(KEY_LAST_SYNCED_MS, 0L)
        )
    }

    fun saveSyncConfig(url: String, autoRefreshEnabled: Boolean) {
        val cleanUrl = url.trim().ifBlank { DEFAULT_GITHUB_RAW_URL }
        prefs.edit()
            .putString(KEY_GITHUB_URL, cleanUrl)
            .putBoolean(KEY_AUTO_REFRESH, autoRefreshEnabled)
            .apply()
    }

    suspend fun loadInitialDataset(): PsxDataset = withContext(Dispatchers.IO) {
        if (cacheFile.exists()) {
            val cachedLabel = prefs.getString(KEY_CACHE_LABEL, "GitHub Cached Data")
                ?.takeIf { it.isNotBlank() } ?: "GitHub Cached Data"
            runCatching {
                val cachedJson = cacheFile.readText(Charsets.UTF_8)
                parseJson(cachedJson, cachedLabel)
            }.getOrNull()?.let { return@withContext it }
        }
        loadBundledDataset()
    }

    suspend fun loadBundledDataset(): PsxDataset = withContext(Dispatchers.IO) {
        try {
            val rawJson = context.assets.open("psx_data.json").bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            parseJson(rawJson, "Bundled Data (psx_data.json)")
        } catch (_: Exception) {
            demoFallback()
        }
    }

    suspend fun clearCacheAndLoadBundled(): PsxDataset = withContext(Dispatchers.IO) {
        if (cacheFile.exists()) {
            runCatching { cacheFile.delete() }
        }
        prefs.edit()
            .remove(KEY_CACHE_LABEL)
            .putLong(KEY_LAST_SYNCED_MS, 0L)
            .apply()
        loadBundledDataset()
    }

    suspend fun loadFromUri(uri: Uri): Result<PsxDataset> = withContext(Dispatchers.IO) {
        runCatching {
            val rawJson = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("Unable to open selected file")
            val label = "Loaded Uploaded JSON"
            val dataset = parseJson(rawJson, label)
            saveCache(rawJson, label, syncedNow = false)
            dataset
        }
    }

    suspend fun fetchFromGitHub(urlOverride: String? = null): Result<PsxDataset> = withContext(Dispatchers.IO) {
        runCatching {
            val primaryUrl = (urlOverride ?: loadSyncConfig().url).trim()
            validateHttpsUrl(primaryUrl)

            val candidateUrls = buildList {
                add(primaryUrl)
                if (urlOverride == null && primaryUrl.contains("/main/psx_data.json")) {
                    add(primaryUrl.replace("/main/psx_data.json", "/master/psx_data.json"))
                } else if (primaryUrl == DEFAULT_GITHUB_RAW_URL) {
                    add(primaryUrl.replace("/main/psx_data.json", "/master/psx_data.json"))
                }
            }

            var lastError: Throwable? = null
            for (candidate in candidateUrls) {
                try {
                    val rawJson = downloadText(candidate)
                    val label = "GitHub Live (psx_data.json)"
                    val dataset = parseJson(rawJson, label)
                    saveCache(rawJson, label, syncedNow = true)
                    if (candidate != primaryUrl && urlOverride == null) {
                        prefs.edit().putString(KEY_GITHUB_URL, candidate).apply()
                    }
                    return@runCatching dataset
                } catch (e: HttpNotFoundException) {
                    lastError = e
                } catch (e: Throwable) {
                    throw e
                }
            }
            throw (lastError ?: IllegalStateException("GitHub fetch failed."))
        }
    }

    private fun saveCache(rawJson: String, label: String, syncedNow: Boolean) {
        runCatching {
            cacheFile.writeText(rawJson, Charsets.UTF_8)
            val editor = prefs.edit().putString(KEY_CACHE_LABEL, label)
            if (syncedNow) {
                editor.putLong(KEY_LAST_SYNCED_MS, System.currentTimeMillis())
            }
            editor.apply()
        }
    }

    private fun validateHttpsUrl(rawUrl: String) {
        val parsed = URL(rawUrl)
        if (!parsed.protocol.equals("https", ignoreCase = true) || parsed.host.isNullOrBlank()) {
            error("Please enter a valid https:// raw JSON URL.")
        }
    }

    private fun downloadText(baseUrl: String): String {
        val sep = if (baseUrl.contains("?")) "&" else "?"
        val bustUrl = "${baseUrl}${sep}t=${System.currentTimeMillis()}"
        val connection = (URL(bustUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            useCaches = false
            setRequestProperty("User-Agent", "PSXScannerAndroid/1.0")
            setRequestProperty("Accept", "application/json, text/plain, */*")
            setRequestProperty("Cache-Control", "no-cache")
        }
        return try {
            val code = connection.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
                HttpURLConnection.HTTP_NOT_FOUND -> {
                    throw HttpNotFoundException("HTTP 404: psx_data.json not found at URL.")
                }
                else -> error("GitHub returned HTTP $code.")
            }
        } finally {
            connection.disconnect()
        }
    }

    private class HttpNotFoundException(message: String) : Exception(message)

    private fun demoFallback(): PsxDataset {
        return PsxDataset(
            stocks = PsxReferenceData.BASELINE_STOCKS,
            lastUpdated = "Source: Demo Placeholder",
            shariahSource = "Demo Only",
            shariahAsOf = "",
            warnings = emptyList(),
            statusBadgeLabel = "DEMO DATA",
            isDemo = true
        )
    }

    private fun parseJson(rawJson: String, badgeLabel: String): PsxDataset {
        val parsed = JSONTokener(rawJson).nextValue()
        val stocksArray: JSONArray
        val rootObj: JSONObject?

        when (parsed) {
            is JSONArray -> {
                rootObj = null
                stocksArray = parsed
            }
            is JSONObject -> {
                rootObj = parsed
                stocksArray = parsed.optJSONArray("stocks") ?: JSONArray()
            }
            else -> error("Invalid JSON file format.")
        }

        if (stocksArray.length() == 0) error("No stocks found in JSON.")

        val stocks = buildList(stocksArray.length()) {
            for (i in 0 until stocksArray.length()) {
                val obj = stocksArray.optJSONObject(i) ?: continue
                add(parseStock(obj))
            }
        }

        if (stocks.isEmpty()) error("No valid stock rows found in JSON.")

        val firstStock = stocks.firstOrNull()
        val warnings = mutableListOf<String>()
        rootObj?.optJSONArray("warnings")?.let { arr ->
            for (i in 0 until arr.length()) {
                val w = arr.optString(i)
                if (w.isNotBlank()) warnings.add(w)
            }
        }

        return PsxDataset(
            stocks = stocks,
            lastUpdated = rootObj?.optString("lastUpdated")?.takeIf { it.isNotBlank() && it != "null" } ?: "Today",
            shariahSource = rootObj?.optString("shariahSource")?.takeIf { it.isNotBlank() && it != "null" }
                ?: firstStock?.shariahSource.orEmpty(),
            shariahAsOf = rootObj?.optString("shariahAsOf")?.takeIf { it.isNotBlank() && it != "null" }
                ?: firstStock?.shariahAsOf.orEmpty(),
            warnings = warnings,
            statusBadgeLabel = badgeLabel,
            isDemo = false
        )
    }

    private fun parseStock(obj: JSONObject): RawStock {
        val notesObj = obj.optJSONObject("notes")
        val flagsArr = obj.optJSONArray("flags")
        val flags = buildList {
            if (flagsArr != null) {
                for (i in 0 until flagsArr.length()) {
                    val f = flagsArr.optString(i)
                    if (f.isNotBlank()) add(f)
                }
            }
        }

        val pe = obj.optNullableDouble("pe")
        val rawStatus = obj.optNullableString("status")
        val resolvedStatus = rawStatus ?: if (pe == null) "exclude" else "investable"

        return RawStock(
            symbol = obj.optString("symbol", "--").trim(),
            name = obj.optString("name", obj.optString("symbol", "--")).trim(),
            sector = obj.optString("sector", "Other").trim(),
            price = obj.optNullableDouble("price"),
            changePct = obj.optNullableDouble("changePct"),
            marketCap = obj.optNullableDouble("marketCap"),
            pe = pe,
            pb = obj.optNullableDouble("pb"),
            roe = obj.optNullableDouble("roe"),
            roa = obj.optNullableDouble("roa"),
            netMargin = obj.optNullableDouble("netMargin"),
            debtToEquity = obj.optNullableDouble("debtToEquity"),
            divYield = obj.optNullableDouble("divYield"),
            epsGrowth = obj.optNullableDouble("epsGrowth"),
            epsCagr5y = obj.optNullableDouble("eps_cagr_5y"),
            epsCagr3y = obj.optNullableDouble("eps_cagr_3y"),
            fcfToNetIncome = obj.optNullableDouble("fcf_to_net_income"),
            eps = obj.optNullableDouble("eps"),
            dividendPerShare = obj.optNullableDouble("dividendPerShare"),
            week52Low = obj.optNullableDouble("week52Low"),
            week52High = obj.optNullableDouble("week52High"),
            tradedValueToday = obj.optNullableDouble("tradedValueToday"),
            nextExDivDate = obj.optNullableString("nextExDivDate"),
            shariah = obj.optBoolean("shariah", false),
            kmi30 = obj.optBoolean("kmi30", false),
            flags = flags,
            status = resolvedStatus,
            statusReason = obj.optNullableString("statusReason").orEmpty(),
            priceAsOf = obj.optNullableString("priceAsOf"),
            priceSource = obj.optNullableString("priceSource"),
            fundamentalsAsOf = obj.optNullableString("fundamentalsAsOf"),
            shariahSource = obj.optNullableString("shariahSource"),
            shariahAsOf = obj.optNullableString("shariahAsOf"),
            npl = obj.optNullableDouble("npl"),
            casa = obj.optNullableDouble("casa"),
            car = obj.optNullableDouble("car"),
            notes = StockNotes(
                group = notesObj?.optNullableString("group") ?: obj.optNullableString("group") ?: "PSX Listed",
                moat = notesObj?.optNullableString("moat") ?: obj.optNullableString("moat").orEmpty(),
                circularDebtRisk = if (notesObj != null && notesObj.has("circularDebtRisk") && !notesObj.isNull("circularDebtRisk")) {
                    notesObj.optBoolean("circularDebtRisk", false)
                } else {
                    obj.optBoolean("circularDebtRisk", false)
                },
                ocfQuality = notesObj?.optNullableString("ocfQuality") ?: obj.optNullableString("ocfQuality"),
                usdHedge = notesObj?.optNullableString("usdHedge") ?: obj.optNullableString("usdHedge") ?: "Neutral",
                rateImpact = notesObj?.optNullableString("rateImpact") ?: obj.optNullableString("rateImpact") ?: "Neutral"
            )
        )
    }

    private fun JSONObject.optNullableDouble(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key) ?: return null
        val num = when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
            else -> null
        }
        return num?.takeIf { it.isFinite() }
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val s = optString(key).trim()
        return if (s.isEmpty() || s == "null") null else s
    }

    companion object {
        const val DEFAULT_GITHUB_RAW_URL =
            "https://raw.githubusercontent.com/abdulaziz8maini-oss/psx-scanner-latest/main/psx_data.json"
        private const val PREFS_NAME = "psx_scanner_prefs"
        private const val CACHE_FILE_NAME = "cached_psx_data.json"
        private const val KEY_GITHUB_URL = "github_raw_url"
        private const val KEY_AUTO_REFRESH = "auto_refresh_enabled"
        private const val KEY_LAST_SYNCED_MS = "last_synced_at_ms"
        private const val KEY_CACHE_LABEL = "cache_source_label"
    }
}
