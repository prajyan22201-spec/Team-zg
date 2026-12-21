package com.example.data

import com.example.ads.AdFormat
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class DropZoneRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun isAdminSession(user: FirebaseUser? = auth.currentUser): Boolean {
        val email = user?.email ?: return false
        return email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun <T> Flow<T>.logAndRethrow(
        uid: String,
        operationType: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val firestoreError = error.extractFirestoreError()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- USER & PROFILE ---

    fun observeUser(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) snapshot.toObject(UserProfile::class.java, estimate) else null
            }
            .logAndRethrow(userId, OperationType.GET, "users/$userId")

    fun observeAdminDoc(userId: String): Flow<Boolean> =
        db.collection("admins").document(userId)
            .snapshots()
            .map { snapshot -> snapshot.exists() }
            .catch { error ->
                val firestoreError = error.extractFirestoreError()
                if (firestoreError == null && error is CancellationException) throw error
                emit(false)
            }

    fun observeAllUsers(adminUid: String): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snapshot -> snapshot.toObjects(UserProfile::class.java, estimate) }
            .logAndRethrow(adminUid, OperationType.LIST, "users")

    suspend fun ensurePlayerProfile(user: FirebaseUser, preferredIgn: String = ""): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = user.uid
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Player").take(60)
                val email = (user.email ?: "").take(120)
                val ignDefault = preferredIgn.trim().takeIf { it.isNotBlank() }?.take(32)
                    ?: displayName.replace(Regex("[^A-Za-z0-9_ ]"), "").trim().ifBlank { "SOLDIER" }.take(24)
                val photoUrl = user.photoUrl?.toString()?.take(500)
                val role = if (isAdminSession(user)) "ADMIN" else "PLAYER"

                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", displayName)
                    put("email", email)
                    if (photoUrl != null) put("photoUrl", photoUrl)
                    put("ign", ignDefault)
                    put("ffUid", "")
                    put("walletBalance", 0.0)
                    put("role", role)
                    put("banned", false)
                    put("totalKills", 0L)
                    put("totalWins", 0L)
                    put("totalMatches", 0L)
                    put("totalEarnings", 0.0)
                    put("rankPoints", 0L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }

                val lbPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("ign", ignDefault.ifBlank { "SOLDIER" })
                    put("ffUid", "")
                    if (photoUrl != null) put("photoUrl", photoUrl)
                    put("totalKills", 0L)
                    put("totalWins", 0L)
                    put("totalMatches", 0L)
                    put("totalEarnings", 0.0)
                    put("rankPoints", 0L)
                    put("updatedAt", FieldValue.serverTimestamp())
                }

                val batch = db.batch()
                batch.set(userRef, payload)
                batch.set(db.collection("leaderboard").document(uid), lbPayload)
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        ign: String,
        ffUid: String,
        upiHandle: String?,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val cleanDisplay = displayName.trim().take(60)
            val cleanIgn = ign.trim().take(32)
            val cleanFfUid = ffUid.trim().filter { it.isDigit() }.take(20)
            val cleanUpi = upiHandle?.trim()?.take(80)?.ifBlank { null }

            require(cleanDisplay.isNotEmpty()) { "Display name cannot be empty." }
            require(cleanIgn.isNotEmpty()) { "In-game name (IGN) cannot be empty." }

            val userUpdates = mutableMapOf<String, Any>(
                "displayName" to cleanDisplay,
                "ign" to cleanIgn,
                "ffUid" to cleanFfUid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanUpi != null) userUpdates["upiHandle"] = cleanUpi

            val lbUpdates = mapOf(
                "ign" to cleanIgn,
                "ffUid" to cleanFfUid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.update(db.collection("users").document(uid), userUpdates)
            batch.update(db.collection("leaderboard").document(uid), lbUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- LEADERBOARD ---

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .whereGreaterThanOrEqualTo("rankPoints", 0)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(LeaderboardEntry::class.java, estimate)
                    .sortedWith(
                        compareByDescending<LeaderboardEntry> { it.rankPoints }
                            .thenByDescending { it.totalKills }
                            .thenByDescending { it.totalWins }
                    )
            }
            .logAndRethrow(userId, OperationType.LIST, "leaderboard")

    // --- TOURNAMENTS ---

    fun observeTournaments(userId: String): Flow<List<Tournament>> =
        db.collection("tournaments")
            .whereIn("status", listOf("UPCOMING", "LIVE", "COMPLETED", "CANCELLED"))
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Tournament::class.java, estimate)
                    .sortedWith(
                        compareBy<Tournament> {
                            when (it.status) {
                                "LIVE" -> 0
                                "UPCOMING" -> 1
                                "COMPLETED" -> 2
                                else -> 3
                            }
                        }.thenBy { it.scheduleTimeMs }
                    )
            }
            .logAndRethrow(userId, OperationType.LIST, "tournaments")

    fun observeRoomInfo(userId: String, tournamentId: String): Flow<RoomInfo?> =
        db.collection("tournaments").document(tournamentId)
            .collection("room_info").document("credentials")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) snapshot.toObject(RoomInfo::class.java, estimate) else null
            }
            .catch { error ->
                val firestoreError = error.extractFirestoreError()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    emit(null)
                } else {
                    if (firestoreError != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError, OperationType.GET, "tournaments/$tournamentId/room_info/credentials")
                    }
                    emit(null)
                }
            }

    // --- REGISTRATIONS ---

    fun observeMyRegistrations(userId: String): Flow<List<Registration>> =
        db.collection("registrations")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Registration::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrow(userId, OperationType.LIST, "registrations")

    fun observeAllRegistrations(adminUid: String): Flow<List<Registration>> =
        db.collection("registrations")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Registration::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrow(adminUid, OperationType.LIST, "registrations")

    suspend fun registerForTournament(
        tournament: Tournament,
        ign: String,
        ffUid: String,
        teamName: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val regId = "${tournament.id}_${uid ?: "anon"}"
        val path = "registrations/$regId"
        return try {
            val currentUid = requireUserId()
            require(tournament.id.isNotBlank()) { "Invalid tournament." }
            require(tournament.status == "UPCOMING") { "Registration is closed for this match." }
            require(tournament.filledSlots < tournament.maxSlots) { "All slots are full." }

            val cleanIgn = ign.trim().take(32)
            val cleanFfUid = ffUid.trim().filter { it.isDigit() }.take(20)
            val cleanTeam = teamName.trim().take(40)
            require(cleanIgn.isNotEmpty()) { "Enter your Free Fire In-Game Name." }
            require(cleanFfUid.length >= 5) { "Enter a valid numeric Free Fire UID." }

            val regDocId = "${tournament.id}_$currentUid"
            val regRef = db.collection("registrations").document(regDocId)
            val tourneyRef = db.collection("tournaments").document(tournament.id)

            val existing = regRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("You are already registered for this tournament."))
            }

            val batch = db.batch()
            val regPayload = mapOf(
                "tournamentId" to tournament.id,
                "tournamentTitle" to tournament.title.take(80),
                "userId" to currentUid,
                "ign" to cleanIgn,
                "ffUid" to cleanFfUid,
                "teamName" to cleanTeam,
                "entryFeePaid" to tournament.entryFee,
                "kills" to 0L,
                "placement" to 0L,
                "prizeWon" to 0.0,
                "status" to "REGISTERED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(regRef, regPayload)
            batch.update(
                tourneyRef,
                mapOf(
                    "filledSlots" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (tournament.entryFee > 0.0) {
                val txId = "fee_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                batch.set(
                    db.collection("transactions").document(txId),
                    mapOf(
                        "userId" to currentUid,
                        "userIgn" to cleanIgn,
                        "type" to "ENTRY_FEE",
                        "amount" to tournament.entryFee,
                        "status" to "PENDING",
                        "paymentMethod" to "Wallet",
                        "gatewayRef" to "SLOT_${tournament.id.take(24)}",
                        "note" to "Entry fee for ${tournament.title.take(60)}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- TRANSACTIONS / WALLET ---

    fun observeMyTransactions(userId: String): Flow<List<WalletTransaction>> =
        db.collection("transactions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WalletTransaction::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrow(userId, OperationType.LIST, "transactions")

    fun observeAllTransactions(adminUid: String): Flow<List<WalletTransaction>> =
        db.collection("transactions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WalletTransaction::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrow(adminUid, OperationType.LIST, "transactions")

    suspend fun createTransactionRequest(
        userIgn: String,
        type: String,
        amount: Double,
        paymentMethod: String,
        payoutDestination: String?,
        gatewayRef: String,
        note: String,
    ): Result<Unit> {
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val path = "transactions/$txId"
        return try {
            val uid = requireUserId()
            require(amount > 0.0 && amount <= 100000.0) { "Amount must be between ₹1 and ₹1,00,000." }
            require(type in listOf("DEPOSIT", "WITHDRAWAL", "AD_REWARD")) { "Unsupported request type." }
            val safeAmount = if (type == "AD_REWARD") amount.coerceAtMost(5.0) else amount

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("userIgn", userIgn.trim().take(32))
                put("type", type)
                put("amount", safeAmount)
                put("status", "PENDING")
                put("paymentMethod", paymentMethod.trim().take(40))
                val cleanDest = payoutDestination?.trim()?.take(100)?.ifBlank { null }
                if (cleanDest != null) put("payoutDestination", cleanDest)
                put("gatewayRef", gatewayRef.trim().take(80))
                put("note", note.trim().take(240))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("transactions").document(txId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- APP CONFIG ---

    fun observeAppConfig(userId: String): Flow<AppConfig> =
        db.collection("app_config").document("settings")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(AppConfig::class.java, estimate) ?: AppConfig()
                } else {
                    AppConfig()
                }
            }
            .catch { error ->
                val firestoreError = error.extractFirestoreError()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError, OperationType.GET, "app_config/settings")
                }
                emit(AppConfig())
            }

    // --- AD METRICS ---

    fun observeAdMetrics(adminUid: String): Flow<AdMetrics> =
        db.collection("ad_metrics").document("global")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(AdMetrics::class.java, estimate) ?: AdMetrics()
                } else {
                    AdMetrics()
                }
            }
            .catch { error ->
                val firestoreError = error.extractFirestoreError()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError != null && auth.currentUser?.uid == adminUid) {
                    handleFirestoreError(firestoreError, OperationType.GET, "ad_metrics/global")
                }
                emit(AdMetrics())
            }

    suspend fun recordAdImpression(format: AdFormat): Result<Unit> {
        val field = when (format) {
            AdFormat.BANNER -> "bannerImpressions"
            AdFormat.APP_OPEN -> "appOpenImpressions"
            AdFormat.INTERSTITIAL -> "interstitialImpressions"
            AdFormat.REWARDED -> "rewardedImpressions"
        }
        return try {
            if (auth.currentUser == null) return Result.success(Unit)
            db.collection("ad_metrics").document("global")
                .update(
                    mapOf(
                        field to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Silently ignore if global counter doc is not initialized yet or network is offline
            Result.success(Unit)
        }
    }

    suspend fun resetAdMetrics(): Result<Unit> {
        val path = "ad_metrics/global"
        return try {
            requireUserId()
            db.collection("ad_metrics").document("global")
                .set(
                    mapOf(
                        "bannerImpressions" to 0L,
                        "appOpenImpressions" to 0L,
                        "interstitialImpressions" to 0L,
                        "rewardedImpressions" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- DIRECT SPONSOR ADS ---

    fun observeSponsors(userId: String): Flow<List<SponsorAd>> =
        db.collection("sponsors")
            .whereIn("active", listOf(true, false))
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SponsorAd::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fe = error.extractFirestoreError()
                if (fe == null && error is CancellationException) throw error
                if (fe != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(fe, OperationType.LIST, "sponsors")
                }
                emit(emptyList())
            }

    suspend fun saveSponsor(sponsor: SponsorAd): Result<Unit> {
        val isNew = sponsor.id.isBlank()
        val docId = if (isNew) "sp_${UUID.randomUUID().toString().replace("-", "").take(14)}" else sponsor.id
        val path = "sponsors/$docId"
        return try {
            requireUserId()
            val cleanTitle = sponsor.title.trim().take(60)
            val cleanUrl = sponsor.targetUrl.trim().take(300)
            require(cleanTitle.length >= 2) { "Sponsor name must be at least 2 characters." }
            require(cleanUrl.isEmpty() || cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
                "Target link must start with https:// or http://"
            }
            val docRef = db.collection("sponsors").document(docId)
            if (isNew) {
                docRef.set(
                    mapOf(
                        "title" to cleanTitle,
                        "subtitle" to sponsor.subtitle.trim().take(140),
                        "targetUrl" to cleanUrl,
                        "ctaLabel" to sponsor.ctaLabel.trim().ifBlank { "VISIT" }.take(24),
                        "feeReceivedInr" to sponsor.feeReceivedInr.coerceIn(0.0, 1000000.0),
                        "active" to sponsor.active,
                        "impressions" to 0L,
                        "clicks" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "subtitle" to sponsor.subtitle.trim().take(140),
                        "targetUrl" to cleanUrl,
                        "ctaLabel" to sponsor.ctaLabel.trim().ifBlank { "VISIT" }.take(24),
                        "feeReceivedInr" to sponsor.feeReceivedInr.coerceIn(0.0, 1000000.0),
                        "active" to sponsor.active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSponsor(sponsorId: String): Result<Unit> {
        val path = "sponsors/$sponsorId"
        return try {
            requireUserId()
            db.collection("sponsors").document(sponsorId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordSponsorEvent(sponsorId: String, isClick: Boolean): Result<Unit> {
        val field = if (isClick) "clicks" else "impressions"
        return try {
            if (auth.currentUser == null || sponsorId.isBlank()) return Result.success(Unit)
            db.collection("sponsors").document(sponsorId)
                .update(
                    mapOf(
                        field to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    // --- ADMIN OPERATIONS ---

    suspend fun saveTournament(tournament: Tournament): Result<String> {
        val isNew = tournament.id.isBlank()
        val docId = if (isNew) "t_${UUID.randomUUID().toString().replace("-", "").take(14)}" else tournament.id
        val path = "tournaments/$docId"
        return try {
            val adminUid = requireUserId()
            require(tournament.title.trim().length in 3..80) { "Title must be 3 to 80 characters." }
            require(tournament.maxSlots in 2..100) { "Max slots must be between 2 and 100." }
            require(tournament.entryFee in 0.0..10000.0) { "Entry fee out of allowed bounds." }
            require(tournament.prizePool in 0.0..1000000.0) { "Prize pool out of allowed bounds." }

            val docRef = db.collection("tournaments").document(docId)
            val safeMode = if (tournament.mode in listOf("SOLO", "DUO", "SQUAD", "CS")) tournament.mode else "SQUAD"
            val safeMap = if (tournament.mapName in ALLOWED_MAPS) tournament.mapName else "Bermuda"
            val safeStatus = if (tournament.status in listOf("UPCOMING", "LIVE", "COMPLETED", "CANCELLED")) tournament.status else "UPCOMING"
            val safeBanner = if (tournament.bannerKey in ALLOWED_BANNERS) tournament.bannerKey else "bermuda"

            if (isNew) {
                docRef.set(
                    mapOf(
                        "title" to tournament.title.trim().take(80),
                        "mode" to safeMode,
                        "mapName" to safeMap,
                        "status" to safeStatus,
                        "entryFee" to tournament.entryFee,
                        "prizePool" to tournament.prizePool,
                        "perKillPrize" to tournament.perKillPrize,
                        "maxSlots" to tournament.maxSlots,
                        "filledSlots" to tournament.filledSlots.coerceIn(0L, tournament.maxSlots),
                        "scheduleTimeMs" to tournament.scheduleTimeMs.coerceAtLeast(1L),
                        "bannerKey" to safeBanner,
                        "rulesText" to tournament.rulesText.trim().take(1000),
                        "featured" to tournament.featured,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to tournament.title.trim().take(80),
                        "mode" to safeMode,
                        "mapName" to safeMap,
                        "status" to safeStatus,
                        "entryFee" to tournament.entryFee,
                        "prizePool" to tournament.prizePool,
                        "perKillPrize" to tournament.perKillPrize,
                        "maxSlots" to tournament.maxSlots,
                        "filledSlots" to tournament.filledSlots.coerceIn(0L, tournament.maxSlots),
                        "scheduleTimeMs" to tournament.scheduleTimeMs.coerceAtLeast(1L),
                        "bannerKey" to safeBanner,
                        "rulesText" to tournament.rulesText.trim().take(1000),
                        "featured" to tournament.featured,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTournamentStatus(tournamentId: String, status: String): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            require(status in listOf("UPCOMING", "LIVE", "COMPLETED", "CANCELLED")) { "Invalid status." }
            db.collection("tournaments").document(tournamentId)
                .update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTournament(tournamentId: String): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournamentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRoomInfo(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        serverRegion: String,
    ): Result<Unit> {
        val path = "tournaments/$tournamentId/room_info/credentials"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournamentId)
                .collection("room_info").document("credentials")
                .set(
                    mapOf(
                        "roomId" to roomId.trim().take(40),
                        "roomPassword" to roomPassword.trim().take(40),
                        "serverRegion" to serverRegion.trim().take(40).ifBlank { "India" },
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge()
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRegistrationResult(
        registration: Registration,
        kills: Long,
        placement: Long,
        prizeWon: Double,
        status: String,
    ): Result<Unit> {
        val path = "registrations/${registration.id}"
        return try {
            requireUserId()
            require(kills in 0..100 && placement in 0..100 && prizeWon in 0.0..1000000.0) { "Invalid stats." }
            val safeStatus = if (status in listOf("REGISTERED", "CHECKED_IN", "COMPLETED", "CANCELLED")) status else "COMPLETED"

            val killDelta = kills - registration.kills
            val winDelta = (if (placement == 1L) 1L else 0L) - (if (registration.placement == 1L) 1L else 0L)
            val matchDelta = (if (safeStatus == "COMPLETED") 1L else 0L) - (if (registration.status == "COMPLETED") 1L else 0L)
            val prizeDelta = prizeWon - registration.prizeWon
            val pointDelta = (killDelta * 10L) + (winDelta * 100L) +
                (if (placement in 2L..3L && registration.placement !in 2L..3L) 40L else 0L)

            val batch = db.batch()
            batch.update(
                db.collection("registrations").document(registration.id),
                mapOf(
                    "kills" to kills,
                    "placement" to placement,
                    "prizeWon" to prizeWon,
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("users").document(registration.userId),
                mapOf(
                    "totalKills" to FieldValue.increment(killDelta),
                    "totalWins" to FieldValue.increment(winDelta),
                    "totalMatches" to FieldValue.increment(matchDelta),
                    "totalEarnings" to FieldValue.increment(prizeDelta.coerceAtLeast(0.0)),
                    "walletBalance" to FieldValue.increment(prizeDelta),
                    "rankPoints" to FieldValue.increment(pointDelta),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("leaderboard").document(registration.userId),
                mapOf(
                    "totalKills" to FieldValue.increment(killDelta),
                    "totalWins" to FieldValue.increment(winDelta),
                    "totalMatches" to FieldValue.increment(matchDelta),
                    "totalEarnings" to FieldValue.increment(prizeDelta.coerceAtLeast(0.0)),
                    "rankPoints" to FieldValue.increment(pointDelta),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (prizeDelta > 0.0) {
                val txId = "prize_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                batch.set(
                    db.collection("transactions").document(txId),
                    mapOf(
                        "userId" to registration.userId,
                        "userIgn" to registration.ign.take(32),
                        "type" to "PRIZE_PAYOUT",
                        "amount" to prizeDelta,
                        "status" to "COMPLETED",
                        "paymentMethod" to "Wallet",
                        "gatewayRef" to "PRIZE_${registration.tournamentId.take(20)}",
                        "note" to "Prize for ${registration.tournamentTitle.take(45)} (#$placement, $kills kills)",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun processTransaction(
        tx: WalletTransaction,
        approve: Boolean,
        adminNote: String = "",
    ): Result<Unit> {
        val path = "transactions/${tx.id}"
        return try {
            requireUserId()
            if (tx.status != "PENDING") {
                return Result.failure(IllegalStateException("Transaction already processed."))
            }
            val newStatus = if (approve) "COMPLETED" else "REJECTED"
            val batch = db.batch()
            batch.update(
                db.collection("transactions").document(tx.id),
                mapOf(
                    "status" to newStatus,
                    "note" to (adminNote.trim().ifBlank { tx.note }).take(240),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (approve) {
                val balanceDelta = when (tx.type) {
                    "DEPOSIT", "PRIZE_PAYOUT", "AD_REWARD" -> tx.amount
                    "WITHDRAWAL", "ENTRY_FEE" -> -tx.amount
                    else -> 0.0
                }
                if (balanceDelta != 0.0) {
                    val userSnap = db.collection("users").document(tx.userId).get().await()
                    val currentBal = userSnap.getDouble("walletBalance") ?: 0.0
                    val nextBal = (currentBal + balanceDelta).coerceAtLeast(0.0)
                    batch.update(
                        db.collection("users").document(tx.userId),
                        mapOf(
                            "walletBalance" to nextBal,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleUserBan(userId: String, banned: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireUserId()
            db.collection("users").document(userId)
                .update(mapOf("banned" to banned, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
        val path = "app_config/settings"
        return try {
            requireUserId()
            db.collection("app_config").document("settings")
                .set(
                    mapOf(
                        "gatewayProvider" to config.gatewayProvider.trim().take(40),
                        "adminUpiId" to config.adminUpiId.trim().take(80),
                        "gatewayTestMode" to config.gatewayTestMode,
                        "adsEnabled" to config.adsEnabled,
                        "rewardedAdBonus" to config.rewardedAdBonus.coerceIn(0.0, 50.0),
                        "minWithdrawal" to config.minWithdrawal.coerceIn(1.0, 10000.0),
                        "privacyPolicyUrl" to config.privacyPolicyUrl.trim().take(300),
                        "supportEmail" to config.supportEmail.trim().take(120),
                        "announcementText" to config.announcementText.trim().take(240),
                        "appOpenAdsEnabled" to config.appOpenAdsEnabled,
                        "interstitialAdsEnabled" to config.interstitialAdsEnabled,
                        "bannerAdsEnabled" to config.bannerAdsEnabled,
                        "rewardedAdsEnabled" to config.rewardedAdsEnabled,
                        "interstitialCooldownSec" to config.interstitialCooldownSec.coerceIn(15L, 600L),
                        "appOpenCooldownSec" to config.appOpenCooldownSec.coerceIn(30L, 3600L),
                        "bannerEcpmInr" to config.bannerEcpmInr.coerceIn(0.0, 5000.0),
                        "interstitialEcpmInr" to config.interstitialEcpmInr.coerceIn(0.0, 10000.0),
                        "appOpenEcpmInr" to config.appOpenEcpmInr.coerceIn(0.0, 10000.0),
                        "rewardedEcpmInr" to config.rewardedEcpmInr.coerceIn(0.0, 20000.0),
                        "latestVersionCode" to config.latestVersionCode.coerceIn(0L, 1_000_000L),
                        "latestVersionName" to config.latestVersionName.trim().take(40),
                        "updateApkUrl" to config.updateApkUrl.trim().take(500),
                        "updateNotes" to config.updateNotes.trim().take(500),
                        "forceUpdate" to config.forceUpdate,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterTournaments(): Result<Unit> {
        return try {
            val adminUid = requireUserId()
            val now = System.currentTimeMillis()
            val hour = 3_600_000L
            val templates = listOf(
                Tournament(
                    id = "seed_bermuda_cup",
                    title = "Bermuda Championship Cup",
                    mode = "SQUAD",
                    mapName = "Bermuda",
                    status = "UPCOMING",
                    entryFee = 0.0,
                    prizePool = 5000.0,
                    perKillPrize = 25.0,
                    maxSlots = 48L,
                    filledSlots = 0L,
                    scheduleTimeMs = now + 2 * hour,
                    bannerKey = "hero",
                    rulesText = "Mobile players only. No emulators, hacks, or teaming. Custom Room ID & Password unlock 15 minutes before drop.",
                    featured = true,
                    createdBy = adminUid,
                ),
                Tournament(
                    id = "seed_clash_rush",
                    title = "Clash Squad Night Showdown",
                    mode = "CS",
                    mapName = "Kalahari",
                    status = "LIVE",
                    entryFee = 20.0,
                    prizePool = 1500.0,
                    perKillPrize = 15.0,
                    maxSlots = 16L,
                    filledSlots = 0L,
                    scheduleTimeMs = now + 30 * 60_000L,
                    bannerKey = "clash",
                    rulesText = "4v4 Best of 7 rounds. Standard competitive guns only. Screenshots required for prize claims.",
                    featured = false,
                    createdBy = adminUid,
                ),
                Tournament(
                    id = "seed_purgatory_solo",
                    title = "Purgatory Solo Kill Rush",
                    mode = "SOLO",
                    mapName = "Purgatory",
                    status = "UPCOMING",
                    entryFee = 10.0,
                    prizePool = 1000.0,
                    perKillPrize = 12.0,
                    maxSlots = 48L,
                    filledSlots = 0L,
                    scheduleTimeMs = now + 5 * hour,
                    bannerKey = "bermuda",
                    rulesText = "Every elimination earns ₹12 instant credit upon admin verification. Top 3 earn bonus podium prizes.",
                    featured = false,
                    createdBy = adminUid,
                ),
                Tournament(
                    id = "seed_alpine_duo",
                    title = "Alpine Duo Masters",
                    mode = "DUO",
                    mapName = "Alpine",
                    status = "UPCOMING",
                    entryFee = 30.0,
                    prizePool = 3000.0,
                    perKillPrize = 20.0,
                    maxSlots = 24L,
                    filledSlots = 0L,
                    scheduleTimeMs = now + 18 * hour,
                    bannerKey = "trophy",
                    rulesText = "Check in 10 minutes before match start. Both players must have matching clan/team tags.",
                    featured = false,
                    createdBy = adminUid,
                ),
            )
            val batch = db.batch()
            templates.forEach { t ->
                batch.set(
                    db.collection("tournaments").document(t.id),
                    mapOf(
                        "title" to t.title,
                        "mode" to t.mode,
                        "mapName" to t.mapName,
                        "status" to t.status,
                        "entryFee" to t.entryFee,
                        "prizePool" to t.prizePool,
                        "perKillPrize" to t.perKillPrize,
                        "maxSlots" to t.maxSlots,
                        "filledSlots" to t.filledSlots,
                        "scheduleTimeMs" to t.scheduleTimeMs,
                        "bannerKey" to t.bannerKey,
                        "rulesText" to t.rulesText,
                        "featured" to t.featured,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.set(
                db.collection("app_config").document("settings"),
                mapOf(
                    "gatewayProvider" to "FamPay UPI",
                    "adminUpiId" to "8011783805@fam",
                    "gatewayTestMode" to true,
                    "adsEnabled" to true,
                    "rewardedAdBonus" to 2.0,
                    "minWithdrawal" to 50.0,
                    "privacyPolicyUrl" to "https://teamzgplay.example.com/privacy",
                    "supportEmail" to BOOTSTRAP_ADMIN_EMAIL,
                    "announcementText" to "Season 1 Open Qualifiers are live. Register your squad before slots fill up!",
                    "appOpenAdsEnabled" to true,
                    "interstitialAdsEnabled" to true,
                    "bannerAdsEnabled" to true,
                    "rewardedAdsEnabled" to true,
                    "interstitialCooldownSec" to 45L,
                    "appOpenCooldownSec" to 120L,
                    "bannerEcpmInr" to 25.0,
                    "interstitialEcpmInr" to 120.0,
                    "appOpenEcpmInr" to 150.0,
                    "rewardedEcpmInr" to 220.0,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("ad_metrics").document("global"),
                mapOf(
                    "bannerImpressions" to 0L,
                    "appOpenImpressions" to 0L,
                    "interstitialImpressions" to 0L,
                    "rewardedImpressions" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments")
            Result.failure(e)
        }
    }
}
