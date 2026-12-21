package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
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
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.SnowDrift
import com.example.ui.theme.SnowPure
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val BURST_DURATION_SEC = 1.25f
private const val MAX_ACTIVE_BURSTS = 6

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

/**
 * Full-screen non-blocking Winterland layer providing:
 * 1. Continuous parallax snowfall across the entire app
 * 2. Tap-anywhere Winterland icy burst + "Happy Merry Christmas!" floating celebration
 *
 * Uses [PointerEventPass.Initial] without consuming pointer events, so buttons,
 * scrolling, inputs, and dialogs continue to work normally.
 */
@Composable
fun WinterlandOverlay(
    modifier: Modifier = Modifier,
    snowflakeCount: Int = 52,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val bursts = remember { mutableStateListOf<TapBurst>() }
    var nextBurstId by remember { mutableLongStateOf(0L) }
    var latestFrameNanos by remember { mutableLongStateOf(0L) }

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

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { frameNanos ->
                latestFrameNanos = frameNanos
                if (bursts.isNotEmpty()) {
                    bursts.removeAll { burst ->
                        (frameNanos - burst.startNanos) / 1_000_000_000f > BURST_DURATION_SEC
                    }
                }
            }
        }
    }

    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(density) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val downChange = event.changes.firstOrNull { it.changedToDown() }
                        if (downChange != null && latestFrameNanos > 0L) {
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
                    }
                }
            },
    ) {
        content()

        // Non-touch-intercepting visual canvas above screens for continuous snow & tap bursts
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

            // 2. Tap-anywhere Winterland Burst + Happy Merry Christmas floating badge
            val gravityPx = 110.dp.toPx()
            val maxRingRadius = 64.dp.toPx()
            val riseDistPx = 68.dp.toPx()

            for (burst in bursts) {
                val elapsed = (latestFrameNanos - burst.startNanos) / 1_000_000_000f
                if (elapsed < 0f || elapsed > BURST_DURATION_SEC) continue
                val t = (elapsed / BURST_DURATION_SEC).coerceIn(0f, 1f)
                val easeOut = 1f - (1f - t) * (1f - t) * (1f - t)
                val fadeAlpha = (1f - t).coerceIn(0f, 1f)

                // Expanding frost shockwave rings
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

                // Radial snowflakes, ice shards & Christmas sparkles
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

                // Floating "Happy Merry Christmas!" frosted pill badge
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
            // Small side barbs on each arm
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

        // Soft top frost glow under the snow lip
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(FrostIce.copy(alpha = 0.28f), Color.Transparent),
                startY = 0f,
                endY = h,
            ),
            size = Size(w, h),
        )

        // Small translucent icicles hanging beneath snow mounds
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

        // Main fluffy sculpted snowdrift bank across top edge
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

        // Subtle sparkling dots resting on the snow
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

        // Blue right arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -35f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 55f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 150f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
        )
        // Red top arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 220f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
        )
        // Horizontal blue crossbar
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
