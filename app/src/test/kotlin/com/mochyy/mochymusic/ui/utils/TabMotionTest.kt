package com.mochyy.mochymusic.ui.utils

import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.AnimationVector1D
import com.mochyy.mochymusic.ui.screens.Screens
import org.junit.Assert.*
import org.junit.Test

class TabMotionTest {
    @Test fun onlyDirectTabChangesUseTheShortFade() {
        val roots = Screens.MainScreens.map { it.route }
        for (from in roots) for (to in roots) {
            assertEquals(from != to, isTabSwitch(from, to))
            assertFalse(isTabSwitch(from, to, swiped = true))
        }
        for (detail in listOf(null, "album/{albumId}", "library/songs", "search/{query}", "navidrome/artist/{id}")) {
            assertFalse(isTabSwitch(detail, "home"))
            assertFalse(isTabSwitch("search_input", detail))
        }
    }

    @Test fun defaultTabFadeHasNoHoldAndFinishesBeforePageFade() {
        val zero = AnimationVector1D(0f)
        val one = AnimationVector1D(1f)
        val page = MochyMotion.NavFade.vectorize(Float.VectorConverter).getDurationNanos(zero, one, zero)
        val tab = TabFade.vectorize(Float.VectorConverter).getDurationNanos(zero, one, zero)
        println("Default page fade $page ns before hold, tab fade $tab ns")
        assertEquals(0, TabFade.delay)
        assertTrue(tab in 1 until page)
    }
}
