package com.example.ui.auth

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.motion.LenisEasing
import com.example.ui.motion.rememberLenisDampedFloat
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmberRed
import com.example.ui.theme.MistWhite
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PlatinumGrey
import com.example.ui.theme.SteelBorder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private val LoginFireOrange = Color(0xFFFF6D2A)
private val LoginFireGold = Color(0xFFFFBA5A)
private val LoginObsidianLight = Color(0xFF242633)
private val LoginObsidianMid = Color(0xFF13141C)
private val LoginObsidianCore = Color(0xFF09090D)

private data class LoginConduit(
    val startXFrac: Float,
    val startYFrac: Float,
    val elbowXFrac: Float,
    val elbowYFrac: Float,
    val phaseOffset: Float
)

private data class LoginSpark(
    val angleRad: Float,
    val speedScale: Float,
    val radiusPx: Float,
    val isOrange: Boolean,
    val tailFactor: Float
)

private data class LoginShard(
    val angleRad: Float,
    val speedScale: Float,
    val sizeScale: Float,
    val spinDeg: Float
)

/**
 * Full-bleed 60fps Lenis-damped animated backdrop replacing MediaPlayer video playback.
 * Depicts crimson energy lines channeling into the black obsidian crystal, crimson lightning
 * arcs sparking at overcharge, and a crimson fire + shard explosion on a seamless 7.2s loop.
 */
@Composable
fun LoginCrystalEnergyBackdrop(
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleResumed by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> isLifecycleResumed = false
                Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val targetSpeed = if (!isPaused && isLifecycleResumed) 1f else 0f
    val playbackSpeed by rememberLenisDampedFloat(targetValue = targetSpeed, damping = 7.5f)
    var cycleSeconds by remember { mutableFloatStateOf(1.2f) }

    LaunchedEffect(playbackSpeed) {
        if (playbackSpeed <= 0.002f) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    cycleSeconds = (cycleSeconds + dt * playbackSpeed) % 7.2f
                }
                lastNanos = frameNanos
            }
        }
    }

    val conduits = remember {
        listOf(
            LoginConduit(-0.04f, 0.08f, 0.24f, 0.16f, 0.00f),
            LoginConduit(-0.04f, 0.24f, 0.21f, 0.27f, 0.14f),
            LoginConduit(-0.04f, 0.42f, 0.20f, 0.37f, 0.28f),
            LoginConduit(-0.04f, 0.58f, 0.26f, 0.47f, 0.42f),
            LoginConduit(1.04f, 0.08f, 0.76f, 0.16f, 0.07f),
            LoginConduit(1.04f, 0.24f, 0.79f, 0.27f, 0.21f),
            LoginConduit(1.04f, 0.42f, 0.80f, 0.37f, 0.35f),
            LoginConduit(1.04f, 0.58f, 0.74f, 0.47f, 0.49f)
        )
    }

    val sparks = remember {
        val rng = Random(314159)
        List(54) { idx ->
            val angle = (idx / 54f) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.22f
            LoginSpark(
                angleRad = angle,
                speedScale = 0.40f + rng.nextFloat() * 0.80f,
                radiusPx = 2.2f + rng.nextFloat() * 4.2f,
                isOrange = rng.nextFloat() < 0.38f,
                tailFactor = 0.09f + rng.nextFloat() * 0.14f
            )
        }
    }

    val shards = remember {
        val rng = Random(271828)
        List(14) { idx ->
            val angle = (idx / 14f) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.24f
            LoginShard(
                angleRad = angle,
                speedScale = 0.50f + rng.nextFloat() * 0.60f,
                sizeScale = 0.70f + rng.nextFloat() * 0.75f,
                spinDeg = (rng.nextFloat() - 0.5f) * 560f
            )
        }
    }

    val cycleProgress = (cycleSeconds / 7.2f).coerceIn(0f, 1f)

    Canvas(modifier = modifier) {
        drawLoginCrystalScene(
            cycleProgress = cycleProgress,
            cycleSeconds = cycleSeconds,
            conduits = conduits,
            sparks = sparks,
            shards = shards
        )
    }
}

