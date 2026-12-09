package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import com.example.ui.motion.LenisEasing
import com.example.ui.motion.lenisEntrance
import com.example.ui.motion.lenisTween
import com.example.ui.motion.rememberLenisDampedFloat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.CalendarEvent
import com.example.model.CalendarEventType
import com.example.model.RoutineBlock
import com.example.model.UserProfile
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DimSlateText
import com.example.ui.theme.ElevatedGrey
import com.example.ui.theme.EmberContainer
import com.example.ui.theme.EmberRed
import com.example.ui.theme.MistWhite
import com.example.ui.theme.OnyxBlack
import com.example.ui.theme.PlatinumGrey
import com.example.ui.theme.SlateText
import com.example.ui.theme.SteelBorder
import com.example.util.CalendarDayCell
import com.example.util.DateHelper

@Composable
fun GamifiedCalendarView(
    monthYear: Pair<Int, Int>,
    selectedDateIso: String,
    profile: UserProfile,
    events: List<CalendarEvent>,
    routines: List<RoutineBlock>,
    onShiftMonth: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onAddMilestoneClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayIso = remember { DateHelper.todayIso() }
    val monthCells = remember(monthYear) {
        DateHelper.buildMonthGrid(monthYear.first, monthYear.second)
    }

    // Derive streak dates ending at lastActiveDate (or today)
    val streakDates = remember(profile.streakDays, profile.lastActiveDate, todayIso) {
        val anchor = profile.lastActiveDate.takeIf { it.isNotBlank() } ?: todayIso
        val count = profile.streakDays.toInt().coerceIn(0, 60)
        (0 until count).map { delta -> DateHelper.addDaysIso(anchor, -delta) }.toSet()
    }

    // Derive dates where daily routines or routine/language events were completed
    val routineCompletedDates = remember(routines, events) {
        val fromRoutines = routines.mapNotNull { it.lastCompletedDate.takeIf { d -> d.isNotBlank() } }
        val fromEvents = events.filter { it.completed }.map { it.dateIso }
        (fromRoutines + fromEvents).toSet()
    }

    val eventsByDate = remember(events) { events.groupBy { it.dateIso } }

    // Upcoming milestones sorted chronologically
    val upcomingMilestones = remember(events, todayIso) {
        events.filter {
            !it.completed &&
                it.dateIso >= todayIso &&
                (it.eventType == CalendarEventType.MILESTONE.name ||
                    it.eventType == CalendarEventType.LANGUAGE.name)
        }.sortedWith(compareBy<CalendarEvent> { it.dateIso }.thenBy { it.timeSlot })
    }

    val milestoneDates = remember(upcomingMilestones) {
        upcomingMilestones.map { it.dateIso }.toSet()
    }

    val activeDaysInMonth = remember(monthCells, streakDates, routineCompletedDates) {
        monthCells.count { it.inCurrentMonth && (it.dateIso in streakDates || it.dateIso in routineCompletedDates) }
    }

    // Lenis-driven smooth animations for streak flame and upcoming milestone pulse beacon
    val infiniteTransition = rememberInfiniteTransition(label = "gamified_calendar_anim")
    val flamePulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = lenisTween(durationMillis = 1050, easing = LenisEasing.ExpoInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_pulse"
    )
    val milestoneBeaconScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.38f,
        animationSpec = infiniteRepeatable(
            animation = lenisTween(durationMillis = 1550, easing = LenisEasing.ExpoOut),
            repeatMode = RepeatMode.Restart
        ),
        label = "milestone_beacon_scale"
    )
    val milestoneBeaconAlpha by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = lenisTween(durationMillis = 1550, easing = LenisEasing.ExpoOut),
            repeatMode = RepeatMode.Restart
        ),
        label = "milestone_beacon_alpha"
    )

    MidnightGlassCard(
        containerColor = OnyxBlack,
        borderColor = SteelBorder,
        modifier = modifier
            .fillMaxWidth()
            .lenisEntrance(delayMs = 30)
            .testTag("gamified_calendar_view")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Gamified Stats Strip: Streak Flame + Routine Shield + Next Milestone
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = CrimsonContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.scale(flamePulse)) {
                            StreakFlameCanvasIcon(modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text(
                                text = "${profile.streakDays}/${profile.streakGoalDays}d Streak",
                                style = MaterialTheme.typography.labelLarge,
                                color = MistWhite
                            )
                            Text(
                                text = "${profile.xpPoints} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmberRed
                            )
                        }
                    }
                }

                Surface(
                    color = CharcoalCard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SteelBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoutineShieldCanvasIcon(modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                text = "$activeDaysInMonth Active",
                                style = MaterialTheme.typography.labelLarge,
                                color = PlatinumGrey
                            )
                            Text(
                                text = "This month",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateText
                            )
                        }
                    }
                }
            }

            // Month Navigation Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onShiftMonth(-1) },
                    modifier = Modifier.size(48.dp).testTag("prev_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = CrimsonRed
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = DateHelper.formatMonthTitle(monthYear.first, monthYear.second),
                        style = MaterialTheme.typography.titleLarge,
                        color = MistWhite
                    )
                    Text(
                        text = "${profile.targetLanguage.uppercase()} CADENCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateText
                    )
                }

                IconButton(
                    onClick = { onShiftMonth(1) },
                    modifier = Modifier.size(48.dp).testTag("next_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = CrimsonRed
                    )
                }
            }

            // Weekday Headers
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT").forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = DimSlateText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Gamified Calendar Month Matrix with Streak Chain Bars & Animated Badges
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                monthCells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        week.forEachIndexed { colIndex, cell ->
                            val isSelected = cell.dateIso == selectedDateIso
                            val isStreak = cell.dateIso in streakDates
                            val isRoutineDone = cell.dateIso in routineCompletedDates
                            val isMilestone = cell.dateIso in milestoneDates
                            val hasEvents = eventsByDate[cell.dateIso].orEmpty().isNotEmpty()

                            val prevInStreak = colIndex > 0 && week[colIndex - 1].dateIso in streakDates
                            val nextInStreak = colIndex < 6 && week[colIndex + 1].dateIso in streakDates

                            GamifiedDayTile(
                                cell = cell,
                                isSelected = isSelected,
                                isStreak = isStreak,
                                prevInStreak = prevInStreak,
                                nextInStreak = nextInStreak,
                                isRoutineDone = isRoutineDone,
                                isMilestone = isMilestone,
                                hasEvents = hasEvents,
                                beaconScale = milestoneBeaconScale,
                                beaconAlpha = milestoneBeaconAlpha,
                                onClick = { onSelectDate(cell.dateIso) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Custom Icon Legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CharcoalSurface.copy(alpha = 0.52f))
                    .liquidGlassBadgeBorder(
                        borderColor = SteelBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendEntry(
                    icon = { StreakFlameCanvasIcon(Modifier.size(14.dp)) },
                    label = "Streak"
                )
                LegendEntry(
                    icon = { RoutineShieldCanvasIcon(Modifier.size(14.dp)) },
                    label = "Routine Done"
                )
                LegendEntry(
                    icon = { MilestoneStarCanvasIcon(Modifier.size(14.dp)) },
                    label = "Milestone"
                )
            }

            // Upcoming Milestones Interactive Strip
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "UPCOMING MILESTONES",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmberRed
                    )
                    Surface(
                        color = CrimsonContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onAddMilestoneClick)
                            .testTag("pin_milestone_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Flag, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(13.dp))
                            Text(
                                text = "+ Pin Milestone",
                                style = MaterialTheme.typography.labelSmall,
                                color = MistWhite
                            )
                        }
                    }
                }

                if (upcomingMilestones.isEmpty()) {
                    Text(
                        text = "No upcoming milestones pinned. Tap + Pin Milestone to set a language target date.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateText
                    )
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        upcomingMilestones.take(5).forEach { milestone ->
                            val daysAway = DateHelper.daysBetweenIso(todayIso, milestone.dateIso)
                            val countdownLabel = when {
                                daysAway <= 0 -> "Today"
                                daysAway == 1 -> "Tomorrow"
                                else -> "In ${daysAway}d"
                            }
                            Surface(
                                color = CharcoalCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectDate(milestone.dateIso) }
                                    .testTag("milestone_chip_${milestone.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MilestoneStarCanvasIcon(modifier = Modifier.size(16.dp))
                                    Column {
                                        Text(
                                            text = milestone.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MistWhite
                                        )
                                        Text(
                                            text = "${DateHelper.formatReadableDay(milestone.dateIso)} · $countdownLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmberRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GamifiedDayTile(
    cell: CalendarDayCell,
    isSelected: Boolean,
    isStreak: Boolean,
    prevInStreak: Boolean,
    nextInStreak: Boolean,
    isRoutineDone: Boolean,
    isMilestone: Boolean,
    hasEvents: Boolean,
    beaconScale: Float,
    beaconAlpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val popScale by rememberLenisDampedFloat(
        targetValue = if (isSelected) 1.09f else 1.0f,
        damping = 12f
    )

    Box(
        modifier = modifier
            .height(50.dp)
            .clickable(onClick = onClick)
            .testTag("calendar_day_${cell.dateIso}"),
        contentAlignment = Alignment.Center
    ) {
        // Horizontal Crimson Streak Chain Ribbon
        if (isStreak) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val barHeight = 28.dp.toPx()
                val top = (size.height - barHeight) / 2f
                val left = if (prevInStreak) 0f else 6.dp.toPx()
                val right = if (nextInStreak) size.width else size.width - 6.dp.toPx()
                if (right > left) {
                    drawRect(
                        color = CrimsonRed.copy(alpha = 0.22f),
                        topLeft = Offset(left, top),
                        size = Size(right - left, barHeight)
                    )
                }
            }
        }

        // Animated Milestone Beacon Pulse Ring
        if (isMilestone) {
            Canvas(
                modifier = Modifier
                    .size(38.dp)
                    .scale(beaconScale)
            ) {
                drawCircle(
                    color = CrimsonRed.copy(alpha = beaconAlpha),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Core Tile Surface
        Box(
            modifier = Modifier
                .size(38.dp)
                .scale(popScale)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    when {
                        isSelected -> CrimsonRed
                        cell.isToday -> EmberContainer.copy(alpha = 0.72f)
                        isRoutineDone -> ElevatedGrey.copy(alpha = 0.58f)
                        else -> Color.Transparent
                    }
                )
                .then(
                    if (isMilestone && !isSelected) {
                        Modifier.border(1.5.dp, CrimsonRed, RoundedCornerShape(11.dp))
                    } else if (cell.isToday && !isSelected) {
                        Modifier.border(1.dp, EmberRed.copy(alpha = 0.7f), RoundedCornerShape(11.dp))
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            // Routine Completed Ring Arc
            if (isRoutineDone && !isSelected) {
                Canvas(modifier = Modifier.size(32.dp)) {
                    drawArc(
                        color = PlatinumGrey.copy(alpha = 0.55f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }

            Text(
                text = cell.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected || cell.isToday || isMilestone) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isSelected -> MistWhite
                    isMilestone -> EmberRed
                    cell.isToday -> MistWhite
                    cell.inCurrentMonth -> MistWhite
                    else -> DimSlateText.copy(alpha = 0.45f)
                }
            )

            // Top-right Custom Mini Badge (Milestone Star > Streak Flame > Routine Shield)
            when {
                isMilestone -> {
                    MilestoneStarCanvasIcon(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(10.dp),
                        tint = if (isSelected) MistWhite else CrimsonRed
                    )
                }
                isStreak -> {
                    StreakFlameCanvasIcon(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(10.dp),
                        outerColor = if (isSelected) MistWhite else CrimsonRed
                    )
                }
                isRoutineDone -> {
                    RoutineShieldCanvasIcon(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(10.dp)
                    )
                }
            }

            // Bottom subtle event dot if day has scheduled items
            if (hasEvents && !isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (isMilestone) CrimsonRed else PlatinumGrey)
                )
            }
        }
    }
}

@Composable
private fun LegendEntry(
    icon: @Composable () -> Unit,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        icon()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SlateText
        )
    }
}

/**
 * Custom Canvas-drawn Crimson Streak Flame icon.
 */
@Composable
fun StreakFlameCanvasIcon(
    modifier: Modifier = Modifier,
    outerColor: Color = CrimsonRed,
    innerColor: Color = MistWhite
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val outer = Path().apply {
            moveTo(w * 0.52f, h * 0.05f)
            cubicTo(w * 0.85f, h * 0.34f, w * 0.92f, h * 0.65f, w * 0.72f, h * 0.88f)
            cubicTo(w * 0.60f, h * 0.98f, w * 0.38f, h * 0.98f, w * 0.26f, h * 0.86f)
            cubicTo(w * 0.08f, h * 0.68f, w * 0.16f, h * 0.40f, w * 0.36f, h * 0.28f)
            cubicTo(w * 0.36f, h * 0.42f, w * 0.46f, h * 0.46f, w * 0.52f, h * 0.05f)
            close()
        }
        drawPath(
            path = outer,
            brush = Brush.verticalGradient(listOf(EmberRed, outerColor))
        )
        val core = Path().apply {
            moveTo(w * 0.50f, h * 0.46f)
            cubicTo(w * 0.68f, h * 0.60f, w * 0.66f, h * 0.84f, w * 0.50f, h * 0.88f)
            cubicTo(w * 0.34f, h * 0.84f, w * 0.34f, h * 0.60f, w * 0.50f, h * 0.46f)
            close()
        }
        drawPath(path = core, color = innerColor.copy(alpha = 0.88f))
    }
}

/**
 * Custom Canvas-drawn Routine Completion Shield + Check icon.
 */
@Composable
fun RoutineShieldCanvasIcon(
    modifier: Modifier = Modifier,
    shieldColor: Color = PlatinumGrey,
    checkColor: Color = PitchBlack
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            lineTo(w * 0.88f, h * 0.22f)
            cubicTo(w * 0.88f, h * 0.56f, w * 0.74f, h * 0.80f, w * 0.50f, h * 0.94f)
            cubicTo(w * 0.26f, h * 0.80f, w * 0.12f, h * 0.56f, w * 0.12f, h * 0.22f)
            close()
        }
        drawPath(path = shield, color = shieldColor)
        val check = Path().apply {
            moveTo(w * 0.30f, h * 0.50f)
            lineTo(w * 0.45f, h * 0.65f)
            lineTo(w * 0.72f, h * 0.36f)
        }
        drawPath(
            path = check,
            color = checkColor,
            style = Stroke(width = w * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Custom Canvas-drawn Milestone 4-Point Diamond Beacon icon.
 */
@Composable
fun MilestoneStarCanvasIcon(
    modifier: Modifier = Modifier,
    tint: Color = CrimsonRed
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val star = Path().apply {
            moveTo(w * 0.50f, h * 0.04f)
            lineTo(w * 0.64f, h * 0.36f)
            lineTo(w * 0.96f, h * 0.50f)
            lineTo(w * 0.64f, h * 0.64f)
            lineTo(w * 0.50f, h * 0.96f)
            lineTo(w * 0.36f, h * 0.64f)
            lineTo(w * 0.04f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.36f)
            close()
        }
        drawPath(path = star, color = tint)
        drawCircle(
            color = MistWhite,
            radius = w * 0.12f,
            center = Offset(w * 0.50f, h * 0.50f)
        )
    }
}

private val PitchBlack = Color(0xFF050507)
