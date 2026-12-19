package com.example.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.AdMetrics
import com.example.data.AppConfig
import com.example.data.Tournament
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import java.util.Locale

@Composable
fun AdminOverviewSection(
    users: List<UserProfile>,
    tournaments: List<Tournament>,
    transactions: List<WalletTransaction>,
    appConfig: AppConfig,
    adMetrics: AdMetrics,
    onNavigate: (AdminDestination) -> Unit,
) {
    val activeMatches = tournaments.count { it.status == "LIVE" || it.status == "UPCOMING" }
    val liveMatches = tournaments.count { it.status == "LIVE" }
    val pendingPayouts = transactions.count { it.status == "PENDING" && it.type == "WITHDRAWAL" }
    val allPending = transactions.count { it.status == "PENDING" }
    val completedPayouts = transactions.count {
        it.status == "COMPLETED" && (it.type == "WITHDRAWAL" || it.type == "PRIZE_PAYOUT")
    }
    val totalMaps = tournaments.map { it.mapName }.distinct().size.coerceAtLeast(1)
    val activePromos = if (appConfig.announcementText.isNotBlank()) 1 else 0
    val totalImpressions = adMetrics.bannerImpressions +
        adMetrics.appOpenImpressions +
        adMetrics.interstitialImpressions +
        adMetrics.rewardedImpressions
    val estimatedInr =
        (adMetrics.bannerImpressions * (appConfig.bannerEcpmInr / 1000.0)) +
            (adMetrics.appOpenImpressions * (appConfig.appOpenEcpmInr / 1000.0)) +
            (adMetrics.interstitialImpressions * (appConfig.interstitialEcpmInr / 1000.0)) +
            (adMetrics.rewardedImpressions * (appConfig.rewardedEcpmInr / 1000.0))

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AdminKpiCard(
            label = "Total Players",
            value = users.size.toString(),
            subtitle = if (users.any { it.banned }) "${users.count { it.banned }} suspended" else "Tap to manage players",
            watermarkIcon = Icons.Rounded.Groups,
            gradientStart = AdminColors.BlueStart,
            gradientEnd = AdminColors.BlueEnd,
            onClick = { onNavigate(AdminDestination.PLAYERS) },
            testTag = "admin_kpi_players",
        )

        AdminKpiCard(
            label = "Active Matches",
            value = activeMatches.toString(),
            subtitle = if (liveMatches > 0) "$liveMatches live right now" else "${tournaments.size} total scheduled",
            watermarkIcon = Icons.Rounded.SportsEsports,
            gradientStart = AdminColors.PurpleStart,
            gradientEnd = AdminColors.PurpleEnd,
            onClick = { onNavigate(AdminDestination.TOURNAMENTS) },
            testTag = "admin_kpi_active_matches",
        )

        AdminKpiCard(
            label = "Pending Payouts",
            value = pendingPayouts.toString(),
            subtitle = if (allPending > pendingPayouts) "$allPending total pending requests" else "Awaiting withdrawal approval",
            watermarkIcon = Icons.Rounded.Payments,
            gradientStart = AdminColors.OrangeStart,
            gradientEnd = AdminColors.OrangeEnd,
            onClick = { onNavigate(AdminDestination.WITHDRAWALS) },
            testTag = "admin_kpi_pending_payouts",
        )

        AdminKpiCard(
            label = "Completed Payouts",
            value = completedPayouts.toString(),
            subtitle = "Withdrawals & prizes settled",
            watermarkIcon = Icons.Rounded.CheckCircle,
            gradientStart = AdminColors.GreenStart,
            gradientEnd = AdminColors.GreenEnd,
            onClick = { onNavigate(AdminDestination.TXN_HISTORY) },
            testTag = "admin_kpi_completed_payouts",
        )

        AdminKpiCard(
            label = "Total Games",
            value = tournaments.size.toString(),
            subtitle = "$totalMaps arena maps active",
            watermarkIcon = Icons.Rounded.VideogameAsset,
            gradientStart = AdminColors.SlateStart,
            gradientEnd = AdminColors.SlateEnd,
            onClick = { onNavigate(AdminDestination.GAME_TITLES) },
            testTag = "admin_kpi_total_games",
        )

        AdminKpiCard(
            label = "Promotions",
            value = activePromos.toString(),
            subtitle = if (activePromos > 0) "Live banner announcement active" else "Tap to post announcement",
            watermarkIcon = Icons.Rounded.Campaign,
            gradientStart = AdminColors.SlateStart,
            gradientEnd = AdminColors.IndigoEnd,
            onClick = { onNavigate(AdminDestination.PROMOTIONS) },
            testTag = "admin_kpi_promotions",
        )

        AdminKpiCard(
            label = "Ad Revenue (Est.)",
            value = String.format(Locale.US, "₹%.2f", estimatedInr),
            subtitle = "$totalImpressions tracked impressions",
            watermarkIcon = Icons.Rounded.PieChart,
            gradientStart = AdminColors.TealStart,
            gradientEnd = AdminColors.TealEnd,
            onClick = { onNavigate(AdminDestination.ANALYTICS) },
            testTag = "admin_kpi_ad_revenue",
        )
    }
}
