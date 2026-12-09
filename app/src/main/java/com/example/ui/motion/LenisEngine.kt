package com.example.ui.motion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

/**
 * Lenis-inspired smooth motion engine for Jetpack Compose.
 *
 * Implements Lenis's signature normalized exponential deceleration curve
 * (`1 - 2^(-10 * t)`), frame-rate-independent exponential `damp()` RAF
 * interpolation via `withFrameNanos`, low-friction inertial scroll flings,
 * and unified UI transitions across all screens and components.
 */
object LenisEasing {
    private val expoDenominator = 1f - 2f.pow(-10f)

    /**
     * Normalized Lenis exponential-out curve: rapid launch with silky asymptotic settle.
     */
    val ExpoOut: Easing = Easing { t ->
        when {
            t <= 0f -> 0f
            t >= 1f -> 1f
            else -> ((1f - 2f.pow(-10f * t)) / expoDenominator).coerceIn(0f, 1f)
        }
    }

    /**
     * Symmetric exponential easing for breathing loops and two-way transitions.
     */
    val ExpoInOut: Easing = Easing { t ->
        when {
            t <= 0f -> 0f
            t >= 1f -> 1f
            t < 0.5f -> (2f.pow(20f * t - 10f) / 2f).coerceIn(0f, 1f)
            else -> ((2f - 2f.pow(-20f * t + 10f)) / 2f).coerceIn(0f, 1f)
        }
    }

    const val FAST_MS = 320
    const val DEFAULT_MS = 520
    const val CINEMATIC_MS = 740
}

fun <T> lenisTween(
    durationMillis: Int = LenisEasing.DEFAULT_MS,
    delayMillis: Int = 0,
    easing: Easing = LenisEasing.ExpoOut
): TweenSpec<T> = tween(
    durationMillis = durationMillis,
    delayMillis = delayMillis,
    easing = easing
)

/**
 * Frame-rate-independent Lenis RAF exponential damp interpolator:
 * `current = lerp(current, target, 1 - exp(-damping * dt))`.
 */
@Composable
fun rememberLenisDampedFloat(
    targetValue: Float,
    damping: Float = 10f,
    snapThreshold: Float = 0.0005f
): State<Float> {
    val state = remember { mutableFloatStateOf(targetValue) }

    LaunchedEffect(targetValue, damping) {
        var lastNanos = 0L
        while (abs(targetValue - state.floatValue) > snapThreshold) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    1f / 60f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastNanos = frameNanos
                val factor = 1f - exp(-damping * dt)
                state.floatValue += (targetValue - state.floatValue) * factor
            }
        }
        state.floatValue = targetValue
    }

    return state
}

/**
 * Weighted, low-friction Lenis scroll fling behavior for LazyColumn and scrollable containers.
 */
@Composable
fun rememberLenisFlingBehavior(
    frictionMultiplier: Float = 0.58f,
    velocityScale: Float = 1.10f
): FlingBehavior {
    val decaySpec = remember(frictionMultiplier) {
        exponentialDecay<Float>(
            frictionMultiplier = frictionMultiplier,
            absVelocityThreshold = 0.1f
        )
    }
    return remember(decaySpec, velocityScale) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                val scaledVelocity = initialVelocity * velocityScale
                if (abs(scaledVelocity) <= 1f) return initialVelocity

                var velocityLeft = scaledVelocity
                var lastValue = 0f
                val animState = AnimationState(
                    initialValue = 0f,
                    initialVelocity = scaledVelocity
                )
                animState.animateDecay(decaySpec) {
                    val delta = value - lastValue
                    val consumed = scrollBy(delta)
                    lastValue = value
                    velocityLeft = this.velocity
                    if (abs(delta - consumed) > 0.5f) {
                        cancelAnimation()
                    }
                }
                return velocityLeft
            }
        }
    }
}

/**
 * Staggered Lenis entrance reveal modifier for cards and hero panels.
 */
fun Modifier.lenisEntrance(
    visible: Boolean = true,
    delayMs: Int = 0,
    offsetYFraction: Float = 26f
): Modifier = composed {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            appeared = true
        }
    }
    val progress = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(appeared) {
        if (appeared) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = lenisTween(
                    durationMillis = LenisEasing.CINEMATIC_MS,
                    delayMillis = delayMs
                )
            )
        }
    }
    graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * offsetYFraction
        val s = 0.965f + p * 0.035f
        scaleX = s
        scaleY = s
    }
}

object LenisTransitions {
    fun screenEnter(): EnterTransition =
        fadeIn(animationSpec = lenisTween(LenisEasing.DEFAULT_MS)) +
            slideInVertically(
                animationSpec = lenisTween(LenisEasing.DEFAULT_MS),
                initialOffsetY = { (it * 0.045f).toInt() }
            ) +
            scaleIn(
                animationSpec = lenisTween(LenisEasing.DEFAULT_MS),
                initialScale = 0.982f
            )

    fun screenExit(): ExitTransition =
        fadeOut(animationSpec = lenisTween(LenisEasing.FAST_MS)) +
            scaleOut(
                animationSpec = lenisTween(LenisEasing.FAST_MS),
                targetScale = 0.985f
            )

    fun panelEnter(): EnterTransition =
        fadeIn(animationSpec = lenisTween(LenisEasing.DEFAULT_MS)) +
            expandVertically(animationSpec = lenisTween(LenisEasing.DEFAULT_MS))

    fun panelExit(): ExitTransition =
        fadeOut(animationSpec = lenisTween(LenisEasing.FAST_MS)) +
            shrinkVertically(animationSpec = lenisTween(LenisEasing.FAST_MS))

    fun tabContentTransform(): ContentTransform =
        (fadeIn(animationSpec = lenisTween(LenisEasing.DEFAULT_MS)) +
            slideInVertically(
                animationSpec = lenisTween(LenisEasing.DEFAULT_MS),
                initialOffsetY = { (it * 0.04f).toInt() }
            )) togetherWith
            fadeOut(animationSpec = lenisTween(240))
}
