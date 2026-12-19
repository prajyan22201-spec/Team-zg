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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SponsorAd
import com.example.ui.components.formatCurrency
import com.example.ui.theme.EmberPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminDirectSponsorsCard(
    sponsors: List<SponsorAd>,
    adminUpiId: String,
    onSaveSponsor: (SponsorAd, () -> Unit) -> Unit,
    onDeleteSponsor: (String) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingSponsor by remember { mutableStateOf<SponsorAd?>(null) }

    val totalIncome = sponsors.sumOf { it.feeReceivedInr }
    val totalViews = sponsors.sumOf { it.impressions }
    val totalClicks = sponsors.sumOf { it.clicks }
    val activeCount = sponsors.count { it.active }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(AdminColors.OrangeStart, AdminColors.PurpleStart),
                    )
                )
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "DIRECT SPONSOR ADS (NO KYC NEEDED)",
                    color = Color.White.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                )
                Text(
                    text = formatCurrency(totalIncome),
                    color = Color.White,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                )
                Text(
                    text = "$activeCount active • $totalViews views • $totalClicks clicks • Sponsors pay directly to $adminUpiId",
                    color = Color.White.copy(alpha = 0.86f),
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = AdminColors.OrangeStart,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_add_sponsor_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  ADD PAYING SPONSOR BANNER", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }

        if (sponsors.isEmpty()) {
            AdminEmptyState(
                icon = Icons.Rounded.Campaign,
                title = "No direct sponsors yet",
                subtitle = "Charge YouTubers, guilds, or local shops via FamPay ($adminUpiId) and add their clickable banner here.",
            )
        } else {
            sponsors.forEach { sp ->
                AdminLightCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sp.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = AdminColors.TextDark,
                                )
                                if (sp.subtitle.isNotBlank()) {
                                    Text(
                                        text = sp.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AdminColors.TextMuted,
                                    )
                                }
                            }
                            Switch(
                                checked = sp.active,
                                onCheckedChange = { onSaveSponsor(sp.copy(active = it)) {} },
                                colors = SwitchDefaults.colors(checkedTrackColor = AdminColors.GreenStart),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AdminColors.SuccessBg,
                                border = BorderStroke(1.dp, AdminColors.GreenEnd.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = "Fee ${formatCurrency(sp.feeReceivedInr)} • ${sp.impressions} views • ${sp.clicks} clicks",
                                    color = AdminColors.SuccessText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Row {
                                IconButton(onClick = { editingSponsor = sp }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit sponsor", tint = AdminColors.BlueStart)
                                }
                                IconButton(onClick = { onDeleteSponsor(sp.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete sponsor", tint = AdminColors.DangerText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingSponsor != null) {
        SponsorEditorDialog(
            initial = editingSponsor,
            onDismiss = {
                showAddDialog = false
                editingSponsor = null
            },
            onSave = { sp ->
                onSaveSponsor(sp) {
                    showAddDialog = false
                    editingSponsor = null
                }
            },
        )
    }
}

@Composable
private fun SponsorEditorDialog(
    initial: SponsorAd?,
    onDismiss: () -> Unit,
    onSave: (SponsorAd) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var subtitle by remember { mutableStateOf(initial?.subtitle ?: "") }
    var targetUrl by remember { mutableStateOf(initial?.targetUrl ?: "") }
    var ctaLabel by remember { mutableStateOf(initial?.ctaLabel ?: "VISIT") }
    var feeText by remember { mutableStateOf(if ((initial?.feeReceivedInr ?: 0.0) > 0.0) initial!!.feeReceivedInr.toString() else "") }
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
                if (initial == null) "Add Sponsor Banner" else "Edit Sponsor Banner",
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
                    onValueChange = { title = it.take(60); error = null },
                    label = { Text("Sponsor / Channel Name") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth().testTag("sponsor_title_input"),
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it.take(140) },
                    label = { Text("Short Promo Message") },
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it.take(300); error = null },
                    label = { Text("Link (https://youtube.com/...)") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ctaLabel,
                        onValueChange = { ctaLabel = it.take(24) },
                        label = { Text("Button Text") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Fee Paid (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanUrl = targetUrl.trim()
                    when {
                        title.trim().length < 2 -> error = "Enter a sponsor name (min 2 chars)."
                        cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://") ->
                            error = "Link must start with https:// or http://"
                        else -> onSave(
                            (initial ?: SponsorAd()).copy(
                                title = title.trim(),
                                subtitle = subtitle.trim(),
                                targetUrl = cleanUrl,
                                ctaLabel = ctaLabel.trim().ifBlank { "VISIT" },
                                feeReceivedInr = feeText.toDoubleOrNull() ?: 0.0,
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary),
                modifier = Modifier.testTag("sponsor_save_button"),
            ) {
                Text("SAVE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        },
    )
}
