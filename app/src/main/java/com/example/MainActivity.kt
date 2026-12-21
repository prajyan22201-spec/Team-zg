package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.lifecycleScope
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.admin.AdminActivity
import com.example.ads.AdFormat
import com.example.ads.AdManager
import com.example.auth.findActivity
import com.example.auth.signOut
import com.example.data.DropZoneRepository
import com.example.data.Tournament
import com.example.data.UiState
import com.example.ui.DropZoneViewModel
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RanksScreen
import com.example.ui.screens.TournamentDetailSheet
import com.example.ui.screens.WalletScreen
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.components.WinterlandOverlay
import com.example.ui.music.AppMusicPlayer
import com.example.ui.music.MusicPlayerSheet
import com.example.update.AppUpdateInfo
import com.example.update.AppUpdateManager
import com.example.update.UpdateUiState
import com.example.ui.theme.DropZoneTheme
import java.io.File
import com.example.ui.theme.EmberPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class DropZoneTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    ARENA("arena", R.string.nav_arena, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
    RANKS("ranks", R.string.nav_ranks, Icons.Rounded.Leaderboard, Icons.Outlined.Leaderboard),
    WALLET("wallet", R.string.nav_wallet, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    PROFILE("profile", R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch(Dispatchers.IO) {
            AdManager.initialize(applicationContext)
        }
        setContent {
            DropZoneTheme {
                WinterlandOverlay {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
private fun AppNavigation() {
    val context = LocalContext.current
    val auth: FirebaseAuth? = remember(context) {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
        } catch (_: Throwable) {
            null
        }
    }

    if (auth == null) {
        FirebaseConfigMissingScreen(appTitle = "Team ZG Play")
        return
    }

    var currentUser by remember(auth) { mutableStateOf<FirebaseUser?>(auth.currentUser) }
    var pendingIgn by remember { mutableStateOf("") }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { username ->
                if (username.isNotBlank()) pendingIgn = username
                currentUser = auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            DropZoneShell(firebaseUser = user, initialIgn = pendingIgn)
        }
    }
}

@Composable
internal fun FirebaseConfigMissingScreen(appTitle: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ObsidianSurface,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = appTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Firebase setup file missing",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = EmberPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "This APK was built without app/google-services.json, so Sign-In and tournaments cannot connect yet.\n\nUpload google-services.json inside the app/ folder in your GitHub repository (make sure there is no space in the filename), then rebuild the APK.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun DropZoneShell(firebaseUser: FirebaseUser, initialIgn: String = "") {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DropZoneViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DropZoneViewModel(
                    repository = DropZoneRepository(db),
                    currentUserId = firebaseUser.uid,
                    currentUserEmail = firebaseUser.email ?: "",
                    isEmailVerified = firebaseUser.isEmailVerified,
                    firebaseUser = firebaseUser,
                    initialIgn = initialIgn,
                )
            }
        },
    )

    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val tournamentsState by viewModel.tournaments.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboard.collectAsStateWithLifecycle()
    val myRegistrationsState by viewModel.myRegistrations.collectAsStateWithLifecycle()
    val myTransactionsState by viewModel.myTransactions.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val sponsorsState by viewModel.sponsors.collectAsStateWithLifecycle()
    val roomInfo by viewModel.selectedRoomInfo.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val userProfile = (userProfileState as? UiState.Success)?.data
    val myRegistrations = (myRegistrationsState as? UiState.Success)?.data ?: emptyList()

    var currentTab by remember { mutableStateOf(DropZoneTab.ARENA) }
    var selectedTournament by remember { mutableStateOf<Tournament?>(null) }
    var showMusicSheet by remember { mutableStateOf(false) }
    val musicState by AppMusicPlayer.state.collectAsStateWithLifecycle()
    var updateState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }
    var dismissedVersionCode by remember(context) {
        mutableStateOf(AppUpdateManager.getDismissedVersionCode(context))
    }
    var pendingInstallFile by remember { mutableStateOf<Pair<AppUpdateInfo, File>?>(null) }
    var installerLaunched by remember { mutableStateOf(false) }

    // Keep track progress synced while playing
    LaunchedEffect(musicState.isPlaying, musicState.currentTrackIndex) {
        while (musicState.isPlaying) {
            AppMusicPlayer.updateProgress()
            delay(500L)
        }
    }

    // Clean any stale cached APK once the app restarts
    LaunchedEffect(Unit) {
        AppUpdateManager.cleanupCachedApk(context)
    }

    val triggerInstall: (AppUpdateInfo, File) -> Unit = { info, apkFile ->
        val installedCode = AppUpdateManager.currentVersionCode(context)
        val archiveInfo = AppUpdateManager.readApkArchiveVersion(context, apkFile)
        val sha256 = AppUpdateManager.computeSha256Hex(apkFile)

        if (archiveInfo != null && archiveInfo.first <= installedCode) {
            // Downloaded APK is NOT actually newer than the installed app (e.g., Admin Panel test with un-bumped APK)
            pendingInstallFile = null
            installerLaunched = false
            AppUpdateManager.markListingHandled(context, info, sha256)
            AppUpdateManager.saveDismissedVersionCode(context, info.versionCode)
            dismissedVersionCode = info.versionCode
            AppUpdateManager.cleanupCachedApk(context)
            updateState = UpdateUiState.Idle
            viewModel.showMessage(
                "Already up to date: downloaded APK is v${archiveInfo.second} (Build ${archiveInfo.first})."
            )
        } else if (AppUpdateManager.canInstallPackages(context)) {
            pendingInstallFile = null
            // Record as handled BEFORE launching installer so if the user installs & reopens (even on a test APK) it won't loop
            AppUpdateManager.markListingHandled(context, info, sha256)
            val res = AppUpdateManager.launchApkInstaller(context, apkFile)
            if (res.isFailure) {
                installerLaunched = false
                updateState = UpdateUiState.Error(
                    message = res.exceptionOrNull()?.localizedMessage ?: "Could not open installer.",
                    info = info,
                )
            } else {
                installerLaunched = true
                updateState = UpdateUiState.ReadyToInstall(info, apkFile)
            }
        } else {
            pendingInstallFile = info to apkFile
            updateState = UpdateUiState.NeedsInstallPermission(info, apkFile)
        }
    }

    val startUpdateDownload: (AppUpdateInfo) -> Unit = { info ->
        scope.launch {
            updateState = UpdateUiState.Downloading(info, 0L, info.fileSizeBytes)
            val result = AppUpdateManager.downloadApk(
                context = context,
                info = info,
                onProgress = { downloaded, total ->
                    updateState = UpdateUiState.Downloading(info, downloaded, total)
                },
            )
            result.fold(
                onSuccess = { file -> triggerInstall(info, file) },
                onFailure = { err ->
                    updateState = UpdateUiState.Error(
                        message = err.localizedMessage ?: "Could not download update. Check internet and retry.",
                        info = info,
                    )
                },
            )
        }
    }

    val checkUpdatesNow: (manual: Boolean) -> Unit = { manual ->
        scope.launch {
            if (manual) updateState = UpdateUiState.Checking
            val found = AppUpdateManager.checkForUpdate(
                context = context,
                appConfig = appConfig,
                manualCheck = manual,
            )
            if (found != null) {
                val shouldShow = manual || (
                    !AppUpdateManager.isListingHandled(context, found) &&
                        (found.forceUpdate || found.versionCode > dismissedVersionCode)
                    )
                if (shouldShow && updateState !is UpdateUiState.Downloading) {
                    updateState = UpdateUiState.Available(found)
                } else if (manual) {
                    updateState = UpdateUiState.Idle
                }
            } else if (manual) {
                updateState = UpdateUiState.UpToDate
                viewModel.showMessage(
                    "You are on the latest version (v${AppUpdateManager.currentVersionName(context)})."
                )
            }
        }
    }

    // Auto-check whenever app opens or Admin pushes a newer versionCode in Firestore
    LaunchedEffect(appConfig.latestVersionCode, appConfig.updateApkUrl) {
        if (updateState is UpdateUiState.Idle || updateState is UpdateUiState.UpToDate) {
            checkUpdatesNow(false)
        }
    }

    val openIndependentAdmin: () -> Unit = {
        val intent = Intent(context, AdminActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(selectedTournament?.id) {
        viewModel.selectTournamentForRoom(selectedTournament?.id)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasTriedLaunchAd by remember { mutableStateOf(false) }

    LaunchedEffect(appConfig.adsEnabled, appConfig.appOpenAdsEnabled, appConfig.interstitialAdsEnabled) {
        if (appConfig.adsEnabled && appConfig.appOpenAdsEnabled) {
            AdManager.preloadAppOpen(context)
            if (!hasTriedLaunchAd) {
                hasTriedLaunchAd = true
                context.findActivity()?.let { act ->
                    AdManager.maybeShowAppOpen(
                        activity = act,
                        cooldownSeconds = appConfig.appOpenCooldownSec,
                        onImpression = { viewModel.recordAdImpression(AdFormat.APP_OPEN) },
                    )
                }
            }
        }
        if (appConfig.adsEnabled && appConfig.interstitialAdsEnabled) {
            AdManager.preloadInterstitial(context)
        }
    }

    DisposableEffect(lifecycleOwner, appConfig.adsEnabled, appConfig.appOpenAdsEnabled, appConfig.appOpenCooldownSec) {
        var skippedFirstResume = false
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (!skippedFirstResume) {
                    skippedFirstResume = true
                    return@LifecycleEventObserver
                }
                if (pendingInstallFile != null && AppUpdateManager.canInstallPackages(context)) {
                    val (info, file) = pendingInstallFile!!
                    triggerInstall(info, file)
                } else if (installerLaunched && updateState is UpdateUiState.ReadyToInstall) {
                    // User returned from the Android system installer — close the modal and clean up cache
                    installerLaunched = false
                    updateState = UpdateUiState.Idle
                    AppUpdateManager.cleanupCachedApk(context)
                }
                if (appConfig.adsEnabled && appConfig.appOpenAdsEnabled) {
                    context.findActivity()?.let { act ->
                        AdManager.maybeShowAppOpen(
                            activity = act,
                            cooldownSeconds = appConfig.appOpenCooldownSec,
                            onImpression = { viewModel.recordAdImpression(AdFormat.APP_OPEN) },
                        )
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        contentColor = TextPrimary,
                    ) {
                        DropZoneTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmberPrimary,
                                    selectedTextColor = EmberPrimary,
                                    indicatorColor = ObsidianElevated,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        contentColor = TextPrimary,
                    ) {
                        DropZoneTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmberPrimary,
                                    selectedTextColor = EmberPrimary,
                                    indicatorColor = ObsidianElevated,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    AnimatedContent(targetState = currentTab, label = "tab_switch") { tab ->
                        when (tab) {
                            DropZoneTab.ARENA -> ArenaScreen(
                                userProfile = userProfile,
                                tournamentsState = tournamentsState,
                                myRegistrationsState = myRegistrationsState,
                                appConfig = appConfig,
                                isAdmin = isAdmin,
                                onSelectTournament = { selectedTournament = it },
                                onOpenWallet = { currentTab = DropZoneTab.WALLET },
                                onSeedStarterTournaments = viewModel::seedStarterTournaments,
                                onOpenAdminSchedule = openIndependentAdmin,
                                onRecordAdImpression = viewModel::recordAdImpression,
                                sponsors = (sponsorsState as? UiState.Success)?.data ?: emptyList(),
                                onSponsorImpression = { id -> viewModel.recordSponsorEvent(id, isClick = false) },
                                onSponsorClick = { id -> viewModel.recordSponsorEvent(id, isClick = true) },
                                musicState = musicState,
                                onOpenMusicPlayer = { showMusicSheet = true },
                                onToggleMusicPlayPause = { AppMusicPlayer.togglePlayPause(context) },
                            )
                            DropZoneTab.RANKS -> RanksScreen(
                                currentUserId = firebaseUser.uid,
                                leaderboardState = leaderboardState,
                                myRegistrationsState = myRegistrationsState,
                                appConfig = appConfig,
                                onRecordAdImpression = viewModel::recordAdImpression,
                            )
                            DropZoneTab.WALLET -> WalletScreen(
                                userProfile = userProfile,
                                transactionsState = myTransactionsState,
                                appConfig = appConfig,
                                isBusy = isBusy,
                                onDeposit = { amt, method, ref ->
                                    viewModel.submitDeposit(userProfile?.ign ?: "", amt, method, ref)
                                },
                                onWithdraw = { amt, method, dest ->
                                    viewModel.submitWithdrawal(userProfile?.ign ?: "", amt, method, dest)
                                },
                                onWatchAdReward = { bonus ->
                                    viewModel.submitAdReward(userProfile?.ign ?: "", bonus)
                                },
                                onShowMessage = viewModel::showMessage,
                                onRecordAdImpression = viewModel::recordAdImpression,
                            )
                            DropZoneTab.PROFILE -> ProfileScreen(
                                userProfile = userProfile,
                                userEmail = firebaseUser.email ?: "",
                                isAdmin = isAdmin,
                                isBusy = isBusy,
                                isCheckingUpdate = updateState is UpdateUiState.Checking,
                                onCheckForUpdates = { checkUpdatesNow(true) },
                                onSaveProfile = viewModel::updateProfile,
                                onOpenAdminPanel = openIndependentAdmin,
                                onSignOut = {
                                    AppMusicPlayer.stop()
                                    signOut(credentialManager, scope)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    selectedTournament?.let { t ->
        val latest = (tournamentsState as? UiState.Success)?.data?.firstOrNull { it.id == t.id } ?: t
        val isRegistered = myRegistrations.any { it.tournamentId == latest.id }
        TournamentDetailSheet(
            tournament = latest,
            userProfile = userProfile,
            isRegistered = isRegistered,
            roomInfo = roomInfo,
            isBusy = isBusy,
            onDismiss = {
                selectedTournament = null
                if (appConfig.adsEnabled && appConfig.interstitialAdsEnabled) {
                    context.findActivity()?.let { act ->
                        AdManager.maybeShowInterstitial(
                            activity = act,
                            cooldownSeconds = appConfig.interstitialCooldownSec,
                            onImpression = { viewModel.recordAdImpression(AdFormat.INTERSTITIAL) },
                        )
                    }
                }
            },
            onRegister = { ign, ffUid, team ->
                viewModel.registerForTournament(latest, ign, ffUid, team) {
                    if (appConfig.adsEnabled && appConfig.interstitialAdsEnabled) {
                        context.findActivity()?.let { act ->
                            AdManager.maybeShowInterstitial(
                                activity = act,
                                cooldownSeconds = appConfig.interstitialCooldownSec,
                                onImpression = { viewModel.recordAdImpression(AdFormat.INTERSTITIAL) },
                            )
                        }
                    }
                }
            },
            onCopied = viewModel::showMessage,
        )
    }

    InAppUpdateDialog(
        state = updateState,
        onStartDownload = startUpdateDownload,
        onInstallApk = triggerInstall,
        onAllowInstallPermission = {
            AppUpdateManager.openInstallPermissionSettings(context)
        },
        onOpenBrowserFallback = { url ->
            AppUpdateManager.openInBrowser(context, url)
        },
        onDismiss = {
            val currentInfo = when (val st = updateState) {
                is UpdateUiState.Available -> st.info
                is UpdateUiState.ReadyToInstall -> st.info
                is UpdateUiState.NeedsInstallPermission -> st.info
                is UpdateUiState.Error -> st.info
                else -> null
            }
            if (currentInfo != null) {
                dismissedVersionCode = currentInfo.versionCode
                AppUpdateManager.saveDismissedVersionCode(context, currentInfo.versionCode)
            }
            installerLaunched = false
            pendingInstallFile = null
            updateState = UpdateUiState.Idle
        },
    )

    if (showMusicSheet) {
        MusicPlayerSheet(
            state = musicState,
            onSelectTrack = { index -> AppMusicPlayer.playTrack(context, index) },
            onTogglePlayPause = { AppMusicPlayer.togglePlayPause(context) },
            onNext = { AppMusicPlayer.playNext(context) },
            onPrevious = { AppMusicPlayer.playPrevious(context) },
            onSeekTo = { ms -> AppMusicPlayer.seekTo(ms) },
            onStop = { AppMusicPlayer.stop() },
            onDismiss = { showMusicSheet = false },
        )
    }
}
