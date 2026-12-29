package com.kurdish.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ClipboardItem(
    val text: String,
    val timestamp: Long,
    val pinned: Boolean = false
)

class ClipboardStore(context: Context) {

    private val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getItems(): List<ClipboardItem> {
        val raw = sp.getString(KEY_ITEMS, null) ?: return emptyList()
        val list = mutableListOf<ClipboardItem>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val text = obj.optString("text", "")
                if (text.isBlank()) continue
                list.add(
                    ClipboardItem(
                        text = text,
                        timestamp = obj.optLong("ts", 0L),
                        pinned = obj.optBoolean("pinned", false)
                    )
                )
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return sortItems(list)
    }

    /** Returns true if the stored list changed. */
    fun addClip(rawText: String): Boolean {
        val text = rawText.trim('\u0000')
        if (text.isBlank()) return false

        val current = getItems().toMutableList()
        val existingIndex = current.indexOfFirst { it.text == text }
        val now = System.currentTimeMillis()

        if (existingIndex == 0 && current[0].text == text) {
            return false
        }

        val wasPinned = if (existingIndex >= 0) {
            val removed = current.removeAt(existingIndex)
            removed.pinned
        } else {
            false
        }

        current.add(0, ClipboardItem(text = text, timestamp = now, pinned = wasPinned))
        val trimmed = trimAndSort(current)
        save(trimmed)
        return true
    }

    fun togglePin(text: String) {
        val current = getItems().map { item ->
            if (item.text == text) item.copy(pinned = !item.pinned) else item
        }
        save(trimAndSort(current))
    }

    fun remove(text: String) {
        val current = getItems().filterNot { it.text == text }
        save(current)
    }

    fun clearUnpinned() {
        val remaining = getItems().filter { it.pinned }
        save(remaining)
    }

    private fun trimAndSort(items: List<ClipboardItem>): List<ClipboardItem> {
        val pinned = items.filter { it.pinned }
            .sortedByDescending { it.timestamp }
            .take(MAX_PINNED)
        val unpinned = items.filterNot { it.pinned }
            .sortedByDescending { it.timestamp }
            .take(MAX_UNPINNED)
        return pinned + unpinned
    }

    private fun sortItems(items: List<ClipboardItem>): List<ClipboardItem> {
        val pinned = items.filter { it.pinned }.sortedByDescending { it.timestamp }
        val unpinned = items.filterNot { it.pinned }.sortedByDescending { it.timestamp }
        return pinned + unpinned
    }

    private fun save(items: List<ClipboardItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("text", item.text)
            obj.put("ts", item.timestamp)
            obj.put("pinned", item.pinned)
            arr.put(obj)
        }
        sp.edit().putString(KEY_ITEMS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "kurdish_keyboard_clipboard"
        private const val KEY_ITEMS = "items_json"
        private const val MAX_UNPINNED = 40
        private const val MAX_PINNED = 25
    }
}
