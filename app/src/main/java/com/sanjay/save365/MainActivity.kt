package com.sanjay.save365

import android.app.Application
import android.app.TimePickerDialog
import android.content.Intent
import android.provider.Settings
import androidx.activity.enableEdgeToEdge
import android.Manifest
import android.os.Build
import android.net.Uri
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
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
import androidx.compose.ui.semantics.selected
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
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val BrandCharcoal=Color(0xFF191A21)
internal val BrandLime=Color(0xFFD0FB39)
internal val BrandOnDark=Color(0xFFF4F6EE)
internal val BrandMutedOnDark=Color(0xFFBFC4B6)
internal val BrandCardTrack=Color(0xFF42473D)
private data class Palette(val accent:Color,val accentSoft:Color,val ink:Color,val base:Color,val panel:Color,
    val muted:Color,val line:Color,val card:Color,val saved:Color,val savedSoft:Color,val onAccent:Color)
private val LightPalette=Palette(Color(0xFF465C00),Color(0xFFE9F5BE),BrandCharcoal,Color(0xFFF5F6F1),Color.White,
    Color(0xFF5B6356),Color(0xFFDCE0D5),BrandCharcoal,Color(0xFF3E5C11),Color(0xFFE3F1CA),Color.White)
private val DarkPalette=Palette(BrandLime,Color(0xFF303A1D),BrandOnDark,Color(0xFF111215),Color(0xFF1D1F23),
    Color(0xFFAEB5A7),Color(0xFF383D36),BrandCharcoal,Color(0xFFB8E854),Color(0xFF29381D),BrandCharcoal)
private val LocalPalette=staticCompositionLocalOf{LightPalette}
internal fun money(n:Long)="₹"+NumberFormat.getIntegerInstance(Locale("en","IN")).format(n)
@Composable
internal fun brandButtonColors()=ButtonDefaults.buttonColors(containerColor=BrandLime,contentColor=BrandCharcoal)
private fun paletteColors(p:Palette,dark:Boolean)=if(dark) darkColorScheme(
    primary=p.accent,onPrimary=p.onAccent,primaryContainer=p.accentSoft,onPrimaryContainer=p.accent,
    secondary=p.saved,onSecondary=BrandCharcoal,secondaryContainer=p.savedSoft,onSecondaryContainer=p.saved,
    tertiary=p.accent,onTertiary=BrandCharcoal,tertiaryContainer=p.accentSoft,onTertiaryContainer=p.accent,
    background=p.base,onBackground=p.ink,surface=p.panel,onSurface=p.ink,onSurfaceVariant=p.muted,surfaceVariant=p.base,
    surfaceTint=Color(0xFF747D5F),outline=Color(0xFF747C6E),outlineVariant=p.line,
    inverseSurface=Color(0xFFF2F4ED),inverseOnSurface=BrandCharcoal,inversePrimary=Color(0xFF465C00),
    surfaceDim=p.base,surfaceBright=Color(0xFF373A3D),surfaceContainerLowest=Color(0xFF0E1012),
    surfaceContainerLow=p.base,surfaceContainer=p.panel,surfaceContainerHigh=Color(0xFF282B2D),surfaceContainerHighest=Color(0xFF313532))
else lightColorScheme(
    primary=p.accent,onPrimary=p.onAccent,primaryContainer=p.accentSoft,onPrimaryContainer=p.accent,
    secondary=p.saved,onSecondary=Color.White,secondaryContainer=p.savedSoft,onSecondaryContainer=p.saved,
    tertiary=p.accent,onTertiary=Color.White,tertiaryContainer=p.accentSoft,onTertiaryContainer=p.accent,
    background=p.base,onBackground=p.ink,surface=p.panel,onSurface=p.ink,onSurfaceVariant=p.muted,surfaceVariant=p.base,
    surfaceTint=Color(0xFF687D36),outline=Color(0xFF788271),outlineVariant=p.line,
    inverseSurface=BrandCharcoal,inverseOnSurface=BrandOnDark,inversePrimary=BrandLime,
    surfaceDim=Color(0xFFE1E4DC),surfaceBright=Color.White,surfaceContainerLowest=Color.White,
    surfaceContainerLow=Color(0xFFFAFBF7),surfaceContainer=p.base,surfaceContainerHigh=Color(0xFFEAEEE5),surfaceContainerHighest=Color(0xFFE2E6DD),
    error=Color(0xFFB42338))

enum class DocumentKind { BACKUP, RESTORE, VERIFY_BACKUP, CSV, JSON }
data class PendingDocument(val kind:DocumentKind,val uri:Uri)

