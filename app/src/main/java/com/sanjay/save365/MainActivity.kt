package com.sanjay.save365

import android.app.Application
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewModelScope
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Green = Color(0xFF88E6AC)
private val Base = Color(0xFF101915)
private val Panel = Color(0xFF19271F)
private val Muted = Color(0xFFACC0B1)
private fun money(n: Long) = "₹" + NumberFormat.getIntegerInstance(Locale("en", "IN")).format(n)
private val colors = darkColorScheme(primary = Green, onPrimary = Color(0xFF103621),
    background = Base, surface = Panel, onSurface = Color(0xFFF1FAF3), onSurfaceVariant = Muted,
    surfaceVariant = Color(0xFF26392C), secondary = Color(0xFFB7D7BC), error = Color(0xFFFFB4AB))

class SavingsModel(application: Application) : AndroidViewModel(application) {
    private val store = VaultStore(application)
    private val pins = PinLock(application)
    var configured by mutableStateOf(pins.configured); private set
    var locked by mutableStateOf(true); private set
    var state by mutableStateOf(SavingsState()); private set
    var loaded by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf(""); private set
    var biometrics by mutableStateOf(pins.useBiometrics); private set
    private var lockGeneration = 0
    fun lock() { lockGeneration++; locked = true; error = "" }
    fun cooldown() = pins.waitSeconds()
    fun clearError() { error = "" }
    private suspend fun loadData(): Boolean {
        if (loaded) return true
        return try {
            state = withContext(Dispatchers.IO) { store.load() }
            loaded = true; true
        } catch (_: Exception) { error = "Savings vault could not be opened. No records were changed."; false }
    }
    fun authenticate(pin: String, confirmation: String = "") {
        if (busy || !locked) return
        if (pin.length != 6 || pin.any { it !in '0'..'9' }) { error = "Enter a six-digit PIN."; return }
        if (!configured && pin != confirmation) { error = "The PINs do not match."; return }
        val generation = lockGeneration
        busy = true; error = ""
        viewModelScope.launch {
            try {
                val ok = withContext(Dispatchers.IO) {
                    if (!pins.configured) { pins.setPin(pin); true } else pins.verify(pin)
                }
                configured = pins.configured
                if (!ok) error = if (cooldown() > 0) "Too many attempts. Try again in 30 seconds." else "Incorrect PIN."
                else if (loadData() && generation == lockGeneration) locked = false
            } catch (_: Exception) { error = "Unable to authenticate securely. Try again." }
            finally { busy = false }
        }
    }
    fun biometricUnlock() {
        if (!configured || !biometrics || busy || !locked) return
        val generation = lockGeneration
        busy = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { pins.clearFailures() }
                if (loadData() && generation == lockGeneration) locked = false
            } catch (_: Exception) { error = "Unable to unlock securely." }
            finally { busy = false }
        }
    }
    fun updateBiometricPreference(value: Boolean) {
        if (locked || busy) return
        try { pins.useBiometrics = value; biometrics = value }
        catch (_: Exception) { error = "Could not save biometric preference." }
    }
    fun changePin(old: String, next: String, confirm: String, done: (Boolean)->Unit) {
        if (locked || busy) return
        if (next.length != 6 || next.any { it !in '0'..'9' } || next != confirm) {
            error = "Enter matching six-digit new PINs."; return
        }
        val generation = lockGeneration
        busy = true; error = ""
        viewModelScope.launch {
            try {
                val ok = withContext(Dispatchers.IO) {
                    if (!pins.verify(old)) false else { pins.setPin(next); true }
                }
                if (!ok) error = "Incorrect PIN or cooldown active."
                else if (generation == lockGeneration) done(true)
            } catch (_: Exception) { error = "Could not change PIN securely." }
            finally { busy = false }
        }
    }
    fun mutate(transform: (SavingsState)->SavingsState) {
        if (locked || busy || !loaded) return
        val next = try { transform(state) } catch (_: IllegalArgumentException) { error = "Invalid challenge details."; return }
        if (next == state) return
        busy = true; error = ""
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { store.save(next) }
                state = next
            } catch (_: Exception) { error = "Could not save the change. Please try again." }
            finally { busy = false }
        }
    }
}
class MainActivity : FragmentActivity() {
    private val model: SavingsModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            MaterialTheme(colorScheme = colors) {
                Surface(Modifier.fillMaxSize(), color = Base) {
                    if (model.locked) LockScreen(model, biometricAvailable(), ::promptBiometric)
                    else SavingsApp(model, biometricAvailable())
                }
            }
        }
    }
    override fun onStop() {
        model.lock()
        super.onStop()
    }
    private fun biometricAvailable() = BiometricManager.from(this)
        .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    private fun promptBiometric() {
        if (!model.biometrics || !biometricAvailable()) return
        BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) model.biometricUnlock()
            }
        }).authenticate(BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Save365")
            .setSubtitle("Use your enrolled biometric")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("Use PIN").build())
    }
}
@Composable
private fun PinField(value: String, onChange: (String)->Unit, label: String) {
    OutlinedTextField(value, { onChange(it.filter { c -> c in '0'..'9' }.take(6)) },
        label = { Text(label) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth())
}
@Composable
private fun LockScreen(model: SavingsModel, available: Boolean, biometric: ()->Unit) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var wait by remember { mutableLongStateOf(model.cooldown()) }
    LaunchedEffect(Unit) { while (true) { wait = model.cooldown(); delay(500) } }
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(28.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Outlined.Lock, null, tint = Green, modifier = Modifier.size(58.dp))
        Spacer(Modifier.height(20.dp))
        Text("Save365", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text(if (model.configured) "Welcome back" else "Protect your savings", color = Muted)
        Spacer(Modifier.height(32.dp))
        PinField(pin, { pin = it; model.clearError() }, if (model.configured) "Your PIN" else "Create a six-digit PIN")
        if (!model.configured) {
            Spacer(Modifier.height(8.dp)); PinField(confirm, { confirm = it }, "Confirm PIN")
        }
        Spacer(Modifier.height(14.dp))
        Button(onClick = { model.authenticate(pin, confirm); pin = ""; confirm = "" },
            enabled = !model.busy && wait == 0L && pin.length == 6 && (model.configured || confirm.length == 6),
            modifier = Modifier.fillMaxWidth().height(54.dp)) {
            Text(if (wait > 0) "Retry in ${wait}s" else if (model.configured) "Unlock" else "Create PIN")
        }
        if (model.configured && model.biometrics && available) {
            TextButton(onClick = biometric, enabled = !model.busy) {
                Icon(Icons.Outlined.Fingerprint, null); Spacer(Modifier.width(8.dp)); Text("Use biometrics")
            }
        }
        if (model.error.isNotBlank()) Text(model.error, color = MaterialTheme.colorScheme.error)
        if (!model.configured) Text("Your PIN and savings stay on this device. Keep your PIN safe.",
            color = Muted, textAlign = TextAlign.Center, fontSize = 12.sp)
    }
}
private enum class Tab(val label: String) { HOME("Home"), CHALLENGES("Challenges"), HISTORY("History"), SETTINGS("Settings") }
@Composable
private fun SavingsApp(model: SavingsModel, biometricAvailable: Boolean) {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var create by remember { mutableStateOf(false) }
    var board by remember { mutableStateOf(false) }
    var strike by remember { mutableStateOf(false) }
    var undo by remember { mutableStateOf<Deposit?>(null) }
    var changePin by remember { mutableStateOf(false) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) { while (true) { today = LocalDate.now(); delay(1000) } }
    val active = model.state.active
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(model.error) { if (model.error.isNotBlank()) { snackbar.showSnackbar(model.error); model.clearError() } }
    Scaffold(
        containerColor = Base,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(selected = tab == t, onClick = { tab = t; board = false },
                        icon = { Icon(when (t) {
                            Tab.HOME -> Icons.Outlined.Home
                            Tab.CHALLENGES -> Icons.Outlined.AccountBalanceWallet
                            Tab.HISTORY -> Icons.Outlined.History
                            Tab.SETTINGS -> Icons.Outlined.Settings
                        }, null) }, label = { Text(t.label, fontSize = 11.sp) })
                }
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Save365", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Small steps. Real savings.", color = Muted, fontSize = 12.sp)
                }
                IconButton(onClick = { model.lock() }) { Icon(Icons.Outlined.Lock, "Lock now", tint = Green) }
            }
            if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom = 6.dp))
            when (tab) {
                Tab.HOME -> if (active == null) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Savings, null, tint = Green, modifier = Modifier.size(76.dp))
                        Text("Your savings start here", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Choose unique amounts, save them, and strike each one off.", color = Muted, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(24.dp))
                        Button(onClick = { create = true }) { Text("Create challenge") }
                    }
                } else if (board) {
                    TextButton(onClick = { board = false }) { Text("← Back to challenge") }
                    Text("Savings board", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text("Green: saved • Outline: selected", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    val struck = active.deposits.mapTo(hashSetOf()) { it.number }
                    LazyVerticalGrid(columns = GridCells.Adaptive(52.dp), modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items((1..active.count).toList()) { n ->
                            Box(Modifier.height(42.dp).background(if (n in struck) Green else Panel, RoundedCornerShape(8.dp))
                                .then(if (n == active.current) Modifier.border(2.dp, Green, RoundedCornerShape(8.dp)) else Modifier),
                                contentAlignment = Alignment.Center) {
                                Text(active.amount(n).toString(), color = if (n in struck) colors.onPrimary else colors.onSurface, fontSize = 11.sp)
                            }
                        }
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        item {
                            Text(active.name, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = { tab = Tab.CHALLENGES }) { Text("Switch challenge") }
                            ProgressCard(active)
                        }
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(if (active.current == null) "Your next deposit" else "Transfer this amount", color = Muted)
                                    Spacer(Modifier.height(10.dp))
                                    Text(if (active.current == null) "₹ —" else money(active.amount(active.current)),
                                        fontSize = 56.sp, fontWeight = FontWeight.Bold, color = Green)
                                    Text(if (active.remaining == 0) "Challenge complete!" else "${10 - active.usedToday(today)} rerolls left today", color = Muted)
                                    Spacer(Modifier.height(20.dp))
                                    Button(onClick = { model.mutate { s -> s.update(active.roll(LocalDate.now())) } },
                                        enabled = !model.busy && active.remaining > 0 && (active.current == null ||
                                            (active.remaining > 1 && active.usedToday(today) < 10)),
                                        modifier = Modifier.fillMaxWidth().height(52.dp)) {
                                        Icon(Icons.Outlined.Shuffle, null); Spacer(Modifier.width(8.dp))
                                        Text(if (active.current == null) "Generate amount" else "Roll again")
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(onClick = { strike = true }, enabled = !model.busy && active.current != null,
                                        modifier = Modifier.fillMaxWidth().height(52.dp)) {
                                        Icon(Icons.Outlined.CheckCircle, null); Spacer(Modifier.width(8.dp)); Text("Strike · mark as saved")
                                    }
                                    Text("Strike only after transferring the money.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                                }
                            }
                        }
                        item {
                            OutlinedButton(onClick = { board = true }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Outlined.GridView, null); Spacer(Modifier.width(8.dp)); Text("View savings board")
                            }
                            if (active.deposits.isNotEmpty()) TextButton(onClick = { undo = active.deposits.last() }, enabled = !model.busy) {
                                Icon(Icons.Outlined.Undo, null); Spacer(Modifier.width(8.dp)); Text("Undo last strike")
                            }
                        }
                        item { Spacer(Modifier.height(8.dp)) }
                    }
                }
                Tab.CHALLENGES -> {
                    Button(onClick = { create = true }, modifier = Modifier.fillMaxWidth(), enabled = !model.busy) {
                        Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(8.dp)); Text("New challenge")
                    }
                    Spacer(Modifier.height(12.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(model.state.challenges, key = { it.id }) { c ->
                            Card(onClick = { model.mutate { it.copy(selected = c.id) }; tab = Tab.HOME },
                                enabled = !model.busy) {
                                Column(Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(c.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        if (active?.id == c.id) Text("Selected", color = Green, fontSize = 12.sp)
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Text("${money(c.saved)} / ${money(c.target)}", fontWeight = FontWeight.Bold)
                                    LinearProgressIndicator(progress = { c.saved.toFloat() / c.target }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                                    Text("${c.deposits.size} / ${c.count} deposits", color = Muted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                Tab.HISTORY -> {
                    Text(active?.name ?: "Deposit history", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    if (active == null || active.deposits.isEmpty()) Text("No deposits recorded yet.", color = Muted)
                    else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(active.deposits.reversed(), key = { it.number }) { d ->
                            Card {
                                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("+${money(active.amount(d.number))}", color = Green, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                        Text(Instant.ofEpochMilli(d.timestamp).atZone(ZoneId.systemDefault())
                                            .format(DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm")), color = Muted, fontSize = 12.sp)
                                    }
                                    TextButton(onClick = { undo = d }, enabled = !model.busy) { Text("Undo") }
                                }
                            }
                        }
                    }
                }
                Tab.SETTINGS -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Text("Privacy & security", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Card {
                                Column(Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Biometric unlock")
                                            Text(if (biometricAvailable) "Use a strong enrolled biometric" else "Enroll biometrics in Android settings", color = Muted, fontSize = 12.sp)
                                        }
                                        Switch(checked = model.biometrics, onCheckedChange = model::updateBiometricPreference, enabled = !model.busy && biometricAvailable)
                                    }
                                    HorizontalDivider()
                                    TextButton(onClick = { changePin = true }, enabled = !model.busy) { Text("Change PIN") }
                                    TextButton(onClick = { model.lock() }) { Text("Lock now") }
                                }
                            }
                        }
                        item {
                            Text("About Save365", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("0.1.0-alpha · Offline-first. This app records transfers you make manually; it cannot access your bank.", color = Muted)
                            Text("Records are encrypted on this device. Backup and restore are not available in this alpha; uninstalling may permanently erase your records.", color = Muted)
                        }
                    }
                }
            }
        }
    }
    if (create) CreateChallengeDialog(onDismiss = { create = false }, onCreate = { c ->
        model.mutate { it.add(c) }; create = false; tab = Tab.HOME
    }, busy = model.busy)
    if (strike && active?.current != null) AlertDialog(onDismissRequest = { strike = false },
        title = { Text("Confirm deposit") }, text = { Text("Have you transferred ${money(active.amount(active.current))} to your savings account?") },
        confirmButton = { Button(onClick = { model.mutate { it.update(active.strike(System.currentTimeMillis())) }; strike = false }, enabled = !model.busy) { Text("Yes, strike") } },
        dismissButton = { TextButton(onClick = { strike = false }) { Text("Cancel") } })
    undo?.let { d -> if (active != null) AlertDialog(onDismissRequest = { undo = null },
        title = { Text("Undo ${money(active.amount(d.number))}?") },
        text = { Text("This returns the number to the available pool and changes only your app records, not your bank balance.") },
        confirmButton = { Button(onClick = { model.mutate { it.update(active.undo(d.number)) }; undo = null }, enabled = !model.busy) { Text("Undo strike") } },
        dismissButton = { TextButton(onClick = { undo = null }) { Text("Cancel") } }) }
    if (changePin) {
        var old by remember { mutableStateOf("") }
        var next by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { if (!model.busy) changePin = false }, title = { Text("Change PIN") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PinField(old, { old = it }, "Current PIN"); PinField(next, { next = it }, "New PIN"); PinField(confirm, { confirm = it }, "Confirm new PIN")
            } }, confirmButton = { Button(onClick = { model.changePin(old,next,confirm) { changePin = false } }, enabled = !model.busy && old.length == 6 && next.length == 6 && confirm.length == 6) { Text("Save PIN") } },
            dismissButton = { TextButton(onClick = { changePin = false }, enabled = !model.busy) { Text("Cancel") } })
    }
}
@Composable
private fun ProgressCard(c: Challenge) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF203C2D))) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Text("Total saved", color = Muted)
            Text(money(c.saved), fontSize = 38.sp, fontWeight = FontWeight.Bold)
            Text("of ${money(c.target)} target", color = Muted)
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(progress = { c.saved.toFloat() / c.target }, modifier = Modifier.fillMaxWidth().height(8.dp))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${c.deposits.size} / ${c.count} saved", fontSize = 12.sp)
                Text("${money(c.target-c.saved)} remaining", color = Muted, fontSize = 12.sp)
            }
        }
    }
}
@Composable
private fun CreateChallengeDialog(onDismiss: ()->Unit, onCreate: (Challenge)->Unit, busy: Boolean) {
    var name by remember { mutableStateOf("365-day savings") }
    var count by remember { mutableStateOf("365") }
    var multiplier by remember { mutableStateOf("1") }
    val n = count.toIntOrNull()
    val m = multiplier.toIntOrNull()
    val valid = name.isNotBlank() && n != null && n in 1..3650 && m != null && m in 1..10000
    AlertDialog(onDismissRequest = onDismiss, title = { Text("New challenge") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(name, { name = it.take(60) }, label = { Text("Challenge name") }, singleLine = true)
                OutlinedTextField(count, { count = it.filter(Char::isDigit).take(4) }, label = { Text("Unique deposits (1–3650)") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(multiplier, { multiplier = it.filter(Char::isDigit).take(5) }, label = { Text("Amount multiplier (1–10000)") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                if (valid) {
                    val c = n!!.toLong(); val factor = m!!.toLong()
                    Text("Goal  ${money(c * (c + 1) / 2 * factor)}", color = Green, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text("Deposits from ${money(factor)} to ${money(c*factor)}", color = Muted)
                }
            }
        },
        confirmButton = { Button(onClick = { onCreate(Challenge(name = name.trim(), count = n!!, multiplier = m!!)) }, enabled = valid && !busy) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
