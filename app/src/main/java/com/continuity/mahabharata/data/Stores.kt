package com.continuity.mahabharata.data

import android.content.Context
import com.continuity.mahabharata.domain.GitaChapter
import com.continuity.mahabharata.domain.GitaVerse
import com.continuity.mahabharata.domain.Ledger
import com.continuity.mahabharata.domain.LedgerPerson
import com.continuity.mahabharata.domain.LedgerPlace
import com.continuity.mahabharata.domain.PageSummary
import com.continuity.mahabharata.domain.TOTAL_PAGES
import com.continuity.mahabharata.domain.TimelineEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.zip.GZIPInputStream

/**
 * AAPT decompresses `.gz` assets at packaging time, so `pages.txt.gz` ships
 * inside the APK as plain `pages.txt`. Open the gzipped name first, fall
 * back to the stripped name, and inflate only if the gzip magic is present.
 */
internal fun Context.readAssetText(gzName: String): String {
    val bytes = try {
        assets.open(gzName).use { it.readBytes() }
    } catch (_: java.io.FileNotFoundException) {
        val plainName = gzName.removeSuffix(".gz")
        assets.open(plainName).use { it.readBytes() }
    }
    val isGzip = bytes.size > 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()
    return if (isGzip) {
        GZIPInputStream(bytes.inputStream()).bufferedReader(Charsets.UTF_8).readText()
    } else {
        bytes.decodeToString()
    }
}

private fun Context.readAssetJson(name: String): String = readAssetText(name)

private fun JSONArray.intList(): List<Int> = List(length()) { optInt(it) }

/** The project's one-paragraph summaries (tools/convert_data.js). */
class SummaryStore(private val context: Context) {
    private var summaries: List<PageSummary>? = null

    suspend fun load() = withContext(Dispatchers.IO) {
        if (summaries != null) return@withContext
        val arr = JSONArray(context.readAssetJson("summaries.json.gz"))
        require(arr.length() == TOTAL_PAGES) { "Expected $TOTAL_PAGES summaries, got ${arr.length()}" }
        summaries = List(TOTAL_PAGES) { i ->
            val row = arr.getJSONArray(i)
            PageSummary(row.optString(0), row.optString(1), row.optString(2))
        }
    }

    fun of(pdfPage: Int): PageSummary? = summaries?.getOrElse(pdfPage - 1) { null }
    fun all(): List<PageSummary> = summaries ?: emptyList()
    fun isLoaded(): Boolean = summaries != null
}

class LedgerStore(private val context: Context) {
    private var ledger: Ledger? = null

    suspend fun load() = withContext(Dispatchers.IO) {
        if (ledger != null) return@withContext
        val root = JSONObject(context.readAssetJson("ledger.json.gz"))
        fun people(): List<LedgerPerson> {
            val arr = root.optJSONArray("characters") ?: JSONArray()
            return List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                LedgerPerson(
                    name = o.optString("name"),
                    kind = o.optString("kind"),
                    note = o.optString("note"),
                    on = o.optJSONArray("on")?.intList() ?: emptyList(),
                )
            }
        }
        fun places(): List<LedgerPlace> {
            val arr = root.optJSONArray("places") ?: JSONArray()
            return List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                LedgerPlace(
                    name = o.optString("name"),
                    note = o.optString("note"),
                    on = o.optJSONArray("on")?.intList() ?: emptyList(),
                )
            }
        }
        fun timeline(): List<TimelineEntry> {
            val arr = root.optJSONArray("timeline") ?: JSONArray()
            return List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TimelineEntry(
                    label = o.optString("label"),
                    detail = o.optString("detail"),
                    on = o.optJSONArray("on")?.intList() ?: emptyList(),
                )
            }
        }
        val lineArr = root.optJSONArray("mainLine") ?: JSONArray()
        ledger = Ledger(
            people = people(),
            places = places(),
            timeline = timeline(),
            mainLine = List(lineArr.length()) { lineArr.optString(it) },
            mainLineNote = root.optString("mainLineNote"),
            note = root.optString("note"),
        )
    }

    fun get(): Ledger? = ledger
    fun isLoaded(): Boolean = ledger != null
}

class GitaStore(private val context: Context) {
    private var chapters: List<GitaChapter>? = null

    suspend fun load() = withContext(Dispatchers.IO) {
        if (chapters != null) return@withContext
        val root = JSONObject(context.readAssetJson("gita.json.gz"))
        val arr = root.optJSONArray("chapters") ?: JSONArray()
        chapters = List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val versesArr = o.optJSONArray("verses") ?: JSONArray()
            GitaChapter(
                n = o.optInt("n"),
                titleEn = o.optString("en"),
                titleHi = o.optString("hi"),
                titleSa = o.optString("sa"),
                titleIast = o.optString("iast"),
                verses = List(versesArr.length()) { j ->
                    val v = versesArr.getJSONArray(j)
                    GitaVerse(
                        n = v.optInt(0), speaker = v.optString(1), sa = v.optString(2),
                        tr = v.optString(3), en = v.optString(4), hi = v.optString(5),
                    )
                },
            )
        }
    }

    fun all(): List<GitaChapter> = chapters ?: emptyList()
    fun isLoaded(): Boolean = chapters != null
}
