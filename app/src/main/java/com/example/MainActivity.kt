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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.DocVaultViewModel
import com.example.ui.components.GlassTabItem
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassTabBar
import com.example.ui.components.PasswordUnlockDialog
import com.example.ui.icons.IosIcons
import com.example.ui.reader.ReaderHostScreen
import com.example.ui.screens.FormatsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DocVaultTheme

enum class HomeTab(
    val id: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    LIBRARY("library", R.string.nav_library, IosIcons.FolderFill, IosIcons.Folder),
    FORMATS("formats", R.string.nav_formats, IosIcons.DocTextFill, IosIcons.DocText),
    SETTINGS("settings", R.string.nav_settings, IosIcons.GearFill, IosIcons.Gear),
}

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
    val lockedCount by viewModel.lockedCount.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val readerState by viewModel.readerState.collectAsStateWithLifecycle()
    val passwordPrompt by viewModel.passwordPrompt.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(HomeTab.LIBRARY) }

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

    val tabItems = listOf(
        GlassTabItem(
            id = HomeTab.LIBRARY.id,
            label = stringResource(HomeTab.LIBRARY.labelRes),
            icon = HomeTab.LIBRARY.unselectedIcon,
            selectedIcon = HomeTab.LIBRARY.selectedIcon,
        ),
        GlassTabItem(
            id = HomeTab.FORMATS.id,
            label = stringResource(HomeTab.FORMATS.labelRes),
            icon = HomeTab.FORMATS.unselectedIcon,
            selectedIcon = HomeTab.FORMATS.selectedIcon,
        ),
        GlassTabItem(
            id = HomeTab.SETTINGS.id,
            label = stringResource(HomeTab.SETTINGS.labelRes),
            icon = HomeTab.SETTINGS.unselectedIcon,
            selectedIcon = HomeTab.SETTINGS.selectedIcon,
        ),
    )

    LiquidGlassBackdrop {
        AnimatedContent(
            targetState = isReaderVisible,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "root_reader_transition",
        ) { showReader ->
            if (showReader) {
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
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars),
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = Color.Transparent,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                            ) {
                                HomeTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag("rail_${tab.id}"),
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            when (currentTab) {
                                HomeTab.LIBRARY -> LibraryScreen(
                                    recents = recents,
                                    totalCount = totalCount,
                                    lockedCount = lockedCount,
                                    searchQuery = searchQuery,
                                    selectedFilter = selectedFilter,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onFilterSelect = viewModel::setFilter,
                                    onPickDocument = { openDocLauncher.launch(ALL_DOCUMENT_MIMES) },
                                    onOpenRecent = viewModel::openRecent,
                                    onToggleStar = viewModel::toggleStar,
                                    onRemoveRecent = viewModel::removeRecent,
                                )
                                HomeTab.FORMATS -> FormatsScreen(
                                    onPickMimeTypes = { mimes -> openDocLauncher.launch(mimes) },
                                )
                                HomeTab.SETTINGS -> SettingsScreen(
                                    preferences = prefs,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onFontSizeChange = viewModel::setReaderFontSize,
                                    onPdfInvertChange = viewModel::setPdfNightInvert,
                                    onShowLineNumbersChange = viewModel::setShowLineNumbers,
                                    onWrapLinesChange = viewModel::setWrapLines,
                                    onClearCache = viewModel::clearTempCache,
                                    onClearHistory = viewModel::clearRecentHistory,
                                )
                            }

                            // Floating iOS 26 Liquid Glass Capsule Tab Bar + Detached "+" Action Button
                            if (!useRail) {
                                LiquidGlassTabBar(
                                    items = tabItems,
                                    selectedIndex = currentTab.ordinal,
                                    onSelect = { idx -> currentTab = HomeTab.entries[idx] },
                                    onAddClick = { openDocLauncher.launch(ALL_DOCUMENT_MIMES) },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .windowInsetsPadding(WindowInsets.navigationBars),
                                )
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = if (isReaderVisible) 18.dp else 94.dp),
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
