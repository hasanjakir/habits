// app/src/main/java/com/habitflow/app/ui/screen/HomeScreen.kt
package com.habitflow.app.ui.screen

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.habitflow.app.domain.model.*
import com.habitflow.app.ui.navigation.Screen
import com.habitflow.app.ui.viewmodel.HomeViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

// ─── Color palette matching screenshots ───────────────────────────────────────
val HabitBlue   = Color(0xFFE3F0FF)
val HabitGreen  = Color(0xFFE6F9EE)
val HabitYellow = Color(0xFFFFF8E1)
val HabitPink   = Color(0xFFFFECEC)
val HabitPurple = Color(0xFFF3EEFF)
val HabitTeal   = Color(0xFF4CAEA6)
val CheckGreen  = Color(0xFF2DB87A)

val habitCardColors = listOf(HabitBlue, HabitGreen, HabitYellow, HabitPink, HabitPurple)

@Composable
fun HomeScreen(
    navController: NavController,
    vm: HomeViewModel = hiltViewModel(),
) {
    val today by vm.today.collectAsStateWithLifecycle()
    val dayProgress by vm.dayProgress.collectAsStateWithLifecycle()
    val groupedHabits by vm.groupedTasks.collectAsStateWithLifecycle()
    val remindersEnabled by vm.remindersEnabled.collectAsStateWithLifecycle()

    // Build the 7-day strip centred on today
    val weekDates = remember(today) {
        val wf = WeekFields.ISO
        val monday = today.with(wf.dayOfWeek(), 1)
        (-1..5).map { monday.plusDays(it.toLong()) }
    }

    Scaffold(
        topBar = { HabitTopBar(onReportClick = { navController.navigate(Screen.Report.route) }) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { /* open add-habit dialog */ },
                containerColor = CheckGreen,
                contentColor = Color.White,
                shape = CircleShape,
            ) {
                Icon(Icons.Default.Add, "Add habit", modifier = Modifier.size(28.dp))
            }
        },
        containerColor = Color(0xFFF6F8FA),
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 100.dp),
        ) {
            // ── Week calendar strip ───────────────────────────────────────────
            item {
                WeekCalendarCard(
                    dates = weekDates,
                    today = today,
                    progress = dayProgress?.rate ?: 0f,
                )
            }

            // ── Today's Progress banner ───────────────────────────────────────
            item {
                TodayProgressBanner(
                    done = dayProgress?.done ?: 0,
                    total = dayProgress?.total ?: 0,
                    rate = dayProgress?.rate ?: 0f,
                )
            }

            // ── Daily Reminders toggle ────────────────────────────────────────
            item {
                RemindersToggleRow(
                    enabled = remindersEnabled,
                    onToggle = vm::setReminders,
                )
            }

            // ── Habit category groups ─────────────────────────────────────────
            groupedHabits.forEach { (category, tasks) ->
                item(key = "header_$category") {
                    HabitCategoryHeader(
                        category = category,
                        taskCount = tasks.size,
                        doneCount = tasks.count { it.completed },
                    )
                }
                itemsIndexed(tasks, key = { _, t -> t.id }) { idx, task ->
                    HabitTaskCard(
                        task = task,
                        cardColor = habitCardColors[idx % habitCardColors.size],
                        onToggle = { vm.toggleTask(task.id, !task.completed) },
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Top App Bar
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitTopBar(onReportClick: () -> Unit) {
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = {}) {
                Icon(Icons.Default.ArrowBack, null)
            }
        },
        title = {
            Text(
                "Habit Tracker",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        actions = {
            IconButton(onClick = onReportClick) {
                Icon(Icons.Default.BarChart, "Reports")
            }
            IconButton(onClick = {}) {
                Icon(Icons.Default.CalendarMonth, "Calendar")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color(0xFFF6F8FA),
        ),
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Week calendar strip
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun WeekCalendarCard(
    dates: List<LocalDate>,
    today: LocalDate,
    progress: Float,
) {
    val monthLabel = today.format(DateTimeFormatter.ofPattern("MMMM yyyy"))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    monthLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "${(progress).toInt()} day streak",      // example; replace with real streak
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE06B4C),
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(Modifier.height(12.dp))

            // Day labels row
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                dates.forEach { date ->
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Date numbers row
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                dates.forEach { date ->
                    CalendarDayCell(
                        date = date,
                        isToday = date == today,
                        progress = if (date == today) progress else 0f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isToday: Boolean,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val animProgress by animateFloatAsState(
        targetValue = progress / 100f,
        animationSpec = tween(800, easing = EaseOutCubic),
        label = "dayProgress",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (isToday) {
            // Circular progress ring around today
            Canvas(Modifier.size(44.dp)) {
                val stroke = 3.dp.toPx()
                val inset = stroke / 2
                val trackColor = Color(0xFFDDEEDD)
                val ringColor = Color(0xFF4CAEA6)
                drawArc(
                    color = trackColor,
                    startAngle = -90f, sweepAngle = 360f, useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f, sweepAngle = animProgress * 360f, useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Text(
                    date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4CAEA6),
                )
            }
        } else {
            Box(
                Modifier.size(36.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.DarkGray,
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Today's Progress banner
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun TodayProgressBanner(done: Int, total: Int, rate: Float) {
    val animRate by animateFloatAsState(
        targetValue = rate / 100f,
        animationSpec = tween(1000, easing = EaseOutCubic),
        label = "progressAnim",
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = HabitTeal),
    ) {
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Circular progress
            Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 6.dp.toPx()
                    val inset = stroke / 2
                    drawArc(
                        color = Color.White.copy(alpha = 0.3f),
                        startAngle = -90f, sweepAngle = 360f, useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = Color.White,
                        startAngle = -90f, sweepAngle = animRate * 360f, useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                Text(
                    "${rate.toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }

            Column {
                Text(
                    "Today's Progress",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(Modifier.height(4.dp))
                val left = total - done
                Text(
                    "$done Done · $left Left",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Daily Reminders toggle row
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun RemindersToggleRow(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Daily Reminders",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Get notified to complete your habits",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = CheckGreen,
            ),
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Habit category collapsible header
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HabitCategoryHeader(
    category: String,
    taskCount: Int,
    doneCount: Int,
) {
    var expanded by remember { mutableStateOf(true) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("🌙", fontSize = 20.sp)   // TODO: per-category emoji
        Text(
            category,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Icon(
            if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = null,
            tint = Color.Gray,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Individual habit task card (color-coded, streak, tags)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun HabitTaskCard(
    task: Task,
    cardColor: Color,
    onToggle: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(0.dp),
        onClick = onToggle,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Icon circle
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.7f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("🌅", fontSize = 18.sp)  // TODO: per-task emoji
                }
            }

            // Name + tags
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    task.taskName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (task.completed) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Streak badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text("🔥", fontSize = 12.sp)
                            Text(
                                "1",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE06B4C),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        // Tag chip
                        HabitTagChip(label = "Adhkar")
                    }
                }
            }

            // Checkbox
            AnimatedContent(
                targetState = task.completed,
                transitionSpec = { scaleIn() togetherWith scaleOut() },
                label = "checkAnim",
            ) { done ->
                if (done) {
                    Surface(
                        modifier = Modifier.size(28.dp),
                        shape = CircleShape,
                        color = CheckGreen,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Check,
                                null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.size(28.dp),
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(2.dp, Color.LightGray),
                    ) {}
                }
            }
        }
    }
}

@Composable
private fun HabitTagChip(label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = CheckGreen.copy(alpha = 0.15f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                Icons.Default.Check,
                null,
                tint = CheckGreen,
                modifier = Modifier.size(10.dp),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = CheckGreen,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
