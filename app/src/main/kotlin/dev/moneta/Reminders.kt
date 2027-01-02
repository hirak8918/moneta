package dev.moneta

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.io.IOException
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.concurrent.thread

private const val CHANNEL = "savings"
private const val NOTIFICATION = 1
private const val ENABLED = "enabled"
private const val TIME = "time"
private const val NEXT = "next"
private const val LAST_SENT = "lastSent"
private const val DEFAULT_TIME = 20 * 3600L
private const val ALARM = "dev.moneta.REMIND"

private fun Context.preferences() = getSharedPreferences("reminders", Context.MODE_PRIVATE)
private fun Context.notifications() = getSystemService(NotificationManager::class.java)!!
private fun Context.allowed() = notifications().areNotificationsEnabled() &&
    notifications().getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE

private fun NotificationManager.ensureChannel() {
    if (getNotificationChannel(CHANNEL) != null) return
    createNotificationChannel(
        NotificationChannel(CHANNEL, "Daily savings", NotificationManager.IMPORTANCE_HIGH).apply {
            enableVibration(true)
        }
    )
}

private fun AlarmManager.precise() = Build.VERSION.SDK_INT < 31 || canScheduleExactAlarms()

internal fun nextReminder(
    plan: Plan, now: ZonedDateTime, time: LocalTime, lastSent: Long = Long.MIN_VALUE
): ZonedDateTime? {
    val today = plan.index(now.toLocalDate())
    for (day in maxOf(today, 0) until Plan.DAYS) {
        if (day in plan.saved || plan.date(day).toEpochDay() == lastSent) continue
        val at = plan.date(day).atTime(time).atZone(now.zone)
        if (at > now) return at
    }
    return null
}

