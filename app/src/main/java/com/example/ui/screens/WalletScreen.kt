package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ads.AdBannerSlot
import com.example.ads.AdFormat
import com.example.ads.AdManager
import com.example.auth.findActivity
import com.example.data.AppConfig
import com.example.data.TransactionType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.components.formatCurrency
import com.example.ui.components.statusColors
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.EmberPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WalletScreen(
    userProfile: UserProfile?,
    transactionsState: UiState<List<WalletTransaction>>,
    appConfig: AppConfig,
    isBusy: Boolean,
    onDeposit: (amount: Double, method: String, ref: String) -> Unit,
    onWithdraw: (amount: Double, method: String, destination: String) -> Unit,
    onWatchAdReward: (bonusAmount: Double) -> Unit,
    onShowMessage: (String) -> Unit,
    onRecordAdImpression: (AdFormat) -> Unit = {},
) {
    val context = LocalContext.current
    var showDepositDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var loadingAd by remember { mutableStateOf(false) }

    val balance = userProfile?.walletBalance ?: 0.0
    val earnings = userProfile?.totalEarnings ?: 0.0
    val adminUpiId = appConfig.adminUpiId.ifBlank { DEFAULT_ADMIN_UPI_ID }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "WALLET & PAYOUTS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Gateway: ${appConfig.gatewayProvider} • ${if (appConfig.gatewayTestMode) "Verification Mode" else "Live Checkout"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            // Obsidian Vault Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(186.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_trophy_banner),
                            contentDescription = "Team ZG Play Vault Trophy",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0f to ObsidianBg.copy(alpha = 0.96f),
                                        0.62f to ObsidianBg.copy(alpha = 0.72f),
                                        1f to ObsidianBg.copy(alpha = 0.35f),
                                    )
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "AVAILABLE BALANCE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                                StatusPill(
                                    text = "EARNED ${formatCurrency(earnings)}",
                                    color = ChampionshipGold,
                                    containerColor = ObsidianBg.copy(alpha = 0.75f),
                                )
                            }

                            Text(
                                text = formatCurrency(balance),
                                style = MaterialTheme.typography.displayLarge,
                                color = TextPrimary,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { showDepositDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("wallet_deposit_button"),
                                ) {
                                    Icon(Icons.Rounded.AddCard, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("  DEPOSIT", style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = { showWithdrawDialog = true },
                                    border = BorderStroke(1.dp, TacticalEmerald),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TacticalEmerald),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("wallet_withdraw_button"),
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("  WITHDRAW", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // FamPay UPI & QR Scanner Card
            item {
                FamPayQrCard(
                    upiId = adminUpiId,
                    onCopyUpi = {
                        copyToClipboard(context, "FamPay UPI ID", adminUpiId)
                        onShowMessage("UPI ID copied: $adminUpiId")
                    },
                    onPayViaUpi = {
                        launchUpiPayment(
                            context = context,
                            upiId = adminUpiId,
                            amount = null,
                            onUnavailable = { onShowMessage("No UPI app found. Scan the QR code or copy $adminUpiId.") },
                        )
                    },
                    onSubmitDeposit = { showDepositDialog = true },
                )
            }

            // Rewarded Ad Card
            if (appConfig.adsEnabled && appConfig.rewardedAdsEnabled) {
                item {
                    TacticalCard(borderColor = TacticalCyan.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(TacticalCyan.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayCircle,
                                        contentDescription = null,
                                        tint = TacticalCyan,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = "WATCH AD & EARN ${formatCurrency(appConfig.rewardedAdBonus)}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = if (AdManager.isUsingTestIds()) {
                                            "AdMob test rewarded video • Verified credit"
                                        } else {
                                            "Sponsored AdMob rewarded bonus"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    val activity = context.findActivity()
                                    if (activity == null) {
                                        onShowMessage("Unable to show ad without an active screen.")
                                        return@Button
                                    }
                                    loadingAd = true
                                    AdManager.loadAndShowRewardedAd(
                                        activity = activity,
                                        onRewardEarned = {
                                            loadingAd = false
                                            onWatchAdReward(appConfig.rewardedAdBonus)
                                        },
                                        onImpression = {
                                            onRecordAdImpression(AdFormat.REWARDED)
                                        },
                                        onUnavailable = { reason ->
                                            loadingAd = false
                                            onShowMessage(reason)
                                        },
                                    )
                                },
                                enabled = !loadingAd && !isBusy,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TacticalCyan,
                                    contentColor = ObsidianBg,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("watch_rewarded_ad_button"),
                            ) {
                                if (loadingAd) {
                                    CircularProgressIndicator(Modifier.size(18.dp), ObsidianBg, strokeWidth = 2.dp)
                                } else {
                                    Text("WATCH", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // Security disclosure
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = TacticalEmerald,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Pay via FamPay UPI ($adminUpiId) or scan the QR above, then submit your 12-digit UTR number in Deposit for fast admin verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            item {
                Text(
                    text = "TRANSACTION LEDGER",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            }

            when (transactionsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = EmberPrimary)
                    }
                }
                is UiState.Error -> item { ErrorStateBanner(transactionsState.message) }
                is UiState.Success -> {
                    val txs = transactionsState.data
                    if (txs.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Outlined.AccountBalanceWallet,
                                title = stringResource(R.string.empty_transactions_title),
                                description = stringResource(R.string.empty_transactions_desc),
                            )
                        }
                    } else {
                        items(txs, key = { it.id }) { tx ->
                            TransactionRowCard(tx)
                        }
                    }
                }
            }

            item {
                AdBannerSlot(
                    adsEnabled = appConfig.adsEnabled && appConfig.bannerAdsEnabled,
                    onImpression = { onRecordAdImpression(AdFormat.BANNER) },
                )
            }
        }
    }

    if (showDepositDialog) {
        DepositDialog(
            providerName = appConfig.gatewayProvider,
            adminUpiId = adminUpiId,
            onCopyUpi = {
                copyToClipboard(context, "FamPay UPI ID", adminUpiId)
                onShowMessage("UPI ID copied: $adminUpiId")
            },
            onLaunchUpi = { amt ->
                launchUpiPayment(
                    context = context,
                    upiId = adminUpiId,
                    amount = amt,
                    onUnavailable = { onShowMessage("No UPI app found. Scan the QR code or copy $adminUpiId.") },
                )
            },
            onDismiss = { showDepositDialog = false },
            onSubmit = { amount, method, ref ->
                val checkoutUrl = BuildConfig.PAYMENT_GATEWAY_CHECKOUT_URL
                if (checkoutUrl.startsWith("https://")) {
                    try {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("$checkoutUrl?amount=$amount&ref=$ref&method=$method")
                        )
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        onShowMessage("Checkout link could not be opened; request logged for review.")
                    }
                }
                onDeposit(amount, method, ref)
                showDepositDialog = false
            },
        )
    }

    if (showWithdrawDialog) {
        WithdrawDialog(
            maxBalance = balance,
            minWithdrawal = appConfig.minWithdrawal,
            defaultUpi = userProfile?.upiHandle ?: "",
            onDismiss = { showWithdrawDialog = false },
            onSubmit = { amount, method, dest ->
                onWithdraw(amount, method, dest)
                showWithdrawDialog = false
            },
        )
    }
}

@Composable
private fun TransactionRowCard(tx: WalletTransaction) {
    val type = TransactionType.fromRaw(tx.type)
    val isCredit = tx.type in listOf("DEPOSIT", "PRIZE_PAYOUT", "AD_REWARD")
    val (statusFg, statusBg) = statusColors(tx.status)
    val icon = when (tx.type) {
        "PRIZE_PAYOUT" -> Icons.Rounded.EmojiEvents
        "DEPOSIT", "AD_REWARD" -> Icons.Rounded.ArrowDownward
        "WITHDRAWAL" -> Icons.Rounded.ArrowUpward
        else -> Icons.AutoMirrored.Rounded.ReceiptLong
    }

    TacticalCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background((if (isCredit) TacticalEmerald else EmberPrimary).copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = type.label,
                        tint = if (isCredit) TacticalEmerald else EmberPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = type.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = tx.note.ifBlank { "${tx.paymentMethod} • ${tx.gatewayRef}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "${if (isCredit) "+" else "-"}${formatCurrency(tx.amount)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (isCredit) TacticalEmerald else DangerCrimson,
                )
                StatusPill(text = tx.status, color = statusFg, containerColor = statusBg)
            }
        }
    }
}

