package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import com.example.ui.motion.LenisEasing
import com.example.ui.motion.lenisEntrance
import com.example.ui.motion.lenisTween
import com.example.ui.motion.rememberLenisDampedFloat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import kotlinx.coroutines.launch
import com.example.model.StreakMilestones
import com.example.ui.theme.ElectricCyan
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmberContainer
import com.example.ui.theme.EmberRed
import com.example.ui.theme.MistWhite
import com.example.ui.theme.OnyxBlack
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PlatinumGrey
import com.example.ui.theme.SlateText
import com.example.ui.theme.SteelBorder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val FireOrange = Color(0xFFFF7A2F)
private val FireGold = Color(0xFFFFC168)
private val ObsidianCore = Color(0xFF0A0A0E)
private val ObsidianFacetLight = Color(0xFF212430)
private val ObsidianFacetDark = Color(0xFF12131A)

private data class SparkSpec(
    val angleRad: Float,
    val speedScale: Float,
    val radiusPx: Float,
    val isOrange: Boolean,
    val tailFactor: Float
)

private data class ShardSpec(
    val angleRad: Float,
    val speedScale: Float,
    val sizeScale: Float,
    val spinDeg: Float
)

private data class FlameTongueSpec(
    val angleRad: Float,
    val lengthScale: Float,
    val widthRad: Float
)

data class MilestoneAuraParticle(
    val angleRad: Float,
    val speedScale: Float,
    val radiusPx: Float,
    val isEmberGold: Boolean,
    val orbitRate: Float,
    val flutterPhase: Float
)

