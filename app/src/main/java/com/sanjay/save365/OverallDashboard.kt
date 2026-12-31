package com.sanjay.save365

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Composable
internal fun InsightsScopeControl(overall: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(16.dp), color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)) {
        Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(true to "Overall", false to "This challenge").forEach { (value, label) ->
                Surface(onClick = { onChange(value) }, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = if (overall == value) colors.primaryContainer else colors.surface) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text(label, fontSize = 13.sp, fontWeight = if (overall == value) FontWeight.Bold else FontWeight.Medium,
                            color = if (overall == value) colors.onPrimaryContainer else colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeOverallShortcut(challengeCount: Int, enabled: Boolean, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onOpen, enabled = enabled, shape = RoundedCornerShape(18.dp),
        color = colors.surface, border = BorderStroke(1.dp, colors.outlineVariant)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Symbol(Glyph.STACK, colors.primary, Modifier.size(30.dp))
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text("Overall dashboard", fontWeight = FontWeight.SemiBold)
                Text("$challengeCount ${if(challengeCount == 1) "challenge" else "challenges"} · Combined progress",
                    fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
            Symbol(Glyph.CHEVRON, colors.onSurfaceVariant, Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun OverallDashboard(challenges: List<Challenge>, today: LocalDate, onChooseChallenge: (String) -> Unit,
    onCreateChallenge: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    if (challenges.isEmpty()) {
        Column(modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Overall dashboard", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Your combined savings will appear here once you create a challenge.", color = colors.onSurfaceVariant)
            Button(colors = brandButtonColors(), onClick = onCreateChallenge) { Text("Create challenge") }
        }
        return
    }
    val zone = ZoneId.systemDefault()
    var stats by remember(challenges, today, zone) { mutableStateOf<OverallSavings?>(null) }
    LaunchedEffect(challenges, today, zone) {
        stats = withContext(Dispatchers.Default) { OverallSavings.from(challenges, today, zone) }
    }
    val overall = stats
    if (overall == null) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val trend = remember(overall, today) { overall.analytics.recentMonths(YearMonth.from(today)) }
    LazyColumn(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 18.dp)) {
        item {
            Text("Overall dashboard", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("${overall.open.size} open · ${overall.closed.size} closed",
                color = colors.onSurfaceVariant, fontSize = 13.sp)
        }
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = BrandCharcoal) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text("Active challenge savings", color = BrandMutedOnDark, fontSize = 13.sp)
                    Text(money(overall.saved), color = BrandLime, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Text("Goal ${money(overall.target)}", color = BrandMutedOnDark, fontSize = 13.sp)
                    Spacer(Modifier.height(15.dp))
                    LinearProgressIndicator(progress = { overall.progress }, modifier = Modifier.fillMaxWidth().height(9.dp),
                        color = BrandLime, trackColor = BrandCardTrack)
                    Spacer(Modifier.height(9.dp))
                    Text("${(overall.progress * 100).toInt()}% of active goals", color = BrandMutedOnDark, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DashboardMetric("Remaining to save", money(overall.remaining), Modifier.weight(1f), BrandOnDark)
                        DashboardMetric("Completed", "${overall.completed} / ${overall.open.size}", Modifier.weight(1f), BrandOnDark)
                    }
                }
            }
        }
        if(overall.closed.isNotEmpty()) item {
            Surface(shape = RoundedCornerShape(22.dp), color = colors.surface, border = BorderStroke(1.dp, colors.outlineVariant)) {
                Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Closed challenges", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    DashboardMetric("Previously saved", money(overall.archivedSaved))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DashboardMetric("Used / withdrawn", money(overall.archivedWithdrawn), Modifier.weight(1f))
                        DashboardMetric("Retained at closure", money(overall.archivedRetained), Modifier.weight(1f))
                    }
                    Text("Archived amounts are historical records, not live balances.", color = colors.onSurfaceVariant, fontSize = 12.sp)
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = colors.surface, border = BorderStroke(1.dp, colors.outlineVariant)) {
                Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Saving activity", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    if(overall.closed.isNotEmpty()) Text("Includes past deposits from closed challenges.",color=colors.onSurfaceVariant,fontSize=12.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DashboardMetric("This month", money(overall.month.total), Modifier.weight(1f))
                        DashboardMetric("Total deposits", overall.deposits.toString(), Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DashboardMetric("Combined streak", "${overall.analytics.currentStreak} days", Modifier.weight(1f))
                        DashboardMetric("Longest streak", "${overall.analytics.bestStreak} days", Modifier.weight(1f))
                    }
                }
            }
        }
        item { MonthlyTrend(trend) }
        item { Text("Challenge breakdown", fontSize = 19.sp, fontWeight = FontWeight.Bold) }
        items(overall.open + overall.closed, key = { it.id }) { c ->
            Surface(onClick = { onChooseChallenge(c.id) }, shape = RoundedCornerShape(20.dp),
                color = colors.surface, border = BorderStroke(1.dp, colors.outlineVariant)) {
                Column(Modifier.fillMaxWidth().padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(c.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (c.isClosed) Text("Closed",color=colors.onSurfaceVariant,fontSize=12.sp)
                        else if (c.completed) Text("Complete", color = colors.secondary, fontSize = 12.sp)
                        else Text("${(c.progress * 100).toInt()}%", fontSize = 12.sp, color = colors.onSurfaceVariant)
                        Spacer(Modifier.width(7.dp))
                        Symbol(Glyph.CHEVRON, colors.onSurfaceVariant, Modifier.size(18.dp))
                    }
                    Text("${c.mode.label} challenge",fontSize=12.sp,color=colors.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text(if(c.isClosed) "${money(c.saved)} saved before closing" else "${money(c.saved)} / ${money(c.target)}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    if(c.isClosed) Text("${money(c.withdrawn)} used / withdrawn",color=colors.onSurfaceVariant,fontSize=12.sp)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { c.progress }, modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = if (c.completed) colors.secondary else colors.primary, trackColor = colors.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun DashboardMetric(label: String, value: String, modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface) {
    Column(modifier) {
        Text(label, color = color, fontSize = 12.sp)
        Text(value, color = color, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
    }
}

