package com.example.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class GrammarMatch(
    val message: String,
    val shortMessage: String,
    val offset: Int,
    val length: Int,
    val errorText: String,
    val suggestions: List<String>,
    val category: String
)

object LanguageToolService {
    private val cache = ConcurrentHashMap<String, List<GrammarMatch>>()
    private val rateLimitMutex = Mutex()
    private var lastRequestTime = 0L

    suspend fun checkGerman(text: String): List<GrammarMatch> = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return@withContext emptyList()

        // Check memory cache
        val cacheKey = trimmed.lowercase().hashCode().toString()
        cache[cacheKey]?.let { return@withContext it }

        // Rate limiting: enforce at least 3 seconds between requests
        rateLimitMutex.withLock {
            val now = System.currentTimeMillis()
            val timeSinceLast = now - lastRequestTime
            if (timeSinceLast < 3000) {
                kotlinx.coroutines.delay(3000 - timeSinceLast)
            }
            lastRequestTime = System.currentTimeMillis()
        }

        try {
            val url = URL("https://api.languagetool.org/v2/check")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                setRequestProperty("Accept", "application/json")
            }

            val postData = "text=" + URLEncoder.encode(trimmed, "UTF-8") +
                    "&language=de-DE&enabledOnly=false"

            connection.outputStream.use { os ->
                os.write(postData.toByteArray(Charsets.UTF_8))
            }

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val responseText = connection.inputStream.bufferedReader().use(BufferedReader::readText)
                val json = JSONObject(responseText)
                val matchesArray = json.optJSONArray("matches") ?: return@withContext emptyList()

                val results = mutableListOf<GrammarMatch>()
                for (i in 0 until matchesArray.length()) {
                    val matchObj = matchesArray.getJSONObject(i)
                    val message = matchObj.optString("message", "Possible grammar issue")
                    val shortMessage = matchObj.optString("shortMessage", "Grammar issue")
                    val offset = matchObj.optInt("offset", 0)
                    val length = matchObj.optInt("length", 0)

                    val errText = if (offset >= 0 && offset + length <= trimmed.length) {
                        trimmed.substring(offset, offset + length)
                    } else ""

                    val replacementsArr = matchObj.optJSONArray("replacements")
                    val suggestions = mutableListOf<String>()
                    if (replacementsArr != null) {
                        for (j in 0 until minOf(replacementsArr.length(), 5)) {
                            val repObj = replacementsArr.getJSONObject(j)
                            val valStr = repObj.optString("value")
                            if (valStr.isNotBlank()) suggestions.add(valStr)
                        }
                    }

                    val ruleObj = matchObj.optJSONObject("rule")
                    val catObj = ruleObj?.optJSONObject("category")
                    val category = catObj?.optString("name", "Grammar") ?: "Grammar"

                    results.add(
                        GrammarMatch(
                            message = message,
                            shortMessage = shortMessage,
                            offset = offset,
                            length = length,
                            errorText = errText,
                            suggestions = suggestions,
                            category = category
                        )
                    )
                }

                cache[cacheKey] = results
                return@withContext results
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return@withContext emptyList()
    }
}
