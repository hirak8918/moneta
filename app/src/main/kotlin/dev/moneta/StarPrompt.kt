package dev.moneta

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.core.net.toUri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.time.LocalDate

private const val REPOSITORY = "https://github.com/hirak8918/moneta"
private const val DAYS_LEFT = "daysLeft"
private const val LAST_DAY = "lastDay"
private const val STOPPED = "stopped"

private fun Context.invites() = getSharedPreferences("star", Context.MODE_PRIVATE)

internal fun remainingDays(days: Int, lastDay: Long, today: Long): Int =
    if (days > 0 && today > lastDay) days - 1 else days

internal fun recordStarUsage(context: Context) {
    val prefs = context.invites()
    val today = LocalDate.now().toEpochDay()
    val days = prefs.getInt(DAYS_LEFT, 0)
    val next = remainingDays(days, prefs.getLong(LAST_DAY, today), today)
    if (next != days) prefs.edit {
        putInt(DAYS_LEFT, next)
        putLong(LAST_DAY, today)
    }
}

private fun Context.stopInvites() {
    invites().edit { clear().putBoolean(STOPPED, true) }
}

private fun Context.openRepository() {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, REPOSITORY.toUri()))
        stopInvites()
    } catch (e: RuntimeException) {
        if (e !is ActivityNotFoundException && e !is SecurityException) throw e
        Toast.makeText(this, "Couldn’t open GitHub. Try again from Settings.", Toast.LENGTH_LONG).show()
    }
}

@Composable
internal fun RepositoryLink() {
    val context = LocalContext.current
    TextButton(onClick = { context.openRepository() }, modifier = Modifier.heightIn(min = 48.dp)) {
        Text("Star Moneta on GitHub")
    }
}

@Composable
internal fun StarPrompt(settings: Boolean, blocked: Boolean) {
    if (blocked) return
    val context = LocalContext.current
    val prefs = remember(context) { context.invites() }
    // A stored zero marks a deferred invitation that can return outside Settings.
    fun eligible() = !prefs.getBoolean(STOPPED, false) &&
        prefs.getInt(DAYS_LEFT, 0) == 0 && (settings || prefs.contains(DAYS_LEFT))
    var visible by remember(prefs, settings) { mutableStateOf(eligible()) }
    DisposableEffect(prefs, settings) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> visible = eligible() }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        visible = eligible()
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    if (!visible) return
    val later = {
        prefs.edit {
            putInt(DAYS_LEFT, 3)
            putLong(LAST_DAY, LocalDate.now().toEpochDay())
        }
    }
    Dialog(onDismissRequest = later) {
        Surface(shape = MaterialTheme.shapes.extraLarge) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painterResource(R.drawable.star_invitation), contentDescription = null,
                    modifier = Modifier.widthIn(max = 168.dp).fillMaxWidth().aspectRatio(456f / 438f)
                        .clip(MaterialTheme.shapes.large)
                )
                Text("Enjoying Moneta?", style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center)
                Text("Star Moneta on GitHub to help other savers find it.",
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { context.openRepository() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Open GitHub")
                }
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TextButton(onClick = { context.stopInvites() }) { Text("No thanks") }
                    TextButton(onClick = later) { Text("Star later") }
                }
            }
        }
    }
}