object Reminders {
    @Synchronized
    fun refresh(context: Context) {
        val prefs = context.preferences()
        val alarms = context.getSystemService(AlarmManager::class.java)!!
        fun alarm(id: Int) = PendingIntent.getBroadcast(
            context, id, Intent(context, ReminderReceiver::class.java).setAction(ALARM),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notifications = context.notifications()
        val enabled = prefs.getBoolean(ENABLED, false) && context.allowed()
        val plan = try {
            if (enabled) SavingsStore(context).load() else null
        } catch (_: IOException) {
            // Leave the existing alarm intact while the savings file is unavailable.
            return
        }
        val now = ZonedDateTime.now()
        val day = plan?.index(now.toLocalDate())
        val time = LocalTime.ofSecondOfDay(prefs.getLong(TIME, DEFAULT_TIME))
        val today = now.toLocalDate().atTime(time).atZone(now.zone)
        val date = now.toLocalDate().toEpochDay()
        var lastSent = prefs.getLong(LAST_SENT, Long.MIN_VALUE)
        if (plan == null || day == null || day !in 0 until Plan.DAYS || day in plan.saved) {
            notifications.cancel(NOTIFICATION)
        } else if (lastSent != date && today <= now && prefs.getLong(NEXT, 0) == today.toInstant().toEpochMilli()) {
            // A foreground refresh can beat Android's batched alarm delivery.
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            val remaining = Duration.between(now, midnight).toMillis().coerceAtLeast(1)
            if (post(context, plan.money(plan.amount(day)), remaining)) {
                lastSent = date
                prefs.edit { putLong(LAST_SENT, date) }
            }
        }
        val next = plan?.let { nextReminder(it, now, time, lastSent) }?.toInstant()?.toEpochMilli()
        if (next == null) {
            alarms.cancel(alarm(0))
            alarms.cancel(alarm(1))
            prefs.edit { remove(NEXT) }
            return
        }
        prefs.edit { putLong(NEXT, next) }
        // Android cancels exact alarms and stops the app when special access is revoked.
        if (Build.VERSION.SDK_INT >= 31) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, alarm(0))
        }
        if (alarms.precise()) {
            try {
                val exact = alarm(if (Build.VERSION.SDK_INT >= 31) 1 else 0)
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, exact)
            } catch (_: SecurityException) {
                // The inexact backup remains scheduled if access changes.
            }
        }
    }

    private fun post(context: Context, amount: String, remainingMillis: Long): Boolean {
        val manager = context.notifications()
        manager.ensureChannel()
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Save $amount today")
            .setContentText("Open Moneta to mark it as saved.")
            .setContentIntent(open)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setTimeoutAfter(remainingMillis)
            .setAutoCancel(true)
            .build()
        return try {
            manager.notify(NOTIFICATION, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ALARM, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> Unit
            else -> return
        }
        val pending = goAsync()
        thread {
            try {
                Reminders.refresh(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}

@Composable
fun ReminderSettings() {
    val context = LocalContext.current
    val prefs = remember(context) { context.preferences() }
    val alarms = remember(context) { context.getSystemService(AlarmManager::class.java)!! }
    var enabled by remember { mutableStateOf(prefs.getBoolean(ENABLED, false)) }
    var time by remember { mutableStateOf(LocalTime.ofSecondOfDay(prefs.getLong(TIME, DEFAULT_TIME))) }
    var blocked by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var unavailable by rememberSaveable { mutableStateOf(false) }
    var precise by remember { mutableStateOf(alarms.precise()) }

    fun openSettings(intent: Intent) {
        unavailable = try {
            context.startActivity(intent)
            false
        } catch (_: ActivityNotFoundException) {
            true
        } catch (_: SecurityException) {
            true
        }
    }

    fun update(on: Boolean, at: LocalTime = time) {
        enabled = on
        time = at
        unavailable = false
        if (on) context.notifications().ensureChannel()
        prefs.edit {
            putBoolean(ENABLED, on)
            putLong(TIME, at.toSecondOfDay().toLong())
        }
        val app = context.applicationContext
        thread { Reminders.refresh(app) }
    }

    LifecycleResumeEffect(context) {
        precise = alarms.precise()
        if (context.allowed()) blocked = false
        else if (enabled) {
            blocked = true
            update(false)
        }
        onPauseOrDispose { }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        blocked = !it || !context.allowed()
        update(!blocked)
    }
    val use24Hour = DateFormat.is24HourFormat(context)
    if (picking) {
        DisposableEffect(context) {
            val dialog = TimePickerDialog(context, { _, hour, minute ->
                update(enabled, LocalTime.of(hour, minute))
            }, time.hour, time.minute, use24Hour)
            dialog.setOnDismissListener { picking = false }
            dialog.show()
            onDispose {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().toggleable(enabled, role = Role.Switch) { on ->
                when {
                    !on -> update(false)
                    Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED -> permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    context.allowed() -> update(true)
                    else -> blocked = true
                }
            }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Daily reminder", style = MaterialTheme.typography.titleMedium)
                Text(
                    when {
                        !enabled -> "Only on unsaved days"
                        precise -> "Exact timing"
                        else -> "Approximate timing"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = enabled, onCheckedChange = null)
        }
        if (enabled) {
            val label = time.format(DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a"))
            FlowRow {
                TextButton(onClick = { picking = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Reminder time · $label")
                }
                if (Build.VERSION.SDK_INT >= 31 && !precise) {
                    TextButton(onClick = {
                        openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            "package:${context.packageName}".toUri()))
                    }) { Text("Allow precise timing") }
                }
                TextButton(onClick = {
                    context.notifications().ensureChannel()
                    openSettings(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        .putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL))
                }) { Text("Sound & vibration") }
            }
        }
        if (blocked) {
            Text(
                "Allow notifications in Android settings, then turn on the reminder.",
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            TextButton(onClick = {
                openSettings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
            }) { Text("Notification settings") }
        }
        if (unavailable) {
            Text("Open Android settings and select Moneta under Apps.",
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
    }
}
