package com.example.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Admin Console design tokens (inspired by reference dashboard screenshots)
object AdminColors {
    val TopBarBg = Color(0xFF2E3442)
    val TopBarDivider = Color(0xFF3E4658)
    val CanvasBg = Color(0xFFF1F5F9)
    val CardBg = Color(0xFFFFFFFF)
    val CardElevated = Color(0xFFF8FAFC)
    val CardBorder = Color(0xFFE2E8F0)

    val DrawerBg = Color(0xFF0E111A)
    val DrawerDivider = Color(0xFF1F2536)
    val DrawerSectionLabel = Color(0xFF64748B)
    val DrawerItemText = Color(0xFF94A3B8)
    val DrawerItemIcon = Color(0xFF7B89A6)
    val DrawerActiveStart = Color(0xFF5B82FF)
    val DrawerActiveEnd = Color(0xFF9366FF)

    val ExitBorder = Color(0xFF9E3A42)
    val ExitBg = Color(0xFF3B242B)
    val ExitText = Color(0xFFEF5350)

    val TextDark = Color(0xFF0F172A)
    val TextBody = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)

    // KPI Card Gradients
    val BlueStart = Color(0xFF2563EB)
    val BlueEnd = Color(0xFF3B82F6)
    val PurpleStart = Color(0xFF7C3AED)
    val PurpleEnd = Color(0xFF9353FF)
    val OrangeStart = Color(0xFFEA580C)
    val OrangeEnd = Color(0xFFF59E0B)
    val GreenStart = Color(0xFF059669)
    val GreenEnd = Color(0xFF10B981)
    val SlateStart = Color(0xFF1E293B)
    val SlateEnd = Color(0xFF334155)
    val IndigoStart = Color(0xFF312E81)
    val IndigoEnd = Color(0xFF4338CA)
    val TealStart = Color(0xFF0F766E)
    val TealEnd = Color(0xFF14B8A6)

    // Semantic Status (high contrast on white cards)
    val SuccessText = Color(0xFF047857)
    val SuccessBg = Color(0xFFD1FAE5)
    val WarningText = Color(0xFFB45309)
    val WarningBg = Color(0xFFFEF3C7)
    val DangerText = Color(0xFFBE123C)
    val DangerBg = Color(0xFFFFE4E6)
    val InfoText = Color(0xFF1D4ED8)
    val InfoBg = Color(0xFFDBEAFE)
    val AccentPurpleText = Color(0xFF6D28D9)
    val AccentPurpleBg = Color(0xFFEDE9FE)
}

@Composable
fun adminTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AdminColors.BlueStart,
    unfocusedBorderColor = AdminColors.CardBorder,
    focusedTextColor = AdminColors.TextDark,
    unfocusedTextColor = AdminColors.TextDark,
    focusedLabelColor = AdminColors.BlueStart,
    unfocusedLabelColor = AdminColors.TextMuted,
    cursorColor = AdminColors.BlueStart,
    focusedContainerColor = AdminColors.CardBg,
    unfocusedContainerColor = AdminColors.CardElevated,
)

@Composable
fun AdminLightCard(
    modifier: Modifier = Modifier,
    borderColor: Color = AdminColors.CardBorder,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = AdminColors.CardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
    ) {
        Column(content = content)
    }
}

@Composable
fun AdminStatusChip(
    text: String,
    fgColor: Color,
    bgColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
    ) {
        Text(
            text = text,
            color = fgColor,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
            ),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

fun adminStatusPalette(status: String): Pair<Color, Color> = when (status.uppercase()) {
    "LIVE", "COMPLETED", "APPROVED", "ACTIVE" -> AdminColors.SuccessText to AdminColors.SuccessBg
    "UPCOMING", "PENDING", "REGISTERED", "CHECKED_IN" -> AdminColors.WarningText to AdminColors.WarningBg
    "REJECTED", "CANCELLED", "BANNED", "SUSPENDED" -> AdminColors.DangerText to AdminColors.DangerBg
    else -> AdminColors.InfoText to AdminColors.InfoBg
}

@Composable
fun AdminKpiCard(
    label: String,
    value: String,
    subtitle: String? = null,
    watermarkIcon: ImageVector,
    gradientStart: Color,
    gradientEnd: Color,
    onClick: () -> Unit,
    testTag: String,
    labelColor: Color = Color.White.copy(alpha = 0.88f),
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 128.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(gradientStart, gradientEnd),
                )
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        // Large translucent watermark icon tilted bottom-right for visual depth
        Icon(
            imageVector = watermarkIcon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.17f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 10.dp, y = 14.dp)
                .size(96.dp)
                .rotate(-12f),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label.uppercase(),
                color = labelColor,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    fontSize = 13.sp,
                ),
            )
            Text(
                text = value,
                color = Color.White,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 40.sp,
                    lineHeight = 44.sp,
                ),
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
fun AdminEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    AdminLightCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 36.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AdminColors.TextMuted.copy(alpha = 0.5f),
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = AdminColors.TextDark,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AdminColors.TextMuted,
            )
        }
    }
}
