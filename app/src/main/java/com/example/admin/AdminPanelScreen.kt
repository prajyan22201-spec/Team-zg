package com.example.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.AdFormat
import com.example.data.AdMetrics
import com.example.data.AppConfig
import com.example.data.LeaderboardEntry
import com.example.data.Registration
import com.example.data.SponsorAd
import com.example.data.Tournament
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.ui.components.formatCurrency
import kotlinx.coroutines.launch

enum class TxnFilterMode { ALL, WITHDRAWALS, DEPOSITS }

enum class AdminDestination(val label: String, val icon: ImageVector, val testTag: String) {
    OVERVIEW("Overview", Icons.Rounded.GridView, "admin_nav_overview"),
    GAME_TITLES("Game Titles", Icons.Rounded.VideogameAsset, "admin_nav_game_titles"),
    PROMOTIONS("Promotions", Icons.Rounded.Campaign, "admin_nav_promotions"),
    TOURNAMENTS("Tournaments", Icons.Rounded.EmojiEvents, "admin_nav_tournaments"),
    MATCH_RESULTS("Match Results", Icons.Rounded.Flag, "admin_nav_match_results"),
    LEADERBOARDS("Leaderboards", Icons.Rounded.Leaderboard, "admin_nav_leaderboards"),
    PLAYERS("Players Base", Icons.Rounded.Groups, "admin_nav_players"),
    ANALYTICS("AdMob Revenue", Icons.Rounded.PieChart, "admin_nav_analytics"),
    TXN_HISTORY("Txn History", Icons.Rounded.History, "admin_nav_txn_history"),
    WITHDRAWALS("Withdrawals", Icons.Rounded.AccountBalance, "admin_nav_withdrawals"),
    DEPOSITS("Deposits", Icons.Rounded.AccountBalanceWallet, "admin_nav_deposits"),
    SETTINGS("Settings", Icons.Rounded.Settings, "admin_nav_settings"),
}

