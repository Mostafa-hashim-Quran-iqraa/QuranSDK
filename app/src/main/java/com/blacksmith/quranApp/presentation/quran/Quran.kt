package com.blacksmith.quranApp.presentation.quran

import com.blacksmith.quranApp.data.model.frameColor
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.RectF
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.core.graphics.toColorInt
import androidx.lifecycle.Lifecycle
import com.blacksmith.quranApp.R
import com.blacksmith.quranApp.data.model.BookmarkModel
import com.blacksmith.quranApp.data.model.WordErrorModel
import com.blacksmith.quranApp.presentation.base.theme.gray_400
import com.blacksmith.quranApp.presentation.bookmarks.ErrorWordBottomSheet
import com.blacksmith.quranlib.data.model.QuranAyaRange
import com.blacksmith.quranlib.data.model.WordModel
import com.blacksmith.quranlib.data.util.QuranConstants
import com.blacksmith.quranlib.data.util.component.ComposableLifecycle
import com.blacksmith.quranlib.data.util.helper.toDP
import com.blacksmith.quranlib.data.util.helper.toSP
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageCanvasModeScreen
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageTextModeScreen
import com.blacksmith.quranlib.presentation.quranScreen.WordMenuPositionProvider
import com.blacksmith.quranlib.presentation.theme.Black
import com.blacksmith.quranlib.presentation.theme.White
import kotlinx.coroutines.delay

private val WARD_COLOR = Color(0x4443A047)

@Composable
fun QuranScreen(viewModel: QuranViewModel) {
    val context = LocalContext.current
    ComposableLifecycle { _, event ->
        when (event) {
            Lifecycle.Event.ON_RESUME -> {
                // Reload bookmarks and error words each time the screen resumes.
                viewModel.loadBookmarks(context)
                viewModel.loadErrorWords(context)
                viewModel.loadWard(context)
            }

            Lifecycle.Event.ON_STOP -> {
                viewModel.onDispose()
            }

            else -> {}
        }
    }
    val fontColor = Color(viewModel.fontColor.toColorInt())
    val bgColor = Color(viewModel.bgColor.toColorInt())
    if (viewModel.isIndexVisible) {
        QuranIndexBottomSheet(
            viewModel = viewModel,
            fontColor = fontColor,
            bgColor = bgColor,
            onSurahClick = { page ->
                viewModel.pageToOpen = page
                viewModel.hideIndex()
            }
        )
    }
    if (viewModel.isDisplayVisible) {
        QuranDisplayBottomSheet(viewModel = viewModel, fontColor = fontColor, bgColor = bgColor)
    }
    Content(context, viewModel, bgColor, fontColor)
}

