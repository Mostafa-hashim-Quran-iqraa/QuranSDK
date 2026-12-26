package com.blacksmith.quranApp.presentation.main

import com.blacksmith.quranlib.presentation.quranScreen.QuranSuraFrame
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageBorderBox
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageBorder
import com.blacksmith.quranApp.data.model.frameColor
import com.blacksmith.quranApp.data.model.OWN_COLORS
import com.blacksmith.quranApp.data.model.ColorModel
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.Image
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.toColorInt
import androidx.lifecycle.Lifecycle
import com.blacksmith.quranApp.R
import com.blacksmith.quranApp.data.util.component.CustomTextField
import com.blacksmith.quranApp.presentation.base.theme.White
import com.blacksmith.quranlib.data.util.component.ComposableLifecycle
import com.blacksmith.quranlib.data.util.helper.toDP
import com.blacksmith.quranApp.presentation.base.theme.colorPrimary
import com.blacksmith.quranApp.presentation.base.theme.fontNeoSansArabicRegular400
import com.blacksmith.quranApp.presentation.base.theme.fontNeoSansArabicRegular600
import com.blacksmith.quranApp.presentation.base.theme.gray_200
import com.blacksmith.quranApp.presentation.base.theme.gray_400
import com.blacksmith.quranApp.presentation.base.theme.transparent
import com.blacksmith.quranApp.presentation.bookmarks.BookmarksActivity
import com.blacksmith.quranApp.presentation.quran.QuranActivity
import com.blacksmith.quranlib.data.util.QuranConstants
import com.blacksmith.quranlib.data.util.helper.toSP

@Composable
fun MainHomeScreen(
    viewModel: MainViewModel
) {
    val context = LocalContext.current

    ComposableLifecycle { source, event ->
        when (event) {
            Lifecycle.Event.ON_CREATE -> {
            }

            Lifecycle.Event.ON_START -> {
            }

            Lifecycle.Event.ON_RESUME -> {
            }

            Lifecycle.Event.ON_PAUSE -> {
            }

            Lifecycle.Event.ON_STOP -> {
                viewModel.onDispose()
            }

            Lifecycle.Event.ON_DESTROY -> {
            }

            else -> {}
        }
    }
    Content(context, viewModel)

}

