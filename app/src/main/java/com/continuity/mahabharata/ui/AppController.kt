package com.continuity.mahabharata.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.continuity.mahabharata.audio.ReadingAudio
import com.continuity.mahabharata.data.GitaStore
import com.continuity.mahabharata.data.LedgerStore
import com.continuity.mahabharata.data.PdfBook
import com.continuity.mahabharata.data.Prefs
import com.continuity.mahabharata.data.SummaryStore
import com.continuity.mahabharata.data.TextStore
import com.continuity.mahabharata.data.ThemeChoice
import com.continuity.mahabharata.domain.ReadMode
import com.continuity.mahabharata.domain.SearchHit
import com.continuity.mahabharata.domain.SearchScope
import com.continuity.mahabharata.domain.TOTAL_PAGES
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Single state holder for the whole personal app (manual wiring, no DI
 *  framework — deliberate for a one-device book). Holds the stores, the
 *  reader position, and every persisted preference. */
class AppController(context: Context) {
    val prefs = Prefs(context)
    val audio = ReadingAudio(context, prefs)
    val pdf = PdfBook(context)
    val text = TextStore(context)
    val summaries = SummaryStore(context)
    val ledgerStore = LedgerStore(context)
    val gita = GitaStore(context)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var prepareProgress by mutableFloatStateOf(0f)
    var ready by mutableStateOf(false)
    var fatalError by mutableStateOf<String?>(null)
    var textLoaded by mutableStateOf(false)
    var summariesLoaded by mutableStateOf(false)
    var ledgerLoaded by mutableStateOf(false)
    var gitaLoaded by mutableStateOf(false)

    var currentPage by mutableIntStateOf(prefs.lastPage)
    var mode by mutableStateOf(prefs.readMode)
    var bookmarks by mutableStateOf(prefs.bookmarks)
    var themeChoice by mutableStateOf(prefs.themeChoice)
    var keepScreenOn by mutableStateOf(prefs.keepScreenOn)
    var pageAnimations by mutableStateOf(prefs.pageAnimations)
    var prefetch by mutableStateOf(prefs.prefetchNeighbors)
    var highQuality by mutableStateOf(prefs.highQuality)
    var textScaleStep by mutableIntStateOf(prefs.textScaleStep)

    var pageBitmap by mutableStateOf<Bitmap?>(null)
    var bitmapPage by mutableIntStateOf(0)
    var bitmapWidth by mutableIntStateOf(0)

    private var renderJob: Job? = null
    private var started = false
    private var prefetchJob: Job? = null

    fun start() {
        if (started) return
        started = true
        scope.launch {
            try {
                pdf.prepare { prepareProgress = it }
                ready = true
                noteReached(currentPage)
                // Companion layers load in the background; Original mode is
                // usable the moment the book is prepared. A failed companion
                // layer must never take the book down with it.
                launch { runCatching { text.load() }.onSuccess { textLoaded = true } }
                launch { runCatching { summaries.load() }.onSuccess { summariesLoaded = true } }
                launch { runCatching { ledgerStore.load() }.onSuccess { ledgerLoaded = true } }
                launch { runCatching { gita.load() }.onSuccess { gitaLoaded = true } }
            } catch (e: Exception) {
                fatalError = e.message ?: "The book could not be opened."
            }
        }
    }

    fun goTo(pdfPage: Int, newMode: ReadMode? = null) {
        val target = pdfPage.coerceIn(1, TOTAL_PAGES)
        currentPage = target
        if (newMode != null) changeMode(newMode)
        prefs.lastPage = target
        noteReached(target)
        if (target != bitmapPage) pageBitmap = pdf.cachedBitmap(target)
    }

    fun nextPage() = goTo(currentPage + 1)
    fun previousPage() = goTo(currentPage - 1)

    fun changeMode(m: ReadMode) {
        mode = m
        prefs.readMode = m
    }

    private fun noteReached(page: Int) = prefs.noteFurthest(page)

    fun toggleBookmark(page: Int = currentPage) {
        prefs.toggleBookmark(page)
        bookmarks = prefs.bookmarks
    }

    fun isBookmarked(page: Int = currentPage): Boolean = page in bookmarks

