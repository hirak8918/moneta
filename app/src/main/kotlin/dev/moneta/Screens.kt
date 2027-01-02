package dev.moneta

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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

private val DateLabel = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val MonthLabel = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

@Composable
fun Screens(
    plan: Plan,
    today: LocalDate,
    busy: Boolean,
    onToggle: (Int) -> Unit,
    onSettings: (Boolean) -> Unit,
    settings: Boolean,
    onNewYear: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onCurrency: (MoneyUnit) -> Unit
) {
    BackHandler(settings) { onSettings(false) }
    val last = plan.date(Plan.DAYS - 1)
    var month by rememberSaveable(plan.start, YearMonth.from(today)) {
        mutableStateOf(YearMonth.from(today.coerceIn(plan.start, last)))
    }
    Surface(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.safeDrawingPadding().fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            val wide = maxWidth >= 768.dp && LocalDensity.current.fontScale <= 1.5f && !settings
            Column(Modifier.widthIn(max = if (wide) 1060.dp else 560.dp).fillMaxSize()
                .padding(horizontal = if (maxWidth < 380.dp) 12.dp else 20.dp)) {
                Header(settings, onSettings)
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                    if (settings) {
                        Settings(plan, busy, onBackup, onRestore, onCurrency)
                    } else {
                        val summary = @Composable {
                            Summary(plan, today, busy, onToggle, onNewYear)
                        }
                        val activity = @Composable {
                            Column {
                                MonthHeader(plan, month) { month = it }
                                ActivityGrid(plan, month, today, busy, onToggle)
                            }
                        }
                        if (wide) {
                            Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                                Box(Modifier.weight(1f)) { summary() }
                                Box(Modifier.weight(1f)) { activity() }
                            }
                        } else {
                            summary()
                            Spacer(Modifier.height(16.dp))
                            activity()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(settings: Boolean, onSettings: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp), verticalAlignment = Alignment.CenterVertically) {
        if (settings) {
            IconButton(onClick = { onSettings(false) }) {
                Icon(painterResource(R.drawable.ic_next), "Back", Modifier.rotate(180f))
            }
        } else {
            Image(painterResource(R.drawable.moneta), null, Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
            Spacer(Modifier.width(10.dp))
        }
        Text(if (settings) "Settings" else "Moneta", Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.headlineMedium)
        if (!settings) {
            IconButton(onClick = { onSettings(true) }) {
                Icon(painterResource(R.drawable.ic_settings), "Settings")
            }
        }
    }
}

@Composable
private fun Summary(
    plan: Plan, today: LocalDate, busy: Boolean, onToggle: (Int) -> Unit, onNewYear: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val current = plan.index(today)
    val accent = colors.secondaryContainer
    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(24.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(20.dp)) {
            val scaled = maxWidth / LocalDensity.current.fontScale
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (plan.saved.size == Plan.DAYS) "Challenge complete" else "Total saved",
                            style = type.titleSmall)
                        Text(plan.money(plan.total), style = type.displayLarge,
                            fontSize = when {
                                scaled < 165.dp -> 28.sp
                                scaled < 320.dp -> 36.sp
                                else -> 46.sp
                            }, color = accent)
                        Text("Goal ${plan.money(Plan.GOAL)}", style = type.bodyMedium)
                    }
                    if (scaled >= 270.dp) {
                        Box(Modifier.size(100.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(progress = { plan.saved.size.toFloat() / Plan.DAYS },
                                modifier = Modifier.fillMaxSize(), strokeWidth = 7.dp,
                                color = accent, trackColor = colors.onPrimaryContainer.copy(alpha = .2f))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(plan.saved.size.toString(), style = type.headlineSmall)
                                Text("of 365 days", style = type.labelSmall)
                            }
                        }
                    }
                }
                if (scaled < 270.dp) {
                    Text("${plan.saved.size} of 365 days", style = type.bodyMedium)
                    LinearProgressIndicator(progress = { plan.saved.size.toFloat() / Plan.DAYS },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        color = accent, trackColor = colors.onPrimaryContainer.copy(alpha = .2f))
                }
                HorizontalDivider(Modifier.padding(vertical = 16.dp), color = colors.onPrimaryContainer.copy(alpha = .2f))
                if (current in 0 until Plan.DAYS) {
                    val saved = current in plan.saved
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.padding(end = 8.dp)) {
                            Text(if (saved) "Saved today" else "Today · ${today.format(DateLabel)}", style = type.bodyMedium)
                            Text(plan.money(plan.amount(current)), style = type.headlineMedium)
                        }
                        Button(onClick = { onToggle(current) }, enabled = !busy,
                            modifier = Modifier.heightIn(min = 50.dp), shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (saved) colors.onPrimaryContainer else accent,
                                contentColor = colors.onSecondaryContainer
                            )) {
                            Icon(painterResource(if (saved) R.drawable.ic_undo else R.drawable.ic_done),
                                null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (saved) "Undo" else "Mark as saved")
                        }
                    }
                } else if (today < plan.start) {
                    Text("Starts ${plan.start.format(DateLabel)}")
                } else if (today.year > plan.start.year) {
                    Button(onClick = onNewYear, enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = colors.onSecondaryContainer)
                    ) { Text("Start this year’s challenge") }
                } else {
                    Text("Next challenge starts 1 January")
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(plan: Plan, month: YearMonth, select: (YearMonth) -> Unit) {
    val days = monthCells(plan, month).filterNotNull()
    val saved = days.filter { it in plan.saved }.sumOf(plan::amount)
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(month.format(MonthLabel), Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("${plan.money(saved)} of ${plan.money(days.sumOf(plan::amount))}",
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        IconButton(onClick = { select(month.minusMonths(1)) }, enabled = days.first() > 0) {
            Icon(painterResource(R.drawable.ic_next), "Previous month", Modifier.rotate(180f))
        }
        IconButton(onClick = { select(month.plusMonths(1)) }, enabled = days.last() < Plan.DAYS - 1) {
            Icon(painterResource(R.drawable.ic_next), "Next month")
        }
    }
}

@Composable
private fun Settings(
    plan: Plan, busy: Boolean, onBackup: () -> Unit, onRestore: () -> Unit, onCurrency: (MoneyUnit) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ReminderSettings()
        HorizontalDivider()
        CurrencySetting(plan.currency, busy, onCurrency)
        HorizontalDivider()
        Text("Savings backup", style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() })
        Text("Save your year, currency and checkmarks to a file you can keep after uninstalling Moneta.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onBackup, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Back up")
            }
            OutlinedButton(onClick = onRestore, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Restore")
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        HorizontalDivider()
        TextButton(onClick = { expanded = !expanded }) {
            Text("How it works")
            Icon(painterResource(R.drawable.ic_next), if (expanded) "Collapse" else "Expand",
                Modifier.rotate(if (expanded) -90f else 90f))
        }
        if (expanded) {
            Text("Set aside today’s amount and mark it saved. Tap a date to see its amount or update a past day.")
            Text("Each pair of days totals ${plan.money(366)}. Day 365 adds ${plan.money(183)} to reach ${plan.money(Plan.GOAL)}.")
        }
        HorizontalDivider()
        RepositoryLink()
    }
}

