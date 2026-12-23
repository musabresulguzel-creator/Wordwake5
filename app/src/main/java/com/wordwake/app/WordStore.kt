package com.wordwake.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WordStore {
    private const val PREFS = "wordwake_data"
    private const val KEY_SEEN = "seen_ids"
    private const val KEY_CURRENT = "current_id"
    private const val KEY_HISTORY = "history"
    private const val KEY_TRACKING = "tracking_enabled"
    private const val KEY_NOTIFICATION_ASKED = "notification_asked"
    private const val KEY_ONLINE_WORDS = "online_words"
    private const val KEY_LEVEL_FILTER = "level_filter"
    private val lock = Any()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isTrackingEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_TRACKING, true)

    fun setTrackingEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_TRACKING, enabled).apply()
    }

    fun hasAskedNotificationPermission(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFICATION_ASKED, false)

    fun setAskedNotificationPermission(context: Context) {
        prefs(context).edit().putBoolean(KEY_NOTIFICATION_ASKED, true).apply()
    }

    fun seenCount(context: Context): Int = prefs(context).getStringSet(KEY_SEEN, emptySet())?.size ?: 0

    fun allWords(context: Context): List<VocabWord> = WordBank.words + readOnlineWords(context)

    fun selectedLevel(context: Context): String = prefs(context).getString(KEY_LEVEL_FILTER, "All") ?: "All"

    fun setSelectedLevel(context: Context, level: String) {
        prefs(context).edit().putString(KEY_LEVEL_FILTER, level).apply()
    }

    fun remainingCount(context: Context): Int = remainingCount(context, selectedLevel(context))

    fun remainingCount(context: Context, level: String): Int {
        val seen = prefs(context).getStringSet(KEY_SEEN, emptySet()) ?: emptySet()
        return allWords(context).filter { level == "All" || it.level == level }.count { it.id !in seen }
    }

    private fun getWordById(context: Context, id: String?): VocabWord? {
        if (id.isNullOrBlank()) return null
        return allWords(context).firstOrNull { it.id == id }
    }

    fun addOnlineWord(context: Context, word: VocabWord): Boolean {
        synchronized(lock) {
            val words = readOnlineWords(context).toMutableList()
            if (allWords(context).any { it.word.equals(word.word, true) }) return false
            words.add(word)
            val array = JSONArray()
            words.forEach { item ->
                array.put(JSONObject().apply {
                    put("id", item.id)
                    put("word", item.word)
                    put("meaning", item.meaning)
                    put("level", item.level)
                })
            }
            prefs(context).edit().putString(KEY_ONLINE_WORDS, array.toString()).apply()
            return true
        }
    }

    private fun readOnlineWords(context: Context): List<VocabWord> {
        val raw = prefs(context).getString(KEY_ONLINE_WORDS, "[]") ?: "[]"
        val result = mutableListOf<VocabWord>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val word = item.optString("word")
                val meaning = item.optString("meaning")
                if (id.isNotBlank() && word.isNotBlank() && meaning.isNotBlank()) {
                    result.add(VocabWord(id, word, meaning, item.optString("level", WordLevels.levelFor(word))))
                }
            }
        } catch (_: Exception) { }
        return result
    }

    fun currentWord(context: Context): VocabWord? = getWordById(context, prefs(context).getString(KEY_CURRENT, null))

    /** Sets the first word only when there is no current word yet. */
    fun ensureCurrentWord(context: Context): VocabWord? {
        synchronized(lock) {
            currentWord(context)?.let { return it }
            if (remainingCount(context) <= 0) return null
            return nextWordLocked(context)
        }
    }

    /** Selects one unseen word and permanently adds it to the local history. */
    fun nextWord(context: Context): VocabWord? {
        synchronized(lock) { return nextWordLocked(context, selectedLevel(context)) }
    }

    fun nextWord(context: Context, level: String): VocabWord? {
        synchronized(lock) { return nextWordLocked(context, level) }
    }

    private fun nextWordLocked(context: Context, level: String = selectedLevel(context)): VocabWord? {
        val p = prefs(context)
        val seen = (p.getStringSet(KEY_SEEN, emptySet()) ?: emptySet()).toMutableSet()
        val unseen = allWords(context).filter { level == "All" || it.level == level }.filterNot { seen.contains(it.id) }
        if (unseen.isEmpty()) {
            p.edit().putString(KEY_CURRENT, "").apply()
            return null
        }

        val chosen = unseen.random()
        val timestamp = System.currentTimeMillis()
        seen.add(chosen.id)

        val history = try {
            JSONArray(p.getString(KEY_HISTORY, "[]"))
        } catch (_: Exception) {
            JSONArray()
        }
        history.put(JSONObject().apply {
            put("id", chosen.id)
            put("time", timestamp)
        })

        p.edit()
            .putStringSet(KEY_SEEN, seen)
            .putString(KEY_CURRENT, chosen.id)
            .putString(KEY_HISTORY, history.toString())
            .apply()
        return chosen
    }

    fun history(context: Context): List<Pair<VocabWord, Long>> {
        val raw = prefs(context).getString(KEY_HISTORY, "[]") ?: "[]"
        val result = mutableListOf<Pair<VocabWord, Long>>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val word = getWordById(context, item.optString("id")) ?: continue
                result.add(word to item.optLong("time"))
            }
        } catch (_: Exception) {
            // A damaged history entry should not prevent the app from opening.
        }
        return result.reversed()
    }

    fun formatTime(timestamp: Long): String =
        SimpleDateFormat("dd.MM.yyyy  HH:mm", Locale("tr", "TR")).format(Date(timestamp))
}
