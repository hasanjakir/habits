// app/src/main/java/com/habitflow/app/ui/screen/ReportScreen.kt
package com.habitflow.app.ui.screen

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.habitflow.app.domain.model.*
import com.habitflow.app.ui.viewmodel.ReportViewModel
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

// ─── Enums ────────────────────────────────────────────────────────────────────
enum class ReportTab { WEEK, MONTH, YEAR }

// Completion status for coloring cells
enum class CellState { DONE, PARTIAL, MISSED, FUTURE, EMPTY }

val CellDone    = Color(0xFF2DB87A)
val CellPartial = Color(0xFFF5C842)
val CellMissed  = Color(0xFFE05C5C)
val CellFuture  = Color(0xFFE8E8E8)
val CellEmpty   = Color(0xFFF0F0F0)

// ─────────────────────────────────────────────────────────────────────────────
// ReportScreen root
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    navController: NavController,
    vm: ReportViewModel = hiltViewModel(),
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableStateOf(ReportTab.WEEK) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, null)
                    }
                },
                title = {
                    Text("Habit Report", fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
            )
        },
        containerColor = Color(0xFFF6F8FA),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // ── Tab bar ───────────────────────────────────────────────────────
            ReportTabRow(selectedTab = selectedTab, onTabSelected = { selectedTab = it })

            // ── Period navigator ──────────────────────────────────────────────
            PeriodNavigator(
                tab = selectedTab,
                label = state.periodLabel,
                onPrev = vm::navigatePrev,
                onNext = vm::navigateNext,
            )

            // ── Content ───────────────────────────────────────────────────────
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "tabContent",
            ) { tab ->
                when (tab) {
                    ReportTab.WEEK  -> WeekReportContent(state)
                    ReportTab.MONTH -> MonthReportContent(state)
                    ReportTab.YEAR  -> YearReportContent(state)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Tab row — styled like the screenshots (green underline on selected)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ReportTabRow(selectedTab: ReportTab, onTabSelected: (ReportTab) -> Unit) {
    Surface(color = Color.White) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            ReportTab.values().forEach { tab ->
                val isSelected = tab == selectedTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onTabSelected(tab) }
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        tab.name.replaceFirstChar { it.titlecase() },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) Color(0xFF2DB87A) else Color.Gray,
                    )
                    Spacer(Modifier.height(8.dp))
                    AnimatedVisibility(visible = isSelected) {
                        Box(
                            Modifier
                                .fillMaxWidth(0.5f)
                                .height(2.5.dp)
                                .background(Color(0xFF2DB87A), RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
        }
        Divider(color = Color(0xFFEEEEEE))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Period navigator row  ← Apr 27 – May 3, 2026 →
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PeriodNavigator(
    tab: ReportTab,
    label: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Surface(color = Color.White) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onPrev) {
                Icon(Icons.Default.ChevronLeft, "Previous", tint = Color.DarkGray)
            }
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.DarkGray,
            )
            IconButton(onClick = onNext) {
                Icon(Icons.Default.ChevronRight, "Next", tint = Color.DarkGray)
            }
        }
        Divider(color = Color(0xFFEEEEEE))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Top habit summary strip  (Masjid 0/3 · Adhkar 3/3 · Ayatul Kursi 0/3)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HabitSummaryStrip(summaries: List<HabitSummary>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            summaries.forEach { s ->
                HabitSummaryCell(s)
            }
        }
    }
}

@Composable
private fun HabitSummaryCell(summary: HabitSummary) {
    val color = when {
        summary.done == summary.total && summary.total > 0 -> Color(0xFF2DB87A)
        summary.done == 0 -> Color(0xFFE06B4C)
        else -> Color(0xFFF5C842)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Emoji icon in circle
        Surface(
            modifier = Modifier.size(52.dp),
            shape = CircleShape,
            color = color.copy(alpha = 0.12f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(summary.emoji, fontSize = 22.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            summary.name,
            style = MaterialTheme.typography.labelSmall,
            color = Color.DarkGray,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            "${summary.done}/${summary.total}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// WEEK view content
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun WeekReportContent(state: ReportUiState) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item { HabitSummaryStrip(state.habitSummaries) }
        item { WeekGridTable(state.weekGridRows, state.weekDates) }
        item { WeekStatCards(state) }
    }
}

// ─── Week grid: Habit | M | T | W | T | F | S | S ────────────────────────────
@Composable
private fun WeekGridTable(rows: List<WeekGridRow>, weekDates: List<LocalDate>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Habit",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.Gray,
                    modifier = Modifier.weight(2.5f),
                )
                val dayLabels = listOf("M","T","W","T","F","S","S")
                dayLabels.forEach { d ->
                    Text(
                        d,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Gray,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Divider(Modifier.padding(vertical = 8.dp), color = Color(0xFFEEEEEE))

            rows.forEach { row ->
                WeekGridRow(row = row, weekDates = weekDates)
                Divider(Modifier.padding(vertical = 6.dp), color = Color(0xFFF5F5F5))
            }
        }
    }
}

@Composable
private fun WeekGridRow(row: WeekGridRow, weekDates: List<LocalDate>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(2.5f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(row.emoji, fontSize = 16.sp)
            Text(
                row.habitName,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        row.cells.forEach { cell ->
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                if (cell != CellState.EMPTY) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when (cell) {
                                    CellState.DONE    -> CellDone
                                    CellState.PARTIAL -> CellPartial
                                    CellState.MISSED  -> CellMissed
                                    else              -> CellFuture
                                }
                            ),
                    )
                }
            }
        }
    }
}