    // --- settings (persisted immediately) ---
    fun changeTheme(c: ThemeChoice) { themeChoice = c; prefs.themeChoice = c }
    fun changeKeepScreenOn(v: Boolean) { keepScreenOn = v; prefs.keepScreenOn = v }
    fun changePageAnimations(v: Boolean) { pageAnimations = v; prefs.pageAnimations = v }
    fun changePrefetch(v: Boolean) { prefetch = v; prefs.prefetchNeighbors = v }
    fun changeHighQuality(v: Boolean) { highQuality = v; prefs.highQuality = v }
    fun changeTextScaleStep(v: Int) { textScaleStep = v.coerceIn(0, 2); prefs.textScaleStep = textScaleStep }

    /** Request the visible Original-mode page at [widthPx]. A newer request
     *  replaces the older one; neighbors are prefetched once this settles. */
    fun requestRender(pdfPage: Int, widthPx: Int, prefetchAfter: Boolean = true) {
        if (widthPx <= 0) return
        val cached = pdf.cachedBitmap(pdfPage)
        if (cached != null && cached.width >= (widthPx * 0.9f).toInt()) {
            pageBitmap = cached; bitmapPage = pdfPage; bitmapWidth = cached.width
        }
        renderJob?.cancel()
        prefetchJob?.cancel()
        renderJob = scope.launch {
            try {
                val bmp = pdf.renderPage(pdfPage, widthPx)
                if (pdfPage == currentPage) {
                    pageBitmap = bmp; bitmapPage = pdfPage; bitmapWidth = bmp.width
                }
                if (prefetchAfter && prefetch && pdfPage == currentPage) {
                    launchPrefetch(pdfPage, widthPx)
                }
            } catch (_: Exception) {
                // Stale/closed renders are dropped silently.
            }
        }
    }

    private fun launchPrefetch(page: Int, widthPx: Int) {
        prefetchJob = scope.launch {
            runCatching { if (page > 1) pdf.renderPage(page - 1, widthPx) }
            runCatching { if (page < TOTAL_PAGES) pdf.renderPage(page + 1, widthPx) }
        }
    }

    suspend fun search(scopeKind: SearchScope, query: String): List<SearchHit> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return when (scopeKind) {
            SearchScope.ORIGINAL_TEXT -> text.search(q)
            SearchScope.SUMMARIES -> withContext(Dispatchers.Default) {
                val hits = ArrayList<SearchHit>()
                for ((i, s) in summaries.all().withIndex()) {
                    val hay = (s.heading + " " + s.summary).lowercase()
                    val idx = hay.indexOf(q)
                    if (idx >= 0) {
                        val from = (idx - 60).coerceAtLeast(0)
                        val to = (idx + q.length + 110).coerceAtMost(hay.length)
                        val snippet = ("…" + (s.heading + " " + s.summary).substring(from, to) + "…")
                            .replace(Regex("\\s+"), " ").trim()
                        hits.add(SearchHit(i + 1, snippet, snippet.lowercase().indexOf(q).coerceAtLeast(0), s.heading))
                        if (hits.size >= 200) break
                    }
                }
                hits
            }
            SearchScope.LEDGER -> withContext(Dispatchers.Default) {
                val l = ledgerStore.get() ?: return@withContext emptyList()
                val hits = ArrayList<SearchHit>()
                fun consider(name: String, note: String, on: List<Int>, label: String) {
                    if (on.isEmpty()) return
                    if (name.lowercase().contains(q) || note.lowercase().contains(q)) {
                        val text = "$name — $note"
                        val idx = text.lowercase().indexOf(q).coerceAtLeast(0)
                        hits.add(SearchHit(on.first(), text, idx, label))
                    }
                }
                l.people.forEach { consider(it.name, it.note, it.on, "Person") }
                l.places.forEach { consider(it.name, it.note, it.on, "Place") }
                l.timeline.forEach { consider(it.label, it.detail, it.on, "Timeline") }
                hits.sortedBy { it.page }.take(200)
            }
        }
    }

    fun close() {
        audio.close()
        scope.cancel()
        CoroutineScope(Dispatchers.IO).launch { pdf.close() }
    }
}