@Composable
fun AdminPanelScreen(
    tournamentsState: UiState<List<Tournament>>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    adminUsersState: UiState<List<UserProfile>>,
    adminRegistrationsState: UiState<List<Registration>>,
    adminTransactionsState: UiState<List<WalletTransaction>>,
    appConfig: AppConfig,
    adMetrics: AdMetrics,
    sponsorsState: UiState<List<SponsorAd>> = UiState.Success(emptyList()),
    onBack: () -> Unit,
    onSaveTournament: (Tournament, () -> Unit) -> Unit,
    onUpdateTournamentStatus: (String, String) -> Unit,
    onDeleteTournament: (String) -> Unit,
    onSaveRoomInfo: (String, String, String, String) -> Unit,
    onUpdateRegistrationResult: (Registration, Long, Long, Double, String) -> Unit,
    onProcessTransaction: (WalletTransaction, Boolean) -> Unit,
    onToggleUserBan: (String, Boolean) -> Unit,
    onSaveAppConfig: (AppConfig) -> Unit,
    onResetAdMetrics: () -> Unit,
    onRecordAdImpression: (AdFormat) -> Unit,
    onShowMessage: (String) -> Unit,
    onSeedStarterTournaments: () -> Unit,
    onSaveSponsor: (SponsorAd, () -> Unit) -> Unit = { _, _ -> },
    onDeleteSponsor: (String) -> Unit = {},
    onSignOut: (() -> Unit)? = null,
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var currentDestination by remember { mutableStateOf(AdminDestination.OVERVIEW) }
    var editingTournament by remember { mutableStateOf<Tournament?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var roomTarget by remember { mutableStateOf<Tournament?>(null) }
    var resultTarget by remember { mutableStateOf<Registration?>(null) }
    var playerSearch by remember { mutableStateOf("") }

    BackHandler {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            currentDestination != AdminDestination.OVERVIEW -> currentDestination = AdminDestination.OVERVIEW
            else -> onBack()
        }
    }

    val tournaments = (tournamentsState as? UiState.Success)?.data ?: emptyList()
    val sponsors = (sponsorsState as? UiState.Success)?.data ?: emptyList()
    val leaderboard = (leaderboardState as? UiState.Success)?.data ?: emptyList()
    val users = (adminUsersState as? UiState.Success)?.data ?: emptyList()
    val registrations = (adminRegistrationsState as? UiState.Success)?.data ?: emptyList()
    val transactions = (adminTransactionsState as? UiState.Success)?.data ?: emptyList()
    val pendingWithdrawals = transactions.count { it.status == "PENDING" && it.type == "WITHDRAWAL" }
    val pendingDeposits = transactions.count { it.status == "PENDING" && it.type == "DEPOSIT" }

    val filteredUsers = remember(users, playerSearch) {
        val q = playerSearch.trim().lowercase()
        if (q.isEmpty()) users
        else users.filter {
            it.ign.lowercase().contains(q) ||
                it.displayName.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.ffUid.lowercase().contains(q)
        }
    }

    val navigateTo: (AdminDestination) -> Unit = { dest ->
        currentDestination = dest
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.55f),
        drawerContent = {
            AdminDrawerSheet(
                selected = currentDestination,
                pendingWithdrawals = pendingWithdrawals,
                pendingDeposits = pendingDeposits,
                onSelect = navigateTo,
                onClose = { scope.launch { drawerState.close() } },
                onSignOut = onSignOut,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AdminColors.CanvasBg),
        ) {
            // Dark Slate Top Bar (matches reference screenshot)
            Surface(
                color = AdminColors.TopBarBg,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { scope.launch { drawerState.open() } },
                        modifier = Modifier.testTag("admin_menu_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Open admin menu",
                            tint = Color.White,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = currentDestination.label,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                        ),
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = onBack,
                        shape = RoundedCornerShape(10.dp),
                        color = AdminColors.ExitBg,
                        border = BorderStroke(1.dp, AdminColors.ExitBorder),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("admin_back_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                tint = AdminColors.ExitText,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Exit",
                                color = AdminColors.ExitText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
            }

            // Main scrollable workspace
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AdminColors.CanvasBg),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (currentDestination) {
                        AdminDestination.OVERVIEW -> {
                            item {
                                AdminOverviewSection(
                                    users = users,
                                    tournaments = tournaments,
                                    transactions = transactions,
                                    appConfig = appConfig,
                                    adMetrics = adMetrics,
                                    onNavigate = { currentDestination = it },
                                )
                            }
                        }

                        AdminDestination.GAME_TITLES -> {
                            item {
                                AdminGameTitlesSection(
                                    tournaments = tournaments,
                                    onCreateMatch = { showCreateDialog = true },
                                    onSeedStarters = onSeedStarterTournaments,
                                )
                            }
                        }

                        AdminDestination.PROMOTIONS -> {
                            item {
                                AdminPromotionsSection(
                                    appConfig = appConfig,
                                    tournaments = tournaments,
                                    sponsors = sponsors,
                                    onSaveAppConfig = onSaveAppConfig,
                                    onToggleFeatured = { updated -> onSaveTournament(updated) {} },
                                    onSaveSponsor = onSaveSponsor,
                                    onDeleteSponsor = onDeleteSponsor,
                                )
                            }
                        }

                        AdminDestination.TOURNAMENTS -> {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { showCreateDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.BlueStart),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("admin_add_tournament_button"),
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text(" NEW MATCH", style = MaterialTheme.typography.labelLarge)
                                    }
                                    OutlinedButton(
                                        onClick = onSeedStarterTournaments,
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
                            if (tournaments.isEmpty()) {
                                item {
                                    AdminEmptyState(
                                        icon = Icons.Rounded.EmojiEvents,
                                        title = "No tournaments created",
                                        subtitle = "Tap New Match or Seed Starters to populate the arena.",
                                    )
                                }
                            }
                            items(tournaments, key = { it.id }) { t ->
                                val (fg, bg) = adminStatusPalette(t.status)
                                AdminLightCard {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    t.title,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = AdminColors.TextDark,
                                                )
                                                Text(
                                                    "${t.mode} • ${t.mapName} • ${t.filledSlots}/${t.maxSlots} slots • Prize ${formatCurrency(t.prizePool)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = AdminColors.TextMuted,
                                                )
                                            }
                                            AdminStatusChip(text = t.status, fgColor = fg, bgColor = bg)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("UPCOMING", "LIVE", "COMPLETED").forEach { st ->
                                                FilterChip(
                                                    selected = t.status == st,
                                                    onClick = { onUpdateTournamentStatus(t.id, st) },
                                                    label = { Text(st, style = MaterialTheme.typography.labelSmall) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = AdminColors.PurpleStart,
                                                        selectedLabelColor = Color.White,
                                                        containerColor = AdminColors.CardElevated,
                                                        labelColor = AdminColors.TextBody,
                                                    ),
                                                )
                                            }
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            OutlinedButton(
                                                onClick = { roomTarget = t },
                                                border = BorderStroke(1.dp, AdminColors.GreenStart),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminColors.SuccessText),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp),
                                            ) {
                                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Text(" ROOM", style = MaterialTheme.typography.labelSmall)
                                            }
                                            IconButton(onClick = { editingTournament = t }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = AdminColors.BlueStart)
                                            }
                                            IconButton(onClick = { onDeleteTournament(t.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = AdminColors.DangerText)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AdminDestination.MATCH_RESULTS -> {
                            if (registrations.isEmpty()) {
                                item {
                                    AdminEmptyState(
                                        icon = Icons.Rounded.Flag,
                                        title = "No player registrations yet",
                                        subtitle = "Registered squads will appear here for scoring & prize payouts.",
                                    )
                                }
                            }
                            items(registrations, key = { it.id }) { reg ->
                                val (fg, bg) = adminStatusPalette(reg.status)
                                AdminLightCard {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                "${reg.ign} (UID ${reg.ffUid})",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = AdminColors.TextDark,
                                            )
                                            Text(reg.tournamentTitle, style = MaterialTheme.typography.bodySmall, color = AdminColors.TextMuted)
                                            Text(
                                                "Kills: ${reg.kills} • Place: ${if (reg.placement > 0) "#${reg.placement}" else "-"} • Prize: ${formatCurrency(reg.prizeWon)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = AdminColors.SuccessText,
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AdminStatusChip(reg.status, fg, bg)
                                            OutlinedButton(
                                                onClick = { resultTarget = reg },
                                                border = BorderStroke(1.dp, AdminColors.OrangeStart),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminColors.OrangeStart),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Text("SCORE", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AdminDestination.LEADERBOARDS -> {
                            item {
                                AdminLeaderboardsSection(leaderboard = leaderboard)
                            }
                        }

                        AdminDestination.PLAYERS -> {
                            item {
                                OutlinedTextField(
                                    value = playerSearch,
                                    onValueChange = { playerSearch = it },
                                    placeholder = { Text("Search by IGN, email, or FF UID") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AdminColors.TextMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = adminTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_player_search"),
                                )
                            }
                            if (filteredUsers.isEmpty()) {
                                item {
                                    AdminEmptyState(
                                        icon = Icons.Rounded.Groups,
                                        title = "No matching players",
                                        subtitle = "Try clearing your search filter.",
                                    )
                                }
                            }
                            items(filteredUsers, key = { it.userId }) { user ->
                                AdminLightCard {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    user.ign.ifBlank { user.displayName },
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = AdminColors.TextDark,
                                                )
                                                if (user.banned) {
                                                    AdminStatusChip("BANNED", AdminColors.DangerText, AdminColors.DangerBg)
                                                }
                                            }
                                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = AdminColors.TextMuted)
                                            Text(
                                                "Wallet ${formatCurrency(user.walletBalance)} • ${user.totalKills}K • ${user.totalWins}W",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = AdminColors.BlueStart,
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onToggleUserBan(user.userId, !user.banned) },
                                            border = BorderStroke(
                                                1.dp,
                                                if (user.banned) AdminColors.GreenStart else AdminColors.DangerText,
                                            ),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = if (user.banned) AdminColors.SuccessText else AdminColors.DangerText,
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Text(if (user.banned) "UNBAN" else "BAN", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        AdminDestination.ANALYTICS -> {
                            item {
                                AdminAdsTab(
                                    appConfig = appConfig,
                                    adMetrics = adMetrics,
                                    onSaveAppConfig = onSaveAppConfig,
                                    onResetAdMetrics = onResetAdMetrics,
                                    onRecordAdImpression = onRecordAdImpression,
                                    onShowMessage = onShowMessage,
                                )
                            }
                        }

                        AdminDestination.TXN_HISTORY -> {
                            item {
                                AdminTransactionsSection(
                                    transactions = transactions,
                                    mode = TxnFilterMode.ALL,
                                    onProcessTransaction = onProcessTransaction,
                                )
                            }
                        }

                        AdminDestination.WITHDRAWALS -> {
                            item {
                                AdminTransactionsSection(
                                    transactions = transactions,
                                    mode = TxnFilterMode.WITHDRAWALS,
                                    onProcessTransaction = onProcessTransaction,
                                )
                            }
                        }

                        AdminDestination.DEPOSITS -> {
                            item {
                                AdminTransactionsSection(
                                    transactions = transactions,
                                    mode = TxnFilterMode.DEPOSITS,
                                    onProcessTransaction = onProcessTransaction,
                                )
                            }
                        }

                        AdminDestination.SETTINGS -> {
                            item {
                                AdminSettingsChecklistSection(
                                    appConfig = appConfig,
                                    onSaveAppConfig = onSaveAppConfig,
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(48.dp)) }
                }
            }
        }
    }

    if (showCreateDialog || editingTournament != null) {
        TournamentEditorDialog(
            initial = editingTournament,
            onDismiss = { showCreateDialog = false; editingTournament = null },
            onSave = { t ->
                onSaveTournament(t) {
                    showCreateDialog = false
                    editingTournament = null
                }
            },
        )
    }

    roomTarget?.let { target ->
        RoomCredentialsDialog(
            tournamentTitle = target.title,
            onDismiss = { roomTarget = null },
            onSave = { rId, rPass, region ->
                onSaveRoomInfo(target.id, rId, rPass, region)
                roomTarget = null
            },
        )
    }

    resultTarget?.let { target ->
        MatchResultDialog(
            registration = target,
            onDismiss = { resultTarget = null },
            onSave = { kills, place, prize, status ->
                onUpdateRegistrationResult(target, kills, place, prize, status)
                resultTarget = null
            },
        )
    }
}

@Composable
private fun AdminDrawerSheet(
    selected: AdminDestination,
    pendingWithdrawals: Int,
    pendingDeposits: Int,
    onSelect: (AdminDestination) -> Unit,
    onClose: () -> Unit,
    onSignOut: (() -> Unit)? = null,
) {
    ModalDrawerSheet(
        drawerContainerColor = AdminColors.DrawerBg,
        drawerContentColor = Color.White,
        modifier = Modifier
            .width(288.dp)
            .fillMaxHeight(),
    ) {
        // Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(AdminColors.DrawerActiveStart, AdminColors.DrawerActiveEnd),
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = "TEAM ZG ADMIN",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                ),
                maxLines = 1,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("admin_drawer_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close menu",
                    tint = AdminColors.DrawerItemText,
                )
            }
        }

        HorizontalDivider(color = AdminColors.DrawerDivider, thickness = 1.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            DrawerNavItem(
                destination = AdminDestination.OVERVIEW,
                selected = selected == AdminDestination.OVERVIEW,
                onClick = { onSelect(AdminDestination.OVERVIEW) },
            )

            DrawerSectionHeader("GAMING SETUP")
            listOf(
                AdminDestination.GAME_TITLES,
                AdminDestination.PROMOTIONS,
                AdminDestination.TOURNAMENTS,
                AdminDestination.MATCH_RESULTS,
                AdminDestination.LEADERBOARDS,
            ).forEach { dest ->
                DrawerNavItem(
                    destination = dest,
                    selected = selected == dest,
                    onClick = { onSelect(dest) },
                )
            }

            DrawerSectionHeader("USERS & FINANCE")
            DrawerNavItem(
                destination = AdminDestination.PLAYERS,
                selected = selected == AdminDestination.PLAYERS,
                onClick = { onSelect(AdminDestination.PLAYERS) },
            )
            DrawerNavItem(
                destination = AdminDestination.ANALYTICS,
                selected = selected == AdminDestination.ANALYTICS,
                onClick = { onSelect(AdminDestination.ANALYTICS) },
            )
            DrawerNavItem(
                destination = AdminDestination.TXN_HISTORY,
                selected = selected == AdminDestination.TXN_HISTORY,
                onClick = { onSelect(AdminDestination.TXN_HISTORY) },
            )
            DrawerNavItem(
                destination = AdminDestination.WITHDRAWALS,
                selected = selected == AdminDestination.WITHDRAWALS,
                badgeCount = pendingWithdrawals,
                onClick = { onSelect(AdminDestination.WITHDRAWALS) },
            )
            DrawerNavItem(
                destination = AdminDestination.DEPOSITS,
                selected = selected == AdminDestination.DEPOSITS,
                badgeCount = pendingDeposits,
                onClick = { onSelect(AdminDestination.DEPOSITS) },
            )

            DrawerSectionHeader("SYSTEM")
            DrawerNavItem(
                destination = AdminDestination.SETTINGS,
                selected = selected == AdminDestination.SETTINGS,
                onClick = { onSelect(AdminDestination.SETTINGS) },
            )
            if (onSignOut != null) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = AdminColors.DrawerDivider, thickness = 1.dp)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onClose()
                            onSignOut()
                        }
                        .padding(horizontal = 16.dp)
                        .testTag("admin_drawer_sign_out_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = AdminColors.ExitText,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = "Sign Out",
                        color = AdminColors.ExitText,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionHeader(text: String) {
    Text(
        text = text,
        color = AdminColors.DrawerSectionLabel,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            fontSize = 11.sp,
        ),
        modifier = Modifier.padding(start = 14.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun DrawerNavItem(
    destination: AdminDestination,
    selected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val bgModifier = if (selected) {
        Modifier.background(
            Brush.horizontalGradient(
                listOf(AdminColors.DrawerActiveStart, AdminColors.DrawerActiveEnd),
            )
        )
    } else {
        Modifier
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(shape)
            .then(bgModifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag(destination.testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = destination.icon,
            contentDescription = null,
            tint = if (selected) Color.White else AdminColors.DrawerItemIcon,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = destination.label,
            color = if (selected) Color.White else AdminColors.DrawerItemText,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 15.sp,
            ),
            modifier = Modifier.weight(1f),
        )
        if (badgeCount > 0) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (selected) Color.White.copy(alpha = 0.22f) else AdminColors.OrangeStart,
            ) {
                Text(
                    text = badgeCount.toString(),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
    }
}
