package dev.moneta

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FullDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)
private val Weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val SavedGreens = listOf(Color(0xFFBEECCB), Color(0xFF74D99F), Color(0xFF168051), Color(0xFF004628))
private val SavedInk = Color(0xFF002F1B)
private val CellShape = RoundedCornerShape(8.dp)

internal fun monthCells(plan: Plan, month: YearMonth): List<Int?> {
    val first = month.atDay(1)
    val firstIndex = plan.index(first)
    val offset = first.dayOfWeek.value - 1
    val count = month.lengthOfMonth()
    val weeks = (offset + count + 6) / 7
    return List(weeks * 7) { slot ->
        val dateIndex = slot - offset
        if (dateIndex !in 0 until count) null
        else (firstIndex + dateIndex).takeIf { it in 0 until Plan.DAYS }
    }
}

@Composable
internal fun ActivityGrid(
    plan: Plan,
    month: YearMonth,
    today: LocalDate,
    busy: Boolean,
    onToggle: (Int) -> Unit
) {
    var selected by rememberSaveable(plan.start, month) { mutableStateOf<Int?>(null) }
    val weeks = remember(plan.start, month) { monthCells(plan, month).chunked(7) }
    val colors = MaterialTheme.colorScheme
    val largeType = LocalDensity.current.fontScale > 1.3f
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(vertical = 6.dp).clearAndSetSemantics {}) {
            for (label in Weekdays) {
                Text(if (largeType) label.take(1) else label,
                    Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center, color = colors.onSurfaceVariant)
            }
        }
        for (week in weeks) {
            Row {
                for (day in week) {
                    if (day == null) Spacer(Modifier.weight(1f))
                    else ActivityCell(Modifier.weight(1f), plan, day, today) { selected = day }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp).clearAndSetSemantics {
            contentDescription = "Checked days are saved. Darker green means a larger amount."
        }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text("Less", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            for (fill in SavedGreens) {
                Spacer(Modifier.padding(horizontal = 2.dp).size(12.dp).background(fill, RoundedCornerShape(3.dp)))
            }
            Spacer(Modifier.width(6.dp))
            Text("More", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
    selected?.let { day ->
        val date = plan.date(day)
        val saved = day in plan.saved
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(date.format(FullDate), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    Text(plan.money(plan.amount(day)), style = MaterialTheme.typography.displayMedium)
                    Text(when {
                        saved -> "Saved"
                        date > today -> "Upcoming"
                        else -> "Not saved yet"
                    })
                }
            },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Close") } },
            confirmButton = {
                if (date <= today) {
                    Button(enabled = !busy, onClick = {
                        selected = null
                        onToggle(day)
                    }) { Text(if (saved) "Undo saving" else "Mark as saved") }
                }
            }
        )
    }
}

@Composable
private fun ActivityCell(modifier: Modifier, plan: Plan, day: Int, today: LocalDate, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val date = plan.date(day)
    val amount = plan.amount(day)
    val saved = day in plan.saved
    val upcoming = date > today
    val level = (amount - 1) * SavedGreens.size / Plan.DAYS
    val fill = when {
        saved -> SavedGreens[level]
        upcoming -> colors.surfaceContainer
        else -> colors.surfaceContainerHighest
    }
    val ink = when {
        saved -> if (level < 2) SavedInk else Color.White
        upcoming -> colors.onSurfaceVariant
        else -> colors.onSurface
    }
    val status = when {
        saved -> "Saved"
        upcoming -> "Upcoming"
        else -> "Not saved"
    }
    val prefix = if (date == today) "Today, " else ""
    Box(
        modifier.heightIn(min = 48.dp).clip(CellShape)
            .clickable(role = Role.Button, onClickLabel = "View day", onClick = open)
            .semantics { contentDescription = "$prefix${date.format(FullDate)}, ${plan.money(amount)}, $status" }
            .padding(1.dp)
            .then(if (date == today) Modifier.border(2.dp, colors.primary, CellShape) else Modifier)
            .padding(2.dp)
            .background(fill, CellShape),
        contentAlignment = Alignment.Center
    ) {
        Text(date.dayOfMonth.toString(), Modifier.clearAndSetSemantics {}.padding(vertical = 9.dp),
            style = MaterialTheme.typography.labelLarge, color = ink,
            fontWeight = if (saved || date == today) FontWeight.Bold else FontWeight.Medium)
        if (saved) {
            Canvas(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(9.dp, 6.dp)) {
                val joint = Offset(size.width * .35f, size.height)
                drawLine(ink, Offset(0f, size.height * .5f), joint, 1.7.dp.toPx(), StrokeCap.Round)
                drawLine(ink, joint, Offset(size.width, 0f), 1.7.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}
