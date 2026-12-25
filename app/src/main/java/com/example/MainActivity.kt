package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.DocVaultViewModel
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassCircleButton
import com.example.ui.components.PasswordUnlockDialog
import com.example.ui.icons.IosIcons
import com.example.ui.reader.ReaderHostScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DocVaultTheme

private val ALL_DOCUMENT_MIMES = arrayOf("*/*")

class MainActivity : ComponentActivity() {
    private val viewModel: DocVaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            DocVaultTheme(themeMode = prefs.themeMode) {
                DocVaultRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                viewModel.openPickedUri(uri, takePersistable = false)
            }
        }
    }
}

@Composable
private fun DocVaultRoot(viewModel: DocVaultViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val recents by viewModel.filteredRecents.collectAsStateWithLifecycle()
    val totalCount by viewModel.totalRecentCount.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val readerState by viewModel.readerState.collectAsStateWithLifecycle()
    val passwordPrompt by viewModel.passwordPrompt.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.openPickedUri(uri, takePersistable = true)
            }
        },
    )

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val isReaderVisible = readerState.isLoading || readerState.document != null || readerState.errorMessage != null

    LiquidGlassBackdrop {
        AnimatedContent(
            targetState = when {
                isReaderVisible -> "reader"
                showSettings -> "settings"
                else -> "home"
            },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "root_screen_transition",
        ) { screen ->
            when (screen) {
                "reader" -> {
                    ReaderHostScreen(
                        state = readerState,
                        preferences = prefs,
                        onBack = { viewModel.closeReader() },
                        onPageChanged = { uri, page, total ->
                            viewModel.updatePageProgress(uri, page, total)
                        },
                        onOpenZipEntry = { archiveDoc, entry ->
                            viewModel.openZipEntry(archiveDoc, entry)
                        },
                        onTogglePdfInvert = { viewModel.setPdfNightInvert(!prefs.pdfNightInvert) },
                        onFontSizeChange = viewModel::setReaderFontSize,
                        onShowMessage = viewModel::showToast,
                    )
                }
                "settings" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        SettingsScreen(
                            preferences = prefs,
                            onBack = { showSettings = false },
                            onThemeModeChange = viewModel::setThemeMode,
                            onFontSizeChange = viewModel::setReaderFontSize,
                            onPdfInvertChange = viewModel::setPdfNightInvert,
                            onShowLineNumbersChange = viewModel::setShowLineNumbers,
                            onWrapLinesChange = viewModel::setWrapLines,
                            onClearCache = viewModel::clearTempCache,
                            onClearHistory = viewModel::clearRecentHistory,
                        )
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        LibraryScreen(
                            recents = recents,
                            totalCount = totalCount,
                            searchQuery = searchQuery,
                            selectedFilter = selectedFilter,
                            onSearchChange = viewModel::setSearchQuery,
                            onFilterSelect = viewModel::setFilter,
                            onOpenSettings = { showSettings = true },
                            onOpenRecent = viewModel::openRecent,
                            onToggleStar = viewModel::toggleStar,
                            onRemoveRecent = viewModel::removeRecent,
                        )

                        // Icon-only floating circular open-document button
                        LiquidGlassCircleButton(
                            icon = IosIcons.Plus,
                            contentDescription = stringResource(R.string.action_open_document),
                            onClick = { openDocLauncher.launch(ALL_DOCUMENT_MIMES) },
                            size = 58.dp,
                            iconSize = 24.dp,
                            accentFill = true,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(end = 20.dp, bottom = 20.dp)
                                .testTag("fab_open_document"),
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = if (isReaderVisible || showSettings) 18.dp else 90.dp),
        )

        passwordPrompt?.let { prompt ->
            PasswordUnlockDialog(
                state = prompt,
                onUnlock = viewModel::submitPassword,
                onDismiss = viewModel::dismissPasswordPrompt,
            )
        }
    }
}
