package dev.moneta

import android.app.Application
import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val savings by viewModels<Savings>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MonetaTheme { Tracker(savings) } }
    }

    override fun onResume() {
        super.onResume()
        recordStarUsage(this)
        savings.resume()
    }
}

internal data class BackupDialog(val title: String, val message: String, val preview: Plan? = null)

private fun Plan.summary() = "${start.year} · ${saved.size} of 365 days · ${money(total)}"

class Savings(application: Application) : AndroidViewModel(application) {
    private val store = SavingsStore(application)
    private var pendingWrite: Job? = null
    internal var dialog by mutableStateOf<BackupDialog?>(null)
        private set
    var today by mutableStateOf(LocalDate.now())
        private set
    var plan by mutableStateOf<Plan?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    fun resume() {
        today = LocalDate.now()
        if (plan == null && !failed) update()
        else viewModelScope.launch(Dispatchers.IO) { Reminders.refresh(getApplication()) }
    }

    fun toggle(day: Int) {
        val current = plan ?: return
        if (day in 0 until Plan.DAYS && current.date(day) <= LocalDate.now()) {
            update(current.toggle(day))
        }
    }

    fun changeCurrency(currency: MoneyUnit) {
        val current = plan ?: return
        if (current.currency != currency) update(current.copy(currency = currency))
    }

    fun startNewYear() {
        val current = plan ?: return
        val year = LocalDate.now().year
        if (year > current.start.year) update(Plan(LocalDate.of(year, 1, 1), currency = current.currency))
    }

    fun dismissError() { failed = false }

    fun retryLoad() = update()

    fun dismissBackup() { dialog = null }

    fun pickerUnavailable() {
        dialog = BackupDialog("Can’t open files", "Enable the Android file picker and try again.")
    }

    fun transfer(uri: Uri, exporting: Boolean) {
        viewModelScope.launch {
            // Android can recreate the activity while the system file picker is open.
            pendingWrite?.join()
            busy = true
            val current = plan
            val resolver = getApplication<Application>().contentResolver
            try {
                dialog = withContext(Dispatchers.IO) {
                    if (exporting) {
                        if (current == null) throw IOException("Savings unavailable")
                        Backup.write(resolver, uri, current)
                        BackupDialog("Backup verified", current.summary() +
                            "\n\nKeep this file in Downloads or another folder outside Moneta.")
                    } else {
                        val backup = Backup.read(resolver, uri)
                        val warning = when {
                            current == null -> "This replaces the unreadable savings record."
                            current.saved.isEmpty() -> "Restore these checkmarks on this device?"
                            else -> "This will replace the following savings on this device.\n${current.summary()}"
                        }
                        BackupDialog("Restore savings?", backup.summary() + "\n\n" + warning, backup)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Document providers can fail during open, write, close or read-back.
                dialog = if (exporting) {
                    BackupDialog("Backup not verified", "Keep Moneta installed. Try saving a new file in Downloads.")
                } else {
                    BackupDialog("Can’t read backup", "Choose a complete .moneta file. Your current savings are unchanged.")
                }
            } finally {
                busy = false
            }
        }
    }

    fun confirmRestore() {
        val backup = dialog?.preview ?: return
        dialog = null
        update(backup, restoring = true)
    }

    private fun update(change: Plan? = null, restoring: Boolean = false) {
        if (busy) return
        busy = true
        failed = false
        pendingWrite = viewModelScope.launch {
            try {
                plan = withContext(Dispatchers.IO) {
                    if (change != null) change.also(store::save)
                    else store.load() ?: Plan(LocalDate.now().withDayOfYear(1)).also(store::save)
                }
                withContext(Dispatchers.IO) { Reminders.refresh(getApplication()) }
                if (restoring) dialog = BackupDialog("Savings restored", requireNotNull(plan).summary())
            } catch (_: IOException) {
                failed = true
            } finally {
                busy = false
            }
        }
    }
}

@Composable
private fun Tracker(savings: Savings) {
    var settings by rememberSaveable { mutableStateOf(false) }
    var confirmYear by rememberSaveable { mutableStateOf(false) }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) {
        if (it != null) savings.transfer(it, exporting = true)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) savings.transfer(it, exporting = false)
    }
    fun restore() {
        try {
            open.launch(arrayOf("*/*"))
        } catch (_: ActivityNotFoundException) {
            savings.pickerUnavailable()
        }
    }
    savings.dialog?.let { dialog ->
        AlertDialog(onDismissRequest = savings::dismissBackup,
            title = { Text(dialog.title) }, text = { Text(dialog.message) },
            confirmButton = {
                if (dialog.preview == null) {
                    TextButton(onClick = savings::dismissBackup) { Text("OK") }
                } else {
                    Button(onClick = {
                        settings = false
                        savings.confirmRestore()
                    }) { Text("Restore") }
                }
            },
            dismissButton = {
                if (dialog.preview != null) TextButton(onClick = savings::dismissBackup) { Text("Cancel") }
            })
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            if (LocalDate.now() != savings.today) savings.resume()
        }
    }
    val plan = savings.plan
    if (plan == null) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(24.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                if (savings.failed && !savings.busy) {
                    Text("Couldn’t read your savings. Your record is still on this device.")
                    Button(onClick = savings::retryLoad) { Text("Try again") }
                    TextButton(onClick = ::restore) { Text("Restore backup") }
                } else {
                    CircularProgressIndicator()
                    Text("Loading your plan", Modifier.padding(top = 16.dp))
                }
            }
        }
        return
    }
    Screens(plan, savings.today, savings.busy, savings::toggle, { settings = it }, settings,
        onNewYear = { confirmYear = true },
        onBackup = {
            try {
                create.launch("Moneta-${savings.today}.moneta")
            } catch (_: ActivityNotFoundException) {
                savings.pickerUnavailable()
            }
        }, onRestore = ::restore, onCurrency = savings::changeCurrency)
    StarPrompt(settings && plan.saved.isNotEmpty(),
        savings.busy || savings.failed || confirmYear || savings.dialog != null)
    if (savings.failed) {
        AlertDialog(onDismissRequest = savings::dismissError,
            title = { Text("Couldn’t save your change") },
            text = { Text("Check the available space on this device, then try the action again.") },
            confirmButton = { TextButton(onClick = savings::dismissError) { Text("OK") } })
    }
    if (confirmYear) {
        AlertDialog(onDismissRequest = { confirmYear = false },
            title = { Text("Start the ${savings.today.year} challenge?") },
            text = { Text("This permanently replaces your ${plan.start.year} checkmarks and resets your total to ${plan.money(0)}.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmYear = false
                    savings.startNewYear()
                }) { Text("Start new year") }
            }, dismissButton = { TextButton(onClick = { confirmYear = false }) { Text("Cancel") } })
    }
}
