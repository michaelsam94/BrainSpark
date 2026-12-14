package com.michaelsam94.brainspark.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotTouch
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michaelsam94.brainspark.ui.theme.JetBrainsMonoFontFamily
import com.michaelsam94.brainspark.ui.theme.LocalBrainSparkAccents
import kotlinx.coroutines.delay
import kotlin.random.Random

data class LiveGameStats(
    val score: Int = 0,
    val attempts: Int = 0,
    val hits: Int = 0,
    val maxLevel: Int = 1,
    val reactionSamplesMs: List<Int> = emptyList()
) {
    val accuracyPercent: Int
        get() = if (attempts <= 0) 100 else ((hits * 100f) / attempts).toInt().coerceIn(0, 100)

    val avgReactionMs: Int
        get() = if (reactionSamplesMs.isEmpty()) 0 else reactionSamplesMs.average().toInt()
}

@Composable
fun EchoGridDrill(
    isActive: Boolean,
    onStatsUpdate: (LiveGameStats) -> Unit
) {
    val accents = LocalBrainSparkAccents.current
    val haptics = LocalHapticFeedback.current

    var stats by remember { mutableStateOf(LiveGameStats()) }
    var level by remember { mutableIntStateOf(1) }
    var roundIndex by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("WATCH") } // WATCH, RECALL, FEEDBACK
    var feedbackGood by remember { mutableStateOf(true) }
    var litCell by remember { mutableIntStateOf(-1) }
    val sequence = remember { mutableStateListOf<Int>() }
    val userInput = remember { mutableStateListOf<Int>() }

    val gridSize = if (level >= 3) 4 else 3
    val totalCells = gridSize * gridSize

    LaunchedEffect(roundIndex, isActive) {
        if (!isActive) return@LaunchedEffect
        phase = "WATCH"
        litCell = -1
        userInput.clear()
        sequence.clear()
        val seqLen = (level + 2).coerceAtMost(8)
        var last = -1
        repeat(seqLen) {
            var next = Random.nextInt(totalCells)
            if (next == last) next = (next + 1) % totalCells
            sequence.add(next)
            last = next
        }
        delay(350L)
        for (cell in sequence) {
            if (!isActive) return@LaunchedEffect
            litCell = cell
            delay(460L)
            litCell = -1
            delay(150L)
        }
        phase = "RECALL"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = CircleShape
        ) {
            Text(
                text = when (phase) {
                    "WATCH" -> "LEVEL $level • WATCH SEQUENCE (${sequence.size})"
                    "RECALL" -> "TAP IN ORDER (${userInput.size}/${sequence.size})"
                    else -> if (feedbackGood) "SEQUENCE LOCKED!" else "MISSED — RECALIBRATING"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = when {
                    phase == "FEEDBACK" && !feedbackGood -> MaterialTheme.colorScheme.error
                    phase == "FEEDBACK" && feedbackGood -> accents.vitalityEmerald
                    else -> MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .aspectRatio(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (row in 0 until gridSize) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (col in 0 until gridSize) {
                        val cellIndex = row * gridSize + col
                        val isLit = litCell == cellIndex
                        val isTapped = cellIndex in userInput && phase == "RECALL"
                        val tileColor by animateColorAsState(
                            targetValue = when {
                                phase == "FEEDBACK" && feedbackGood && cellIndex in sequence -> accents.vitalityEmerald
                                phase == "FEEDBACK" && !feedbackGood && cellIndex == litCell -> MaterialTheme.colorScheme.error
                                isLit -> accents.sparkAmber
                                isTapped -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            label = "tileColor"
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (isLit) 1.05f else 1f,
                            animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
                            label = "tileScale"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .scale(scale)
                                .clip(RoundedCornerShape(16.dp))
                                .background(tileColor)
                                .border(
                                    1.5.dp,
                                    if (isLit) accents.sparkAmber else accents.cardBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable(enabled = isActive && phase == "RECALL") {
                                    val expected = sequence.getOrNull(userInput.size)
                                    if (expected == cellIndex) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        userInput.add(cellIndex)
                                        if (userInput.size == sequence.size) {
                                            feedbackGood = true
                                            phase = "FEEDBACK"
                                            val nextLevel = (level + 1).coerceAtMost(8)
                                            val pts = 120 + level * 45
                                            stats = stats.copy(
                                                score = stats.score + pts,
                                                attempts = stats.attempts + 1,
                                                hits = stats.hits + 1,
                                                maxLevel = maxOf(stats.maxLevel, nextLevel)
                                            )
                                            onStatsUpdate(stats)
                                            level = nextLevel
                                        }
                                    } else {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        litCell = cellIndex
                                        feedbackGood = false
                                        phase = "FEEDBACK"
                                        stats = stats.copy(attempts = stats.attempts + 1)
                                        onStatsUpdate(stats)
                                        level = maxOf(1, level - 1)
                                    }
                                }
                                .testTag("echo_cell_$cellIndex")
                        )
                    }
                }
            }
        }

        LaunchedEffect(phase) {
            if (phase == "FEEDBACK" && isActive) {
                delay(650L)
                roundIndex += 1
            }
        }
    }
}

@Composable
fun SparkReflexDrill(
    isActive: Boolean,
    onStatsUpdate: (LiveGameStats) -> Unit
) {
    val accents = LocalBrainSparkAccents.current
    val errorColor = MaterialTheme.colorScheme.error
    val haptics = LocalHapticFeedback.current

    var stats by remember { mutableStateOf(LiveGameStats()) }
    var stage by remember { mutableStateOf("WAIT") } // WAIT, GO, NOGO, RESULT
    var trialSeed by remember { mutableIntStateOf(0) }
    var stimulusStartNs by remember { mutableLongStateOf(0L) }
    var resultText by remember { mutableStateOf("Wait for the amber spark...") }
    var resultAccent by remember { mutableStateOf(Color.Unspecified) }

    LaunchedEffect(trialSeed, isActive) {
        if (!isActive) return@LaunchedEffect
        stage = "WAIT"
        resultText = "Hold steady... wait for the spark"
        resultAccent = Color.Unspecified
        val jitterMs = Random.nextLong(850L, 2100L)
        delay(jitterMs)
        if (!isActive) return@LaunchedEffect

        val isGo = Random.nextFloat() < 0.72f
        if (isGo) {
            stimulusStartNs = System.nanoTime()
            stage = "GO"
            resultText = "TAP NOW!"
            delay(1800L)
            if (stage == "GO") {
                stage = "RESULT"
                resultText = "Too slow! Missed window"
                resultAccent = accents.sparkAmber
                stats = stats.copy(attempts = stats.attempts + 1)
                onStatsUpdate(stats)
                delay(700L)
                trialSeed += 1
            }
        } else {
            stage = "NOGO"
            resultText = "DECOY — DO NOT TAP!"
            delay(1150L)
            if (stage == "NOGO") {
                stage = "RESULT"
                resultText = "Clean restraint! +100"
                resultAccent = accents.vitalityEmerald
                stats = stats.copy(
                    score = stats.score + 100,
                    attempts = stats.attempts + 1,
                    hits = stats.hits + 1
                )
                onStatsUpdate(stats)
                delay(650L)
                trialSeed += 1
            }
        }
    }

    val orbColor by animateColorAsState(
        targetValue = when (stage) {
            "GO" -> accents.sparkAmber
            "NOGO" -> MaterialTheme.colorScheme.error
            "RESULT" -> if (resultAccent != Color.Unspecified) resultAccent else MaterialTheme.colorScheme.surfaceVariant
            else -> MaterialTheme.colorScheme.surface
        },
        label = "reflexOrb"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = resultText,
            style = MaterialTheme.typography.titleLarge,
            color = when (stage) {
                "GO" -> accents.sparkAmber
                "NOGO" -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onBackground
            },
            textAlign = TextAlign.Center
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(220.dp)
                .clip(CircleShape)
                .background(orbColor)
                .border(
                    width = 3.dp,
                    color = when (stage) {
                        "GO" -> accents.sparkAmber
                        "NOGO" -> MaterialTheme.colorScheme.error
                        else -> accents.cardBorder
                    },
                    shape = CircleShape
                )
                .clickable(enabled = isActive && stage != "RESULT") {
                    when (stage) {
                        "GO" -> {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            val elapsedMs = ((System.nanoTime() - stimulusStartNs) / 1_000_000L)
                                .toInt()
                                .coerceIn(80, 1800)
                            val speedBonus = (450 - elapsedMs).coerceAtLeast(40)
                            val pts = 80 + (speedBonus / 2)
                            stage = "RESULT"
                            resultText = "${elapsedMs} ms! +$pts pts"
                            resultAccent = accents.vitalityEmerald
                            stats = stats.copy(
                                score = stats.score + pts,
                                attempts = stats.attempts + 1,
                                hits = stats.hits + 1,
                                reactionSamplesMs = stats.reactionSamplesMs + elapsedMs
                            )
                            onStatsUpdate(stats)
                        }
                        "NOGO" -> {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            stage = "RESULT"
                            resultText = "Impulse trap! Avoid crimson"
                            resultAccent = errorColor
                            stats = stats.copy(attempts = stats.attempts + 1)
                            onStatsUpdate(stats)
                        }
                        "WAIT" -> {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            stage = "RESULT"
                            resultText = "Early tap! Wait for amber"
                            resultAccent = errorColor
                            stats = stats.copy(attempts = stats.attempts + 1)
                            onStatsUpdate(stats)
                        }
                    }
                }
                .testTag("reflex_tap_orb")
        ) {
            Icon(
                imageVector = when (stage) {
                    "NOGO" -> Icons.Rounded.DoNotTouch
                    else -> Icons.Rounded.Bolt
                },
                contentDescription = "Reaction target",
                tint = if (stage == "GO" || stage == "NOGO") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(64.dp)
            )
        }

        LaunchedEffect(stage) {
            if (stage == "RESULT" && isActive) {
                delay(700L)
                trialSeed += 1
            }
        }

        Text(
            text = if (stats.avgReactionMs > 0) "Avg Speed: ${stats.avgReactionMs} ms" else "Tap amber • Hold on crimson",
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class StroopPrompt(
    val word: String,
    val inkName: String,
    val inkColor: Color
) {
    val isMatch: Boolean get() = word == inkName
}

@Composable
fun DualPulseDrill(
    isActive: Boolean,
    onStatsUpdate: (LiveGameStats) -> Unit
) {
    val accents = LocalBrainSparkAccents.current
    val haptics = LocalHapticFeedback.current

    val colorChoices = remember(accents) {
        listOf(
            "COBALT" to Color(0xFF2563EB),
            "AMBER" to Color(0xFFF59E0B),
            "EMERALD" to Color(0xFF10B981),
            "CRIMSON" to Color(0xFFEF4444)
        )
    }

    fun nextPrompt(): StroopPrompt {
        val wordIdx = Random.nextInt(colorChoices.size)
        val shouldMatch = Random.nextBoolean()
        val inkIdx = if (shouldMatch) wordIdx else (wordIdx + 1 + Random.nextInt(colorChoices.size - 1)) % colorChoices.size
        return StroopPrompt(
            word = colorChoices[wordIdx].first,
            inkName = colorChoices[inkIdx].first,
            inkColor = colorChoices[inkIdx].second
        )
    }

    var stats by remember { mutableStateOf(LiveGameStats()) }
    var prompt by remember { mutableStateOf(nextPrompt()) }
    var beaconActive by remember { mutableStateOf(false) }
    var beaconProgress by remember { mutableFloatStateOf(1f) }
    var statusBanner by remember { mutableStateOf("Classify word vs ink color") }

    // Peripheral dual-attention beacon spawner
    LaunchedEffect(isActive) {
        while (isActive) {
            delay(Random.nextLong(2600L, 4800L))
            if (!isActive) break
            beaconActive = true
            val totalMs = 2400L
            val stepMs = 60L
            var elapsed = 0L
            while (elapsed < totalMs && beaconActive && isActive) {
                beaconProgress = 1f - (elapsed.toFloat() / totalMs.toFloat())
                delay(stepMs)
                elapsed += stepMs
            }
            if (beaconActive) {
                beaconActive = false
                statusBanner = "Missed edge beacon!"
                stats = stats.copy(attempts = stats.attempts + 1)
                onStatsUpdate(stats)
            }
        }
    }

    fun answerStroop(userSaysMatch: Boolean) {
        if (!isActive) return
        val correct = userSaysMatch == prompt.isMatch
        if (correct) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            statusBanner = "Clean classify! +90"
            stats = stats.copy(
                score = stats.score + 90,
                attempts = stats.attempts + 1,
                hits = stats.hits + 1
            )
        } else {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            statusBanner = "Ink mismatch — refocus!"
            stats = stats.copy(attempts = stats.attempts + 1)
        }
        onStatsUpdate(stats)
        prompt = nextPrompt()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Secondary Stream: Peripheral Edge Beacon
        Surface(
            color = if (beaconActive) accents.sparkAmberContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.5.dp,
                    if (beaconActive) accents.sparkAmber else accents.cardBorder,
                    MaterialTheme.shapes.medium
                )
                .clickable(enabled = isActive && beaconActive) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    beaconActive = false
                    statusBanner = "Beacon captured! +140"
                    stats = stats.copy(
                        score = stats.score + 140,
                        attempts = stats.attempts + 1,
                        hits = stats.hits + 1,
                        maxLevel = stats.maxLevel + 1
                    )
                    onStatsUpdate(stats)
                }
                .testTag("dual_edge_beacon")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Peripheral beacon",
                            tint = if (beaconActive) accents.sparkAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (beaconActive) "BEACON ACTIVE — TAP NOW!" else "Peripheral Beacon Standby",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (beaconActive) accents.onSparkAmberContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (beaconActive) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { beaconProgress },
                        color = accents.sparkAmber,
                        trackColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }

        // Primary Stream: Stroop Color Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, accents.cardBorder, MaterialTheme.shapes.extraLarge)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 32.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "DOES WORD MATCH INK COLOR?",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = prompt.word,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = prompt.inkColor
                )
                Text(
                    text = statusBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { answerStroop(false) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("dual_mismatch_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("MISMATCH")
            }
            Button(
                onClick = { answerStroop(true) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accents.dualViolet,
                    contentColor = Color.White
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("dual_match_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("MATCH")
            }
        }
    }
}