// ─── Week stat summary cards ──────────────────────────────────────────────────
@Composable
private fun WeekStatCards(state: ReportUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportStatCard(
                modifier = Modifier.weight(1f),
                value = "${state.weekCompletionRate.toInt()}%",
                label = "Met",
                valueColor = Color(0xFFE05C5C),
                bgColor = Color(0xFFFFF0F0),
            )
            ReportStatCard(
                modifier = Modifier.weight(1f),
                value = state.bestDayTaskCount.toString(),
                label = "Best Day",
                valueColor = Color(0xFF4A90D9),
                bgColor = Color(0xFFEEF4FF),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportStatCard(
                modifier = Modifier.weight(1f),
                value = state.totalDoneThisPeriod.toString(),
                label = "Total Done",
                valueColor = Color(0xFF2DB87A),
                bgColor = Color(0xFFEEFAF3),
            )
            ReportStatCard(
                modifier = Modifier.weight(1f),
                value = state.bestStreak.toString(),
                label = "Best Streak",
                valueColor = Color(0xFFF5C842),
                bgColor = Color(0xFFFFF9E6),
            )
        }
    }
}

@Composable
private fun ReportStatCard(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
    valueColor: Color,
    bgColor: Color,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// MONTH view content — 2-column grid of per-habit mini calendars
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun MonthReportContent(state: ReportUiState) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 80.dp),
    ) {
        item { HabitSummaryStrip(state.habitSummaries) }

        item {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 4000.dp),   // constrained inside LazyColumn
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.habitMonthCards) { card ->
                    HabitMonthCard(card = card, year = state.year, month = state.month)
                }
            }
        }
    }
}

@Composable
private fun HabitMonthCard(card: HabitMonthCard, year: Int, month: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            // Title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(card.emoji, fontSize = 16.sp)
                Text(
                    card.habitName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(8.dp))

            // Mini month calendar
            MiniMonthCalendar(
                year = year,
                month = month,
                completedDates = card.completedDates,
                habitColor = card.habitColor,
            )

            Spacer(Modifier.height(8.dp))

            // Footer stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(Icons.Default.CheckCircle, null,
                        tint = Color(0xFF4A90D9), modifier = Modifier.size(12.dp))
                    Text(
                        "${card.completionRate.toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF4A90D9),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(Icons.Default.Bolt, null,
                        tint = Color(0xFFE05C5C), modifier = Modifier.size(12.dp))
                    Text(
                        "${card.currentStreak}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE05C5C),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

// ─── Mini month calendar grid ─────────────────────────────────────────────────
@Composable
private fun MiniMonthCalendar(
    year: Int,
    month: Int,
    completedDates: Set<Int>,  // day-of-month numbers
    habitColor: Color,
) {
    val firstDay = LocalDate.of(year, month, 1)
    val daysInMonth = firstDay.lengthOfMonth()
    // offset: how many blank cells before day 1 (Monday=0)
    val startOffset = (firstDay.dayOfWeek.value - 1) % 7

    // Day-of-week header
    val dayHeaders = listOf("M","T","W","T","F","S","S")
    Row(Modifier.fillMaxWidth()) {
        dayHeaders.forEach { d ->
            Text(
                d,
                style = MaterialTheme.typography.labelSmall,
                color = Color.LightGray,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 9.sp,
            )
        }
    }

    // Calendar cells
    val totalCells = startOffset + daysInMonth
    val rows = (totalCells + 6) / 7

    Column {
        (0 until rows).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                (0 until 7).forEach { col ->
                    val cellIndex = row * 7 + col
                    val dayNum = cellIndex - startOffset + 1
                    val isValid = dayNum in 1..daysInMonth
                    val isToday = isValid && dayNum == LocalDate.now().let {
                        if (it.year == year && it.monthValue == month) it.dayOfMonth else -1
                    }
                    val isDone = isValid && dayNum in completedDates

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(1.5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isValid) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize(0.85f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when {
                                            isDone  -> habitColor
                                            isToday -> habitColor.copy(alpha = 0.25f)
                                            else    -> Color.Transparent
                                        }
                                    )
                                    .then(
                                        if (isToday && !isDone)
                                            Modifier.border(1.5.dp, habitColor, RoundedCornerShape(4.dp))
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    dayNum.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = if (isDone) Color.White else Color.DarkGray,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// YEAR view content — GitHub-style heatmap per habit
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun YearReportContent(state: ReportUiState) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 80.dp),
    ) {
        item { HabitSummaryStrip(state.habitSummaries) }

        items(state.habitYearCards) { card ->
            HabitYearCard(card = card, year = state.year)
        }
    }
}

@Composable
private fun HabitYearCard(card: HabitYearCard, year: Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(card.emoji, fontSize = 18.sp)
                    Text(
                        card.habitName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                // Stats
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4A90D9),
                            modifier = Modifier.size(14.dp))
                        Text("${card.completionRate.toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF4A90D9), fontWeight = FontWeight.SemiBold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Default.Bolt, null, tint = Color(0xFFE05C5C),
                            modifier = Modifier.size(14.dp))
                        Text("${card.currentStreak}d",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFE05C5C), fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Year heatmap
            YearHeatmap(
                year = year,
                completedDates = card.completedDates,
                habitColor = card.habitColor,
            )
        }
    }
}

