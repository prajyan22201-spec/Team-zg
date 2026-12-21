package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ads.AdBannerSlot
import com.example.ads.AdFormat
import com.example.data.AppConfig
import com.example.data.Registration
import com.example.data.SponsorAd
import com.example.data.Tournament
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.SnowCapOverlay
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.components.TournamentBannerImage
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatSchedule
import com.example.ui.components.statusColors
import com.example.ui.music.APP_MUSIC_TRACKS
import com.example.ui.music.MusicPlayerState
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ChristmasCrimson
import com.example.ui.theme.ChristmasGold
import com.example.ui.theme.EmberPrimary
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.FrostDeepBlue
import com.example.ui.theme.FrostGlassBorder
import com.example.ui.theme.FrostIce
import com.example.ui.theme.FrostNightBg
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SnowPure
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ArenaScreen(
    userProfile: UserProfile?,
    tournamentsState: UiState<List<Tournament>>,
    myRegistrationsState: UiState<List<Registration>>,
    appConfig: AppConfig,
    isAdmin: Boolean,
    onSelectTournament: (Tournament) -> Unit,
    onOpenWallet: () -> Unit,
    onSeedStarterTournaments: () -> Unit,
    onOpenAdminSchedule: () -> Unit,
    onRecordAdImpression: (AdFormat) -> Unit = {},
    sponsors: List<SponsorAd> = emptyList(),
    onSponsorImpression: (String) -> Unit = {},
    onSponsorClick: (String) -> Unit = {},
    musicState: MusicPlayerState = MusicPlayerState(),
    onOpenMusicPlayer: () -> Unit = {},
    onToggleMusicPlayPause: () -> Unit = {},
) {
    val context = LocalContext.current
    var selectedMode by remember { mutableStateOf("ALL") }
    val modes = listOf("ALL", "SQUAD", "DUO", "SOLO", "CS")

    val registeredIds = remember(myRegistrationsState) {
        (myRegistrationsState as? UiState.Success)?.data?.map { it.tournamentId }?.toSet() ?: emptySet()
    }

    val tournaments = (tournamentsState as? UiState.Success)?.data ?: emptyList()
    val filtered = remember(tournaments, selectedMode) {
        if (selectedMode == "ALL") tournaments
        else tournaments.filter { it.mode.equals(selectedMode, ignoreCase = true) }
    }
    val featured = remember(tournaments) {
        tournaments.firstOrNull { it.featured } ?: tournaments.firstOrNull()
    }
    val activeSponsors = remember(sponsors) {
        sponsors.filter { it.active }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = "Winterland snowflake",
                                tint = FrostCyan,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "TEAM ZG PLAY",
                                style = MaterialTheme.typography.headlineMedium,
                                color = SnowPure,
                            )
                        }
                        Text(
                            text = userProfile?.ign?.takeIf { it.isNotBlank() }?.let { "Merry Christmas, $it" }
                                ?: "Winterland Edition • Merry Christmas",
                            style = MaterialTheme.typography.bodySmall,
                            color = FrostIce,
                        )
                    }

                    Surface(
                        onClick = onOpenWallet,
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("arena_wallet_pill"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                text = "WALLET",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                            Text(
                                text = formatCurrency(userProfile?.walletBalance ?: 0.0),
                                style = MaterialTheme.typography.titleLarge,
                                color = ChampionshipGold,
                            )
                        }
                    }
                }
            }

            // Announcement strip
            if (appConfig.announcementText.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmberPrimary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, EmberPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = appConfig.announcementText,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                }
            }

            // Snowy Winterland Christmas Celebration Banner
            item {
                WinterlandChristmasBanner()
            }

            // Music Button & Weekly Songs Entry Card
            item {
                HomeMusicCard(
                    musicState = musicState,
                    onOpenMusicPlayer = onOpenMusicPlayer,
                    onTogglePlayPause = onToggleMusicPlayPause,
                )
            }

            // Featured Hero Card
            if (featured != null) {
                item {
                    FeaturedTournamentHero(
                        tournament = featured,
                        isRegistered = featured.id in registeredIds,
                        onClick = { onSelectTournament(featured) },
                    )
                }
            }

            // Direct Sponsor Banners (paid directly to Admin FamPay UPI)
            if (activeSponsors.isNotEmpty()) {
                items(activeSponsors, key = { "sponsor_${it.id}" }) { sponsor ->
                    LaunchedEffect(sponsor.id) {
                        onSponsorImpression(sponsor.id)
                    }
                    SponsorBannerCard(
                        sponsor = sponsor,
                        onClick = {
                            onSponsorClick(sponsor.id)
                            val url = sponsor.targetUrl.trim()
                            if (url.startsWith("https://", ignoreCase = true) ||
                                url.startsWith("http://", ignoreCase = true)
                            ) {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                } catch (_: Exception) {
                                    // Ignore if no browser is installed
                                }
                            }
                        },
                    )
                }
            }

            // Mode Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(modes) { mode ->
                        val selected = selectedMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { selectedMode = mode },
                            label = {
                                Text(
                                    text = if (mode == "ALL") "ALL MODES" else mode,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmberPrimary,
                                selectedLabelColor = TextPrimary,
                                containerColor = ObsidianSurface,
                                labelColor = TextSecondary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ObsidianBorder,
                                selectedBorderColor = EmberPrimary,
                            ),
                            modifier = Modifier.testTag("mode_filter_${mode.lowercase()}"),
                        )
                    }
                }
            }

            // Section Title + Admin CTA
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "TOURNAMENT SCHEDULE",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    if (isAdmin) {
                        Surface(
                            onClick = onOpenAdminSchedule,
                            shape = RoundedCornerShape(10.dp),
                            color = EmberPrimary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, EmberPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("arena_admin_create_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Manage schedule",
                                    tint = EmberPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "MANAGE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmberPrimary,
                                )
                            }
                        }
                    }
                }
            }

            when (tournamentsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = EmberPrimary)
                        }
                    }
                }
                is UiState.Error -> {
                    item { ErrorStateBanner(tournamentsState.message) }
                }
                is UiState.Success -> {
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Outlined.EmojiEvents,
                                title = stringResource(R.string.empty_tournaments_title),
                                description = if (isAdmin) {
                                    "Load starter championship rooms or create a custom Free Fire match in the Admin Panel."
                                } else {
                                    stringResource(R.string.empty_tournaments_desc)
                                },
                                actionLabel = if (isAdmin) "Load Starter Schedule" else null,
                                onAction = if (isAdmin) onSeedStarterTournaments else null,
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { tournament ->
                            TournamentListCard(
                                tournament = tournament,
                                isRegistered = tournament.id in registeredIds,
                                onClick = { onSelectTournament(tournament) },
                            )
                        }
                    }
                }
            }

            // AdMob Banner Slot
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