@Composable
fun Content(
    context: Context = LocalContext.current,
    viewModel: QuranViewModel,
    bgColor: Color,
    fontColor: Color
) {
    val context = LocalContext.current


    BackHandler(enabled = viewModel.isSearchVisible) {
        viewModel.hideSearch()
    }

    // Debounce 300ms
    LaunchedEffect(viewModel.searchQuery) {
        delay(300L)
        if (viewModel.searchQuery.length >= 2) {
            viewModel.searchAyas(context, viewModel.searchQuery)
        } else {
            viewModel.clearSearchResults()
        }
    }

    Surface(color = bgColor, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        )
        {
            // ─── AppBar ───────────────────────────────────────────────────────
            if (!viewModel.isSearchVisible) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.toDP, vertical = 8.toDP),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                )
                {
                    Icon(
                        modifier = Modifier
                            .width(30.toDP)
                            .height(30.toDP)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = gray_400),
                                onClick = { (context as QuranActivity).finish() }
                            )
                            .padding(5.toDP),
                        tint = fontColor,
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "",
                    )
                    Text(
                        text = stringResource(R.string.quran),
                        modifier = Modifier.padding(start = 10.toDP),
                        color = fontColor,
                        fontSize = 16.toSP,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    // ── Font size icon ──────────────────────────────────────
                    Icon(
                        modifier = Modifier
                            .size(36.toDP)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = gray_400),
                                onClick = { viewModel.isDisplayVisible = true }
                            )
                            .padding(6.toDP),
                        tint = fontColor,
                        imageVector = Icons.Default.TextFields,
                        contentDescription = stringResource(R.string.display),
                    )
                    // ── Index icon ──────────────────────────────────────────
                    Icon(
                        modifier = Modifier
                            .size(36.toDP)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = gray_400),
                                onClick = { viewModel.showIndex(context) }
                            )
                            .padding(6.toDP),
                        tint = fontColor,
                        imageVector = Icons.Default.List,
                        contentDescription = "Quran Index",
                    )
                    // ── Search icon ─────────────────────────────────────────
                    Icon(
                        modifier = Modifier
                            .size(36.toDP)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = gray_400),
                                onClick = { viewModel.showSearch() }
                            )
                            .padding(6.toDP),
                        tint = fontColor,
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                    )
                }
            } else {
                SearchBar(
                    query = viewModel.searchQuery,
                    onQueryChange = { viewModel.searchQuery = it },
                    onClose = { viewModel.hideSearch() },
                    fontColor = fontColor,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                var selectedWord by remember { mutableStateOf<WordModel?>(null) }
                // The long-pressed word, in the aya mode too.
                var pressedWord by remember { mutableStateOf<WordModel?>(null) }
                var selectedAyahId by remember { mutableStateOf<Int?>(null) }
                var selectedSurahId by remember { mutableStateOf<Int?>(null) }
                var selectedPage by remember { mutableStateOf(0) }
                var showContextMenu by remember { mutableStateOf(false) }
                var selectedWordRectInWindow by remember { mutableStateOf(RectF()) }
                // Error word bottom sheet
                var errorSheetWord by remember { mutableStateOf<WordErrorModel?>(null) }
                var showErrorSheet by remember { mutableStateOf(false) }
                val wordsByAyah = remember {
                    mutableStateListOf<WordModel>()
                }
                val density = LocalDensity.current
                val screenWidthPx = context.resources.displayMetrics.widthPixels
                val menuMarginPx = with(density) { 6.dp.roundToPx() }

                // The aya text shown in the context menu / used for copy-share-bookmark
                val selectedText = remember(
                    selectedWord,
                    selectedAyahId,
                    selectedSurahId,
                    viewModel.highlightType
                ) {
                    if (viewModel.highlightType == QuranConstants.HIGHLIGHT_TYPE_AYA && selectedAyahId != null) {
                        "${wordsByAyah.joinToString(" ") { it.wordText }}\nسورة ${wordsByAyah.firstOrNull()?.surahName} - آية $selectedAyahId"
                    } else {
                        selectedWord?.let { "${it.wordText}\nسورة ${it.surahName} - آية ${it.ayah}" }
                            ?: ""
                    }
                }

                // Is the currently-selected aya already bookmarked?
                val isCurrentBookmarked = remember(
                    selectedAyahId, selectedSurahId, selectedWord, viewModel.bookmarkedAyas
                ) {
                    val sid = selectedSurahId ?: selectedWord?.surahId ?: return@remember false
                    val aid = selectedAyahId ?: selectedWord?.ayah ?: return@remember false
                    viewModel.bookmarkedAyas.any { it.surahId == sid && it.ayah == aid }
                }

                val positionProvider = remember(selectedWordRectInWindow) {
                    WordMenuPositionProvider(
                        wordRectInWindow = selectedWordRectInWindow,
                        menuMarginPx = menuMarginPx,
                        screenWidthPx = screenWidthPx,
                    )
                }

                // Bookmarked aya keys for canvas rendering
                val bookmarkedAyaKeys = remember(viewModel.bookmarkedAyas) {
                    viewModel.bookmarkedAyas.map { it.surahId to it.ayah }
                }
                // Error word locations for canvas rendering
                val errorWordLocations = remember(viewModel.errorWords) {
                    viewModel.errorWords.mapTo(HashSet<String>()) { it.location }
                }

                val wardRanges = remember(viewModel.ward) {
                    listOfNotNull(viewModel.ward?.let {
                        QuranAyaRange(it.fromSurah, it.fromAya, it.toSurah, it.toAya, WARD_COLOR)
                    })
                }

                QuranPageCanvasModeScreen(
                    isReversePager = !viewModel.isArabicLocale(),
                    fontColor = fontColor,
                    quranPagesVersion = viewModel.quranPagesVersion,
                    suraHeaderColor = frameColor(viewModel.surahHeaderColor),
                    suraFrame = viewModel.suraFrame,
                    pageBorder = viewModel.pageBorder,
                    pageBorderColor = frameColor(viewModel.pageBorderColor),
                    suraNameColor = Color(viewModel.surahTitleColor.toColorInt()),
                    highlightColor = Color(viewModel.highlightColor.toColorInt()),
                    ayaNumberInSuraToHighlight = viewModel.ayaNumberInSuraToHighlight,
                    surahIdToHighlight = viewModel.surahIdToHighlight,
                    bookmarkedAyas = bookmarkedAyaKeys,
                    bookmarkHighlightColor = Color(
                        viewModel.bookmarkHighlightColor.let {
                            if (it.isBlank()) "#550073C9" else it
                        }.toColorInt()
                    ),
                    errorWordLocations = errorWordLocations,
                    errorHighlightColor = Color(
                        viewModel.errorHighlightColor.let {
                            if (it.isBlank()) "#FFE53935" else it
                        }.toColorInt()
                    ),
                    hiddenWordLocations = viewModel.hiddenWords,
                    focusedWordLocation = viewModel.focusedWord,
                    focusedWordColor = Color(viewModel.highlightColor.toColorInt()),
                    pageBackground = bgColor,
                    ayahNumberColor = Color(viewModel.ayahNumberColor.toColorInt()),
                    highlightType = viewModel.highlightType,
                    highlightedRanges = wardRanges,
                    isSurahClickable = viewModel.isEnableSuraClick,
                    isFontBold = viewModel.isBoldFont,
                    fontScale = viewModel.fontScale,
                    showHeader = viewModel.showHeader,
                    showQuarterToast = viewModel.showQuarterToast,
                    pageToOpen = viewModel.pageToOpen,
                    isJuzClickable = viewModel.isEnableJuzClick,
                    onClickJuzName = {},
                    onClickSurahName = {},
                    onWordLongPressed = { highlightType, wordModel, wordRectInWindow, selectedAyah, ayahWords, page ->
                        // Clear any existing search-result highlight so the new
                        // long-press highlight can render correctly.
                        viewModel.ayaNumberInSuraToHighlight = -1
                        viewModel.surahIdToHighlight = -1
                        if (highlightType == QuranConstants.HIGHLIGHT_TYPE_AYA) {
                            selectedAyahId = selectedAyah
                            wordsByAyah.clear()
                            wordsByAyah.addAll(ayahWords)
                        } else {
                            selectedWord = wordModel
                        }
                        pressedWord = wordModel
                        selectedSurahId = wordModel.surahId
                        selectedPage = page
                        selectedWordRectInWindow = wordRectInWindow
                        showContextMenu = true
                    },
                    onWordClicked = { wordModel, page ->
                        // Clear search-result highlight on any word tap.
                        viewModel.ayaNumberInSuraToHighlight = -1
                        viewModel.surahIdToHighlight = -1
                        showContextMenu = false
                        // A tap on the empty place of a hidden word shows it again.
                        val location = wordModel.location
                        if (location != null && location in viewModel.hiddenWords) {
                            viewModel.hiddenWords = viewModel.hiddenWords - location
                            return@QuranPageCanvasModeScreen
                        }
                        // If the word is flagged as an error → show bottom sheet
                        val errorEntry =
                            viewModel.errorWords.firstOrNull { it.location == wordModel.location }
                        if (errorEntry != null) {
                            errorSheetWord = errorEntry
                            showErrorSheet = true
                        } else {
                            Toast.makeText(
                                context,
                                "تم الضغط على كلمة: ${wordModel.wordText} سورة ${wordModel.surahName} - آية ${wordModel.ayah}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onPageTap = {
                        // Tapping empty space clears any search-result highlight.
                        viewModel.ayaNumberInSuraToHighlight = -1
                        viewModel.surahIdToHighlight = -1
                    },
                )
                if (showContextMenu && (selectedWord != null || selectedAyahId != null)) {
                    Popup(
                        popupPositionProvider = positionProvider,
                        onDismissRequest = {
                            showContextMenu = false
                            selectedWord = null
                            selectedAyahId = null
                        },
                    )
                    {
                        QuranContextMenu(
                            isBookmarked = isCurrentBookmarked,
                            isWordMode = viewModel.highlightType == QuranConstants.HIGHLIGHT_TYPE_WORD,
                            hasWard = viewModel.ward != null,
                            isFocused = pressedWord?.location == viewModel.focusedWord,
                            hasHidden = viewModel.hiddenWords.isNotEmpty(),
                            onHideWord = {
                                pressedWord?.location?.let { viewModel.hiddenWords = viewModel.hiddenWords + it }
                                showContextMenu = false
                                selectedWord = null
                                selectedAyahId = null
                            },
                            onHideAya = {
                                // The aya's number stays, to show where the aya is.
                                viewModel.hiddenWords = viewModel.hiddenWords + wordsByAyah
                                    .filterNot { word -> word.wordText.all { it in '٠'..'٩' } }
                                    .mapNotNull { it.location }
                                showContextMenu = false
                                selectedWord = null
                                selectedAyahId = null
                            },
                            onShowAll = {
                                viewModel.hiddenWords = emptySet()
                                showContextMenu = false
                                selectedWord = null
                                selectedAyahId = null
                            },
                            onFocusWord = {
                                val location = pressedWord?.location
                                viewModel.focusedWord = location.takeIf { it != viewModel.focusedWord }
                                showContextMenu = false
                                selectedWord = null
                                selectedAyahId = null
                            },
                            onWardStart = {
                                val sid = selectedSurahId
                                val aid = selectedAyahId ?: selectedWord?.ayah
                                if (sid != null && aid != null) viewModel.startWard(context, sid, aid)
                                showContextMenu = false
                                selectedWord = null
                                selectedAyahId = null
                            },
                            onWardEnd = {
                                val sid = selectedSurahId
                                val aid = selectedAyahId ?: selectedWord?.ayah
                                if (sid != null && aid != null && !viewModel.endWard(context, sid, aid)) {
                                    Toast.makeText(
                                        context,
                                        "نهاية الورد لازم تكون بعد بدايته",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                showContextMenu = false
                                selectedWord = null
                                selectedAyahId = null
                            },
                            onWardClear = {
                                viewModel.clearWard(context)
                                showContextMenu = false
                                selectedWord = null
                                selectedAyahId = null
                            },
                            onCopy = {
                                val cb =
                                    context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("quran", selectedText))
                                showContextMenu = false
                                selectedWord = null
                                selectedAyahId = null
                            },
                            onShare = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, selectedText)
                                }
                                context.startActivity(Intent.createChooser(intent, null))
                                showContextMenu = false
                                selectedWord = null
                                selectedAyahId = null
                            },
                            onBookmark = {
                                val sid = selectedSurahId ?: selectedWord?.surahId
                                val aid = selectedAyahId ?: selectedWord?.ayah
                                val sname = selectedWord?.surahName
                                    ?: wordsByAyah.firstOrNull()?.surahName ?: ""
                                val atext = wordsByAyah.joinToString(" ") { it.wordText }
                                    .ifBlank { selectedWord?.wordText ?: "" }
                                if (sid != null && aid != null) {
                                    if (isCurrentBookmarked) {
                                        viewModel.removeBookmark(context, sid, aid)
                                        Toast.makeText(
                                            context,
                                            "تم حذف المرجعية",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        viewModel.addBookmark(
                                            context,
                                            BookmarkModel(
                                                surahId = sid,
                                                ayah = aid,
                                                page = selectedPage,
                                                surahName = sname,
                                                ayaText = atext,
                                            )
                                        )
                                        Toast.makeText(
                                            context,
                                            "تمت إضافة المرجعية",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                showContextMenu = false
                                selectedWord = null
                                selectedAyahId = null
                            },
                            onMarkError = {
                                val word = selectedWord
                                val loc = word?.location
                                if (word != null && loc != null) {
                                    viewModel.addErrorWord(
                                        context,
                                        WordErrorModel(
                                            location = loc,
                                            wordText = word.wordText,
                                            surahId = word.surahId,
                                            surahName = word.surahName,
                                            ayah = word.ayah,
                                            page = selectedPage,
                                        )
                                    )
                                    Toast.makeText(context, "تم تحديد خطأ حفظ", Toast.LENGTH_SHORT)
                                        .show()
                                }
                                showContextMenu = false
                                selectedWord = null
                                selectedAyahId = null
                            },
                        )
                    }
                }

                // Error word bottom sheet
                if (showErrorSheet && errorSheetWord != null) {
                    ErrorWordBottomSheet (
                        word = errorSheetWord!!,
                        onDismiss = {
                            showErrorSheet = false
                            errorSheetWord = null
                        },
                    )
                }

                // نتائج البحث فوق صفحة القرآن
                androidx.compose.animation.AnimatedVisibility(
                    visible = viewModel.isSearchVisible &&
                            (viewModel.searchResults.isNotEmpty() || viewModel.isSearchLoading),
                    modifier = Modifier.align(Alignment.TopStart),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    SearchResultsDropdown(
                        results = viewModel.searchResults,
                        isLoading = viewModel.isSearchLoading,
                        fontColor = fontColor,
                        bgColor = bgColor,
                        onItemClick = { aya ->
                            viewModel.pageToOpen = aya.page ?: 1
                            viewModel.ayaNumberInSuraToHighlight = aya.aya?.toIntOrNull() ?: -1
                            viewModel.surahIdToHighlight = aya.surah?.id?.toIntOrNull() ?: -1
                            viewModel.hideSearch()
                        }
                    )
                }
            }
        }
    }
}

// =============================================================================
// SearchBar
// =============================================================================
@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    fontColor: Color,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.toDP, vertical = 8.toDP),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            modifier = Modifier
                .size(36.toDP)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = gray_400),
                    onClick = onClose
                )
                .padding(6.toDP),
            tint = fontColor,
            imageVector = Icons.Default.Close,
            contentDescription = "Close search",
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.toDP)
                .clip(RoundedCornerShape(20.dp))
                .background(fontColor.copy(alpha = 0.08f))
                .padding(horizontal = 12.toDP, vertical = 8.toDP),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    text = "ابحث في القرآن الكريم...",
                    color = fontColor.copy(alpha = 0.45f),
                    fontSize = 14.toSP,
                    style = TextStyle(textDirection = TextDirection.Rtl),
                )
            }
            BasicTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = fontColor,
                    fontSize = 14.toSP,
                    textDirection = TextDirection.Content,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                cursorBrush = SolidColor(fontColor),
            )
        }
    }
}


