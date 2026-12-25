package com.continuity.mahabharata

import com.continuity.mahabharata.domain.GitaVerse
import com.continuity.mahabharata.domain.Narration
import com.continuity.mahabharata.domain.VoiceChoice
import com.continuity.mahabharata.domain.bestVoice
import com.continuity.mahabharata.domain.reflowText
import com.continuity.mahabharata.domain.speechPhrases
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingTest {
    @Test fun keepsHeadingsAndHyphensWhenJoiningPdfLines() {
        val prose = "This line contains the opening words of a paragraph long enough to wrap"
        assertEquals("Title\n$prose here.", reflowText("Title\n$prose\nhere."))
        assertEquals("$prose-up.\n\nEnd", reflowText("$prose-\nup.\n\nEnd"))
        assertEquals("A\nB\nC", reflowText("A\nB\nC"))
        assertEquals("", reflowText(""))
        assertEquals("word,1 another", reflowText("word,1another"))
        assertEquals("42,000 and 3.14", reflowText("42,000 and 3.14"))
    }

    @Test fun neverUsesAnotherLanguageOrTransliteration() {
        val verse = GitaVerse(1, "speaker", "संस्कृतम्", "roman", "English", "हिन्दी")
        assertEquals(verse.sa, Narration.SANSKRIT.text(verse))
        assertEquals(verse.hi, Narration.HINDI.text(verse))
        assertEquals(verse.en, Narration.ENGLISH.text(verse))
        val choices = listOf(VoiceChoice("a", "en", "US", 400), VoiceChoice("b", "en", "IN", 400),
            VoiceChoice("c", "hi", "IN", 500), VoiceChoice("d", "en", "IN", 100))
        assertNull(bestVoice(choices, "sa"))
        assertEquals("b", bestVoice(choices, "en")?.name)
        assertEquals("c", bestVoice(choices, "hi")?.name)
    }

    @Test fun phraseBoundariesAndInferenceBudget() {
        assertEquals(listOf("एक", "दो", "तीन"), speechPhrases("एक ।\nदो! तीन॥"))
        val words = List(100) { "राम" }.joinToString(" ")
        val phrases = speechPhrases(words)
        assertTrue(phrases.all { it.length in 1..95 })
        assertEquals(words, phrases.joinToString(" "))
    }
}