@Composable
private fun FeaturedTournamentHero(
    tournament: Tournament,
    isRegistered: Boolean,
    onClick: () -> Unit,
) {
    val (statusFg, statusBg) = statusColors(tournament.status)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.5.dp, FrostCyan.copy(alpha = 0.72f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(212.dp)
            .clickable(onClick = onClick)
            .testTag("featured_tournament_card"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            TournamentBannerImage(
                bannerKey = tournament.bannerKey,
                contentDescription = tournament.title,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to ObsidianBg.copy(alpha = 0.55f),
                            1f to ObsidianBg.copy(alpha = 0.94f),
                        )
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        text = if (tournament.status == "LIVE") "LIVE NOW" else "FEATURED • ${tournament.mode}",
                        color = statusFg,
                        containerColor = ObsidianBg.copy(alpha = 0.72f),
                        showPulse = tournament.status == "LIVE",
                    )
                    if (isRegistered) {
                        StatusPill(
                            text = "JOINED",
                            color = TacticalEmerald,
                            containerColor = ObsidianBg.copy(alpha = 0.78f),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = tournament.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "PRIZE POOL",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                            Text(
                                text = formatCurrency(tournament.prizePool),
                                style = MaterialTheme.typography.headlineMedium,
                                color = ChampionshipGold,
                            )
                        }
                        Button(
                            onClick = onClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRegistered) TacticalEmerald else EmberPrimary,
                                contentColor = if (isRegistered) ObsidianBg else TextPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = when {
                                    isRegistered -> "VIEW ROOM"
                                    tournament.entryFee <= 0.0 -> "FREE ENTRY"
                                    else -> "JOIN • ${formatCurrency(tournament.entryFee)}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TournamentListCard(
    tournament: Tournament,
    isRegistered: Boolean,
    onClick: () -> Unit,
) {
    val (statusFg, statusBg) = statusColors(tournament.status)
    val progress = if (tournament.maxSlots > 0) {
        (tournament.filledSlots.toFloat() / tournament.maxSlots.toFloat()).coerceIn(0f, 1f)
    } else 0f

    TacticalCard(
        borderColor = if (isRegistered) TacticalEmerald.copy(alpha = 0.65f) else FrostGlassBorder.copy(alpha = 0.55f),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("tournament_card_${tournament.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp),
            ) {
                TournamentBannerImage(
                    bannerKey = tournament.bannerKey,
                    contentDescription = tournament.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to ObsidianBg.copy(alpha = 0.25f),
                                1f to ObsidianSurface.copy(alpha = 0.96f),
                            )
                        ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        text = tournament.status,
                        color = statusFg,
                        containerColor = statusBg.copy(alpha = 0.92f),
                        showPulse = tournament.status == "LIVE",
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianBg.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        Text(
                            text = tournament.mode,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                if (isRegistered) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Registered",
                            tint = TacticalEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "REGISTERED",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalEmerald,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = tournament.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            tournament.mapName,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            formatSchedule(tournament.scheduleTimeMs),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MiniStat("PRIZE POOL", formatCurrency(tournament.prizePool), ChampionshipGold)
                    MiniStat("PER KILL", formatCurrency(tournament.perKillPrize), TacticalEmerald)
                    MiniStat(
                        "ENTRY",
                        if (tournament.entryFee <= 0.0) "FREE" else formatCurrency(tournament.entryFee),
                        EmberPrimary,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${tournament.filledSlots} / ${tournament.maxSlots} SLOTS FILLED",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                        val left = (tournament.maxSlots - tournament.filledSlots).coerceAtLeast(0L)
                        Text(
                            text = if (left == 0L) "FULL" else "$left LEFT",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (left <= 5L) EmberPrimary else TacticalEmerald,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (progress >= 0.85f) EmberPrimary else TacticalEmerald,
                        trackColor = ObsidianElevated,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, accent: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
    }
}

@Composable
private fun SponsorBannerCard(
    sponsor: SponsorAd,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.2.dp, FrostCyan.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("sponsor_banner_${sponsor.id}"),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_winterland_christmas_banner),
                contentDescription = "Winterland snowy sponsor banner",
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.35f,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                FrostNightBg.copy(alpha = 0.72f),
                                FrostDeepBlue.copy(alpha = 0.32f),
                                ObsidianSurface.copy(alpha = 0.85f),
                            )
                        )
                    )
                    .padding(start = 14.dp, end = 14.dp, top = 20.dp, bottom = 12.dp),
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ChampionshipGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f)),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = "Sponsored banner",
                            tint = ChampionshipGold,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ChampionshipGold.copy(alpha = 0.2f),
                    ) {
                        Text(
                            text = "SPONSORED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampionshipGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = sponsor.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (sponsor.subtitle.isNotBlank()) {
                        Text(
                            text = sponsor.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampionshipGold,
                        contentColor = ObsidianBg,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("sponsor_cta_${sponsor.id}"),
                ) {
                    Text(
                        text = sponsor.ctaLabel.ifBlank { "VISIT" },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            }
            SnowCapOverlay(
                height = 16.dp,
                icicleAlpha = 0.85f,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun WinterlandChristmasBanner() {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = FrostNightBg,
        border = BorderStroke(
            width = 1.5.dp,
            brush = Brush.horizontalGradient(
                listOf(FrostCyan, SnowPure, ChristmasGold)
            ),
        ),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .testTag("winterland_christmas_banner"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_winterland_christmas_banner),
                contentDescription = "Snowy Winterland Happy Merry Christmas banner",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to FrostNightBg.copy(alpha = 0.82f),
                            0.55f to FrostNightBg.copy(alpha = 0.45f),
                            1f to FrostNightBg.copy(alpha = 0.18f),
                        )
                    ),
            )
            SnowCapOverlay(
                height = 22.dp,
                icicleAlpha = 0.92f,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = FrostNightBg.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, FrostCyan.copy(alpha = 0.75f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AcUnit,
                            contentDescription = null,
                            tint = FrostCyan,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "WINTERLAND SPECIAL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            ),
                            color = FrostIce,
                        )
                    }
                }
                Text(
                    text = "HAPPY MERRY CHRISTMAS",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontSize = 23.sp,
                    ),
                    color = ChristmasGold,
                )
                Text(
                    text = "Snowfall Arena • Tap anywhere for Winter Burst!",
                    style = MaterialTheme.typography.bodySmall,
                    color = SnowPure.copy(alpha = 0.92f),
                )
            }
        }
    }
}

