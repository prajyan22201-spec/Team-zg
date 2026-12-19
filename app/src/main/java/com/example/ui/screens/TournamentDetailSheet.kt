package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.RoomInfo
import com.example.data.Tournament
import com.example.data.UserProfile
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.components.TournamentBannerImage
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatSchedule
import com.example.ui.components.statusColors
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmberPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentDetailSheet(
    tournament: Tournament,
    userProfile: UserProfile?,
    isRegistered: Boolean,
    roomInfo: RoomInfo?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onRegister: (ign: String, ffUid: String, teamName: String) -> Unit,
    onCopied: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var ign by remember(userProfile) { mutableStateOf(userProfile?.ign ?: "") }
    var ffUid by remember(userProfile) { mutableStateOf(userProfile?.ffUid ?: "") }
    var teamName by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val (statusFg, statusBg) = statusColors(tournament.status)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .clip(RoundedCornerShape(18.dp)),
            ) {
                TournamentBannerImage(
                    bannerKey = tournament.bannerKey,
                    contentDescription = tournament.title,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                1f to ObsidianBg.copy(alpha = 0.88f),
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StatusPill(
                        text = "${tournament.status} • ${tournament.mode} • ${tournament.mapName}",
                        color = statusFg,
                        containerColor = statusBg.copy(alpha = 0.92f),
                        showPulse = tournament.status == "LIVE",
                    )
                    Text(
                        text = tournament.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile("Prize Pool", formatCurrency(tournament.prizePool), ChampionshipGold, modifier = Modifier.weight(1f))
                MetricTile("Per Kill", formatCurrency(tournament.perKillPrize), TacticalEmerald, modifier = Modifier.weight(1f))
                MetricTile(
                    "Entry",
                    if (tournament.entryFee <= 0.0) "FREE" else formatCurrency(tournament.entryFee),
                    EmberPrimary,
                    modifier = Modifier.weight(1f),
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "SCHEDULE & RULES",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                    Text(
                        text = "${formatSchedule(tournament.scheduleTimeMs)} • ${tournament.filledSlots}/${tournament.maxSlots} slots filled",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = tournament.rulesText.ifBlank { "Standard fair-play competitive rules apply. No emulators, scripts, or teaming." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }

            // Gated Room ID & Password Vault
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isRegistered) TacticalEmerald.copy(alpha = 0.08f) else ObsidianElevated,
                border = BorderStroke(1.dp, if (isRegistered) TacticalEmerald.copy(alpha = 0.45f) else ObsidianBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (isRegistered) Icons.Rounded.Key else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (isRegistered) TacticalEmerald else TextMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isRegistered) "CUSTOM ROOM CREDENTIALS" else "ROOM CREDENTIALS LOCKED",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isRegistered) TacticalEmerald else TextSecondary,
                        )
                    }

                    if (!isRegistered) {
                        Text(
                            text = "Register below to unlock the custom room ID and password once posted by the host.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    } else if (roomInfo == null || roomInfo.roomId.isBlank()) {
                        Text(
                            text = "You are registered! The host will publish the Room ID & Password shortly before match drop.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    } else {
                        RoomCredentialRow("ROOM ID", roomInfo.roomId) {
                            clipboard.setText(AnnotatedString(roomInfo.roomId))
                            onCopied("Room ID copied!")
                        }
                        RoomCredentialRow("PASSWORD", roomInfo.roomPassword) {
                            clipboard.setText(AnnotatedString(roomInfo.roomPassword))
                            onCopied("Room Password copied!")
                        }
                        Text(
                            text = "Server: ${roomInfo.serverRegion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    }
                }
            }

            if (isRegistered) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TacticalEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, TacticalEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = TacticalEmerald)
                        Column {
                            Text("SLOT CONFIRMED", style = MaterialTheme.typography.titleLarge, color = TacticalEmerald)
                            Text(
                                "Check the Ranks tab after the match for verified kills & prize payouts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            } else if (tournament.status == "UPCOMING" && tournament.filledSlots < tournament.maxSlots) {
                Text(
                    text = "PLAYER REGISTRATION",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )

                val tfColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmberPrimary,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedLabelColor = EmberPrimary,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = EmberPrimary,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                )
                OutlinedTextField(
                    value = ign,
                    onValueChange = { ign = it; validationError = null },
                    label = { Text("Free Fire In-Game Name (IGN)") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_ign_input"),
                )
                OutlinedTextField(
                    value = ffUid,
                    onValueChange = { ffUid = it.filter(Char::isDigit).take(20); validationError = null },
                    label = { Text("Free Fire UID (numeric)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = tfColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_uid_input"),
                )
                OutlinedTextField(
                    value = teamName,
                    onValueChange = { teamName = it.take(40) },
                    label = { Text("Squad / Team Name (optional)") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                validationError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                if (tournament.entryFee > 0.0) {
                    Text(
                        text = "Entry fee of ${formatCurrency(tournament.entryFee)} will be recorded as a pending wallet debit for host verification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampionshipGold,
                    )
                }

                Button(
                    onClick = {
                        when {
                            ign.trim().isEmpty() -> validationError = "Enter your Free Fire IGN."
                            ffUid.trim().length < 5 -> validationError = "Enter a valid Free Fire UID (5+ digits)."
                            else -> onRegister(ign, ffUid, teamName)
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_register_button"),
                ) {
                    Text(
                        text = if (tournament.entryFee <= 0.0) "LOCK FREE SLOT"
                        else "REGISTER • ${formatCurrency(tournament.entryFee)}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (tournament.filledSlots >= tournament.maxSlots) "All tournament slots are full."
                        else "Registration is closed for ${tournament.status.lowercase()} matches.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun RoomCredentialRow(label: String, value: String, onCopy: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianBg.copy(alpha = 0.7f))
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(value, style = MaterialTheme.typography.labelMedium, color = TacticalEmerald)
        }
        IconButton(onClick = onCopy) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy $label",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
