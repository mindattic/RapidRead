package com.mindattic.rapidread.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChaptersTest {

    /** Forty words of prose, enough to count as a real section. */
    private val prose = List(8) { "The rain kept falling softly." }.joinToString(" ")

    private fun titles(text: String) = Chapters.detect(text).map { it.title }

    @Test
    fun `numbered headings split a book`() {
        assertEquals(
            listOf("CHAPTER I.", "CHAPTER II."),
            titles("CHAPTER I.\n\n$prose\n\nCHAPTER II.\n\n$prose"),
        )
    }

    @Test
    fun `chapters cover every word and start on their heading`() {
        val text = "Chapter 1\n\n$prose\n\nChapter 2\n\n$prose"
        val words = Chunker.tokenizeDocument(text).words
        val chapters = Chapters.detect(text)
        assertEquals(0, chapters.first().startWord)
        assertEquals(words.size, chapters.last().endWord)
        assertEquals(chapters[0].endWord, chapters[1].startWord)
        assertEquals(listOf("Chapter", "2"), words.subList(chapters[1].startWord, chapters[1].startWord + 2))
    }

    @Test
    fun `a bare chapter number takes the title below it`() {
        assertEquals(
            listOf("CHAPTER I. Down the Rabbit-Hole", "Chapter 2: The Pool of Tears"),
            titles("CHAPTER I.\nDown the Rabbit-Hole\n\n$prose\n\nChapter 2\n\nThe Pool of Tears\n\n$prose"),
        )
    }

    @Test
    fun `a table of contents is not a set of chapters`() {
        val contents = "CHAPTER I. Rain\n\nCHAPTER II. Snow\n\nCHAPTER III. Sun"
        val body = "CHAPTER I. Rain\n\n$prose\n\nCHAPTER II. Snow\n\n$prose\n\nCHAPTER III. Sun\n\n$prose"
        val chapters = Chapters.detect("$contents\n\n$body")
        assertEquals(listOf("CHAPTER I. Rain", "CHAPTER II. Snow", "CHAPTER III. Sun"), chapters.map { it.title })
        assertTrue(chapters.all { it.wordCount >= 40 })
    }

    @Test
    fun `a part title joins its first chapter`() {
        assertEquals(
            listOf("BOOK ONE · CHAPTER I", "CHAPTER II"),
            titles("BOOK ONE\n\nCHAPTER I\n\n$prose\n\nCHAPTER II\n\n$prose"),
        )
    }

    @Test
    fun `bare roman numerals count only as a sequence`() {
        assertEquals(listOf("I", "II", "III"), titles("I\n\n$prose\n\nII\n\n$prose\n\nIII\n\n$prose"))
        assertTrue(titles("$prose\n\nV\n\n$prose\n\nX\n\n$prose").isEmpty())
    }

    @Test
    fun `prologue and epilogue sit beside numbered chapters`() {
        assertEquals(
            listOf("Prologue", "Chapter One", "Chapter Two", "Epilogue"),
            titles("Prologue\n\n$prose\n\nChapter One\n\n$prose\n\nChapter Two\n\n$prose\n\nEpilogue\n\n$prose"),
        )
    }

    @Test
    fun `front matter gets its own entry`() {
        assertEquals(
            listOf(Chapters.FRONT_MATTER_TITLE, "Chapter 1", "Chapter 2"),
            titles("$prose\n\nChapter 1\n\n$prose\n\nChapter 2\n\n$prose"),
        )
    }

    @Test
    fun `pdf text without blank lines keeps its chapters and ignores page headers`() {
        val text = "Chapter 1\n$prose\n12\nChapter 1\n$prose\n13\nChapter 2\n$prose"
        assertEquals(listOf("Chapter 1", "Chapter 2"), titles(text))
    }

    @Test
    fun `a chapter name may be a question`() {
        assertEquals(
            listOf("CHAPTER X. The Lobster Quadrille", "CHAPTER XI. Who Stole the Tarts?"),
            titles("CHAPTER X.\nThe Lobster Quadrille\n\n$prose\n\nCHAPTER XI.\nWho Stole the Tarts?\n\n$prose"),
        )
    }

    @Test
    fun `chapter references in prose are not headings`() {
        val wrapped = "This was explained at some length much earlier in\nChapter 3.\n$prose"
        assertTrue(titles("$wrapped\n\nPart I played in it was small\n\n$prose\n\n$wrapped").isEmpty())
    }

    @Test
    fun `article section headings are used when nothing is numbered`() {
        assertEquals(
            listOf("How it works", "What comes next"),
            titles("How it works\n\n$prose\n\nWhat comes next\n\n$prose"),
        )
    }

    @Test
    fun `text without headings has no chapters`() {
        assertTrue(Chapters.detect("").isEmpty())
        assertTrue(Chapters.detect("$prose\n\n$prose").isEmpty())
        assertTrue(Chapters.detect("Chapter 1\n\n$prose").isEmpty())
    }

    @Test
    fun `indexAt finds the chapter holding a word`() {
        val chapters = listOf(Chapter("A", 0, 10), Chapter("B", 10, 30))
        assertEquals(0, Chapters.indexAt(chapters, 9))
        assertEquals(1, Chapters.indexAt(chapters, 10))
        assertEquals(1, Chapters.indexAt(chapters, 99))
        assertEquals(-1, Chapters.indexAt(emptyList(), 5))
    }
}