class SavingsModel(application: Application) : AndroidViewModel(application) {
    private val store = VaultStore(application)
    private val pins = PinLock(application)
    private val prefs = AppPreferences(application)
    var darkTheme by mutableStateOf(prefs.darkTheme);private set
    var allowScreenCapture by mutableStateOf(prefs.allowScreenCapture);private set
    var reminderEnabled by mutableStateOf(prefs.reminderEnabled);private set
    var reminderHour by mutableIntStateOf(prefs.reminderHour);private set
    var reminderMinute by mutableIntStateOf(prefs.reminderMinute);private set
    var weeklyReminderEnabled by mutableStateOf(prefs.weeklyReminderEnabled);private set
    var weeklyReminderHour by mutableIntStateOf(prefs.weeklyReminderHour);private set
    var weeklyReminderMinute by mutableIntStateOf(prefs.weeklyReminderMinute);private set
    var weeklyReminderDay by mutableStateOf(prefs.weeklyReminderDay);private set
    var pendingDocument by mutableStateOf<PendingDocument?>(null);private set
    var restoreCandidate by mutableStateOf<SavingsState?>(null);private set
    var backupVerificationSucceeded by mutableStateOf(false);private set
    var lastVerifiedExport by mutableLongStateOf(prefs.lastVerifiedExport);private set
    var notice by mutableStateOf("");private set
    var celebration by mutableStateOf<MilestoneCelebration?>(null);private set
    fun dismissCelebration(){celebration=null}
    fun clearNotice(){notice=""}
    fun showClosedNotice(){notice="Challenge closed. View it under Challenges, or start a new one."}
    fun updateDark(value:Boolean){if(!locked){prefs.darkTheme=value;darkTheme=value}}
    fun updateScreenCapture(value:Boolean){
        if(!locked && !busy){prefs.allowScreenCapture=value;allowScreenCapture=value}
    }
    fun updateReminder(mode:ChallengeMode,value:Boolean) {
        if(value && !ReminderSchedule.canNotify(getApplication())) {
            error="Allow notifications in Android settings to enable reminders.";return
        }
        if(mode==ChallengeMode.WEEKLY){prefs.weeklyReminderEnabled=value;weeklyReminderEnabled=value}
        else {prefs.reminderEnabled=value;reminderEnabled=value}
        ReminderSchedule.schedule(getApplication(),mode)
    }
    fun reminderPermissionDenied(mode:ChallengeMode) {
        updateReminder(mode,false)
        notice="Notifications are off. You can still save and track progress. Enable notifications in Android settings to use reminders."
    }
    fun updateReminderTime(mode:ChallengeMode,h:Int,m:Int) {
        if(locked)return
        if(mode==ChallengeMode.WEEKLY){
            prefs.setWeeklyTime(h,m);weeklyReminderHour=h;weeklyReminderMinute=m
            if(weeklyReminderEnabled)ReminderSchedule.schedule(getApplication(),mode)
        } else {
            prefs.setTime(h,m);reminderHour=h;reminderMinute=m
            if(reminderEnabled)ReminderSchedule.schedule(getApplication(),mode)
        }
    }
    fun updateWeeklyReminderDay(day:DayOfWeek){
        if(locked)return
        prefs.setWeeklyDay(day);weeklyReminderDay=day
        if(weeklyReminderEnabled)ReminderSchedule.schedule(getApplication(),ChallengeMode.WEEKLY)
    }
    fun receiveDocument(kind:DocumentKind,uri:Uri?){if(uri!=null)pendingDocument=PendingDocument(kind,uri)}
    fun cancelDocument(){pendingDocument=null;restoreCandidate=null;backupVerificationSucceeded=false}
    fun processDocument(password: String = "") {
        val doc=pendingDocument?:return
        val verifyOnly=doc.kind==DocumentKind.VERIFY_BACKUP
        // Proof that a supplied backup is readable is not proof of ownership of
        // the device vault. This operation may run locked but never reads or writes it.
        if(busy || (!verifyOnly && (locked || !loaded)))return
        val generation=lockGeneration
        val snapshot=if(verifyOnly)null else state
        pendingDocument=null
        busy=true;error=""
        viewModelScope.launch {
            val pass=password.toCharArray()
            try {
                val restored=withContext(Dispatchers.IO) {
                    val resolver=getApplication<Application>().contentResolver
                    when(doc.kind) {
                        DocumentKind.RESTORE, DocumentKind.VERIFY_BACKUP -> {
                            val bytes=resolver.openInputStream(doc.uri)?.use(BackupRecords::readBounded)
                                ?:kotlin.error("Could not open backup")
                            try {
                                if(verifyOnly){BackupRecords.verify(bytes,pass);null}
                                else BackupRecords.decode(bytes,pass)
                            }finally{bytes.fill(0)}
                        }
                        else -> {
                            val data=checkNotNull(snapshot)
                            val raw=when(doc.kind) {
                                DocumentKind.CSV -> StateJson.csv(data).toByteArray(Charsets.UTF_8)
                                DocumentKind.JSON -> StateJson.encode(data).toByteArray(Charsets.UTF_8)
                                DocumentKind.BACKUP -> {
                                    val clear=StateJson.encode(data).toByteArray(Charsets.UTF_8)
                                    try{PortableBackup.encrypt(clear,pass)}finally{clear.fill(0)}
                                }
                                else -> kotlin.error("Unsupported format")
                            }
                            try {
                                resolver.openOutputStream(doc.uri,"wt")?.use{it.write(raw)}?:kotlin.error("Could not open file")
                                if(doc.kind==DocumentKind.BACKUP) {
                                    val readBack=resolver.openInputStream(doc.uri)?.use(BackupRecords::readBounded)
                                        ?:kotlin.error("Could not verify the written backup")
                                    try {
                                        require(java.security.MessageDigest.isEqual(raw,readBack)){"Backup bytes changed"}
                                        check(BackupRecords.decode(readBack,pass)==data){"Backup records changed"}
                                    } finally { readBack.fill(0) }
                                }
                            } finally { raw.fill(0) }
                            null
                        }
                    }
                }
                if(doc.kind==DocumentKind.BACKUP){
                    val at=System.currentTimeMillis()
                    prefs.lastVerifiedExport=at;lastVerifiedExport=at
                }
                if(generation==lockGeneration && (verifyOnly || !locked)) {
                    when {
                        verifyOnly -> backupVerificationSucceeded=true
                        restored!=null -> restoreCandidate=restored
                        doc.kind==DocumentKind.BACKUP -> notice="Encrypted backup saved and verified."
                        else -> notice="Export saved."
                    }
                }
            } catch(_:Exception) {
                if(generation==lockGeneration && (verifyOnly || !locked))error=when(doc.kind){
                    DocumentKind.RESTORE,DocumentKind.VERIFY_BACKUP -> "Backup could not be verified. Check the password and file. No records were changed."
                    DocumentKind.BACKUP -> "Could not save and verify the backup. Choose another location or retry. Existing savings are unchanged."
                    else -> "Could not save the file. Please try again."
                }
            } finally{pass.fill('\u0000');busy=false}
        }
    }
    fun restoreConfirmed() {
        val candidate=restoreCandidate?:return
        if(locked || busy || !loaded)return
        restoreCandidate=null;busy=true;error=""
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO){store.save(candidate)}
                state=candidate;notice="Backup restored."
            }catch(_:Exception){error="Restore failed. Existing records were not replaced."}
            finally{busy=false}
        }
    }
    var configured by mutableStateOf(pins.configured); private set
    var locked by mutableStateOf(true); private set
    var state by mutableStateOf(SavingsState()); private set
    var loaded by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf(""); private set
    var biometrics by mutableStateOf(pins.useBiometrics); private set
    private var lockGeneration = 0
    fun lock() { lockGeneration++; locked = true; error = ""; notice = ""; celebration=null; restoreCandidate = null; pendingDocument=null; backupVerificationSucceeded=false }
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
    fun strikeChallenge(id:String) {
        if(locked || busy || !loaded)return
        val challenge=state.challenges.firstOrNull{it.id==id}?:return
        val result=challenge.strikeWithMilestones(System.currentTimeMillis())
        if(result.challenge==challenge)return
        val generation=lockGeneration
        mutate(onCommitted={
            if(!locked && generation==lockGeneration && result.newMilestones.isNotEmpty())
                celebration=MilestoneCelebration(result.challenge.name,result.challenge.saved,result.newMilestones)
        }){it.update(result.challenge)}
    }
    fun mutate(onCommitted:(()->Unit)?=null,transform: (SavingsState)->SavingsState) {
        if (locked || busy || !loaded) return
        val next = try { transform(state) } catch (_: IllegalArgumentException) { error = "Invalid challenge details."; return }
        if (next == state) return
        if(next.challenges.size > 500){error="Maximum 500 challenges.";return}
        busy = true; error = ""
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { store.save(next) }
                state = next
                onCommitted?.invoke()
            } catch (_: Exception) { error = "Could not save the change. Please try again." }
            finally { busy = false }
        }
    }
}
class MainActivity : FragmentActivity() {
    private val model: SavingsModel by viewModels()
    private var foreground=false
    private fun updateScreenProtection(locked:Boolean=model.locked, allowed:Boolean=model.allowScreenCapture) {
        if(shouldProtectScreen(locked,allowed,foreground))
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    private val backupPicker=registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){model.receiveDocument(DocumentKind.BACKUP,it)}
    private val restorePicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){model.receiveDocument(DocumentKind.RESTORE,it)}
    private val verifyPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){model.receiveDocument(DocumentKind.VERIFY_BACKUP,it)}
    private val csvPicker=registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){model.receiveDocument(DocumentKind.CSV,it)}
    private val jsonPicker=registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")){model.receiveDocument(DocumentKind.JSON,it)}
    private var requestingReminderMode=ChallengeMode.DAILY
    private var permissionRationaleMode by mutableStateOf<ChallengeMode?>(null)
    private val notifyPermission=registerForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        if(granted && ReminderSchedule.canNotify(this)) model.updateReminder(requestingReminderMode,true)
        else model.reminderPermissionDenied(requestingReminderMode)
    }
    private fun notificationPermissionAction(): ReminderPermissionAction {
        val runtimePermissionMissing=Build.VERSION.SDK_INT>=33 &&
            ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED
        return reminderPermissionAction(
            notificationsAllowed=ReminderSchedule.canNotify(this),
            runtimePermissionMissing=runtimePermissionMissing,
            requestedBefore=AppPreferences(this).notificationPermissionRequested,
            canRequestAgain=runtimePermissionMissing && shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        )
    }
    private fun openNotificationSettings() {
        // Only the system settings screen is opened; no data leaves the app.
        runCatching { startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE,packageName)) }
            .onFailure { model.reminderPermissionDenied(requestingReminderMode) }
    }
    private fun continueReminderPermission(mode:ChallengeMode) {
        permissionRationaleMode=null
        if(model.locked)return
        requestingReminderMode=mode
        when(notificationPermissionAction()) {
            ReminderPermissionAction.ENABLE -> model.updateReminder(mode,true)
            ReminderPermissionAction.REQUEST -> {
                AppPreferences(this).notificationPermissionRequested=true
                notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            ReminderPermissionAction.SETTINGS -> openNotificationSettings()
        }
    }
    private fun pickDocument(kind:DocumentKind) {
        val date=LocalDate.now().toString()
        when(kind){
            DocumentKind.BACKUP->backupPicker.launch("Save365-$date.s365")
            DocumentKind.RESTORE->restorePicker.launch(arrayOf("*/*"))
            DocumentKind.VERIFY_BACKUP->verifyPicker.launch(arrayOf("*/*"))
            DocumentKind.CSV->csvPicker.launch("Save365-deposits-$date.csv")
            DocumentKind.JSON->jsonPicker.launch("Save365-data-$date.json")
        }
    }
    private fun enableReminder(mode:ChallengeMode,enabled:Boolean) {
        if(!enabled || notificationPermissionAction()==ReminderPermissionAction.ENABLE)
            model.updateReminder(mode,enabled)
        else showPermissionRationale(mode)
    }
    private fun showPermissionRationale(mode:ChallengeMode) { permissionRationaleMode=mode }
    private fun selectTime(mode:ChallengeMode) {
        val weekly=mode==ChallengeMode.WEEKLY
        val dialog=TimePickerDialog(this,if(model.darkTheme)R.style.Save365TimePickerDark else R.style.Save365TimePickerLight,
            {_,h,m->model.updateReminderTime(mode,h,m)},if(weekly)model.weeklyReminderHour else model.reminderHour,
            if(weekly)model.weeklyReminderMinute else model.reminderMinute,true)
        if(shouldProtectScreen(model.locked,model.allowScreenCapture,foreground))
            dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        dialog.show()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestingReminderMode=savedInstanceState?.getString("reminderPermissionMode")?.let {
            runCatching{ChallengeMode.valueOf(it)}.getOrNull()
        } ?: ChallengeMode.DAILY
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        // Keep recent-task thumbnails private independently of foreground screenshots.
        if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false)
        setContent {
            val dark=model.darkTheme
            val locked=model.locked
            val allowCapture=model.allowScreenCapture
            val p=if(dark)DarkPalette else LightPalette
            SideEffect {
                updateScreenProtection(locked,allowCapture)
                WindowCompat.getInsetsController(window,window.decorView).apply {
                    isAppearanceLightStatusBars=!dark;isAppearanceLightNavigationBars=!dark
                }
            }
            CompositionLocalProvider(LocalPalette provides p) {
                MaterialTheme(colorScheme=paletteColors(p,dark)) {
                    Surface(Modifier.fillMaxSize(),color=p.base) {
                        if(model.locked)LockScreen(model,biometricAvailable(),::promptBiometric,onVerifyBackup={pickDocument(DocumentKind.VERIFY_BACKUP)})
                        else {
                            SavingsApp(model,biometricAvailable(),::pickDocument,::enableReminder,::selectTime)
                        }
                        if(!locked) permissionRationaleMode?.let { mode ->
                            ReminderPermissionRationale(mode,notificationPermissionAction(),
                                onContinue={continueReminderPermission(mode)},onDismiss={permissionRationaleMode=null})
                        }
                        FileDialogs(model)
                    }
                }
            }
        }
    }
    override fun onSaveInstanceState(outState:Bundle) {
        outState.putString("reminderPermissionMode",requestingReminderMode.name)
        super.onSaveInstanceState(outState)
    }
    override fun onResume() {
        super.onResume()
        foreground=true
        updateScreenProtection()
    }
    override fun onPause() {
        foreground=false
        // Reapply protection synchronously before leaving the foreground.
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        super.onPause()
    }
    override fun onStop() {
        permissionRationaleMode=null
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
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
internal enum class Glyph { HOME, STACK, HISTORY, SETTINGS, LOCK, GRID, CHECK, BACK, PLUS, UNDO, CHEVRON, FINGERPRINT, TRASH, INSIGHTS, TROPHY, MORE }
@Composable
internal fun Symbol(glyph: Glyph, tint: Color? = null, modifier: Modifier = Modifier.size(24.dp)) {
    val p=LocalPalette.current
    val shade=tint?:p.ink
    Canvas(modifier) {
        val unit = size.minDimension / 24f
        scale(unit, unit, Offset.Zero) {
            val pen = 1.8f
            fun line(x: Float, y: Float, x2: Float, y2: Float) =
                drawLine(shade, Offset(x,y), Offset(x2,y2), pen, cap = StrokeCap.Round)
            fun rect(x: Float,y: Float,w: Float,h: Float,r: Float=2f) =
                drawRoundRect(shade, Offset(x,y), Size(w,h), CornerRadius(r), style=Stroke(pen))
            when(glyph) {
                Glyph.HOME -> {
                    val roof = Path().apply { moveTo(3f,11f); lineTo(12f,3f); lineTo(21f,11f); lineTo(19f,11f); lineTo(19f,21f); lineTo(5f,21f); lineTo(5f,11f); close() }
                    drawPath(roof,shade,style=Stroke(pen)); line(9f,21f,9f,15f); line(9f,15f,15f,15f); line(15f,15f,15f,21f)
                }
                Glyph.STACK -> { rect(4f,5f,16f,5f); rect(4f,14f,16f,5f) }
                Glyph.HISTORY -> {
                    drawCircle(shade,8.5f,Offset(12f,12f),style=Stroke(pen)); line(12f,7f,12f,12f); line(12f,12f,16f,14f)
                }
                Glyph.SETTINGS -> {
                    drawCircle(shade,7.8f,Offset(12f,12f),style=Stroke(pen)); drawCircle(shade,3f,Offset(12f,12f),style=Stroke(pen))
                    repeat(8) { i ->
                        val a=i*Math.PI/4
                        line(12f+(8*kotlin.math.cos(a)).toFloat(),12f+(8*kotlin.math.sin(a)).toFloat(),12f+(10.5*kotlin.math.cos(a)).toFloat(),12f+(10.5*kotlin.math.sin(a)).toFloat())
                    }
                }
                Glyph.LOCK -> { rect(5f,10f,14f,11f,2.5f); drawArc(shade,180f,180f,false,Offset(8f,3f),Size(8f,10f),style=Stroke(pen)); drawCircle(shade,1.6f,Offset(12f,15.5f)) }
                Glyph.FINGERPRINT -> {
                    val ridge=Stroke(1.55f,cap=StrokeCap.Round)
                    fun trace(block:Path.()->Unit){drawPath(Path().apply(block),shade,style=ridge)}
                    trace { moveTo(3.4f,11.3f);cubicTo(2.5f,4.3f,8.4f,1.6f,12f,1.9f);cubicTo(18f,1.6f,22.2f,6.3f,20.7f,13.7f) }
                    trace { moveTo(6.4f,16.5f);cubicTo(7.8f,13.5f,4.9f,10.3f,7.5f,6.5f);cubicTo(10f,3.1f,16.7f,4.2f,17.5f,9.9f);cubicTo(18.1f,13.4f,17.1f,17.2f,15.5f,20.9f) }
                    trace { moveTo(9.5f,20.7f);cubicTo(12.5f,16.4f,9.4f,12.9f,10.3f,9.3f);cubicTo(10.9f,7.1f,14.1f,7.1f,14.5f,10.1f);cubicTo(15f,13.6f,13.7f,18.2f,12.3f,22f) }
                    trace { moveTo(3.8f,14.4f);cubicTo(4.3f,16.1f,4.6f,17.6f,4f,19.1f) }
                    trace { moveTo(20.1f,16.5f);cubicTo(19.7f,18.3f,19.3f,19.6f,18.6f,21f) }
                }
                Glyph.GRID -> { for (r in 0..1) for(c in 0..1) rect(4f+c*9f,4f+r*9f,7f,7f,1.5f) }
                Glyph.CHECK -> { line(5f,12f,10f,17f); line(10f,17f,19f,7f) }
                Glyph.BACK -> { line(18f,12f,5f,12f); line(5f,12f,11f,6f); line(5f,12f,11f,18f) }
                Glyph.PLUS -> { line(12f,5f,12f,19f); line(5f,12f,19f,12f) }
                Glyph.UNDO -> { line(4f,9f,10f,3f); line(4f,9f,10f,15f); line(4f,9f,15f,9f); drawArc(shade,-90f,180f,false,Offset(8f,9f),Size(13f,11f),style=Stroke(pen)) }
                Glyph.CHEVRON -> { line(9f,6f,15f,12f); line(15f,12f,9f,18f) }
                Glyph.TROPHY -> {
                    val cup=Path().apply{moveTo(7f,3f);lineTo(17f,3f);lineTo(17f,10f);quadraticBezierTo(17f,15f,12f,15f);quadraticBezierTo(7f,15f,7f,10f);close()}
                    drawPath(cup,shade,style=Stroke(pen))
                    line(7f,5f,3f,5f);line(3f,5f,3f,8f);drawArc(shade,90f,-90f,false,Offset(3f,5f),Size(8f,7f),style=Stroke(pen))
                    line(17f,5f,21f,5f);line(21f,5f,21f,8f);drawArc(shade,0f,90f,false,Offset(13f,5f),Size(8f,7f),style=Stroke(pen))
                    line(12f,15f,12f,20f);line(7f,21f,17f,21f)
                }
                Glyph.INSIGHTS -> {
                    line(4f,20f,21f,20f);rect(5f,12f,3f,6f,1f);rect(11f,8f,3f,10f,1f);rect(17f,4f,3f,14f,1f)
                }
                Glyph.MORE -> { for(y in listOf(5f,12f,19f)) drawCircle(shade,1.65f,Offset(12f,y)) }
                Glyph.TRASH -> {
                    line(4f,6f,20f,6f);line(9f,6f,9f,3f);line(9f,3f,15f,3f);line(15f,3f,15f,6f)
                    rect(6f,6f,12f,15f,2f);line(10f,10f,10f,17f);line(14f,10f,14f,17f)
                }
            }
        }
    }
}
@Composable
private fun DiceFace(modifier: Modifier = Modifier, face: Int = 5, color: Color = BrandCharcoal) {
    val p=LocalPalette.current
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
        points.forEach { (x,y) -> drawCircle(BrandLime, radius=w*.075f,center=Offset(x*u,y*u)) }
    }
}
@Composable
private fun PinField(value: String, onChange: (String)->Unit, label: String) {
    val p=LocalPalette.current
    OutlinedTextField(value, { onChange(it.filter { c -> c in '0'..'9' }.take(6)) },
        label = { Text(label) }, singleLine = true, shape = RoundedCornerShape(16.dp),
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth())
}
@Composable
private fun LockScreen(model: SavingsModel, available: Boolean, biometric: ()->Unit, onVerifyBackup:()->Unit) {
    val p=LocalPalette.current
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var wait by remember { mutableLongStateOf(model.cooldown()) }
    var recoveryHelp by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { wait = model.cooldown(); delay(500) } }
    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max=440.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.ic_save),contentDescription="Save365 logo",modifier=Modifier.size(84.dp))
            Spacer(Modifier.height(22.dp))
            Text("Save365", fontSize = 34.sp, fontWeight = FontWeight.Bold, color=p.ink)
            Spacer(Modifier.height(6.dp))
            Text(if (model.configured) "Unlock your savings" else "Create a private savings vault", color = p.muted)
            Spacer(Modifier.height(26.dp))
            PinField(pin, { pin = it; model.clearError() }, if (model.configured) "Your PIN" else "Create a six-digit PIN")
            if (!model.configured) { Spacer(Modifier.height(10.dp)); PinField(confirm, { confirm = it }, "Confirm PIN") }
            Spacer(Modifier.height(16.dp))
            Button(colors=brandButtonColors(),onClick = { model.authenticate(pin, confirm); pin = ""; confirm = "" },
                enabled = !model.busy && wait == 0L && pin.length == 6 && (model.configured || confirm.length == 6),
                shape=RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Text(if (wait > 0) "Retry in ${wait}s" else if (model.configured) "Unlock" else "Create PIN")
            }
            if (model.configured && model.biometrics && available) {
                Spacer(Modifier.height(16.dp))
                FilledTonalIconButton(onClick=biometric,enabled=!model.busy,
                    modifier=Modifier.size(58.dp).semantics{contentDescription="Unlock with fingerprint"},
                    colors=IconButtonDefaults.filledTonalIconButtonColors(containerColor=p.accentSoft,contentColor=p.accent)){
                    Symbol(Glyph.FINGERPRINT,p.accent,Modifier.size(34.dp))
                }
            }
            if(model.configured)TextButton(onClick={recoveryHelp=true},enabled=!model.busy){Text("Forgot PIN?")}
            if(model.busy)LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical=6.dp))
            if (model.error.isNotBlank()) Text(model.error, color = MaterialTheme.colorScheme.error)
            if (!model.configured) { Spacer(Modifier.height(16.dp)); Text("Your PIN and savings stay on this device. Keep your PIN safe.",color=p.muted,textAlign=TextAlign.Center,fontSize=12.sp) }
        }
    }
    if(recoveryHelp)RecoveryHelpDialog(onDismiss={recoveryHelp=false},onVerify={
        recoveryHelp=false;onVerifyBackup()
    })
}
private enum class Tab(val label: String, val glyph: Glyph) {
    HOME("Home",Glyph.HOME), CHALLENGES("Challenges",Glyph.STACK), HISTORY("History",Glyph.HISTORY), INSIGHTS("Insights",Glyph.INSIGHTS), SETTINGS("Settings",Glyph.SETTINGS)
}
@Composable
private fun SavingsApp(model: SavingsModel, biometricAvailable: Boolean, pickDocument:(DocumentKind)->Unit, enableReminder:(ChallengeMode,Boolean)->Unit, selectTime:(ChallengeMode)->Unit) {
    val p=LocalPalette.current
    var tab by remember { mutableStateOf(Tab.HOME) }
    var create by remember { mutableStateOf(false) }
    var board by remember { mutableStateOf(false) }
    var strike by remember { mutableStateOf(false) }
    var undo by remember { mutableStateOf<Deposit?>(null) }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var closeId by remember { mutableStateOf<String?>(null) }
    var renameId by remember { mutableStateOf<String?>(null) }
    var chooseId by remember { mutableStateOf<String?>(null) }
    var historyId by remember { mutableStateOf<String?>(null) }
    var changePin by remember { mutableStateOf(false) }
    var help by remember { mutableStateOf(false) }
    var privacy by remember { mutableStateOf(false) }
    var deckInteracting by remember { mutableStateOf(false) }
    var overallInsights by remember { mutableStateOf(true) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) { while (true) { today = LocalDate.now(); delay(30000) } }
    val mode=model.state.mode
    val active=model.state.active
    val openChallenges=model.state.openIn(mode)
    val closedChallenges=model.state.closedIn(mode).sortedByDescending { it.closedAt }
    val historyChallenge=model.state.challenges.firstOrNull { it.id==historyId && it.isClosed }
        ?: active ?: closedChallenges.firstOrNull()
    fun openArchive(id:String) { historyId=id;tab=Tab.HISTORY;board=false }
    LaunchedEffect(tab,board){if(tab!=Tab.HOME || board)deckInteracting=false}
    val snackbar=remember { SnackbarHostState() }
    LaunchedEffect(model.error) { if(model.error.isNotBlank()) { snackbar.showSnackbar(model.error); model.clearError() } }
    LaunchedEffect(model.notice) { if(model.notice.isNotBlank()) { snackbar.showSnackbar(model.notice); model.clearNotice() } }
    androidx.activity.compose.BackHandler(enabled=board) { board=false }
    Scaffold(containerColor=p.base,snackbarHost={ SnackbarHost(snackbar) },
        bottomBar={
            if (!board) NavigationBar(containerColor=p.panel, tonalElevation=0.dp) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(selected=tab==t,onClick={ tab=t;board=false;if(t==Tab.HISTORY)historyId=null },
                        colors=NavigationBarItemDefaults.colors(indicatorColor=p.accentSoft,selectedIconColor=p.accent,selectedTextColor=p.accent,unselectedIconColor=p.muted,unselectedTextColor=p.muted),
                        icon={ Symbol(t.glyph,if(tab==t) p.accent else p.muted) },label={ Text(t.label,fontSize=11.sp) })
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
                        Image(painterResource(R.drawable.ic_save),contentDescription=null,modifier=Modifier.size(38.dp))
                        Spacer(Modifier.width(10.dp)); Text("Save365",fontSize=25.sp,fontWeight=FontWeight.Bold,color=p.ink)
                    }
                }
                IconButton(onClick={model.lock()}) { Symbol(Glyph.LOCK,p.muted,Modifier.size(23.dp).semantics { contentDescription="Lock now" }) }
            }
            if(model.busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom=6.dp))
            if(!board && (tab==Tab.HOME || tab==Tab.CHALLENGES)) {
                ChallengeModeControl(mode,enabled=!model.busy && !deckInteracting) { next ->
                    if(next!=mode) {
                        model.mutate { it.switchMode(next) }
                        historyId=null
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            when(tab) {
                Tab.HOME -> if(active==null) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.size(100.dp).clip(RoundedCornerShape(30.dp)).background(p.accentSoft),contentAlignment=Alignment.Center) { DiceFace(Modifier.size(55.dp)) }
                        Spacer(Modifier.height(22.dp));Text(if(mode==ChallengeMode.WEEKLY) "Start weekly savings" else "Start saving",fontSize=28.sp,fontWeight=FontWeight.Bold)
                        Spacer(Modifier.height(10.dp));Text(if(mode==ChallengeMode.WEEKLY) "Roll a unique amount from ₹10 to ₹520 each week. Save ₹13,780 in 52 deposits." else "Roll a unique amount and set it aside.",color=p.muted,textAlign=TextAlign.Center)
                        Spacer(Modifier.height(20.dp));Button(colors=brandButtonColors(),onClick={create=true},enabled=!model.busy,shape=RoundedCornerShape(15.dp)){Text(if(closedChallenges.isEmpty()) "Create challenge" else "Start new challenge")}
                        if(closedChallenges.isNotEmpty()) TextButton(onClick={tab=Tab.CHALLENGES}){Text("View closed challenges ("+closedChallenges.size+")")}
                    }
                } else if(board) SavingsBoard(active,Modifier.weight(1f))
                else {
                    LazyColumn(verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(bottom=14.dp)) {
                        item {
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text("${mode.label} challenges",fontSize=21.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                                TextButton(onClick={create=true},enabled=!model.busy && !deckInteracting) {
                                    Symbol(Glyph.PLUS,p.accent,Modifier.size(19.dp));Spacer(Modifier.width(4.dp));Text("New")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            ChallengeDeck(challenges=openChallenges,active=active,busy=model.busy,
                                onSelect={id->model.mutate{it.select(id)}},
                                onInteraction={deckInteracting=it},onClose={id->closeId=id},onDelete={id->deleteId=id},onRename={id->renameId=id})
                        }
                        item { RollCard(active,today,model.busy || deckInteracting,onRoll={model.mutate { s->s.update(active.roll(LocalDate.now())) }},onStrike={strike=true},onChoose={chooseId=active.id}) }
                        item(key="jar-"+active.id) { SavingsJar(active) }
                        item { HomeOverallShortcut(model.state.openChallenges.size,enabled=!model.busy && !deckInteracting,onOpen={overallInsights=true;tab=Tab.INSIGHTS}) }
                        item { HomeInsightsShortcut(active,today,enabled=!model.busy && !deckInteracting,onOpen={overallInsights=false;tab=Tab.INSIGHTS}) }
                        item {
                            Surface(onClick={board=true},enabled=!model.busy && !deckInteracting,shape=RoundedCornerShape(18.dp),color=p.panel,border=BorderStroke(1.dp,p.line)) {
                                Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically) {
                                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(p.accentSoft),contentAlignment=Alignment.Center) { Symbol(Glyph.GRID,p.accent,Modifier.size(22.dp)) }
                                    Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text("Savings board",fontWeight=FontWeight.SemiBold);Text("${active.remaining} amounts available",color=p.muted,fontSize=12.sp)}
                                    Symbol(Glyph.CHEVRON,p.muted,Modifier.size(20.dp))
                                }
                            }
                            if(active.deposits.isNotEmpty()) TextButton(onClick={undo=active.deposits.last()},enabled=!model.busy && !deckInteracting){Symbol(Glyph.UNDO,p.accent,Modifier.size(19.dp));Spacer(Modifier.width(6.dp));Text("Undo last strike")}
                        }
                    }
                }
                Tab.CHALLENGES -> {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        Text("${mode.label} challenges",fontSize=24.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
                        Button(colors=brandButtonColors(),onClick={create=true},enabled=!model.busy,shape=RoundedCornerShape(14.dp)) { Symbol(Glyph.PLUS,BrandCharcoal,Modifier.size(18.dp));Spacer(Modifier.width(5.dp));Text("New") }
                    }
                    Spacer(Modifier.height(14.dp))
                    LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=12.dp)) {
                        items(openChallenges,key={it.id}) { c->
                            Surface(onClick={model.mutate{it.select(c.id)};tab=Tab.HOME},enabled=!model.busy,shape=RoundedCornerShape(20.dp),color=p.panel,border=BorderStroke(1.dp,if(active?.id==c.id) p.accent else p.line)) {
                                Column(Modifier.fillMaxWidth().padding(17.dp)) {
                                    Row(verticalAlignment=Alignment.CenterVertically) {
                                        Text(c.name,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                                        if(active?.id==c.id) Text("Active",color=p.accent,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
                                        ChallengeCardMenu(c.name,!model.busy,p.muted,onClose={closeId=c.id},onDelete={deleteId=c.id},onRename={renameId=c.id})
                                    }
                                    c.goalDeadline?.let { Text("Goal deadline: "+it.format(DateTimeFormatter.ofPattern("dd MMM yyyy")),color=p.muted,fontSize=12.sp) }
                                    Spacer(Modifier.height(12.dp));Text("${money(c.saved)} / ${money(c.target)}",fontSize=19.sp,fontWeight=FontWeight.Bold)
                                    Spacer(Modifier.height(10.dp));LinearProgressIndicator(progress={c.saved.toFloat()/c.target},modifier=Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(20.dp)),color=p.accent,trackColor=p.accentSoft)
                                    Spacer(Modifier.height(8.dp));Text("${c.deposits.size} / ${c.count} deposits",color=p.muted,fontSize=12.sp)
                                }
                            }
                        }
                        if(closedChallenges.isNotEmpty()) {
                            item {
                                Text("Closed challenges",fontSize=20.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=8.dp))
                                Text("Your past savings, preserved here.",color=p.muted,fontSize=13.sp)
                            }
                            items(closedChallenges,key={it.id}) { c ->
                                Surface(onClick={openArchive(c.id)},enabled=!model.busy,shape=RoundedCornerShape(20.dp),color=p.panel,border=BorderStroke(1.dp,p.line)) {
                                    Column(Modifier.fillMaxWidth().padding(17.dp)) {
                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                            Text(c.name,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
                                            Text("Closed",color=p.muted,fontSize=12.sp)
                                            ChallengeCardMenu(c.name,!model.busy,p.muted,onClose=null,onDelete={deleteId=c.id})
                                        }
                                        ClosedChallengeDetails(c)
                                        Spacer(Modifier.height(8.dp))
                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                            Text("View deposit history",color=p.accent,fontSize=13.sp,modifier=Modifier.weight(1f))
                                            Symbol(Glyph.CHEVRON,p.muted,Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Tab.HISTORY -> {
                    Text("Deposit history",fontSize=24.sp,fontWeight=FontWeight.Bold)
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text(historyChallenge?.name ?: "Choose a challenge",color=p.muted,fontSize=14.sp,modifier=Modifier.weight(1f))
                        TextButton(onClick={tab=Tab.CHALLENGES}){Text("Change")}
                    }
                    Spacer(Modifier.height(12.dp))
                    if(historyChallenge==null) Text("No deposits recorded yet.",color=p.muted)
                    else LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp),contentPadding=PaddingValues(bottom=12.dp)) {
                        if(historyChallenge.isClosed) item {
                            Surface(shape=RoundedCornerShape(16.dp),color=p.panel,border=BorderStroke(1.dp,p.line)){
                                Column(Modifier.fillMaxWidth().padding(16.dp)){
                                    Text("Closed · Read-only",fontWeight=FontWeight.SemiBold)
                                    ClosedChallengeDetails(historyChallenge)
                                }
                            }
                        }
                        if(historyChallenge.deposits.isEmpty()) item { Text("No deposits recorded.",color=p.muted) }
                        items(historyChallenge.deposits.asReversed(),key={it.number}) { d->
                            Surface(shape=RoundedCornerShape(16.dp),color=p.panel,border=BorderStroke(1.dp,p.line)) {
                                Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
                                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(p.savedSoft),contentAlignment=Alignment.Center) { Symbol(Glyph.CHECK,p.saved,Modifier.size(22.dp)) }
                                    Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)) {
                                        Text("+${money(historyChallenge.amount(d.number))}",color=p.saved,fontSize=20.sp,fontWeight=FontWeight.Bold)
                                        Text(Instant.ofEpochMilli(d.timestamp).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm")),color=p.muted,fontSize=12.sp)
                                    }
                                    if(!historyChallenge.isClosed) TextButton(onClick={undo=d},enabled=!model.busy){Text("Undo")}
                                }
                            }
                        }
                    }
                }
                Tab.INSIGHTS -> Column(Modifier.weight(1f).fillMaxWidth()) {
                    InsightsScopeControl(overallInsights){overallInsights=it}
                    Spacer(Modifier.height(12.dp))
                    if(overallInsights) OverallDashboard(model.state.challenges,today,
                        onChooseChallenge={id->if(!model.busy){
                            if(model.state.closedChallenges.any{it.id==id})openArchive(id)
                            else if(active?.id==id)overallInsights=false
                            else model.mutate(onCommitted={overallInsights=false}){it.select(id)}
                        }},
                        onCreateChallenge={create=true},modifier=Modifier.weight(1f))
                    else InsightsScreen(active,today,onChooseChallenge={tab=Tab.CHALLENGES},modifier=Modifier.weight(1f))
                }
                Tab.SETTINGS -> LazyColumn(verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(bottom=14.dp)) {
                    item {
                        Text("Appearance",fontSize=23.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(12.dp))
                        Surface(shape=RoundedCornerShape(20.dp),color=p.panel,border=BorderStroke(1.dp,p.line)){
                            Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically){
                                Column(Modifier.weight(1f)){Text("Dark mode",fontWeight=FontWeight.SemiBold);Text(if(model.darkTheme)"Dark background" else "Light background",color=p.muted,fontSize=12.sp)}
                                Switch(checked=model.darkTheme,onCheckedChange=model::updateDark,modifier=Modifier.semantics{contentDescription="Dark mode"})
                            }
                        }
                    }
                    item {
                        Text("Daily reminder",fontSize=23.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(12.dp))
                        Surface(shape=RoundedCornerShape(20.dp),color=p.panel,border=BorderStroke(1.dp,p.line)){
                            Column(Modifier.fillMaxWidth().padding(16.dp)){
                                Row(verticalAlignment=Alignment.CenterVertically){
                                    Column(Modifier.weight(1f)){Text("Remind me to save",fontWeight=FontWeight.SemiBold);Text("Local notification · time may vary",color=p.muted,fontSize=12.sp)}
                                    Switch(checked=model.reminderEnabled,onCheckedChange={enableReminder(ChallengeMode.DAILY,it)},modifier=Modifier.semantics{contentDescription="Daily reminder"})
                                }
                                HorizontalDivider(color=p.line)
                                TextButton(onClick={selectTime(ChallengeMode.DAILY)}){Text("Reminder time: %02d:%02d".format(model.reminderHour,model.reminderMinute))}
                            }
                        }
                    }
                    item {
                        Text("Weekly reminder",fontSize=23.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(12.dp))
                        Surface(shape=RoundedCornerShape(20.dp),color=p.panel,border=BorderStroke(1.dp,p.line)){
                            Column(Modifier.fillMaxWidth().padding(16.dp)){
                                Row(verticalAlignment=Alignment.CenterVertically){
                                    Column(Modifier.weight(1f)){Text("Remind me weekly",fontWeight=FontWeight.SemiBold);Text("Independent of the daily reminder",color=p.muted,fontSize=12.sp)}
                                    Switch(checked=model.weeklyReminderEnabled,onCheckedChange={enableReminder(ChallengeMode.WEEKLY,it)},modifier=Modifier.semantics{contentDescription="Weekly reminder"})
                                }
                                HorizontalDivider(color=p.line)
                                var showDays by remember { mutableStateOf(false) }
                                Box {
                                    TextButton(onClick={showDays=true}){Text("Day: "+model.weeklyReminderDay.getDisplayName(TextStyle.FULL,Locale.getDefault()))}
                                    DropdownMenu(expanded=showDays,onDismissRequest={showDays=false}) {
                                        DayOfWeek.values().forEach { day ->
                                            DropdownMenuItem(text={Text(day.getDisplayName(TextStyle.FULL,Locale.getDefault()))},
                                                onClick={showDays=false;model.updateWeeklyReminderDay(day)})
                                        }
                                    }
                                }
                                TextButton(onClick={selectTime(ChallengeMode.WEEKLY)}){Text("Reminder time: %02d:%02d".format(model.weeklyReminderHour,model.weeklyReminderMinute))}
                                Text("Local notification · time may vary",color=p.muted,fontSize=12.sp)
                            }
                        }
                    }
                    item {
                        Text("Backup & export",fontSize=23.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(12.dp))
                        Surface(shape=RoundedCornerShape(20.dp),color=p.panel,border=BorderStroke(1.dp,p.line)){
                            Column(Modifier.fillMaxWidth().padding(16.dp)){
                                Text("Save a password-encrypted backup before updating or changing phones.",color=p.muted,fontSize=13.sp)
                                if(model.lastVerifiedExport>0)Text("Last verified export: "+
                                    Instant.ofEpochMilli(model.lastVerifiedExport).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm")),
                                    fontSize=12.sp,color=p.saved)
                                else Text("No verified export recorded on this device.",fontSize=12.sp,color=p.muted)
                                TextButton(onClick={pickDocument(DocumentKind.BACKUP)},enabled=!model.busy){Text("Create encrypted backup")}
                                HorizontalDivider(color=p.line)
                                TextButton(onClick={pickDocument(DocumentKind.VERIFY_BACKUP)},enabled=!model.busy){Text("Verify a backup file")}
                                HorizontalDivider(color=p.line)
                                TextButton(onClick={pickDocument(DocumentKind.RESTORE)},enabled=!model.busy){Text("Restore from backup")}
                                HorizontalDivider(color=p.line)
                                TextButton(onClick={pickDocument(DocumentKind.CSV)},enabled=!model.busy){Text("Export deposit history (CSV)")}
                                TextButton(onClick={pickDocument(DocumentKind.JSON)},enabled=!model.busy){Text("Export all savings (JSON)")}
                            }
                        }
                    }
                    item {
                        Text("Privacy & security",fontSize=23.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(12.dp))
                        Surface(shape=RoundedCornerShape(20.dp),color=p.panel,border=BorderStroke(1.dp,p.line)) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) { Text("Biometric unlock",fontWeight=FontWeight.SemiBold);Text(if(biometricAvailable)"Use your enrolled biometric" else "Enroll biometrics in Android settings",color=p.muted,fontSize=12.sp) }
                                    Switch(checked=model.biometrics,onCheckedChange=model::updateBiometricPreference,enabled=!model.busy && biometricAvailable,modifier=Modifier.semantics{contentDescription="Biometric unlock"})
                                }
                                HorizontalDivider(color=p.line)
                                Row(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
                                    Column(Modifier.weight(1f)){
                                        Text("Allow screenshots & recording",fontWeight=FontWeight.SemiBold)
                                        Text(if(model.allowScreenCapture)
                                            "Capture allowed while unlocked. Your savings may be visible in recordings."
                                            else "Screenshots and screen recording are blocked.",color=p.muted,fontSize=12.sp)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Switch(checked=model.allowScreenCapture,onCheckedChange=model::updateScreenCapture,enabled=!model.busy,
                                        modifier=Modifier.semantics{contentDescription="Allow screenshots and screen recording"})
                                }
                                HorizontalDivider(color=p.line);TextButton(onClick={changePin=true},enabled=!model.busy){Text("Change PIN")}
                                HorizontalDivider(color=p.line);TextButton(onClick={model.lock()}){Text("Lock now")}
                            }
                        }
                    }
                    item {
                        Text("About Save365",fontSize=20.sp,fontWeight=FontWeight.Bold)
                        Spacer(Modifier.height(6.dp));Text("${BuildConfig.VERSION_NAME} · Offline-first. Save365 records transfers you make manually; it cannot access your bank.",color=p.muted)
                        Spacer(Modifier.height(6.dp));Text("Your records are encrypted on this device. Create a portable backup before uninstalling. Plain CSV and JSON exports are not encrypted.",color=p.muted)
                        TextButton(onClick={help=true}){Text("Help & getting started")}
                        TextButton(onClick={privacy=true}){Text("Privacy policy")}
                    }
                }
            }
        }
    }
    if(help)Save365HelpDialog{help=false}
    if(privacy)Save365PrivacyDialog{privacy=false}
    model.celebration?.let { MilestoneDialog(it,model::dismissCelebration) }
    if(create) CreateChallengeDialog(mode=mode,onDismiss={create=false},onCreate={c->model.mutate{it.add(c)};create=false;tab=Tab.HOME},busy=model.busy)
    if(strike && active?.current!=null) AlertDialog(onDismissRequest={strike=false},
        title={Text("Confirm deposit")},text={Text("Have you transferred ${money(active.amount(active.current))} to your savings account?")},
        confirmButton={Button(colors=brandButtonColors(),onClick={model.strikeChallenge(active.id);strike=false},enabled=!model.busy){Text("Yes, strike")}},
        dismissButton={TextButton(onClick={strike=false}){Text("Cancel")}})
    undo?.let{d->if(active!=null) AlertDialog(onDismissRequest={undo=null},title={Text("Undo ${money(active.amount(d.number))}?")},
        text={Text("This returns the number to the pool and changes only your app records, not your bank balance.")},
        confirmButton={Button(colors=brandButtonColors(),onClick={model.mutate{it.update(active.undo(d.number))};undo=null},enabled=!model.busy){Text("Undo strike")}},
        dismissButton={TextButton(onClick={undo=null}){Text("Cancel")}})}
    closeId?.let { id ->
        val c=model.state.openChallenges.firstOrNull{it.id==id}
        if(c!=null) key(id) {
            CloseChallengeDialog(c,model.busy,onDismiss={closeId=null},onClose={withdrawn,reason ->
                model.mutate(onCommitted={if(!model.locked)model.showClosedNotice()}){it.close(id,System.currentTimeMillis(),withdrawn,reason)}
                closeId=null
            })
        }
    }
    renameId?.let { id ->
        model.state.openChallenges.firstOrNull { it.id==id }?.let { challenge ->
            key(id) {
                RenameChallengeDialog(challenge,model.busy,onDismiss={renameId=null},onRename={name ->
                    model.mutate(onCommitted={renameId=null}){state ->
                        state.openChallenges.firstOrNull { it.id==id }?.let { state.update(it.rename(name)) } ?: state
                    }
                })
            }
        }
    }
    chooseId?.let { id ->
        model.state.openChallenges.firstOrNull { it.id==id }?.let { challenge ->
            key(id) {
                ChooseAmountDialog(challenge,model.busy,onDismiss={chooseId=null},onChoose={number ->
                    model.mutate(onCommitted={chooseId=null}){state ->
                        state.openChallenges.firstOrNull { it.id==id }?.let { state.update(it.choose(number)) } ?: state
                    }
                })
            }
        }
    }
    deleteId?.let { id ->
        val c=model.state.challenges.firstOrNull{it.id==id}
        if(c!=null) AlertDialog(onDismissRequest={deleteId=null},
            title={Text("Delete challenge?")},
            text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(c.name,fontWeight=FontWeight.SemiBold)
                Text("This permanently removes ${c.deposits.size} recorded deposits (${money(c.saved)}) and all progress for this challenge from Save365. Other challenges and your bank balance are unaffected.")
                Text("Create a backup first if you may need these records.",color=p.muted,fontSize=13.sp)
            }},
            confirmButton={Button(onClick={model.mutate{it.delete(id)};deleteId=null},enabled=!model.busy,
                colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error,contentColor=MaterialTheme.colorScheme.onError)){Text("Delete")}},
            dismissButton={TextButton(onClick={deleteId=null}){Text("Cancel")}})
    }
    if(changePin) {
        var old by remember{mutableStateOf("")};var next by remember{mutableStateOf("")};var confirm by remember{mutableStateOf("")}
        AlertDialog(onDismissRequest={if(!model.busy)changePin=false},properties=DialogProperties(securePolicy=SecureFlagPolicy.SecureOn),title={Text("Change PIN")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            PinField(old,{old=it},"Current PIN");PinField(next,{next=it},"New PIN");PinField(confirm,{confirm=it},"Confirm new PIN")
        }},confirmButton={Button(colors=brandButtonColors(),onClick={model.changePin(old,next,confirm){changePin=false}},enabled=!model.busy && old.length==6 && next.length==6 && confirm.length==6){Text("Save PIN")}},
        dismissButton={TextButton(onClick={changePin=false},enabled=!model.busy){Text("Cancel")}})
    }
}
@Composable
private fun ProgressCard(c: Challenge, cardColor:Color, actionsEnabled:Boolean, onClose:()->Unit, onDelete:()->Unit, onRename:()->Unit) {
    val percent=(c.saved.toDouble()/c.target*100).toInt()
    Surface(shape=RoundedCornerShape(24.dp),color=cardColor,contentColor=Color.White) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(c.name,fontSize=20.sp,fontWeight=FontWeight.SemiBold,color=Color.White,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
                ChallengeCardMenu(c.name,actionsEnabled,Color.White.copy(alpha=if(actionsEnabled).9f else .35f),onClose=onClose,onDelete=onDelete,onRename=onRename)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Total saved",color=BrandMutedOnDark,modifier=Modifier.weight(1f),fontSize=14.sp)
                Surface(color=BrandLime,shape=RoundedCornerShape(9.dp)) { Text("$percent%",color=BrandCharcoal,fontSize=13.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(horizontal=10.dp,vertical=5.dp)) }
            }
            Spacer(Modifier.height(8.dp));Text(money(c.saved),fontSize=36.sp,fontWeight=FontWeight.Bold,color=BrandLime,maxLines=2)
            Text("Goal ${money(c.target)}",color=BrandMutedOnDark,fontSize=13.sp)
            c.goalDeadline?.let { Text("By "+it.format(DateTimeFormatter.ofPattern("dd MMM yyyy")),color=BrandMutedOnDark,fontSize=12.sp) }
            Spacer(Modifier.height(18.dp))
            LinearProgressIndicator(progress={c.saved.toFloat()/c.target},modifier=Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(9.dp)),color=BrandLime,trackColor=BrandCardTrack)
            Spacer(Modifier.height(13.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f)){Text("Deposits",fontSize=11.sp,color=BrandMutedOnDark);Text("${c.deposits.size} / ${c.count}",fontWeight=FontWeight.SemiBold,color=Color.White)}
                Column(Modifier.weight(1f)){Text("Remaining",fontSize=11.sp,color=BrandMutedOnDark);Text(money(c.target-c.saved),fontWeight=FontWeight.SemiBold,color=Color.White)}
            }
        }
    }
}
@Composable
private fun RollCard(c:Challenge,day:LocalDate,busy:Boolean,onRoll:()->Unit,onStrike:()->Unit,onChoose:()->Unit) {
    val p=LocalPalette.current
    val left=10-c.usedToday(day)
    val canRoll=!busy && c.remaining>0 && (c.current==null || (c.remaining>1 && left>0))
    val angle=remember{Animatable(0f)}
    var previous by remember(c.id){mutableStateOf(c.current)}
    LaunchedEffect(c.current,c.id) {
        if(previous!=c.current && c.current!=null){angle.snapTo(0f);angle.animateTo(360f,tween(330))}
        else angle.snapTo(0f)
        previous=c.current
    }
    Surface(shape=RoundedCornerShape(24.dp),color=p.panel,border=BorderStroke(1.dp,p.line)) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(if(c.mode==ChallengeMode.WEEKLY) "Weekly deposit" else "Next deposit",fontSize=17.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                Surface(color=p.accentSoft,shape=RoundedCornerShape(10.dp)){Text("$left / 10 rerolls",color=p.accent,fontSize=12.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(horizontal=9.dp,vertical=5.dp))}
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Surface(onClick=onRoll,enabled=canRoll,color=if(canRoll) BrandLime else p.line,
                        shape=RoundedCornerShape(24.dp),modifier=Modifier.size(96.dp).semantics{contentDescription=if(c.current==null)"Roll dice to generate amount" else "Roll dice again"}) {
                        Box(contentAlignment=Alignment.Center) {
                            DiceFace(Modifier.size(56.dp).graphicsLayer{rotationZ=angle.value},face=if(c.current==null)5 else (c.current-1)%6+1)
                        }
                    }
                    Spacer(Modifier.height(6.dp));Text(if(c.current==null)"Roll dice" else "Roll again",fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=if(canRoll)p.accent else p.muted)
                }
                Column(Modifier.weight(1f)) {
                    Text(if(c.remaining==0)"Completed" else if(c.current==null)"Tap the dice" else "Transfer this amount",color=p.muted,fontSize=12.sp)
                    val size=if((c.current?.let{money(c.amount(it))}?: "").length>8)28.sp else 39.sp
                    Text(c.current?.let{money(c.amount(it))}?: "₹ —",fontSize=size,fontWeight=FontWeight.Bold,color=p.ink,maxLines=2)
                    if(c.current!=null && left==0) Text("Rerolls reset tomorrow",fontSize=11.sp,color=p.muted)
                }
            }
            Spacer(Modifier.height(17.dp))
            Button(colors=brandButtonColors(),onClick=onStrike,enabled=!busy && c.current!=null,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth().height(50.dp)) {
                Symbol(Glyph.CHECK,if(!busy && c.current!=null)BrandCharcoal else p.muted,Modifier.size(20.dp));Spacer(Modifier.width(8.dp));Text("Strike · mark as saved")
            }
            TextButton(onClick=onChoose,enabled=!busy && c.remaining>0,modifier=Modifier.fillMaxWidth()) {
                Text("Choose an unused amount")
            }
            Spacer(Modifier.height(8.dp));Text(if(c.mode==ChallengeMode.WEEKLY) "Aim for one deposit per week. Catch up anytime." else "Strike after transferring the money.",color=p.muted,fontSize=12.sp,textAlign=TextAlign.Center,modifier=Modifier.fillMaxWidth())
        }
    }
}
@Composable
private fun SavingsBoard(c:Challenge, modifier:Modifier=Modifier) {
    val p=LocalPalette.current
    val statuses=remember(c.id,c.deposits,c.count) { BooleanArray(c.count+1).also{a->c.deposits.forEach{a[it.number]=true}} }
    val labels=remember(c.count,c.multiplier,c.goalAmount){List(c.count){c.amount(it+1).toString()}}
    val listState=rememberLazyListState()
    Column(modifier.fillMaxWidth()) {
        Text(c.name,fontSize=17.sp,fontWeight=FontWeight.SemiBold,maxLines=2)
        Text("${c.deposits.size} of ${c.count} saved · ${money(c.saved)}",color=p.muted,fontSize=13.sp)
        if(c.mode==ChallengeMode.WEEKLY) Text("52 unique weekly amounts",color=p.muted,fontSize=12.sp)
        Spacer(Modifier.height(12.dp));Row(horizontalArrangement=Arrangement.spacedBy(13.dp),verticalAlignment=Alignment.CenterVertically) {
            Legend("Saved",p.savedSoft);Legend("Available",p.panel);Legend("Selected",p.accentSoft)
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
    val p=LocalPalette.current
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(bg))
        Text(label,fontSize=11.sp,color=p.muted)
    }
}
@Composable
private fun BoardRow(start:Int,end:Int,columns:Int,labels:List<String>,statuses:BooleanArray,selected:Int?) {
    val p=LocalPalette.current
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
            val bg=if(saved)p.savedSoft else if(chosen)p.accentSoft else p.panel
            val fg=if(saved)p.saved else if(chosen)p.accent else p.ink
            drawRoundRect(bg,Offset(x,0f),Size(cell,size.height),corner)
            if(chosen)drawRoundRect(p.accent,Offset(x+1f,1f),Size(cell-2f,size.height-2f),corner,style=Stroke(1.5.dp.toPx()))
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
private fun ChallengeCardMenu(name:String,enabled:Boolean,tint:Color,onClose:(()->Unit)?,onDelete:()->Unit,onRename:(()->Unit)?=null) {
    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(enabled) { if(!enabled) expanded=false }
    Box {
        IconButton(onClick={expanded=true},enabled=enabled,
            modifier=Modifier.semantics{contentDescription="Challenge actions for $name"}) {
            Symbol(Glyph.MORE,tint,Modifier.size(23.dp))
        }
        DropdownMenu(expanded=expanded && enabled,onDismissRequest={expanded=false}) {
            if(onRename!=null) DropdownMenuItem(text={Text("Rename challenge")},
                onClick={expanded=false;onRename()})
            if(onClose!=null) DropdownMenuItem(text={Text("Close challenge")},
                onClick={expanded=false;onClose()})
            DropdownMenuItem(text={Text("Delete challenge",color=MaterialTheme.colorScheme.error)},
                onClick={expanded=false;onDelete()})
        }
    }
}

@Composable
private fun ClosedChallengeDetails(c:Challenge) {
    val p=LocalPalette.current
    val closed=c.closedAt ?: return
    val date=Instant.ofEpochMilli(closed).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
    Spacer(Modifier.height(8.dp))
    Text("Closed $date",color=p.muted,fontSize=12.sp)
    c.closedReason?.let { Text("Reason: $it",color=p.ink,fontSize=13.sp) }
    Text("${money(c.saved)} saved before closing",fontSize=19.sp,fontWeight=FontWeight.Bold)
    Spacer(Modifier.height(5.dp))
    Text("Used / withdrawn: ${money(c.withdrawnAtClose)}",color=p.muted,fontSize=13.sp)
    Text("Retained at closure: ${money(c.retainedAtClose)}",color=p.muted,fontSize=13.sp)
    Text("${c.deposits.size} / ${c.count} deposits",color=p.muted,fontSize=12.sp)
}

@Composable
private fun CloseChallengeDialog(c:Challenge,busy:Boolean,onDismiss:()->Unit,onClose:(Long,String)->Unit) {
    val p=LocalPalette.current
    var used by remember(c.id) { mutableStateOf(c.saved.toString()) }
    var reason by remember(c.id) { mutableStateOf("") }
    val amount=used.toLongOrNull()
    val valid=amount!=null && amount in 0L..c.saved
    AlertDialog(onDismissRequest=onDismiss,title={Text("Close challenge?")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(c.name,fontWeight=FontWeight.SemiBold)
            Text("Saved so far: ${money(c.saved)}",color=p.accent,fontWeight=FontWeight.Bold,fontSize=20.sp)
            Text("Record the amount you used or withdrew. Enter 0 if you did not spend any of these savings.")
            OutlinedTextField(used,{used=it.filter { ch -> ch in '0'..'9' }.take(12)},
                label={Text("Amount used / withdrawn (₹)")},singleLine=true,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),isError=!valid)
            if(valid) Text("Retained at closure: ${money(c.saved-amount!!)}",fontSize=13.sp,color=p.muted)
            else Text("Enter an amount from ₹0 to ${money(c.saved)}.",color=MaterialTheme.colorScheme.error,fontSize=12.sp)
            OutlinedTextField(reason,{reason=it.take(120)},label={Text("Reason for closing")},
                placeholder={Text("e.g. Emergency expense")},minLines=1,maxLines=3,
                supportingText={Text("${reason.length}/120")})
            Text("This permanently closes the card, keeps past deposits in history, and removes it from active goals. You can start a new challenge afterward. No bank transaction is made.",color=p.muted,fontSize=13.sp)
        }
    },confirmButton={Button(colors=brandButtonColors(),onClick={amount?.let{onClose(it,reason.trim())}},enabled=valid && reason.isNotBlank() && !busy){Text("Close challenge")}},
        dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}

