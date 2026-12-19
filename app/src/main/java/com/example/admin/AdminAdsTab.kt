package com.example.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ads.AdFormat
import com.example.ads.AdManager
import com.example.auth.findActivity
import com.example.data.AdMetrics
import com.example.data.AppConfig
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AdminAdsTab(
    appConfig: AppConfig,
    adMetrics: AdMetrics,
    onSaveAppConfig: (AppConfig) -> Unit,
    onResetAdMetrics: () -> Unit,
    onRecordAdImpression: (AdFormat) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current

    var adsEnabled by remember(appConfig) { mutableStateOf(appConfig.adsEnabled) }
    var appOpenEnabled by remember(appConfig) { mutableStateOf(appConfig.appOpenAdsEnabled) }
    var interstitialEnabled by remember(appConfig) { mutableStateOf(appConfig.interstitialAdsEnabled) }
    var bannerEnabled by remember(appConfig) { mutableStateOf(appConfig.bannerAdsEnabled) }
    var rewardedEnabled by remember(appConfig) { mutableStateOf(appConfig.rewardedAdsEnabled) }

    var interstitialCooldown by remember(appConfig) { mutableStateOf(appConfig.interstitialCooldownSec.toString()) }
    var appOpenCooldown by remember(appConfig) { mutableStateOf(appConfig.appOpenCooldownSec.toString()) }

    var bannerEcpmText by remember(appConfig) { mutableStateOf(formatEcpmInput(appConfig.bannerEcpmInr)) }
    var appOpenEcpmText by remember(appConfig) { mutableStateOf(formatEcpmInput(appConfig.appOpenEcpmInr)) }
    var interstitialEcpmText by remember(appConfig) { mutableStateOf(formatEcpmInput(appConfig.interstitialEcpmInr)) }
    var rewardedEcpmText by remember(appConfig) { mutableStateOf(formatEcpmInput(appConfig.rewardedEcpmInr)) }

    var dauSlider by remember { mutableFloatStateOf(40f) }
    var opensSlider by remember { mutableFloatStateOf(4f) }

    val bannerEcpm = (bannerEcpmText.toDoubleOrNull() ?: appConfig.bannerEcpmInr).coerceIn(0.0, 5000.0)
    val appOpenEcpm = (appOpenEcpmText.toDoubleOrNull() ?: appConfig.appOpenEcpmInr).coerceIn(0.0, 10000.0)
    val interstitialEcpm = (interstitialEcpmText.toDoubleOrNull() ?: appConfig.interstitialEcpmInr).coerceIn(0.0, 10000.0)
    val rewardedEcpm = (rewardedEcpmText.toDoubleOrNull() ?: appConfig.rewardedEcpmInr).coerceIn(0.0, 20000.0)

    val bannerPerView = bannerEcpm / 1000.0
    val appOpenPerView = appOpenEcpm / 1000.0
    val interstitialPerView = interstitialEcpm / 1000.0
    val rewardedPerView = rewardedEcpm / 1000.0

    val totalImpressions = adMetrics.bannerImpressions +
        adMetrics.appOpenImpressions +
        adMetrics.interstitialImpressions +
        adMetrics.rewardedImpressions

    val trackedEstimatedInr =
        (adMetrics.bannerImpressions * (appConfig.bannerEcpmInr / 1000.0)) +
            (adMetrics.appOpenImpressions * (appConfig.appOpenEcpmInr / 1000.0)) +
            (adMetrics.interstitialImpressions * (appConfig.interstitialEcpmInr / 1000.0)) +
            (adMetrics.rewardedImpressions * (appConfig.rewardedEcpmInr / 1000.0))

    val dau = dauSlider.roundToInt().coerceAtLeast(1)
    val opensPerPlayer = opensSlider.roundToInt().coerceAtLeast(1)
    // Safe ad-capped estimate scales with opens/day while keeping AdMob-safe ratios
    val perUserDailyInr = (appOpenPerView * (opensPerPlayer * 0.5).coerceAtMost(4.0)) +
        (bannerPerView * (opensPerPlayer * 1.5).coerceAtMost(12.0)) +
        (interstitialPerView * (opensPerPlayer * 0.4).coerceAtMost(4.0)) +
        (rewardedPerView * 0.5)
    val projectedDailyInr = perUserDailyInr * dau
    val projectedMonthlyInr = projectedDailyInr * 30.0
    val isTestIds = AdManager.isUsingTestIds()

    val tfColors = adminTextFieldColors()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 0. Dedicated AdMob Revenue Hero Card + Open Console
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(AdminColors.TealStart, AdminColors.BlueStart),
                    )
                )
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "ADMOB REVENUE TRACKER",
                        color = Color.White.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.2f),
                    ) {
                        Text(
                            text = if (isTestIds) "TEST MODE" else "LIVE ADS",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = formatInr2(trackedEstimatedInr),
                    color = Color.White,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                )
                Text(
                    text = "$totalImpressions impressions tracked • Bank payouts happen inside Google AdMob (~₹8,000 / $100 threshold)",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://admob.google.com")))
                        } catch (_: Exception) {
                            onShowMessage("Open https://admob.google.com in your browser to view payouts.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = AdminColors.TealStart,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_open_admob_console_button"),
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  OPEN GOOGLE ADMOB CONSOLE", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }

        // 0b. Active AdMob IDs & Bank Payout Setup
        AdminLightCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = AdminColors.TealStart)
                    Text(
                        "ADMOB BANK PAYOUT & UNIT IDS",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AdminColors.TextDark,
                    )
                }
                Text(
                    if (isTestIds) {
                        "Currently using Google TEST IDs (safe for testing, earns ₹0). Replace these 5 keys in AI Studio → Secrets with live AdMob IDs (18+ account holder / parent or guardian) for bank payouts — or earn directly to FamPay (8011783805@fam) right now using Direct Sponsor Ads under Promotions."
                    } else {
                        "Live production AdMob IDs detected. Manage identity verification, tax info, and monthly bank payouts in admob.google.com. For direct FamPay payouts without bank KYC, use Direct Sponsor Ads under Promotions."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminColors.TextMuted,
                )
                AdMobIdRow("App ID", BuildConfig.ADMOB_APP_ID, context, onShowMessage)
                AdMobIdRow("Banner ID", AdManager.bannerUnitId(), context, onShowMessage)
                AdMobIdRow("Interstitial ID", AdManager.interstitialUnitId(), context, onShowMessage)
                AdMobIdRow("App Open ID", AdManager.appOpenUnitId(), context, onShowMessage)
                AdMobIdRow("Rewarded ID", AdManager.rewardedUnitId(), context, onShowMessage)
            }
        }

        // 1. Revenue per 1 Person (1 Ad View)
        AdminLightCard(borderColor = AdminColors.OrangeEnd.copy(alpha = 0.4f)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Analytics, contentDescription = null, tint = AdminColors.WarningText)
                        Text(
                            "EARNINGS PER 1 PERSON",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminColors.TextDark,
                        )
                    }
                    AdminStatusChip(
                        text = if (AdManager.isUsingTestIds()) "TEST IDS" else "LIVE IDS",
                        fgColor = if (AdManager.isUsingTestIds()) AdminColors.WarningText else AdminColors.SuccessText,
                        bgColor = if (AdManager.isUsingTestIds()) AdminColors.WarningBg else AdminColors.SuccessBg,
                    )
                }
                Text(
                    "Formula: eCPM ÷ 1,000 impressions. Actual payouts vary by country, advertiser demand, and fill rate inside Google AdMob Console.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminColors.TextMuted,
                )
                PerViewRow("Banner Ad (1 view)", "eCPM ₹${formatEcpmInput(bannerEcpm)}", formatPerView(bannerPerView), AdminColors.TextDark)
                PerViewRow("Interstitial Ad (1 view)", "eCPM ₹${formatEcpmInput(interstitialEcpm)}", formatPerView(interstitialPerView), AdminColors.BlueStart)
                PerViewRow("App Open Ad (1 view)", "eCPM ₹${formatEcpmInput(appOpenEcpm)}", formatPerView(appOpenPerView), AdminColors.PurpleStart)
                PerViewRow("Rewarded Video (1 view)", "eCPM ₹${formatEcpmInput(rewardedEcpm)}", formatPerView(rewardedPerView), AdminColors.SuccessText)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AdminColors.WarningBg,
                    border = BorderStroke(1.dp, AdminColors.OrangeEnd.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("1 Active User / Day (est.)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = AdminColors.WarningText)
                            Text("1 App Open + 2 Banner + 2 Interstitial + 0.5 Rewarded", style = MaterialTheme.typography.labelSmall, color = AdminColors.WarningText.copy(alpha = 0.85f))
                        }
                        Text(formatPerView(perUserDailyInr), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = AdminColors.WarningText)
                    }
                }
            }
        }

        // 2. Live Firestore Impressions & Estimated Earnings
        AdminLightCard(borderColor = AdminColors.GreenEnd.copy(alpha = 0.4f)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "TRACKED AD IMPRESSIONS",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminColors.TextDark,
                        )
                        Text(
                            "$totalImpressions total impressions logged in Firestore",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminColors.TextMuted,
                        )
                    }
                    OutlinedButton(
                        onClick = onResetAdMetrics,
                        border = BorderStroke(1.dp, AdminColors.GreenStart),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminColors.SuccessText),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_reset_ad_metrics_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" RESET", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricChip("BANNER", adMetrics.bannerImpressions.toString(), Modifier.weight(1f))
                    MetricChip("APP OPEN", adMetrics.appOpenImpressions.toString(), Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricChip("INTERSTITIAL", adMetrics.interstitialImpressions.toString(), Modifier.weight(1f))
                    MetricChip("REWARDED", adMetrics.rewardedImpressions.toString(), Modifier.weight(1f))
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AdminColors.SuccessBg,
                    border = BorderStroke(1.dp, AdminColors.GreenEnd.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Estimated Revenue (saved eCPM)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = AdminColors.SuccessText)
                        Text(formatInr2(trackedEstimatedInr), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = AdminColors.SuccessText)
                    }
                }
            }
        }

        // 3. Interactive Revenue Projection Calculator
        AdminLightCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "DAILY & MONTHLY PROJECTION",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminColors.TextDark,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(40, 100, 500, 1000).forEach { preset ->
                        FilterChip(
                            selected = dau == preset,
                            onClick = { dauSlider = preset.toFloat() },
                            label = { Text("$preset", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminColors.BlueStart,
                                selectedLabelColor = Color.White,
                                containerColor = AdminColors.CardElevated,
                                labelColor = AdminColors.TextBody,
                            ),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Daily Active Users (DAU)", style = MaterialTheme.typography.bodyMedium, color = AdminColors.TextMuted)
                    Text("$dau players", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AdminColors.BlueStart)
                }
                Slider(
                    value = dauSlider,
                    onValueChange = { dauSlider = it },
                    valueRange = 10f..5000f,
                    colors = SliderDefaults.colors(
                        thumbColor = AdminColors.BlueStart,
                        activeTrackColor = AdminColors.BlueStart,
                        inactiveTrackColor = AdminColors.CardBorder,
                    ),
                    modifier = Modifier.testTag("admin_dau_slider"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Avg App Opens / Player / Day", style = MaterialTheme.typography.bodyMedium, color = AdminColors.TextMuted)
                    Text("$opensPerPlayer opens", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AdminColors.PurpleStart)
                }
                Slider(
                    value = opensSlider,
                    onValueChange = { opensSlider = it },
                    valueRange = 1f..15f,
                    colors = SliderDefaults.colors(
                        thumbColor = AdminColors.PurpleStart,
                        activeTrackColor = AdminColors.PurpleStart,
                        inactiveTrackColor = AdminColors.CardBorder,
                    ),
                    modifier = Modifier.testTag("admin_opens_slider"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AdminColors.SuccessBg,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("EST. DAILY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AdminColors.SuccessText)
                            Text(formatInr2(projectedDailyInr), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = AdminColors.SuccessText)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AdminColors.InfoBg,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("EST. MONTHLY (30d)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AdminColors.InfoText)
                            Text(formatInr2(projectedMonthlyInr), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = AdminColors.InfoText)
                        }
                    }
                }
            }
        }

        // 4. Test Ad Preview Buttons
        AdminLightCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.AdsClick, contentDescription = null, tint = AdminColors.PurpleStart)
                    Text(
                        "TEST AD PREVIEWS",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AdminColors.TextDark,
                    )
                }
                Text(
                    "Preview each AdMob format right now (bypasses cooldown for admin testing).",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminColors.TextMuted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val act = context.findActivity()
                            if (act == null) {
                                onShowMessage("Activity unavailable for ad preview.")
                                return@OutlinedButton
                            }
                            AdManager.maybeShowAppOpen(
                                activity = act,
                                cooldownSeconds = 30L,
                                forceBypassCooldown = true,
                                onImpression = { onRecordAdImpression(AdFormat.APP_OPEN) },
                                onUnavailable = onShowMessage,
                            )
                        },
                        border = BorderStroke(1.dp, AdminColors.PurpleStart),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminColors.PurpleStart),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_test_app_open_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("OPEN", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            val act = context.findActivity()
                            if (act == null) {
                                onShowMessage("Activity unavailable for ad preview.")
                                return@OutlinedButton
                            }
                            AdManager.maybeShowInterstitial(
                                activity = act,
                                cooldownSeconds = 15L,
                                forceBypassCooldown = true,
                                onImpression = { onRecordAdImpression(AdFormat.INTERSTITIAL) },
                                onUnavailable = onShowMessage,
                            )
                        },
                        border = BorderStroke(1.dp, AdminColors.BlueStart),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminColors.BlueStart),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_test_interstitial_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("INTER", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            val act = context.findActivity()
                            if (act == null) {
                                onShowMessage("Activity unavailable for ad preview.")
                                return@OutlinedButton
                            }
                            AdManager.loadAndShowRewardedAd(
                                activity = act,
                                onRewardEarned = { onShowMessage("Test Rewarded Video completed!") },
                                onImpression = { onRecordAdImpression(AdFormat.REWARDED) },
                                onUnavailable = onShowMessage,
                            )
                        },
                        border = BorderStroke(1.dp, AdminColors.GreenStart),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminColors.SuccessText),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_test_rewarded_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("VIDEO", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // 5. Ad Format Switches, Cooldowns & eCPM Config
        AdminLightCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "AD CONTROLS, COOLDOWNS & eCPM",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AdminColors.TextDark,
                )
                AdToggleRow("Master AdMob Switch", adsEnabled) { adsEnabled = it }
                AdToggleRow("App Open Ad (on launch / resume)", appOpenEnabled, enabled = adsEnabled) { appOpenEnabled = it }
                AdToggleRow("Interstitial Ad (natural transitions)", interstitialEnabled, enabled = adsEnabled) { interstitialEnabled = it }
                AdToggleRow("Banner Ads (Arena, Ranks & Wallet)", bannerEnabled, enabled = adsEnabled) { bannerEnabled = it }
                AdToggleRow("Rewarded Video (Wallet bonus)", rewardedEnabled, enabled = adsEnabled) { rewardedEnabled = it }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = appOpenCooldown,
                        onValueChange = { appOpenCooldown = it.filter(Char::isDigit).take(4) },
                        label = { Text("App Open Cooldown (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = interstitialCooldown,
                        onValueChange = { interstitialCooldown = it.filter(Char::isDigit).take(3) },
                        label = { Text("Interstitial Cooldown (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text("Estimated eCPM Rates (₹ per 1,000 impressions)", style = MaterialTheme.typography.labelMedium, color = AdminColors.TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bannerEcpmText,
                        onValueChange = { bannerEcpmText = it.filter { c -> c.isDigit() || c == '.' }.take(7) },
                        label = { Text("Banner eCPM ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = appOpenEcpmText,
                        onValueChange = { appOpenEcpmText = it.filter { c -> c.isDigit() || c == '.' }.take(7) },
                        label = { Text("App Open eCPM ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = interstitialEcpmText,
                        onValueChange = { interstitialEcpmText = it.filter { c -> c.isDigit() || c == '.' }.take(7) },
                        label = { Text("Interstitial eCPM ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = rewardedEcpmText,
                        onValueChange = { rewardedEcpmText = it.filter { c -> c.isDigit() || c == '.' }.take(7) },
                        label = { Text("Rewarded eCPM ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                    )
                }

                Button(
                    onClick = {
                        onSaveAppConfig(
                            appConfig.copy(
                                adsEnabled = adsEnabled,
                                appOpenAdsEnabled = appOpenEnabled,
                                interstitialAdsEnabled = interstitialEnabled,
                                bannerAdsEnabled = bannerEnabled,
                                rewardedAdsEnabled = rewardedEnabled,
                                appOpenCooldownSec = (appOpenCooldown.toLongOrNull() ?: 120L).coerceIn(30L, 3600L),
                                interstitialCooldownSec = (interstitialCooldown.toLongOrNull() ?: 45L).coerceIn(15L, 600L),
                                bannerEcpmInr = bannerEcpm,
                                appOpenEcpmInr = appOpenEcpm,
                                interstitialEcpmInr = interstitialEcpm,
                                rewardedEcpmInr = rewardedEcpm,
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.BlueStart),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_save_ads_config_button"),
                ) {
                    Text("SAVE AD SETTINGS & eCPM", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // 6. AdMob Policy Safety Reminder
        AdminLightCard(borderColor = AdminColors.DangerText.copy(alpha = 0.35f)) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = AdminColors.DangerText, modifier = Modifier.size(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ACCOUNT SAFETY NOTE", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = AdminColors.DangerText)
                    Text(
                        "Showing a full-screen ad on every single button tap violates Google AdMob & Play Disruptive Ads policies and can suspend your account. Team ZG Play uses cooldowns (App Open min 30s, Interstitial min 15s) plus banners and opt-in rewarded videos to maximize revenue safely.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminColors.TextBody,
                    )
                }
            }
        }
    }
}

@Composable
private fun PerViewRow(title: String, subtitle: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AdminColors.CardElevated)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = AdminColors.TextDark)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = AdminColors.TextMuted)
        }
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = valueColor)
    }
}

@Composable
private fun MetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AdminColors.CardElevated,
        border = BorderStroke(1.dp, AdminColors.CardBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AdminColors.TextMuted)
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = AdminColors.TextDark)
        }
    }
}

@Composable
private fun AdToggleRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = if (enabled) AdminColors.TextDark else AdminColors.TextMuted,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = AdminColors.GreenStart),
        )
    }
}

@Composable
private fun AdMobIdRow(
    label: String,
    value: String,
    context: Context,
    onShowMessage: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AdminColors.CardElevated)
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AdminColors.TextMuted)
            Text(value, style = MaterialTheme.typography.bodySmall, color = AdminColors.TextDark, maxLines = 1)
        }
        androidx.compose.material3.IconButton(
            onClick = {
                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cb?.setPrimaryClip(ClipData.newPlainText(label, value))
                onShowMessage("$label copied.")
            },
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label", tint = AdminColors.BlueStart, modifier = Modifier.size(18.dp))
        }
    }
}

private fun formatPerView(amount: Double): String = String.format(Locale.US, "₹%.3f", amount)
private fun formatInr2(amount: Double): String = String.format(Locale.US, "₹%.2f", amount)
private fun formatEcpmInput(amount: Double): String =
    if (amount % 1.0 == 0.0) amount.toLong().toString() else String.format(Locale.US, "%.2f", amount)
