package live.synq.ui.theme

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * YumaCanary Glassmorphism & Spring Motion System
 * - High-end Glass Card styling with specular highlight strokes
 * - Micro-interaction scale damping (spring animations on touch)
 * - Seamless fluid pill borders
 */
object YumaCanaryTokens {
    val GlassCornerRadius = 20.dp
    val PillCornerRadius = 32.dp
    val GlassBorderThickness = 0.8.dp

    val BackgroundTop = Color(0xFF131822)
    val BackgroundMid = Color(0xFF0C0E14)
    val BackgroundBottom = Color(0xFF07080A)

    val GlassCardBg = Color(0x18FFFFFF)
    val GlassCardBorderTop = Color(0x35FFFFFF)
    val GlassCardBorderBottom = Color(0x0AFFFFFF)

    val BrandAccent = Color(0xFF00E676)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9098A4)
    val TextTertiary = Color(0xFF5A6270)
}

/**
 * Interactive Bouncy Spring Scale on Click
 * Replicates YumaCanary / iOS fluid haptic spring scaling on touch
 */
fun Modifier.yumaBouncyClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "yumaBouncyScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * YumaCanary Glassmorphic Surface with Specular Highlight Gradient Border
 */
fun Modifier.yumaGlassCard(
    shape: Shape = RoundedCornerShape(YumaCanaryTokens.GlassCornerRadius),
    backgroundColor: Color = YumaCanaryTokens.GlassCardBg
): Modifier = this
    .clip(shape)
    .background(backgroundColor, shape)
    .border(
        width = YumaCanaryTokens.GlassBorderThickness,
        brush = Brush.verticalGradient(
            0.0f to YumaCanaryTokens.GlassCardBorderTop,
            1.0f to YumaCanaryTokens.GlassCardBorderBottom
        ),
        shape = shape
    )
