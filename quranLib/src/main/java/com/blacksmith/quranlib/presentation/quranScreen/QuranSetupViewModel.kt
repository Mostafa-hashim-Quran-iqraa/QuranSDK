package com.blacksmith.quranlib.presentation.quranScreen

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blacksmith.quranlib.R
import com.blacksmith.quranlib.data.useCase.QuranSetupState
import com.blacksmith.quranlib.data.useCase.SharedSetups
import com.blacksmith.quranlib.data.util.QuranDownloadManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

@HiltViewModel
class QuranSetupViewModel @Inject constructor() : ViewModel() {

    var state by mutableStateOf<QuranSetupState>(QuranSetupState.Idle)
        private set

    /** Follows the setup. The setup itself goes on when the screen is left. */
    private var following: Job? = null

    /**
     * Checks whether required files are present and downloads them if not.
     *
     * @param versionNumber  Print version (see [QuranConstants])
     * @param needsFonts     false when only DB + JSON are needed (e.g., search / index screens)
     */
    fun checkAndSetup(context: Context, versionNumber: Int, needsFonts: Boolean = true) {
        following?.cancel()
        val alreadyReady = if (needsFonts)
            QuranDownloadManager.isAllReady(context, versionNumber)
        else
            QuranDownloadManager.isDataReady(context, versionNumber)
        if (alreadyReady) {
            state = QuranSetupState.Done
            return
        }

        // The setup outlives the screen: it must not hold its context. The texts are read here,
        // in the language of the screen.
        val app = context.applicationContext
        val dataLabel = context.getString(R.string.downloading_quran_data)
        val fontsLabel = context.getString(R.string.downloading_quran_fonts)
        val setup = setups.start(
            key = versionNumber to needsFonts,
            errorMessage = context.getString(R.string.error_while_downloading_files),
        ) { publish ->
            // ── 1. Database ──────────────────────────────────────────────────
            runStep(dataLabel, publish, { QuranDownloadManager.isDbReady(app, versionNumber) }) { onProg, onExt ->
                QuranDownloadManager.setupDb(app, onProg, onExt, versionNumber)
            }
            // ── 2. Quran JSON ────────────────────────────────────────────────
            if (QuranDownloadManager.needsJson(versionNumber)) {
                runStep(dataLabel, publish, { QuranDownloadManager.isJsonReady(app) }) { onProg, onExt ->
                    QuranDownloadManager.setupJson(app, onProg, onExt)
                }
            }
            // ── 3. Fonts (only when rendering pages) ─────────────────────────
            if (needsFonts) {
                runStep(fontsLabel, publish, { QuranDownloadManager.isFontsReady(app, versionNumber) }) { onProg, onExt ->
                    QuranDownloadManager.setupFonts(app, versionNumber, onProg, onExt)
                }
            }
        }
        following = viewModelScope.launch { setup.collect { state = it } }
    }

    /** Resets state so [checkAndSetup] can be called again after an error. */
    fun retry(context: Context, versionNumber: Int, needsFonts: Boolean = true) {
        state = QuranSetupState.Idle
        checkAndSetup(context, versionNumber, needsFonts)
    }

    // ─────────────────────────────────────────────────────────────────────────

    private companion object {
        val setups = SharedSetups<Pair<Int, Boolean>>()

        /** Two setups may need the same file: the second finds it ready. */
        val steps = Mutex()

        suspend fun runStep(
            label: String,
            publish: (QuranSetupState) -> Unit,
            isReady: () -> Boolean,
            block: suspend (
                onProgress: suspend (Int) -> Unit,
                onExtracting: suspend () -> Unit,
            ) -> Unit,
        ) {
            if (isReady()) return
            publish(QuranSetupState.Downloading(label, 0))
            steps.withLock {
                if (isReady()) return
                block(
                    { pct -> publish(QuranSetupState.Downloading(label, pct)) },
                    { publish(QuranSetupState.Extracting) },
                )
            }
        }
    }
}
