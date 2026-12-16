package com.continuity.mahabharata

import com.continuity.mahabharata.domain.Book
import com.continuity.mahabharata.domain.TOTAL_PAGES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BookTest {
    @Test
    fun volumesCoverEveryPdfPageExactlyOnce() {
        assertEquals(10, Book.volumes.size)
        assertEquals(1, Book.volumes.first().startPage)
        assertEquals(TOTAL_PAGES, Book.volumes.last().endPage)
        for (i in 1 until Book.volumes.size) {
            assertEquals(
                Book.volumes[i - 1].endPage + 1,
                Book.volumes[i].startPage,
            )
        }
        assertEquals(TOTAL_PAGES, Book.volumes.sumOf { it.pageCount })
    }

    @Test
    fun volumeOfUsesPdfBoundaries() {
        assertEquals(1, Book.volumeOf(1).number)
        assertEquals(1, Book.volumeOf(276).number)
        assertEquals(2, Book.volumeOf(277).number)
        assertEquals(9, Book.volumeOf(3356).number)
        assertEquals(10, Book.volumeOf(3357).number)
        assertEquals(10, Book.volumeOf(3723).number)
        assertEquals(5, Book.volumeOf(1247).number)
    }

    @Test
    fun volumeOfRejectsOutOfRange() {
        assertThrows(IllegalArgumentException::class.java) { Book.volumeOf(0) }
        assertThrows(IllegalArgumentException::class.java) { Book.volumeOf(3724) }
    }

    @Test
    fun landmarksAreInRange() {
        for ((_, page) in Book.landmarks) {
            assertTrue(page in 1..TOTAL_PAGES)
        }
    }
}
