package com.blacksmith.quranlib.presentation.quranScreen

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Typeface
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blacksmith.quranlib.R
import com.blacksmith.quranlib.data.model.AyaModel
import com.blacksmith.quranlib.data.model.ChapterModel
import com.blacksmith.quranlib.data.model.QuranPageModel
import com.blacksmith.quranlib.data.model.SurahModel
import com.blacksmith.quranlib.domain.remote.QuranRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import androidx.core.graphics.createBitmap
import com.blacksmith.quranlib.data.util.QuranConstants
import com.blacksmith.quranlib.data.util.QuranDownloadManager
import com.blacksmith.quranlib.data.util.Riwaya
import com.blacksmith.quranlib.data.util.buildQuranPages
import java.util.concurrent.ConcurrentHashMap

@HiltViewModel
class QuranViewModel @Inject constructor(
    var quranRepository: QuranRepository,
) : ViewModel() {

    var isDataLoaded by mutableStateOf(false)
        private set
    var isShowLoader by mutableStateOf(true)
        private set
    var isShowError by mutableStateOf(false)
        private set
    var quranPageModels = mutableStateListOf<QuranPageModel>()
        private set
    var pagesVersion = QuranConstants.VERSION_KING_FAHD_1441

    private val _typefaceCache = object : LinkedHashMap<String, Typeface>(
        MAX_CACHED_FONTS + 1, 0.75f, true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Typeface>): Boolean =
            size > MAX_CACHED_FONTS
    }
    var typefaceSuraName: Typeface? = null
    private val bitmapCache = ConcurrentHashMap<Int, Bitmap>()
    private val _fontCacheLock = Any()

    var fontReadyState = mutableStateMapOf<Int, Boolean>()
        private set

    companion object {
        val EMPTY_SURAH = SurahModel()
        val EMPTY_CHAPTER = ChapterModel()
        val EMPTY_AYA = AyaModel()
        const val TOTAL_PAGES = 604
        private const val MAX_CACHED_FONTS = 30
        const val QURAN_LINES_PER_PAGE = 16
        private const val TAG = "QuranLib"
    }

    // ─── Font helpers ─────────────────────────────────────────────────────────
    /** The page's font, or null while it loads: [fontReadyState] then tells when it is there. */
    fun getTypefaceForPage(context: Context, page: Int): Typeface? {
        cachedTypeface(page)?.let { return it }
        viewModelScope.launch { loadTypefaceForPage(context, page) }
        return null
    }

    // The version is in the key: a font of the old one may still be loading when it changes.
    private fun fontKey(page: Int) = "$pagesVersion/${if (hasTextFont) "all" else fontFileNameForPage(page)}"

    private val riwaya: Riwaya? get() = Riwaya.of(pagesVersion)

    /** One font of real text for all the pages. Hafs has a font of drawings for each page. */
    internal val hasTextFont: Boolean get() = riwaya != null

    private var basmalas = emptyMap<Int, String>()

    /** The basmala as this Mushaf writes it above the surah, or null to use the picture. */
    internal fun basmalaOf(surahId: Int): String? = basmalas[surahId]

    private fun cachedTypeface(page: Int): Typeface? =
        synchronized(_fontCacheLock) { _typefaceCache[fontKey(page)] }

    internal suspend fun loadTypefaceForPage(context: Context, page: Int): Typeface {
        val typeface = cachedTypeface(page) ?: withContext(Dispatchers.IO) {
            val key = fontKey(page)
            val loaded = riwaya?.let { loadTypefaceFromRes(context, it.font) ?: Typeface.DEFAULT }
                ?: loadTypefaceFromStorage(context, fontFileNameForPage(page))
            // Two loads of one page must give one font, or it would be laid out twice.
            synchronized(_fontCacheLock) { _typefaceCache.getOrPut(key) { loaded } }
        }
        withContext(Dispatchers.Main.immediate) { fontReadyState[page] = true }
        return typeface
    }

    fun loadBitmap(context: Context, @DrawableRes resId: Int): Bitmap {
        val drawable = ContextCompat.getDrawable(context, resId)!!
        val bitmap = createBitmap(drawable.intrinsicWidth, drawable.intrinsicHeight)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    fun getBitmap(context: Context, @DrawableRes resId: Int): Bitmap =
        bitmapCache.computeIfAbsent(resId) { loadBitmap(context, it) }

    fun preloadFontsAround(context: Context, currentPage: Int, range: Int = 5) {
        viewModelScope.launch {
            for (index in pagesAround(currentPage - 1, range)) loadTypefaceForPage(context, index + 1)
        }
    }

    fun loadTypefaceFromStorage(context: Context, fontFileName: String): Typeface {
        val fontsDir = QuranDownloadManager.fontsDir(context, pagesVersion)
        // 1. Flat location — fonts extracted directly into fontsDir
        val flatFile = java.io.File(fontsDir, fontFileName)
        if (flatFile.exists()) return Typeface.createFromFile(flatFile)
        // 2. One level deep — zip may have contained a single top-level subdirectory
        //    e.g. fontsDir/fontsPrint1441Normal/p1.ttf
        fontsDir.listFiles()?.firstOrNull { it.isDirectory }?.let { sub ->
            val nestedFile = java.io.File(sub, fontFileName)
            if (nestedFile.exists()) return Typeface.createFromFile(nestedFile)
        }
        // QuranDataGuard guarantees fonts are downloaded before we reach here,
        // so if we get this far the zip structure is unexpected — return default.
        return Typeface.DEFAULT
    }

    fun loadTypefaceFromRes(context: Context, fontResId: Int): Typeface? =
        ResourcesCompat.getFont(context, fontResId)

    private fun fontFileNameForPage(page: Int): String = "p$page.ttf"

    // ─── Data loading ─────────────────────────────────────────────────────────
    private var loadJob: Job? = null

    fun getData(context: Context, versionNumber: Int) {
        // The screen may ask again before the first load ends.
        if (loadJob?.isActive == true && versionNumber == pagesVersion) return
        loadJob?.cancel()
        pagesVersion = versionNumber
        isShowLoader = true
        isShowError = false
        isDataLoaded = false
        quranPageModels.clear()
        synchronized(_fontCacheLock) { _typefaceCache.clear() }
        fontReadyState.clear()
        loadJob = viewModelScope.launch {
            try {
                val newPages = withContext(Dispatchers.IO) {
                    val data = async { quranRepository.getQuranData(context, versionNumber) }
                    val pages = async { quranRepository.getPages(versionNumber) }
                    val words = async { quranRepository.getWords(versionNumber) }
                    // Here rather than in the first page's frame.
                    typefaceSuraName = loadTypefaceFromRes(
                        context, Riwaya.of(versionNumber)?.font ?: R.font.surah_name_v4
                    )
                    getBitmap(context, R.drawable.surah_title)
                    getBitmap(context, R.drawable.basmala)
                    basmalas = data.await().suras.orEmpty().mapNotNull { surah ->
                        surah.basmala?.let { surah.id.orEmpty().toInt() to it }
                    }.toMap()
                    buildQuranPages(data.await(), pages.await(), words.await())
                }
                quranPageModels.addAll(newPages)
                isDataLoaded = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "The Mushaf was not loaded", e)
                isShowError = true
            }
            isShowLoader = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        synchronized(_fontCacheLock) { _typefaceCache.clear() }
    }

}