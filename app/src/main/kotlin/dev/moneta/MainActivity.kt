package dev.moneta

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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

class Savings(application: Application) : AndroidViewModel(application) {
    private val store = SavingsStore(application)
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
        if (plan == null) update()
        else viewModelScope.launch(Dispatchers.IO) { Reminders.refresh(getApplication()) }
    }

    fun toggle(day: Int) {
        val current = plan ?: return
        if (day in 0 until Plan.DAYS && current.date(day) <= LocalDate.now()) {
            update(current.toggle(day))
        }
    }

    fun startNewYear() {
        val year = LocalDate.now().year
        if (year > (plan?.start?.year ?: year)) update(Plan(LocalDate.of(year, 1, 1)))
    }

    fun dismissError() { failed = false }

    private fun update(change: Plan? = null) {
        if (busy) return
        busy = true
        failed = false
        viewModelScope.launch {
            try {
                plan = withContext(Dispatchers.IO) {
                    if (change != null) change.also(store::save)
                    else store.load() ?: Plan(LocalDate.now().withDayOfYear(1)).also(store::save)
                }
                withContext(Dispatchers.IO) { Reminders.refresh(getApplication()) }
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
                if (savings.failed) {
                    Text("Couldn’t read your savings. Your record is still on this device.")
                    Button(onClick = savings::resume) { Text("Try again") }
                } else {
                    CircularProgressIndicator()
                    Text("Loading your plan", Modifier.padding(top = 16.dp))
                }
            }
        }
        return
    }
    Screens(plan, savings.today, savings.busy, savings::toggle, { settings = it }, settings,
        onNewYear = { confirmYear = true })
    StarPrompt(settings && plan.saved.isNotEmpty(), savings.busy || savings.failed || confirmYear)
    if (savings.failed) {
        AlertDialog(onDismissRequest = savings::dismissError,
            title = { Text("Couldn’t save your change") },
            text = { Text("Check the available space on this device, then try the action again.") },
            confirmButton = { TextButton(onClick = savings::dismissError) { Text("OK") } })
    }
    if (confirmYear) {
        AlertDialog(onDismissRequest = { confirmYear = false },
            title = { Text("Start the ${savings.today.year} challenge?") },
            text = { Text("This permanently replaces your ${plan.start.year} checkmarks and resets your total to ₹0.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmYear = false
                    savings.startNewYear()
                }) { Text("Start new year") }
            }, dismissButton = { TextButton(onClick = { confirmYear = false }) { Text("Cancel") } })
    }
}