private fun DrawScope.drawLoginCrystalScene(
    cycleProgress: Float,
    cycleSeconds: Float,
    conduits: List<LoginConduit>,
    sparks: List<LoginSpark>,
    shards: List<LoginShard>
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.32f
    val minDim = minOf(w, h)
    val crystalTarget = Offset(cx, cy)

    // Phase choreography across the 7.2s loop:
    // 0.00..0.72 -> crimson conduits push energy into black crystal
    // 0.42..0.74 -> crimson lightning arcs intensify and crystal trembles
    // 0.72..0.95 -> explosive crimson fire + obsidian shard burst
    // 0.95..1.00 -> crystal smoothly reforms
    val rawCharge = (cycleProgress / 0.72f).coerceIn(0f, 1f)
    val charge = LenisEasing.ExpoOut.transform(rawCharge)
    val explosionProgress = if (cycleProgress in 0.72f..0.96f) {
        ((cycleProgress - 0.72f) / 0.24f).coerceIn(0f, 1f)
    } else {
        0f
    }
    val reformAlpha = when {
        cycleProgress in 0.72f..0.86f -> (1f - (cycleProgress - 0.72f) / 0.14f).coerceIn(0.12f, 1f)
        cycleProgress in 0.86f..1.00f -> ((cycleProgress - 0.86f) / 0.14f).coerceIn(0.12f, 1f)
        else -> 1f
    }

    val breath = 0.78f + 0.22f * sin(cycleSeconds * 3.1f)
    val flowPhase = (cycleSeconds * 0.65f) % 1f
    val lightningSeed = (cycleSeconds * 16f).toInt()

    // Deep atmospheric crimson core aura behind crystal
    val auraRadius = minDim * (0.48f + charge * 0.34f + explosionProgress * 0.65f)
    val auraAlpha = when {
        explosionProgress > 0f -> ((1f - explosionProgress * 0.75f) * 0.68f).coerceIn(0f, 0.9f)
        else -> ((0.16f + charge * 0.34f) * breath).coerceIn(0f, 0.7f)
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                CrimsonRed.copy(alpha = auraAlpha),
                CrimsonDark.copy(alpha = auraAlpha * 0.45f),
                Color.Transparent
            ),
            center = crystalTarget,
            radius = auraRadius
        ),
        center = crystalTarget,
        radius = auraRadius
    )

    // Cyber geometry rings around crystal focal plane
    listOf(0.24f, 0.38f, 0.54f).forEachIndexed { idx, factor ->
        drawCircle(
            color = lerp(SteelBorder, CrimsonRed, charge * 0.55f).copy(alpha = 0.20f - idx * 0.04f),
            radius = minDim * factor,
            center = crystalTarget,
            style = Stroke(width = 1.dp.toPx())
        )
    }

    // Red energy lines pushing luminous packets into the crystal
    conduits.forEachIndexed { idx, conduit ->
        val start = Offset(w * conduit.startXFrac, h * conduit.startYFrac)
        val elbow = Offset(w * conduit.elbowXFrac, h * conduit.elbowYFrac)
        val path = Path().apply {
            moveTo(start.x, start.y)
            lineTo(elbow.x, elbow.y)
            lineTo(crystalTarget.x, crystalTarget.y)
        }

        val lineActivity = (0.35f + charge * 0.65f).coerceIn(0f, 1f)
        drawPath(
            path = path,
            color = CrimsonRed.copy(alpha = 0.16f + lineActivity * 0.20f),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = lerp(SteelBorder, CrimsonRed, lineActivity).copy(alpha = 0.65f + lineActivity * 0.30f),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Two staggered packets racing along each conduit into the crystal
        for (pIdx in 0..1) {
            val t = (flowPhase + conduit.phaseOffset + pIdx * 0.5f) % 1f
            val pos = interpolateConduit(start, elbow, crystalTarget, t)
            drawCircle(
                color = CrimsonRed.copy(alpha = 0.40f * lineActivity),
                radius = 9.dp.toPx(),
                center = pos
            )
            drawCircle(
                color = EmberRed.copy(alpha = 0.90f),
                radius = 4.2.dp.toPx(),
                center = pos
            )
            drawCircle(
                color = MistWhite.copy(alpha = 0.92f),
                radius = 1.8.dp.toPx(),
                center = pos
            )
        }
        // Subtle conduit elbow spark node
        if (idx % 2 == 0) {
            drawCircle(
                color = CrimsonRed.copy(alpha = 0.45f * lineActivity),
                radius = 3.5.dp.toPx(),
                center = elbow
            )
        }
    }

    // Pre-explosion tremble when crystal nears peak charge
    val shakeAmp = if (cycleProgress in 0.52f..0.74f) {
        ((cycleProgress - 0.52f) / 0.22f) * 6.5.dp.toPx()
    } else {
        0f
    }
    val jitterRng = Random(lightningSeed * 29 + 11)
    val center = Offset(
        x = cx + if (shakeAmp > 0f) (jitterRng.nextFloat() - 0.5f) * shakeAmp else 0f,
        y = cy + if (shakeAmp > 0f) (jitterRng.nextFloat() - 0.5f) * shakeAmp else 0f
    )

    val crystalH = minDim * 0.25f
    val crystalW = minDim * 0.165f
    drawLoginObsidianCrystal(
        center = center,
        halfW = crystalW,
        halfH = crystalH,
        charge = charge,
        visibility = reformAlpha,
        breath = breath
    )

    // Jagged red lightning sparking off the black crystal
    if (cycleProgress in 0.36f..0.84f) {
        val boltIntensity = when {
            cycleProgress < 0.72f -> ((cycleProgress - 0.36f) / 0.36f).coerceIn(0f, 1f)
            else -> (1f - (cycleProgress - 0.72f) / 0.12f).coerceIn(0f, 1f)
        }
        val boltCount = (3 + (boltIntensity * 6f).toInt()).coerceIn(3, 9)
        val boltReach = minDim * (0.16f + boltIntensity * 0.22f)

        for (b in 0 until boltCount) {
            val boltRng = Random(lightningSeed * 137 + b * 73)
            val angle = (b.toFloat() / boltCount.toFloat()) * (2f * PI.toFloat()) + boltRng.nextFloat() * 0.65f
            val boltStart = Offset(
                center.x + cos(angle) * crystalW * 0.45f,
                center.y + sin(angle) * crystalH * 0.45f
            )
            val boltEnd = Offset(
                center.x + cos(angle + (boltRng.nextFloat() - 0.5f) * 0.45f) * (crystalW * 0.55f + boltReach),
                center.y + sin(angle + (boltRng.nextFloat() - 0.5f) * 0.45f) * (crystalH * 0.55f + boltReach)
            )
            drawLoginRedLightning(boltStart, boltEnd, boltRng, boltIntensity)
        }
    }

    // Explosion fireball, shockwave rings, shards, and sparks
    if (explosionProgress > 0f) {
        drawLoginExplosion(
            center = crystalTarget,
            maxRadius = minDim * 0.68f,
            progress = explosionProgress,
            sparks = sparks,
            shards = shards
        )
    }
}

