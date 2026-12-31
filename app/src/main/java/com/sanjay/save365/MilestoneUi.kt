package com.sanjay.save365

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
internal fun MilestoneCollection(challenge: Challenge) {
    val colors = MaterialTheme.colorScheme
    val reached = remember(challenge.deposits, challenge.goalAmount, challenge.multiplier, challenge.count) { challenge.reachedMilestones() }
    Surface(shape = RoundedCornerShape(22.dp), color = colors.surface, border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Milestones", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("${reached.size} / ${Milestone.entries.size}", fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
            Milestone.entries.forEach { milestone ->
                val earned = milestone in reached
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(CircleShape)
                        .background(if (earned) colors.secondaryContainer else colors.background), contentAlignment = Alignment.Center) {
                        Symbol(if (earned) Glyph.TROPHY else Glyph.LOCK,
                            if (earned) colors.secondary else colors.onSurfaceVariant, Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(milestone.label, fontWeight = FontWeight.Medium)
                        if (earned) Text("Achieved", color = colors.secondary, fontSize = 11.sp)
                        else if (milestone.percent > 0) {
                            val threshold = (challenge.target * milestone.percent + 99) / 100
                            Text("${money((threshold - challenge.saved).coerceAtLeast(0))} to go",
                                fontSize = 12.sp, color = colors.onSurfaceVariant)
                        } else Text("Record your first deposit", fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                    if (earned) Symbol(Glyph.CHECK, colors.secondary, Modifier.size(19.dp))
                }
            }
        }
    }
}

private data class Particle(val angle: Float, val distance: Float, val length: Float, val color: Color)

@Composable
internal fun MilestoneDialog(celebration: MilestoneCelebration, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val progress = remember(celebration) { Animatable(0f) }
    val palette = listOf(BrandLime, colors.primary, colors.secondary, Color(0xFFE2E8C5), Color(0xFF779E27))
    val particles = remember(celebration, palette) {
        val random = Random(365)
        List(40) {
            Particle(random.nextFloat() * 2f * PI.toFloat(), .22f + random.nextFloat() * .66f,
                5f + random.nextFloat() * 6f, palette[it % palette.size])
        }
    }
    LaunchedEffect(celebration) { progress.animateTo(1f, tween(1050)) }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(if (celebration.milestones.contains(Milestone.COMPLETE)) "Goal achieved!" else "Milestone unlocked!",
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().height(104.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val t = progress.value
                        val spread = 1f - (1f - t) * (1f - t)
                        val alpha = (1f - t * t).coerceIn(0f, 1f)
                        val center = Offset(size.width / 2, size.height / 2)
                        particles.forEach { p ->
                            val x = center.x + cos(p.angle) * size.width * .48f * p.distance * spread
                            val y = center.y + sin(p.angle) * size.height * .48f * p.distance * spread
                            drawLine(p.color.copy(alpha = alpha), Offset(x, y), Offset(x + p.length.dp.toPx(), y + 4.dp.toPx()), strokeWidth = 3.dp.toPx())
                        }
                    }
                    Box(Modifier.size(66.dp).clip(CircleShape).background(colors.primaryContainer), contentAlignment = Alignment.Center) {
                        Symbol(Glyph.TROPHY, colors.primary, Modifier.size(36.dp))
                    }
                }
                Text(celebration.challengeName, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                Text(money(celebration.saved), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = colors.secondary)
                Text("Total saved", fontSize = 12.sp, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                celebration.milestones.forEach { milestone ->
                    Text(milestone.label, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                    Text(milestone.description, fontSize = 12.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(5.dp))
                }
            }
        },
        confirmButton = { Button(colors = brandButtonColors(), onClick = onDismiss) { Text("Keep saving") } })
}

