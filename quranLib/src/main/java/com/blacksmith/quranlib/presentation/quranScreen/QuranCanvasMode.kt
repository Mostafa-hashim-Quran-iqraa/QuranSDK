package com.blacksmith.quranlib.presentation.quranScreen

import android.content.Context
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import com.blacksmith.quranlib.R
import com.blacksmith.quranlib.data.model.ChapterModel
import com.blacksmith.quranlib.data.model.QuranAyaRange
import com.blacksmith.quranlib.data.model.QuranPageModel
import com.blacksmith.quranlib.data.model.SurahModel
import com.blacksmith.quranlib.data.model.WordModel
import com.blacksmith.quranlib.data.util.QuranConstants
import com.blacksmith.quranlib.data.util.component.ComposableLifecycle
import com.blacksmith.quranlib.data.util.component.ErrorView
import com.blacksmith.quranlib.data.util.component.LoaderLottie
import com.blacksmith.quranlib.data.util.helper.toArabicNumber
import com.blacksmith.quranlib.data.util.helper.toSP
import com.blacksmith.quranlib.presentation.theme.Black
import com.blacksmith.quranlib.presentation.theme.GreenDark
import com.blacksmith.quranlib.presentation.theme.White
import com.blacksmith.quranlib.presentation.theme.amiri_quran
import com.blacksmith.quranlib.presentation.theme.colorPrimary
import com.blacksmith.quranlib.presentation.theme.colorPrimaryMoreLight
import com.blacksmith.quranlib.presentation.theme.red_light
import kotlinx.coroutines.flow.first

private val PAGE_PADDING = 10.dp

/** Between a page's border and the sides of the screen. */
private val BORDER_MARGIN = 3.dp

/** How far from the current page the words are measured ahead. */
private const val PREPARED_RANGE = 3

/** The part of the page a slow drag has to pass to turn it. */
internal const val PAGE_TURN_THRESHOLD = 0.2f

// =============================================================================
// QuranPageScreen — public entry point
// =============================================================================
/**
 * Mushaf pager drawn on a canvas.
 *
 * @param fontScale       Size of the text. At 1 (or less) the page is the printed Mushaf's, line by
 *                        line. Above it, the words of the page flow into more lines and the page
 *                        scrolls down; every page keeps its own words.
 * @param highlightedRanges Ayas highlighted together, each range in its own colour, such as a daily
 *                        portion. Bookmarks and the selection are drawn over them.
 * @param errorBackgroundColor Drawn behind the [errorWordLocations], when specified: the letters of the
 *                        tajweed fonts have colours of their own, and do not take another.
 * @param hiddenWordLocations Words (`surah:aya:word`) that are not drawn, for a reader who tests what is
 *                        memorized. Their places stay empty, and still take taps.
 * @param focusedWordLocation One word drawn over [focusedWordColor], such as the word that is being read.
 *                        An enlarged page scrolls to keep it in sight.
 * @param showHeader      Shows the juz and surah names above every page.
 * @param headerColor     Colour of those names; [fontColor] when unspecified.
 * @param showQuarterToast Names the hizb, or its quarter, half or three quarters, in a short message
 *                        when the reader turns to the page where it starts. It is drawn in
 *                        [fontColor], with [pageBackground] for the text.
 * @param suraFrame       The frame around the names of the surahs, in [suraHeaderColor], or in its own
 *                        colours when that is unspecified.
 * @param pageBorder      The border around the text of every page. The text gets smaller to stay
 *                        inside it.
 * @param pageBorderColor Its colour; its own colours when unspecified.
 * @param navigator       Moves the pager from outside, also to a page it was sent to before.
 * @param loadingContent  Replaces the SDK's progress screens; gets the progress (0–1), or null.
 * @param errorContent    Replaces the SDK's error screens; gets the action that tries again.
 */