// ─── GitHub-style year heatmap ────────────────────────────────────────────────
@Composable
private fun YearHeatmap(
    year: Int,
    completedDates: Set<LocalDate>,
    habitColor: Color,
) {
    // Build week columns from Jan 1
    val jan1 = LocalDate.of(year, 1, 1)
    val dec31 = LocalDate.of(year, 12, 31)

    // Month label positions
    val months = (1..12).map { Month.of(it) }
    val monthsToShow = months.take(8)   // show up to August like screenshots

    Column {
        // Month labels row
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            monthsToShow.forEach { m ->
                Text(
                    m.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray,
                    fontSize = 9.sp,
                    modifier = Modifier.width(CELL_SIZE.dp * 4.33f + 2.dp),
                    textAlign = TextAlign.Start,
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        // Build all weeks
        val endDate = LocalDate.of(year, monthsToShow.last(), monthsToShow.last().maxLength())
        val allDates = generateSequence(jan1) { it.plusDays(1) }
            .takeWhile { !it.isAfter(endDate) }
            .toList()

        // Pad to Monday start
        val firstMonday = jan1.with(WeekFields.ISO.dayOfWeek(), 1)
        val paddedStart = if (firstMonday.isBefore(jan1)) firstMonday else jan1
        val padded = generateSequence(paddedStart) { it.plusDays(1) }
            .takeWhile { !it.isAfter(endDate) }
            .toList()

        val weeks = padded.chunked(7)

        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            weeks.forEach { week ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    (0..4).forEach { rowIdx ->   // 5 rows (Mon–Fri visible, Sat/Sun smaller)
                        val date = week.getOrNull(rowIdx)
                        val inRange = date != null && !date.isBefore(jan1) && !date.isAfter(endDate)
                        val isDone = inRange && date in completedDates

                        Box(
                            modifier = Modifier
                                .size(CELL_SIZE.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    when {
                                        !inRange -> Color.Transparent
                                        isDone   -> habitColor
                                        else     -> habitColor.copy(alpha = 0.12f)
                                    }
                                ),
                        )
                    }
                }
                Spacer(Modifier.width(2.dp))
            }
        }
    }
}

private const val CELL_SIZE = 11

// ─────────────────────────────────────────────────────────────────────────────
// Data models used by the Report screen
// ─────────────────────────────────────────────────────────────────────────────
data class HabitSummary(
    val name: String,
    val emoji: String,
    val done: Int,
    val total: Int,
)

data class WeekGridRow(
    val habitName: String,
    val emoji: String,
    val cells: List<CellState>,   // 7 cells, Mon–Sun
)

data class HabitMonthCard(
    val habitName: String,
    val emoji: String,
    val completedDates: Set<Int>,   // day-of-month numbers
    val completionRate: Float,
    val currentStreak: Int,
    val habitColor: Color,
)

data class HabitYearCard(
    val habitName: String,
    val emoji: String,
    val completedDates: Set<LocalDate>,
    val completionRate: Float,
    val currentStreak: Int,
    val habitColor: Color,
)

data class ReportUiState(
    val periodLabel: String = "",
    val year: Int = LocalDate.now().year,
    val month: Int = LocalDate.now().monthValue,
    val weekDates: List<LocalDate> = emptyList(),
    val habitSummaries: List<HabitSummary> = emptyList(),
    val weekGridRows: List<WeekGridRow> = emptyList(),
    val weekCompletionRate: Float = 0f,
    val bestDayTaskCount: Int = 0,
    val totalDoneThisPeriod: Int = 0,
    val bestStreak: Int = 0,
    val habitMonthCards: List<HabitMonthCard> = emptyList(),
    val habitYearCards: List<HabitYearCard> = emptyList(),
    val isLoading: Boolean = false,
)
