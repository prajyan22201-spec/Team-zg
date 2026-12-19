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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.AdBannerSlot
import com.example.ads.AdFormat
import com.example.data.AppConfig
import com.example.data.LeaderboardEntry
import com.example.data.Registration
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.components.formatCurrency
import com.example.ui.components.statusColors
import com.example.ui.theme.BronzeRank
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmberPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SilverRank
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RanksScreen(
    currentUserId: String,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    myRegistrationsState: UiState<List<Registration>>,
    appConfig: AppConfig = AppConfig(),
    onRecordAdImpression: (AdFormat) -> Unit = {},
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var sortBy by remember { mutableStateOf("POINTS") }

    val sortedEntries = remember(leaderboardState, sortBy) {
        val raw = (leaderboardState as? UiState.Success)?.data ?: emptyList()
        when (sortBy) {
            "KILLS" -> raw.sortedByDescending { it.totalKills }
            "WINS" -> raw.sortedByDescending { it.totalWins }
            "PRIZE" -> raw.sortedByDescending { it.totalEarnings }
            else -> raw.sortedByDescending { it.rankPoints }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                Text(
                    text = "LEADERBOARD & STATS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "Live standings updated as match results are verified",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = EmberPrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = EmberPrimary,
                    )
                },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("GLOBAL RANKS", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("ranks_tab_global"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("MY MATCHES", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("ranks_tab_matches"),
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            listOf("POINTS", "KILLS", "WINS", "PRIZE").forEach { key ->
                                FilterChip(
                                    selected = sortBy == key,
                                    onClick = { sortBy = key },
                                    label = { Text(key, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmberPrimary,
                                        selectedLabelColor = TextPrimary,
                                        containerColor = ObsidianSurface,
                                        labelColor = TextSecondary,
                                    ),
                                )
                            }
                        }
                    }

                    when (leaderboardState) {
                        is UiState.Loading -> item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = EmberPrimary)
                            }
                        }
                        is UiState.Error -> item { ErrorStateBanner(leaderboardState.message) }
                        is UiState.Success -> {
                            if (sortedEntries.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Outlined.Leaderboard,
                                        title = stringResource(R.string.empty_leaderboard_title),
                                        description = stringResource(R.string.empty_leaderboard_desc),
                                    )
                                }
                            } else {
                                if (sortedEntries.size >= 2) {
                                    item {
                                        PodiumHeader(sortedEntries.take(3), sortBy)
                                    }
                                }
                                itemsIndexed(sortedEntries, key = { _, e -> e.userId }) { idx, entry ->
                                    LeaderboardRowCard(
                                        rank = idx + 1,
                                        entry = entry,
                                        sortBy = sortBy,
                                        isCurrentUser = entry.userId == currentUserId,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        AdBannerSlot(
                            adsEnabled = appConfig.adsEnabled && appConfig.bannerAdsEnabled,
                            onImpression = { onRecordAdImpression(AdFormat.BANNER) },
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (myRegistrationsState) {
                        is UiState.Loading -> item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = EmberPrimary)
                            }
                        }
                        is UiState.Error -> item { ErrorStateBanner(myRegistrationsState.message) }
                        is UiState.Success -> {
                            val matches = myRegistrationsState.data
                            if (matches.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Outlined.SportsEsports,
                                        title = stringResource(R.string.empty_matches_title),
                                        description = stringResource(R.string.empty_matches_desc),
                                    )
                                }
                            } else {
                                itemsIndexed(matches, key = { _, r -> r.id }) { _, reg ->
                                    MatchHistoryCard(reg)
                                }
                            }
                        }
                    }

                    item {
                        AdBannerSlot(
                            adsEnabled = appConfig.adsEnabled && appConfig.bannerAdsEnabled,
                            onImpression = { onRecordAdImpression(AdFormat.BANNER) },
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumHeader(top: List<LeaderboardEntry>, sortBy: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (top.size >= 2) {
            PodiumSlot(rank = 2, entry = top[1], color = SilverRank, heightDp = 120, sortBy = sortBy, modifier = Modifier.weight(1f))
        }
        PodiumSlot(rank = 1, entry = top[0], color = ChampionshipGold, heightDp = 148, sortBy = sortBy, modifier = Modifier.weight(1.1f))
        if (top.size >= 3) {
            PodiumSlot(rank = 3, entry = top[2], color = BronzeRank, heightDp = 108, sortBy = sortBy, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PodiumSlot(
    rank: Int,
    entry: LeaderboardEntry,
    color: Color,
    heightDp: Int,
    sortBy: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(heightDp.dp),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                if (rank == 1) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = "Rank 1", tint = color, modifier = Modifier.size(18.dp))
                } else {
                    Text("#$rank", style = MaterialTheme.typography.labelLarge, color = color)
                }
            }
            Text(
                text = entry.ign.ifBlank { "Player" },
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = metricLabelForSort(entry, sortBy),
                style = MaterialTheme.typography.titleLarge,
                color = color,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    entry: LeaderboardEntry,
    sortBy: String,
    isCurrentUser: Boolean,
) {
    val rankColor = when (rank) {
        1 -> ChampionshipGold
        2 -> SilverRank
        3 -> BronzeRank
        else -> TextSecondary
    }
    TacticalCard(
        borderColor = if (isCurrentUser) EmberPrimary.copy(alpha = 0.7f) else ObsidianBorder,
        containerColor = if (isCurrentUser) EmberPrimary.copy(alpha = 0.08f) else ObsidianSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.headlineSmall,
                    color = rankColor,
                    modifier = Modifier.size(width = 36.dp, height = 26.dp),
                )
                Column {
                    Text(
                        text = if (isCurrentUser) "${entry.ign} (YOU)" else entry.ign,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${entry.totalMatches}M • ${entry.totalKills}K • ${entry.totalWins}W",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = metricLabelForSort(entry, sortBy),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (sortBy == "PRIZE") ChampionshipGold else TacticalEmerald,
                )
                Text(
                    text = when (sortBy) {
                        "KILLS" -> "KILLS"
                        "WINS" -> "WINS"
                        "PRIZE" -> "WON"
                        else -> "PTS"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }
    }
}

@Composable
private fun MatchHistoryCard(reg: Registration) {
    val (fg, bg) = statusColors(reg.status)
    TacticalCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = reg.tournamentTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = reg.status, color = fg, containerColor = bg)
            }
            Text(
                text = "IGN: ${reg.ign} • UID: ${reg.ffUid}" + if (reg.teamName.isNotBlank()) " • ${reg.teamName}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianElevated)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("KILLS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("${reg.kills}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("PLACE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        if (reg.placement > 0) "#${reg.placement}" else "—",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (reg.placement == 1L) ChampionshipGold else TextPrimary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("PRIZE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(formatCurrency(reg.prizeWon), style = MaterialTheme.typography.titleLarge, color = TacticalEmerald)
                }
            }
        }
    }
}

private fun metricLabelForSort(entry: LeaderboardEntry, sortBy: String): String = when (sortBy) {
    "KILLS" -> "${entry.totalKills}"
    "WINS" -> "${entry.totalWins}"
    "PRIZE" -> formatCurrency(entry.totalEarnings)
    else -> "${entry.rankPoints}"
}
