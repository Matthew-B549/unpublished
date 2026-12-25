package com.unpublished.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unpublished.app.ui.AppListScreen
import com.unpublished.app.ui.UnpublishedViewModel
import com.unpublished.app.ui.theme.UnpublishedTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UnpublishedTheme {
                val vm: UnpublishedViewModel = viewModel()
                val uiState by vm.uiState.collectAsState()
                val context = LocalContext.current

                val apkPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        vm.importPickedApk(uri)
                    }
                }

                AppListScreen(
                    uiState = uiState,
                    onRefresh = vm::refreshApps,
                    onFilterSelected = vm::setFilter,
                    onSearchChanged = vm::setSearchQuery,
                    onPickApkClick = {
                        apkPickerLauncher.launch(
                            arrayOf(
                                "application/vnd.android.package-archive",
                                "application/octet-stream"
                            )
                        )
                    },
                    onShareApp = vm::openShareSheet,
                    onShareSelf = vm::openSelfShare,
                    onTogglePin = vm::togglePinned,
                    onToggleHide = vm::toggleHidden,
                    onSaveInstructions = vm::saveCustomInstructions,
                    onClearSnackbar = vm::clearSnackbar,
                    onCloseShareSheet = vm::closeShareSheet,
                    onShareFile = { app -> vm.shareFileViaSystemSheet(context, app) },
                    onCopyInstructions = { app -> vm.copyInstructions(context, app) },
                    onShareInstructionsOnly = { app -> vm.shareInstructionsOnly(context, app) },
                    onStartWifiShare = vm::startWifiShare,
                    onStopWifiShare = vm::stopWifiShare,
                    instructionsPreviewProvider = vm::buildInstructionsFor
                )
            }
        }
    }
}
