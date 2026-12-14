package com.michaelsam94.brainspark.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.michaelsam94.brainspark.R
import com.michaelsam94.brainspark.data.model.GameType
import com.michaelsam94.brainspark.data.model.HabitCatalog
import com.michaelsam94.brainspark.data.model.HabitPreset
import com.michaelsam94.brainspark.data.model.MetricType
import com.michaelsam94.brainspark.data.model.MicroHabit
import com.michaelsam94.brainspark.ui.theme.JetBrainsMonoFontFamily
import com.michaelsam94.brainspark.ui.theme.LocalBrainSparkAccents
import com.michaelsam94.brainspark.ui.viewmodel.DashboardData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayDashboardScreen(
    data: DashboardData,
    onIncrementHabit: (MicroHabit, Long, Long) -> Unit,
    onAddHabit: (String, MetricType, String, Long, Long, Long) -> Unit,
    onUpdateHabit: (String, String, Long, Long, Boolean) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onQuickStartFocus: (GameType) -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalBrainSparkAccents.current
    var showStackSheet by remember { mutableStateOf(false) }

    val focusMinutesToday = data.todayFocusSeconds / 60
    val focusGoal = (data.profile?.dailyFocusGoalMinutes ?: 5L).toInt()
    val focusStreak = (data.profile?.currentFocusStreak ?: 0L).toInt()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Header Row: Clean Greeting + Streak Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Today's Spark",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${data.todayCompletedHabitsCount}/${data.activeHabits.size} core habits • ${focusMinutesToday}m/${focusGoal}m focus",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = accents.sparkAmberContainer,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Focus streak",
                                tint = accents.sparkAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${focusStreak}d",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = accents.onSparkAmberContainer
                            )
                        }
                    }
                }
            }

            item {
                // Anti-Doomscroll Quick-Launch Hero Card
                AntiDoomscrollCard(
                    onStart = { onQuickStartFocus(GameType.REACTION_SPEED) }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.today_core_stack),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = { showStackSheet = true },
                        modifier = Modifier.testTag("edit_habit_stack_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.today_edit_stack))
                    }
                }
            }

            if (data.activeHabits.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accents.cardBorder, MaterialTheme.shapes.large)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = stringResource(R.string.today_empty_stack),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilledTonalButton(onClick = { showStackSheet = true }) {
                                Text(stringResource(R.string.today_edit_stack))
                            }
                        }
                    }
                }
            } else {
                items(data.activeHabits, key = { it.id }) { habit ->
                    val log = data.logsByHabitAndDate[habit.id to data.todayKey]
                    val currentProgress = log?.progressValue ?: 0L
                    MicroHabitWidgetCard(
                        habit = habit,
                        currentProgress = currentProgress,
                        last7Days = data.last7Days,
                        isCompletedOnDay = { dayKey ->
                            data.logsByHabitAndDate[habit.id to dayKey]?.completed == true
                        },
                        onIncrement = { onIncrementHabit(habit, currentProgress, habit.stepAmount) },
                        onDecrement = { onIncrementHabit(habit, currentProgress, -habit.stepAmount) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showStackSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showStackSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            HabitStackEditorSheet(
                habits = data.habits,
                onAddPreset = { preset ->
                    onAddHabit(
                        preset.title,
                        preset.metricType,
                        preset.unit,
                        preset.dailyTarget.toLong(),
                        preset.stepAmount.toLong(),
                        data.habits.size.toLong()
                    )
                },
                onAddCustom = { title, unit, target, step ->
                    onAddHabit(
                        title,
                        MetricType.CUSTOM,
                        unit,
                        target,
                        step,
                        data.habits.size.toLong()
                    )
                },
                onToggleActive = { habit, active ->
                    onUpdateHabit(habit.id, habit.title, habit.dailyTarget, habit.stepAmount, active)
                },
                onDelete = onDeleteHabit,
                onClose = { showStackSheet = false }
            )
        }
    }
}

@Composable
private fun AntiDoomscrollCard(onStart: () -> Unit) {
    val accents = LocalBrainSparkAccents.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.linearGradient(
                    colors = listOf(accents.heroStart, accents.heroEnd)
                )
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_focus_hero_1797255846362),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.32f,
            modifier = Modifier
                .matchParentSize()
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = accents.sparkAmber.copy(alpha = 0.18f),
                shape = CircleShape
            ) {
                Text(
                    text = "ANTI-DOOMSCROLL RESET",
                    style = MaterialTheme.typography.labelSmall,
                    color = accents.sparkAmber,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = stringResource(R.string.today_anti_doomscroll_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
            Text(
                text = stringResource(R.string.today_anti_doomscroll_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFCBD5E1)
            )
            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accents.sparkAmber,
                    contentColor = Color(0xFF0F172A)
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("quick_start_workout_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.today_start_workout),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun MicroHabitWidgetCard(
    habit: MicroHabit,
    currentProgress: Long,
    last7Days: List<String>,
    isCompletedOnDay: (String) -> Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val accents = LocalBrainSparkAccents.current
    val haptics = LocalHapticFeedback.current
    val metricType = MetricType.fromRaw(habit.metricType)
    val accentColor = when (metricType) {
        MetricType.HYDRATION -> accents.cyanBeacon
        MetricType.STEPS -> accents.vitalityEmerald
        MetricType.FASTING -> accents.dualViolet
        MetricType.SUPPLEMENTS -> accents.sparkAmber
        MetricType.FOCUS -> MaterialTheme.colorScheme.primary
        MetricType.CUSTOM -> MaterialTheme.colorScheme.primary
    }

    val target = habit.dailyTarget.coerceAtLeast(1L)
    val ratio = (currentProgress.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = ratio,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "habitRing"
    )
    val completedToday = currentProgress >= target

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (completedToday) 1.5.dp else 1.dp,
                color = if (completedToday) accentColor.copy(alpha = 0.65f) else accents.cardBorder,
                shape = MaterialTheme.shapes.large
            )
            .testTag("habit_card_${habit.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Progress Ring with Metric Icon
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(58.dp)
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 6.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Icon(
                        imageVector = if (completedToday) Icons.Rounded.Check else habitIcon(metricType),
                        contentDescription = habit.title,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = accentColor.copy(alpha = 0.14f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "${habit.currentStreak}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$currentProgress / $target ${habit.unit}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (completedToday) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Quick - / + buttons (min 48dp touch targets)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDecrement()
                        },
                        enabled = currentProgress > 0L,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("habit_minus_${habit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease ${habit.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = accentColor,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onIncrement()
                            }
                            .testTag("habit_plus_${habit.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add ${habit.stepAmount} ${habit.unit} to ${habit.title}",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Minimalist 7-Day Dot Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "+${habit.stepAmount} ${habit.unit} tap",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    last7Days.forEach { dayKey ->
                        val done = isCompletedOnDay(dayKey)
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(
                                    if (done) accentColor else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitStackEditorSheet(
    habits: List<MicroHabit>,
    onAddPreset: (HabitPreset) -> Unit,
    onAddCustom: (String, String, Long, Long) -> Unit,
    onToggleActive: (MicroHabit, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onClose: () -> Unit
) {
    var customTitle by remember { mutableStateOf("") }
    var customUnit by remember { mutableStateOf("min") }
    var customTarget by remember { mutableStateOf("15") }
    var customStep by remember { mutableStateOf("5") }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Your Core Habit Stack",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Keep 2–4 daily metrics active for zero clutter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onClose) {
                    Text("Done")
                }
            }
        }

        items(habits, key = { it.id }) { habit ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(habit.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Target: ${habit.dailyTarget} ${habit.unit} (+${habit.stepAmount})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = habit.active,
                        onCheckedChange = { onToggleActive(habit, it) }
                    )
                    IconButton(onClick = { onDelete(habit.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${habit.title}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Quick-Add Micro-Habits",
                style = MaterialTheme.typography.titleMedium
            )
        }

        val existingTitles = habits.map { it.title.lowercase() }.toSet()
        val availablePresets = HabitCatalog.presets.filter { it.title.lowercase() !in existingTitles }
        items(availablePresets, key = { it.title }) { preset ->
            OutlinedButton(
                onClick = { onAddPreset(preset) },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("${preset.title} • ${preset.dailyTarget} ${preset.unit}")
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Create Custom Metric",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { if (it.length <= 40) customTitle = it },
                    label = { Text("Habit name (e.g., Cold Shower)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customTarget,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 5) customTarget = it },
                        label = { Text("Target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customStep,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 5) customStep = it },
                        label = { Text("Step") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customUnit,
                        onValueChange = { if (it.length <= 16) customUnit = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        val t = customTarget.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                        val s = customStep.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                        if (customTitle.isNotBlank() && customUnit.isNotBlank()) {
                            onAddCustom(customTitle, customUnit, t, s)
                            customTitle = ""
                        }
                    },
                    enabled = customTitle.isNotBlank() && customUnit.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Add Custom Micro-Habit")
                }
            }
        }
    }
}

private fun habitIcon(type: MetricType): ImageVector = when (type) {
    MetricType.HYDRATION -> Icons.Rounded.WaterDrop
    MetricType.STEPS -> Icons.AutoMirrored.Rounded.DirectionsWalk
    MetricType.FASTING -> Icons.Rounded.Schedule
    MetricType.SUPPLEMENTS -> Icons.Rounded.Medication
    MetricType.FOCUS -> Icons.Rounded.WbSunny
    MetricType.CUSTOM -> Icons.Rounded.Psychology
}