private fun interpolateConduit(a: Offset, b: Offset, c: Offset, t: Float): Offset {
    val clamped = t.coerceIn(0f, 1f)
    return if (clamped < 0.45f) {
        val local = clamped / 0.45f
        Offset(a.x + (b.x - a.x) * local, a.y + (b.y - a.y) * local)
    } else {
        val local = (clamped - 0.45f) / 0.55f
        Offset(b.x + (c.x - b.x) * local, b.y + (c.y - b.y) * local)
    }
}

private fun DrawScope.drawLoginObsidianCrystal(
    center: Offset,
    halfW: Float,
    halfH: Float,
    charge: Float,
    visibility: Float,
    breath: Float
) {
    val top = Offset(center.x, center.y - halfH)
    val bottom = Offset(center.x, center.y + halfH)
    val leftUpper = Offset(center.x - halfW * 0.84f, center.y - halfH * 0.26f)
    val leftLower = Offset(center.x - halfW * 0.68f, center.y + halfH * 0.36f)
    val rightUpper = Offset(center.x + halfW * 0.86f, center.y - halfH * 0.20f)
    val rightLower = Offset(center.x + halfW * 0.66f, center.y + halfH * 0.40f)
    val innerMid = Offset(center.x - halfW * 0.06f, center.y + halfH * 0.05f)

    drawPath(
        path = Path().apply {
            moveTo(top.x, top.y)
            lineTo(leftUpper.x, leftUpper.y)
            lineTo(innerMid.x, innerMid.y)
            close()
        },
        color = LoginObsidianLight.copy(alpha = visibility)
    )
    drawPath(
        path = Path().apply {
            moveTo(top.x, top.y)
            lineTo(innerMid.x, innerMid.y)
            lineTo(rightUpper.x, rightUpper.y)
            close()
        },
        color = LoginObsidianCore.copy(alpha = visibility)
    )
    drawPath(
        path = Path().apply {
            moveTo(leftUpper.x, leftUpper.y)
            lineTo(leftLower.x, leftLower.y)
            lineTo(bottom.x, bottom.y)
            lineTo(innerMid.x, innerMid.y)
            close()
        },
        color = LoginObsidianMid.copy(alpha = visibility)
    )
    drawPath(
        path = Path().apply {
            moveTo(innerMid.x, innerMid.y)
            lineTo(rightUpper.x, rightUpper.y)
            lineTo(rightLower.x, rightLower.y)
            lineTo(bottom.x, bottom.y)
            close()
        },
        color = PitchBlack.copy(alpha = visibility)
    )

    val coreAlpha = ((0.24f + charge * 0.70f) * breath * visibility).coerceIn(0f, 1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                EmberRed.copy(alpha = coreAlpha),
                CrimsonRed.copy(alpha = coreAlpha * 0.5f),
                Color.Transparent
            ),
            center = innerMid,
            radius = halfH * (0.45f + charge * 0.28f)
        ),
        center = innerMid,
        radius = halfH * (0.45f + charge * 0.28f)
    )

    val veins = Path().apply {
        moveTo(top.x, top.y + halfH * 0.14f)
        lineTo(innerMid.x, innerMid.y)
        lineTo(bottom.x, bottom.y - halfH * 0.14f)
        moveTo(leftUpper.x + halfW * 0.24f, leftUpper.y + halfH * 0.08f)
        lineTo(innerMid.x, innerMid.y)
        lineTo(rightLower.x - halfW * 0.18f, rightLower.y - halfH * 0.06f)
    }
    drawPath(
        path = veins,
        color = lerp(CrimsonRed, EmberRed, charge).copy(alpha = coreAlpha),
        style = Stroke(width = (1.6f + charge * 1.6f).dp.toPx(), cap = StrokeCap.Round)
    )

    val silhouette = Path().apply {
        moveTo(top.x, top.y)
        lineTo(rightUpper.x, rightUpper.y)
        lineTo(rightLower.x, rightLower.y)
        lineTo(bottom.x, bottom.y)
        lineTo(leftLower.x, leftLower.y)
        lineTo(leftUpper.x, leftUpper.y)
        close()
    }
    drawPath(
        path = silhouette,
        color = lerp(PlatinumGrey.copy(alpha = 0.6f), CrimsonRed, charge).copy(alpha = visibility),
        style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Miter)
    )
}