@Composable
private fun FamPayQrCard(
    upiId: String,
    onCopyUpi: () -> Unit,
    onPayViaUpi: () -> Unit,
    onSubmitDeposit: () -> Unit,
) {
    TacticalCard(borderColor = ChampionshipGold.copy(alpha = 0.5f)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = ChampionshipGold,
                    )
                    Column {
                        Text(
                            text = "SCAN & PAY (FAMPAY UPI)",
                            style = MaterialTheme.typography.titleLarge,
                            color = ChampionshipGold,
                        )
                        Text(
                            text = "Works with FamPay, GPay, PhonePe & Paytm",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(2.dp, ChampionshipGold.copy(alpha = 0.6f)),
                modifier = Modifier.size(210.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_fampay_qr),
                    contentDescription = "FamPay UPI QR Code for $upiId",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .testTag("wallet_fampay_qr_image"),
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("OFFICIAL UPI ID", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = upiId,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            modifier = Modifier.testTag("wallet_fampay_upi_text"),
                        )
                    }
                    OutlinedButton(
                        onClick = onCopyUpi,
                        border = BorderStroke(1.dp, ChampionshipGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampionshipGold),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("wallet_copy_upi_button"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" COPY", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPayViaUpi,
                    border = BorderStroke(1.dp, TacticalCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TacticalCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("wallet_pay_upi_app_button"),
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" PAY APP", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onSubmitDeposit,
                    colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("wallet_submit_utr_button"),
                ) {
                    Text("ENTER UTR", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private const val DEFAULT_ADMIN_UPI_ID = "8011783805@fam"

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun launchUpiPayment(
    context: Context,
    upiId: String,
    amount: Double?,
    onUnavailable: () -> Unit,
) {
    val builder = Uri.parse("upi://pay").buildUpon()
        .appendQueryParameter("pa", upiId)
        .appendQueryParameter("pn", "Team ZG Play")
        .appendQueryParameter("cu", "INR")
    if (amount != null && amount > 0.0) {
        builder.appendQueryParameter("am", String.format(java.util.Locale.US, "%.2f", amount))
    }
    val intent = Intent(Intent.ACTION_VIEW, builder.build())
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        onUnavailable()
    }
}

@Composable
private fun DepositDialog(
    providerName: String,
    adminUpiId: String,
    onCopyUpi: () -> Unit,
    onLaunchUpi: (Double?) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, method: String, ref: String) -> Unit,
) {
    var amountText by remember { mutableStateOf("100") }
    var method by remember { mutableStateOf("FamPay UPI") }
    var refText by remember { mutableStateOf("") }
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
        title = { Text("Add Funds ($providerName)", style = MaterialTheme.typography.headlineSmall, color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    modifier = Modifier
                        .size(168.dp)
                        .align(Alignment.CenterHorizontally),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_fampay_qr),
                        contentDescription = "FamPay QR Scanner",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = adminUpiId,
                        style = MaterialTheme.typography.titleSmall,
                        color = ChampionshipGold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onCopyUpi) {
                            Text("COPY", color = ChampionshipGold, style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { onLaunchUpi(amountText.toDoubleOrNull()) }) {
                            Text("PAY NOW", color = TacticalCyan, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("FamPay UPI", "GPay", "PhonePe").forEach { option ->
                        FilterChip(
                            selected = method == option,
                            onClick = { method = option },
                            label = { Text(option, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmberPrimary,
                                selectedLabelColor = TextPrimary,
                            ),
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' }; error = null },
                    label = { Text("Amount Paid (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth().testTag("deposit_amount_input"),
                )
                OutlinedTextField(
                    value = refText,
                    onValueChange = { refText = it.take(64); error = null },
                    label = { Text("12-digit UTR / Transaction Ref") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth().testTag("deposit_utr_input"),
                )
                Text(
                    text = "Pay using the QR or UPI ID above, then submit the UTR so Admin can verify & approve your wallet credit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                error?.let { Text(it, color = DangerCrimson, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    when {
                        amt < 1.0 || amt > 100000.0 -> error = "Enter an amount between ₹1 and ₹1,00,000."
                        refText.trim().length < 4 -> error = "Enter your UPI UTR / transaction reference."
                        else -> onSubmit(amt, method, refText.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmberPrimary),
                modifier = Modifier.testTag("deposit_confirm_button"),
            ) {
                Text("SUBMIT")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        },
    )
}

@Composable
private fun WithdrawDialog(
    maxBalance: Double,
    minWithdrawal: Double,
    defaultUpi: String,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, method: String, dest: String) -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf(defaultUpi) }
    var method by remember { mutableStateOf("UPI") }
    var error by remember { mutableStateOf<String?>(null) }

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = TacticalEmerald,
        unfocusedBorderColor = ObsidianBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Withdraw Winnings", style = MaterialTheme.typography.headlineSmall, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Balance: ${formatCurrency(maxBalance)} • Minimum: ${formatCurrency(minWithdrawal)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("UPI", "Bank IMPS").forEach { option ->
                        FilterChip(
                            selected = method == option,
                            onClick = { method = option },
                            label = { Text(option, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TacticalEmerald,
                                selectedLabelColor = ObsidianBg,
                            ),
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' }; error = null },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input"),
                )
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it.take(80); error = null },
                    label = { Text(if (method == "UPI") "UPI ID (name@bank)" else "Account / IFSC") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth().testTag("withdraw_dest_input"),
                )
                error?.let { Text(it, color = DangerCrimson, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    when {
                        amt < minWithdrawal -> error = "Minimum withdrawal is ${formatCurrency(minWithdrawal)}."
                        amt > maxBalance -> error = "Insufficient balance."
                        destination.trim().length < 4 -> error = "Enter a valid payout handle."
                        else -> onSubmit(amt, method, destination.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = ObsidianBg),
                modifier = Modifier.testTag("withdraw_confirm_button"),
            ) {
                Text("REQUEST PAYOUT")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        },
    )
}
