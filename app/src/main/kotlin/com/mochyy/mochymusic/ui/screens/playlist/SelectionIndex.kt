package com.mochyy.mochymusic.ui.screens.playlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember

// Only membership checks use this index. The saved list keeps order and duplicates.
@Composable
internal fun <T> rememberSelectionIndex(selection: List<T>): State<Collection<T>> =
    remember(selection) { selectionIndexState(selection) }

internal fun <T> selectionIndexState(selection: List<T>): State<Collection<T>> =
    derivedStateOf {
        if (selection.size < 32) selection.toList() else selection.toHashSet()
    }
