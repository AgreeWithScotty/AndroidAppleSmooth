package com.agreewithscotty.applesmooth.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ProgressItem(
    val id: String,
    val title: String,
    val type: String,
    val positionMs: Long,
    val durationMs: Long,
    val posterTemplate: String?,
)

class LibraryStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("apple_smooth_library", Context.MODE_PRIVATE)

    fun upNext(): List<TitleCard> = readCards("up_next")

    fun inProgress(): List<ProgressItem> {
        val raw = prefs.getString("progress", "[]") ?: "[]"
        val array = JSONArray(raw)
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    ProgressItem(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        type = obj.optString("type"),
                        positionMs = obj.optLong("positionMs"),
                        durationMs = obj.optLong("durationMs"),
                        posterTemplate = obj.optString("poster").ifBlank { null },
                    ),
                )
            }
        }
    }

    fun toggleUpNext(card: TitleCard) {
        val current = upNext().toMutableList()
        val existing = current.indexOfFirst { it.id == card.id }
        if (existing >= 0) current.removeAt(existing) else current.add(0, card)
        writeCards("up_next", current)
    }

    fun isInUpNext(id: String): Boolean = upNext().any { it.id == id }

    fun saveProgress(item: ProgressItem) {
        val items = inProgress().filterNot { it.id == item.id }.toMutableList()
        if (item.durationMs <= 0L || item.positionMs < item.durationMs - 15_000L) {
            items.add(0, item)
        }
        val array = JSONArray()
        items.take(40).forEach { progress ->
            array.put(
                JSONObject()
                    .put("id", progress.id)
                    .put("title", progress.title)
                    .put("type", progress.type)
                    .put("positionMs", progress.positionMs)
                    .put("durationMs", progress.durationMs)
                    .put("poster", progress.posterTemplate ?: ""),
            )
        }
        prefs.edit().putString("progress", array.toString()).apply()
    }

    fun progressFor(id: String): ProgressItem? = inProgress().firstOrNull { it.id == id }

    private fun readCards(key: String): List<TitleCard> {
        val raw = prefs.getString(key, "[]") ?: "[]"
        val array = JSONArray(raw)
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    TitleCard(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        type = obj.optString("type"),
                        poster = obj.optString("poster").takeIf { it.isNotBlank() }?.let { Artwork(it, 2, 3) },
                        keyArt = obj.optString("keyArt").takeIf { it.isNotBlank() }?.let { Artwork(it, 16, 9) },
                        logo = null,
                        year = obj.optString("year").ifBlank { null },
                        rating = obj.optString("rating").ifBlank { null },
                        genres = obj.optString("genres").ifBlank { null },
                    ),
                )
            }
        }
    }

    private fun writeCards(key: String, cards: List<TitleCard>) {
        val array = JSONArray()
        cards.forEach { card ->
            array.put(
                JSONObject()
                    .put("id", card.id)
                    .put("title", card.title)
                    .put("type", card.type)
                    .put("poster", card.poster?.template ?: "")
                    .put("keyArt", card.keyArt?.template ?: "")
                    .put("year", card.year ?: "")
                    .put("rating", card.rating ?: "")
                    .put("genres", card.genres ?: ""),
            )
        }
        prefs.edit().putString(key, array.toString()).apply()
    }
}