@Composable
private fun HomeMusicCard(
    musicState: MusicPlayerState,
    onOpenMusicPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
) {
    val activeTrack = musicState.currentTrack
    val previewNames = remember {
        APP_MUSIC_TRACKS.joinToString(" • ") { it.title }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = FrostNightBg,
        border = BorderStroke(
            width = 1.4.dp,
            brush = Brush.horizontalGradient(
                if (musicState.isPlaying) {
                    listOf(ChristmasGold, FrostCyan, ChristmasCrimson)
                } else {
                    listOf(FrostCyan.copy(alpha = 0.85f), FrostIce.copy(alpha = 0.65f))
                }
            ),
        ),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenMusicPlayer)
            .testTag("home_music_card"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF0E2542),
                            FrostDeepBlue.copy(alpha = 0.34f),
                            FrostNightBg,
                        )
                    )
                ),
        ) {
            SnowCapOverlay(
                height = 14.dp,
                icicleAlpha = 0.78f,
                modifier = Modifier.align(Alignment.TopCenter),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Music Icon Button with requested caption directly underneath
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.widthIn(max = 96.dp),
                ) {
                    Surface(
                        onClick = onOpenMusicPlayer,
                        shape = CircleShape,
                        color = if (musicState.isPlaying) ChristmasGold else FrostCyan,
                        border = BorderStroke(1.5.dp, SnowPure.copy(alpha = 0.9f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("home_music_icon_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (musicState.isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                                contentDescription = "Open music player",
                                tint = FrostNightBg,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    Text(
                        text = "You can listen\nsong here",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = FrostIce,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }

                // Song info + preview of all 6 song titles
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (musicState.isPlaying) {
                            ChristmasGold.copy(alpha = 0.22f)
                        } else {
                            FrostCyan.copy(alpha = 0.18f)
                        },
                    ) {
                        Text(
                            text = if (musicState.isPlaying) {
                                "NOW PLAYING • TAP FOR ALL ${APP_MUSIC_TRACKS.size}"
                            } else {
                                "THIS WEEK'S SONGS • ${APP_MUSIC_TRACKS.size} TRACKS"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                            ),
                            color = if (musicState.isPlaying) ChristmasGold else FrostIce,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = activeTrack?.title ?: "Winterland Music Box",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = SnowPure,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (activeTrack != null) {
                            "${activeTrack.artist} • Tap to view all ${APP_MUSIC_TRACKS.size} songs"
                        } else {
                            previewNames
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostIce.copy(alpha = 0.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Quick Play / Pause button (48.dp default IconButton target)
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("home_music_play_pause_button"),
                ) {
                    Icon(
                        imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (musicState.isPlaying) "Pause song" else "Play songs",
                        tint = if (musicState.isPlaying) ChristmasGold else FrostCyan,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
    }
}


