package dev.moneta

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DateLabel = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
private val MonthLabel = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private fun money(value: Int) = String.format(Locale.ENGLISH, "₹%,d", value)

@Composable
fun Screens(
    plan: Plan,
    today: LocalDate,
    busy: Boolean,
    onToggle: (Int) -> Unit,
    onSettings: (Boolean) -> Unit,
    settings: Boolean,
    onNewYear: () -> Unit
) {
    BackHandler(settings) { onSettings(false) }
    val current = plan.index(today)
    val last = plan.date(Plan.DAYS - 1)
    var month by rememberSaveable(plan.start, YearMonth.from(today)) {
        mutableStateOf(YearMonth.from(today.coerceIn(plan.start, last)))
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 1080.dp).fillMaxSize().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Header(settings, onSettings)
                if (settings) {
                    Settings()
                } else {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val wide = maxWidth >= 700.dp && LocalDensity.current.fontScale <= 1.5f
                        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                            if (wide) {
                                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                                    Summary(plan, current, busy, onToggle, onNewYear)
                                }
                            }
                            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
                                if (!wide) item { Summary(plan, current, busy, onToggle, onNewYear) }
                                item { MonthHeader(plan, month) { month = it } }
                                ledger(plan, month, current, busy, onToggle)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(settings: Boolean, onSettings: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 76.dp), verticalAlignment = Alignment.CenterVertically) {
        if (settings) {
            IconButton(onClick = { onSettings(false) }) {
                Icon(painterResource(R.drawable.ic_next), "Back", Modifier.rotate(180f))
            }
        } else {
            Image(painterResource(R.drawable.moneta), null,
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)))
            Spacer(Modifier.width(12.dp))
        }
        Text(if (settings) "Settings" else "Moneta",
            Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        if (!settings) {
            IconButton(onClick = { onSettings(true) }) {
                Icon(painterResource(R.drawable.ic_settings), "Settings")
            }
        }
    }
}

@Composable
private fun Summary(
    plan: Plan, current: Int, busy: Boolean, onToggle: (Int) -> Unit, onNewYear: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(24.dp)) {
            if (current in 0 until Plan.DAYS) {
                val recorded = current in plan.saved
                Text("${plan.date(current).format(DateLabel)}   ·   Day ${current + 1} of ${Plan.DAYS}",
                    style = type.bodyMedium)
                Spacer(Modifier.height(20.dp))
                Text(if (recorded) "Saved today" else "Today’s amount", style = type.titleMedium)
                Text(money(plan.amount(current)), style = type.displayLarge,
                    fontSize = if (LocalDensity.current.fontScale > 1.3f) 44.sp else 68.sp)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { onToggle(current) }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (recorded) colors.onPrimaryContainer else colors.secondaryContainer,
                        contentColor = colors.onSecondaryContainer
                    )
                ) {
                    Text(if (recorded) "Undo today’s entry" else "Mark as saved", style = type.titleMedium)
                }
            } else if (current >= Plan.DAYS) {
                Text("Your ${plan.start.year} challenge has ended", style = type.titleLarge)
                if (plan.date(current).year > plan.start.year) {
                Spacer(Modifier.height(16.dp))
                if (plan.date(current).year > plan.start.year) {
                    Button(onClick = onNewYear, enabled = !busy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.secondaryContainer, contentColor = colors.onSecondaryContainer
                        )) { Text("Start this year’s challenge") }
                } else {
                    Text("The next challenge starts on 1 January.")
                }
                }
            } else {
                Text("Your challenge starts on ${plan.start.format(DateLabel)}", style = type.titleLarge)
            }
        }
    }
    Spacer(Modifier.height(24.dp))
    Text(if (plan.saved.size == Plan.DAYS) "Challenge complete" else "Yearly progress",
        style = type.titleMedium, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(4.dp))
    Text("${money(plan.total)} of ${money(Plan.GOAL)}", style = type.titleLarge)
    Spacer(Modifier.height(12.dp))
    LinearProgressIndicator(
        progress = { plan.total.toFloat() / Plan.GOAL },
        modifier = Modifier.fillMaxWidth().height(8.dp),
        color = colors.primary, trackColor = colors.surfaceContainerHighest, drawStopIndicator = {}
    )
    Spacer(Modifier.height(8.dp))
    val status = when (plan.saved.size) {
        0 -> "Mark each day after you set the money aside."
        1 -> "1 day saved"
        else -> "${plan.saved.size} days saved"
    }
    Text(status, style = type.bodyMedium, color = colors.onSurfaceVariant)
    Spacer(Modifier.height(20.dp))
    HorizontalDivider()
}

@Composable
private fun MonthHeader(plan: Plan, month: YearMonth, select: (YearMonth) -> Unit) {
    val days = monthDays(plan, month)
    val saved = days.filter { it in plan.saved }.sumOf(plan::amount)
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(month.format(MonthLabel), Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleLarge)
        IconButton(onClick = { select(month.minusMonths(1)) }, enabled = days.first > 0) {
            Icon(painterResource(R.drawable.ic_next), "Previous month", Modifier.rotate(180f))
        }
        IconButton(onClick = { select(month.plusMonths(1)) }, enabled = days.last < Plan.DAYS - 1) {
            Icon(painterResource(R.drawable.ic_next), "Next month")
        }
    }
    Text("${money(saved)} saved of ${money(days.sumOf(plan::amount))}",
        Modifier.padding(bottom = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium)
}

private fun monthDays(plan: Plan, month: YearMonth): IntRange =
    plan.index(month.atDay(1)).coerceAtLeast(0)..plan.index(month.atEndOfMonth()).coerceAtMost(Plan.DAYS - 1)

private fun LazyListScope.ledger(
    plan: Plan, month: YearMonth, current: Int, busy: Boolean, onToggle: (Int) -> Unit
) {
    val days = monthDays(plan, month)
    items(days.count()) { offset ->
        val day = days.first + offset
        val checked = day in plan.saved
        val available = day <= current
        val colors = MaterialTheme.colorScheme
        HorizontalDivider()
        val modifier = if (available) Modifier.toggleable(
            value = checked, enabled = !busy, role = Role.Checkbox, onValueChange = { onToggle(day) }
        ) else Modifier.semantics(mergeDescendants = true) {}
        Row(modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            val date = plan.date(day).format(DateLabel)
            Text(if (day == current) "Today · $date" else date,
                Modifier.weight(1f).padding(end = 8.dp),
                color = if (available) colors.onSurface else colors.onSurfaceVariant,
                fontWeight = if (day == current) FontWeight.Bold else FontWeight.Normal)
            Text(money(plan.amount(day)), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(16.dp))
            if (available) {
                Checkbox(checked, onCheckedChange = null)
            } else {
                Spacer(Modifier.width(24.dp))
            }
        }
    }
}

@Composable
private fun Settings() {
    Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ReminderSettings()
        HorizontalDivider()
        Text("How the challenge works", style = MaterialTheme.typography.titleLarge)
        Text("Save each amount from ₹1 to ₹365 once. A smaller amount pairs with a larger one " +
            "to total ₹366 every two days. The last day is ₹183, bringing the total to ₹66,795.")
        Text("Set the money aside yourself, then mark the day as saved. You can update past days in the monthly list.")
        HorizontalDivider()
        RepositoryLink()
        Spacer(Modifier.height(8.dp))
    }
}
