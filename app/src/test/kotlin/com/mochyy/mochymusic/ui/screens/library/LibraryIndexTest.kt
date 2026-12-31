package com.mochyy.mochymusic.ui.screens.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryIndexTest {
    @Test fun eachTitleGetsAtMostOneSortKey() {
        val titles = List(2000) { "Song ${(it * 197) % 2000}" }
        var calls = 0
        val sorted = indexSections(titles) { calls++; it }.single().second
        assertEquals(titles.sorted(), sorted)
        assertTrue(calls <= 2 * titles.size)
    }

    @Test
    fun stableSectionOrderWithBoundedNameLookups() {
        val titles = mutableListOf("カ", "Az", "  alpha ", "Я", "ALPHA", "9", "あ", "aB", "Été", " 中国")
        val original = titles.toList()
        var calls = 0
        val sections = indexSections(titles) {
            calls++
            it
        }

        assertEquals(listOf("A", "E", "#", "あ", "か", "中", "Я"), sections.map { it.first.label })
        assertEquals(
            listOf("aB", "  alpha ", "ALPHA", "Az", "Été", "9", "あ", "カ", " 中国", "Я"),
            sections.flatMap { it.second },
        )
        assertEquals(original, titles)
        assertTrue("nameOf called $calls times", calls <= 2 * titles.size + 1)
    }
}
