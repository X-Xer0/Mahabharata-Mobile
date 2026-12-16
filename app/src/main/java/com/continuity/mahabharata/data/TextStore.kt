package com.continuity.mahabharata.data

import android.content.Context
import com.continuity.mahabharata.domain.SearchHit
import com.continuity.mahabharata.domain.TOTAL_PAGES
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.GZIPInputStream

/**
 * The PDF's own text layer, one entry per PDF page (3,723), packed as a
 * form-feed-joined UTF-8 file gzipped into assets by tools/extract_text.js.
 * Painting/map/tree pages honestly have empty text here; Original mode shows
 * those pages as pictures.
 */
class TextStore(private val context: Context) {
    private var pages: List<String>? = null
    private var lowered: List<String>? = null

    suspend fun load() = withContext(Dispatchers.IO) {
        if (pages != null) return@withContext
        // AAPT ships .gz assets decompressed; readAssetText handles both.
        val text = context.readAssetText("pages.txt.gz")
        val list = text.split('\u000C')
        require(list.size == TOTAL_PAGES) { "Expected $TOTAL_PAGES text pages, got ${list.size}" }
        pages = list
    }

    fun textOf(pdfPage: Int): String = pages?.getOrElse(pdfPage - 1) { "" } ?: ""

    fun isLoaded(): Boolean = pages != null

    /** Page-level full-text search over the original words: one hit per
     *  matching page with a snippet around the first match. */
    suspend fun search(query: String): List<SearchHit> = withContext(Dispatchers.Default) {
        val src = pages ?: return@withContext emptyList()
        val q = query.trim().lowercase()
        if (q.isEmpty()) return@withContext emptyList()
        if (lowered == null) lowered = src.map { it.lowercase() }
        val low = lowered!!
        val hits = ArrayList<SearchHit>()
        for (i in src.indices) {
            val idx = low[i].indexOf(q)
            if (idx >= 0) {
                val raw = src[i]
                val start = (idx - 60).coerceAtLeast(0)
                val end = (idx + q.length + 110).coerceAtMost(raw.length)
                val snippet = ("…" + raw.substring(start, end) + "…")
                    .replace(Regex("\\s+"), " ").trim()
                val matchAt = snippet.lowercase().indexOf(q).coerceAtLeast(0)
                hits.add(SearchHit(i + 1, snippet, matchAt, "Original text"))
                if (hits.size >= MAX_HITS) break
            }
        }
        hits
    }

    companion object { private const val MAX_HITS = 200 }
}
