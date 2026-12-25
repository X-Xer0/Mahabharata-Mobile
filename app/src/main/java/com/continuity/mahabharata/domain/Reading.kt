package com.continuity.mahabharata.domain

// The PDF flattens inline note markers, e.g. "word,1another". Do not match numeric lists or years.
val footnotes = Regex("""(?<=\p{L}[,.;])\d{1,3}(?=\p{L}|\s|$)""")

/** Join long PDF lines while retaining titles, short lines, blank lines and printed hyphens. */
fun reflowText(source: String): String = buildString {
    var previous = ""
    for ((i, raw) in source.lineSequence().withIndex()) {
        val line = raw.trim()
        if (i > 0) {
            when {
                line.isEmpty() || previous.length < 65 -> append('\n')
                previous.endsWith('-') -> Unit
                previous.last() in ".?!।" && line.first().isUpperCase() -> append('\n')
                else -> append(' ')
            }
        }
        append(footnotes.replace(line) { note ->
            if (note.range.last < line.lastIndex && line[note.range.last + 1].isLetter()) note.value + " "
            else note.value
        })
        previous = line
    }
}

enum class Narration(val title: String, val language: String) {
    SANSKRIT("Sanskrit", "sa"), HINDI("हिन्दी", "hi"), ENGLISH("English", "en");

    fun text(verse: GitaVerse) = when (this) {
        SANSKRIT -> verse.sa
        HINDI -> verse.hi
        ENGLISH -> verse.en
    }
}

data class VoiceChoice(val name: String, val language: String, val region: String, val quality: Int)

fun bestVoice(voices: List<VoiceChoice>, language: String) = voices
    .filter { it.language == language }
    .sortedWith(compareByDescending<VoiceChoice> { it.quality }
        .thenByDescending { it.region == "IN" }.thenBy { it.name })
    .firstOrNull()

/** Bound inference memory and pause at natural phrase boundaries. */
fun speechPhrases(text: String): List<String> = buildList {
    for (line in text.split(Regex("[।॥!?;\\n]+"))) {
        var rest = line.trim()
        while (rest.length > 95) {
            val cut = rest.lastIndexOf(' ', 95).takeIf { it > 0 } ?: 95
            add(rest.substring(0, cut))
            rest = rest.substring(cut).trimStart()
        }
        if (rest.isNotEmpty()) add(rest)
    }
}
