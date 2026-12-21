package com.example.ui.music

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SnowCapOverlay
import com.example.ui.theme.ChristmasCrimson
import com.example.ui.theme.ChristmasGold
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.FrostDeepBlue
import com.example.ui.theme.FrostGlassBorder
import com.example.ui.theme.FrostGlassElevated
import com.example.ui.theme.FrostGlassSurface
import com.example.ui.theme.FrostIce
import com.example.ui.theme.FrostNightBg
import com.example.ui.theme.SnowPure
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicPlayerSheet(
    state: MusicPlayerState,
    onSelectTrack: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentTrack = state.currentTrack ?: APP_MUSIC_TRACKS.first()
    val currentIndex = state.currentTrackIndex ?: 0

    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableFloatStateOf(0f) }

    val sliderMax = state.durationMs.coerceAtLeast(1).toFloat()
    val sliderValue = if (isDraggingSlider) {
        dragPositionMs.coerceIn(0f, sliderMax)
    } else {
        state.positionMs.toFloat().coerceIn(0f, sliderMax)
    }

    val pulseTransition = rememberInfiniteTransition(label = "music_pulse")
    val discScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (state.isPlaying) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "disc_scale",
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FrostNightBg,
        contentColor = SnowPure,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xFF0E233F),
                        0.38f to FrostNightBg,
                        1f to Color(0xFF040A14),
                    )
                ),
        ) {
            SnowCapOverlay(
                height = 20.dp,
                icicleAlpha = 0.85f,
                modifier = Modifier.align(Alignment.TopCenter),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(top = 18.dp, bottom = 16.dp),
            ) {
                // Sheet Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(FrostIce.copy(alpha = 0.45f)),
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = null,
                                tint = FrostCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "THIS WEEK'S SONGS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.2.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ChristmasGold,
                            )
                        }
                        Text(
                            text = "Winterland Music Box",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = SnowPure,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("music_sheet_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close music player",
                            tint = FrostIce,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Now Playing Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = FrostGlassElevated,
                    border = BorderStroke(
                        width = 1.4.dp,
                        brush = Brush.horizontalGradient(
                            listOf(FrostCyan, ChristmasGold.copy(alpha = 0.85f), FrostIce)
                        ),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .scale(discScale)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            if (state.isPlaying) {
                                                listOf(FrostCyan, FrostDeepBlue, ChristmasCrimson)
                                            } else {
                                                listOf(FrostDeepBlue, Color(0xFF1E3A5F))
                                            }
                                        )
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                                    contentDescription = if (state.isPlaying) "Playing" else "Music",
                                    tint = SnowPure,
                                    modifier = Modifier.size(28.dp),
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (state.isPlaying) {
                                        ChristmasGold.copy(alpha = 0.2f)
                                    } else {
                                        FrostCyan.copy(alpha = 0.16f)
                                    },
                                ) {
                                    Text(
                                        text = if (state.isPlaying) {
                                            "NOW PLAYING • ${currentIndex + 1}/${APP_MUSIC_TRACKS.size}"
                                        } else {
                                            "TRACK ${currentIndex + 1}/${APP_MUSIC_TRACKS.size} • ${currentTrack.tag}"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp,
                                        ),
                                        color = if (state.isPlaying) ChristmasGold else FrostIce,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                                Text(
                                    text = currentTrack.title,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = SnowPure,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = currentTrack.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FrostIce.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (!state.errorMessage.isNullOrBlank()) {
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFCA5A5),
                            )
                        }

                        // Progress Slider
                        Column {
                            Slider(
                                value = sliderValue,
                                onValueChange = { newVal ->
                                    isDraggingSlider = true
                                    dragPositionMs = newVal
                                },
                                onValueChangeFinished = {
                                    isDraggingSlider = false
                                    if (state.durationMs > 0) {
                                        onSeekTo(dragPositionMs.toInt())
                                    }
                                },
                                valueRange = 0f..sliderMax,
                                enabled = state.currentTrackIndex != null && state.durationMs > 0,
                                colors = SliderDefaults.colors(
                                    thumbColor = ChristmasGold,
                                    activeTrackColor = FrostCyan,
                                    inactiveTrackColor = FrostGlassBorder.copy(alpha = 0.35f),
                                    disabledThumbColor = FrostIce.copy(alpha = 0.4f),
                                    disabledActiveTrackColor = FrostIce.copy(alpha = 0.25f),
                                    disabledInactiveTrackColor = FrostGlassBorder.copy(alpha = 0.2f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("music_seek_slider"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = formatTrackTime(sliderValue.toInt()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FrostIce.copy(alpha = 0.78f),
                                )
                                Text(
                                    text = formatTrackTime(state.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FrostIce.copy(alpha = 0.78f),
                                )
                            }
                        }

                        // Playback Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onStop,
                                enabled = state.currentTrackIndex != null,
                                modifier = Modifier.testTag("music_stop_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "Stop music",
                                    tint = if (state.currentTrackIndex != null) FrostIce else TextMuted,
                                    modifier = Modifier.size(26.dp),
                                )
                            }

                            IconButton(
                                onClick = onPrevious,
                                modifier = Modifier.testTag("music_prev_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = "Previous song",
                                    tint = SnowPure,
                                    modifier = Modifier.size(32.dp),
                                )
                            }

                            Surface(
                                onClick = onTogglePlayPause,
                                shape = CircleShape,
                                color = FrostCyan,
                                shadowElevation = 8.dp,
                                border = BorderStroke(2.dp, SnowPure.copy(alpha = 0.85f)),
                                modifier = Modifier
                                    .size(58.dp)
                                    .testTag("music_play_pause_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (state.isPlaying) "Pause song" else "Play song",
                                        tint = FrostNightBg,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }

                            IconButton(
                                onClick = onNext,
                                modifier = Modifier.testTag("music_next_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "Next song",
                                    tint = SnowPure,
                                    modifier = Modifier.size(32.dp),
                                )
                            }

                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${APP_MUSIC_TRACKS.size} ♪",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = ChristmasGold,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "ALL ${APP_MUSIC_TRACKS.size} SONGS — TAP TO PLAY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(APP_MUSIC_TRACKS, key = { _, track -> track.id }) { index, track ->
                        val isSelected = state.currentTrackIndex == index
                        val isTrackPlaying = isSelected && state.isPlaying
                        TrackRowItem(
                            index = index,
                            track = track,
                            isSelected = isSelected,
                            isPlaying = isTrackPlaying,
                            onClick = {
                                if (isSelected) {
                                    onTogglePlayPause()
                                } else {
                                    onSelectTrack(index)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackRowItem(
    index: Int,
    track: MusicTrack,
    isSelected: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) Color(0xFF132E4F) else FrostGlassSurface,
        border = BorderStroke(
            width = if (isSelected) 1.4.dp else 1.dp,
            color = if (isSelected) FrostCyan else FrostGlassBorder.copy(alpha = 0.28f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("music_track_${track.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSelected) FrostCyan.copy(alpha = 0.22f)
                        else Color(0xFF0A1628)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isPlaying) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Playing ${track.title}",
                        tint = ChristmasGold,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Text(
                        text = (index + 1).toString(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (isSelected) FrostCyan else FrostIce.copy(alpha = 0.72f),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (isSelected) SnowPure else SnowPure.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) FrostIce else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isSelected) ChristmasGold.copy(alpha = 0.18f) else Color(0xFF10223A),
                    ) {
                        Text(
                            text = track.tag,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (isSelected) ChristmasGold else FrostIce.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) FrostCyan else Color(0xFF132A45)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause ${track.title}" else "Play ${track.title}",
                    tint = if (isSelected) FrostNightBg else FrostIce,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
