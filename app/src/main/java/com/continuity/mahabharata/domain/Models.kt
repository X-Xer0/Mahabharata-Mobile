package com.continuity.mahabharata.domain

const val TOTAL_PAGES = 3723
const val GITA_START_PAGE = 1247
const val GITA_END_PAGE = 1279

/** One of the ten printed volumes, keyed by PDF page numbers (the count
 *  behind every summary, bookmark and ledger reference in the project). */
data class VolumeInfo(
    val number: Int,
    val startPage: Int,
    val endPage: Int,
    val sectionsLabel: String,
    val frontRange: String,
    val storyRange: String,
    val backRange: String,
) {
    val pageCount: Int get() = endPage - startPage + 1
    val title: String get() = "Volume $number"
}

object Book {
    // Ranges verified volume by volume in mahabharata_work/critic_pilot.md.
    val volumes: List<VolumeInfo> = listOf(
        VolumeInfo(1, 1, 276, "Sections 1–15", "Front matter 1–20", "Story 21–226", "Back matter 227–276"),
        VolumeInfo(2, 277, 551, "Sections 16–32", "Front matter 277–300", "Story 301–488", "Back matter 489–551"),
        VolumeInfo(3, 552, 882, "Sections 33–44", "Front matter 552–575", "Story 576–815", "Back matter 816–882"),
        VolumeInfo(4, 883, 1185, "Sections 45–59", "Front matter 883–906", "Story 907–1132", "Back matter 1133–1185"),
        VolumeInfo(5, 1186, 1496, "Sections 60–66", "Front matter 1186–1207", "Story 1208–1435", "Back matter 1436–1496"),
        VolumeInfo(6, 1497, 1767, "Sections 67–72", "Front matter 1497–1521", "Story 1522–1725", "Back matter 1726–1767"),
        VolumeInfo(7, 1768, 2253, "Sections 73–77", "Front matter 1768–1799", "Story 1800–2109", "Back matter 2110–2253"),
        VolumeInfo(8, 2254, 2988, "Sections 78–86 (part)", "Front matter 2254–2285", "Story 2286–2739", "Back matter 2740–2988"),
        VolumeInfo(9, 2989, 3356, "Sections 86–87 (part)", "Front matter 2989–3017", "Story 3018–3288", "Back matter 3289–3356"),
        VolumeInfo(10, 3357, 3723, "Sections 87–95", "Front matter 3357–3385", "Story 3386–3670", "Back matter 3671–3723"),
    )

    fun volumeOf(pdfPage: Int): VolumeInfo {
        require(pdfPage in 1..TOTAL_PAGES) { "PDF page out of range: $pdfPage" }
        return volumes.first { pdfPage in it.startPage..it.endPage }
    }

    /** Landmark pages with verified PDF numbers. */
    val landmarks: List<Pair<String, Int>> = listOf(
        "Cover" to 1,
        "Family trees" to 9,
        "Map of the epic" to 13,
        "Bhagavad Gita begins (Section 63)" to GITA_START_PAGE,
        "The war ends (Volume 7 story ends)" to 2109,
        "The Mahabharata ends (Svargarohana)" to 3670,
        "Final page (imprint)" to 3723,
    )
}

enum class ReadMode { ORIGINAL, TEXT, SUMMARY }

data class PageSummary(val heading: String, val kind: String, val summary: String)

data class LedgerPerson(val name: String, val kind: String, val note: String, val on: List<Int>)
data class LedgerPlace(val name: String, val note: String, val on: List<Int>)
data class TimelineEntry(val label: String, val detail: String, val on: List<Int>)

data class Ledger(
    val people: List<LedgerPerson>,
    val places: List<LedgerPlace>,
    val timeline: List<TimelineEntry>,
    val mainLine: List<String>,
    val mainLineNote: String,
    val note: String,
)

data class GitaVerse(val n: Int, val speaker: String, val sa: String, val tr: String, val en: String, val hi: String)
data class GitaChapter(
    val n: Int,
    val titleEn: String,
    val titleHi: String,
    val titleSa: String,
    val titleIast: String,
    val verses: List<GitaVerse>,
)

enum class SearchScope { ORIGINAL_TEXT, SUMMARIES, LEDGER }

/** One search hit. [matchStart] is the index of the match inside [snippet]. */
data class SearchHit(val page: Int, val snippet: String, val matchStart: Int, val contextLabel: String)