// =============================================================================
// QuranContextMenu
// =============================================================================
@Composable
private fun QuranContextMenu(
    isBookmarked: Boolean,
    isWordMode: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onBookmark: () -> Unit,
    onMarkError: () -> Unit,
    hasWard: Boolean,
    onWardStart: () -> Unit,
    onWardEnd: () -> Unit,
    onWardClear: () -> Unit,
    isFocused: Boolean,
    hasHidden: Boolean,
    onHideWord: () -> Unit,
    onHideAya: () -> Unit,
    onShowAll: () -> Unit,
    onFocusWord: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(IntrinsicSize.Max)
            // It scrolls rather than leave the screen.
            .heightIn(max = 420.dp)
            .background(White, shape = RoundedCornerShape(8.dp))
            .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp))
            .verticalScroll(rememberScrollState()),
    ) {
        val wordItems = buildList {
            add((if (isFocused) "إلغاء تظليل الكلمة" else "تظليل الكلمة") to onFocusWord)
            add("إخفاء الكلمة" to onHideWord)
            if (!isWordMode) add("إخفاء الآية" to onHideAya)
            if (hasHidden) add("إظهار كل الكلمات" to onShowAll)
        }
        wordItems.forEach { (label, onClick) ->
            Text(
                text = label,
                color = Black,
                modifier = Modifier
                    .wrapContentWidth()
                    .clickable(onClick = onClick)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )
            HorizontalDivider(color = Color(0xFFEEEEEE))
        }
        Text(
            text = "استماع للآية",
            color = Black,
            modifier = Modifier
                .wrapContentWidth()
                .clickable(onClick = {})
                .padding(horizontal = 20.dp, vertical = 12.dp),
        )
        HorizontalDivider(color = Color(0xFFEEEEEE))
        Text(
            text = "نسخ",
            color = Black,
            modifier = Modifier
                .wrapContentWidth()
                .clickable(onClick = onCopy)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        )
        HorizontalDivider(color = Color(0xFFEEEEEE))
        Text(
            text = "مشاركة",
            color = Black,
            modifier = Modifier
                .wrapContentWidth()
                .clickable(onClick = onShare)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        )
        HorizontalDivider(color = Color(0xFFEEEEEE))
        Text(
            text = if (isBookmarked) "إزالة من المرجعيات" else "إضافة للمرجعيات",
            color = if (isBookmarked) Color(0xFFE57373) else Black,
            modifier = Modifier
                .wrapContentWidth()
                .clickable(onClick = onBookmark)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        )
        val wardItems = buildList {
            add("بداية الورد" to onWardStart)
            add("نهاية الورد" to onWardEnd)
            if (hasWard) add("إلغاء الورد" to onWardClear)
        }
        wardItems.forEach { (label, onClick) ->
            HorizontalDivider(color = Color(0xFFEEEEEE))
            Text(
                text = label,
                color = Black,
                modifier = Modifier
                    .wrapContentWidth()
                    .clickable(onClick = onClick)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
        if (isWordMode) {
            HorizontalDivider(color = Color(0xFFEEEEEE))
            Text(
                text = "تحديد خطأ",
                color = Color(0xFFE53935),
                modifier = Modifier
                    .wrapContentWidth()
                    .clickable(onClick = onMarkError)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

