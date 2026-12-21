package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserProfile
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.components.formatCurrency
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.EmberPrimary
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.update.AppUpdateManager

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    userEmail: String,
    isAdmin: Boolean,
    isBusy: Boolean,
    isCheckingUpdate: Boolean = false,
    onCheckForUpdates: () -> Unit = {},
    onSaveProfile: (displayName: String, ign: String, ffUid: String, upiHandle: String?) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit,
) {
    var displayName by remember(userProfile) { mutableStateOf(userProfile?.displayName ?: "") }
    var ign by remember(userProfile) { mutableStateOf(userProfile?.ign ?: "") }
    var ffUid by remember(userProfile) { mutableStateOf(userProfile?.ffUid ?: "") }
    var upiHandle by remember(userProfile) { mutableStateOf(userProfile?.upiHandle ?: "") }

    val matches = userProfile?.totalMatches ?: 0L
    val kills = userProfile?.totalKills ?: 0L
    val wins = userProfile?.totalWins ?: 0L
    val kd = if (matches > 0) String.format("%.2f", kills.toDouble() / matches.toDouble()) else "0.00"
    val winRate = if (matches > 0) "${(wins * 100 / matches)}%" else "0%"

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberPrimary,
        unfocusedBorderColor = ObsidianBorder,
        focusedLabelColor = EmberPrimary,
        unfocusedLabelColor = TextSecondary,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                TacticalCard(borderColor = if (isAdmin) TacticalCyan.copy(alpha = 0.6f) else ObsidianBorder) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(EmberPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Person,
                                contentDescription = "Player avatar",
                                tint = EmberPrimary,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = userProfile?.ign?.ifBlank { userProfile.displayName } ?: "Player",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    text = if (isAdmin) "ADMIN" else "PLAYER",
                                    color = if (isAdmin) TacticalCyan else TacticalEmerald,
                                )
                                StatusPill(
                                    text = "${userProfile?.rankPoints ?: 0} PTS",
                                    color = ChampionshipGold,
                                )
                            }
                        }
                    }
                }
            }

            // Career Stats Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CAREER STATISTICS", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Matches", "$matches", TacticalCyan, Icons.Rounded.SportsEsports, Modifier.weight(1f))
                        MetricTile("Kills", "$kills", EmberPrimary, Icons.Rounded.Whatshot, Modifier.weight(1f))
                        MetricTile("K/M Ratio", kd, TacticalEmerald, Icons.Rounded.MilitaryTech, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Wins", "$wins", ChampionshipGold, Icons.Rounded.EmojiEvents, Modifier.weight(1f))
                        MetricTile("Win Rate", winRate, TacticalEmerald, modifier = Modifier.weight(1f))
                        MetricTile("Earnings", formatCurrency(userProfile?.totalEarnings ?: 0.0), ChampionshipGold, modifier = Modifier.weight(1f))
                    }
                }
            }

            // Admin Console Launch Card
            if (isAdmin) {
                item {
                    Surface(
                        onClick = onOpenAdminPanel,
                        shape = RoundedCornerShape(18.dp),
                        color = TacticalCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_admin_panel_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                Icons.Rounded.AdminPanelSettings,
                                contentDescription = "Admin Panel",
                                tint = TacticalCyan,
                                modifier = Modifier.size(30.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LAUNCH ADMIN APP",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TacticalCyan,
                                )
                                Text(
                                    text = "Opens the independent Team ZG Admin console in its own window",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // Profile Settings Form
            item {
                TacticalCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("PLAYER & PAYOUT DETAILS", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(60) },
                            label = { Text("Display Name") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = ign,
                            onValueChange = { ign = it.take(32) },
                            label = { Text("Free Fire In-Game Name (IGN)") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.fillMaxWidth().testTag("profile_ign_input"),
                        )
                        OutlinedTextField(
                            value = ffUid,
                            onValueChange = { ffUid = it.filter(Char::isDigit).take(20) },
                            label = { Text("Free Fire UID") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.fillMaxWidth().testTag("profile_uid_input"),
                        )
                        OutlinedTextField(
                            value = upiHandle,
                            onValueChange = { upiHandle = it.take(80) },
                            label = { Text("Saved UPI ID (for withdrawals)") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = { onSaveProfile(displayName, ign, ffUid, upiHandle.ifBlank { null }) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_save_button"),
                        ) {
                            Text("SAVE PROFILE", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // In-App Direct Update Checker Card
            item {
                TacticalCard(borderColor = FrostCyan.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = "App updates",
                            tint = FrostCyan,
                            modifier = Modifier.size(26.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text("APP UPDATES", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "Installed: v${AppUpdateManager.currentVersionName()} (Build ${AppUpdateManager.currentVersionCode()})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Button(
                            onClick = onCheckForUpdates,
                            enabled = !isCheckingUpdate,
                            colors = ButtonDefaults.buttonColors(containerColor = FrostCyan),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("check_updates_button"),
                        ) {
                            if (isCheckingUpdate) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("CHECK", color = MaterialTheme.colorScheme.background, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Fair Play & Play Store Compliance Disclosure
            item {
                TacticalCard {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            Icons.Rounded.GppGood,
                            contentDescription = null,
                            tint = TacticalEmerald,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Fair Play & Legal", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = stringResource(R.string.disclaimer_non_affiliated) +
                                    " Paid skill contests require players to be 18+ and located in eligible regions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  SIGN OUT", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
