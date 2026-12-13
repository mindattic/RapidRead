package com.mindattic.rapidread.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChunkerTest {

    @Test
    fun `tokenize splits on whitespace and drops empties`() {
        assertEquals(listOf("The", "quick", "brown", "fox."), Chunker.tokenize("  The   quick\nbrown fox.  "))
    }

    @Test
    fun `tokenize of blank text is empty`() {
        assertTrue(Chunker.tokenize("   ").isEmpty())
    }

    @Test
    fun `chunk groups words into fixed-size chunks with a shorter tail`() {
        val chunks = Chunker.chunk(listOf("a", "b", "c", "d", "e"), chunkSize = 2)
        assertEquals(listOf("a b", "c d", "e"), chunks.map { it.displayText })
    }

    @Test
    fun `chunk of one word per chunk is identity`() {
        val chunks = Chunker.chunk(listOf("a", "b", "c"), chunkSize = 1)
        assertEquals(listOf("a", "b", "c"), chunks.map { it.displayText })
    }

    @Test
    fun `holdTimeMs without smart pacing is the plain RSVP formula`() {
        // 300 wpm, 1-word chunk -> 60_000 / 300 = 200ms.
        val ms = Chunker.holdTimeMs(Chunk(listOf("word")), wpm = 300, smartPacing = false)
        assertEquals(200L, ms)
    }

    @Test
    fun `holdTimeMs scales with chunk size`() {
        val ms = Chunker.holdTimeMs(Chunk(listOf("a", "b")), wpm = 300, smartPacing = false)
        assertEquals(400L, ms)
    }

    @Test
    fun `smart pacing adds time for a long word`() {
        val short = Chunker.holdTimeMs(Chunk(listOf("cat")), wpm = 300, smartPacing = true)
        val long = Chunker.holdTimeMs(Chunk(listOf("extraordinarily")), wpm = 300, smartPacing = true)
        assertTrue(long > short)
    }

    @Test
    fun `smart pacing adds a longer pause at a sentence end`() {
        val mid = Chunker.holdTimeMs(Chunk(listOf("word")), wpm = 300, smartPacing = true)
        val end = Chunker.holdTimeMs(Chunk(listOf("word.")), wpm = 300, smartPacing = true)
        assertTrue(end > mid)
    }

    @Test
    fun `orpIndex stays within bounds for short and long words`() {
        assertEquals(0, Chunker.orpIndex(""))
        assertEquals(0, Chunker.orpIndex("a"))
        val idx = Chunker.orpIndex("extraordinarily")
        assertTrue(idx in 0 until "extraordinarily".length)
    }
}