@Composable
private fun CurrencySetting(currency: MoneyUnit, busy: Boolean, onCurrency: (MoneyUnit) -> Unit) {
    var choice by rememberSaveable(currency) { mutableStateOf<MoneyUnit?>(null) }
    Row(
        Modifier.fillMaxWidth().clickable(enabled = !busy, role = Role.Button) { choice = currency }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Currency", style = MaterialTheme.typography.titleMedium)
            Text("${currency.label} (${currency.name})", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(currency.symbol, style = MaterialTheme.typography.titleLarge)
        Icon(painterResource(R.drawable.ic_next), contentDescription = null)
    }
    val selected = choice ?: return
    AlertDialog(
        onDismissRequest = { choice = null },
        title = { Text("Currency") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Each day uses whole units. Your checkmarks and amounts stay the same. No exchange rates apply.")
                Spacer(Modifier.height(12.dp))
                Column(Modifier.selectableGroup()) {
                    for (unit in MoneyUnit.entries) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .selectable(selected == unit, enabled = !busy, role = Role.RadioButton) { choice = unit }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected == unit, onClick = null, enabled = !busy)
                            Spacer(Modifier.width(12.dp))
                            FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween,
                                itemVerticalAlignment = Alignment.CenterVertically) {
                                Text(unit.label, Modifier.padding(end = 8.dp), style = MaterialTheme.typography.bodyLarge)
                                Text("${unit.name}  ${unit.symbol}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = { choice = null }) { Text("Cancel") } },
        confirmButton = {
            Button(enabled = !busy && selected != currency, onClick = {
                choice = null
                onCurrency(selected)
            }) { Text("Apply") }
        }
    )
}
