package com.continuity.mahabharata.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.continuity.mahabharata.domain.TOTAL_PAGES
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The book itself: the untouched source PDF bundled in the APK, copied once
 * to internal storage, then rendered page-by-page with [PdfRenderer].
 * Pictures are therefore exact at any size — no pre-rendered images exist.
 *
 * PdfRenderer allows one open page at a time and is not thread-safe, so all
 * rendering is serialized through [mutex]; callers request pages and the
 * visible page always wins because stale requests are dropped upstream.
 */
class PdfBook(private val context: Context) {

    private val bookFile = File(context.filesDir, "mahabharata.pdf")
    private val mutex = Mutex()
    private var renderer: PdfRenderer? = null
    private var pfd: ParcelFileDescriptor? = null

    /** Pages prepared so far; verified against the source PDF's 3,723. */
    var pageCount: Int = 0
        private set

    // Access-ordered LRU; eviction is done manually in putCache so the byte
    // accounting stays exact (removeEldestEntry would not update it). All
    // access is synchronized: the UI reads cachedBitmap during composition
    // while renders mutate the map on the IO thread.
    private val cache = LinkedHashMap<Int, Bitmap>(8, 0.75f, true)
    private val cacheLock = Any()
    private var cacheBytesTotal = 0

    /** Copy the bundled PDF to internal storage on first launch (with
     *  progress), then open it. Returns the verified page count. */
    suspend fun prepare(onProgress: (Float) -> Unit): Int = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (renderer != null) return@withLock pageCount
            if (!bookFile.exists() || bookFile.length() == 0L) {
                copyAsset(onProgress)
            }
            openRenderer()
            pageCount
        }
    }

    private fun copyAsset(onProgress: (Float) -> Unit) {
        val tmp = File(context.filesDir, "mahabharata.pdf.tmp")
        // openFd needs a stored (not deflated) asset — the build stores the
        // PDF uncompressed; if that ever changes, fall back to indeterminate.
        val total = try {
            context.assets.openFd(ASSET_NAME).use { it.length }
        } catch (_: Exception) {
            -1L
        }
        context.assets.open(ASSET_NAME).use { input ->
            FileOutputStream(tmp).use { out ->
                val buf = ByteArray(1 shl 20)
                var done = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    done += n
                    if (total > 0) onProgress(done.toFloat() / total) else onProgress(0.5f)
                }
                out.flush()
            }
        }
        if (!tmp.renameTo(bookFile)) {
            tmp.copyTo(bookFile, overwrite = true)
            tmp.delete()
        }
    }

    private fun openRenderer() {
        pfd?.close()
        renderer?.close()
        pfd = ParcelFileDescriptor.open(bookFile, ParcelFileDescriptor.MODE_READ_ONLY)
        renderer = PdfRenderer(pfd!!)
        val count = renderer!!.pageCount
        if (count != TOTAL_PAGES) {
            renderer?.close(); renderer = null
            pfd?.close(); pfd = null
            bookFile.delete()
            throw IllegalStateException("Book copy has $count pages, expected $TOTAL_PAGES")
        }
        pageCount = count
    }

    /** Render a 1-based PDF page to a bitmap [widthPx] wide. Results are
     *  cached; a cached bitmap at least 90% of the requested width is reused. */
    suspend fun renderPage(pdfPage: Int, widthPx: Int): Bitmap = withContext(Dispatchers.IO) {
        mutex.withLock {
            val r = renderer ?: throw IllegalStateException("Book not prepared")
            val cached = cachedBitmap(pdfPage)
            if (cached != null && cached.width >= (widthPx * 0.9f).toInt()) return@withLock cached

            r.openPage(pdfPage - 1).use { page ->
                val w = widthPx.coerceIn(1, 1920)
                val scale = w.toFloat() / page.width
                val h = (page.height * scale).toInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                val matrix = Matrix().apply { postScale(scale, scale) }
                page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                putCache(pdfPage, bitmap)
                bitmap
            }
        }
    }

    private fun putCache(page: Int, bitmap: Bitmap) {
        synchronized(cacheLock) {
            cache.remove(page)?.let { cacheBytesTotal -= it.byteCount }
            cache[page] = bitmap
            cacheBytesTotal += bitmap.byteCount
            // Evict eldest entries until within budget (never evict just-added).
            val it = cache.entries.iterator()
            while (cacheBytesTotal > MAX_CACHE_BYTES && it.hasNext()) {
                val e = it.next()
                if (e.key == page) break
                it.remove()
                cacheBytesTotal -= e.value.byteCount
            }
        }
    }

    fun cachedBitmap(pdfPage: Int): Bitmap? = synchronized(cacheLock) { cache[pdfPage] }

    suspend fun close() = mutex.withLock {
        renderer?.close(); renderer = null
        pfd?.close(); pfd = null
        synchronized(cacheLock) { cache.clear(); cacheBytesTotal = 0 }
    }

    companion object {
        private const val ASSET_NAME = "mahabharata.pdf"
        private const val MAX_CACHE_BYTES = 26 * 1024 * 1024
    }
}
