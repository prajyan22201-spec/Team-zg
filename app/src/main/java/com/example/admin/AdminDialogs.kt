package com.example.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ALLOWED_BANNERS
import com.example.data.ALLOWED_MAPS
import com.example.data.Registration
import com.example.data.Tournament
import com.example.ui.theme.EmberPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TournamentEditorDialog(
    initial: Tournament?,
    onDismiss: () -> Unit,
    onSave: (Tournament) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var mode by remember { mutableStateOf(initial?.mode ?: "SQUAD") }
    var mapName by remember { mutableStateOf(initial?.mapName ?: "Bermuda") }
    var bannerKey by remember { mutableStateOf(initial?.bannerKey ?: "bermuda") }
    var entryFee by remember { mutableStateOf((initial?.entryFee ?: 0.0).toString()) }
    var prizePool by remember { mutableStateOf((initial?.prizePool ?: 1000.0).toString()) }
    var perKill by remember { mutableStateOf((initial?.perKillPrize ?: 10.0).toString()) }
    var maxSlots by remember { mutableStateOf((initial?.maxSlots ?: 48L).toString()) }
    var rules by remember { mutableStateOf(initial?.rulesText ?: "Mobile only. No emulators or teaming.") }
    var error by remember { mutableStateOf<String?>(null) }

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberPrimary,
        unfocusedBorderColor = ObsidianBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                if (initial == null) "Create Tournament" else "Edit Tournament",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80); error = null },
                    label = { Text("Tournament Title") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Mode", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SOLO", "DUO", "SQUAD", "CS").forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmberPrimary, selectedLabelColor = TextPrimary),
                        )
                    }
                }
                Text("Map", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    ALLOWED_MAPS.take(3).forEach { mp ->
                        FilterChip(
                            selected = mapName == mp,
                            onClick = { mapName = mp },
                            label = { Text(mp, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmberPrimary, selectedLabelColor = TextPrimary),
                        )
                    }
                }
                Text("Artwork Banner", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ALLOWED_BANNERS.forEach { bk ->
                        FilterChip(
                            selected = bannerKey == bk,
                            onClick = { bannerKey = bk },
                            label = { Text(bk.uppercase(), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmberPrimary, selectedLabelColor = TextPrimary),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = entryFee,
                        onValueChange = { entryFee = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Entry ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = prizePool,
                        onValueChange = { prizePool = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Prize ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = perKill,
                        onValueChange = { perKill = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Per Kill ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = maxSlots,
                        onValueChange = { maxSlots = it.filter(Char::isDigit).take(3) },
                        label = { Text("Max Slots") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = rules,
                    onValueChange = { rules = it.take(1000) },
                    label = { Text("Rules") },
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val slots = maxSlots.toLongOrNull() ?: 48L
                    if (title.trim().length < 3) {
                        error = "Title must be at least 3 characters."
                        return@Button
                    }
                    if (slots !in 2..100) {
                        error = "Slots must be between 2 and 100."
                        return@Button
                    }
                    onSave(
                        (initial ?: Tournament()).copy(
                            title = title.trim(),
                            mode = mode,
                            mapName = mapName,
                            bannerKey = bannerKey,
                            entryFee = entryFee.toDoubleOrNull() ?: 0.0,
                            prizePool = prizePool.toDoubleOrNull() ?: 0.0,
                            perKillPrize = perKill.toDoubleOrNull() ?: 0.0,
                            maxSlots = slots,
                            scheduleTimeMs = initial?.scheduleTimeMs?.takeIf { it > 0 }
                                ?: (System.currentTimeMillis() + 3_600_000L),
                            rulesText = rules.trim(),
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary),
            ) {
                Text("SAVE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        },
    )
}

@Composable
fun RoomCredentialsDialog(
    tournamentTitle: String,
    onDismiss: () -> Unit,
    onSave: (roomId: String, roomPassword: String, region: String) -> Unit,
) {
    var roomId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("India") }

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = TacticalEmerald,
        unfocusedBorderColor = ObsidianBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Publish Room ID • $tournamentTitle", style = MaterialTheme.typography.titleLarge, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = roomId,
                    onValueChange = { roomId = it.take(40) },
                    label = { Text("Custom Room ID") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(40) },
                    label = { Text("Room Password") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = region,
                    onValueChange = { region = it.take(40) },
                    label = { Text("Server Region") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(roomId, password, region) },
                colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = ObsidianBg),
            ) {
                Text("PUBLISH")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        },
    )
}

@Composable
fun MatchResultDialog(
    registration: Registration,
    onDismiss: () -> Unit,
    onSave: (kills: Long, placement: Long, prizeWon: Double, status: String) -> Unit,
) {
    var killsText by remember { mutableStateOf(registration.kills.toString()) }
    var placeText by remember { mutableStateOf(registration.placement.toString()) }
    var prizeText by remember { mutableStateOf(registration.prizeWon.toString()) }

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberPrimary,
        unfocusedBorderColor = ObsidianBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                "Post Result • ${registration.ign}",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(registration.tournamentTitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                OutlinedTextField(
                    value = killsText,
                    onValueChange = { killsText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Verified Kills") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = placeText,
                    onValueChange = { placeText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Final Placement (1 = Win)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = prizeText,
                    onValueChange = { prizeText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Total Prize Won (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        (killsText.toLongOrNull() ?: 0L).coerceIn(0L, 100L),
                        (placeText.toLongOrNull() ?: 0L).coerceIn(0L, 100L),
                        (prizeText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 1000000.0),
                        "COMPLETED",
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary),
            ) {
                Text("DISTRIBUTE PRIZE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        },
    )
}