@Composable
fun Content(context: Context = LocalContext.current, viewModel: MainViewModel) {
    Surface(
        color = White, modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.toDP),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            //page bg
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.toDP),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
            )
            {
                Text(
                    text = stringResource(R.string.page_background_color),
                    fontSize = 14.toSP,
                    color = colorPrimary,
                    fontFamily = fontNeoSansArabicRegular600
                )

                LazyRow(
                    modifier = Modifier.padding(top = 5.toDP),
                    horizontalArrangement = Arrangement.spacedBy(10.toDP),
                ) {
                    items(count = viewModel.bgColors.size) { pos ->
                        Box(
                            modifier = Modifier
                                .padding(0.toDP)
                                .size(40.toDP)
                                .clip(RoundedCornerShape(8.toDP))
                                .border(
                                    width = if (viewModel.bgColors[pos].selected) 2.toDP else 1.toDP,
                                    color = if (viewModel.bgColors[pos].selected) colorPrimary else gray_200,
                                    shape = RoundedCornerShape(8.toDP)
                                )
                                .clickable(
                                    onClick = {
                                        viewModel.selectOnlyBGColor(pos)
                                    }
                                )
                                .background(transparent)
                                .padding(4.toDP),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.toDP))
                                    .background(
                                        Color(viewModel.bgColors[pos].colorCode.toColorInt())
                                    )
                            )
                        }
                    }
                }

            }
            //font color
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.toDP),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
            )
            {
                Text(
                    text = stringResource(R.string.font_color),
                    fontSize = 14.toSP,
                    color = colorPrimary,
                    fontFamily = fontNeoSansArabicRegular600
                )

                LazyRow(
                    modifier = Modifier.padding(top = 5.toDP),
                    horizontalArrangement = Arrangement.spacedBy(10.toDP),
                ) {
                    items(count = viewModel.fontColors.size) { pos ->
                        Box(
                            modifier = Modifier
                                .padding(0.toDP)
                                .size(40.toDP)
                                .clip(RoundedCornerShape(8.toDP))
                                .border(
                                    width = if (viewModel.fontColors[pos].selected) 2.toDP else 1.toDP,
                                    color = if (viewModel.fontColors[pos].selected) colorPrimary else gray_200,
                                    shape = RoundedCornerShape(8.toDP)
                                )
                                .clickable(
                                    onClick = {
                                        viewModel.selectOnlyFontColor(pos)
                                    }
                                )
                                .background(transparent)
                                .padding(4.toDP),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.toDP))
                                    .background(
                                        Color(viewModel.fontColors[pos].colorCode.toColorInt())
                                    )
                            )
                        }
                    }
                }

            }

            //surah frame
            ChoiceTiles(
                title = stringResource(R.string.sura_frame),
                choices = QuranSuraFrame.entries,
                selected = viewModel.suraFrame,
                width = 180,
                height = 44,
                onSelect = { viewModel.suraFrame = it },
            ) { frame ->
                val image = frame.image
                if (image == null) {
                    NoFrame()
                } else {
                    Image(
                        painter = painterResource(image),
                        contentDescription = frame.name,
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.FillWidth,
                    )
                }
            }
            if (viewModel.suraFrame != QuranSuraFrame.NONE) {
                ColorRow(
                    title = stringResource(R.string.sura_header_color),
                    colors = viewModel.surahHeaderColors,
                    onSelect = viewModel::selectOnlySurahHeaderColor,
                )
            }

            //page border
            ChoiceTiles(
                title = stringResource(R.string.page_border),
                choices = QuranPageBorder.entries,
                selected = viewModel.pageBorder,
                width = 84,
                height = 124,
                onSelect = { viewModel.pageBorder = it },
            ) { border ->
                if (border == QuranPageBorder.NONE) {
                    NoFrame()
                } else {
                    QuranPageBorderBox(border, Modifier.fillMaxSize(), depth = 0.13f)
                }
            }
            if (viewModel.pageBorder != QuranPageBorder.NONE) {
                ColorRow(
                    title = stringResource(R.string.page_border_color),
                    colors = viewModel.pageBorderColors,
                    onSelect = viewModel::selectOnlyPageBorderColor,
                )
            }

            //sura title color
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.toDP),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
            )
            {
                Text(
                    text = stringResource(R.string.sura_title_color),
                    fontSize = 14.toSP,
                    color = colorPrimary,
                    fontFamily = fontNeoSansArabicRegular600
                )

                LazyRow(
                    modifier = Modifier.padding(top = 5.toDP),
                    horizontalArrangement = Arrangement.spacedBy(10.toDP),
                ) {
                    items(count = viewModel.surahTitleColors.size) { pos ->
                        Box(
                            modifier = Modifier
                                .padding(0.toDP)
                                .size(40.toDP)
                                .clip(RoundedCornerShape(8.toDP))
                                .border(
                                    width = if (viewModel.surahTitleColors[pos].selected) 2.toDP else 1.toDP,
                                    color = if (viewModel.surahTitleColors[pos].selected) colorPrimary else gray_200,
                                    shape = RoundedCornerShape(8.toDP)
                                )
                                .clickable(
                                    onClick = {
                                        viewModel.selectOnlySurahTitleColor(pos)
                                    }
                                )
                                .background(transparent)
                                .padding(4.toDP),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.toDP))
                                    .background(
                                        Color(viewModel.surahTitleColors[pos].colorCode.toColorInt())
                                    )
                            )
                        }
                    }
                }

            }

            //aya number color
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.toDP),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
            )
            {
                Text(
                    text = stringResource(R.string.aya_number_color),
                    fontSize = 14.toSP,
                    color = colorPrimary,
                    fontFamily = fontNeoSansArabicRegular600
                )

                LazyRow(
                    modifier = Modifier.padding(top = 5.toDP),
                    horizontalArrangement = Arrangement.spacedBy(10.toDP),
                ) {
                    items(count = viewModel.ayaNumberColors.size) { pos ->
                        Box(
                            modifier = Modifier
                                .padding(0.toDP)
                                .size(40.toDP)
                                .clip(RoundedCornerShape(8.toDP))
                                .border(
                                    width = if (viewModel.ayaNumberColors[pos].selected) 2.toDP else 1.toDP,
                                    color = if (viewModel.ayaNumberColors[pos].selected) colorPrimary else gray_200,
                                    shape = RoundedCornerShape(8.toDP)
                                )
                                .clickable(
                                    onClick = {
                                        viewModel.selectOnlyAyaNumberColor(pos)
                                    }
                                )
                                .background(transparent)
                                .padding(4.toDP),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.toDP))
                                    .background(
                                        Color(viewModel.ayaNumberColors[pos].colorCode.toColorInt())
                                    )
                            )
                        }
                    }
                }

            }

            //highlight color
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.toDP),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
            )
            {
                Text(
                    text = stringResource(R.string.highlight_color),
                    fontSize = 14.toSP,
                    color = colorPrimary,
                    fontFamily = fontNeoSansArabicRegular600
                )

                LazyRow(
                    modifier = Modifier.padding(top = 5.toDP),
                    horizontalArrangement = Arrangement.spacedBy(10.toDP),
                ) {
                    items(count = viewModel.highlightColors.size) { pos ->
                        Box(
                            modifier = Modifier
                                .padding(0.toDP)
                                .size(40.toDP)
                                .clip(RoundedCornerShape(8.toDP))
                                .border(
                                    width = if (viewModel.highlightColors[pos].selected) 2.toDP else 1.toDP,
                                    color = if (viewModel.highlightColors[pos].selected) colorPrimary else gray_200,
                                    shape = RoundedCornerShape(8.toDP)
                                )
                                .clickable(
                                    onClick = {
                                        viewModel.selectOnlyHighlightColor(pos)
                                    }
                                )
                                .background(transparent)
                                .padding(4.toDP),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.toDP))
                                    .background(
                                        Color(viewModel.highlightColors[pos].colorCode.toColorInt())
                                    )
                            )
                        }
                    }
                }

            }

            // ── Bookmark highlight color ──────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.toDP),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.bookmark_highlight_color),
                    fontSize = 14.toSP,
                    color = colorPrimary,
                    fontFamily = fontNeoSansArabicRegular600,
                )
                LazyRow(
                    modifier = Modifier.padding(top = 5.toDP),
                    horizontalArrangement = Arrangement.spacedBy(10.toDP),
                ) {
                    items(count = viewModel.bookmarkHighlightColors.size) { pos ->
                        Box(
                            modifier = Modifier
                                .size(40.toDP)
                                .clip(RoundedCornerShape(8.toDP))
                                .border(
                                    width = if (viewModel.bookmarkHighlightColors[pos].selected) 2.toDP else 1.toDP,
                                    color = if (viewModel.bookmarkHighlightColors[pos].selected) colorPrimary else gray_200,
                                    shape = RoundedCornerShape(8.toDP),
                                )
                                .clickable { viewModel.selectOnlyBookmarkHighlightColor(pos) }
                                .background(transparent)
                                .padding(4.toDP),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.toDP))
                                    .background(
                                        Color(viewModel.bookmarkHighlightColors[pos].colorCode.toColorInt())
                                    ),
                            )
                        }
                    }
                }
            }

            // ── Error highlight color ─────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.toDP),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.error_highlight_color),
                    fontSize = 14.toSP,
                    color = colorPrimary,
                    fontFamily = fontNeoSansArabicRegular600,
                )
                LazyRow(
                    modifier = Modifier.padding(top = 5.toDP),
                    horizontalArrangement = Arrangement.spacedBy(10.toDP),
                ) {
                    items(count = viewModel.errorHighlightColors.size) { pos ->
                        Box(
                            modifier = Modifier
                                .size(40.toDP)
                                .clip(RoundedCornerShape(8.toDP))
                                .border(
                                    width = if (viewModel.errorHighlightColors[pos].selected) 2.toDP else 1.toDP,
                                    color = if (viewModel.errorHighlightColors[pos].selected) colorPrimary else gray_200,
                                    shape = RoundedCornerShape(8.toDP),
                                )
                                .clickable { viewModel.selectOnlyErrorHighlightColor(pos) }
                                .background(transparent)
                                .padding(4.toDP),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.toDP))
                                    .background(
                                        Color(viewModel.errorHighlightColors[pos].colorCode.toColorInt())
                                    ),
                            )
                        }
                    }
                }
            }

            //select aya or word
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.toDP),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
            )
            {
                Text(
                    text = stringResource(R.string.highlight_word_or_aya),
                    fontSize = 14.toSP,
                    color = colorPrimary,
                    fontFamily = fontNeoSansArabicRegular600
                )

                Row(
                    modifier = Modifier.padding(top = 5.toDP),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .padding(0.toDP)
                            .weight(1f)
                            .clip(RoundedCornerShape(8.toDP))
                            .border(
                                width = 1.toDP,
                                color = if (viewModel.highlightType == QuranConstants.HIGHLIGHT_TYPE_AYA) colorPrimary else gray_200,
                                shape = RoundedCornerShape(8.toDP)
                            )
                            .clickable(
                                onClick = {
                                    viewModel.highlightType = QuranConstants.HIGHLIGHT_TYPE_AYA
                                }
                            )
                            .background(if (viewModel.highlightType == QuranConstants.HIGHLIGHT_TYPE_AYA) colorPrimary else White)
                            .padding(4.toDP),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.highlight_aya),
                            fontSize = 14.toSP,
                            color = if (viewModel.highlightType == QuranConstants.HIGHLIGHT_TYPE_AYA) White else colorPrimary,
                            fontFamily = fontNeoSansArabicRegular600
                        )
                    }

                    Box(
                        modifier = Modifier
                            .padding(start = 10.toDP)
                            .weight(1f)
                            .clip(RoundedCornerShape(8.toDP))
                            .border(
                                width = 1.toDP,
                                color = if (viewModel.highlightType == QuranConstants.HIGHLIGHT_TYPE_WORD) colorPrimary else gray_200,
                                shape = RoundedCornerShape(8.toDP)
                            )
                            .clickable(
                                onClick = {
                                    viewModel.highlightType = QuranConstants.HIGHLIGHT_TYPE_WORD
                                }
                            )
                            .background(if (viewModel.highlightType == QuranConstants.HIGHLIGHT_TYPE_WORD) colorPrimary else White)
                            .padding(4.toDP),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.highlight_word),
                            fontSize = 14.toSP,
                            color = if (viewModel.highlightType == QuranConstants.HIGHLIGHT_TYPE_WORD) White else colorPrimary,
                            fontFamily = fontNeoSansArabicRegular600
                        )
                    }
                }

            }

            //juz and sura name clickable
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.toDP),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
            )
            {
                Text(
                    text = stringResource(R.string.click_on_juz_and_sura_names),
                    fontSize = 14.toSP,
                    color = colorPrimary,
                    fontFamily = fontNeoSansArabicRegular600
                )

                Row(
                    modifier = Modifier.padding(top = 5.toDP),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .padding(0.toDP)
                            .weight(1f)
                            .clip(RoundedCornerShape(8.toDP))
                            .border(
                                width = 1.toDP,
                                color = if (viewModel.isEnableJuzClick) colorPrimary else gray_200,
                                shape = RoundedCornerShape(8.toDP)
                            )
                            .clickable(
                                onClick = {
                                    viewModel.isEnableJuzClick = !viewModel.isEnableJuzClick
                                }
                            )
                            .background(if (viewModel.isEnableJuzClick) colorPrimary else White)
                            .padding(4.toDP),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.juz_clickable),
                            fontSize = 14.toSP,
                            color = if (viewModel.isEnableJuzClick) White else colorPrimary,
                            fontFamily = fontNeoSansArabicRegular600
                        )
                    }

                    Box(
                        modifier = Modifier
                            .padding(start = 10.toDP)
                            .weight(1f)
                            .clip(RoundedCornerShape(8.toDP))
                            .border(
                                width = 1.toDP,
                                color = if (viewModel.isEnableSuraClick) colorPrimary else gray_200,
                                shape = RoundedCornerShape(8.toDP)
                            )
                            .clickable(
                                onClick = {
                                    viewModel.isEnableSuraClick = !viewModel.isEnableSuraClick
                                }
                            )
                            .background(if (viewModel.isEnableSuraClick) colorPrimary else White)
                            .padding(4.toDP),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.sura_clickable),
                            fontSize = 14.toSP,
                            color = if (viewModel.isEnableSuraClick) White else colorPrimary,
                            fontFamily = fontNeoSansArabicRegular600
                        )
                    }
                }

            }
            //bold font
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.toDP),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
            )
            {
                Text(
                    text = stringResource(R.string.font_weight),
                    fontSize = 14.toSP,
                    color = colorPrimary,
                    fontFamily = fontNeoSansArabicRegular600
                )

                Row(
                    modifier = Modifier.padding(top = 5.toDP),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .padding(0.toDP)
                            .weight(1f)
                            .clip(RoundedCornerShape(8.toDP))
                            .border(
                                width = 1.toDP,
                                color = if (viewModel.isBoldFont) colorPrimary else gray_200,
                                shape = RoundedCornerShape(8.toDP)
                            )
                            .clickable(
                                onClick = {
                                    viewModel.isBoldFont = true
                                }
                            )
                            .background(if (viewModel.isBoldFont) colorPrimary else White)
                            .padding(4.toDP),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.bold),
                            fontSize = 14.toSP,
                            color = if (viewModel.isBoldFont) White else colorPrimary,
                            fontFamily = fontNeoSansArabicRegular600
                        )
                    }

                    Box(
                        modifier = Modifier
                            .padding(start = 10.toDP)
                            .weight(1f)
                            .clip(RoundedCornerShape(8.toDP))
                            .border(
                                width = 1.toDP,
                                color = if (!viewModel.isBoldFont) colorPrimary else gray_200,
                                shape = RoundedCornerShape(8.toDP)
                            )
                            .clickable(
                                onClick = {
                                    viewModel.isBoldFont = false
                                }
                            )
                            .background(if (!viewModel.isBoldFont) colorPrimary else White)
                            .padding(4.toDP),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.regular),
                            fontSize = 14.toSP,
                            color = if (!viewModel.isBoldFont) White else colorPrimary,
                            fontFamily = fontNeoSansArabicRegular600
                        )
                    }
                }
            }

            ChoiceRow(
                title = stringResource(R.string.font_size),
                choices = listOf(1f, 1.25f, 1.5f, 2f).map { it to "$it×" },
                selected = viewModel.fontScale,
                onSelect = { viewModel.fontScale = it },
            )
            ChoiceRow(
                title = stringResource(R.string.show_header),
                choices = listOf(
                    true to stringResource(R.string.yes),
                    false to stringResource(R.string.no),
                ),
                selected = viewModel.showHeader,
                onSelect = { viewModel.showHeader = it },
            )
            ChoiceRow(
                title = stringResource(R.string.quarter_toast),
                choices = listOf(
                    true to stringResource(R.string.yes),
                    false to stringResource(R.string.no),
                ),
                selected = viewModel.showQuarterToast,
                onSelect = { viewModel.showQuarterToast = it },
            )

            //mushaf type
            ChoiceRow(
                title = stringResource(R.string.quran_pages_version),
                choices = listOf(
                    QuranConstants.VERSION_KING_FAHD_1441 to stringResource(R.string.mushaf_hafs),
                    QuranConstants.VERSION_KING_FAHD_1441_COLORED to stringResource(R.string.mushaf_hafs_colored),
                    QuranConstants.VERSION_WARSH to stringResource(R.string.mushaf_warsh),
                    QuranConstants.VERSION_QALUN to stringResource(R.string.mushaf_qalun),
                    QuranConstants.VERSION_SHUBAH to stringResource(R.string.mushaf_shubah),
                    QuranConstants.VERSION_DURI to stringResource(R.string.mushaf_duri),
                    QuranConstants.VERSION_SUSI to stringResource(R.string.mushaf_susi),
                ),
                selected = viewModel.quranPagesVersion,
                perRow = 3,
                onSelect = { viewModel.quranPagesVersion = it },
            )

            //page to open
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.toDP),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
            )
            {
                Text(
                    text = stringResource(R.string.page_number),
                    fontSize = 14.toSP,
                    color = colorPrimary,
                    fontFamily = fontNeoSansArabicRegular600
                )

                CustomTextField(
                    modifier = Modifier.padding(top = 5.toDP),
                    hint = "",
                    hintColor = gray_200,
                    placeholder = "",
                    onValueChange = {
                        viewModel.pageToOpen = it.toIntOrNull() ?: 1
                    },
                    isNumber = true,
                    padding = 10,
                    roundCorner = 8,
                    errorMessage = "",
                    text = viewModel.pageToOpen.toString(),
                    textSize = 14,
                    errorTextSize = 1,
                    textColor = colorPrimary,
                    backgroundColor = White,
                    errorTextColor = colorPrimary,
                    errorBackgroundColor = White,
                    errorColorBorder = colorPrimary,
                    enabled = true,
                    hasError = false,
                    focusedIndicatorColor = transparent,
                    unFocusedIndicatorColor = transparent,
                    borderWidth = 1,
                    unFocusColorBorder = gray_200,
                    focusColorBorder = colorPrimary,
                    textFontFamily = fontNeoSansArabicRegular400
                )
            }

            Box(
                modifier = Modifier
                    .padding(top = 20.toDP)
                    .fillMaxWidth()
                    .height(50.toDP)
                    .clip(RoundedCornerShape(16.toDP))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = gray_400),
                        onClick = {
                            (context as MainActivity).startActivity(
                                Intent(
                                    context,
                                    QuranActivity::class.java
                                ).apply {
                                    putExtra("pageToOpen", viewModel.pageToOpen)
                                    putExtra("highlightType", viewModel.highlightType)
                                    putExtra("isEnableJuzClick", viewModel.isEnableJuzClick)
                                    putExtra("isEnableSuraClick", viewModel.isEnableSuraClick)
                                    putExtra("isBoldFont", viewModel.isBoldFont)
                                    putExtra("fontScale", viewModel.fontScale)
                                    putExtra("showHeader", viewModel.showHeader)
                                    putExtra("showQuarterToast", viewModel.showQuarterToast)
                                    putExtra("quranPagesVersion", viewModel.quranPagesVersion)
                                    putExtra("suraFrame", viewModel.suraFrame.name)
                                    putExtra("pageBorder", viewModel.pageBorder.name)
                                    putExtra(
                                        "selectedPageBorderColor",
                                        viewModel.pageBorderColors.first { it.selected }.colorCode
                                    )
                                    //page bg

                                    //bg color
                                    val selectedBGColor =
                                        viewModel.bgColors.firstOrNull { it.selected }
                                    putExtra(
                                        "selectedBGColor",
                                        selectedBGColor?.colorCode ?: "FDF8F2"
                                    )
                                    //font color
                                    val selectedFontColor =
                                        viewModel.fontColors.firstOrNull { it.selected }
                                    putExtra(
                                        "selectedFontColor",
                                        selectedFontColor?.colorCode ?: "000000"
                                    )
                                    //sura header
                                    val selectedSurahHeaderColor =
                                        viewModel.surahHeaderColors.firstOrNull { it.selected }
                                    putExtra(
                                        "selectedSurahHeaderColor",
                                        selectedSurahHeaderColor?.colorCode ?: "000000"
                                    )
                                    //sura title color
                                    val selectedSurahTitleColor =
                                        viewModel.surahTitleColors.firstOrNull { it.selected }
                                    putExtra(
                                        "selectedSurahTitleColor",
                                        selectedSurahTitleColor?.colorCode ?: "000000"
                                    )
                                    //aya number color
                                    val selectedAyaNumberColor =
                                        viewModel.ayaNumberColors.firstOrNull { it.selected }
                                    putExtra(
                                        "selectedAyahNumberColor",
                                        selectedAyaNumberColor?.colorCode ?: "000000"
                                    )
                                    //highlight color
                                    val selectedHighlightColor =
                                        viewModel.highlightColors.firstOrNull { it.selected }
                                    putExtra(
                                        "selectedHighlightColor",
                                        selectedHighlightColor?.colorCode ?: "DBEBF7"
                                    )
                                    //bookmark highlight color
                                    val selectedBookmarkColor =
                                        viewModel.bookmarkHighlightColors.firstOrNull { it.selected }
                                    putExtra(
                                        "selectedBookmarkHighlightColor",
                                        selectedBookmarkColor?.colorCode ?: "550073C9"
                                    )
                                    //error highlight color
                                    val selectedErrorColor =
                                        viewModel.errorHighlightColors.firstOrNull { it.selected }
                                    putExtra(
                                        "selectedErrorHighlightColor",
                                        selectedErrorColor?.colorCode ?: "#FFE53935"
                                    )
                                }
                            )
                        }
                    )
                    .background(colorPrimary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.open_quran_page),
                    fontSize = 14.toSP,
                    color = White,
                    fontFamily = fontNeoSansArabicRegular600
                )
            }

            // ── Open index button ─────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .padding(top = 12.toDP)
                    .fillMaxWidth()
                    .height(50.toDP)
                    .clip(RoundedCornerShape(16.toDP))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = gray_400),
                        onClick = {
                            val selectedBGColor =
                                viewModel.bgColors.firstOrNull { it.selected }
                            val selectedFontColor =
                                viewModel.fontColors.firstOrNull { it.selected }
                            val selectedSurahHeaderColor =
                                viewModel.surahHeaderColors.firstOrNull { it.selected }
                            val selectedSurahTitleColor =
                                viewModel.surahTitleColors.firstOrNull { it.selected }
                            val selectedAyaNumberColor =
                                viewModel.ayaNumberColors.firstOrNull { it.selected }
                            val selectedHighlightColor =
                                viewModel.highlightColors.firstOrNull { it.selected }
                            val selectedBookmarkColor =
                                viewModel.bookmarkHighlightColors.firstOrNull { it.selected }

                            (context as MainActivity).startActivity(
                                Intent(context, BookmarksActivity::class.java).apply {
                                    putExtra("highlightType", viewModel.highlightType)
                                    putExtra("isEnableJuzClick", viewModel.isEnableJuzClick)
                                    putExtra("isEnableSuraClick", viewModel.isEnableSuraClick)
                                    putExtra("isBoldFont", viewModel.isBoldFont)
                                    putExtra("quranPagesVersion", viewModel.quranPagesVersion)
                                    putExtra("suraFrame", viewModel.suraFrame.name)
                                    putExtra("pageBorder", viewModel.pageBorder.name)
                                    putExtra(
                                        "selectedPageBorderColor",
                                        viewModel.pageBorderColors.first { it.selected }.colorCode
                                    )
                                    putExtra(
                                        "selectedBGColor",
                                        selectedBGColor?.colorCode ?: "FDF8F2"
                                    )
                                    putExtra(
                                        "selectedFontColor",
                                        selectedFontColor?.colorCode ?: "000000"
                                    )
                                    putExtra(
                                        "selectedSurahHeaderColor",
                                        selectedSurahHeaderColor?.colorCode ?: "000000"
                                    )
                                    putExtra(
                                        "selectedSurahTitleColor",
                                        selectedSurahTitleColor?.colorCode ?: "000000"
                                    )
                                    putExtra(
                                        "selectedAyahNumberColor",
                                        selectedAyaNumberColor?.colorCode ?: "000000"
                                    )
                                    putExtra(
                                        "selectedHighlightColor",
                                        selectedHighlightColor?.colorCode ?: "DBEBF7"
                                    )
                                    putExtra(
                                        "selectedBookmarkHighlightColor",
                                        selectedBookmarkColor?.colorCode ?: "550073C9"
                                    )
                                    val selectedErrorColor =
                                        viewModel.errorHighlightColors.firstOrNull { it.selected }
                                    putExtra(
                                        "selectedErrorHighlightColor",
                                        selectedErrorColor?.colorCode ?: "#FFE53935"
                                    )
                                }
                            )
                        }
                    )
                    .border(2.toDP, colorPrimary, RoundedCornerShape(16.toDP))
                    .background(White),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.open_quran_index),
                    fontSize = 14.toSP,
                    color = colorPrimary,
                    fontFamily = fontNeoSansArabicRegular600,
                )
            }
        }
    }
}