@Composable
fun StreakGoalCrystalCard(
    streakDays: Long,
    streakGoalDays: Long,
    crystalPulseNonce: Int,
    explosionNonce: Int,
    onSendEnergy: () -> Unit,
    onSelectGoal: (Long) -> Unit,
    onReplayExplosion: () -> Unit,
    streakFreezes: Long = 0L,
    modifier: Modifier = Modifier
) {
    val goalDays = streakGoalDays.coerceIn(3L, 100000L)
    val clampedCharge = streakDays.coerceIn(0L, goalDays)
    val chargeRatio = (clampedCharge.toFloat() / goalDays.toFloat()).coerceIn(0f, 1f)
    val smoothChargeRatio by rememberLenisDampedFloat(targetValue = chargeRatio, damping = 6.5f)
    val isGoalComplete = streakDays >= goalDays
    val nextMilestone = StreakMilestones.nextMilestone(streakDays.coerceAtLeast(goalDays))

    val pulseAnim = remember { Animatable(0f) }
    val explosionAnim = remember { Animatable(0f) }
    val milestoneBurstAnim = remember { Animatable(0f) }
    var previousComplete by remember { mutableStateOf(isGoalComplete) }

    // Energy boost wave via Lenis ExpoOut curve whenever user earns XP or channels +1 day energy
    LaunchedEffect(crystalPulseNonce) {
        if (crystalPulseNonce > 0) {
            pulseAnim.snapTo(0f)
            pulseAnim.animateTo(
                targetValue = 1f,
                animationSpec = lenisTween(durationMillis = 940)
            )
            pulseAnim.snapTo(0f)
        }
    }

    // Auto-detonate and trigger particle burst + glowing aura whenever goal milestone is reached
    LaunchedEffect(isGoalComplete, explosionNonce) {
        val justCompleted = isGoalComplete && !previousComplete
        previousComplete = isGoalComplete
        if (justCompleted || explosionNonce > 0) {
            launch {
                milestoneBurstAnim.snapTo(0.001f)
                milestoneBurstAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = lenisTween(durationMillis = 2400, easing = LenisEasing.ExpoOut)
                )
                milestoneBurstAnim.snapTo(0f)
            }
            launch {
                explosionAnim.snapTo(0.001f)
                explosionAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = lenisTween(durationMillis = 2150, easing = LenisEasing.ExpoOut)
                )
                explosionAnim.snapTo(0f)
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "crystal_chamber")
    val flowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "energy_flow"
    )
    val lightningTick by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1440, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lightning_tick"
    )
    val coreBreath by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = lenisTween(durationMillis = 1400, easing = LenisEasing.ExpoInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "core_breath"
    )
    val milestoneAuraBreath by infiniteTransition.animateFloat(
        initialValue = 0.58f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = lenisTween(durationMillis = 1550, easing = LenisEasing.ExpoInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "milestone_aura_breath"
    )

    val sparks = remember {
        val rng = Random(918273)
        List(48) { idx ->
            val angle = (idx / 48f) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.25f
            SparkSpec(
                angleRad = angle,
                speedScale = 0.45f + rng.nextFloat() * 0.75f,
                radiusPx = 2.0f + rng.nextFloat() * 3.8f,
                isOrange = rng.nextFloat() < 0.36f,
                tailFactor = 0.08f + rng.nextFloat() * 0.14f
            )
        }
    }
    val shards = remember {
        val rng = Random(445566)
        List(12) { idx ->
            val angle = (idx / 12f) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.25f
            ShardSpec(
                angleRad = angle,
                speedScale = 0.55f + rng.nextFloat() * 0.55f,
                sizeScale = 0.75f + rng.nextFloat() * 0.65f,
                spinDeg = (rng.nextFloat() - 0.5f) * 520f
            )
        }
    }
    val flameTongues = remember {
        val rng = Random(778899)
        List(14) { idx ->
            FlameTongueSpec(
                angleRad = (idx / 14f) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.18f,
                lengthScale = 0.68f + rng.nextFloat() * 0.52f,
                widthRad = 0.16f + rng.nextFloat() * 0.10f
            )
        }
    }
    val milestoneParticles = remember {
        val rng = Random(554433)
        List(54) { idx ->
            MilestoneAuraParticle(
                angleRad = (idx / 54f) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.22f,
                speedScale = 0.45f + rng.nextFloat() * 0.75f,
                radiusPx = 2.4f + rng.nextFloat() * 3.6f,
                isEmberGold = rng.nextFloat() < 0.38f,
                orbitRate = (rng.nextFloat() - 0.5f) * 1.6f,
                flutterPhase = rng.nextFloat() * (2f * PI.toFloat())
            )
        }
    }

    val isExploding = explosionAnim.value > 0f || milestoneBurstAnim.value > 0f

    MidnightGlassCard(
        containerColor = OnyxBlack,
        borderColor = if (isGoalComplete || isExploding) CrimsonRed else SteelBorder,
        modifier = modifier
            .fillMaxWidth()
            .lenisEntrance(delayMs = 60)
            .testTag("streak_goal_crystal_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: Crystal status + Day progress badge + Freeze Shield badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGoalComplete) "ALL CONDUITS IGNITED" else "STREAK CONDUITS",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGoalComplete) EmberRed else CrimsonRed
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isGoalComplete) {
                            "${goalDays}d Milestone Detonated · ${streakDays}d Streak"
                        } else {
                            "$clampedCharge of $goalDays Days Channeled"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MistWhite
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (streakFreezes > 0L) {
                        Surface(
                            color = ElectricCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = "Streak Freeze Active",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${streakFreezes}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Surface(
                        color = if (isGoalComplete) CrimsonRed else CrimsonContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.75f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isGoalComplete) Icons.Default.LocalFireDepartment else Icons.Default.Bolt,
                                contentDescription = null,
                                tint = MistWhite,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isGoalComplete) "DETONATED" else "${(chargeRatio * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MistWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Live Black Crystal + Red Energy Lines + Lightning + Fire Explosion Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(226.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(PitchBlack.copy(alpha = 0.50f))
                    .liquidGlassBadgeBorder(
                        borderColor = SteelBorder,
                        accentGlow = CrimsonRed,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .testTag("streak_crystal_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCrystalChamber(
                        streakDays = streakDays,
                        goalDays = goalDays,
                        chargeRatio = smoothChargeRatio,
                        isGoalComplete = isGoalComplete,
                        flowPhase = flowPhase,
                        pulseProgress = pulseAnim.value,
                        explosionProgress = explosionAnim.value,
                        milestoneBurstProgress = milestoneBurstAnim.value,
                        milestoneAuraBreath = milestoneAuraBreath,
                        lightningSeed = lightningTick.toInt(),
                        coreBreath = coreBreath,
                        sparks = sparks,
                        shards = shards,
                        flameTongues = flameTongues,
                        milestoneParticles = milestoneParticles
                    )
                }

                // Subtle bottom legend caption inside chamber
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isExploding) {
                            "DETONATION IN PROGRESS…"
                        } else if (isGoalComplete) {
                            "All conduits ignited · Ascend to ${nextMilestone}d conduits"
                        } else {
                            "$clampedCharge of $goalDays days channeled · Goal: ${goalDays}d"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isExploding || isGoalComplete) EmberRed else SlateText
                    )
                    Text(
                        text = "${streakDays}d streak",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Infinite Goal Tier Selector Chips (3d, 7d, 14d, 30d, 50d, 75d, 100d, 150d...)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MILESTONES",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateText,
                    modifier = Modifier.padding(end = 4.dp)
                )
                StreakMilestones.ALL.forEach { target ->
                    val selected = goalDays == target
                    val isReached = streakDays >= target
                    Surface(
                        color = when {
                            selected -> CrimsonContainer
                            isReached -> CrimsonContainer.copy(alpha = 0.40f)
                            else -> CharcoalCard
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                selected -> CrimsonRed
                                isReached -> EmberRed.copy(alpha = 0.5f)
                                else -> SteelBorder
                            }
                        ),
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectGoal(target) }
                            .testTag("streak_goal_chip_$target")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(
                                text = "${target}d",
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    selected -> MistWhite
                                    isReached -> EmberRed
                                    else -> SlateText
                                },
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Action Buttons: Channel +1 Day Energy & Replay/Preview Explosion & Ascend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isGoalComplete) {
                    Button(
                        onClick = { onSelectGoal(nextMilestone) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonRed,
                            contentColor = MistWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("crystal_ascend_milestone_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Ascend to ${nextMilestone}d", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onSendEnergy,
                        border = BorderStroke(1.dp, SteelBorder),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                            .testTag("crystal_send_energy_button")
                    ) {
                        Text("+1 Day", color = MistWhite)
                    }

                    OutlinedButton(
                        onClick = onReplayExplosion,
                        border = BorderStroke(1.dp, SteelBorder),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("crystal_replay_explosion_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "Replay fire burst",
                            tint = EmberRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Button(
                        onClick = onSendEnergy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonRed,
                            contentColor = MistWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("crystal_send_energy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Send +1 Energy", fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onReplayExplosion,
                        border = BorderStroke(1.dp, SteelBorder),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("crystal_preview_burst_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = null,
                            tint = EmberRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Preview Burst", color = MistWhite)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawCrystalChamber(
    streakDays: Long,
    goalDays: Long,
    chargeRatio: Float,
    isGoalComplete: Boolean,
    flowPhase: Float,
    pulseProgress: Float,
    explosionProgress: Float,
    milestoneBurstProgress: Float,
    milestoneAuraBreath: Float,
    lightningSeed: Int,
    coreBreath: Float,
    sparks: List<SparkSpec>,
    shards: List<ShardSpec>,
    flameTongues: List<FlameTongueSpec>,
    milestoneParticles: List<MilestoneAuraParticle>
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.45f
    val minDim = minOf(w, h)

    val isExploding = explosionProgress > 0f
    val preBurstRatio = if (isExploding) (explosionProgress / 0.22f).coerceIn(0f, 1f) else 0f
    val burstPhase = if (isExploding && explosionProgress > 0.22f) {
        ((explosionProgress - 0.22f) / 0.78f).coerceIn(0f, 1f)
    } else {
        0f
    }

    val boostIntensity = if (pulseProgress > 0f) {
        sin(pulseProgress * PI.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val effectiveCharge = (chargeRatio + boostIntensity * 0.35f + preBurstRatio * 0.45f).coerceIn(0f, 1.35f)

    // Background deep radial aura + heightened glowing crimson aura when milestone is reached
    val milestoneGlowBoost = if (isGoalComplete || milestoneBurstProgress > 0f) {
        0.24f * milestoneAuraBreath + sin(milestoneBurstProgress * PI.toFloat()).coerceIn(0f, 1f) * 0.35f
    } else {
        0f
    }
    val auraRadius = minDim * (0.55f + effectiveCharge * 0.28f + burstPhase * 0.55f + milestoneGlowBoost * 0.48f)
    val auraAlpha = when {
        burstPhase > 0f -> (1f - burstPhase * 0.7f) * 0.65f + milestoneGlowBoost * 0.35f
        isGoalComplete -> (0.48f * coreBreath + milestoneGlowBoost * 0.45f)
        else -> (0.14f + effectiveCharge * 0.28f) * coreBreath
    }.coerceIn(0f, 0.94f)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                EmberRed.copy(alpha = (auraAlpha * 0.65f).coerceIn(0f, 0.85f)),
                CrimsonRed.copy(alpha = auraAlpha),
                CrimsonDark.copy(alpha = auraAlpha * 0.50f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = auraRadius
        ),
        center = Offset(cx, cy),
        radius = auraRadius
    )

    // Milestone Glowing Crimson Halo Rings & Pulsing Corona
    if (isGoalComplete || milestoneBurstProgress > 0f) {
        val coronaAlpha = if (milestoneBurstProgress > 0f) {
            (0.45f + sin(milestoneBurstProgress * PI.toFloat()) * 0.45f) * milestoneAuraBreath
        } else {
            0.38f * milestoneAuraBreath
        }.coerceIn(0f, 0.85f)

        val coronaRadius = minDim * (0.40f + 0.08f * milestoneAuraBreath)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    CrimsonRed.copy(alpha = coronaAlpha * 0.45f),
                    EmberRed.copy(alpha = coronaAlpha * 0.72f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = coronaRadius * 1.35f
            ),
            center = Offset(cx, cy),
            radius = coronaRadius * 1.35f
        )

        drawCircle(
            color = EmberRed.copy(alpha = (coronaAlpha * 0.75f).coerceIn(0f, 0.9f)),
            radius = coronaRadius,
            center = Offset(cx, cy),
            style = Stroke(width = (2.2f + 1.4f * milestoneAuraBreath).dp.toPx())
        )
    }

    // Subtle dark cyber grid rings behind the crystal
    listOf(0.28f, 0.42f).forEach { ringFactor ->
        drawCircle(
            color = SteelBorder.copy(alpha = 0.24f),
            radius = minDim * ringFactor,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )
    }

    // Conduit layout: split active/total days symmetrically on left & right wings
    // Scales dynamically to show denser conduit networks for 50d, 75d, 100d, 150d+
    val displayNodes = when {
        goalDays <= 3L -> 3
        goalDays <= 7L -> 7
        goalDays <= 14L -> 10
        goalDays <= 30L -> 12
        goalDays <= 50L -> 14
        goalDays <= 75L -> 16
        goalDays <= 100L -> 18
        goalDays <= 150L -> 20
        else -> 22
    }
    val activeNodes = when {
        streakDays >= goalDays -> displayNodes
        streakDays <= 0L -> 0
        else -> ((streakDays.toFloat() / goalDays.toFloat()) * displayNodes).roundToInt()
            .coerceIn(1, displayNodes)
    }

    val leftCount = (displayNodes + 1) / 2
    val rightCount = displayNodes - leftCount

    val nodePoints = buildList {
        // Left wing top-to-bottom
        for (i in 0 until leftCount) {
            val t = if (leftCount == 1) 0.5f else i.toFloat() / (leftCount - 1).toFloat()
            val nx = w * (0.09f + 0.05f * sin(t * PI.toFloat()))
            val ny = h * (0.13f + t * 0.65f)
            add(Offset(nx, ny))
        }
        // Right wing top-to-bottom
        for (i in 0 until rightCount) {
            val t = if (rightCount == 1) 0.5f else i.toFloat() / (rightCount - 1).toFloat()
            val nx = w * (0.91f - 0.05f * sin(t * PI.toFloat()))
            val ny = h * (0.13f + t * 0.65f)
            add(Offset(nx, ny))
        }
    }

    val isDense = displayNodes > 14
    val nodeOuterRadius = if (isDense) 6.8.dp.toPx() else 9.dp.toPx()
    val nodeMidRadius = if (isDense) 4.2.dp.toPx() else 5.2.dp.toPx()
    val nodeInnerRadius = if (isDense) 1.5.dp.toPx() else 2.dp.toPx()
    val dormantRadius = if (isDense) 3.8.dp.toPx() else 4.6.dp.toPx()

    // Draw red energy lines & moving energy packets into the black crystal
    val crystalTarget = Offset(cx, cy)
    nodePoints.forEachIndexed { idx, start ->
        val isCharged = idx < activeNodes
        val isRight = start.x > cx
        val elbowX = if (isRight) cx + w * 0.16f else cx - w * 0.16f
        val elbowY = start.y + (cy - start.y) * 0.25f
        val elbow = Offset(elbowX, elbowY)

        val linePath = Path().apply {
            moveTo(start.x, start.y)
            lineTo(elbow.x, elbow.y)
            lineTo(crystalTarget.x, crystalTarget.y)
        }

        if (isCharged) {
            // Outer glow
            drawPath(
                path = linePath,
                color = CrimsonRed.copy(alpha = 0.24f + boostIntensity * 0.35f),
                style = Stroke(width = if (isDense) 3.8.dp.toPx() else 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Bright red conduit line
            drawPath(
                path = linePath,
                color = lerp(CrimsonRed, EmberRed, 0.35f + boostIntensity * 0.5f),
                style = Stroke(width = if (isDense) 1.5.dp.toPx() else 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Energy packet gliding from node -> elbow -> crystal
            val staggered = (flowPhase + idx * 0.17f) % 1f
            val packetPos = interpolatePolyline(start, elbow, crystalTarget, staggered)
            drawCircle(
                color = CrimsonRed.copy(alpha = 0.45f),
                radius = if (isDense) 5.dp.toPx() else 7.dp.toPx(),
                center = packetPos
            )
            drawCircle(
                color = EmberRed,
                radius = if (isDense) 2.8.dp.toPx() else 3.8.dp.toPx(),
                center = packetPos
            )
            drawCircle(
                color = MistWhite,
                radius = if (isDense) 1.2.dp.toPx() else 1.6.dp.toPx(),
                center = packetPos
            )

            // Extra surge pulse when user sends +1 energy or finishes a routine
            if (pulseProgress > 0f) {
                val boostPos = interpolatePolyline(start, elbow, crystalTarget, pulseProgress)
                drawCircle(
                    color = MistWhite.copy(alpha = (1f - pulseProgress) * 0.9f),
                    radius = if (isDense) 3.8.dp.toPx() else 5.dp.toPx(),
                    center = boostPos
                )
            }
        } else {
            // Dormant steel grey conduit waiting for future streak days
            drawPath(
                path = linePath,
                color = SteelBorder.copy(alpha = 0.42f),
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Day Node orb
        if (isCharged) {
            drawCircle(
                color = CrimsonRed.copy(alpha = 0.35f),
                radius = nodeOuterRadius,
                center = start
            )
            drawCircle(
                color = CrimsonRed,
                radius = nodeMidRadius,
                center = start
            )
            drawCircle(
                color = MistWhite,
                radius = nodeInnerRadius,
                center = start
            )
        } else {
            drawCircle(
                color = CharcoalCard,
                radius = dormantRadius,
                center = start
            )
            drawCircle(
                color = SteelBorder,
                radius = dormantRadius,
                center = start,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }

    // Crystal tremble during pre-detonation or energy surge
    val shakeAmp = when {
        preBurstRatio > 0f && burstPhase == 0f -> (preBurstRatio * 6.dp.toPx())
        boostIntensity > 0.4f -> (boostIntensity * 2.dp.toPx())
        else -> 0f
    }
    val jitterRng = Random(lightningSeed * 31 + 7)
    val jx = if (shakeAmp > 0f) (jitterRng.nextFloat() - 0.5f) * shakeAmp else 0f
    val jy = if (shakeAmp > 0f) (jitterRng.nextFloat() - 0.5f) * shakeAmp else 0f
    val crystalCenter = Offset(cx + jx, cy + jy)

    // Crystal opacity fades briefly right at explosion blast, then reforms as fractured core
    val crystalVisibility = when {
        burstPhase in 0.01f..0.48f -> (1f - (burstPhase / 0.25f)).coerceIn(0.18f, 1f)
        burstPhase > 0.48f -> ((burstPhase - 0.48f) / 0.52f).coerceIn(0.18f, 1f)
        else -> 1f
    }

    // Draw Faceted Black Obsidian Crystal
    val crystalH = minDim * 0.36f
    val crystalW = minDim * 0.24f
    drawBlackObsidianCrystal(
        center = crystalCenter,
        halfW = crystalW,
        halfH = crystalH,
        chargeRatio = effectiveCharge.coerceIn(0f, 1f),
        visibility = crystalVisibility,
        coreBreath = coreBreath,
        isDetonatedState = isGoalComplete
    )

    // Red Lightning Arcs sparking around/out of the black crystal
    val showLightning = effectiveCharge >= 0.28f || boostIntensity > 0.1f || isExploding || isGoalComplete
    if (showLightning) {
        val boltCount = when {
            preBurstRatio > 0.3f && burstPhase == 0f -> 8
            isGoalComplete || boostIntensity > 0.25f -> 6
            effectiveCharge > 0.6f -> 4
            else -> 2
        }
        val boltAlpha = when {
            burstPhase > 0.55f -> (1f - (burstPhase - 0.55f) / 0.45f) * 0.8f
            burstPhase > 0f -> 1f
            isGoalComplete -> 0.85f
            else -> (0.45f + effectiveCharge * 0.5f).coerceIn(0.35f, 1f)
        }
        val boltLength = minDim * (0.24f + effectiveCharge * 0.16f + preBurstRatio * 0.14f)
        for (b in 0 until boltCount) {
            val boltRng = Random(lightningSeed * 131 + b * 97)
            val baseAngle = (b.toFloat() / boltCount.toFloat()) * (2f * PI.toFloat()) + boltRng.nextFloat() * 0.7f
            val boltStart = Offset(
                crystalCenter.x + cos(baseAngle) * crystalW * 0.45f,
                crystalCenter.y + sin(baseAngle) * crystalH * 0.45f
            )
            val boltEnd = Offset(
                crystalCenter.x + cos(baseAngle + (boltRng.nextFloat() - 0.5f) * 0.45f) * (crystalW * 0.5f + boltLength),
                crystalCenter.y + sin(baseAngle + (boltRng.nextFloat() - 0.5f) * 0.45f) * (crystalH * 0.5f + boltLength)
            )
            drawRedLightningBolt(
                start = boltStart,
                end = boltEnd,
                rng = boltRng,
                alpha = boltAlpha
            )
        }
    }

    // Ongoing subtle rising fire embers when Streak Goal is Completed
    if (isGoalComplete && burstPhase == 0f) {
        for (e in 0 until 14) {
            val p = (flowPhase + e * 0.071f) % 1f
            val ex = cx + sin(e * 2.1f + p * 4f) * (crystalW * 1.15f)
            val ey = (cy + crystalH * 0.55f) - p * (crystalH * 1.95f)
            val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.85f
            drawCircle(
                color = if (e % 3 == 0) FireOrange.copy(alpha = alpha) else CrimsonRed.copy(alpha = alpha),
                radius = (2.6f - p * 1.4f).dp.toPx().coerceAtLeast(1f),
                center = Offset(ex, ey)
            )
        }
    }

    // Red Fire & Sparks Explosion Effect
    if (burstPhase > 0f) {
        drawCrystalExplosion(
            center = Offset(cx, cy),
            maxRadius = minDim * 0.76f,
            progress = burstPhase,
            sparks = sparks,
            shards = shards,
            flameTongues = flameTongues
        )
    }

    // Dedicated Milestone Particle Burst & Spiraling Crimson Aura Particles
    if (milestoneBurstProgress > 0f) {
        drawMilestoneParticleBurst(
            center = Offset(cx, cy),
            maxRadius = minDim * 0.88f,
            progress = milestoneBurstProgress,
            particles = milestoneParticles
        )
    } else if (isGoalComplete) {
        // Orbiting crimson aura embers around the ascended crystal
        milestoneParticles.take(24).forEachIndexed { idx, p ->
            val orbitAngle = p.angleRad + flowPhase * (2f * PI.toFloat()) * (if (idx % 2 == 0) 0.5f else -0.35f)
            val orbitRadius = minDim * (0.28f + 0.14f * sin(flowPhase * 2f * PI.toFloat() + p.flutterPhase))
            val pos = Offset(
                cx + cos(orbitAngle) * orbitRadius,
                cy + sin(orbitAngle) * orbitRadius * 0.88f
            )
            val alpha = (0.35f + 0.55f * milestoneAuraBreath).coerceIn(0f, 0.9f)
            val particleColor = if (p.isEmberGold) FireGold else CrimsonRed
            drawCircle(
                color = CrimsonRed.copy(alpha = alpha * 0.35f),
                radius = p.radiusPx * 2.2f,
                center = pos
            )
            drawCircle(
                color = particleColor.copy(alpha = alpha),
                radius = p.radiusPx * 0.75f,
                center = pos
            )
        }
    }
}

private fun DrawScope.drawMilestoneParticleBurst(
    center: Offset,
    maxRadius: Float,
    progress: Float,
    particles: List<MilestoneAuraParticle>
) {
    val fade = (1f - progress * 0.82f).coerceIn(0f, 1f)
    val eased = 1f - (1f - progress) * (1f - progress) * (1f - progress)

    // Crimson aura wave pulse
    val waveRadius = maxRadius * (0.18f + eased * 0.92f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                CrimsonRed.copy(alpha = fade * 0.35f),
                EmberRed.copy(alpha = fade * 0.55f),
                Color.Transparent
            ),
            center = center,
            radius = waveRadius
        ),
        center = center,
        radius = waveRadius
    )

    // Radiating spiraling burst particles with crimson glow halos
    particles.forEach { p ->
        val spiralAngle = p.angleRad + p.orbitRate * eased * 0.65f
        val dist = maxRadius * p.speedScale * eased
        val px = center.x + cos(spiralAngle) * dist
        val py = center.y + sin(spiralAngle) * dist + sin(progress * 6f + p.flutterPhase) * 6.dp.toPx()
        val pos = Offset(px, py)
        val pAlpha = (fade * (0.55f + 0.45f * sin(progress * PI.toFloat() + p.flutterPhase))).coerceIn(0f, 1f)
        val coreRadius = p.radiusPx * (1.1f - progress * 0.45f)

        drawCircle(
            color = CrimsonRed.copy(alpha = pAlpha * 0.38f),
            radius = coreRadius * 2.8f,
            center = pos
        )
        drawCircle(
            color = (if (p.isEmberGold) FireGold else EmberRed).copy(alpha = pAlpha),
            radius = coreRadius.coerceAtLeast(1.2f),
            center = pos
        )
        drawCircle(
            color = MistWhite.copy(alpha = pAlpha * 0.85f),
            radius = (coreRadius * 0.45f).coerceAtLeast(0.8f),
            center = pos
        )
    }
}

private fun interpolatePolyline(a: Offset, b: Offset, c: Offset, t: Float): Offset {
    val clamped = t.coerceIn(0f, 1f)
    return if (clamped < 0.45f) {
        val local = clamped / 0.45f
        Offset(
            a.x + (b.x - a.x) * local,
            a.y + (b.y - a.y) * local
        )
    } else {
        val local = (clamped - 0.45f) / 0.55f
        Offset(
            b.x + (c.x - b.x) * local,
            b.y + (c.y - b.y) * local
        )
    }
}

private fun DrawScope.drawBlackObsidianCrystal(
    center: Offset,
    halfW: Float,
    halfH: Float,
    chargeRatio: Float,
    visibility: Float,
    coreBreath: Float,
    isDetonatedState: Boolean
) {
    val top = Offset(center.x, center.y - halfH)
    val bottom = Offset(center.x, center.y + halfH)
    val leftUpper = Offset(center.x - halfW * 0.82f, center.y - halfH * 0.28f)
    val leftLower = Offset(center.x - halfW * 0.68f, center.y + halfH * 0.36f)
    val rightUpper = Offset(center.x + halfW * 0.85f, center.y - halfH * 0.22f)
    val rightLower = Offset(center.x + halfW * 0.66f, center.y + halfH * 0.40f)
    val innerMid = Offset(center.x - halfW * 0.08f, center.y + halfH * 0.04f)

    // Left upper facet (lighter charcoal reflection)
    drawPath(
        path = Path().apply {
            moveTo(top.x, top.y)
            lineTo(leftUpper.x, leftUpper.y)
            lineTo(innerMid.x, innerMid.y)
            close()
        },
        color = ObsidianFacetLight.copy(alpha = visibility)
    )
    // Right upper facet (pitch obsidian)
    drawPath(
        path = Path().apply {
            moveTo(top.x, top.y)
            lineTo(innerMid.x, innerMid.y)
            lineTo(rightUpper.x, rightUpper.y)
            close()
        },
        color = ObsidianCore.copy(alpha = visibility)
    )
    // Left lower facet
    drawPath(
        path = Path().apply {
            moveTo(leftUpper.x, leftUpper.y)
            lineTo(leftLower.x, leftLower.y)
            lineTo(bottom.x, bottom.y)
            lineTo(innerMid.x, innerMid.y)
            close()
        },
        color = ObsidianFacetDark.copy(alpha = visibility)
    )
    // Right lower facet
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

    // Internal glowing crimson energy core & veins proportional to streak days charged
    val coreAlpha = ((0.18f + chargeRatio * 0.72f) * coreBreath * visibility).coerceIn(0f, 1f)
    if (coreAlpha > 0.05f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isDetonatedState) FireOrange else EmberRed).copy(alpha = coreAlpha),
                    CrimsonRed.copy(alpha = coreAlpha * 0.55f),
                    Color.Transparent
                ),
                center = innerMid,
                radius = halfH * (0.48f + chargeRatio * 0.25f)
            ),
            center = innerMid,
            radius = halfH * (0.48f + chargeRatio * 0.25f)
        )

        // Glowing crimson crystal fracture lines inside obsidian
        val veinColor = lerp(CrimsonRed, EmberRed, chargeRatio).copy(alpha = coreAlpha)
        val veins = Path().apply {
            moveTo(top.x, top.y + halfH * 0.14f)
            lineTo(innerMid.x, innerMid.y)
            lineTo(bottom.x, bottom.y - halfH * 0.12f)
            moveTo(leftUpper.x + halfW * 0.22f, leftUpper.y + halfH * 0.08f)
            lineTo(innerMid.x, innerMid.y)
            lineTo(rightLower.x - halfW * 0.18f, rightLower.y - halfH * 0.06f)
        }
        drawPath(
            path = veins,
            color = veinColor,
            style = Stroke(width = (1.5f + chargeRatio * 1.5f).dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Sharp metallic grey / crimson rim highlights
    val silhouette = Path().apply {
        moveTo(top.x, top.y)
        lineTo(rightUpper.x, rightUpper.y)
        lineTo(rightLower.x, rightLower.y)
        lineTo(bottom.x, bottom.y)
        lineTo(leftLower.x, leftLower.y)
        lineTo(leftUpper.x, leftUpper.y)
        close()
    }
    val edgeColor = lerp(PlatinumGrey.copy(alpha = 0.55f), CrimsonRed, chargeRatio.coerceIn(0f, 1f))
    drawPath(
        path = silhouette,
        color = edgeColor.copy(alpha = visibility),
        style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Miter)
    )
}

private fun DrawScope.drawRedLightningBolt(
    start: Offset,
    end: Offset,
    rng: Random,
    alpha: Float
) {
    val segments = 5
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
    val perpX = -dy / len
    val perpY = dx / len
    val jitter = len * 0.22f

    val path = Path().apply {
        moveTo(start.x, start.y)
        for (i in 1 until segments) {
            val t = i.toFloat() / segments.toFloat()
            val offsetAmt = (rng.nextFloat() - 0.5f) * 2f * jitter
            lineTo(
                start.x + dx * t + perpX * offsetAmt,
                start.y + dy * t + perpY * offsetAmt
            )
        }
        lineTo(end.x, end.y)
    }

    // Red outer plasma halo
    drawPath(
        path = path,
        color = CrimsonRed.copy(alpha = (alpha * 0.45f).coerceIn(0f, 1f)),
        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Bright crimson/ember bolt
    drawPath(
        path = path,
        color = EmberRed.copy(alpha = alpha.coerceIn(0f, 1f)),
        style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Hot white-pink lightning filament
    drawPath(
        path = path,
        color = MistWhite.copy(alpha = (alpha * 0.85f).coerceIn(0f, 1f)),
        style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawCrystalExplosion(
    center: Offset,
    maxRadius: Float,
    progress: Float,
    sparks: List<SparkSpec>,
    shards: List<ShardSpec>,
    flameTongues: List<FlameTongueSpec>
) {
    val fadeOut = (1f - progress).coerceIn(0f, 1f)
    val fireRadius = maxRadius * (0.22f + kotlin.math.sqrt(progress) * 0.78f)

    // Incandescent Fireball & Crimson Flame Plume
    val fireAlpha = ((1f - progress * 0.88f) * 0.92f).coerceIn(0f, 1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                MistWhite.copy(alpha = ((1f - progress * 2.2f).coerceIn(0f, 1f)) * 0.9f),
                FireGold.copy(alpha = fireAlpha * 0.85f),
                FireOrange.copy(alpha = fireAlpha * 0.80f),
                CrimsonRed.copy(alpha = fireAlpha * 0.65f),
                Color.Transparent
            ),
            center = center,
            radius = fireRadius
        ),
        center = center,
        radius = fireRadius
    )

    // Blazing Red Fire Tongues blooming radially outward
    flameTongues.forEach { tongue ->
        val tipDist = fireRadius * tongue.lengthScale * (0.65f + progress * 0.55f)
        val baseDist = fireRadius * 0.14f
        val leftAngle = tongue.angleRad - tongue.widthRad * (1f - progress * 0.4f)
        val rightAngle = tongue.angleRad + tongue.widthRad * (1f - progress * 0.4f)

        val flamePath = Path().apply {
            moveTo(
                center.x + cos(leftAngle) * baseDist,
                center.y + sin(leftAngle) * baseDist
            )
            lineTo(
                center.x + cos(tongue.angleRad) * tipDist,
                center.y + sin(tongue.angleRad) * tipDist
            )
            lineTo(
                center.x + cos(rightAngle) * baseDist,
                center.y + sin(rightAngle) * baseDist
            )
            close()
        }
        drawPath(
            path = flamePath,
            color = lerp(FireOrange, CrimsonRed, progress).copy(alpha = (fadeOut * 0.72f).coerceIn(0f, 1f))
        )
    }

    // Expanding Red Shockwave Rings
    val ring1R = maxRadius * (0.15f + progress * 0.95f)
    drawCircle(
        color = EmberRed.copy(alpha = (fadeOut * 0.85f).coerceIn(0f, 1f)),
        radius = ring1R,
        center = center,
        style = Stroke(width = (5.dp.toPx() * fadeOut).coerceAtLeast(1f))
    )
    if (progress > 0.12f) {
        val ring2P = ((progress - 0.12f) / 0.88f).coerceIn(0f, 1f)
        drawCircle(
            color = CrimsonRed.copy(alpha = ((1f - ring2P) * 0.65f).coerceIn(0f, 1f)),
            radius = maxRadius * (0.12f + ring2P * 0.85f),
            center = center,
            style = Stroke(width = (3.dp.toPx() * (1f - ring2P)).coerceAtLeast(0.8f))
        )
    }

    // Flying Shattered Black Obsidian Crystal Shards
    shards.forEach { shard ->
        val dist = maxRadius * shard.speedScale * kotlin.math.sqrt(progress)
        val sx = center.x + cos(shard.angleRad) * dist
        val sy = center.y + sin(shard.angleRad) * dist + (progress * progress * 18.dp.toPx())
        val sSize = 11.dp.toPx() * shard.sizeScale * (1f - progress * 0.35f)
        val shardAlpha = (1f - progress * 0.78f).coerceIn(0f, 1f)

        rotate(degrees = shard.spinDeg * progress, pivot = Offset(sx, sy)) {
            val shardPath = Path().apply {
                moveTo(sx, sy - sSize)
                lineTo(sx + sSize * 0.7f, sy + sSize * 0.3f)
                lineTo(sx - sSize * 0.55f, sy + sSize * 0.8f)
                close()
            }
            drawPath(path = shardPath, color = PitchBlack.copy(alpha = shardAlpha))
            drawPath(
                path = shardPath,
                color = CrimsonRed.copy(alpha = shardAlpha * 0.9f),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
    }

    // Red Fire & Ember Sparks with bright trailing streaks
    sparks.forEach { spark ->
        val travel = maxRadius * spark.speedScale * (1f - (1f - progress) * (1f - progress))
        val prevTravel = (travel * (1f - spark.tailFactor)).coerceAtLeast(0f)
        val gravity = progress * progress * 24.dp.toPx()
        val prevGravity = (progress * 0.85f) * (progress * 0.85f) * 20.dp.toPx()

        val head = Offset(
            center.x + cos(spark.angleRad) * travel,
            center.y + sin(spark.angleRad) * travel + gravity
        )
        val tail = Offset(
            center.x + cos(spark.angleRad) * prevTravel,
            center.y + sin(spark.angleRad) * prevTravel + prevGravity
        )

        val sparkAlpha = (1f - progress * 0.85f).coerceIn(0f, 1f)
        val sparkColor = if (spark.isOrange) FireOrange else CrimsonRed

        drawLine(
            color = sparkColor.copy(alpha = sparkAlpha * 0.8f),
            start = tail,
            end = head,
            strokeWidth = (spark.radiusPx * 0.65f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = if (spark.isOrange) FireGold.copy(alpha = sparkAlpha) else MistWhite.copy(alpha = sparkAlpha * 0.9f),
            radius = spark.radiusPx * (1f - progress * 0.4f),
            center = head
        )
    }
}
