package com.glucoguard.mobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glucoguard.shared.GlucoseStatus

/** GlucoGuard brand palette: calm clinical teal on a soft neutral background. */
object Brand {
    val Ink = Color(0xFF0F172A)
    val InkSoft = Color(0xFF475569)
    val Muted = Color(0xFF94A3B8)
    val Background = Color(0xFFF4F6FA)
    val Surface = Color.White
    val Outline = Color(0xFFE5E9F0)
    val Teal = Color(0xFF0F766E)
    val TealBright = Color(0xFF14B8A6)
    val TealSoft = Color(0xFFE6F6F4)
    val Navy = Color(0xFF0B1B33)
    val NavyLight = Color(0xFF16305A)
    val Red = Color(0xFFDC2626)
    val RedSoft = Color(0xFFFEECEC)
    val Amber = Color(0xFFD97706)
    val AmberSoft = Color(0xFFFFF4E0)
    val Green = Color(0xFF16A34A)
    val GreenSoft = Color(0xFFE8F7EE)
    val Blue = Color(0xFF2563EB)
    val BlueSoft = Color(0xFFEAF1FE)
    val Violet = Color(0xFF7C3AED)
    val VioletSoft = Color(0xFFF1EAFE)

    val heroGradient = Brush.linearGradient(listOf(Navy, NavyLight))
}

/** Status colours tuned for the dark hero card. */
fun GlucoseStatus.accent(): Color = when (this) {
    GlucoseStatus.URGENT_LOW -> Color(0xFFFF4D4F)
    GlucoseStatus.LOW -> Color(0xFFFF7A6B)
    GlucoseStatus.IN_RANGE -> Color(0xFF34D399)
    GlucoseStatus.HIGH -> Color(0xFFFBBF24)
    GlucoseStatus.VERY_HIGH -> Color(0xFFFB923C)
}

val BrandColors: ColorScheme = lightColorScheme(
    primary = Brand.Teal,
    onPrimary = Color.White,
    primaryContainer = Brand.TealSoft,
    onPrimaryContainer = Brand.Teal,
    secondary = Brand.TealBright,
    secondaryContainer = Brand.TealSoft,
    onSecondaryContainer = Brand.Teal,
    background = Brand.Background,
    surface = Brand.Surface,
    surfaceContainer = Brand.Surface,
    surfaceContainerLow = Brand.Surface,
    surfaceContainerHigh = Brand.Surface,
    surfaceContainerHighest = Color(0xFFEEF1F6),
    onSurface = Brand.Ink,
    onSurfaceVariant = Brand.InkSoft,
    outline = Brand.Outline,
    outlineVariant = Brand.Outline,
    error = Brand.Red,
)

val BrandTypography = Typography().run {
    copy(
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

val Overline = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)

/** White rounded card with a hairline border: the basic building block of every screen. */
@Composable
fun GGCard(
    modifier: Modifier = Modifier,
    background: Color = Brand.Surface,
    border: Color = Brand.Outline,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = background),
        border = BorderStroke(1.dp, border),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

/** Rounded square with a tinted background and an icon, like modern health apps. */
@Composable
fun IconBadge(icon: ImageVector, tint: Color, background: Color, size: Dp = 44.dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(14.dp)).background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

@Composable
fun ScreenHeader(title: String, subtitle: String? = null, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (subtitle != null) {
                Text(subtitle.uppercase(), style = Overline, color = Brand.Teal)
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Brand.Ink)
        }
        trailing()
    }
}

@Composable
fun Pill(text: String, color: Color, background: Color, icon: ImageVector? = null, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
        Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Two-option segmented switch, e.g. EN | GA. */
@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(Color(0xFFE9EDF3)).padding(3.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(if (isSelected) Brand.Surface else Color.Transparent)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    label(option),
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) Brand.Ink else Brand.InkSoft,
                )
            }
        }
    }
}

/**
 * Circular glucose gauge. The arc spans 40–400 mg/dL; the green zone is the 70–180 target
 * and the bright arc shows where the current value sits.
 */
@Composable
fun GlucoseGauge(mgDl: Int, accent: Color, modifier: Modifier = Modifier, strokeWidth: Dp = 14.dp) {
    Canvas(modifier) {
        val sweepTotal = 270f
        val start = 135f
        val min = 40f
        val max = 400f
        fun angle(v: Float) = sweepTotal * ((v.coerceIn(min, max) - min) / (max - min))
        val stroke = strokeWidth.toPx()
        val inset = stroke / 2 + 2.dp.toPx()
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val topLeft = Offset(inset, inset)

        drawArc(Color.White.copy(alpha = 0.10f), start, sweepTotal, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        // Target zone 70–180.
        drawArc(
            Color(0xFF34D399).copy(alpha = 0.28f),
            start + angle(70f), angle(180f) - angle(70f), false, topLeft, arcSize,
            style = Stroke(stroke, cap = StrokeCap.Butt),
        )
        drawArc(
            Brush.sweepGradient(listOf(accent.copy(alpha = 0.6f), accent, accent.copy(alpha = 0.6f))),
            start, angle(mgDl.toFloat()).coerceAtLeast(4f), false, topLeft, arcSize,
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
        // Knob at the current value.
        val a = Math.toRadians((start + angle(mgDl.toFloat())).toDouble())
        val r = arcSize.width / 2
        val c = Offset(size.width / 2, size.height / 2)
        val knob = Offset(c.x + (r * kotlin.math.cos(a)).toFloat(), c.y + (r * kotlin.math.sin(a)).toFloat())
        drawCircle(Color.White, stroke * 0.62f, knob)
        drawCircle(accent, stroke * 0.38f, knob)
    }
}

@Composable
fun StatTile(label: String, value: String, unit: String? = null, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label.uppercase(), style = Overline, color = Color.White.copy(alpha = 0.55f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (unit != null) {
                Text(" $unit", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
    }
}