private fun DrawScope.drawLoginRedLightning(
    start: Offset,
    end: Offset,
    rng: Random,
    alpha: Float
) {
    val segments = 5
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val perpX = -dy / len
    val perpY = dx / len
    val jitter = len * 0.22f

    val path = Path().apply {
        moveTo(start.x, start.y)
        for (i in 1 until segments) {
            val t = i.toFloat() / segments.toFloat()
            val offsetAmt = (rng.nextFloat() - 0.5f) * 2f * jitter
            lineTo(start.x + dx * t + perpX * offsetAmt, start.y + dy * t + perpY * offsetAmt)
        }
        lineTo(end.x, end.y)
    }

    drawPath(
        path = path,
        color = CrimsonRed.copy(alpha = (alpha * 0.45f).coerceIn(0f, 1f)),
        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = EmberRed.copy(alpha = alpha.coerceIn(0f, 1f)),
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = MistWhite.copy(alpha = (alpha * 0.85f).coerceIn(0f, 1f)),
        style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawLoginExplosion(
    center: Offset,
    maxRadius: Float,
    progress: Float,
    sparks: List<LoginSpark>,
    shards: List<LoginShard>
) {
    val fadeOut = (1f - progress).coerceIn(0f, 1f)
    val fireRadius = maxRadius * (0.20f + sqrt(progress) * 0.80f)
    val fireAlpha = ((1f - progress * 0.85f) * 0.90f).coerceIn(0f, 1f)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                MistWhite.copy(alpha = ((1f - progress * 2.1f).coerceIn(0f, 1f)) * 0.85f),
                LoginFireGold.copy(alpha = fireAlpha * 0.85f),
                LoginFireOrange.copy(alpha = fireAlpha * 0.78f),
                CrimsonRed.copy(alpha = fireAlpha * 0.65f),
                Color.Transparent
            ),
            center = center,
            radius = fireRadius
        ),
        center = center,
        radius = fireRadius
    )

    drawCircle(
        color = EmberRed.copy(alpha = (fadeOut * 0.88f).coerceIn(0f, 1f)),
        radius = maxRadius * (0.14f + progress * 0.98f),
        center = center,
        style = Stroke(width = (5.5.dp.toPx() * fadeOut).coerceAtLeast(1f))
    )
    if (progress > 0.14f) {
        val ring2P = ((progress - 0.14f) / 0.86f).coerceIn(0f, 1f)
        drawCircle(
            color = CrimsonRed.copy(alpha = ((1f - ring2P) * 0.68f).coerceIn(0f, 1f)),
            radius = maxRadius * (0.12f + ring2P * 0.88f),
            center = center,
            style = Stroke(width = (3.dp.toPx() * (1f - ring2P)).coerceAtLeast(0.8f))
        )
    }

    shards.forEach { shard ->
        val dist = maxRadius * shard.speedScale * sqrt(progress)
        val sx = center.x + cos(shard.angleRad) * dist
        val sy = center.y + sin(shard.angleRad) * dist + (progress * progress * 22.dp.toPx())
        val sSize = 12.dp.toPx() * shard.sizeScale * (1f - progress * 0.35f)
        val shardAlpha = (1f - progress * 0.76f).coerceIn(0f, 1f)

        rotate(degrees = shard.spinDeg * progress, pivot = Offset(sx, sy)) {
            val shardPath = Path().apply {
                moveTo(sx, sy - sSize)
                lineTo(sx + sSize * 0.72f, sy + sSize * 0.30f)
                lineTo(sx - sSize * 0.55f, sy + sSize * 0.82f)
                close()
            }
            drawPath(path = shardPath, color = PitchBlack.copy(alpha = shardAlpha))
            drawPath(
                path = shardPath,
                color = CrimsonRed.copy(alpha = shardAlpha * 0.92f),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
    }

    sparks.forEach { spark ->
        val travel = maxRadius * spark.speedScale * (1f - (1f - progress) * (1f - progress))
        val prevTravel = (travel * (1f - spark.tailFactor)).coerceAtLeast(0f)
        val gravity = progress * progress * 26.dp.toPx()
        val prevGravity = (progress * 0.85f) * (progress * 0.85f) * 22.dp.toPx()

        val head = Offset(
            center.x + cos(spark.angleRad) * travel,
            center.y + sin(spark.angleRad) * travel + gravity
        )
        val tail = Offset(
            center.x + cos(spark.angleRad) * prevTravel,
            center.y + sin(spark.angleRad) * prevTravel + prevGravity
        )
        val sparkAlpha = (1f - progress * 0.84f).coerceIn(0f, 1f)
        val sparkColor = if (spark.isOrange) LoginFireOrange else CrimsonRed

        drawLine(
            color = sparkColor.copy(alpha = sparkAlpha * 0.82f),
            start = tail,
            end = head,
            strokeWidth = (spark.radiusPx * 0.65f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = if (spark.isOrange) LoginFireGold.copy(alpha = sparkAlpha) else MistWhite.copy(alpha = sparkAlpha * 0.9f),
            radius = spark.radiusPx * (1f - progress * 0.4f),
            center = head
        )
    }
}
