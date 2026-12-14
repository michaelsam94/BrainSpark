package com.michaelsam94.brainspark.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.michaelsam94.brainspark.R
import com.michaelsam94.brainspark.data.model.FocusSession
import com.michaelsam94.brainspark.data.model.GameType
import com.michaelsam94.brainspark.ui.theme.JetBrainsMonoFontFamily
import com.michaelsam94.brainspark.ui.theme.LocalBrainSparkAccents
import com.michaelsam94.brainspark.ui.viewmodel.DashboardData

@Composable
fun FocusArenaScreen(
    data: DashboardData,
    onLaunchGame: (GameType, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalBrainSparkAccents.current
    // Default to 180s (3-Min Focus Workout); optional 45s Quick Reset
    var selectedDurationSeconds by remember { mutableIntStateOf(180) }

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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.focus_hub_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.focus_hub_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    FilterChip(
                        selected = selectedDurationSeconds == 180,
                        onClick = { selectedDurationSeconds = 180 },
                        label = { Text("3-Min Workout") },
                        modifier = Modifier.testTag("duration_3min_chip")
                    )
                    FilterChip(
                        selected = selectedDurationSeconds == 45,
                        onClick = { selectedDurationSeconds = 45 },
                        label = { Text("45-Sec Reset") },
                        modifier = Modifier.testTag("duration_45sec_chip")
                    )
                }
            }

            item {
                val bestMem = data.profile?.bestMemoryScore ?: 0L
                val bestRx = data.profile?.bestReactionMs ?: 0L
                val bestDual = data.profile?.bestDualScore ?: 0L

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    GameModeCard(
                        gameType = GameType.MEMORY_GRID,
                        icon = Icons.Rounded.GridView,
                        accent = MaterialTheme.colorScheme.primary,
                        bestLabel = if (bestMem > 0L) "Best $bestMem pts" else "New Protocol",
                        durationSeconds = selectedDurationSeconds,
                        onStart = { onLaunchGame(GameType.MEMORY_GRID, selectedDurationSeconds) }
                    )
                    GameModeCard(
                        gameType = GameType.REACTION_SPEED,
                        icon = Icons.Rounded.Bolt,
                        accent = accents.sparkAmber,
                        bestLabel = if (bestRx > 0L) "Fastest ${bestRx} ms" else "New Protocol",
                        durationSeconds = selectedDurationSeconds,
                        onStart = { onLaunchGame(GameType.REACTION_SPEED, selectedDurationSeconds) }
                    )
                    GameModeCard(
                        gameType = GameType.DUAL_ATTENTION,
                        icon = Icons.Rounded.Splitscreen,
                        accent = accents.dualViolet,
                        bestLabel = if (bestDual > 0L) "Best $bestDual pts" else "New Protocol",
                        durationSeconds = selectedDurationSeconds,
                        onStart = { onLaunchGame(GameType.DUAL_ATTENTION, selectedDurationSeconds) }
                    )
                }
            }

            if (data.recentSessions.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Recent Sessions",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(data.recentSessions.take(6), key = { it.id }) { session ->
                    RecentSessionRow(session = session)
                }
            }
        }
    }
}

@Composable
private fun GameModeCard(
    gameType: GameType,
    icon: ImageVector,
    accent: Color,
    bestLabel: String,
    durationSeconds: Int,
    onStart: () -> Unit
) {
    val accents = LocalBrainSparkAccents.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accents.cardBorder, MaterialTheme.shapes.large)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = gameType.title,
                            tint = accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = gameType.skillTag.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Text(
                        text = gameType.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape
                ) {
                    Text(
                        text = bestLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = gameType.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color.White
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("start_game_${gameType.name}")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                val label = if (durationSeconds >= 60) "Start ${durationSeconds / 60}-Min Drill" else "Start ${durationSeconds}s Sprint"
                Text(label, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun RecentSessionRow(session: FocusSession) {
    val type = GameType.fromRaw(session.gameType)
    val accents = LocalBrainSparkAccents.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accents.cardBorder, MaterialTheme.shapes.medium)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(type.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${session.dateKey} • ${session.accuracyPercent}% accuracy",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (type == GameType.REACTION_SPEED && session.avgReactionMs > 0L) {
                    "${session.avgReactionMs} ms"
                } else {
                    "${session.score} pts"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
