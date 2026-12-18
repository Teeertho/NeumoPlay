package com.tirth.neumoplay.data

import android.content.Context
import com.tirth.neumoplay.model.MediaType
import com.tirth.neumoplay.model.RecentItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class RecentFilesRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<RecentItem>> = _items.asStateFlow()

    private fun load(): List<RecentItem> {
        val raw = prefs.getString(KEY_RECENTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val uri = obj.optString("uri")
                    if (uri.isBlank()) continue
                    val type = runCatching {
                        MediaType.valueOf(obj.optString("type", MediaType.VIDEO.name))
                    }.getOrDefault(MediaType.VIDEO)
                    add(
                        RecentItem(
                            uriString = uri,
                            displayName = obj.optString("name", "Media"),
                            mediaType = type,
                            mimeType = obj.optString("mime").takeIf { it.isNotBlank() },
                            fileSizeBytes = obj.optLong("size", 0L),
                            durationMs = obj.optLong("duration", 0L),
                            lastPositionMs = obj.optLong("pos", 0L),
                            lastPlayedEpochMs = obj.optLong("ts", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedByDescending { it.lastPlayedEpochMs }
        }.getOrDefault(emptyList())
    }

    private fun persist(list: List<RecentItem>) {
        val arr = JSONArray()
        list.take(MAX_ITEMS).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("uri", item.uriString)
                    put("name", item.displayName)
                    put("type", item.mediaType.name)
                    if (!item.mimeType.isNullOrBlank()) put("mime", item.mimeType)
                    put("size", item.fileSizeBytes)
                    put("duration", item.durationMs)
                    put("pos", item.lastPositionMs)
                    put("ts", item.lastPlayedEpochMs)
                }
            )
        }
        prefs.edit().putString(KEY_RECENTS, arr.toString()).apply()
    }

    fun upsert(item: RecentItem) {
        val current = _items.value.toMutableList()
        current.removeAll { it.uriString == item.uriString }
        current.add(0, item.copy(lastPlayedEpochMs = System.currentTimeMillis()))
        val trimmed = current.take(MAX_ITEMS)
        _items.value = trimmed
        persist(trimmed)
    }

    fun updateProgress(uriString: String, positionMs: Long, durationMs: Long) {
        val current = _items.value
        val index = current.indexOfFirst { it.uriString == uriString }
        if (index < 0) return
        val updated = current.toMutableList()
        val old = updated[index]
        updated[index] = old.copy(
            lastPositionMs = positionMs.coerceAtLeast(0L),
            durationMs = if (durationMs > 0L) durationMs else old.durationMs,
            lastPlayedEpochMs = System.currentTimeMillis()
        )
        _items.value = updated
        persist(updated)
    }

    fun remove(uriString: String) {
        val updated = _items.value.filterNot { it.uriString == uriString }
        _items.value = updated
        persist(updated)
    }

    fun clearAll() {
        _items.value = emptyList()
        persist(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "neumoplay_recents"
        private const val KEY_RECENTS = "recent_items"
        private const val MAX_ITEMS = 30
    }
}