/** The title of a setting, above its [content]. */
@Composable
private fun Setting(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.toDP),
    ) {
        Text(
            text = title,
            fontSize = 14.toSP,
            color = colorPrimary,
            fontFamily = fontNeoSansArabicRegular600
        )
        content()
    }
}

/** Colours to choose from; [OWN_COLORS] is shown as a rainbow. */
@Composable
private fun ColorRow(title: String, colors: List<ColorModel>, onSelect: (Int) -> Unit) = Setting(title) {
    LazyRow(
        modifier = Modifier.padding(top = 5.toDP),
        horizontalArrangement = Arrangement.spacedBy(10.toDP),
    ) {
        items(count = colors.size) { pos ->
            val color = colors[pos]
            val shape = RoundedCornerShape(8.toDP)
            val fill = if (color.colorCode == OWN_COLORS) {
                Brush.sweepGradient(OWN_COLORS_SWATCH)
            } else {
                SolidColor(frameColor(color.colorCode))
            }
            Box(
                modifier = Modifier
                    .size(40.toDP)
                    .clip(shape)
                    .border(
                        width = if (color.selected) 2.toDP else 1.toDP,
                        color = if (color.selected) colorPrimary else gray_200,
                        shape = shape,
                    )
                    .clickable { onSelect(pos) }
                    .padding(4.toDP)
                    .clip(shape)
                    .background(fill),
                contentAlignment = Alignment.Center,
            ) {
                if (color.colorCode == OWN_COLORS) {
                    Text(
                        text = stringResource(R.string.own_colors),
                        fontSize = 10.toSP,
                        color = Color.Black,
                        fontFamily = fontNeoSansArabicRegular600,
                    )
                }
            }
        }
    }
}

