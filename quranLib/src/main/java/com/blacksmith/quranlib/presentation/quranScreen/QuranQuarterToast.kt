package com.blacksmith.quranlib.presentation.quranScreen

import android.content.res.Resources
import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blacksmith.quranlib.R
import com.blacksmith.quranlib.data.model.QuarterIndexItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** The time a page turn takes to end. */
private const val TURN_MS = 250L
private const val SHOWN_MS = 2000L
private const val FADE_MS = 200

/**
 * A short message when the reader turns to a page where a quarter of a hizb starts. Pages passed
 * quickly show none, and neither does the first one. It never takes touches.
 *
 * @param page the page on the screen (1-based)
 */
@Composable
internal fun BoxScope.QuranQuarterToast(
    enabled: Boolean,
    page: Int,
    background: Color,
    foreground: Color,
    load: suspend () -> List<QuarterIndexItem>,
) {
    val isEnabled by rememberUpdatedState(enabled)
    val currentLoad by rememberUpdatedState(load)
    var lastPage by remember { mutableStateOf(page) }
    // They stay while the message fades out.
    var shown by remember { mutableStateOf(emptyList<QuarterIndexItem>()) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(page) {
        if (page == lastPage) return@LaunchedEffect
        lastPage = page
        visible = false
        delay(TURN_MS)
        if (!isEnabled) return@LaunchedEffect
        val here = try {
            currentLoad().filter { it.page == page }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("QuranLib", "The quarters were not loaded", e)
            return@LaunchedEffect
        }
        if (here.isEmpty()) return@LaunchedEffect
        shown = here
        visible = true
        delay(SHOWN_MS)
        visible = false
    }

    val alpha by animateFloatAsState(
        if (visible && enabled) 1f else 0f, tween(FADE_MS), label = "quarterToast"
    )
    if (alpha == 0f || shown.isEmpty()) return
    val resources = LocalResources.current
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .padding(start = 24.dp, end = 24.dp, bottom = 48.dp)
            .alpha(alpha)
            .background(background, CircleShape)
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            text = shown.joinToString("\n") { quarterName(resources, it) },
            color = foreground,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** `الحزب 2`, `ربع الحزب 2`, `نصف الحزب 2` or `ثلاثة أرباع الحزب 2`. */
internal fun quarterName(resources: Resources, quarter: QuarterIndexItem): String =
    // The number is passed as text, so it is not written in the locale's digits.
    resources.getString(quarterNameRes(quarter.numberInHizb), quarter.hizbId.toString())

internal fun quarterNameRes(numberInHizb: Int): Int = when (numberInHizb) {
    1 -> R.string.quran_hizb
    2 -> R.string.quran_hizb_quarter
    3 -> R.string.quran_hizb_half
    else -> R.string.quran_hizb_three_quarters
}
