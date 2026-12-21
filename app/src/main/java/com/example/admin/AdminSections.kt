package com.example.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ads.AdManager
import com.example.data.ALLOWED_MAPS
import com.example.data.AppConfig
import com.example.data.LeaderboardEntry
import com.example.data.SponsorAd
import com.example.data.Tournament
import com.example.data.WalletTransaction
import com.example.update.DEFAULT_UPDATE_APK_URL
import com.example.ui.components.formatCurrency

@Composable
fun AdminGameTitlesSection(
    tournaments: List<Tournament>,
    onCreateMatch: () -> Unit,
    onSeedStarters: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdminLightCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.VideogameAsset, contentDescription = null, tint = AdminColors.PurpleStart)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "ARENA MAPS & MODES",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminColors.TextDark,
                        )
                        Text(
                            "Live tournament coverage across ${ALLOWED_MAPS.size} supported Free Fire maps",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminColors.TextMuted,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCreateMatch,
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.BlueStart),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_games_new_match_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" NEW MATCH", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onSeedStarters,
                        border = BorderStroke(1.dp, AdminColors.PurpleStart),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminColors.PurpleStart),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("SEED STARTERS", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        ALLOWED_MAPS.forEach { mapName ->
            val mapMatches = tournaments.filter { it.mapName.equals(mapName, ignoreCase = true) }
            val activeCount = mapMatches.count { it.status == "LIVE" || it.status == "UPCOMING" }
            val totalPrize = mapMatches.sumOf { it.prizePool }
            val filled = mapMatches.sumOf { it.filledSlots }
            val max = mapMatches.sumOf { it.maxSlots }

            AdminLightCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (activeCount > 0) AdminColors.AccentPurpleBg else AdminColors.CardElevated
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideogameAsset,
                            contentDescription = null,
                            tint = if (activeCount > 0) AdminColors.PurpleStart else AdminColors.TextMuted,
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = mapName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminColors.TextDark,
                        )
                        Text(
                            text = "${mapMatches.size} matches • $filled/$max slots • Prize ${formatCurrency(totalPrize)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminColors.TextMuted,
                        )
                    }
                    AdminStatusChip(
                        text = if (activeCount > 0) "$activeCount ACTIVE" else "IDLE",
                        fgColor = if (activeCount > 0) AdminColors.SuccessText else AdminColors.TextMuted,
                        bgColor = if (activeCount > 0) AdminColors.SuccessBg else AdminColors.CardElevated,
                    )
                }
            }
        }
    }
}

