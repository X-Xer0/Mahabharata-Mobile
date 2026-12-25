package com.continuity.mahabharata.data

import android.content.Context
import android.content.SharedPreferences
import com.continuity.mahabharata.domain.Narration
import com.continuity.mahabharata.domain.ReadMode
import com.continuity.mahabharata.domain.TOTAL_PAGES

enum class ThemeChoice { PARCHMENT, LAMP, SYSTEM }

/** Tiny persisted reader state: where you stopped, what you marked,
 *  how far each volume has been reached, and reading preferences. */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("mahabharata_reader", Context.MODE_PRIVATE)

    var music: Boolean
        get() = sp.getBoolean("music", false)
        set(v) { sp.edit().putBoolean("music", v).apply() }

    var musicLevel: Float
        get() = sp.getFloat("musicLevel", .35f).coerceIn(.05f, 1f)
        set(v) { sp.edit().putFloat("musicLevel", v).apply() }

    var narration: Narration
        get() = Narration.entries.find { it.name == sp.getString("narration", "") } ?: Narration.SANSKRIT
        set(v) { sp.edit().putString("narration", v.name).apply() }

    var speechRate: Float
        get() = sp.getFloat("rate", 1f).coerceIn(.8f, 1.2f)
        set(v) { sp.edit().putFloat("rate", v).apply() }

    var gitaChapter: Int
        get() = sp.getInt("chapter", 0).coerceIn(0, 17)
        set(v) { sp.edit().putInt("chapter", v).apply() }

    var hindi: Boolean
        get() = sp.getBoolean("hindi", false)
        set(v) { sp.edit().putBoolean("hindi", v).apply() }

    var transliteration: Boolean
        get() = sp.getBoolean("transliteration", true)
        set(v) { sp.edit().putBoolean("transliteration", v).apply() }

    var lastPage: Int
        get() = sp.getInt("lastPage", 1).coerceIn(1, TOTAL_PAGES)
        set(v) { sp.edit().putInt("lastPage", v.coerceIn(1, TOTAL_PAGES)).apply() }

    var readMode: ReadMode
        get() = runCatching { ReadMode.valueOf(sp.getString("readMode", ReadMode.ORIGINAL.name)!!) }
            .getOrDefault(ReadMode.ORIGINAL)
        set(v) { sp.edit().putString("readMode", v.name).apply() }

    var bookmarks: Set<Int>
        get() = sp.getString("bookmarks", "")
            ?.split(',')?.mapNotNull { it.trim().toIntOrNull() }
            ?.filter { it in 1..TOTAL_PAGES }?.toSet() ?: emptySet()
        set(v) { sp.edit().putString("bookmarks", v.sorted().joinToString(",")).apply() }

    fun toggleBookmark(page: Int): Boolean {
        val next = bookmarks.toMutableSet()
        val added = next.add(page).also { if (!it) next.remove(page) }
        bookmarks = next
        if (added) noteFurthest(page)
        return added
    }

    fun isBookmarked(page: Int): Boolean = page in bookmarks

    /** Furthest PDF page reached inside each volume (for home progress). */
    fun furthestInVolume(volume: Int): Int =
        furthestMap()[volume]?.let { (start, reached) -> reached - start + 1 } ?: 0

    fun noteFurthest(pdfPage: Int) {
        val map = furthestMap()
        val vol = com.continuity.mahabharata.domain.Book.volumeOf(pdfPage).number
        val cur = map[vol]
        if (cur == null || pdfPage > cur.second) {
            map[vol] = com.continuity.mahabharata.domain.Book.volumeOf(pdfPage).startPage to pdfPage
            sp.edit().putString("furthest", map.entries.joinToString(",") { "${it.key}:${it.value.second}" }).apply()
        }
    }

    private fun furthestMap(): MutableMap<Int, Pair<Int, Int>> {
        val raw = sp.getString("furthest", "") ?: ""
        val map = mutableMapOf<Int, Pair<Int, Int>>()
        for (part in raw.split(',')) {
            val kv = part.split(':')
            if (kv.size == 2) {
                val vol = kv[0].trim().toIntOrNull() ?: continue
                val page = kv[1].trim().toIntOrNull() ?: continue
                val info = com.continuity.mahabharata.domain.Book.volumes.getOrNull(vol - 1) ?: continue
                if (page in info.startPage..info.endPage) map[vol] = info.startPage to page
            }
        }
        return map
    }

    var themeChoice: ThemeChoice
        get() = runCatching { ThemeChoice.valueOf(sp.getString("theme", ThemeChoice.PARCHMENT.name)!!) }
            .getOrDefault(ThemeChoice.PARCHMENT)
        set(v) { sp.edit().putString("theme", v.name).apply() }

    var keepScreenOn: Boolean
        get() = sp.getBoolean("keepScreenOn", true)
        set(v) { sp.edit().putBoolean("keepScreenOn", v).apply() }

    var pageAnimations: Boolean
        get() = sp.getBoolean("pageAnimations", true)
        set(v) { sp.edit().putBoolean("pageAnimations", v).apply() }

    var prefetchNeighbors: Boolean
        get() = sp.getBoolean("prefetch", true)
        set(v) { sp.edit().putBoolean("prefetch", v).apply() }

    /** High render quality: 1.5x fit width (crisper small print on the
     *  1080px-wide screen; costs a little time and cache space). */
    var highQuality: Boolean
        get() = sp.getBoolean("highQuality", false)
        set(v) { sp.edit().putBoolean("highQuality", v).apply() }

    /** 0 small, 1 medium (default), 2 large — Text & Summary modes. */
    var textScaleStep: Int
        get() = sp.getInt("textScale", 1).coerceIn(0, 2)
        set(v) { sp.edit().putInt("textScale", v.coerceIn(0, 2)).apply() }
}
