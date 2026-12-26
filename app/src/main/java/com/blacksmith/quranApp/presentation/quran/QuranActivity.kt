package com.blacksmith.quranApp.presentation.quran

import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import com.blacksmith.quranApp.presentation.base.BaseActivity
import com.blacksmith.quranApp.data.model.OWN_COLORS
import com.blacksmith.quranlib.data.util.QuranConstants
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageBorder
import com.blacksmith.quranlib.presentation.quranScreen.QuranSuraFrame

class QuranActivity :
    BaseActivity(isWhiteActionBar = true, isFullScreen = false, noLimitScreen = false) {
    private val viewModel: QuranViewModel by viewModels()

    @Composable
    override fun DoCreate() {
        viewModel.pageToOpen = intent.getIntExtra("pageToOpen", 0)
        viewModel.highlightType = intent.getIntExtra("highlightType", QuranConstants.HIGHLIGHT_TYPE_AYA)
        viewModel.isEnableJuzClick = intent.getBooleanExtra("isEnableJuzClick", false)
        viewModel.isEnableSuraClick = intent.getBooleanExtra("isEnableSuraClick", false)
        viewModel.isBoldFont = intent.getBooleanExtra("isBoldFont", true)
        viewModel.startDisplay(
            fontScale = intent.getFloatExtra("fontScale", 1f),
            showHeader = intent.getBooleanExtra("showHeader", true),
            showQuarterToast = intent.getBooleanExtra("showQuarterToast", true),
        )
        viewModel.quranPagesVersion = intent.getIntExtra("quranPagesVersion", QuranConstants.VERSION_KING_FAHD_1441)
        //bg color
        viewModel.bgColor = intent.getStringExtra("selectedBGColor")?: "#FDF8F2"
        //font color
        viewModel.fontColor = intent.getStringExtra("selectedFontColor")?: "#000000"
        //sura header
        viewModel.surahHeaderColor = intent.getStringExtra("selectedSurahHeaderColor")?: "#000000"
        viewModel.suraFrame = intent.getStringExtra("suraFrame")
            ?.let(QuranSuraFrame::valueOf) ?: QuranSuraFrame.CLASSIC
        viewModel.pageBorder = intent.getStringExtra("pageBorder")
            ?.let(QuranPageBorder::valueOf) ?: QuranPageBorder.NONE
        viewModel.pageBorderColor = intent.getStringExtra("selectedPageBorderColor") ?: OWN_COLORS
        //sura title color
        viewModel.surahTitleColor = intent.getStringExtra("selectedSurahTitleColor")?: "#000000"
        //highlight color
        viewModel.highlightColor = intent.getStringExtra("selectedHighlightColor")?: "#DBEBF7"
        //bookmark highlight color
        viewModel.bookmarkHighlightColor = intent.getStringExtra("selectedBookmarkHighlightColor")?: "#550073C9"
        //error highlight color
        viewModel.errorHighlightColor = intent.getStringExtra("selectedErrorHighlightColor")?: "#FFE53935"
        //ayah number color
        viewModel.ayahNumberColor = intent.getStringExtra("selectedAyahNumberColor")?: "#000000"
        // Navigate to a specific aya (from bookmarks or search)
        val ayaIntent = intent.getIntExtra("ayaNumberInSuraToHighlight", -1)
        if (ayaIntent != -1) viewModel.ayaNumberInSuraToHighlight = ayaIntent
        val surahIntent = intent.getIntExtra("surahIdToHighlight", -1)
        if (surahIntent != -1) viewModel.surahIdToHighlight = surahIntent

        Scaffold(
            modifier = Modifier
                .systemBarsPadding()
                .navigationBarsPadding()
                .fillMaxSize(),
        ) {
            it
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = Color(viewModel.bgColor.toColorInt()))
                //remove padding if we hide bottomBar or appbar,
                // to remove its background in all screens that not contains bottomBar
            ) {
                QuranScreen(
                    viewModel = viewModel
                )
            }
        }
    }
}