@Composable
fun QuranPageCanvasModeScreen(
    viewModel: QuranViewModel = hiltViewModel(),
    quranPagesVersion: Int = QuranConstants.VERSION_KING_FAHD_1441,
    isReversePager: Boolean = false,
    pageBackground: Color = White,
    fontColor: Color = Black,
    suraHeaderColor: Color = GreenDark,
    suraNameColor: Color = GreenDark,
    highlightColor: Color = colorPrimaryMoreLight,
    ayahNumberColor: Color = red_light,
    highlightType: Int = QuranConstants.HIGHLIGHT_TYPE_AYA,
    isSurahClickable: Boolean = false,
    isJuzClickable: Boolean = false,
    isFontBold: Boolean = false,
    pageToOpen: Int = 0,
    ayaNumberInSuraToHighlight: Int = -1,
    surahIdToHighlight: Int = -1,
    bookmarkedAyas: List<Pair<Int, Int>> = emptyList(),
    bookmarkHighlightColor: Color = Color(0x550073C9),
    highlightedRanges: List<QuranAyaRange> = emptyList(),
    errorWordLocations: Set<String> = emptySet(),
    errorHighlightColor: Color = Color(0xFFE53935),
    errorBackgroundColor: Color = Color.Unspecified,
    hiddenWordLocations: Set<String> = emptySet(),
    focusedWordLocation: String? = null,
    focusedWordColor: Color = colorPrimaryMoreLight,
    fontScale: Float = 1f,
    showHeader: Boolean = true,
    headerColor: Color = Color.Unspecified,
    showQuarterToast: Boolean = false,
    suraFrame: QuranSuraFrame = QuranSuraFrame.CLASSIC,
    pageBorder: QuranPageBorder = QuranPageBorder.NONE,
    pageBorderColor: Color = Color.Unspecified,
    navigator: QuranPageNavigator? = null,
    loadingContent: (@Composable (progress: Float?) -> Unit)? = null,
    errorContent: (@Composable (retry: () -> Unit) -> Unit)? = null,
    onClickJuzName: (ChapterModel) -> Unit = {},
    onClickSurahName: (SurahModel) -> Unit = {},
    // Last Int = page number (currentPage + 1) where the long-press happened
    onWordLongPressed: (highlightType: Int, WordModel, RectF, Int?, List<WordModel>, Int) -> Unit = { _, _, _, _, _, _ -> },
    // Last Int = page number (1-based) where the click happened
    onWordClicked: (WordModel, Int) -> Unit = { _, _ -> },
    onPageTap: () -> Unit = {},
    onPageChanged: (Int) -> Unit = {},
) {
    QuranPagerScaffold(
        viewModel = viewModel,
        quranPagesVersion = quranPagesVersion,
        pageBackground = pageBackground,
        fontColor = fontColor,
        pageToOpen = pageToOpen,
        showQuarterToast = showQuarterToast,
        navigator = navigator,
        loadingContent = loadingContent,
        errorContent = errorContent,
        onPageChanged = onPageChanged,
    ) { pagerState ->
        val context = LocalContext.current
        val density = LocalDensity.current
        val cache = remember { QuranPageCache() }
        // The size of a page's lines; every page has the same.
        var bodySize by remember { mutableStateOf<IntSize?>(null) }
        // How much smaller the text is inside a border.
        var bodyScale by remember { mutableStateOf(1f) }
        val borderArt = rememberPageBorderArt(pageBorder)
        val bookmarks = remember(bookmarkedAyas) { bookmarkedAyas.toSet() }
        val scale = fontScale.coerceAtLeast(1f)

        LaunchedEffect(pagerState.currentPage, bodySize, bodyScale, scale, density, viewModel.quranPageModels.size) {
            val size = bodySize ?: return@LaunchedEffect
            val current = pagerState.currentPage
            cache.trim(current, PREPARED_RANGE + 1)
            for (index in pagesAround(current, PREPARED_RANGE)) {
                val page = viewModel.quranPageModels.getOrNull(index) ?: continue
                val typeface = viewModel.loadTypefaceForPage(context, index + 1)
                cache.prepare(index, page, pageSpec(typeface, size, bodyScale, scale, density, viewModel.hasTextFont))
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            reverseLayout = isReversePager,
            beyondViewportPageCount = 1,
            flingBehavior = PagerDefaults.flingBehavior(
                pagerState, snapPositionalThreshold = PAGE_TURN_THRESHOLD
            ),
        ) { index ->
            val page = viewModel.quranPageModels.getOrNull(index)
            if (page == null) {
                Box(Modifier.fillMaxSize())
                return@HorizontalPager
            }
            QuranPageFrame(
                page = page,
                fontColor = fontColor,
                showHeader = showHeader,
                headerColor = headerColor,
                isJuzClickable = isJuzClickable,
                isSurahClickable = isSurahClickable,
                onClickJuzName = onClickJuzName,
                onClickSurahName = onClickSurahName,
            ) { modifier ->
                val typeface = rememberPageTypeface(viewModel, context, index)
                val suraNameTypeface = viewModel.typefaceSuraName
                if (typeface == null || suraNameTypeface == null) {
                    PageSpinner(if (suraHeaderColor == Color.Unspecified) fontColor else suraHeaderColor, modifier)
                    return@QuranPageFrame
                }
                BoxWithConstraints(modifier) {
                    val plainWidth = constraints.maxWidth - with(density) { (PAGE_PADDING * 2).toPx() }
                    QuranPageBorderBox(
                        art = borderArt,
                        color = pageBorderColor,
                        gap = BORDER_GAP,
                        depth = BORDER_DEPTH,
                        modifier = Modifier.padding(
                            horizontal = if (borderArt == null) PAGE_PADDING else BORDER_MARGIN
                        ),
                    ) {
                        BoxWithConstraints {
                            val size = IntSize(constraints.maxWidth, constraints.maxHeight)
                            val textScale = if (borderArt == null) 1f else size.width / plainWidth
                            LaunchedEffect(size, textScale) {
                                bodySize = size
                                bodyScale = textScale
                            }
                            val spec = pageSpec(typeface, size, textScale, scale, density, viewModel.hasTextFont)
                            val style = remember(
                                spec, isFontBold, fontColor, ayahNumberColor, errorHighlightColor,
                                suraHeaderColor, suraNameColor, suraNameTypeface, suraFrame, borderArt,
                            ) {
                                QuranPageStyle(
                                    typeface = typeface,
                                    textSize = spec.baseTextSize * spec.fontScale,
                                    baseTextSize = spec.baseTextSize,
                                    horizontalPadding = if (borderArt == null) with(density) { PAGE_PADDING.toPx() } else 0f,
                                    isBold = isFontBold,
                                    fontColor = fontColor.toArgb(),
                                    ayahNumberColor = ayahNumberColor.toArgb(),
                                    errorColor = errorHighlightColor.toArgb(),
                                    suraHeaderColor = suraHeaderColor.takeIf { it != Color.Unspecified }?.toArgb(),
                                    suraNameColor = suraNameColor.toArgb(),
                                    suraNameTypeface = suraNameTypeface,
                                    // The name is a drawing with room around it in Hafs, and text in the others.
                                    suraNameScale = if (viewModel.hasTextFont) 1f else 1.4f,
                                    suraHeader = suraFrame.image?.let { viewModel.getBitmap(context, it) },
                                    isSuraHeaderSilhouette = suraFrame.isSilhouette,
                                    basmala = viewModel.getBitmap(context, R.drawable.basmala),
                                    basmalaText = viewModel::basmalaOf,
                                    isBoldApart = viewModel.hasTextFont,
                                )
                            }
                            CanvasQuranPage(
                                page = page,
                                layout = remember(page, spec) { cache.obtain(index, page, spec) },
                                style = style,
                                isScrollable = scale > 1f,
                                shownAya = (surahIdToHighlight to ayaNumberInSuraToHighlight)
                                    .takeIf { surahIdToHighlight != -1 && ayaNumberInSuraToHighlight != -1 },
                                bookmarks = bookmarks,
                                ranges = highlightedRanges,
                                errorWords = errorWordLocations,
                                errorBackgroundColor = errorBackgroundColor,
                                hiddenWords = hiddenWordLocations,
                                focusedWord = focusedWordLocation,
                                focusedWordColor = focusedWordColor,
                                highlightType = highlightType,
                                highlightColor = highlightColor,
                                bookmarkColor = bookmarkHighlightColor,
                                onWordLongPressed = onWordLongPressed,
                                onWordClicked = onWordClicked,
                                onPageTap = onPageTap,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun pageSpec(
    typeface: Typeface,
    size: IntSize,
    textScale: Float,
    scale: Float,
    density: Density,
    hasTextFont: Boolean,
) =
    with(density) {
        val textSize = BASE_TEXT_SIZE_DP.dp.toPx() * textScale
        QuranPageSpec(
            typeface = typeface,
            size = size,
            baseTextSize = textSize,
            wordGap = if (hasTextFont) textSize * TEXT_FONT_WORD_GAP else WORD_GAP_DP.dp.toPx(),
            fontScale = scale,
            minReflowGap = if (hasTextFont) TEXT_FONT_WORD_GAP else MIN_REFLOW_GAP,
        )
    }

// =============================================================================
// Shared by the canvas and the text screens
// =============================================================================
/**
 * Downloads and loads the Mushaf, then shows [pager] with the quarter message over it.
 */
@Composable
internal fun QuranPagerScaffold(
    viewModel: QuranViewModel,
    quranPagesVersion: Int,
    pageBackground: Color,
    fontColor: Color,
    pageToOpen: Int,
    showQuarterToast: Boolean,
    navigator: QuranPageNavigator?,
    loadingContent: (@Composable (progress: Float?) -> Unit)?,
    errorContent: (@Composable (retry: () -> Unit) -> Unit)?,
    onPageChanged: (Int) -> Unit,
    pager: @Composable (PagerState) -> Unit,
) {
    QuranDataGuard(
        versionNumber = quranPagesVersion,
        loadingContent = loadingContent,
        errorContent = errorContent,
    ) {
        val context = LocalContext.current
        val load = { viewModel.getData(context, quranPagesVersion) }
        ComposableLifecycle { _, event ->
            if (event == Lifecycle.Event.ON_START && !viewModel.isDataLoaded) load()
        }
        LaunchedEffect(quranPagesVersion) {
            if (viewModel.isDataLoaded && viewModel.pagesVersion != quranPagesVersion) load()
        }

        val pagerState = rememberPagerState(initialPage = pageIndexOf(pageToOpen)) {
            QuranViewModel.TOTAL_PAGES
        }
        val pageChanged by rememberUpdatedState(onPageChanged)
        PagerMoves(pagerState, pageToOpen, navigator) { pageChanged(it) }
        LaunchedEffect(pagerState.currentPage, viewModel.isDataLoaded) {
            viewModel.preloadFontsAround(context, pagerState.currentPage + 1, range = 3)
        }

        Surface(color = pageBackground, modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    viewModel.isShowLoader ->
                        if (loadingContent != null) loadingContent(null)
                        else LoaderLottie(R.raw.loader_circle, colorPrimary, 40, 40)

                    viewModel.isShowError ->
                        if (errorContent != null) errorContent(load)
                        else ErrorView(title = "Error", message = "Error", onClick = load)

                    else -> {
                        Box(Modifier.fillMaxSize().padding(bottom = 10.dp)) { pager(pagerState) }
                        QuranQuarterToast(
                            enabled = showQuarterToast,
                            page = pagerState.currentPage + 1,
                            background = fontColor,
                            foreground = pageBackground,
                            load = { viewModel.quranRepository.getQuarters(context, quranPagesVersion) },
                        )
                    }
                }
            }
        }
    }
}

/** The juz and surah names, the page's [body], and the page number. */
@Composable
internal fun QuranPageFrame(
    page: QuranPageModel,
    fontColor: Color,
    showHeader: Boolean,
    headerColor: Color,
    isJuzClickable: Boolean,
    isSurahClickable: Boolean,
    onClickJuzName: (ChapterModel) -> Unit,
    onClickSurahName: (SurahModel) -> Unit,
    body: @Composable (Modifier) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showHeader) {
            val color = if (headerColor == Color.Unspecified) fontColor else headerColor
            Row(
                modifier = Modifier
                    .padding(horizontal = PAGE_PADDING)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderText(page.chapterModel.name_ar, color, isJuzClickable) {
                    onClickJuzName(page.chapterModel)
                }
                HeaderText(page.surahModel.name_ar, color, isSurahClickable) {
                    onClickSurahName(page.surahModel)
                }
            }
        }
        body(
            Modifier
                .fillMaxWidth()
                .weight(1f)
        )
        Text(
            color = fontColor,
            text = remember(page) { toArabicNumber(page.pageNumber) },
            fontFamily = amiri_quran,
            fontSize = 14.toSP,
        )
    }
}

@Composable
private fun HeaderText(text: String?, color: Color, isClickable: Boolean, onClick: () -> Unit) {
    Text(
        text = text ?: "",
        color = color,
        fontSize = 14.toSP,
        fontFamily = amiri_quran,
        textDecoration = if (isClickable) TextDecoration.Underline else TextDecoration.None,
        modifier = Modifier.clickable(enabled = isClickable, onClick = onClick),
    )
}

/** The page's font, or null while it loads. */
@Composable
internal fun rememberPageTypeface(viewModel: QuranViewModel, context: Context, index: Int): Typeface? {
    val fontReady = viewModel.fontReadyState[index + 1]
    return remember(index, fontReady) { viewModel.getTypefaceForPage(context, index + 1) }
}

@Composable
internal fun PageSpinner(color: Color, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = color, modifier = Modifier.size(32.dp), strokeWidth = 2.dp)
    }
}

// =============================================================================
// CanvasQuranPage
// =============================================================================
/** One page drawn on a canvas, with tap / long-press on words. */
@Composable
private fun CanvasQuranPage(
    page: QuranPageModel,
    layout: QuranPageLayout,
    style: QuranPageStyle,
    isScrollable: Boolean,
    shownAya: Pair<Int, Int>?,
    bookmarks: Set<Pair<Int, Int>>,
    ranges: List<QuranAyaRange>,
    errorWords: Set<String>,
    errorBackgroundColor: Color,
    hiddenWords: Set<String>,
    focusedWord: String?,
    focusedWordColor: Color,
    highlightType: Int,
    highlightColor: Color,
    bookmarkColor: Color,
    onWordLongPressed: (Int, WordModel, RectF, Int?, List<WordModel>, Int) -> Unit,
    onWordClicked: (WordModel, Int) -> Unit,
    onPageTap: () -> Unit,
) {
    var selectedWord by remember(page) { mutableStateOf<WordModel?>(null) }
    var selectedAya by remember(page) { mutableStateOf<Pair<Int, Int>?>(null) }
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val longPressed by rememberUpdatedState(onWordLongPressed)
    val clicked by rememberUpdatedState(onWordClicked)
    val tapped by rememberUpdatedState(onPageTap)
    val painter = remember(style) { QuranPagePainter(style) }
    val highlight = QuranPageHighlight(
        highlightType = highlightType,
        selectedWord = selectedWord,
        selectedAya = selectedAya,
        shownAya = shownAya,
        bookmarks = bookmarks,
        ranges = ranges,
        color = highlightColor.toArgb(),
        bookmarkColor = bookmarkColor.toArgb(),
        errorWords = if (errorBackgroundColor == Color.Unspecified) emptySet() else errorWords,
        errorBackgroundColor = errorBackgroundColor.toArgb(),
        hiddenWords = hiddenWords,
        focusedWord = focusedWord,
        focusedWordColor = focusedWordColor.toArgb(),
    )

    // An enlarged page opens at its top, or at the aya highlighted from outside.
    val scroll = remember(page) { ScrollState(0) }
    LaunchedEffect(layout, shownAya) {
        if (!isScrollable || shownAya == null) return@LaunchedEffect
        layout.lines.firstOrNull { line ->
            line.words.any { it.word.surahId == shownAya.first && it.word.ayah == shownAya.second }
        }?.let { scroll.scrollTo(it.top.toInt()) }
    }
    LaunchedEffect(layout, focusedWord) {
        if (!isScrollable || focusedWord == null) return@LaunchedEffect
        val line = layout.lines.firstOrNull { line ->
            line.words.any { it.word.location == focusedWord }
        } ?: return@LaunchedEffect
        // Known after the page is measured.
        val viewport = snapshotFlow { scroll.viewportSize }.first { it > 0 }
        val target = scrollToShow(line, scroll.value, viewport)
        if (target != scroll.value) scroll.animateScrollTo(target)
    }

    Box(
        Modifier
            .fillMaxSize()
            .then(if (isScrollable) Modifier.verticalScroll(scroll) else Modifier)
    ) {
        val height = with(LocalDensity.current) { layout.height.toDp() }
        val size = Modifier
            .fillMaxWidth()
            .height(height)
        // Apart from the words, so that selecting one does not draw them all again.
        Canvas(size) {
            drawIntoCanvas { drawHighlights(it.nativeCanvas, layout, highlight) }
        }
        Canvas(
            size
                .onGloballyPositioned { coordinates[0] = it }
                .pointerInput(layout, highlightType) {
                    detectTapGestures(
                        onTap = { offset ->
                            selectedWord = null
                            selectedAya = null
                            layout.wordAt(offset.x, offset.y)?.let { (_, hit) ->
                                clicked(hit.word, page.pageNumber)
                            }
                            // Always notify so the host can clear any external highlight
                            // (e.g. a search-result highlight) when the user taps the page.
                            tapped()
                        },
                        onLongPress = { offset ->
                            val (line, hit) = layout.wordAt(offset.x, offset.y)
                                ?: return@detectTapGestures
                            val word = hit.word
                            val isAyaMode = highlightType == QuranConstants.HIGHLIGHT_TYPE_AYA
                            selectedAya = if (isAyaMode) word.surahId to word.ayah else null
                            selectedWord = if (isAyaMode) null else word
                            // Where the page's own top left is now, also when it is scrolled.
                            val origin = coordinates[0]?.takeIf { it.isAttached }
                                ?.localToWindow(Offset.Zero) ?: Offset.Zero
                            longPressed(
                                highlightType,
                                word,
                                RectF(
                                    origin.x + hit.left,
                                    origin.y + line.top,
                                    origin.x + hit.right,
                                    origin.y + line.bottom,
                                ),
                                if (isAyaMode) word.ayah else null,
                                page.lines.flatMap { it.words }
                                    .filter { it.surahId == word.surahId && it.ayah == word.ayah },
                                page.pageNumber,
                            )
                        },
                    )
                },
        ) {
            drawIntoCanvas { painter.draw(it.nativeCanvas, layout, errorWords, hiddenWords) }
        }
    }
}

// =============================================================================
// WordMenuPositionProvider
// بياخد موقع الكلمة في الـ window ويحسب موقع المنيو فوقها أو تحتها
// الـ Popup بيستدعي calculatePosition بعد ما يحسب حجمه الفعلي
// =============================================================================
@Stable
class WordMenuPositionProvider(
    private val wordRectInWindow: android.graphics.RectF,
    private val menuMarginPx: Int,
    private val screenWidthPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val menuH = popupContentSize.height
        val menuW = popupContentSize.width

        val wordTop = wordRectInWindow.top.toInt()
        val wordBottom = wordRectInWindow.bottom.toInt()
        val wordLeft = wordRectInWindow.left.toInt()

        // فوق الكلمة لو في مكان كافي، وإلا تحتها
        val y = if (wordTop - menuH - menuMarginPx >= 0) {
            wordTop - menuH - menuMarginPx
        } else {
            wordBottom + menuMarginPx
        }

        // X: نبدأ من يسار الكلمة مع تجنب الخروج من الشاشة
        val x = wordLeft.coerceIn(0, (screenWidthPx - menuW).coerceAtLeast(0))

        return IntOffset(x, y)
    }
}