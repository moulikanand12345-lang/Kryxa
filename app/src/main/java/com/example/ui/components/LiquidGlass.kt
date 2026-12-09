package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.motion.LenisEasing
import com.example.ui.motion.lenisTween
import com.example.ui.motion.rememberLenisDampedFloat
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.ElevatedGrey
import com.example.ui.theme.EmberRed
import com.example.ui.theme.MistWhite
import com.example.ui.theme.OnyxBlack
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PlatinumGrey
import com.example.ui.theme.SlateText
import com.example.ui.theme.SteelBorder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Deep obsidian ambient light field with drifting crimson & platinum caustics.
 * Provides luminous depth behind translucent Liquid Glass surfaces across the app.
 */
@Composable
fun LiquidGlassAmbientBackdrop(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "liquid_glass_ambient")
    val driftPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = lenisTween(durationMillis = 14000, easing = LenisEasing.ExpoInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_drift"
    )
    val glowPulse by transition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = lenisTween(durationMillis = 4800, easing = LenisEasing.ExpoInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_pulse"
    )

    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(54.dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PitchBlack)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(blurMod)
        ) {
            val w = size.width
            val h = size.height
            val minDim = minOf(w, h)

            // Primary crimson liquid aura (upper-left drift)
            val orb1Center = Offset(
                x = w * (0.20f + 0.08f * cos(driftPhase)),
                y = h * (0.16f + 0.06f * sin(driftPhase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CrimsonRed.copy(alpha = 0.24f * glowPulse),
                        CrimsonDark.copy(alpha = 0.12f * glowPulse),
                        Color.Transparent
                    ),
                    center = orb1Center,
                    radius = minDim * 0.78f
                ),
                center = orb1Center,
                radius = minDim * 0.78f
            )

            // Secondary ember crimson reflection (mid-right drift)
            val orb2Center = Offset(
                x = w * (0.86f - 0.07f * sin(driftPhase)),
                y = h * (0.48f + 0.08f * cos(driftPhase * 0.8f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmberRed.copy(alpha = 0.15f * glowPulse),
                        CrimsonDark.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = orb2Center,
                    radius = minDim * 0.66f
                ),
                center = orb2Center,
                radius = minDim * 0.66f
            )

            // Cool steel-platinum liquid sheen (lower-left) to highlight glass edges
            val orb3Center = Offset(
                x = w * (0.28f + 0.10f * sin(driftPhase * 0.7f)),
                y = h * (0.84f - 0.05f * cos(driftPhase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PlatinumGrey.copy(alpha = 0.10f),
                        SteelBorder.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = orb3Center,
                    radius = minDim * 0.72f
                ),
                center = orb3Center,
                radius = minDim * 0.72f
            )
        }
    }
}

/**
 * Translucent Obsidian Liquid Glass surface with specular meniscus highlight,
 * refractive top-to-bottom sheen, and diagonal crimson/platinum rim border.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    tintColor: Color = CharcoalCard,
    borderColor: Color = SteelBorder,
    accentGlow: Color = CrimsonRed,
    tintAlpha: Float = 0.56f,
    specularStrength: Float = 1f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val edgeBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to MistWhite.copy(alpha = (0.30f * specularStrength).coerceIn(0f, 0.55f)),
            0.38f to borderColor.copy(alpha = 0.52f),
            0.72f to borderColor.copy(alpha = 0.28f),
            1.00f to accentGlow.copy(alpha = (0.32f * specularStrength).coerceIn(0f, 0.55f))
        )
    )

    val glassSurfaceModifier = modifier
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to tintColor.copy(alpha = (tintAlpha + 0.08f).coerceIn(0f, 0.92f)),
                    0.50f to CharcoalSurface.copy(alpha = tintAlpha.coerceIn(0f, 0.88f)),
                    1.00f to OnyxBlack.copy(alpha = (tintAlpha + 0.10f).coerceIn(0f, 0.94f))
                )
            )
        )
        .drawWithContent {
            // Top liquid meniscus highlight + subtle lower crimson refraction
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to MistWhite.copy(alpha = 0.11f * specularStrength),
                        0.28f to MistWhite.copy(alpha = 0.03f * specularStrength),
                        0.68f to Color.Transparent,
                        1.00f to accentGlow.copy(alpha = 0.06f * specularStrength)
                    )
                )
            )
            drawContent()
        }
        .border(border = BorderStroke(1.1.dp, edgeBrush), shape = shape)
        .let { base ->
            if (onClick != null) base.clickable(onClick = onClick) else base
        }

    Box(
        modifier = glassSurfaceModifier,
        content = content
    )
}

data class LiquidDockTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * Floating pill-shaped Obsidian Liquid Glass navigation dock with a clear,
 * Lenis-damped sliding frosted glass droplet instead of a solid red block.
 */
@Composable
fun LiquidGlassBottomDock(
    tabs: List<LiquidDockTab>,
    currentRoute: String,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val animatedIndex by rememberLenisDampedFloat(
        targetValue = selectedIndex.toFloat(),
        damping = 12f
    )
    val stretchFactor = (1f + abs(animatedIndex - selectedIndex) * 0.14f).coerceIn(1f, 1.16f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(30.dp),
            tintColor = CharcoalCard,
            borderColor = SteelBorder,
            accentGlow = PlatinumGrey,
            tintAlpha = 0.64f,
            specularStrength = 1.1f,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(66.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 7.dp, vertical = 6.dp)
            ) {
                val tabCount = tabs.size.coerceAtLeast(1)
                val tabWidth = maxWidth / tabCount

                // Sliding clear Liquid Glass droplet
                Box(
                    modifier = Modifier
                        .width(tabWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = animatedIndex * tabWidth.toPx()
                            scaleX = stretchFactor
                        }
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to MistWhite.copy(alpha = 0.22f),
                                    0.45f to ElevatedGrey.copy(alpha = 0.34f),
                                    1.00f to MistWhite.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(
                            border = BorderStroke(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colorStops = arrayOf(
                                        0.0f to MistWhite.copy(alpha = 0.46f),
                                        0.55f to PlatinumGrey.copy(alpha = 0.18f),
                                        1.0f to MistWhite.copy(alpha = 0.12f)
                                    )
                                )
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) MistWhite else SlateText,
                            animationSpec = lenisTween(durationMillis = LenisEasing.FAST_MS),
                            label = "dock_content_color"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onSelectTab(tab.route) }
                                .graphicsLayer {
                                    if (selected) {
                                        scaleX = 1.03f
                                        scaleY = 1.03f
                                    }
                                }
                                .testTag("nav_${tab.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

fun Modifier.liquidGlassBadgeBorder(
    borderColor: Color = SteelBorder,
    accentGlow: Color = CrimsonRed,
    shape: Shape = RoundedCornerShape(14.dp),
    borderWidth: Dp = 1.dp
): Modifier = this.border(
    border = BorderStroke(
        width = borderWidth,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0f to MistWhite.copy(alpha = 0.28f),
                0.5f to borderColor.copy(alpha = 0.48f),
                1f to accentGlow.copy(alpha = 0.30f)
            )
        )
    ),
    shape = shape
)
