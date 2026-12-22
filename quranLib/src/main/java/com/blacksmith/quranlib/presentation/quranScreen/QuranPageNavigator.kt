package com.blacksmith.quranlib.presentation.quranScreen

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest

/**
 * Lets the host move a Mushaf pager to any page, even one it opened before (`pageToOpen` only
 * reacts when its value changes).
 *
 * ```kotlin
 * val navigator = remember { QuranPageNavigator() }
 * QuranPageCanvasModeScreen(navigator = navigator)
 * navigator.goToPage(50)
 * ```
 */
@Stable
class QuranPageNavigator {
    /** The page shown by the attached pager (1-based). */
    var currentPage by mutableIntStateOf(1)
        internal set

    internal val requests =
        MutableSharedFlow<Int>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** Animates the attached pager to [page] (1–604). */
    fun goToPage(page: Int) {
        requests.tryEmit(page)
    }
}

internal fun pageIndexOf(page: Int): Int = page.coerceIn(1, QuranViewModel.TOTAL_PAGES) - 1

/** Moves the pager for [pageToOpen] and [navigator], and reports the page on the screen. */
@Composable
internal fun PagerMoves(
    pagerState: PagerState,
    pageToOpen: Int,
    navigator: QuranPageNavigator?,
    onPageChanged: (Int) -> Unit,
) {
    LaunchedEffect(pageToOpen) {
        if (pageToOpen > 0 && pageIndexOf(pageToOpen) != pagerState.currentPage) {
            pagerState.animateScrollToPage(pageIndexOf(pageToOpen))
        }
    }
    LaunchedEffect(navigator, pagerState) {
        navigator?.requests?.collectLatest { pagerState.animateScrollToPage(pageIndexOf(it)) }
    }
    LaunchedEffect(navigator, pagerState.currentPage) {
        navigator?.currentPage = pagerState.currentPage + 1
        onPageChanged(pagerState.currentPage + 1)
    }
}
