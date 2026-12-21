package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.ChristmasCrimson
import com.example.ui.theme.ChristmasGold
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.FrostIce
import com.example.ui.theme.FrostNightBg
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.SnowDrift
import com.example.ui.theme.SnowPure
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private const val BURST_DURATION_SEC = 1.25f
private const val MAX_ACTIVE_BURSTS = 6
private const val SNOW_FILL_DURATION_SEC = 330f // 5.5 minutes to cover the full screen when idle
private const val TAP_PAUSE_WINDOW_SEC = 2.0f   // Active tapping pauses accumulation briefly
private const val INITIAL_DUST_FILL = 0.025f    // Light bottom starter drift so players notice it right away
private const val MAX_WIPE_STAMPS = 420
private const val MAX_PUFFS = 40

private data class SnowflakeSeed(
    val xFrac: Float,
    val yOffsetFrac: Float,
    val speedFracPerSec: Float,
    val radiusDp: Float,
    val swayAmpDp: Float,
    val swayFreq: Float,
    val phase: Float,
    val alpha: Float,
    val isCrystal: Boolean,
)

private data class SnowTextureDot(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val isSparkle: Boolean,
)

private data class BurstParticle(
    val angleRad: Float,
    val speedPxPerSec: Float,
    val sizePx: Float,
    val spinDegPerSec: Float,
    val kind: Int, // 0 = snowflake, 1 = ice shard, 2 = gold sparkle
    val color: Color,
)

private data class TapBurst(
    val id: Long,
    val origin: Offset,
    val startNanos: Long,
    val greeting: String,
    val particles: List<BurstParticle>,
)

private data class WipeStamp(
    val xFrac: Float,
    val yFrac: Float,
    val radiusPx: Float,
)

private data class SnowPuff(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radiusPx: Float,
    val startNanos: Long,
)

/**
 * Full-screen Winterland layer providing:
 * 1. Continuous parallax snowfall across the entire app
 * 2. Bottom-up gradual snow accumulation (fills the screen over ~5.5 minutes when idle;
 *    pauses briefly whenever players actively tap)
 * 3. Finger sketch / scratch-to-erase wiping on the accumulated snowbank (with snow puffs
 *    and gradual melt-back), plus a quick "CLEAR" pill fallback when snow grows deep
 * 4. Tap-anywhere Winterland icy burst + "Happy Merry Christmas!" floating celebration
 *
 * Uses [PointerEventPass.Initial] without consuming pointer events, so buttons,
 * scrolling, inputs, and dialogs remain responsive.
 */
