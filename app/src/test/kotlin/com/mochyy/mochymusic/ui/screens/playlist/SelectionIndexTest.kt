package com.mochyy.mochymusic.ui.screens.playlist

import androidx.compose.runtime.mutableStateListOf
import org.junit.Assert.*
import org.junit.Test

class SelectionIndexTest {
    @Test fun membershipTracksEditsAndKeepsSavedOrderAndDuplicates() {
        val picks = mutableStateListOf(42, 42, 7)
        val index = selectionIndexState(picks)
        assertEquals(listOf(42, 42, 7), index.value)
        picks.addAll((100..150).toList())
        val large = index.value
        assertTrue(large is Set)
        assertSame(large, index.value)
        assertEquals(listOf(42, 42, 7), picks.take(3))
        picks.remove(42)
        assertTrue(42 in index.value)
        picks.remove(42)
        assertFalse(42 in index.value)
        picks.clear()
        assertTrue(index.value.isEmpty())
    }
}
