package com.example.admin

import com.example.R

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.DropZoneRepository
import com.example.data.UiState
import androidx.compose.ui.platform.LocalContext
import com.example.FirebaseConfigMissingScreen
import com.example.ui.DropZoneViewModel
import com.example.ui.theme.DropZoneTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Independent DropZone Admin Console activity.
 * Runs in its own Android task (separate launcher icon: "DropZone Admin")
 * with no dependency on the player app navigation or AdMob overlays.
 */
class AdminActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DropZoneTheme {
                AdminAppRoot(
                    onExitAdminApp = { finishAndRemoveTask() },
                )
            }
        }
    }
}

@Composable
private fun AdminAppRoot(
    onExitAdminApp: () -> Unit,
) {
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
        FirebaseConfigMissingScreen(appTitle = "Team ZG Admin")
        return
    }

    var currentUser by remember(auth) { mutableStateOf<FirebaseUser?>(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AdminAuthScreen(
            onAuthSuccess = { currentUser = auth.currentUser },
            onExit = onExitAdminApp,
        )
    } else {
        key(user.uid) {
            IndependentAdminShell(
                firebaseUser = user,
                onExitAdminApp = onExitAdminApp,
            )
        }
    }
}

@Composable
private fun IndependentAdminShell(
    firebaseUser: FirebaseUser,
    onExitAdminApp: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DropZoneViewModel = viewModel(
        key = "admin_${firebaseUser.uid}",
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
                )
            }
        },
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val tournamentsState by viewModel.tournaments.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboard.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminRegistrationsState by viewModel.adminRegistrations.collectAsStateWithLifecycle()
    val adminTransactionsState by viewModel.adminTransactions.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val adMetrics by viewModel.adMetrics.collectAsStateWithLifecycle()
    val sponsorsState by viewModel.sponsors.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val isBootstrapAdmin =
        firebaseUser.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && firebaseUser.isEmailVerified
    val isCheckingRole = !isBootstrapAdmin && userProfileState is UiState.Loading

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    when {
        isCheckingRole -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AdminColors.DrawerBg),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = AdminColors.DrawerActiveStart)
            }
        }

        !isAdmin -> {
            AdminAccessDeniedScreen(
                email = firebaseUser.email ?: "",
                onSignOut = { signOut(credentialManager, scope) },
                onExit = onExitAdminApp,
            )
        }

        else -> {
            Scaffold(
                containerColor = AdminColors.TopBarBg,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    AdminPanelScreen(
                        tournamentsState = tournamentsState,
                        leaderboardState = leaderboardState,
                        adminUsersState = adminUsersState,
                        adminRegistrationsState = adminRegistrationsState,
                        adminTransactionsState = adminTransactionsState,
                        appConfig = appConfig,
                        adMetrics = adMetrics,
                        sponsorsState = sponsorsState,
                        onBack = onExitAdminApp,
                        onSaveTournament = { t, done -> viewModel.saveTournament(t, done) },
                        onUpdateTournamentStatus = viewModel::updateTournamentStatus,
                        onDeleteTournament = viewModel::deleteTournament,
                        onSaveRoomInfo = viewModel::saveRoomInfo,
                        onUpdateRegistrationResult = viewModel::updateRegistrationResult,
                        onProcessTransaction = viewModel::processTransaction,
                        onToggleUserBan = viewModel::toggleUserBan,
                        onSaveAppConfig = viewModel::saveAppConfig,
                        onResetAdMetrics = viewModel::resetAdMetrics,
                        onRecordAdImpression = viewModel::recordAdImpression,
                        onSaveSponsor = { sp, done -> viewModel.saveSponsor(sp, done) },
                        onDeleteSponsor = viewModel::deleteSponsor,
                        onShowMessage = viewModel::showMessage,
                        onSeedStarterTournaments = viewModel::seedStarterTournaments,
                        onSignOut = { signOut(credentialManager, scope) },
                    )
                }
            }
        }
    }
}
