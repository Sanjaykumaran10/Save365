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
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.view.WindowCompat
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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

private val Accent = Color(0xFF6554D9)
private val AccentSoft = Color(0xFFEDEAFF)
private val Ink = Color(0xFF202943)
private val Base = Color(0xFFF5F6FA)
private val Panel = Color.White
private val Muted = Color(0xFF68738A)
private val Line = Color(0xFFE2E6EF)
private val Dark = Color(0xFF222A45)
private val Saved = Color(0xFF17765D)
private val SavedSoft = Color(0xFFDCF3EA)
private fun money(n: Long) = "₹" + NumberFormat.getIntegerInstance(Locale("en", "IN")).format(n)
private val colors = lightColorScheme(primary = Accent, onPrimary = Color.White,
    primaryContainer = AccentSoft, onPrimaryContainer = Accent, background = Base, onBackground = Ink,
    surface = Panel, onSurface = Ink, onSurfaceVariant = Muted, surfaceVariant = Base,
    secondary = Saved, onSecondary = Color.White, secondaryContainer = SavedSoft, onSecondaryContainer = Saved,
    outline = Line, outlineVariant = Line, error = Color(0xFFB42338))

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
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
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
private enum class Glyph { HOME, STACK, HISTORY, SETTINGS, LOCK, GRID, CHECK, BACK, PLUS, UNDO, CHEVRON }
@Composable
private fun Symbol(glyph: Glyph, tint: Color = Ink, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val unit = size.minDimension / 24f
        scale(unit, unit, Offset.Zero) {
            val pen = 1.8f
            fun line(x: Float, y: Float, x2: Float, y2: Float) =
                drawLine(tint, Offset(x,y), Offset(x2,y2), pen, cap = StrokeCap.Round)
            fun rect(x: Float,y: Float,w: Float,h: Float,r: Float=2f) =
                drawRoundRect(tint, Offset(x,y), Size(w,h), CornerRadius(r), style=Stroke(pen))
            when(glyph) {
                Glyph.HOME -> {
                    val roof = Path().apply { moveTo(3f,11f); lineTo(12f,3f); lineTo(21f,11f); lineTo(19f,11f); lineTo(19f,21f); lineTo(5f,21f); lineTo(5f,11f); close() }
                    drawPath(roof,tint,style=Stroke(pen)); line(9f,21f,9f,15f); line(9f,15f,15f,15f); line(15f,15f,15f,21f)
                }
                Glyph.STACK -> { rect(4f,5f,16f,5f); rect(4f,14f,16f,5f) }
                Glyph.HISTORY -> {
                    drawCircle(tint,8.5f,Offset(12f,12f),style=Stroke(pen)); line(12f,7f,12f,12f); line(12f,12f,16f,14f)
                }
                Glyph.SETTINGS -> {
                    drawCircle(tint,7.8f,Offset(12f,12f),style=Stroke(pen)); drawCircle(tint,3f,Offset(12f,12f),style=Stroke(pen))
                    repeat(8) { i ->
                        val a=i*Math.PI/4
                        line(12f+(8*kotlin.math.cos(a)).toFloat(),12f+(8*kotlin.math.sin(a)).toFloat(),12f+(10.5*kotlin.math.cos(a)).toFloat(),12f+(10.5*kotlin.math.sin(a)).toFloat())
                    }
                }
                Glyph.LOCK -> { rect(5f,10f,14f,11f,2.5f); drawArc(tint,180f,180f,false,Offset(8f,3f),Size(8f,10f),style=Stroke(pen)); drawCircle(tint,1.6f,Offset(12f,15.5f)) }
                Glyph.GRID -> { for (r in 0..1) for(c in 0..1) rect(4f+c*9f,4f+r*9f,7f,7f,1.5f) }
                Glyph.CHECK -> { line(5f,12f,10f,17f); line(10f,17f,19f,7f) }
                Glyph.BACK -> { line(18f,12f,5f,12f); line(5f,12f,11f,6f); line(5f,12f,11f,18f) }
                Glyph.PLUS -> { line(12f,5f,12f,19f); line(5f,12f,19f,12f) }
                Glyph.UNDO -> { line(4f,9f,10f,3f); line(4f,9f,10f,15f); line(4f,9f,15f,9f); drawArc(tint,-90f,180f,false,Offset(8f,9f),Size(13f,11f),style=Stroke(pen)) }
                Glyph.CHEVRON -> { line(9f,6f,15f,12f); line(15f,12f,9f,18f) }
            }
        }
    }
}
@Composable
private fun DiceFace(modifier: Modifier = Modifier, face: Int = 5, color: Color = Color.White) {
    Canvas(modifier) {
        val u = size.minDimension / 100f
        val w = size.minDimension
        drawRoundRect(color, cornerRadius = CornerRadius(22*u))
        val points = when (face.coerceIn(1,6)) {
            1 -> listOf(50 to 50)
            2 -> listOf(29 to 29,71 to 71)
            3 -> listOf(29 to 29,50 to 50,71 to 71)
            4 -> listOf(29 to 29,71 to 29,29 to 71,71 to 71)
            5 -> listOf(29 to 29,71 to 29,50 to 50,29 to 71,71 to 71)
            else -> listOf(29 to 27,71 to 27,29 to 50,71 to 50,29 to 73,71 to 73)
        }
        points.forEach { (x,y) -> drawCircle(Accent, radius=w*.075f,center=Offset(x*u,y*u)) }
    }
}
@Composable
private fun PinField(value: String, onChange: (String)->Unit, label: String) {
    OutlinedTextField(value, { onChange(it.filter { c -> c in '0'..'9' }.take(6)) },
        label = { Text(label) }, singleLine = true, shape = RoundedCornerShape(16.dp),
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
    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max=440.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(74.dp).clip(RoundedCornerShape(24.dp)).background(Accent), contentAlignment=Alignment.Center) {
                Symbol(Glyph.LOCK,Color.White,Modifier.size(34.dp))
            }
            Spacer(Modifier.height(22.dp))
            Text("Save365", fontSize = 34.sp, fontWeight = FontWeight.Bold, color=Ink)
            Spacer(Modifier.height(6.dp))
            Text(if (model.configured) "Unlock your savings" else "Create a private savings vault", color = Muted)
            Spacer(Modifier.height(26.dp))
            PinField(pin, { pin = it; model.clearError() }, if (model.configured) "Your PIN" else "Create a six-digit PIN")
            if (!model.configured) { Spacer(Modifier.height(10.dp)); PinField(confirm, { confirm = it }, "Confirm PIN") }
            Spacer(Modifier.height(16.dp))
            Button(onClick = { model.authenticate(pin, confirm); pin = ""; confirm = "" },
                enabled = !model.busy && wait == 0L && pin.length == 6 && (model.configured || confirm.length == 6),
                shape=RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Text(if (wait > 0) "Retry in ${wait}s" else if (model.configured) "Unlock" else "Create PIN")
            }
            if (model.configured && model.biometrics && available) TextButton(onClick=biometric,enabled=!model.busy) { Text("Use biometrics") }
            if (model.error.isNotBlank()) Text(model.error, color = MaterialTheme.colorScheme.error)
            if (!model.configured) { Spacer(Modifier.height(16.dp)); Text("Your PIN and savings stay on this device. Keep your PIN safe.",color=Muted,textAlign=TextAlign.Center,fontSize=12.sp) }
        }
    }
}
private enum class Tab(val label: String, val glyph: Glyph) {
    HOME("Home",Glyph.HOME), CHALLENGES("Challenges",Glyph.STACK), HISTORY("History",Glyph.HISTORY), SETTINGS("Settings",Glyph.SETTINGS)
}
@Composable
private fun SavingsApp(model: SavingsModel, biometricAvailable: Boolean) {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var create by remember { mutableStateOf(false) }
    var board by remember { mutableStateOf(false) }
    var strike by remember { mutableStateOf(false) }
    var undo by remember { mutableStateOf<Deposit?>(null) }
    var changePin by remember { mutableStateOf(false) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) { while (true) { today = LocalDate.now(); delay(30000) } }
    val active=model.state.active
    val snackbar=remember { SnackbarHostState() }
    LaunchedEffect(model.error) { if(model.error.isNotBlank()) { snackbar.showSnackbar(model.error); model.clearError() } }
    androidx.activity.compose.BackHandler(enabled=board) { board=false }
    Scaffold(containerColor=Base,snackbarHost={ SnackbarHost(snackbar) },
        bottomBar={
            if (!board) NavigationBar(containerColor=Panel, tonalElevation=0.dp) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(selected=tab==t,onClick={ tab=t;board=false },
                        colors=NavigationBarItemDefaults.colors(indicatorColor=AccentSoft,selectedIconColor=Accent,selectedTextColor=Accent,unselectedIconColor=Muted,unselectedTextColor=Muted),
                        icon={ Symbol(t.glyph,if(tab==t) Accent else Muted) },label={ Text(t.label,fontSize=11.sp) })
                }
            }
        }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal=20.dp)) {
            Row(Modifier.fillMaxWidth().padding(top=8.dp,bottom=15.dp),verticalAlignment=Alignment.CenterVertically) {
                if (board) {
                    IconButton(onClick={board=false}) { Symbol(Glyph.BACK,modifier=Modifier.size(24.dp).semantics { contentDescription="Back to challenge" }) }
                    Text("Savings board",fontSize=21.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
                } else {
                    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.weight(1f)) {
                        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Accent),contentAlignment=Alignment.Center) {
                            DiceFace(Modifier.size(19.dp),face=5)
                        }
                        Spacer(Modifier.width(10.dp)); Text("Save365",fontSize=25.sp,fontWeight=FontWeight.Bold,color=Ink)
                    }
                }
                IconButton(onClick={model.lock()}) { Symbol(Glyph.LOCK,Muted,Modifier.size(23.dp).semantics { contentDescription="Lock now" }) }
            }
            if(model.busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom=6.dp))
            when(tab) {
                Tab.HOME -> if(active==null) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.size(100.dp).clip(RoundedCornerShape(30.dp)).background(AccentSoft),contentAlignment=Alignment.Center) { DiceFace(Modifier.size(55.dp)) }
                        Spacer(Modifier.height(22.dp));Text("Start saving",fontSize=28.sp,fontWeight=FontWeight.Bold)
                        Spacer(Modifier.height(10.dp));Text("Roll a unique amount and set it aside.",color=Muted,textAlign=TextAlign.Center)
                        Spacer(Modifier.height(20.dp));Button(onClick={create=true},shape=RoundedCornerShape(15.dp)){Text("Create challenge")}
                    }
                } else if(board) SavingsBoard(active,Modifier.weight(1f))
                else {
                    LazyColumn(verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(bottom=14.dp)) {
                        item {
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text(active.name,fontSize=21.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis)
                                TextButton(onClick={tab=Tab.CHALLENGES}) { Text("Switch");Spacer(Modifier.width(2.dp));Symbol(Glyph.CHEVRON,Accent,Modifier.size(16.dp)) }
                            }
                            Spacer(Modifier.height(8.dp));ProgressCard(active)
                        }
                        item { RollCard(active,today,model.busy,onRoll={model.mutate { s->s.update(active.roll(LocalDate.now())) }},onStrike={strike=true}) }
                        item {
                            Surface(onClick={board=true},shape=RoundedCornerShape(18.dp),color=Panel,border=BorderStroke(1.dp,Line)) {
                                Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically) {
                                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(AccentSoft),contentAlignment=Alignment.Center) { Symbol(Glyph.GRID,Accent,Modifier.size(22.dp)) }
                                    Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text("Savings board",fontWeight=FontWeight.SemiBold);Text("${active.remaining} amounts available",color=Muted,fontSize=12.sp)}
                                    Symbol(Glyph.CHEVRON,Muted,Modifier.size(20.dp))
                                }
                            }
                            if(active.deposits.isNotEmpty()) TextButton(onClick={undo=active.deposits.last()},enabled=!model.busy){Symbol(Glyph.UNDO,Accent,Modifier.size(19.dp));Spacer(Modifier.width(6.dp));Text("Undo last strike")}
                        }
                    }
                }
                Tab.CHALLENGES -> {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        Text("Your challenges",fontSize=24.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
                        Button(onClick={create=true},enabled=!model.busy,shape=RoundedCornerShape(14.dp)) { Symbol(Glyph.PLUS,Color.White,Modifier.size(18.dp));Spacer(Modifier.width(5.dp));Text("New") }
                    }
                    Spacer(Modifier.height(14.dp))
                    LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=12.dp)) {
                        items(model.state.challenges,key={it.id}) { c->
                            Surface(onClick={model.mutate{it.copy(selected=c.id)};tab=Tab.HOME},enabled=!model.busy,shape=RoundedCornerShape(20.dp),color=Panel,border=BorderStroke(1.dp,if(active?.id==c.id) Accent else Line)) {
                                Column(Modifier.fillMaxWidth().padding(17.dp)) {
                                    Row(verticalAlignment=Alignment.CenterVertically) {
                                        Text(c.name,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                                        if(active?.id==c.id) Text("Active",color=Accent,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
                                    }
                                    Spacer(Modifier.height(12.dp));Text("${money(c.saved)} / ${money(c.target)}",fontSize=19.sp,fontWeight=FontWeight.Bold)
                                    Spacer(Modifier.height(10.dp));LinearProgressIndicator(progress={c.saved.toFloat()/c.target},modifier=Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(20.dp)),color=Accent,trackColor=AccentSoft)
                                    Spacer(Modifier.height(8.dp));Text("${c.deposits.size} / ${c.count} deposits",color=Muted,fontSize=12.sp)
                                }
                            }
                        }
                    }
                }
                Tab.HISTORY -> {
                    Text("Deposit history",fontSize=24.sp,fontWeight=FontWeight.Bold)
                    Text(active?.name ?: "Choose a challenge",color=Muted,fontSize=14.sp)
                    Spacer(Modifier.height(15.dp))
                    if(active==null || active.deposits.isEmpty()) Text("No deposits recorded yet.",color=Muted)
                    else LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp),contentPadding=PaddingValues(bottom=12.dp)) {
                        items(active.deposits.asReversed(),key={it.number}) { d->
                            Surface(shape=RoundedCornerShape(16.dp),color=Panel,border=BorderStroke(1.dp,Line)) {
                                Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
                                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(SavedSoft),contentAlignment=Alignment.Center) { Symbol(Glyph.CHECK,Saved,Modifier.size(22.dp)) }
                                    Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)) {
                                        Text("+${money(active.amount(d.number))}",color=Saved,fontSize=20.sp,fontWeight=FontWeight.Bold)
                                        Text(Instant.ofEpochMilli(d.timestamp).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm")),color=Muted,fontSize=12.sp)
                                    }
                                    TextButton(onClick={undo=d},enabled=!model.busy){Text("Undo")}
                                }
                            }
                        }
                    }
                }
                Tab.SETTINGS -> LazyColumn(verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(bottom=14.dp)) {
                    item {
                        Text("Privacy & security",fontSize=23.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(12.dp))
                        Surface(shape=RoundedCornerShape(20.dp),color=Panel,border=BorderStroke(1.dp,Line)) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) { Text("Biometric unlock",fontWeight=FontWeight.SemiBold);Text(if(biometricAvailable)"Use your enrolled biometric" else "Enroll biometrics in Android settings",color=Muted,fontSize=12.sp) }
                                    Switch(checked=model.biometrics,onCheckedChange=model::updateBiometricPreference,enabled=!model.busy && biometricAvailable)
                                }
                                HorizontalDivider(color=Line);TextButton(onClick={changePin=true},enabled=!model.busy){Text("Change PIN")}
                                HorizontalDivider(color=Line);TextButton(onClick={model.lock()}){Text("Lock now")}
                            }
                        }
                    }
                    item {
                        Text("About Save365",fontSize=20.sp,fontWeight=FontWeight.Bold)
                        Spacer(Modifier.height(6.dp));Text("0.2.0-alpha · Offline-first. Save365 records transfers you make manually; it cannot access your bank.",color=Muted)
                        Spacer(Modifier.height(6.dp));Text("Your records are encrypted on this device. Backup and restore are not available in this preview; uninstalling may permanently erase your records.",color=Muted)
                    }
                }
            }
        }
    }
    if(create) CreateChallengeDialog(onDismiss={create=false},onCreate={c->model.mutate{it.add(c)};create=false;tab=Tab.HOME},busy=model.busy)
    if(strike && active?.current!=null) AlertDialog(onDismissRequest={strike=false},
        title={Text("Confirm deposit")},text={Text("Have you transferred ${money(active.amount(active.current))} to your savings account?")},
        confirmButton={Button(onClick={model.mutate{it.update(active.strike(System.currentTimeMillis()))};strike=false},enabled=!model.busy){Text("Yes, strike")}},
        dismissButton={TextButton(onClick={strike=false}){Text("Cancel")}})
    undo?.let{d->if(active!=null) AlertDialog(onDismissRequest={undo=null},title={Text("Undo ${money(active.amount(d.number))}?")},
        text={Text("This returns the number to the pool and changes only your app records, not your bank balance.")},
        confirmButton={Button(onClick={model.mutate{it.update(active.undo(d.number))};undo=null},enabled=!model.busy){Text("Undo strike")}},
        dismissButton={TextButton(onClick={undo=null}){Text("Cancel")}})}
    if(changePin) {
        var old by remember{mutableStateOf("")};var next by remember{mutableStateOf("")};var confirm by remember{mutableStateOf("")}
        AlertDialog(onDismissRequest={if(!model.busy)changePin=false},title={Text("Change PIN")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            PinField(old,{old=it},"Current PIN");PinField(next,{next=it},"New PIN");PinField(confirm,{confirm=it},"Confirm new PIN")
        }},confirmButton={Button(onClick={model.changePin(old,next,confirm){changePin=false}},enabled=!model.busy && old.length==6 && next.length==6 && confirm.length==6){Text("Save PIN")}},
        dismissButton={TextButton(onClick={changePin=false},enabled=!model.busy){Text("Cancel")}})
    }
}
@Composable
private fun ProgressCard(c: Challenge) {
    val percent=(c.saved.toDouble()/c.target*100).toInt()
    Surface(shape=RoundedCornerShape(24.dp),color=Dark,contentColor=Color.White) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Total saved",color=Color(0xFFC7CEE4),modifier=Modifier.weight(1f),fontSize=14.sp)
                Surface(color=Color(0xFF37415F),shape=RoundedCornerShape(9.dp)) { Text("$percent%",color=Color(0xFFDBD6FF),fontSize=13.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(horizontal=10.dp,vertical=5.dp)) }
            }
            Spacer(Modifier.height(8.dp));Text(money(c.saved),fontSize=36.sp,fontWeight=FontWeight.Bold,color=Color.White,maxLines=2)
            Text("Goal ${money(c.target)}",color=Color(0xFFC7CEE4),fontSize=13.sp)
            Spacer(Modifier.height(18.dp))
            LinearProgressIndicator(progress={c.saved.toFloat()/c.target},modifier=Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(9.dp)),color=Color(0xFFB5A9FF),trackColor=Color(0xFF424C6B))
            Spacer(Modifier.height(13.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f)){Text("Deposits",fontSize=11.sp,color=Color(0xFFC7CEE4));Text("${c.deposits.size} / ${c.count}",fontWeight=FontWeight.SemiBold,color=Color.White)}
                Column(Modifier.weight(1f)){Text("Remaining",fontSize=11.sp,color=Color(0xFFC7CEE4));Text(money(c.target-c.saved),fontWeight=FontWeight.SemiBold,color=Color.White)}
            }
        }
    }
}
@Composable
private fun RollCard(c:Challenge,day:LocalDate,busy:Boolean,onRoll:()->Unit,onStrike:()->Unit) {
    val left=10-c.usedToday(day)
    val canRoll=!busy && c.remaining>0 && (c.current==null || (c.remaining>1 && left>0))
    val angle=remember{Animatable(0f)}
    var previous by remember(c.id){mutableStateOf(c.current)}
    LaunchedEffect(c.current,c.id) {
        if(previous!=c.current && c.current!=null){angle.snapTo(0f);angle.animateTo(360f,tween(330))}
        else angle.snapTo(0f)
        previous=c.current
    }
    Surface(shape=RoundedCornerShape(24.dp),color=Panel,border=BorderStroke(1.dp,Line)) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Next deposit",fontSize=17.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                Surface(color=AccentSoft,shape=RoundedCornerShape(10.dp)){Text("$left / 10 rerolls",color=Accent,fontSize=12.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(horizontal=9.dp,vertical=5.dp))}
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Surface(onClick=onRoll,enabled=canRoll,color=if(canRoll) Accent else Line,
                        shape=RoundedCornerShape(24.dp),modifier=Modifier.size(96.dp).semantics{contentDescription=if(c.current==null)"Roll dice to generate amount" else "Roll dice again"}) {
                        Box(contentAlignment=Alignment.Center) {
                            DiceFace(Modifier.size(56.dp).graphicsLayer{rotationZ=angle.value},face=if(c.current==null)5 else (c.current-1)%6+1)
                        }
                    }
                    Spacer(Modifier.height(6.dp));Text(if(c.current==null)"Roll dice" else "Roll again",fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=if(canRoll)Accent else Muted)
                }
                Column(Modifier.weight(1f)) {
                    Text(if(c.remaining==0)"Completed" else if(c.current==null)"Tap the dice" else "Transfer this amount",color=Muted,fontSize=12.sp)
                    val size=if((c.current?.let{money(c.amount(it))}?: "").length>8)28.sp else 39.sp
                    Text(c.current?.let{money(c.amount(it))}?: "₹ —",fontSize=size,fontWeight=FontWeight.Bold,color=Ink,maxLines=2)
                    if(c.current!=null && left==0) Text("Rerolls reset tomorrow",fontSize=11.sp,color=Muted)
                }
            }
            Spacer(Modifier.height(17.dp))
            Button(onClick=onStrike,enabled=!busy && c.current!=null,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth().height(50.dp)) {
                Symbol(Glyph.CHECK,if(!busy && c.current!=null)Color.White else Muted,Modifier.size(20.dp));Spacer(Modifier.width(8.dp));Text("Strike · mark as saved")
            }
            Spacer(Modifier.height(8.dp));Text("Strike after transferring the money.",color=Muted,fontSize=12.sp,textAlign=TextAlign.Center,modifier=Modifier.fillMaxWidth())
        }
    }
}
@Composable
private fun SavingsBoard(c:Challenge, modifier:Modifier=Modifier) {
    val statuses=remember(c.id,c.deposits,c.count) { BooleanArray(c.count+1).also{a->c.deposits.forEach{a[it.number]=true}} }
    val labels=remember(c.count,c.multiplier){List(c.count){c.amount(it+1).toString()}}
    val listState=rememberLazyListState()
    Column(modifier.fillMaxWidth()) {
        Text(c.name,fontSize=17.sp,fontWeight=FontWeight.SemiBold,maxLines=2)
        Text("${c.deposits.size} of ${c.count} saved · ${money(c.saved)}",color=Muted,fontSize=13.sp)
        Spacer(Modifier.height(12.dp));Row(horizontalArrangement=Arrangement.spacedBy(13.dp),verticalAlignment=Alignment.CenterVertically) {
            Legend("Saved",SavedSoft);Legend("Available",Panel);Legend("Selected",AccentSoft)
        }
        Spacer(Modifier.height(12.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val columns=(maxWidth.value/56f).toInt().coerceIn(3,9)
            val rows=(c.count+columns-1)/columns
            LazyColumn(state=listState,verticalArrangement=Arrangement.spacedBy(6.dp),contentPadding=PaddingValues(bottom=16.dp)) {
                items(rows,key={it}) { row ->
                    val start=row*columns+1
                    val end=minOf(c.count,start+columns-1)
                    BoardRow(start,end,columns,labels,statuses,c.current)
                }
            }
        }
    }
}
@Composable
private fun Legend(label:String,bg:Color) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(bg))
        Text(label,fontSize=11.sp,color=Muted)
    }
}
@Composable
private fun BoardRow(start:Int,end:Int,columns:Int,labels:List<String>,statuses:BooleanArray,selected:Int?) {
    val paint=remember { Paint(Paint.ANTI_ALIAS_FLAG).apply{typeface=Typeface.create(Typeface.DEFAULT,Typeface.NORMAL);textAlign=Paint.Align.CENTER} }
    val description=remember(start,end,labels,statuses,selected) {
        (start..end).joinToString(", "){n->"${labels[n-1]} ${if(statuses[n])"saved" else if(n==selected)"selected" else "available"}"}
    }
    Canvas(Modifier.fillMaxWidth().height(40.dp).semantics{contentDescription=description}) {
        val gap=6.dp.toPx()
        val cell=(size.width-gap*(columns-1))/columns
        val corner=CornerRadius(10.dp.toPx())
        for(n in start..end) {
            val x=(n-start)*(cell+gap)
            val saved=statuses[n]
            val chosen=n==selected
            val bg=if(saved)SavedSoft else if(chosen)AccentSoft else Panel
            val fg=if(saved)Saved else if(chosen)Accent else Ink
            drawRoundRect(bg,Offset(x,0f),Size(cell,size.height),corner)
            if(chosen)drawRoundRect(Accent,Offset(x+1f,1f),Size(cell-2f,size.height-2f),corner,style=Stroke(1.5.dp.toPx()))
            paint.color=fg.toArgb()
            paint.textSize=13.sp.toPx()
            val text=labels[n-1]
            val width=paint.measureText(text)
            if(width>cell-7.dp.toPx())paint.textSize*=((cell-7.dp.toPx())/width).coerceAtLeast(.5f)
            val textY=size.height/2f-(paint.ascent()+paint.descent())/2f
            drawIntoCanvas{canvas->canvas.nativeCanvas.drawText(text,x+cell/2f,textY,paint)}
        }
    }
}
@Composable
private fun CreateChallengeDialog(onDismiss:()->Unit,onCreate:(Challenge)->Unit,busy:Boolean) {
    var name by remember{mutableStateOf("365-day savings")};var count by remember{mutableStateOf("365")};var multiplier by remember{mutableStateOf("1")}
    val n=count.toIntOrNull();val m=multiplier.toIntOrNull()
    val valid=name.isNotBlank() && n!=null && n in 1..3650 && m!=null && m in 1..10000
    AlertDialog(onDismissRequest=onDismiss,title={Text("New challenge")},text={
        Column(verticalArrangement=Arrangement.spacedBy(9.dp)) {
            OutlinedTextField(name,{name=it.take(60)},label={Text("Challenge name")},singleLine=true)
            OutlinedTextField(count,{count=it.filter(Char::isDigit).take(4)},label={Text("Unique deposits (1–3650)")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(multiplier,{multiplier=it.filter(Char::isDigit).take(5)},label={Text("Multiplier (1–10000)")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            if(valid){val c=n!!.toLong();val f=m!!.toLong();Text("Goal ${money(c*(c+1)/2*f)}",color=Accent,fontSize=23.sp,fontWeight=FontWeight.Bold);Text("Deposits: ${money(f)} to ${money(c*f)}",color=Muted)}
        }
    },confirmButton={Button(onClick={onCreate(Challenge(name=name.trim(),count=n!!,multiplier=m!!))},enabled=valid && !busy){Text("Create")}},dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}