@Composable
fun AdminPromotionsSection(
    appConfig: AppConfig,
    tournaments: List<Tournament>,
    sponsors: List<SponsorAd>,
    onSaveAppConfig: (AppConfig) -> Unit,
    onToggleFeatured: (Tournament) -> Unit,
    onSaveSponsor: (SponsorAd, () -> Unit) -> Unit,
    onDeleteSponsor: (String) -> Unit,
) {
    var announcement by remember(appConfig) { mutableStateOf(appConfig.announcementText) }
    val tfColors = adminTextFieldColors()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AdminDirectSponsorsCard(
            sponsors = sponsors,
            adminUpiId = appConfig.adminUpiId.ifBlank { "8011783805@fam" },
            onSaveSponsor = onSaveSponsor,
            onDeleteSponsor = onDeleteSponsor,
        )

        AdminLightCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = AdminColors.OrangeStart)
                    Text(
                        "ARENA ANNOUNCEMENT BANNER",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AdminColors.TextDark,
                    )
                }
                Text(
                    "Displayed to all players at the top of the Arena screen in real time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminColors.TextMuted,
                )
                OutlinedTextField(
                    value = announcement,
                    onValueChange = { announcement = it.take(240) },
                    label = { Text("Announcement Message") },
                    colors = tfColors,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onSaveAppConfig(appConfig.copy(announcementText = announcement.trim())) },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.OrangeStart),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_save_announcement_button"),
                ) {
                    Text("PUBLISH ANNOUNCEMENT", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Text(
            "FEATURED TOURNAMENTS",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = AdminColors.TextMuted,
            modifier = Modifier.padding(top = 4.dp, start = 4.dp),
        )

        if (tournaments.isEmpty()) {
            AdminEmptyState(
                icon = Icons.Rounded.Star,
                title = "No tournaments yet",
                subtitle = "Create a tournament to promote it in the hero banner.",
            )
        } else {
            tournaments.forEach { t ->
                AdminLightCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                t.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AdminColors.TextDark,
                            )
                            Text(
                                "${t.mode} • ${t.mapName} • Prize ${formatCurrency(t.prizePool)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminColors.TextMuted,
                            )
                        }
                        Switch(
                            checked = t.featured,
                            onCheckedChange = { onToggleFeatured(t.copy(featured = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = AdminColors.OrangeStart),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminLeaderboardsSection(
    leaderboard: List<LeaderboardEntry>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (leaderboard.isEmpty()) {
            AdminEmptyState(
                icon = Icons.Rounded.Leaderboard,
                title = "No ranked players yet",
                subtitle = "Post match results to populate the global leaderboard.",
            )
        } else {
            leaderboard.forEachIndexed { index, entry ->
                val rank = index + 1
                val badgeBg = when (rank) {
                    1 -> Color(0xFFFEF3C7)
                    2 -> Color(0xFFE2E8F0)
                    3 -> Color(0xFFFFEDD5)
                    else -> AdminColors.CardElevated
                }
                val badgeFg = when (rank) {
                    1 -> Color(0xFFB45309)
                    2 -> Color(0xFF475569)
                    3 -> Color(0xFFC2410C)
                    else -> AdminColors.TextMuted
                }

                AdminLightCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(badgeBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "#$rank",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = badgeFg,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.ign.ifBlank { "Player" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AdminColors.TextDark,
                            )
                            Text(
                                text = "UID ${entry.ffUid.ifBlank { "-" }} • ${entry.totalKills}K • ${entry.totalWins}W • ${entry.totalMatches}M",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminColors.TextMuted,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${entry.rankPoints} PTS",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = AdminColors.BlueStart,
                            )
                            Text(
                                text = formatCurrency(entry.totalEarnings),
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminColors.SuccessText,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminTransactionsSection(
    transactions: List<WalletTransaction>,
    mode: TxnFilterMode,
    onProcessTransaction: (WalletTransaction, Boolean) -> Unit,
) {
    var statusFilter by remember(mode) { mutableStateOf("ALL") }

    val baseList = remember(transactions, mode) {
        when (mode) {
            TxnFilterMode.ALL -> transactions
            TxnFilterMode.WITHDRAWALS -> transactions.filter { it.type == "WITHDRAWAL" }
            TxnFilterMode.DEPOSITS -> transactions.filter { it.type == "DEPOSIT" || it.type == "AD_REWARD" }
        }
    }
    val filtered = remember(baseList, statusFilter) {
        if (statusFilter == "ALL") baseList else baseList.filter { it.status == statusFilter }
    }
    val pendingTotal = baseList.filter { it.status == "PENDING" }.sumOf { it.amount }
    val completedTotal = baseList.filter { it.status == "COMPLETED" }.sumOf { it.amount }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Compact gradient summary header
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AdminColors.WarningBg,
                border = BorderStroke(1.dp, AdminColors.OrangeEnd.copy(alpha = 0.35f)),
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("PENDING", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AdminColors.WarningText)
                    Text(formatCurrency(pendingTotal), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = AdminColors.WarningText)
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AdminColors.SuccessBg,
                border = BorderStroke(1.dp, AdminColors.GreenEnd.copy(alpha = 0.35f)),
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("SETTLED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AdminColors.SuccessText)
                    Text(formatCurrency(completedTotal), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = AdminColors.SuccessText)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ALL", "PENDING", "COMPLETED", "REJECTED").forEach { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = st },
                    label = { Text(st, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AdminColors.BlueStart,
                        selectedLabelColor = Color.White,
                        containerColor = AdminColors.CardBg,
                        labelColor = AdminColors.TextBody,
                    ),
                )
            }
        }

        if (filtered.isEmpty()) {
            val (emptyIcon, emptyTitle) = when (mode) {
                TxnFilterMode.WITHDRAWALS -> Icons.Rounded.AccountBalance to "No withdrawals found"
                TxnFilterMode.DEPOSITS -> Icons.Rounded.AccountBalanceWallet to "No deposits found"
                TxnFilterMode.ALL -> Icons.Rounded.History to "No transactions yet"
            }
            AdminEmptyState(
                icon = emptyIcon,
                title = emptyTitle,
                subtitle = "Requests matching the selected filter will appear here.",
            )
        } else {
            filtered.forEach { tx ->
                val (fg, bg) = adminStatusPalette(tx.status)
                AdminLightCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${tx.type.replace("_", " ")} • ${formatCurrency(tx.amount)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = AdminColors.TextDark,
                                )
                                Text(
                                    "${tx.userIgn.ifBlank { tx.userId.take(8) }} • ${tx.paymentMethod} • ${tx.gatewayRef}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AdminColors.TextMuted,
                                )
                                if (!tx.payoutDestination.isNullOrBlank()) {
                                    Text(
                                        "Payout to: ${tx.payoutDestination}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = AdminColors.SuccessText,
                                    )
                                }
                            }
                            AdminStatusChip(tx.status, fg, bg)
                        }
                        if (tx.status == "PENDING") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onProcessTransaction(tx, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GreenStart),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Text("APPROVE", style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = { onProcessTransaction(tx, false) },
                                    border = BorderStroke(1.dp, AdminColors.DangerText),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminColors.DangerText),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Text("REJECT", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSettingsChecklistSection(
    appConfig: AppConfig,
    onSaveAppConfig: (AppConfig) -> Unit,
) {
    var provider by remember(appConfig) { mutableStateOf(appConfig.gatewayProvider) }
    var adminUpiId by remember(appConfig) { mutableStateOf(appConfig.adminUpiId.ifBlank { "8011783805@fam" }) }
    var testMode by remember(appConfig) { mutableStateOf(appConfig.gatewayTestMode) }
    var adsEnabled by remember(appConfig) { mutableStateOf(appConfig.adsEnabled) }
    var adBonus by remember(appConfig) { mutableStateOf(appConfig.rewardedAdBonus.toString()) }
    var minWd by remember(appConfig) { mutableStateOf(appConfig.minWithdrawal.toString()) }
    var privacyUrl by remember(appConfig) { mutableStateOf(appConfig.privacyPolicyUrl) }
    var announcement by remember(appConfig) { mutableStateOf(appConfig.announcementText) }
    var latestVersionCode by remember(appConfig) { mutableStateOf(appConfig.latestVersionCode.toString()) }
    var latestVersionName by remember(appConfig) { mutableStateOf(appConfig.latestVersionName) }
    var updateApkUrl by remember(appConfig) { mutableStateOf(appConfig.updateApkUrl.ifBlank { DEFAULT_UPDATE_APK_URL }) }
    var updateNotes by remember(appConfig) { mutableStateOf(appConfig.updateNotes) }
    var forceUpdate by remember(appConfig) { mutableStateOf(appConfig.forceUpdate) }
    val tfColors = adminTextFieldColors()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdminLightCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "MONETIZATION & GATEWAY SETTINGS",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminColors.TextDark,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Enable Google AdMob Ads", color = AdminColors.TextDark, style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = adsEnabled,
                        onCheckedChange = { adsEnabled = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = AdminColors.GreenStart),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Payment Verification Mode", color = AdminColors.TextDark, style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = testMode,
                        onCheckedChange = { testMode = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = AdminColors.OrangeEnd),
                    )
                }
                OutlinedTextField(
                    value = provider,
                    onValueChange = { provider = it.take(40) },
                    label = { Text("Payment Provider (FamPay UPI)") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = adminUpiId,
                    onValueChange = { adminUpiId = it.take(80) },
                    label = { Text("FamPay / Admin UPI ID") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_upi_id_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = adBonus,
                        onValueChange = { adBonus = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Ad Reward ₹") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = minWd,
                        onValueChange = { minWd = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Min Withdraw ₹") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = privacyUrl,
                    onValueChange = { privacyUrl = it.take(300) },
                    label = { Text("Privacy Policy URL") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = announcement,
                    onValueChange = { announcement = it.take(240) },
                    label = { Text("Arena Announcement Banner") },
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onSaveAppConfig(
                            appConfig.copy(
                                gatewayProvider = provider,
                                adminUpiId = adminUpiId.trim().ifBlank { "8011783805@fam" },
                                gatewayTestMode = testMode,
                                adsEnabled = adsEnabled,
                                rewardedAdBonus = (adBonus.toDoubleOrNull() ?: 2.0).coerceIn(0.0, 50.0),
                                minWithdrawal = (minWd.toDoubleOrNull() ?: 50.0).coerceIn(1.0, 10000.0),
                                privacyPolicyUrl = privacyUrl,
                                announcementText = announcement,
                                latestVersionCode = (latestVersionCode.toLongOrNull() ?: 0L).coerceIn(0L, 1_000_000L),
                                latestVersionName = latestVersionName.trim().take(40),
                                updateApkUrl = updateApkUrl.trim().take(500),
                                updateNotes = updateNotes.trim().take(500),
                                forceUpdate = forceUpdate,
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.BlueStart),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_save_platform_settings"),
                ) {
                    Text("SAVE PLATFORM SETTINGS", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        AdminLightCard(borderColor = AdminColors.BlueStart.copy(alpha = 0.45f)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "IN-APP UPDATE (DIRECT APK OTA)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminColors.BlueStart,
                )
                Text(
                    "Current installed app: v${com.example.update.AppUpdateManager.currentVersionName()} (Build ${com.example.update.AppUpdateManager.currentVersionCode()}). Only set Version Code higher AFTER building an APK with that higher versionCode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminColors.TextMuted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latestVersionCode,
                        onValueChange = { latestVersionCode = it.filter(Char::isDigit).take(6) },
                        label = { Text("Version Code") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_update_code_input"),
                    )
                    OutlinedTextField(
                        value = latestVersionName,
                        onValueChange = { latestVersionName = it.take(24) },
                        label = { Text("Version Name") },
                        placeholder = { Text("e.g. 1.2") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_update_name_input"),
                    )
                }
                OutlinedTextField(
                    value = updateApkUrl,
                    onValueChange = { updateApkUrl = it.take(500) },
                    label = { Text("Direct HTTPS APK URL") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = updateNotes,
                    onValueChange = { updateNotes = it.take(500) },
                    label = { Text("Release Notes (What's New)") },
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Force Update (hide Later button)", color = AdminColors.TextDark, style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = forceUpdate,
                        onCheckedChange = { forceUpdate = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = AdminColors.OrangeEnd),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSaveAppConfig(
                                appConfig.copy(
                                    gatewayProvider = provider,
                                    adminUpiId = adminUpiId.trim().ifBlank { "8011783805@fam" },
                                    gatewayTestMode = testMode,
                                    adsEnabled = adsEnabled,
                                    rewardedAdBonus = (adBonus.toDoubleOrNull() ?: 2.0).coerceIn(0.0, 50.0),
                                    minWithdrawal = (minWd.toDoubleOrNull() ?: 50.0).coerceIn(1.0, 10000.0),
                                    privacyPolicyUrl = privacyUrl,
                                    announcementText = announcement,
                                    latestVersionCode = (latestVersionCode.toLongOrNull() ?: 0L).coerceIn(0L, 1_000_000L),
                                    latestVersionName = latestVersionName.trim().take(40),
                                    updateApkUrl = updateApkUrl.trim().take(500),
                                    updateNotes = updateNotes.trim().take(500),
                                    forceUpdate = forceUpdate,
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.BlueStart),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_publish_update_button"),
                    ) {
                        Text("PUBLISH UPDATE", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = {
                            latestVersionCode = "0"
                            forceUpdate = false
                            onSaveAppConfig(
                                appConfig.copy(
                                    gatewayProvider = provider,
                                    adminUpiId = adminUpiId.trim().ifBlank { "8011783805@fam" },
                                    gatewayTestMode = testMode,
                                    adsEnabled = adsEnabled,
                                    rewardedAdBonus = (adBonus.toDoubleOrNull() ?: 2.0).coerceIn(0.0, 50.0),
                                    minWithdrawal = (minWd.toDoubleOrNull() ?: 50.0).coerceIn(1.0, 10000.0),
                                    privacyPolicyUrl = privacyUrl,
                                    announcementText = announcement,
                                    latestVersionCode = 0L,
                                    latestVersionName = "",
                                    updateApkUrl = updateApkUrl.trim().take(500),
                                    updateNotes = "",
                                    forceUpdate = false,
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_disable_update_button"),
                    ) {
                        Text("RESET", color = AdminColors.WarningText, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        AdminLightCard(borderColor = AdminColors.OrangeEnd.copy(alpha = 0.45f)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = AdminColors.WarningText)
                    Text(
                        "GOOGLE PLAY LAUNCH CHECKLIST",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AdminColors.WarningText,
                    )
                }
                AdminChecklistRow("Custom adaptive icon & unique package ID configured", done = true)
                AdminChecklistRow("Zero broad storage/media permissions requested", done = true)
                AdminChecklistRow("Non-affiliation disclaimer shown on Auth & Profile", done = true)
                AdminChecklistRow("Replace AdMob Test IDs in Secrets before production", done = !AdManager.isUsingTestIds())
                AdminChecklistRow(
                    "Host Privacy Policy URL & publish app-ads.txt",
                    done = appConfig.privacyPolicyUrl.startsWith("https://") && !appConfig.privacyPolicyUrl.contains("example.com"),
                )
                AdminChecklistRow("Connect Razorpay/Stripe HTTPS server webhook in Secrets", done = false)
                AdminChecklistRow("Review Play Real-Money Gaming & country eligibility policy", done = false)
            }
        }
    }
}

@Composable
private fun AdminChecklistRow(text: String, done: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = if (done) "Ready" else "Pending",
            tint = if (done) AdminColors.GreenStart else AdminColors.TextMuted.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (done) AdminColors.TextDark else AdminColors.TextMuted,
        )
    }
}
