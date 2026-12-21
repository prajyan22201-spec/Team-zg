package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val ign: String = "",
    val ffUid: String = "",
    val upiHandle: String? = null,
    val walletBalance: Double = 0.0,
    val role: String = "PLAYER",
    val banned: Boolean = false,
    val totalKills: Long = 0L,
    val totalWins: Long = 0L,
    val totalMatches: Long = 0L,
    val totalEarnings: Double = 0.0,
    val rankPoints: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ign: String = "",
    val ffUid: String = "",
    val photoUrl: String? = null,
    val totalKills: Long = 0L,
    val totalWins: Long = 0L,
    val totalMatches: Long = 0L,
    val totalEarnings: Double = 0.0,
    val rankPoints: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = "SQUAD",
    val mapName: String = "Bermuda",
    val status: String = "UPCOMING",
    val entryFee: Double = 0.0,
    val prizePool: Double = 0.0,
    val perKillPrize: Double = 0.0,
    val maxSlots: Long = 48L,
    val filledSlots: Long = 0L,
    val scheduleTimeMs: Long = 0L,
    val bannerKey: String = "bermuda",
    val rulesText: String = "",
    val featured: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoomInfo(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val serverRegion: String = "India",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Registration(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val userId: String = "",
    val ign: String = "",
    val ffUid: String = "",
    val teamName: String = "",
    val entryFeePaid: Double = 0.0,
    val kills: Long = 0L,
    val placement: Long = 0L,
    val prizeWon: Double = 0.0,
    val status: String = "REGISTERED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userIgn: String = "",
    val type: String = "DEPOSIT",
    val amount: Double = 0.0,
    val status: String = "PENDING",
    val paymentMethod: String = "UPI",
    val payoutDestination: String? = null,
    val gatewayRef: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val gatewayProvider: String = "FamPay UPI",
    val adminUpiId: String = "8011783805@fam",
    val gatewayTestMode: Boolean = true,
    val adsEnabled: Boolean = true,
    val rewardedAdBonus: Double = 2.0,
    val minWithdrawal: Double = 50.0,
    val privacyPolicyUrl: String = "",
    val supportEmail: String = "prajyan22201@gmail.com",
    val announcementText: String = "Season 1 qualifiers open. Register early to lock your slot.",
    val appOpenAdsEnabled: Boolean = true,
    val interstitialAdsEnabled: Boolean = true,
    val bannerAdsEnabled: Boolean = true,
    val rewardedAdsEnabled: Boolean = true,
    val interstitialCooldownSec: Long = 45L,
    val appOpenCooldownSec: Long = 120L,
    val bannerEcpmInr: Double = 25.0,
    val interstitialEcpmInr: Double = 120.0,
    val appOpenEcpmInr: Double = 150.0,
    val rewardedEcpmInr: Double = 220.0,
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val updateApkUrl: String = "",
    val updateNotes: String = "",
    val forceUpdate: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdMetrics(
    @DocumentId val id: String = "",
    val bannerImpressions: Long = 0L,
    val appOpenImpressions: Long = 0L,
    val interstitialImpressions: Long = 0L,
    val rewardedImpressions: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SponsorAd(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val targetUrl: String = "",
    val ctaLabel: String = "VISIT",
    val feeReceivedInr: Double = 0.0,
    val active: Boolean = true,
    val impressions: Long = 0L,
    val clicks: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class TournamentMode(val label: String) {
    SOLO("SOLO"),
    DUO("DUO"),
    SQUAD("SQUAD"),
    CS("CS");

    companion object {
        fun fromRaw(raw: String): TournamentMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SQUAD
    }
}

enum class TournamentStatus(val label: String) {
    UPCOMING("UPCOMING"),
    LIVE("LIVE"),
    COMPLETED("COMPLETED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromRaw(raw: String): TournamentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UPCOMING
    }
}

enum class TransactionType(val label: String) {
    DEPOSIT("Deposit"),
    WITHDRAWAL("Withdrawal"),
    ENTRY_FEE("Entry Fee"),
    PRIZE_PAYOUT("Prize Payout"),
    AD_REWARD("Ad Reward");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEPOSIT
    }
}

enum class TransactionStatus(val label: String) {
    PENDING("Pending"),
    COMPLETED("Completed"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String): TransactionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

const val BOOTSTRAP_ADMIN_EMAIL = "prajyan22201@gmail.com"
val ALLOWED_MAPS = listOf("Bermuda", "Purgatory", "Kalahari", "Alpine", "NeXTerra")
val ALLOWED_BANNERS = listOf("hero", "bermuda", "clash", "trophy")
