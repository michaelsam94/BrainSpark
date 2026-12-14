package com.michaelsam94.brainspark.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.michaelsam94.brainspark.data.model.GameType
import com.michaelsam94.brainspark.ui.games.DualPulseDrill
import com.michaelsam94.brainspark.ui.games.EchoGridDrill
import com.michaelsam94.brainspark.ui.games.LiveGameStats
import com.michaelsam94.brainspark.ui.games.SparkReflexDrill
import com.michaelsam94.brainspark.ui.theme.JetBrainsMonoFontFamily
import com.michaelsam94.brainspark.ui.theme.LocalBrainSparkAccents
import kotlinx.coroutines.delay

@Composable
fun FocusGamePlayScreen(
    gameType: GameType,
    durationSeconds: Int,
    onCompleteWorkout: (
        score: Int,
        accuracyPercent: Int,
        elapsedSeconds: Int,
        avgReactionMs: Int,
        maxLevel: Int
    ) -> Unit,
    onExit: () -> Unit
) {
    val accents = LocalBrainSparkAccents.current
    val totalSec = durationSeconds.coerceIn(30, 600)
    var remainingSec by remember { mutableIntStateOf(totalSec) }
    var finished by remember { mutableStateOf(false) }
    var savedOnce by remember { mutableStateOf(false) }
    var stats by remember { mutableStateOf(LiveGameStats()) }

    BackHandler(enabled = true) {
        onExit()
    }

    LaunchedEffect(finished) {
        while (!finished && remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
            if (remainingSec <= 0) {
                finished = true
            }
        }
    }

    fun finishAndSave() {
        finished = true
        if (!savedOnce) {
            savedOnce = true
            val elapsed = (totalSec - remainingSec).coerceAtLeast(1)
            onCompleteWorkout(
                stats.score,
                stats.accuracyPercent,
                elapsed,
                stats.avgReactionMs,
                stats.maxLevel
            )
        }
    }

    LaunchedEffect(finished) {
        if (finished && !savedOnce) {
            finishAndSave()
        }
    }

    val mins = remainingSec / 60
    val secs = remainingSec % 60
    val timeText = "%d:%02d".format(mins, secs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("game_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Exit workout"
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(gameType.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(
                        onClick = { finishAndSave() },
                        enabled = !finished,
                        modifier = Modifier.testTag("finish_early_button")
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Finish")
                    }
                }

                LinearProgressIndicator(
                    progress = { remainingSec.toFloat() / totalSec.toFloat() },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    HudMetric("SCORE", "${stats.score}")
                    HudMetric("ACCURACY", "${stats.accuracyPercent}%")
                    HudMetric(
                        label = if (gameType == GameType.REACTION_SPEED) "AVG MS" else "LEVEL",
                        value = if (gameType == GameType.REACTION_SPEED) {
                            if (stats.avgReactionMs > 0) "${stats.avgReactionMs}ms" else "—"
                        } else {
                            "${stats.maxLevel}"
                        }
                    )
                }
            }

            // Center Arena or Victory Summary
            if (!finished) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    when (gameType) {
                        GameType.MEMORY_GRID -> EchoGridDrill(
                            isActive = true,
                            onStatsUpdate = { stats = it }
                        )
                        GameType.REACTION_SPEED -> SparkReflexDrill(
                            isActive = true,
                            onStatsUpdate = { stats = it }
                        )
                        GameType.DUAL_ATTENTION -> DualPulseDrill(
                            isActive = true,
                            onStatsUpdate = { stats = it }
                        )
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, accents.vitalityEmerald.copy(alpha = 0.5f), MaterialTheme.shapes.extraLarge)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Workout complete",
                            tint = accents.vitalityEmerald,
                            modifier = Modifier.size(52.dp)
                        )
                        Text(
                            text = "Neural Spark Complete!",
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "You replaced passive scrolling with active cognitive focus.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            HudMetric("FINAL SCORE", "${stats.score}")
                            HudMetric("ACCURACY", "${stats.accuracyPercent}%")
                            HudMetric(
                                label = if (gameType == GameType.REACTION_SPEED) "AVG SPEED" else "PEAK LEVEL",
                                value = if (gameType == GameType.REACTION_SPEED) "${stats.avgReactionMs}ms" else "${stats.maxLevel}"
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onExit,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("workout_done_button")
                        ) {
                            Text("Back to BrainSpark")
                        }
                    }
                }
            }

            // Bottom subtle cue
            if (!finished) {
                OutlinedButton(
                    onClick = onExit,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("End Without Saving")
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HudMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