@Composable
private fun ChallengeModeControl(mode:ChallengeMode,enabled:Boolean,onChange:(ChallengeMode)->Unit) {
    val p=LocalPalette.current
    Surface(shape=RoundedCornerShape(16.dp),color=p.panel,border=BorderStroke(1.dp,p.line)) {
        Row(Modifier.fillMaxWidth().padding(4.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            ChallengeMode.entries.forEach { option ->
                val isSelected=mode==option
                Surface(onClick={onChange(option)},enabled=enabled && !isSelected,
                    modifier=Modifier.weight(1f).semantics { selected=isSelected },
                    shape=RoundedCornerShape(12.dp),color=if(isSelected)p.accentSoft else p.panel) {
                    Box(Modifier.fillMaxWidth().height(44.dp),contentAlignment=Alignment.Center) {
                        Text(option.label,fontSize=14.sp,fontWeight=if(isSelected)FontWeight.Bold else FontWeight.Medium,
                            color=if(isSelected)p.accent else p.muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateChallengeDialog(mode:ChallengeMode,onDismiss:()->Unit,onCreate:(Challenge)->Unit,busy:Boolean) {
    val p=LocalPalette.current
    val weekly=mode==ChallengeMode.WEEKLY
    var name by remember(mode){mutableStateOf(if(weekly)"52-week savings" else "365-day savings")}
    var count by remember(mode){mutableStateOf(if(weekly)"52" else "365")}
    var multiplier by remember(mode){mutableStateOf(if(weekly)"10" else "1")}
    var custom by remember(mode){mutableStateOf(false)}
    var target by remember(mode){mutableStateOf("25000")}
    var duration by remember(mode){mutableStateOf("30")}
    val n=count.toIntOrNull();val m=multiplier.toIntOrNull()
    val goal=target.toLongOrNull();val days=duration.toIntOrNull()
    val validGoal=goal!=null && days!=null && Challenge.validGoal(goal,days)
    val valid=name.isNotBlank() && (weekly || if(custom)validGoal else n!=null && n in 1..3650 && m!=null && m in 1..10000)
    val date=LocalDate.now()
    AlertDialog(onDismissRequest=onDismiss,title={Text("New "+mode.label.lowercase()+" challenge")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            if(!weekly) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                FilterChip(selected=!custom,onClick={
                    if(custom && name=="My savings goal")name="365-day savings"
                    custom=false
                },label={Text("Random")})
                FilterChip(selected=custom,onClick={
                    if(!custom && name=="365-day savings")name="My savings goal"
                    custom=true
                },label={Text("Custom goal")})
            }
            OutlinedTextField(name,{name=it.take(60)},label={Text("Challenge name")},singleLine=true,modifier=Modifier.fillMaxWidth())
            if(weekly) {
                Text("52 weekly deposits · ₹10 to ₹520",fontWeight=FontWeight.SemiBold)
                Text("Roll a random unused amount each week. Every amount can be struck once.",color=p.muted,fontSize=13.sp)
                Text("Goal "+money(13780L),color=p.accent,fontSize=23.sp,fontWeight=FontWeight.Bold)
            } else if(custom) {
                OutlinedTextField(target,{target=it.filter(Char::isDigit).take(10)},label={Text("Target (₹)")},
                    singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.fillMaxWidth())
                OutlinedTextField(duration,{duration=it.filter(Char::isDigit).take(4)},label={Text("Duration (days)")},
                    singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.fillMaxWidth())
                Text("Aim for one deposit per day. You can catch up whenever you need.",color=p.muted,fontSize=13.sp)
                if(validGoal) {
                    val preview=Challenge.goal("Preview",goal!!,days!!,date)
                    Text("By "+preview.goalDeadline!!.format(DateTimeFormatter.ofPattern("dd MMM yyyy")),fontWeight=FontWeight.SemiBold)
                    Text("Goal "+money(preview.target),color=p.accent,fontSize=23.sp,fontWeight=FontWeight.Bold)
                    Text("Unique deposits: "+money(preview.amount(1))+" to "+money(preview.amount(preview.count)),color=p.muted)
                } else if(days!=null && days in 1..3650 && goal!=null && goal<Challenge.minimumGoal(days)) {
                    Text("For "+days+" unique deposits, the minimum target is "+money(Challenge.minimumGoal(days))+". Shorten the duration or increase the target.",
                        color=MaterialTheme.colorScheme.error,fontSize=12.sp)
                } else Text("Choose 1–3650 days and a target up to "+money(Challenge.MAX_GOAL)+".",color=p.muted,fontSize=12.sp)
            } else {
                OutlinedTextField(count,{count=it.filter(Char::isDigit).take(4)},label={Text("Unique deposits (1–3650)")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                OutlinedTextField(multiplier,{multiplier=it.filter(Char::isDigit).take(5)},label={Text("Multiplier (1–10000)")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                if(valid){val c=n!!.toLong();val f=m!!.toLong();Text("Goal "+money(c*(c+1)/2*f),color=p.accent,fontSize=23.sp,fontWeight=FontWeight.Bold);Text("Deposits: "+money(f)+" to "+money(c*f),color=p.muted)}
            }
        }
    },confirmButton={Button(colors=brandButtonColors(),onClick={
        onCreate(if(weekly)Challenge.weekly(name.trim()) else if(custom)Challenge.goal(name.trim(),goal!!,days!!,LocalDate.now())
            else Challenge(name=name.trim(),count=n!!,multiplier=m!!))
    },enabled=valid && !busy){Text("Create")}},dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}

@Composable
private fun RenameChallengeDialog(c:Challenge,busy:Boolean,onDismiss:()->Unit,onRename:(String)->Unit) {
    var name by remember(c.id){mutableStateOf(c.name)}
    AlertDialog(onDismissRequest=onDismiss,title={Text("Rename challenge")},
        text={OutlinedTextField(name,{name=it.take(60)},label={Text("Challenge name")},singleLine=true,modifier=Modifier.fillMaxWidth())},
        confirmButton={Button(colors=brandButtonColors(),enabled=!busy && name.trim().isNotBlank() && name.trim()!=c.name,
            onClick={onRename(name.trim())}){Text("Save")}},
        dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}

@Composable
private fun ChooseAmountDialog(c:Challenge,busy:Boolean,onDismiss:()->Unit,onChoose:(Int)->Unit) {
    val p=LocalPalette.current
    var query by remember(c.id){mutableStateOf("")}
    var selectedNumber by remember(c.id){mutableStateOf(c.current)}
    val unavailable=remember(c.deposits){c.deposits.mapTo(hashSetOf()){it.number}}
    val available=remember(c.count,c.multiplier,c.goalAmount,unavailable,query){
        (1..c.count).filter{it !in unavailable && (query.isBlank() || c.amount(it).toString().contains(query))}
    }
    val valid=selectedNumber?.let { it in available }==true
    AlertDialog(onDismissRequest=onDismiss,title={Text("Choose a deposit")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("Pick an unused amount. This does not spend a dice reroll or record a deposit.",color=p.muted,fontSize=13.sp)
            OutlinedTextField(query,{query=it.filter(Char::isDigit).take(10)},label={Text("Search amount (₹)")},
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true,modifier=Modifier.fillMaxWidth())
            LazyColumn(Modifier.fillMaxWidth().heightIn(max=240.dp)) {
                if(available.isEmpty())item{Text("No matching amounts.",color=p.muted,modifier=Modifier.padding(vertical=12.dp))}
                items(available,key={it}){number ->
                    Row(Modifier.fillMaxWidth().clickable(enabled=!busy){selectedNumber=number}.padding(end=8.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        RadioButton(selected=number==selectedNumber,onClick={selectedNumber=number},enabled=!busy)
                        Text(money(c.amount(number)),modifier=Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
                        if(number==c.current)Text("Current",color=p.muted,fontSize=12.sp)
                    }
                }
            }
        }
    },confirmButton={Button(colors=brandButtonColors(),enabled=valid && !busy,onClick={
        val number=selectedNumber!!
        if(number==c.current)onDismiss() else onChoose(number)
    }){Text("Select")} },dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}

@Composable
private fun FileDialogs(model:SavingsModel) {
    val p=LocalPalette.current
    model.pendingDocument?.takeIf{!model.locked || it.kind==DocumentKind.VERIFY_BACKUP}?.let { doc ->
        var password by remember(doc){mutableStateOf("")}
        var confirmation by remember(doc){mutableStateOf("")}
        val backup=doc.kind==DocumentKind.BACKUP
        val restore=doc.kind==DocumentKind.RESTORE
        val verify=doc.kind==DocumentKind.VERIFY_BACKUP
        val secure=backup||restore||verify
        val valid=!secure || (password.length in 8..128 && (!backup||password==confirmation))
        AlertDialog(onDismissRequest={model.cancelDocument()},properties=DialogProperties(securePolicy=SecureFlagPolicy.SecureOn),title={Text(when(doc.kind){
            DocumentKind.BACKUP->"Encrypt your backup"
            DocumentKind.RESTORE->"Unlock backup"
            DocumentKind.VERIFY_BACKUP->"Verify backup"
            DocumentKind.CSV->"Export CSV?"
            DocumentKind.JSON->"Export JSON?"
        })},text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Text(when(doc.kind){
                    DocumentKind.BACKUP->"Choose a separate backup password (8+ characters). You'll need it to restore on any phone. Your PIN and fingerprint are not exported."
                    DocumentKind.RESTORE->"Enter the backup password. You'll review the contents before replacing any records."
                    DocumentKind.VERIFY_BACKUP->"Check that the file can be decrypted and read. This never reveals, unlocks or replaces your existing savings."
                    else->"This export is not encrypted and includes personal savings records. Keep it private."
                },color=p.muted)
                if(secure) {
                    OutlinedTextField(password,{password=it.take(128)},label={Text("Backup password")},singleLine=true,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
                    if(backup) OutlinedTextField(confirmation,{confirmation=it.take(128)},label={Text("Confirm password")},singleLine=true,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
                }
            }
        },confirmButton={Button(colors=brandButtonColors(),onClick={model.processDocument(password);password="";confirmation=""},enabled=valid && !model.busy){Text(if(restore)"Review backup" else if(verify)"Verify" else "Save file")}},
        dismissButton={TextButton(onClick={model.cancelDocument()}){Text("Cancel")}})
    }
    if(model.backupVerificationSucceeded)AlertDialog(onDismissRequest=model::cancelDocument,
        properties=DialogProperties(securePolicy=SecureFlagPolicy.SecureOn),title={Text("Backup verified")},
        text={Text("The file decrypts successfully and contains valid savings records. No records were changed. This check cannot confirm that it is your latest backup. Keep the file and password safe.")},
        confirmButton={Button(colors=brandButtonColors(),onClick=model::cancelDocument){Text("Done")}})
    model.restoreCandidate?.takeIf{!model.locked}?.let { candidate ->
        val count=candidate.challenges.sumOf{it.deposits.size}
        val value=candidate.challenges.sumOf{it.saved}
        AlertDialog(onDismissRequest={model.cancelDocument()},properties=DialogProperties(securePolicy=SecureFlagPolicy.SecureOn),title={Text("Restore savings?")},
            text={Text("Backup: ${candidate.challenges.size} challenges, $count recorded deposits, ${money(value)} saved. Restoring replaces all records currently in this app. Your PIN and theme are not changed.")},
            confirmButton={Button(colors=brandButtonColors(),onClick=model::restoreConfirmed,enabled=!model.busy){Text("Replace records")}},
            dismissButton={TextButton(onClick={model.cancelDocument()}){Text("Cancel")}})
    }
}

@Composable
private fun ChallengeDeck(challenges:List<Challenge>,active:Challenge,busy:Boolean,onSelect:(String)->Unit,onInteraction:(Boolean)->Unit,onClose:(String)->Unit,onDelete:(String)->Unit,onRename:(String)->Unit) {
    val p=LocalPalette.current
    val index=challenges.indexOfFirst{it.id==active.id}.coerceAtLeast(0)
    val layers=(challenges.size-1).coerceIn(0,2)
    val palette=listOf(BrandCharcoal,Color(0xFF292C25),Color(0xFF24292A),Color(0xFF2D2C31),Color(0xFF34362B))
    fun tone(i:Int)=palette[i%palette.size]
    // Reset the pager only on a committed active challenge change, keeping challenge
    // IDs aligned with the visible card even when new challenges are appended.
    key(active.id) {
        val pager=rememberPagerState(initialPage=index){challenges.size}
        val scope=rememberCoroutineScope()
        val currentSelect by rememberUpdatedState(onSelect)
        val currentInteraction by rememberUpdatedState(onInteraction)
        val currentChallenges by rememberUpdatedState(challenges)
        val currentBusy by rememberUpdatedState(busy)
        DisposableEffect(pager){onDispose{currentInteraction(false)}}
        LaunchedEffect(pager,index) {
            snapshotFlow { pager.settledPage }.distinctUntilChanged().collect { page ->
                if(page!=index && !currentBusy)currentChallenges.getOrNull(page)?.let { currentSelect(it.id) }
            }
        }
        LaunchedEffect(pager,index) {
            snapshotFlow{pager.isScrollInProgress || pager.settledPage!=index}
                .distinctUntilChanged().collect{currentInteraction(it)}
        }
        // If persisting a switch fails, the original challenge remains selected.
        LaunchedEffect(busy) {
            if(!busy && !pager.isScrollInProgress && pager.settledPage!=index)pager.scrollToPage(index)
        }
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().padding(bottom=(layers*12).dp)) {
                // Up to two recessed cards peek beneath the active card. All other
                // challenges are reachable by swiping left or right.
                for(layer in layers downTo 1) {
                    val behind=(index+layer)%challenges.size
                    Box(Modifier.matchParentSize().padding(horizontal=(layer*12).dp)
                        .offset(y=(layer*12).dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(tone(behind).copy(alpha=if(layer==1).79f else .48f))
                        .clickable(enabled=!busy && challenges.size>1){
                            scope.launch{pager.animateScrollToPage(behind)}
                        }.semantics{contentDescription="Switch to ${challenges[behind].name}"})
                }
                HorizontalPager(state=pager,key={challenges[it].id},pageSpacing=8.dp,
                    userScrollEnabled=!busy && challenges.size>1,modifier=Modifier.fillMaxWidth()) { page ->
                    val offset=(pager.currentPage-page)+pager.currentPageOffsetFraction
                    Box(Modifier.fillMaxWidth().graphicsLayer {
                        val magnitude=kotlin.math.abs(offset).coerceIn(0f,1f)
                        rotationY=(offset*16f).coerceIn(-18f,18f)
                        cameraDistance=18f*density
                        scaleX=1f-magnitude*.055f
                        scaleY=1f-magnitude*.035f
                        alpha=1f-magnitude*.16f
                    }) {
                        val challenge=challenges[page]
                        ProgressCard(challenge,tone(page),
                            actionsEnabled=!busy && !pager.isScrollInProgress && pager.settledPage==index && page==index,
                            onClose={onClose(challenge.id)},onDelete={onDelete(challenge.id)},onRename={onRename(challenge.id)})
                    }
                }
            }
            if(challenges.size>1) {
                Row(Modifier.fillMaxWidth().padding(top=5.dp),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.SpaceBetween) {
                    IconButton(onClick={scope.launch{pager.animateScrollToPage((pager.currentPage-1).coerceAtLeast(0))}},
                        enabled=!busy && !pager.isScrollInProgress && pager.currentPage>0,
                        modifier=Modifier.semantics{contentDescription="Previous challenge"}){Symbol(Glyph.BACK,p.accent,Modifier.size(21.dp))}
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                            // A compact window of dots for large challenge collections.
                            val dotStart=(pager.currentPage-2).coerceAtLeast(0).coerceAtMost((challenges.size-5).coerceAtLeast(0))
                            val dotEnd=(dotStart+5).coerceAtMost(challenges.size)
                            for(dot in dotStart until dotEnd)Box(Modifier.width(if(dot==pager.currentPage)18.dp else 6.dp).height(6.dp)
                                .clip(CircleShape).background(if(dot==pager.currentPage)p.accent else p.line))
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("${pager.currentPage+1} of ${challenges.size} · Swipe to switch",fontSize=11.sp,color=p.muted)
                    }
                    IconButton(onClick={scope.launch{pager.animateScrollToPage((pager.currentPage+1).coerceAtMost(challenges.lastIndex))}},
                        enabled=!busy && !pager.isScrollInProgress && pager.currentPage<challenges.lastIndex,
                        modifier=Modifier.semantics{contentDescription="Next challenge"}){Symbol(Glyph.CHEVRON,p.accent,Modifier.size(21.dp))}
                }
            }
        }
    }
}