@Composable
fun WinterlandOverlay(
    modifier: Modifier = Modifier,
    snowflakeCount: Int = 52,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val bursts = remember { mutableStateListOf<TapBurst>() }
    val wipeStamps = remember { mutableStateListOf<WipeStamp>() }
    val snowPuffs = remember { mutableStateListOf<SnowPuff>() }

    var nextBurstId by remember { mutableLongStateOf(0L) }
    var latestFrameNanos by remember { mutableLongStateOf(0L) }
    var lastFrameNanos by remember { mutableLongStateOf(0L) }
    var lastInteractionNanos by remember { mutableLongStateOf(0L) }
    var snowFill by remember { mutableFloatStateOf(INITIAL_DUST_FILL) }
    var containerWidthPx by remember { mutableFloatStateOf(1f) }
    var containerHeightPx by remember { mutableFloatStateOf(1f) }

    val flakes = remember(snowflakeCount) {
        val rng = Random(20261225)
        List(snowflakeCount) { idx ->
            val depth = rng.nextFloat() // 0 = far, 1 = near
            SnowflakeSeed(
                xFrac = rng.nextFloat(),
                yOffsetFrac = rng.nextFloat(),
                speedFracPerSec = 0.045f + depth * 0.11f,
                radiusDp = 1.4f + depth * 3.4f,
                swayAmpDp = 6f + depth * 18f,
                swayFreq = 0.7f + rng.nextFloat() * 1.3f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                alpha = 0.35f + depth * 0.55f,
                isCrystal = idx % 7 == 0 && depth > 0.45f,
            )
        }
    }

    val textureDots = remember {
        val rng = Random(12252026)
        List(95) { i ->
            SnowTextureDot(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                radiusDp = if (i % 5 == 0) 2.6f else 1.2f + rng.nextFloat() * 1.6f,
                isSparkle = i % 6 == 0,
            )
        }
    }

    fun clearAllSnow(origin: Offset?) {
        snowFill = 0f
        wipeStamps.clear()
        lastInteractionNanos = latestFrameNanos
        // Spawn a crisp celebratory frost burst when clearing snow
        if (latestFrameNanos > 0L) {
            val center = origin ?: Offset(containerWidthPx * 0.5f, containerHeightPx * 0.25f)
            val rng = Random(latestFrameNanos xor 999L)
            val particles = List(20) { i ->
                val spreadAngle = (i.toFloat() / 20f) * (2f * PI.toFloat())
                val speedDp = 80f + rng.nextFloat() * 145f
                val kind = i % 3
                val color = when (kind) {
                    0 -> SnowPure
                    1 -> FrostCyan
                    else -> ChristmasGold
                }
                BurstParticle(
                    angleRad = spreadAngle,
                    speedPxPerSec = with(density) { speedDp.dp.toPx() },
                    sizePx = with(density) { (5f + rng.nextFloat() * 5f).dp.toPx() },
                    spinDegPerSec = (if (rng.nextBoolean()) 1f else -1f) * 160f,
                    kind = kind,
                    color = color,
                )
            }
            bursts.add(
                TapBurst(
                    id = nextBurstId++,
                    origin = center,
                    startNanos = latestFrameNanos,
                    greeting = "Happy Merry Christmas!",
                    particles = particles,
                )
            )
            while (bursts.size > MAX_ACTIVE_BURSTS) bursts.removeAt(0)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { frameNanos ->
                val prev = lastFrameNanos
                lastFrameNanos = frameNanos
                latestFrameNanos = frameNanos

                if (prev > 0L) {
                    val dt = ((frameNanos - prev) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    val idleSec = if (lastInteractionNanos == 0L) {
                        999f
                    } else {
                        (frameNanos - lastInteractionNanos) / 1_000_000_000f
                    }
                    // Accumulate smoothly bottom-up over ~5.5 min when player is not actively tapping
                    if (idleSec >= TAP_PAUSE_WINDOW_SEC && snowFill < 1f) {
                        snowFill = (snowFill + dt / SNOW_FILL_DURATION_SEC).coerceAtMost(1f)
                        // When snow fills steadily higher while idle, let fresh snowfall slowly cover old wipe marks
                        if (wipeStamps.isNotEmpty() && snowFill > 0.25f && idleSec > 10f && (frameNanos / 350_000_000L) != (prev / 350_000_000L)) {
                            wipeStamps.removeAt(0)
                        }
                    }
                }

                if (bursts.isNotEmpty()) {
                    bursts.removeAll { burst ->
                        (frameNanos - burst.startNanos) / 1_000_000_000f > BURST_DURATION_SEC
                    }
                }
                if (snowPuffs.isNotEmpty()) {
                    snowPuffs.removeAll { puff ->
                        (frameNanos - puff.startNanos) / 1_000_000_000f > 0.55f
                    }
                }
            }
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val wipeBrushRadiusPx = with(density) { 40.dp.toPx() }
    val minStampDistPx = with(density) { 11.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(density) {
                awaitPointerEventScope {
                    var lastDragPos: Offset? = null
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        containerWidthPx = w
                        containerHeightPx = h

                        val downChange = event.changes.firstOrNull { it.changedToDown() }
                        if (downChange != null && latestFrameNanos > 0L) {
                            lastInteractionNanos = latestFrameNanos
                            lastDragPos = downChange.position
                            val rng = Random(latestFrameNanos xor nextBurstId)
                            val particleList = List(16) { i ->
                                val spreadAngle = (i.toFloat() / 16f) * (2f * PI.toFloat()) +
                                    (rng.nextFloat() - 0.5f) * 0.28f
                                val speedDp = 68f + rng.nextFloat() * 125f
                                val kind = when {
                                    i % 3 == 0 -> 0 // snowflake
                                    i % 3 == 1 -> 1 // ice shard
                                    else -> 2       // festive sparkle
                                }
                                val color = when (kind) {
                                    0 -> SnowPure
                                    1 -> if (i % 2 == 0) FrostCyan else AuroraMint
                                    else -> if (i % 4 == 0) ChristmasCrimson else ChristmasGold
                                }
                                BurstParticle(
                                    angleRad = spreadAngle,
                                    speedPxPerSec = with(density) { speedDp.dp.toPx() },
                                    sizePx = with(density) { (4.5f + rng.nextFloat() * 5f).dp.toPx() },
                                    spinDegPerSec = (if (rng.nextBoolean()) 1f else -1f) * (90f + rng.nextFloat() * 180f),
                                    kind = kind,
                                    color = color,
                                )
                            }
                            val greeting = if (nextBurstId % 2L == 0L) {
                                "Happy Merry Christmas!"
                            } else {
                                "Merry Christmas • Winterland"
                            }
                            val burst = TapBurst(
                                id = nextBurstId++,
                                origin = downChange.position,
                                startNanos = latestFrameNanos,
                                greeting = greeting,
                                particles = particleList,
                            )
                            bursts.add(burst)
                            while (bursts.size > MAX_ACTIVE_BURSTS) {
                                bursts.removeAt(0)
                            }
                        }

                        // Detect finger sketch / wipe over the accumulated snowbank
                        val moveChange = event.changes.firstOrNull { it.pressed }
                        if (moveChange != null && snowFill > 0.01f && latestFrameNanos > 0L) {
                            val pos = moveChange.position
                            val prev = lastDragPos
                            val snowTopY = h * (1f - snowFill) - 24f
                            if (pos.y >= snowTopY) {
                                val dist = if (prev != null) hypot(pos.x - prev.x, pos.y - prev.y) else 0f
                                if (prev == null || dist >= minStampDistPx) {
                                    lastInteractionNanos = latestFrameNanos
                                    lastDragPos = pos
                                    wipeStamps.add(
                                        WipeStamp(
                                            xFrac = (pos.x / w).coerceIn(0f, 1f),
                                            yFrac = (pos.y / h).coerceIn(0f, 1f),
                                            radiusPx = wipeBrushRadiusPx,
                                        )
                                    )
                                    while (wipeStamps.size > MAX_WIPE_STAMPS) {
                                        wipeStamps.removeAt(0)
                                    }

                                    // Each wipe stroke gently melts down the snowbank too
                                    if (dist >= minStampDistPx) {
                                        val meltStep = (dist / h) * 0.075f
                                        snowFill = (snowFill - meltStep).coerceAtLeast(0f)
                                        if (snowFill <= 0.012f) {
                                            snowFill = 0f
                                            wipeStamps.clear()
                                        }

                                        // Spawn fluffy snow puff particles at fingertip
                                        val rng = Random(latestFrameNanos xor wipeStamps.size.toLong())
                                        repeat(2) {
                                            snowPuffs.add(
                                                SnowPuff(
                                                    x = pos.x + (rng.nextFloat() - 0.5f) * 28f,
                                                    y = pos.y + (rng.nextFloat() - 0.5f) * 18f,
                                                    vx = (rng.nextFloat() - 0.5f) * 120f,
                                                    vy = -40f - rng.nextFloat() * 90f,
                                                    radiusPx = with(density) { (3.5f + rng.nextFloat() * 4.5f).dp.toPx() },
                                                    startNanos = latestFrameNanos,
                                                )
                                            )
                                        }
                                        while (snowPuffs.size > MAX_PUFFS) snowPuffs.removeAt(0)
                                    }
                                }
                            }
                        }

                        if (event.changes.any { it.changedToUpIgnoreConsumed() }) {
                            lastDragPos = null
                        }
                    }
                }
            },
    ) {
        content()

        // Layer 1: Accumulated bottom-up snowbank with real scratch-to-erase (BlendMode.Clear)
        if (snowFill > 0.004f) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
            ) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas
                val fill = snowFill.coerceIn(0f, 1f)
                val baseTopY = h * (1f - fill)
                val waveAmp = (18.dp.toPx() * (1f - fill * 0.65f)).coerceAtLeast(0f)

                // Back glacier crest for lush 3D snowbank depth
                if (fill < 0.99f) {
                    val backTopY = (baseTopY - 12.dp.toPx() * (1f - fill)).coerceAtLeast(0f)
                    val backPath = Path().apply {
                        moveTo(0f, h)
                        lineTo(0f, backTopY + waveAmp * 0.5f)
                        cubicTo(
                            w * 0.28f, backTopY - waveAmp * 0.8f,
                            w * 0.52f, backTopY + waveAmp * 1.1f,
                            w * 0.78f, backTopY - waveAmp * 0.5f,
                        )
                        cubicTo(
                            w * 0.90f, backTopY - waveAmp * 0.9f,
                            w * 0.96f, backTopY + waveAmp * 0.3f,
                            w, backTopY + waveAmp * 0.2f,
                        )
                        lineTo(w, h)
                        close()
                    }
                    drawPath(
                        path = backPath,
                        color = FrostIce.copy(alpha = 0.68f),
                    )
                }

                // Main thick pure-white sculpted snowbank
                val frontPath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, baseTopY + waveAmp * 0.2f)
                    cubicTo(
                        w * 0.22f, baseTopY + waveAmp * 1.0f,
                        w * 0.45f, baseTopY - waveAmp * 1.0f,
                        w * 0.72f, baseTopY + waveAmp * 0.8f,
                    )
                    cubicTo(
                        w * 0.86f, baseTopY + waveAmp * 1.2f,
                        w * 0.94f, baseTopY - waveAmp * 0.4f,
                        w, baseTopY + waveAmp * 0.2f,
                    )
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = frontPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(SnowPure, SnowDrift, Color(0xFFCDE7FB)),
                        startY = baseTopY.coerceAtLeast(0f),
                        endY = h,
                    ),
                )

                // Soft ice sheen & crystalline sparkle dots resting inside the snowbank
                for (dot in textureDots) {
                    val dy = baseTopY + dot.yFrac * (h - baseTopY + 12f)
                    if (dy in baseTopY..h) {
                        val dx = dot.xFrac * w
                        if (dot.isSparkle) {
                            drawCircle(
                                color = SnowPure.copy(alpha = 0.9f),
                                radius = dot.radiusDp.dp.toPx(),
                                center = Offset(dx, dy),
                            )
                        } else {
                            drawCircle(
                                color = FrostCyan.copy(alpha = 0.16f),
                                radius = dot.radiusDp.dp.toPx(),
                                center = Offset(dx, dy),
                            )
                        }
                    }
                }

                // Carve clean transparent wipe holes wherever the player sketched/rubbed
                for (stamp in wipeStamps) {
                    drawCircle(
                        color = Color.Transparent,
                        radius = stamp.radiusPx,
                        center = Offset(stamp.xFrac * w, stamp.yFrac * h),
                        blendMode = BlendMode.Clear,
                    )
                }
                // Soft frosty rim hint around the wiped window edges
                for (stamp in wipeStamps) {
                    drawCircle(
                        color = FrostIce.copy(alpha = 0.14f),
                        radius = stamp.radiusPx * 1.07f,
                        center = Offset(stamp.xFrac * w, stamp.yFrac * h),
                        style = Stroke(width = 3.dp.toPx()),
                        blendMode = BlendMode.DstOver,
                    )
                }
            }
        }

        // Layer 2: Non-blocking continuous snowfall, snow wipe puffs & tap-anywhere bursts
        Canvas(modifier = Modifier.fillMaxSize()) {
            val timeSec = latestFrameNanos / 1_000_000_000f
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f || latestFrameNanos == 0L) return@Canvas

            // 1. Continuous Falling Snowfall
            for (flake in flakes) {
                val progress = (flake.yOffsetFrac + timeSec * flake.speedFracPerSec) % 1.08f - 0.04f
                val swayPx = sin(timeSec * flake.swayFreq + flake.phase) * flake.swayAmpDp.dp.toPx()
                val x = ((flake.xFrac * w + swayPx) % w + w) % w
                val y = progress * h
                val r = flake.radiusDp.dp.toPx()
                val center = Offset(x, y)

                if (flake.isCrystal) {
                    drawSnowflakeCrystal(
                        center = center,
                        radius = r * 1.45f,
                        color = SnowPure.copy(alpha = flake.alpha),
                        rotationDeg = timeSec * 28f + flake.phase * 40f,
                    )
                } else {
                    if (r > 3.dp.toPx()) {
                        drawCircle(
                            color = FrostIce.copy(alpha = flake.alpha * 0.28f),
                            radius = r * 2.0f,
                            center = center,
                        )
                    }
                    drawCircle(
                        color = SnowPure.copy(alpha = flake.alpha),
                        radius = r,
                        center = center,
                    )
                }
            }

            // 2. Fingertip snow-wipe puffs while scratching away snow
            for (puff in snowPuffs) {
                val elapsed = (latestFrameNanos - puff.startNanos) / 1_000_000_000f
                val pt = (elapsed / 0.55f).coerceIn(0f, 1f)
                val px = puff.x + puff.vx * elapsed
                val py = puff.y + puff.vy * elapsed + 160f * elapsed * elapsed
                drawCircle(
                    color = SnowPure.copy(alpha = (1f - pt) * 0.9f),
                    radius = puff.radiusPx * (1f + pt * 0.35f),
                    center = Offset(px, py),
                )
            }

            // 3. Tap-anywhere Winterland Burst + Happy Merry Christmas floating badge
            val gravityPx = 110.dp.toPx()
            val maxRingRadius = 64.dp.toPx()
            val riseDistPx = 68.dp.toPx()

            for (burst in bursts) {
                val elapsed = (latestFrameNanos - burst.startNanos) / 1_000_000_000f
                if (elapsed < 0f || elapsed > BURST_DURATION_SEC) continue
                val t = (elapsed / BURST_DURATION_SEC).coerceIn(0f, 1f)
                val easeOut = 1f - (1f - t) * (1f - t) * (1f - t)
                val fadeAlpha = (1f - t).coerceIn(0f, 1f)

                if (t < 0.72f) {
                    val ringT = (t / 0.72f).coerceIn(0f, 1f)
                    val ringEase = 1f - (1f - ringT) * (1f - ringT)
                    val ringAlpha = (1f - ringT).coerceIn(0f, 1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                FrostCyan.copy(alpha = 0.28f * ringAlpha),
                                Color.Transparent,
                            ),
                            center = burst.origin,
                            radius = (maxRingRadius * ringEase).coerceAtLeast(1f),
                        ),
                        radius = maxRingRadius * ringEase,
                        center = burst.origin,
                    )
                    drawCircle(
                        color = SnowPure.copy(alpha = 0.9f * ringAlpha),
                        radius = maxRingRadius * ringEase,
                        center = burst.origin,
                        style = Stroke(width = (3.5.dp.toPx() * (1f - ringT)).coerceAtLeast(0.8f)),
                    )
                    drawCircle(
                        color = FrostCyan.copy(alpha = 0.75f * ringAlpha),
                        radius = (maxRingRadius * ringEase * 0.65f).coerceAtLeast(1f),
                        center = burst.origin,
                        style = Stroke(width = (2.dp.toPx() * (1f - ringT)).coerceAtLeast(0.6f)),
                    )
                }

                for (p in burst.particles) {
                    val dist = p.speedPxPerSec * easeOut * 0.62f
                    val px = burst.origin.x + cos(p.angleRad) * dist
                    val py = burst.origin.y + sin(p.angleRad) * dist + 0.5f * gravityPx * elapsed * elapsed
                    val pAlpha = (fadeAlpha * 1.15f).coerceIn(0f, 1f)
                    val pColor = p.color.copy(alpha = pAlpha)
                    val scaledSize = p.sizePx * (1f - t * 0.35f)
                    val rot = p.spinDegPerSec * elapsed

                    when (p.kind) {
                        0 -> drawSnowflakeCrystal(
                            center = Offset(px, py),
                            radius = scaledSize * 1.15f,
                            color = pColor,
                            rotationDeg = rot,
                        )
                        1 -> drawIceShard(
                            center = Offset(px, py),
                            size = scaledSize,
                            color = pColor,
                            rotationDeg = rot,
                        )
                        else -> drawSparkleStar(
                            center = Offset(px, py),
                            radius = scaledSize * 0.95f,
                            color = pColor,
                            rotationDeg = rot * 0.5f,
                        )
                    }
                }

                val textAlpha = when {
                    t < 0.14f -> t / 0.14f
                    t > 0.68f -> ((1f - t) / 0.32f).coerceIn(0f, 1f)
                    else -> 1f
                }
                if (textAlpha > 0.02f) {
                    val style = TextStyle(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 0.6.sp,
                        color = ChristmasGold.copy(alpha = textAlpha),
                    )
                    val measured = textMeasurer.measure(burst.greeting, style = style)
                    val padH = 11.dp.toPx()
                    val padV = 4.dp.toPx()
                    val pillW = measured.size.width + padH * 2f
                    val pillH = measured.size.height + padV * 2f

                    val rawX = burst.origin.x - pillW / 2f
                    val pillX = rawX.coerceIn(10.dp.toPx(), (w - pillW - 10.dp.toPx()).coerceAtLeast(10.dp.toPx()))
                    val pillY = (burst.origin.y - 34.dp.toPx() - riseDistPx * easeOut)
                        .coerceIn(16.dp.toPx(), (h - pillH - 16.dp.toPx()).coerceAtLeast(16.dp.toPx()))

                    drawRoundRect(
                        color = FrostNightBg.copy(alpha = 0.82f * textAlpha),
                        topLeft = Offset(pillX, pillY),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                    )
                    drawRoundRect(
                        color = FrostCyan.copy(alpha = 0.75f * textAlpha),
                        topLeft = Offset(pillX, pillY),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(pillX + padH, pillY + padV),
                    )
                }
            }
        }

        // Layer 3: Smart non-intrusive pill once snow piles noticeably high — scratch hint + quick Clear Snow button
        AnimatedVisibility(
            visible = snowFill >= 0.14f,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 8.dp, start = 16.dp, end = 16.dp),
        ) {
            val pct = (snowFill * 100f).toInt().coerceIn(1, 100)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = FrostNightBg.copy(alpha = 0.88f),
                border = BorderStroke(1.2.dp, FrostCyan.copy(alpha = 0.8f)),
                shadowElevation = 6.dp,
                modifier = Modifier.testTag("snow_clear_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = FrostCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (pct >= 98) "Full Snow! Rub screen to erase" else "Snow $pct% • Rub to erase",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SnowPure,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = FrostCyan,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp)
                            .clickable { clearAllSnow(null) }
                            .testTag("clear_snow_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = "Clear all snow",
                                tint = FrostNightBg,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "CLEAR",
                                fontFamily = RajdhaniFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 0.8.sp,
                                color = FrostNightBg,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawSnowflakeCrystal(
    center: Offset,
    radius: Float,
    color: Color,
    rotationDeg: Float,
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val stroke = (radius * 0.22f).coerceAtLeast(1f)
        for (k in 0 until 3) {
            val angle = k * (PI.toFloat() / 3f)
            val dx = cos(angle) * radius
            val dy = sin(angle) * radius
            drawLine(
                color = color,
                start = Offset(center.x - dx, center.y - dy),
                end = Offset(center.x + dx, center.y + dy),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            val branch = radius * 0.42f
            for (dir in listOf(-1f, 1f)) {
                val bx = center.x + dx * 0.62f * dir
                val by = center.y + dy * 0.62f * dir
                val leftAngle = angle + dir * 0.7f
                val rightAngle = angle - dir * 0.7f
                drawLine(
                    color = color,
                    start = Offset(bx, by),
                    end = Offset(bx + cos(leftAngle) * branch * dir, by + sin(leftAngle) * branch * dir),
                    strokeWidth = stroke * 0.8f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(bx, by),
                    end = Offset(bx + cos(rightAngle) * branch * dir, by + sin(rightAngle) * branch * dir),
                    strokeWidth = stroke * 0.8f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

private fun DrawScope.drawIceShard(
    center: Offset,
    size: Float,
    color: Color,
    rotationDeg: Float,
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - size * 1.3f)
            lineTo(center.x + size * 0.55f, center.y)
            lineTo(center.x, center.y + size * 1.15f)
            lineTo(center.x - size * 0.55f, center.y)
            close()
        }
        drawPath(path = path, color = color)
    }
}

private fun DrawScope.drawSparkleStar(
    center: Offset,
    radius: Float,
    color: Color,
    rotationDeg: Float,
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val inner = radius * 0.28f
        val path = Path().apply {
            moveTo(center.x, center.y - radius)
            lineTo(center.x + inner, center.y - inner)
            lineTo(center.x + radius, center.y)
            lineTo(center.x + inner, center.y + inner)
            lineTo(center.x, center.y + radius)
            lineTo(center.x - inner, center.y + inner)
            lineTo(center.x - radius, center.y)
            lineTo(center.x - inner, center.y - inner)
            close()
        }
        drawPath(path = path, color = color)
    }
}

/**
 * Sculpted snowdrift cap + delicate hanging icicles perched along the top edge
 * of banners, hero cards, tournament cards, and the Winterland Sign-In glass card.
 */
@Composable
fun SnowCapOverlay(
    modifier: Modifier = Modifier,
    height: Dp = 20.dp,
    icicleAlpha: Float = 0.82f,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(FrostIce.copy(alpha = 0.28f), Color.Transparent),
                startY = 0f,
                endY = h,
            ),
            size = Size(w, h),
        )

        val icicleXs = listOf(0.08f, 0.19f, 0.31f, 0.44f, 0.58f, 0.71f, 0.84f, 0.93f)
        icicleXs.forEachIndexed { i, fx ->
            val ix = w * fx
            val halfW = if (i % 2 == 0) 3.8.dp.toPx() else 2.6.dp.toPx()
            val len = h * if (i % 3 == 0) 0.95f else 0.68f
            val iciclePath = Path().apply {
                moveTo(ix - halfW, h * 0.32f)
                lineTo(ix + halfW, h * 0.32f)
                lineTo(ix, len)
                close()
            }
            drawPath(
                path = iciclePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        SnowDrift.copy(alpha = icicleAlpha),
                        FrostCyan.copy(alpha = icicleAlpha * 0.55f),
                    ),
                ),
            )
        }

        val snowPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.42f)
            cubicTo(w * 0.91f, h * 0.78f, w * 0.80f, h * 0.18f, w * 0.70f, h * 0.52f)
            cubicTo(w * 0.60f, h * 0.82f, w * 0.48f, h * 0.22f, w * 0.37f, h * 0.55f)
            cubicTo(w * 0.26f, h * 0.84f, w * 0.14f, h * 0.24f, 0f, h * 0.52f)
            close()
        }
        drawPath(
            path = snowPath,
            brush = Brush.verticalGradient(
                colors = listOf(SnowPure, SnowDrift),
                startY = 0f,
                endY = h * 0.8f,
            ),
        )

        listOf(0.14f, 0.34f, 0.55f, 0.78f, 0.90f).forEachIndexed { i, fx ->
            drawCircle(
                color = SnowPure.copy(alpha = 0.95f),
                radius = if (i % 2 == 0) 1.8.dp.toPx() else 1.2.dp.toPx(),
                center = Offset(w * fx, h * (0.22f + (i % 2) * 0.1f)),
            )
        }
    }
}

/**
 * Crisp 4-color geometric Google "G" emblem for the Google Sign-In button.
 */
@Composable
fun GoogleLogoIcon(modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val strokeW = size.minDimension * 0.19f
        val pad = strokeW / 2f
        val arcSize = Size(size.width - strokeW, size.height - strokeW)
        val topLeft = Offset(pad, pad)

        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -35f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 55f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 150f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
        )
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 220f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
        )
        val midY = size.height / 2f
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, midY),
            end = Offset(size.width * 0.94f, midY),
            strokeWidth = strokeW,
            cap = StrokeCap.Butt,
        )
    }
}
