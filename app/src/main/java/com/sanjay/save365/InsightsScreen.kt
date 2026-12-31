package com.sanjay.save365

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
private fun rememberAnalytics(challenge: Challenge, today: LocalDate): SavingsAnalytics {
    val zone = ZoneId.systemDefault()
    return remember(challenge.deposits, challenge.goalAmount, challenge.multiplier, today, zone) {
        SavingsAnalytics.from(challenge, today, zone)
    }
}

@Composable
internal fun HomeInsightsShortcut(challenge: Challenge, today: LocalDate, enabled: Boolean, onOpen: () -> Unit) {
    val stats = rememberAnalytics(challenge, today)
    val streak = stats.streak(challenge.mode,today)
    val unit = if(challenge.mode==ChallengeMode.WEEKLY) "week" else "day"
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onOpen, enabled = enabled, shape = RoundedCornerShape(18.dp),
        color = colors.surface, border = BorderStroke(1.dp, colors.outlineVariant)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(colors.primaryContainer),
                contentAlignment = Alignment.Center) {
                Symbol(Glyph.INSIGHTS, colors.primary, Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Savings insights", fontWeight = FontWeight.SemiBold)
                Text("${streak.current}-$unit streak · Calendar & analytics", fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
            Symbol(Glyph.CHEVRON, colors.onSurfaceVariant, Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun InsightsScreen(challenge: Challenge?, today: LocalDate, onChooseChallenge: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    if (challenge == null) {
        Column(modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Savings insights", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Create a challenge to see your savings calendar and analytics.", color = colors.onSurfaceVariant)
            Button(colors = brandButtonColors(), onClick = onChooseChallenge) { Text("View challenges") }
        }
        return
    }
    val analytics = rememberAnalytics(challenge, today)
    val now = YearMonth.from(today)
    val earliest = analytics.daily.keys.minOrNull()?.let { YearMonth.from(it) }
    val firstMonth = minOf(now.minusMonths(5), earliest ?: now)
    var requestedMonth by remember(challenge.id) { mutableStateOf(now) }
    val month = requestedMonth.coerceIn(firstMonth, now)
    var requestedDay by remember(challenge.id, month) {
        mutableStateOf(if (month == now) today else month.atDay(1))
    }
    val selectedDay = requestedDay
    val monthly = remember(analytics, month) { analytics.month(month) }
    val trend = remember(analytics, month) { analytics.recentMonths(month) }
    val streak = analytics.streak(challenge.mode,today)
    val weekly = challenge.mode == ChallengeMode.WEEKLY
    val unit = if(weekly) "weeks" else "days"
    LazyColumn(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 18.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Savings insights", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(challenge.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontSize = 13.sp, color = colors.onSurfaceVariant)
                }
                TextButton(onClick = onChooseChallenge) { Text("Change") }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = colors.primaryContainer) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text("Savings streak", color = colors.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("${streak.current} $unit", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
                            Text("Current streak", color = colors.onPrimaryContainer, fontSize = 12.sp)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("${streak.best} $unit", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
                            Text("Longest streak", color = colors.onPrimaryContainer, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(when {
                        streak.savedThisPeriod -> if(weekly) "This week’s deposit is recorded." else "Today’s deposit is recorded."
                        streak.current > 0 -> if(weekly) "Save this week to keep your streak going." else "Save today to keep your streak going."
                        else -> "Record a deposit to start a new streak."
                    }, color = colors.onPrimaryContainer, fontSize = 13.sp)
                }
            }
        }
        item {
            SavingsCalendar(month, today, selectedDay, analytics.daily,
                canGoBack = month > firstMonth, canGoForward = month < now,
                previous = { requestedMonth = month.minusMonths(1) },
                next = { requestedMonth = month.plusMonths(1) },
                selectDay = { requestedDay = it })
        }
        item { MilestoneCollection(challenge) }
        item { MonthlySummary(monthly) }
        item { MonthlyTrend(trend) }
    }
}

@Composable
private fun SavingsCalendar(
    month: YearMonth, today: LocalDate, selected: LocalDate, daily: Map<LocalDate, DailySavings>,
    canGoBack: Boolean, canGoForward: Boolean, previous: () -> Unit, next: () -> Unit,
    selectDay: (LocalDate) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val monthLabel = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    val dateLabel = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())
    val cells = remember(month) { calendarDays(month).chunked(7) }
    val daySummary = daily[selected] ?: DailySavings()
    Surface(shape = RoundedCornerShape(22.dp), color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text("Savings calendar", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = previous, enabled = canGoBack,
                    modifier = Modifier.semantics { contentDescription = "Previous month" }) {
                    Symbol(Glyph.BACK, if (canGoBack) colors.primary else colors.outline, Modifier.size(20.dp))
                }
                Text(monthLabel, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                IconButton(onClick = next, enabled = canGoForward,
                    modifier = Modifier.semantics { contentDescription = "Next month" }) {
                    Symbol(Glyph.CHEVRON, if (canGoForward) colors.primary else colors.outline, Modifier.size(20.dp))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { day ->
                    Box(Modifier.weight(1f).height(23.dp), contentAlignment = Alignment.Center) {
                        Text(day, color = colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            cells.forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    week.forEach { day ->
                        if (day == null) Spacer(Modifier.weight(1f).height(43.dp))
                        else {
                            val value = daily[day]
                            val future = day > today
                            val picked = day == selected
                            val isToday = day == today
                            val shape = RoundedCornerShape(9.dp)
                            val bg = if (value != null) colors.secondaryContainer else colors.background
                            val ink = if (value != null) colors.onSecondaryContainer else colors.onSurface
                            Box(Modifier.weight(1f).height(43.dp).padding(vertical = 2.dp).clip(shape)
                                .background(bg)
                                .then(if (picked || isToday) Modifier.border(if (picked) 2.dp else 1.dp,
                                    if (picked) colors.primary else colors.outline, shape) else Modifier)
                                .clickable(enabled = !future, role = Role.Button) { selectDay(day) }
                                .semantics {
                                    contentDescription = day.format(dateLabel) +
                                        if (value != null) ", ${money(value.total)} saved, ${value.deposits} deposits"
                                        else if (future) ", future date" else ", no deposits"
                                }, contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(day.dayOfMonth.toString(), fontSize = 13.sp,
                                        fontWeight = if (picked || value != null) FontWeight.Bold else FontWeight.Normal,
                                        color = if (future) colors.onSurfaceVariant.copy(alpha = .5f) else ink)
                                    if (value != null) Box(Modifier.padding(top = 3.dp).size(4.dp).clip(CircleShape).background(colors.secondary))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(colors.secondaryContainer))
                Spacer(Modifier.width(6.dp))
                Text("Deposit recorded", fontSize = 11.sp, color = colors.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(12.dp).border(2.dp, colors.primary, RoundedCornerShape(3.dp)))
                Spacer(Modifier.width(6.dp))
                Text("Selected", fontSize = 11.sp, color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = colors.outlineVariant)
            Spacer(Modifier.height(12.dp))
            Text(selected.format(dateLabel), fontSize = 13.sp, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(money(daySummary.total), fontWeight = FontWeight.Bold, fontSize = 21.sp, modifier = Modifier.weight(1f))
                Text(if (daySummary.deposits == 1) "1 deposit" else "${daySummary.deposits} deposits", fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MonthlySummary(monthly: MonthlySavings) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(22.dp), color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(17.dp)) {
            Text("Monthly analytics", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(monthly.month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                color = colors.onSurfaceVariant, fontSize = 12.sp)
            Spacer(Modifier.height(13.dp))
            Text("Total saved", color = colors.onSurfaceVariant, fontSize = 13.sp)
            Text(money(monthly.total), color = colors.secondary, fontWeight = FontWeight.Bold, fontSize = 30.sp)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InsightMetric("Saving days", "${monthly.savingDays} / ${monthly.month.lengthOfMonth()}", Modifier.weight(1f))
                InsightMetric("Deposits", monthly.deposits.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InsightMetric("Avg / saving day", money(monthly.averagePerSavingDay), Modifier.weight(1f))
                InsightMetric("Highest day", if (monthly.bestDay == null) "—" else money(monthly.bestDayTotal),
                    Modifier.weight(1f), monthly.bestDay?.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())))
            }
        }
    }
}

@Composable
private fun InsightMetric(label: String, value: String, modifier: Modifier = Modifier, detail: String? = null) {
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        Text(label, fontSize = 12.sp, color = colors.onSurfaceVariant)
        Text(value, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
        if (detail != null) Text(detail, fontSize = 11.sp, color = colors.onSurfaceVariant)
    }
}

@Composable
internal fun MonthlyTrend(months: List<MonthlySavings>) {
    val colors = MaterialTheme.colorScheme
    val maximum = months.maxOfOrNull { it.total }?.coerceAtLeast(1L) ?: 1L
    Surface(shape = RoundedCornerShape(22.dp), color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Text("Six-month trend", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            months.forEach { month ->
                val label = month.month.format(DateTimeFormatter.ofPattern("MMM yy", Locale.getDefault()))
                val fraction = (month.total.toDouble() / maximum).toFloat().coerceIn(0f, 1f)
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, fontSize = 12.sp, color = colors.onSurfaceVariant)
                        Text(money(month.total), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(5.dp))
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(5.dp)).background(colors.outlineVariant)) {
                        if (fraction > 0f) Box(Modifier.fillMaxWidth(fraction).fillMaxHeight()
                            .background(colors.primary, RoundedCornerShape(5.dp)))
                    }
                }
            }
        }
    }
}


