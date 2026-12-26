package com.blacksmith.quranApp.presentation.quran

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.blacksmith.quranApp.R
import com.blacksmith.quranApp.presentation.base.theme.colorPrimary
import com.blacksmith.quranlib.data.util.helper.toDP
import com.blacksmith.quranlib.data.util.helper.toSP
import kotlin.math.roundToInt

/** Font size and the line above the page, without leaving the Mushaf. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranDisplayBottomSheet(viewModel: QuranViewModel, fontColor: Color, bgColor: Color) {
    ModalBottomSheet(
        onDismissRequest = { viewModel.isDisplayVisible = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = bgColor,
        // The page stays clear, to see its text change.
        scrimColor = Color.Transparent,
        dragHandle = {},
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.toDP)
        ) {
            Text(
                text = "${stringResource(R.string.font_size)}: ${viewModel.fontScale}×",
                color = fontColor,
                fontSize = 16.toSP,
            )
            Slider(
                value = viewModel.fontScale,
                // The steps are quarters.
                onValueChange = { viewModel.fontScale = (it * 4).roundToInt() / 4f },
                valueRange = 1f..2f,
                steps = 3,
                colors = SliderDefaults.colors(
                    thumbColor = colorPrimary,
                    activeTrackColor = colorPrimary,
                    inactiveTrackColor = fontColor.copy(alpha = 0.2f),
                ),
            )
            SwitchRow(stringResource(R.string.show_header), viewModel.showHeader, fontColor) {
                viewModel.showHeader = it
            }
            SwitchRow(stringResource(R.string.quarter_toast), viewModel.showQuarterToast, fontColor) {
                viewModel.showQuarterToast = it
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, isOn: Boolean, color: Color, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = title, modifier = Modifier.weight(1f), color = color, fontSize = 16.toSP)
        Switch(
            checked = isOn,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = colorPrimary),
        )
    }
}
