package com.wordwake.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Expands the local deck using public vocabulary and dictionary services.
 * Datamuse supplies related candidate words; Free Dictionary API verifies that
 * a candidate is a real English headword; MyMemory supplies a Turkish gloss.
 * CEFR levels are not supplied by these APIs, so online additions are marked
 * as advanced-vocabulary candidates rather than falsely certified as B2/C1.
 */
object OnlineWordSource {
    private val executor = Executors.newSingleThreadExecutor()
    private val seeds = listOf(
        "academic writing", "critical thinking", "science", "technology", "society",
        "environment", "economics", "psychology", "politics", "research", "engineering",
        "communication", "education", "business", "culture", "law", "health"
    )

    fun replenish(context: Context, onComplete: (() -> Unit)? = null) {
        executor.execute {
            try {
                val existing = WordStore.allWords(context).map { it.word.lowercase(Locale.ROOT) }.toMutableSet()
                val candidates = linkedSetOf<String>()
                // Several semantic domains gradually broaden the available vocabulary.
                seeds.shuffled().take(7).forEach { seed ->
                    try {
                        val q = URLEncoder.encode(seed, "UTF-8")
                        val json = request("https://api.datamuse.com/words?ml=$q&md=f&max=100")
                        val array = JSONArray(json)
                        for (i in 0 until array.length()) {
                            val word = array.optJSONObject(i)?.optString("word", "")?.trim().orEmpty()
                            if (word.matches(Regex("[A-Za-z][A-Za-z'-]{5,24}")) &&
                                word.lowercase(Locale.ROOT) !in existing) candidates.add(word)
                        }
                    } catch (_: Exception) { }
                }

                var added = 0
                for (candidate in candidates.shuffled()) {
                    if (added >= 18) break
                    if (candidate.lowercase(Locale.ROOT) in existing) continue
                    try {
                        val encoded = URLEncoder.encode(candidate, "UTF-8")
                        val dictionary = JSONArray(request("https://api.dictionaryapi.dev/api/v2/entries/en/$encoded"))
                        if (dictionary.length() == 0) continue
                        val first = dictionary.optJSONObject(0) ?: continue
                        val meanings = first.optJSONArray("meanings") ?: continue
                        val definition = findDefinition(meanings) ?: continue
                        val translated = translate(candidate, definition)
                        if (translated.isBlank()) continue
                        val item = VocabWord(
                            id = "online_" + candidate.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_"),
                            word = candidate.lowercase(Locale.ROOT),
                            meaning = translated,
                            level = WordLevels.levelFor(candidate)
                        )
                        if (WordStore.addOnlineWord(context, item)) {
                            existing.add(item.word)
                            added++
                        }
                    } catch (_: Exception) { }
                }
            } finally {
                onComplete?.invoke()
            }
        }
    }

    private fun findDefinition(meanings: JSONArray): String? {
        for (i in 0 until meanings.length()) {
            val defs = meanings.optJSONObject(i)?.optJSONArray("definitions") ?: continue
            for (j in 0 until defs.length()) {
                val text = defs.optJSONObject(j)?.optString("definition", "")?.trim().orEmpty()
                if (text.length in 12..220 && !text.contains(Regex("\\[[^]]*]"))) return text
            }
        }
        return null
    }

    private fun translate(word: String, definition: String): String {
        val text = URLEncoder.encode("$word: $definition", "UTF-8")
        val json = JSONObject(request("https://api.mymemory.translated.net/get?q=$text&langpair=en|tr"))
        val translated = json.optJSONObject("responseData")?.optString("translatedText", "")?.trim().orEmpty()
        // Avoid storing untranslated English or obvious API error strings.
        return if (translated.isNotBlank() && !translated.equals("$word: $definition", true)) translated else ""
    }

    private fun request(address: String): String {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7000
            readTimeout = 9000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "WordWake-Android/2.0")
        }
        return try {
            if (connection.responseCode !in 200..299) throw IllegalStateException("HTTP ${connection.responseCode}")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