private val OWN_COLORS_SWATCH = listOf(
    Color(0xFFF4B6B6), Color(0xFFF7E3A1), Color(0xFFB9E3B4), Color(0xFFB3D9F2), Color(0xFFF4B6B6)
)

/** Pictures to choose from, each in a tile of [width] x [height]. */
@Composable
private fun <T> ChoiceTiles(
    title: String,
    choices: List<T>,
    selected: T,
    width: Int,
    height: Int,
    onSelect: (T) -> Unit,
    picture: @Composable (T) -> Unit,
) = Setting(title) {
    LazyRow(
        modifier = Modifier.padding(top = 5.toDP),
        horizontalArrangement = Arrangement.spacedBy(10.toDP),
    ) {
        items(choices) { choice ->
            val shape = RoundedCornerShape(8.toDP)
            Box(
                modifier = Modifier
                    .size(width.toDP, height.toDP)
                    .clip(shape)
                    .border(
                        width = if (choice == selected) 2.toDP else 1.toDP,
                        color = if (choice == selected) colorPrimary else gray_200,
                        shape = shape,
                    )
                    .clickable { onSelect(choice) }
                    .padding(6.toDP),
                contentAlignment = Alignment.Center,
            ) { picture(choice) }
        }
    }
}

@Composable
private fun NoFrame() = Text(
    text = stringResource(R.string.no_frame),
    fontSize = 14.toSP,
    color = colorPrimary,
    fontFamily = fontNeoSansArabicRegular600,
)

/** A setting with a few choices, side by side. */
@Composable
private fun <T> ChoiceRow(
    title: String,
    choices: List<Pair<T, String>>,
    selected: T,
    perRow: Int = 4,
    onSelect: (T) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.toDP),
    ) {
        Text(
            text = title,
            fontSize = 14.toSP,
            color = colorPrimary,
            fontFamily = fontNeoSansArabicRegular600
        )
        choices.chunked(perRow).forEach { row ->
            Row(
                modifier = Modifier.padding(top = 5.toDP),
                horizontalArrangement = Arrangement.spacedBy(10.toDP),
            ) {
                row.forEach { (value, label) ->
                    val isSelected = value == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.toDP))
                            .border(
                                width = 1.toDP,
                                color = if (isSelected) colorPrimary else gray_200,
                                shape = RoundedCornerShape(8.toDP)
                            )
                            .clickable { onSelect(value) }
                            .background(if (isSelected) colorPrimary else White)
                            .padding(4.toDP),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 14.toSP,
                            color = if (isSelected) White else colorPrimary,
                            fontFamily = fontNeoSansArabicRegular600
                        )
                    }
                }
                // The last row keeps the width of the others.
                if (choices.size > perRow) repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
