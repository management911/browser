package com.example.ui.browser

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.BitShieldTheme
import com.example.ui.theme.FlameOrangeBright
import com.example.ui.theme.ObsidianBg

@Composable
fun BitShieldApp(
    browserViewModel: BrowserViewModel = viewModel()
) {
    val privacySettings by browserViewModel.privacySettings.collectAsStateWithLifecycle()
    val tabs by browserViewModel.tabs.collectAsStateWithLifecycle()
    val activeTab by browserViewModel.activeTab.collectAsStateWithLifecycle()
    val activeOverlay by browserViewModel.activeOverlay.collectAsStateWithLifecycle()
    val sessionBlockedTotal by browserViewModel.sessionBlockedTotal.collectAsStateWithLifecycle()
    val bookmarks by browserViewModel.bookmarks.collectAsStateWithLifecycle()
    val snapshots by browserViewModel.snapshots.collectAsStateWithLifecycle()
    val binaryState by browserViewModel.binaryState.collectAsStateWithLifecycle()
    val rsaState by browserViewModel.rsaState.collectAsStateWithLifecycle()
    val imageState by browserViewModel.imageState.collectAsStateWithLifecycle()
    val sourceState by browserViewModel.sourceState.collectAsStateWithLifecycle()
    val webmasterState by browserViewModel.webmasterState.collectAsStateWithLifecycle()
    val dohState by browserViewModel.dohState.collectAsStateWithLifecycle()
    val safeBrowsingStatus by browserViewModel.safeBrowsingStatus.collectAsStateWithLifecycle()
    val pooledWebViewCount by browserViewModel.pooledWebViewCount.collectAsStateWithLifecycle()
    val isElementPickerActive by browserViewModel.isElementPickerActive.collectAsStateWithLifecycle()
    val isBurning by browserViewModel.isBurning.collectAsStateWithLifecycle()
    val toastMessage by browserViewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            browserViewModel.dismissToast()
        }
    }

    val isCurrentBookmarked = remember(bookmarks, activeTab.url) {
        bookmarks.any { it.url == activeTab.url }
    }
    var hasOpenedWebTab by remember { mutableStateOf(!activeTab.isHome) }
    if (!activeTab.isHome && !hasOpenedWebTab) {
        hasOpenedWebTab = true
    }

    BitShieldTheme(darkTheme = privacySettings.darkModeEnabled) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BackHandler(
                enabled = activeOverlay == ActiveOverlay.NONE && !activeTab.isHome
            ) {
                when {
                    isElementPickerActive -> browserViewModel.cancelElementPicker()
                    imageState.isPickingOnPage -> browserViewModel.cancelOnPageImagePicker()
                    else -> browserViewModel.goBack()
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        BrowserTopBar(
                            tab = activeTab,
                            isBookmarked = isCurrentBookmarked,
                            webmasterModeEnabled = privacySettings.webmasterModeEnabled,
                            stealthModeEnabled = privacySettings.stealthModeEnabled,
                            isElementPickerActive = isElementPickerActive,
                            isImagePickerActive = imageState.isPickingOnPage,
                            onNavigate = browserViewModel::navigateInput,
                            onReloadOrStop = browserViewModel::reloadOrStop,
                            onOpenPrivacyDashboard = {
                                browserViewModel.setOverlay(ActiveOverlay.PRIVACY_DASHBOARD)
                            },
                            onOpenBinaryStudio = browserViewModel::openBinaryStudio,
                            onOpenWebmasterSuite = { browserViewModel.openWebmasterSuite() },
                            onCancelElementPicker = browserViewModel::cancelElementPicker,
                            onCancelImagePicker = browserViewModel::cancelOnPageImagePicker
                        )
                    },
                    bottomBar = {
                        BrowserBottomBar(
                            tab = activeTab,
                            tabCount = tabs.size,
                            isBookmarked = isCurrentBookmarked,
                            webmasterModeEnabled = privacySettings.webmasterModeEnabled,
                            onGoBack = browserViewModel::goBack,
                            onGoForward = browserViewModel::goForward,
                            onGoHome = browserViewModel::goHome,
                            onFireClick = { browserViewModel.setOverlay(ActiveOverlay.FIRE_CONFIRM) },
                            onOpenTabs = { browserViewModel.setOverlay(ActiveOverlay.TABS) },
                            onToggleBookmark = browserViewModel::toggleBookmarkCurrentPage,
                            onOpenBookmarksAndSnapshots = {
                                browserViewModel.setOverlay(ActiveOverlay.BOOKMARKS_AND_SNAPSHOTS)
                            },
                            onOpenSettings = {
                                browserViewModel.setOverlay(ActiveOverlay.SETTINGS)
                            },
                            onPickElementFromPage = browserViewModel::startElementPicker,
                            onOpenRsaInspector = { browserViewModel.openRsaInspector() },
                            onOpenImageReplacer = browserViewModel::openImageReplacer,
                            onOpenSourceViewer = browserViewModel::openSourceViewer,
                            onOpenWebmasterSuite = { browserViewModel.openWebmasterSuite() },
                            onToggleDesignMode = browserViewModel::toggleDesignModePrivilege,
                            onOpenDohSettings = browserViewModel::openDohSettings,
                            onOpenSystemWebViewOptions = browserViewModel::openSystemWebViewOptions,
                            onOpenAbout = browserViewModel::openAboutScreen
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (hasOpenedWebTab) {
                            PrivacyWebViewContainer(
                                activeTabId = activeTab.id,
                                activeTabUrl = activeTab.url,
                                isVisible = !activeTab.isHome,
                                privacySettings = privacySettings,
                                commands = browserViewModel.commands,
                                onPageStarted = browserViewModel::onPageStarted,
                                onPageFinished = browserViewModel::onPageFinished,
                                onProgressChanged = browserViewModel::onProgressChanged,
                                onTrackerBlocked = browserViewModel::onTrackerBlocked,
                                onDomExtracted = browserViewModel::onDomExtracted,
                                onElementPicked = browserViewModel::onElementPicked,
                                onImagesExtracted = browserViewModel::onPageImagesExtracted,
                                onImagePicked = browserViewModel::onPageImagePicked,
                                onConsoleMessage = browserViewModel::onWebmasterConsoleMessage,
                                onNetworkRequest = browserViewModel::onWebmasterNetworkRequest,
                                onWebmasterJsResult = browserViewModel::onWebmasterJsResult,
                                onWebmasterStorageExtracted = browserViewModel::onWebmasterStorageExtracted,
                                onWebmasterSeoExtracted = browserViewModel::onWebmasterSeoExtracted,
                                onOpenNewTab = { targetUrl -> browserViewModel.openNewTab(targetUrl) },
                                onWebViewToast = browserViewModel::notifyUser,
                                onPoolCountChanged = browserViewModel::updatePooledTabCount
                            )
                        }
                        if (activeTab.isHome) {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.background
                            ) {
                                NewTabHomeView(
                                    searchEngine = privacySettings.searchEngine,
                                    dohProvider = privacySettings.dohProvider,
                                    dohState = dohState,
                                    webmasterModeEnabled = privacySettings.webmasterModeEnabled,
                                    adBlockingEnabled = privacySettings.adBlockingEnabled,
                                    stealthModeEnabled = privacySettings.stealthModeEnabled,
                                    sessionBlockedTotal = sessionBlockedTotal,
                                    bookmarks = bookmarks,
                                    snapshots = snapshots,
                                    onNavigate = browserViewModel::navigateInput,
                                    onOpenBinaryStudio = browserViewModel::openBinaryStudio,
                                    onOpenSourceViewer = browserViewModel::openSourceViewer,
                                    onOpenRsaInspector = { browserViewModel.openRsaInspector() },
                                    onOpenWebmasterSuite = { browserViewModel.openWebmasterSuite() },
                                    onOpenDohSettings = browserViewModel::openDohSettings,
                                    onOpenSystemWebViewOptions = browserViewModel::openSystemWebViewOptions,
                                    onOpenAbout = browserViewModel::openAboutScreen,
                                    onToggleWebmasterMode = browserViewModel::setWebmasterModeEnabled,
                                    onToggleAdBlocking = browserViewModel::setAdBlockingEnabled,
                                    onToggleStealthMode = browserViewModel::setStealthModeEnabled,
                                    onOpenBookmarksAndSnapshots = {
                                        browserViewModel.setOverlay(ActiveOverlay.BOOKMARKS_AND_SNAPSHOTS)
                                    },
                                    onOpenSnapshot = browserViewModel::openSnapshotInBrowser
                                )
                            }
                        }
                    }
                }

                // Full-screen Binary Studio Overlay
                AnimatedVisibility(
                    visible = activeOverlay == ActiveOverlay.BINARY_STUDIO,
                    enter = slideInVertically { it / 3 } + fadeIn(),
                    exit = slideOutVertically { it / 3 } + fadeOut()
                ) {
                    BinaryStudioScreen(
                        state = binaryState,
                        onClose = { browserViewModel.setOverlay(ActiveOverlay.NONE) },
                        onSwitchSource = browserViewModel::switchBinarySource,
                        onSelectTab = browserViewModel::selectBinaryStudioTab,
                        onSearchQueryChange = browserViewModel::updateBinarySearchQuery,
                        onSearchJump = browserViewModel::jumpToSearchMatch,
                        onNextPage = browserViewModel::nextBinaryPage,
                        onPrevPage = browserViewModel::prevBinaryPage,
                        onSelectByte = browserViewModel::selectByteForInspection,
                        onFlipBit = browserViewModel::flipBitAt,
                        onToggleBinaryEditMode = browserViewModel::toggleBinaryEditMode,
                        onBinaryDraftChange = browserViewModel::updateBinaryDraft,
                        onHtmlSourceChange = browserViewModel::updateHtmlSourceText,
                        onApplyToPage = browserViewModel::applyBinaryEditsToLivePage,
                        onResetOriginal = browserViewModel::resetBinaryEditsToOriginal,
                        onSaveSnapshot = browserViewModel::saveCurrentBinarySnapshot
                    )
                }

                // Full-screen RSA Inspector & Local Editor Overlay
                AnimatedVisibility(
                    visible = activeOverlay == ActiveOverlay.RSA_INSPECTOR,
                    enter = slideInVertically { it / 3 } + fadeIn(),
                    exit = slideOutVertically { it / 3 } + fadeOut()
                ) {
                    RsaInspectorScreen(
                        state = rsaState,
                        onClose = { browserViewModel.setOverlay(ActiveOverlay.NONE) },
                        onTargetUrlChange = browserViewModel::updateRsaTargetUrl,
                        onInspectUrl = { url -> browserViewModel.openRsaInspector(url) },
                        onEditFieldsChange = browserViewModel::updateRsaEditedFields,
                        onApplyLocalEdits = browserViewModel::applyLocalRsaEdits,
                        onGenerateSandboxKey = browserViewModel::generateSandboxRsaKey,
                        onSignatureMessageChange = browserViewModel::updateSignatureTestMessage,
                        onSignTestMessage = browserViewModel::signTestMessageWithRsa,
                        onOpenInBinaryStudio = browserViewModel::openRsaCertificateInBinaryStudio,
                        onImportCertificateUri = browserViewModel::importCertificatesFromUri,
                        onImportCertificatePemText = browserViewModel::importCertificateFromPemText,
                        onSelectCertificate = browserViewModel::selectInspectedCertificate,
                        onRemoveImportedCertificate = browserViewModel::removeImportedCertificate,
                        onExportCertificateToUri = browserViewModel::exportCertificateToUri,
                        onExportChainToUri = browserViewModel::exportCertificateChainToUri,
                        onOpenCertificateInBinaryStudio = browserViewModel::openCertificateInBinaryStudio,
                        onShowMessage = browserViewModel::notifyUser
                    )
                }

                // Full-screen Website Image Replacer Overlay
                AnimatedVisibility(
                    visible = activeOverlay == ActiveOverlay.IMAGE_REPLACER,
                    enter = slideInVertically { it / 3 } + fadeIn(),
                    exit = slideOutVertically { it / 3 } + fadeOut()
                ) {
                    ImageReplacerScreen(
                        state = imageState,
                        onClose = { browserViewModel.setOverlay(ActiveOverlay.NONE) },
                        onStartOnPageImagePicker = browserViewModel::startOnPageImagePicker,
                        onSelectImageItem = browserViewModel::selectImageItem,
                        onReplacementUrlChange = browserViewModel::updateReplacementImageUrl,
                        onLocalPhotoPicked = browserViewModel::loadLocalPhotoForReplacement,
                        onApplyReplacement = browserViewModel::applyImageReplacement
                    )
                }

                // Full-screen Source Code Viewer & Editor Overlay
                AnimatedVisibility(
                    visible = activeOverlay == ActiveOverlay.SOURCE_VIEWER,
                    enter = slideInVertically { it / 3 } + fadeIn(),
                    exit = slideOutVertically { it / 3 } + fadeOut()
                ) {
                    SourceCodeScreen(
                        state = sourceState,
                        onClose = { browserViewModel.setOverlay(ActiveOverlay.NONE) },
                        onSwitchSourceKind = browserViewModel::switchSourceKind,
                        onWorkingSourceChange = browserViewModel::updateWorkingSource,
                        onToggleEditMode = browserViewModel::toggleSourceEditMode,
                        onToggleWordWrap = browserViewModel::toggleSourceWordWrap,
                        onToggleFindReplaceBar = browserViewModel::toggleSourceFindReplaceBar,
                        onSearchQueryChange = browserViewModel::updateSourceSearchQuery,
                        onReplaceQueryChange = browserViewModel::updateSourceReplaceQuery,
                        onReplaceAll = browserViewModel::replaceAllInSource,
                        onFormatHtml = browserViewModel::formatWorkingSourceHtml,
                        onPasteText = browserViewModel::pasteIntoSource,
                        onCopiedNotify = browserViewModel::notifySourceCopied,
                        onResetOriginal = browserViewModel::resetWorkingSourceToOriginal,
                        onSaveSnapshot = browserViewModel::saveWorkingSourceSnapshot,
                        onExportToUri = browserViewModel::exportWorkingSourceToUri,
                        onApplyToLivePage = browserViewModel::applyWorkingSourceToLivePage,
                        onOpenInBinaryStudio = browserViewModel::openCurrentSourceInBinaryStudio
                    )
                }

                // Full-screen Webmaster Suite Overlay
                AnimatedVisibility(
                    visible = activeOverlay == ActiveOverlay.WEBMASTER_SUITE,
                    enter = slideInVertically { it / 3 } + fadeIn(),
                    exit = slideOutVertically { it / 3 } + fadeOut()
                ) {
                    WebmasterScreen(
                        settings = privacySettings,
                        state = webmasterState,
                        activeTab = activeTab,
                        onClose = { browserViewModel.setOverlay(ActiveOverlay.NONE) },
                        onToggleWebmasterMode = browserViewModel::setWebmasterModeEnabled,
                        onSelectWebmasterTab = browserViewModel::selectWebmasterTab,
                        onSelectUserAgentMode = browserViewModel::setUserAgentMode,
                        onJsInputChange = browserViewModel::updateWebmasterJsInput,
                        onExecuteJs = browserViewModel::executeWebmasterJs,
                        onClearConsole = browserViewModel::clearConsoleLogs,
                        onToggleDesignMode = browserViewModel::toggleDesignModePrivilege,
                        onToggleDomOutliner = browserViewModel::toggleDomOutlinerPrivilege,
                        onToggleCopyUnlock = browserViewModel::toggleCopyUnlockPrivilege,
                        onRemoveOverlays = browserViewModel::removeOverlaysPrivilege,
                        onToggleNetworkBlockedOnly = browserViewModel::toggleNetworkBlockedOnly,
                        onClearNetworkLogs = browserViewModel::clearNetworkLogs,
                        onRefreshStorage = browserViewModel::refreshSiteStorage,
                        onSetCookie = browserViewModel::setCookieForCurrentSite,
                        onClearCookies = browserViewModel::clearCurrentSiteCookies,
                        onSetStorageItem = browserViewModel::setStorageItem,
                        onRemoveStorageItem = browserViewModel::removeStorageItem,
                        onRunSeoAudit = browserViewModel::runSeoAudit,
                        onOpenSourceViewer = browserViewModel::openSourceViewer,
                        onOpenBinaryStudio = browserViewModel::openBinaryStudio,
                        onOpenRsaInspector = { browserViewModel.openRsaInspector() },
                        onOpenImageReplacer = browserViewModel::openImageReplacer
                    )
                }

                // Tab Switcher Overlay
                AnimatedVisibility(
                    visible = activeOverlay == ActiveOverlay.TABS,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    TabSwitcherOverlay(
                        tabs = tabs,
                        activeTabId = activeTab.id,
                        onSelectTab = browserViewModel::selectTab,
                        onCloseTab = browserViewModel::closeTab,
                        onNewTab = { browserViewModel.openNewTab() },
                        onBurnAll = { browserViewModel.setOverlay(ActiveOverlay.FIRE_CONFIRM) },
                        onDismiss = { browserViewModel.setOverlay(ActiveOverlay.NONE) }
                    )
                }

                // Bookmarks & Snapshots Overlay
                AnimatedVisibility(
                    visible = activeOverlay == ActiveOverlay.BOOKMARKS_AND_SNAPSHOTS,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    BookmarksAndSnapshotsOverlay(
                        bookmarks = bookmarks,
                        snapshots = snapshots,
                        onOpenUrl = browserViewModel::navigateInput,
                        onDeleteBookmark = browserViewModel::deleteBookmark,
                        onOpenSnapshot = browserViewModel::openSnapshotInBrowser,
                        onDeleteSnapshot = browserViewModel::deleteSnapshot,
                        onDismiss = { browserViewModel.setOverlay(ActiveOverlay.NONE) }
                    )
                }

                // Full-screen Secure DoH & Live Latency Check Overlay
                AnimatedVisibility(
                    visible = activeOverlay == ActiveOverlay.DOH_SETTINGS,
                    enter = slideInVertically { it / 3 } + fadeIn(),
                    exit = slideOutVertically { it / 3 } + fadeOut()
                ) {
                    DohSettingsScreen(
                        selectedProvider = privacySettings.dohProvider,
                        state = dohState,
                        onSelectProvider = browserViewModel::setDohProvider,
                        onTestDomainChange = browserViewModel::updateDohTestDomain,
                        onRunBenchmark = browserViewModel::runDohLatencyBenchmark,
                        onProbeSingle = browserViewModel::probeSingleDohProvider,
                        onClose = { browserViewModel.setOverlay(ActiveOverlay.NONE) }
                    )
                }

                // Full-screen Android System WebView Options Overlay
                AnimatedVisibility(
                    visible = activeOverlay == ActiveOverlay.SYSTEM_WEBVIEW,
                    enter = slideInVertically { it / 3 } + fadeIn(),
                    exit = slideOutVertically { it / 3 } + fadeOut()
                ) {
                    SystemWebViewScreen(
                        settings = privacySettings.webViewSettings,
                        pooledTabCount = pooledWebViewCount,
                        safeBrowsingStatus = safeBrowsingStatus,
                        onUpdateSettings = browserViewModel::updateSystemWebViewSettings,
                        onResetDefaults = browserViewModel::resetSystemWebViewSettings,
                        onClearWebViewCache = browserViewModel::clearWebViewEngineCache,
                        onClearWebStorage = browserViewModel::clearWebViewSiteStorage,
                        onClearAllCookies = browserViewModel::clearAllWebViewCookies,
                        onClearSessionCookies = browserViewModel::clearSessionWebViewCookies,
                        onClearWebViewHistory = browserViewModel::clearWebViewHistoryAllTabs,
                        onClearHttpAuthCache = browserViewModel::clearWebViewHttpAuthCache,
                        onToggleJsTimersPaused = browserViewModel::toggleWebViewJsTimersPaused,
                        onInitializeSafeBrowsing = browserViewModel::initializeSafeBrowsing,
                        onOpenSafeBrowsingPolicy = browserViewModel::openSafeBrowsingPrivacyPolicy,
                        onShowMessage = browserViewModel::notifyUser,
                        onClose = { browserViewModel.setOverlay(ActiveOverlay.NONE) }
                    )
                }

                // Full-screen About & App Share Overlay
                AnimatedVisibility(
                    visible = activeOverlay == ActiveOverlay.ABOUT,
                    enter = slideInVertically { it / 3 } + fadeIn(),
                    exit = slideOutVertically { it / 3 } + fadeOut()
                ) {
                    AboutScreen(
                        onShowMessage = browserViewModel::notifyUser,
                        onClose = { browserViewModel.setOverlay(ActiveOverlay.NONE) }
                    )
                }

                // Privacy Settings Overlay
                AnimatedVisibility(
                    visible = activeOverlay == ActiveOverlay.SETTINGS,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    PrivacySettingsOverlay(
                        settings = privacySettings,
                        dohState = dohState,
                        onToggleTrackerBlocking = browserViewModel::setTrackerBlocking,
                        onToggleAdBlocking = browserViewModel::setAdBlockingEnabled,
                        onToggleStealthMode = browserViewModel::setStealthModeEnabled,
                        onToggleHttpsUpgrade = browserViewModel::setHttpsUpgrade,
                        onToggleBlockThirdPartyCookies = browserViewModel::setBlockThirdPartyCookies,
                        onToggleGpc = browserViewModel::setGpcEnabled,
                        onToggleJavascript = browserViewModel::setJavascriptEnabled,
                        onToggleDarkMode = browserViewModel::setDarkModeEnabled,
                        onToggleWebmasterMode = browserViewModel::setWebmasterModeEnabled,
                        onSelectUserAgentMode = browserViewModel::setUserAgentMode,
                        onSelectDohProvider = browserViewModel::setDohProvider,
                        onOpenDohSettings = browserViewModel::openDohSettings,
                        onOpenSystemWebViewOptions = browserViewModel::openSystemWebViewOptions,
                        onOpenAbout = browserViewModel::openAboutScreen,
                        onSelectSearchEngine = browserViewModel::setSearchEngine,
                        onDismiss = { browserViewModel.setOverlay(ActiveOverlay.NONE) }
                    )
                }

                // Privacy Dashboard Bottom Sheet
                if (activeOverlay == ActiveOverlay.PRIVACY_DASHBOARD) {
                    PrivacyDashboardSheet(
                        tab = activeTab,
                        settings = privacySettings,
                        dohState = dohState,
                        onDismiss = { browserViewModel.setOverlay(ActiveOverlay.NONE) },
                        onToggleTrackerBlocking = browserViewModel::setTrackerBlocking,
                        onToggleAdBlocking = browserViewModel::setAdBlockingEnabled,
                        onToggleStealthMode = browserViewModel::setStealthModeEnabled,
                        onToggleHttpsUpgrade = browserViewModel::setHttpsUpgrade,
                        onOpenRsaInspector = { browserViewModel.openRsaInspector() },
                        onOpenDohSettings = browserViewModel::openDohSettings
                    )
                }

                // Fire Confirmation Dialog
                if (activeOverlay == ActiveOverlay.FIRE_CONFIRM) {
                    FireConfirmDialog(
                        onConfirm = browserViewModel::confirmAndBurnAll,
                        onDismiss = { browserViewModel.setOverlay(ActiveOverlay.NONE) }
                    )
                }

                // Iconic Fire Burn Sweep Animation
                AnimatedVisibility(
                    visible = isBurning,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianBg.copy(alpha = 0.95f),
                                        FlameOrangeBright.copy(alpha = 0.88f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(72.dp)
                            )
                            Text(
                                text = "جاري حرق بيانات التصفح...",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
