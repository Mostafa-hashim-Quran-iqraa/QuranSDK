package com.blacksmith.quranApp.presentation.quran

import com.blacksmith.quranlib.presentation.quranScreen.QuranSuraFrame
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageBorder
import com.blacksmith.quranApp.data.model.OWN_COLORS
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.blacksmith.quranApp.data.model.BookmarkModel
import com.blacksmith.quranApp.data.model.WordErrorModel
import com.blacksmith.quranApp.data.util.BookmarkManager
import com.blacksmith.quranApp.data.util.WordErrorManager
import com.blacksmith.quranApp.data.model.WardModel
import com.blacksmith.quranApp.data.util.WardManager
import com.blacksmith.quranApp.presentation.base.BaseViewModel
import com.blacksmith.quranlib.data.model.AyaModel
import com.blacksmith.quranlib.data.model.JuzIndexItem
import com.blacksmith.quranlib.data.util.QuranConstants
import com.blacksmith.quranlib.data.useCase.QuranSearchUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
open class QuranViewModel @Inject constructor(
    private val quranSearch: QuranSearchUseCase,
) : BaseViewModel() {

    var pageToOpen by mutableIntStateOf(0)
    var ayaNumberInSuraToHighlight by mutableIntStateOf(-1)
    var surahIdToHighlight by mutableIntStateOf(-1)
    var highlightType by mutableIntStateOf(QuranConstants.HIGHLIGHT_TYPE_AYA)
    var isEnableJuzClick by mutableStateOf(false)
    var isEnableSuraClick by mutableStateOf(false)
    var isBoldFont by mutableStateOf(true)
    var fontScale by mutableFloatStateOf(1f)
    var showHeader by mutableStateOf(true)
    var showQuarterToast by mutableStateOf(true)
    var isDisplayVisible by mutableStateOf(false)
    private var isDisplayStarted = false

    /** What the settings chose. Once only: the reader may change it here, and then turn the phone. */
    fun startDisplay(fontScale: Float, showHeader: Boolean, showQuarterToast: Boolean) {
        if (isDisplayStarted) return
        isDisplayStarted = true
        this.fontScale = fontScale
        this.showHeader = showHeader
        this.showQuarterToast = showQuarterToast
    }

    var bgColor by mutableStateOf("")
    var fontColor by mutableStateOf("")
    var surahHeaderColor by mutableStateOf("")
    var surahTitleColor by mutableStateOf("")
    var suraFrame by mutableStateOf(QuranSuraFrame.CLASSIC)
    var pageBorder by mutableStateOf(QuranPageBorder.NONE)
    var pageBorderColor by mutableStateOf(OWN_COLORS)
    var highlightColor by mutableStateOf("")
    var bookmarkHighlightColor by mutableStateOf("")
    var errorHighlightColor by mutableStateOf("")
    var ayahNumberColor by mutableStateOf("")

    // ─── Bookmarks state ──────────────────────────────────────────────────────
    var bookmarkedAyas by mutableStateOf<List<BookmarkModel>>(emptyList())
        private set

    fun loadBookmarks(context: Context) {
        bookmarkedAyas = BookmarkManager.getBookmarks(context, quranPagesVersion)
    }

    fun addBookmark(context: Context, bookmark: BookmarkModel) {
        BookmarkManager.saveBookmark(context, quranPagesVersion, bookmark)
        bookmarkedAyas = BookmarkManager.getBookmarks(context, quranPagesVersion)
    }

    fun removeBookmark(context: Context, surahId: Int, ayah: Int) {
        BookmarkManager.removeBookmark(context, quranPagesVersion, surahId, ayah)
        bookmarkedAyas = BookmarkManager.getBookmarks(context, quranPagesVersion)
    }

    fun isBookmarked(context: Context, surahId: Int, ayah: Int): Boolean =
        BookmarkManager.isBookmarked(context, quranPagesVersion, surahId, ayah)

    // ─── Error words state ────────────────────────────────────────────────────
    var errorWords by mutableStateOf<List<WordErrorModel>>(emptyList())
        private set

    fun loadErrorWords(context: Context) {
        errorWords = WordErrorManager.getErrorWords(context, quranPagesVersion)
    }

    fun addErrorWord(context: Context, word: WordErrorModel) {
        WordErrorManager.saveErrorWord(context, quranPagesVersion, word)
        errorWords = WordErrorManager.getErrorWords(context, quranPagesVersion)
    }

    fun removeErrorWord(context: Context, location: String) {
        WordErrorManager.removeErrorWord(context, quranPagesVersion, location)
        errorWords = WordErrorManager.getErrorWords(context, quranPagesVersion)
    }

    fun isErrorWord(context: Context, location: String): Boolean =
        WordErrorManager.isErrorWord(context, quranPagesVersion, location)

    // ─── Ward state ───────────────────────────────────────────────────────────
    var ward by mutableStateOf<WardModel?>(null)
        private set

    fun loadWard(context: Context) {
        ward = WardManager.getWard(context, quranPagesVersion)
    }

    fun startWard(context: Context, surahId: Int, ayah: Int) =
        updateWard(context, ward?.startingAt(surahId, ayah) ?: WardModel.of(surahId, ayah))

    /** False when the aya is before the ward's start. */
    fun endWard(context: Context, surahId: Int, ayah: Int): Boolean {
        val current = ward ?: WardModel.of(surahId, ayah)
        updateWard(context, current.endingAt(surahId, ayah) ?: return false)
        return true
    }

    fun clearWard(context: Context) = updateWard(context, null)

    private fun updateWard(context: Context, newWard: WardModel?) {
        WardManager.saveWard(context, quranPagesVersion, newWard)
        ward = newWard
    }

    // ─── Hidden and focused words, for as long as the screen lives ────────────
    var hiddenWords by mutableStateOf<Set<String>>(emptySet())
    var focusedWord by mutableStateOf<String?>(null)

    var quranPagesVersion by mutableIntStateOf(QuranConstants.VERSION_KING_FAHD_1441)

    // ─── Search state ─────────────────────────────────────────────────────────
    var isSearchVisible by mutableStateOf(false)
        private set
    var searchQuery by mutableStateOf("")
    var searchResults by mutableStateOf<List<AyaModel>>(emptyList())
        private set
    var isSearchLoading by mutableStateOf(false)
        private set

    // Guards against a slower, earlier search (e.g. a longer/tashkeel-heavy
    // query) resolving after a newer one and overwriting its results.
    private var searchJob: Job? = null

    fun showSearch() { isSearchVisible = true }

    fun hideSearch() {
        searchJob?.cancel()
        isSearchVisible = false
        searchQuery = ""
        searchResults = emptyList()
    }

    fun clearSearchResults() {
        searchJob?.cancel()
        searchResults = emptyList()
    }

    fun searchAyas(context: Context, query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            isSearchLoading = true
            searchResults = try {
                quranSearch.searchAyas(context, query, quranPagesVersion)
            } catch (e: Exception) {
                emptyList()
            }
            isSearchLoading = false
        }
    }

    // ─── Juz index state ─────────────────────────────────────────────────────
    var isIndexVisible by mutableStateOf(false)
        private set
    var juzIndex by mutableStateOf<List<JuzIndexItem>>(emptyList())
        private set
    var selectedJuzId by mutableIntStateOf(1)

    fun showIndex(context: Context) {
        isIndexVisible = true
        if (juzIndex.isEmpty()) {
            viewModelScope.launch {
                juzIndex = try {
                    quranSearch.getJuzIndex(context, quranPagesVersion)
                } catch (e: Exception) {
                    emptyList()
                }
            }
        }
    }

    fun hideIndex() { isIndexVisible = false }

    fun onDispose() {}

    override fun onCleared() {
        super.onCleared()
    }
}
