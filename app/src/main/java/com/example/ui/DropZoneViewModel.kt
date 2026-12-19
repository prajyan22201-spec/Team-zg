package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.AdFormat
import com.example.data.AdMetrics
import com.example.data.AppConfig
import com.example.data.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.DropZoneRepository
import com.example.data.LeaderboardEntry
import com.example.data.Registration
import com.example.data.RoomInfo
import com.example.data.SponsorAd
import com.example.data.Tournament
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.extractFirestoreError
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DropZoneViewModel(
    private val repository: DropZoneRepository,
    val currentUserId: String,
    private val currentUserEmail: String,
    private val isEmailVerified: Boolean,
    private val firebaseUser: FirebaseUser?,
    private val initialIgn: String = "",
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _selectedTournamentId = MutableStateFlow<String?>(null)

    private fun <T> Flow<T>.toUiState(fallbackMsg: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = error.extractFirestoreError()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(UiState.Error(root.message ?: fallbackMsg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUser(currentUserId).toUiState("Unable to load player profile.")

    val isAdminDoc: StateFlow<Boolean> =
        repository.observeAdminDoc(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val isAdmin: StateFlow<Boolean> = combine(isAdminDoc, userProfile) { hasDoc, profileState ->
        val isBootstrap = currentUserEmail.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified
        val isRoleAdmin = (profileState as? UiState.Success)?.data?.role == "ADMIN"
        hasDoc || isBootstrap || isRoleAdmin
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        currentUserEmail.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified)

    val tournaments: StateFlow<UiState<List<Tournament>>> =
        repository.observeTournaments(currentUserId).toUiState("Unable to load tournaments.")

    val leaderboard: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard(currentUserId).toUiState("Unable to load leaderboard.")

    val myRegistrations: StateFlow<UiState<List<Registration>>> =
        repository.observeMyRegistrations(currentUserId).toUiState("Unable to load your matches.")

    val myTransactions: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeMyTransactions(currentUserId).toUiState("Unable to load wallet ledger.")

    val appConfig: StateFlow<AppConfig> =
        repository.observeAppConfig(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AppConfig())

    val sponsors: StateFlow<UiState<List<SponsorAd>>> =
        repository.observeSponsors(currentUserId).toUiState("Unable to load sponsors.")

    val selectedRoomInfo: StateFlow<RoomInfo?> = _selectedTournamentId
        .flatMapLatest { tid ->
            if (tid.isNullOrBlank()) flowOf(null)
            else repository.observeRoomInfo(currentUserId, tid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    // Admin-only streams gated reactively on isAdmin
    val adminUsers: StateFlow<UiState<List<UserProfile>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllUsers(currentUserId)
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { error ->
                    val fe = error.extractFirestoreError()
                    if (fe == null && error is CancellationException) throw error
                    emit(UiState.Error((fe ?: error).message ?: "Unable to load users."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val adminRegistrations: StateFlow<UiState<List<Registration>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllRegistrations(currentUserId)
                .map<List<Registration>, UiState<List<Registration>>> { UiState.Success(it) }
                .catch { error ->
                    val fe = error.extractFirestoreError()
                    if (fe == null && error is CancellationException) throw error
                    emit(UiState.Error((fe ?: error).message ?: "Unable to load registrations."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val adminTransactions: StateFlow<UiState<List<WalletTransaction>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllTransactions(currentUserId)
                .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
                .catch { error ->
                    val fe = error.extractFirestoreError()
                    if (fe == null && error is CancellationException) throw error
                    emit(UiState.Error((fe ?: error).message ?: "Unable to load transactions."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val adMetrics: StateFlow<AdMetrics> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(AdMetrics())
            else repository.observeAdMetrics(currentUserId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AdMetrics())

    init {
        firebaseUser?.let { user ->
            viewModelScope.launch {
                repository.ensurePlayerProfile(user, initialIgn)
            }
        }
    }

    fun selectTournamentForRoom(tournamentId: String?) {
        _selectedTournamentId.value = tournamentId
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    private fun runAction(
        successMsg: String,
        onSuccess: (() -> Unit)? = null,
        block: suspend () -> Result<*>,
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _statusMessage.value = successMsg
                    onSuccess?.invoke()
                },
                onFailure = { e ->
                    _statusMessage.value = e.localizedMessage ?: "Action failed. Please try again."
                }
            )
        }
    }

    fun updateProfile(displayName: String, ign: String, ffUid: String, upiHandle: String?) =
        runAction("Profile saved to Team ZG Play.") {
            repository.updateProfile(currentUserId, displayName, ign, ffUid, upiHandle)
        }

    fun registerForTournament(
        tournament: Tournament,
        ign: String,
        ffUid: String,
        teamName: String,
        onDone: () -> Unit = {},
    ) = runAction("Slot locked! Good luck in ${tournament.title}.", onDone) {
        repository.registerForTournament(tournament, ign, ffUid, teamName)
    }

    fun submitDeposit(userIgn: String, amount: Double, method: String, ref: String) =
        runAction("Deposit request submitted for verification.") {
            repository.createTransactionRequest(
                userIgn = userIgn,
                type = "DEPOSIT",
                amount = amount,
                paymentMethod = method,
                payoutDestination = null,
                gatewayRef = ref.ifBlank { "DEP_${System.currentTimeMillis().toString().takeLast(8)}" },
                note = "Secure $method deposit request",
            )
        }

    fun submitWithdrawal(userIgn: String, amount: Double, method: String, destination: String) =
        runAction("Withdrawal request submitted for admin payout.") {
            repository.createTransactionRequest(
                userIgn = userIgn,
                type = "WITHDRAWAL",
                amount = amount,
                paymentMethod = method,
                payoutDestination = destination,
                gatewayRef = "WD_${System.currentTimeMillis().toString().takeLast(8)}",
                note = "Payout requested to $destination",
            )
        }

    fun submitAdReward(userIgn: String, bonusAmount: Double) =
        runAction("Rewarded ad logged (+₹${bonusAmount.toInt()} pending credit).") {
            repository.createTransactionRequest(
                userIgn = userIgn,
                type = "AD_REWARD",
                amount = bonusAmount.coerceIn(0.5, 5.0),
                paymentMethod = "AdMob",
                payoutDestination = null,
                gatewayRef = "ADMOB_${System.currentTimeMillis().toString().takeLast(8)}",
                note = "Rewarded video completed",
            )
        }

    // --- Admin Actions ---

    fun saveTournament(tournament: Tournament, onDone: () -> Unit = {}) =
        runAction("Tournament schedule saved.", onDone) {
            repository.saveTournament(tournament)
        }

    fun updateTournamentStatus(tournamentId: String, status: String) =
        runAction("Match status set to $status.") {
            repository.updateTournamentStatus(tournamentId, status)
        }

    fun deleteTournament(tournamentId: String) =
        runAction("Tournament deleted.") {
            repository.deleteTournament(tournamentId)
        }

    fun saveRoomInfo(tournamentId: String, roomId: String, roomPassword: String, region: String) =
        runAction("Room credentials updated for registered players.") {
            repository.saveRoomInfo(tournamentId, roomId, roomPassword, region)
        }

    fun updateRegistrationResult(
        registration: Registration,
        kills: Long,
        placement: Long,
        prizeWon: Double,
        status: String,
    ) = runAction("Match stats & prize payout updated.") {
        repository.updateRegistrationResult(registration, kills, placement, prizeWon, status)
    }

    fun processTransaction(tx: WalletTransaction, approve: Boolean, note: String = "") =
        runAction(if (approve) "Transaction approved." else "Transaction rejected.") {
            repository.processTransaction(tx, approve, note)
        }

    fun toggleUserBan(userId: String, banned: Boolean) =
        runAction(if (banned) "Player suspended." else "Player reinstated.") {
            repository.toggleUserBan(userId, banned)
        }

    fun saveAppConfig(config: AppConfig) =
        runAction("Platform configuration updated.") {
            repository.saveAppConfig(config)
        }

    fun recordAdImpression(format: AdFormat) {
        viewModelScope.launch {
            repository.recordAdImpression(format)
        }
    }

    fun resetAdMetrics() =
        runAction("Ad impression counters reset & initialized.") {
            repository.resetAdMetrics()
        }

    fun seedStarterTournaments() =
        runAction("Starter tournament schedule loaded!") {
            repository.seedStarterTournaments()
        }

    fun saveSponsor(sponsor: SponsorAd, onDone: () -> Unit = {}) =
        runAction("Sponsor banner saved.", onDone) {
            repository.saveSponsor(sponsor)
        }

    fun deleteSponsor(sponsorId: String) =
        runAction("Sponsor deleted.") {
            repository.deleteSponsor(sponsorId)
        }

    fun recordSponsorEvent(sponsorId: String, isClick: Boolean) {
        viewModelScope.launch {
            repository.recordSponsorEvent(sponsorId, isClick)
        }
    }

    companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
