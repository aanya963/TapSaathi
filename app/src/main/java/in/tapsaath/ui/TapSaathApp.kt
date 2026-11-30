package `in`.tapsaath.ui

import android.content.res.Configuration
import android.content.Intent
import android.app.Activity
import android.media.projection.MediaProjectionManager
import android.media.projection.MediaProjectionConfig
import `in`.tapsaath.capture.*
import `in`.tapsaath.ai.AiConnectionStore
import android.provider.Settings
import android.net.Uri
import android.os.Build
import android.widget.Toast
import `in`.tapsaath.data.SessionStore
import `in`.tapsaath.overlay.FloatingGuidanceService
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.tapsaath.voice.*
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import `in`.tapsaath.R
import `in`.tapsaath.data.DemoWorkflowRepository
import `in`.tapsaath.domain.*

private val Indigo = Color(0xFF3E477C)
private val WarmWhite = Color(0xFFF7F8FC)

@Composable
fun TapSaathApp(model: TapSaathViewModel, voiceRequest: Int = 0) {
    val language by model.language.collectAsStateWithLifecycle()
    val session by model.session.collectAsStateWithLifecycle()
    val floating by SessionStore.overlayActive.collectAsStateWithLifecycle()
    val sharing by ScreenContextStore.sharing.collectAsStateWithLifecycle()
    val screenBusy by ScreenContextStore.busy.collectAsStateWithLifecycle()
    val screenGuide by ScreenContextStore.guide.collectAsStateWithLifecycle()
    val screenError by ScreenContextStore.error.collectAsStateWithLifecycle()
    val handsFree by WakeState.enabled.collectAsStateWithLifecycle()
    val wakeStatus by WakeState.status.collectAsStateWithLifecycle()
    val settingsError by model.settingsError.collectAsStateWithLifecycle()
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    val displayLanguage = if (settingsOpen) language else session?.language ?: language
    Localized(displayLanguage) {
        val voiceContext = LocalContext.current
        val latestSession by rememberUpdatedState(session)
        val voice = remember {
            VoiceController(voiceContext.applicationContext) { text -> AssistantInput.handle(text)
            }.apply { enabled = SessionStore.speechEnabled.value; speed = SessionStore.speechSpeed; recognitionLocale=SessionStore.recognitionLocale }
        }
        val savedRecognitionLocale by model.recognitionLocale.collectAsStateWithLifecycle()
        LaunchedEffect(savedRecognitionLocale) { voice.recognitionLocale = savedRecognitionLocale }
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        DisposableEffect(voice, lifecycle) {
            val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) voice.stop() }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer); voice.close() }
        }
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) voice.listen() else voice.message(R.string.voice_denied)
        }
        val listen: () -> Unit = {
            voice.recognitionLocale=SessionStore.recognitionLocale
            if (voice.listening) voice.stop()
            else if (voiceContext.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) voice.listen()
            else permission.launch(Manifest.permission.RECORD_AUDIO)
        }
        var screenConsent by remember { mutableStateOf(false) }
        var wakeConsent by remember { mutableStateOf(false) }
        var screenAccepted by remember { mutableStateOf(false) }
        val projectionConsent=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if(result.resultCode==Activity.RESULT_OK && result.data!=null) {
                voiceContext.startForegroundService(Intent(voiceContext,ScreenCaptureService::class.java).putExtra("result",result.resultCode).putExtra("consent",result.data))
            }
        }
        fun startWake() {
            voice.stop()
            try { voiceContext.startForegroundService(Intent(voiceContext,WakeWordService::class.java)) }
            catch(_:RuntimeException){Toast.makeText(voiceContext,R.string.wake_error,Toast.LENGTH_LONG).show()}
        }
        val wakePermission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if(it)startWake() else voice.message(R.string.voice_denied) }
        val toggleWake:()->Unit={
            if(handsFree)voiceContext.stopService(Intent(voiceContext,WakeWordService::class.java))
            else wakeConsent=true
        }
        val toggleScreen:()->Unit={
            if(sharing)voiceContext.stopService(Intent(voiceContext,ScreenCaptureService::class.java))
            else if(!AiConnectionStore(voiceContext).load().valid){settingsOpen=true;Toast.makeText(voiceContext,R.string.ai_setup_required,Toast.LENGTH_LONG).show()}
            else screenConsent=true
        }
        if(screenConsent) AlertDialog(onDismissRequest={screenConsent=false},title={Text(stringResource(R.string.screen_start))},text={Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState())) {
            Text(stringResource(R.string.screen_consent))
            Row { Checkbox(screenAccepted,{screenAccepted=it});Text(stringResource(R.string.screen_accept),style=MaterialTheme.typography.bodySmall) }
        }},confirmButton={TextButton(enabled=screenAccepted,onClick={
            screenConsent=false
            val manager=voiceContext.getSystemService(MediaProjectionManager::class.java)
            val intent=if(Build.VERSION.SDK_INT>=34)manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())else manager.createScreenCaptureIntent()
            projectionConsent.launch(intent)
        }){Text(stringResource(R.string.continue_action))}},dismissButton={TextButton(onClick={screenConsent=false}){Text(stringResource(R.string.cancel_action))}})
        if(wakeConsent) AlertDialog(onDismissRequest={wakeConsent=false},title={Text(stringResource(R.string.wake_title))},text={Text(stringResource(R.string.wake_consent))},confirmButton={TextButton(onClick={
            wakeConsent=false
            if(voiceContext.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)startWake() else wakePermission.launch(Manifest.permission.RECORD_AUDIO)
        }){Text(stringResource(R.string.continue_action))}},dismissButton={TextButton(onClick={wakeConsent=false}){Text(stringResource(R.string.cancel_action))}})
        LaunchedEffect(voiceRequest) { if (voiceRequest > 0) listen() }
        fun startFloating() {
            SessionStore.language = language
            try { voiceContext.startForegroundService(Intent(voiceContext, FloatingGuidanceService::class.java)) }
            catch (_: RuntimeException) { Toast.makeText(voiceContext, R.string.floating_failed, Toast.LENGTH_LONG).show() }
        }
        val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { startFloating() }
        fun enableFloating() {
            if (Build.VERSION.SDK_INT >= 33 && voiceContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else startFloating()
        }
        val overlayPermission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (Settings.canDrawOverlays(voiceContext)) enableFloating()
        }
        LaunchedEffect(session?.id, session?.stepIndex, session?.state, session?.repeatCount, floating) {
            val current = session
            if (!sharing && !floating && current != null && !current.terminal && current.state != AssistantState.PAUSED) {
                val key = if (current.state == AssistantState.NEEDS_CLARIFICATION) current.step.clarification else current.lastInstruction
                val config = Configuration(voiceContext.resources.configuration).apply { setLocale(Locale.forLanguageTag("hi")) }
                voice.speak(voiceContext.createConfigurationContext(config).getString(contentStrings.getValue(key)))
            } else voice.stop()
        }
        val toggleFloating: () -> Unit = {
            if (floating) voiceContext.stopService(Intent(voiceContext, FloatingGuidanceService::class.java))
            else if (Settings.canDrawOverlays(voiceContext)) enableFloating()
            else overlayPermission.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${voiceContext.packageName}")))
        }
        MaterialTheme(colorScheme = lightColorScheme(
            primary = Indigo, onPrimary = Color.White, background = WarmWhite,
            surface = Color.White, onSurface = Color(0xFF20243B),
            secondaryContainer = Color(0xFFEAECF8), onSecondaryContainer = Indigo,
            outline = Color(0xFFDDE0EA), surfaceVariant = Color(0xFFF0F1F6),
        )) {
            Surface(Modifier.fillMaxSize(), color = WarmWhite) {
                BackHandler(enabled = settingsOpen || session != null) {
                    if (settingsOpen) settingsOpen = false
                    else if (session?.terminal == true) model.close()
                    else model.send(Command.STOP)
                }
                val scroll = rememberScrollState()
                LaunchedEffect(settingsOpen, session?.id) { scroll.scrollTo(0) }
                Column(Modifier.safeDrawingPadding().fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.widthIn(max=600.dp).fillMaxWidth().padding(horizontal=24.dp, vertical=12.dp), verticalAlignment=Alignment.CenterVertically) {
                        Surface(shape=RoundedCornerShape(12.dp), color=Indigo) {
                            Text("S", Modifier.padding(horizontal=12.dp, vertical=6.dp), color=Color.White, fontWeight=FontWeight.SemiBold, fontSize=22.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.app_name), Modifier.weight(1f), style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.SemiBold)
                        if(settingsOpen) TextButton(onClick={settingsOpen=false}) { Text(stringResource(R.string.back)) }
                        else IconButton(onClick={settingsOpen=true}) { Icon(Icons.Outlined.Settings, stringResource(R.string.settings), tint=Indigo) }
                    }
                    Column(Modifier.widthIn(max=600.dp).fillMaxWidth().weight(1f).verticalScroll(scroll).padding(horizontal=24.dp,vertical=12.dp), verticalArrangement=Arrangement.spacedBy(18.dp)) {
                        if(settingsOpen) {
                            SettingsScreen(language,settingsError,model::setLanguage)
                            AiConnectionPanel()
                            Text(stringResource(R.string.recognition_language),style=MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected=voice.recognitionLocale=="hi-IN",onClick={voice.recognitionLocale="hi-IN";model.setRecognitionLocale("hi-IN")},label={Text(stringResource(R.string.recognition_hindi))})
                                FilterChip(selected=voice.recognitionLocale=="en-IN",onClick={voice.recognitionLocale="en-IN";model.setRecognitionLocale("en-IN")},label={Text(stringResource(R.string.recognition_english))})
                            }
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text(stringResource(R.string.voice_on),Modifier.weight(1f))
                                Switch(checked=voice.enabled,onCheckedChange={voice.enabled=it;SessionStore.speechEnabled.value=it;if(!it)voice.stop()})
                            }
                            Text(stringResource(R.string.voice_speed))
                            Slider(value=voice.speed,onValueChange={voice.speed=it;SessionStore.speechSpeed=it},valueRange=0.7f..1.3f)
                            Text(stringResource(R.string.floating_permission),style=MaterialTheme.typography.bodySmall,color=Color(0xFF666B80))
                            Text(stringResource(R.string.voice_privacy),style=MaterialTheme.typography.bodySmall,color=Color(0xFF666B80))
                        } else {
                            if(session == null) {
                                HomeScreen(language,model::start,listen,voice.listening,voice.status,voice)
                            } else {
                                if(sharing) {
                                    Text(stringResource(R.string.live_guidance),style=MaterialTheme.typography.headlineSmall)
                                    Surface(color=Color.White,shape=RoundedCornerShape(24.dp)) {
                                        Text(screenGuide?.instruction?:stringResource(R.string.analyze_screen),Modifier.fillMaxWidth().padding(24.dp),style=MaterialTheme.typography.headlineSmall)
                                    }
                                    if(screenGuide!=null)Text(screenGuide!!.description,style=MaterialTheme.typography.bodySmall)
                                    Button(onClick={ScreenContextStore.request()},enabled=!screenBusy && session?.state!=AssistantState.PAUSED,modifier=Modifier.fillMaxWidth()) {Text(stringResource(if(screenBusy)R.string.analyzing_screen else R.string.analyze_screen))}
                                    OutlinedButton(onClick={model.send(if(session?.state==AssistantState.PAUSED)Command.RESUME else Command.PAUSE)},modifier=Modifier.fillMaxWidth()){Text(stringResource(if(session?.state==AssistantState.PAUSED)R.string.resume else R.string.pause))}
                                    TextButton(onClick={model.send(Command.COMPLETE);ScreenContextStore.stopRequests.value++}){Text(stringResource(R.string.task_finished))}
                                    TextButton(onClick={model.send(Command.STOP);model.close();ScreenContextStore.stopRequests.value++}){Text(stringResource(R.string.stop))}
                                } else GuidanceScreen(session!!,model::send,model::close)
                                if(session?.terminal != true) {
                                    Button(onClick=listen,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp),shape=RoundedCornerShape(18.dp)) {
                                        Icon(Icons.Outlined.MicNone,null);Spacer(Modifier.width(8.dp));Text(stringResource(R.string.mic_label))
                                    }
                                    VoiceStatus(voice.status)
                                    SpeechFeedback(voice)
                                }
                            }
                            FeatureActions(floating,toggleFloating,sharing,toggleScreen,handsFree,toggleWake)
                            if(handsFree)Text(stringResource(when(wakeStatus){"armed"->R.string.wake_armed;"loading"->R.string.wake_loading;"listening"->R.string.voice_listening;"speaking"->R.string.voice_speaking;else->R.string.wake_error}),style=MaterialTheme.typography.bodySmall,color=Indigo)
                            val handsFreeResult by WakeState.result.collectAsStateWithLifecycle()
                            handsFreeResult?.let { result ->
                                if(result.heard.isNotBlank())Text(stringResource(R.string.hands_free_heard,result.heard),style=MaterialTheme.typography.bodyMedium)
                                if(result.status!=R.string.voice_ready)VoiceStatus(result.status)
                            }
                            if(screenError!=null)Text(stringResource(screenErrorMessage(screenError!!)),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
                            if(sharing && session==null)Button(onClick={ScreenContextStore.request()},enabled=!screenBusy,modifier=Modifier.fillMaxWidth()){Text(stringResource(if(screenBusy)R.string.analyzing_screen else R.string.analyze_screen))}
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeechFeedback(voice: VoiceController) {
    if(voice.listening || voice.transcript.isNotBlank()) {
        Surface(color=Color.White,shape=RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                if(voice.listening) {
                    Text(stringResource(if(voice.hasAudioLevels)R.string.audio_input_level else R.string.audio_waiting),style=MaterialTheme.typography.labelMedium)
                    LinearProgressIndicator(progress={voice.audioLevel},modifier=Modifier.fillMaxWidth())
                }
                if(voice.transcript.isNotBlank()) {
                    Text(stringResource(R.string.heard_words),style=MaterialTheme.typography.labelMedium,color=Indigo)
                    Text(voice.transcript,style=MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun VoiceStatus(status: Int) {
    Text(stringResource(status),modifier=Modifier.fillMaxWidth().semantics { liveRegion=LiveRegionMode.Polite },style=MaterialTheme.typography.bodySmall,color=Color(0xFF666B80))
}

@Composable
private fun FeatureActions(floating: Boolean, toggleFloating: () -> Unit, sharing:Boolean, toggleScreen:()->Unit, handsFree:Boolean, toggleWake:()->Unit) {
    Surface(color=Color.White,shape=RoundedCornerShape(24.dp),border=BorderStroke(1.dp,Color(0xFFE7E9F0))) {
        Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.stay_with_you),style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                FeatureTile(stringResource(if(floating) R.string.hide_floating else R.string.enable_floating),Icons.Outlined.OpenInNew,floating,toggleFloating,Modifier.weight(1f))
                FeatureTile(stringResource(if(sharing) R.string.screen_stop else R.string.screen_start),Icons.Outlined.Visibility,sharing,toggleScreen,Modifier.weight(1f))
                FeatureTile(stringResource(if(handsFree) R.string.wake_stop else R.string.wake_start),Icons.Outlined.Hearing,handsFree,toggleWake,Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FeatureTile(label:String,icon:androidx.compose.ui.graphics.vector.ImageVector,active:Boolean,onClick:()->Unit,modifier:Modifier) {
    Surface(onClick=onClick,modifier=modifier,shape=RoundedCornerShape(16.dp),color=if(active)Color(0xFFEAECF8)else Color(0xFFF5F6FA)) {
        Column(Modifier.padding(horizontal=6.dp,vertical=14.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Icon(icon,null,Modifier.size(22.dp),tint=Indigo)
            Text(label,style=MaterialTheme.typography.labelSmall,color=Indigo,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun Localized(language: Language, content: @Composable () -> Unit) {
    // Capture Activity-backed owners before replacing LocalContext with a resource context.
    val activityResultOwner = requireNotNull(LocalActivityResultRegistryOwner.current)
    val backPressedOwner = requireNotNull(LocalOnBackPressedDispatcherOwner.current)
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val configuration = remember(baseConfiguration, language) {
        Configuration(baseConfiguration).apply { setLocale(Locale.forLanguageTag(language.tag)) }
    }
    val context = remember(baseContext, configuration) { baseContext.createConfigurationContext(configuration) }
    CompositionLocalProvider(
        LocalActivityResultRegistryOwner provides activityResultOwner,
        LocalOnBackPressedDispatcherOwner provides backPressedOwner,
        LocalContext provides context,
        LocalConfiguration provides configuration,
        content = content,
    )
}

@Composable
private fun Content(key: String, prominent: Boolean = false) {
    Text(stringResource(contentStrings.getValue(key)), style = if (prominent) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge)
}

@Composable
private fun DemoBadge() {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp)) {
        Text(stringResource(R.string.demo_badge), Modifier.padding(12.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun HomeScreen(language: Language, start: (WorkflowId) -> Unit, listen: () -> Unit, listening: Boolean, status: Int, voice: VoiceController) {
    Text(stringResource(R.string.eyebrow),style=MaterialTheme.typography.labelMedium,color=Indigo,letterSpacing=1.5.sp)
    Text(stringResource(R.string.home_prompt),fontSize=32.sp,lineHeight=39.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-0.8).sp)
    Text(stringResource(R.string.home_support),style=MaterialTheme.typography.bodyMedium,color=Color(0xFF74798B))
    Column(Modifier.fillMaxWidth().padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Surface(color=Color(0xFFEAECF7),shape=CircleShape,modifier=Modifier.size(112.dp)) {
            Box(contentAlignment=Alignment.Center) {
                FilledIconButton(onClick=listen,modifier=Modifier.size(86.dp)) {
                    Icon(Icons.Outlined.MicNone,stringResource(R.string.mic_label),Modifier.size(34.dp))
                }
            }
        }
        Text(stringResource(if(listening) R.string.voice_listening else R.string.voice_soon),style=MaterialTheme.typography.labelLarge,color=Indigo)
        Surface(color=Color.White,shape=RoundedCornerShape(50)) {
            Text(stringResource(if(language==Language.HINDI) R.string.hindi else R.string.hinglish),Modifier.padding(horizontal=14.dp,vertical=5.dp),style=MaterialTheme.typography.labelSmall,color=Color(0xFF74798B))
        }
    }
    SpeechFeedback(voice)
    if(status != R.string.voice_ready) VoiceStatus(status)
    Text(stringResource(R.string.try_task),style=MaterialTheme.typography.labelLarge,color=Color(0xFF74798B))
    DemoWorkflowRepository.workflows.forEachIndexed { index, workflow ->
        Surface(onClick={start(workflow.id)},color=Color.White,shape=RoundedCornerShape(20.dp),border=BorderStroke(1.dp,Color(0xFFE7E9F0))) {
            Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                Surface(color=if(index==1) Color(0xFFECF3EF) else Color(0xFFEEF0FA),shape=RoundedCornerShape(12.dp)) {
                    Icon(when(index){0->Icons.Outlined.Image;1->Icons.Outlined.TextFields;else->Icons.Outlined.Visibility},null,Modifier.padding(10.dp).size(20.dp),tint=Indigo)
                }
                Spacer(Modifier.width(14.dp))
                Text(stringResource(contentStrings.getValue(workflow.title)),Modifier.weight(1f),style=MaterialTheme.typography.titleSmall)
                Icon(Icons.Outlined.ChevronRight,null,tint=Color(0xFF9DA2B3),modifier=Modifier.size(20.dp))
            }
        }
    }
    Text(stringResource(R.string.demo_short),style=MaterialTheme.typography.bodySmall,color=Color(0xFF8A8FA0))
}

@Composable
private fun GuidanceScreen(session: GuidanceSession, send: (Command) -> Unit, close: () -> Unit) {
    DemoBadge()
    Content(session.workflow.title)
    if (session.terminal) {
        val completed = session.state == AssistantState.COMPLETED
        Text(stringResource(if (completed) R.string.completed else R.string.cancelled), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(if(session.mode==GuidanceMode.LIVE){if(completed)R.string.live_completed_detail else R.string.live_cancelled_detail}else{if(completed)R.string.completed_detail else R.string.cancelled_detail}))
        Button(onClick = close, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(stringResource(R.string.home)) }
        return
    }
    Text(stringResource(R.string.step_count, session.stepIndex + 1, session.workflow.steps.size), style = MaterialTheme.typography.labelLarge)
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(24.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Content(session.lastInstruction, prominent = true)
            Text(stringResource(when (session.state) {
                AssistantState.PAUSED -> R.string.status_paused
                AssistantState.NEEDS_CLARIFICATION -> R.string.status_clarify
                else -> R.string.status_waiting
            }), style = MaterialTheme.typography.labelLarge)
        }
    }
    OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.sample_screen), style = MaterialTheme.typography.labelSmall)
            Content(session.currentObservation)
        }
    }
    if (session.repeatCount > 0) Text(
        stringResource(R.string.repeat_feedback, session.repeatCount),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodySmall,
    )
    val waiting = session.state == AssistantState.WAITING_FOR_USER_ACTION
    Button(onClick = { send(Command.NEXT) }, enabled = waiting, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text(stringResource(if (session.stepIndex == session.workflow.steps.lastIndex) R.string.finish else R.string.next))
    }
    OutlinedButton(onClick = { send(Command.REPEAT) }, enabled = waiting, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.repeat)) }
    OutlinedButton(onClick = { send(if (session.state == AssistantState.PAUSED) Command.RESUME else Command.PAUSE) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(stringResource(if (session.state == AssistantState.PAUSED) R.string.resume else R.string.pause))
    }
    OutlinedButton(onClick = { send(Command.CLARIFY) }, enabled = waiting, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.clarify)) }
    TextButton(onClick = { send(Command.PREVIOUS) }, enabled = waiting && session.stepIndex > 0, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.previous)) }
    TextButton(onClick = { send(Command.STOP) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.stop)) }
    if (session.state == AssistantState.NEEDS_CLARIFICATION) AlertDialog(
        onDismissRequest = { send(Command.DISMISS_CLARIFICATION) },
        title = { Text(stringResource(R.string.clarification_title)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Content(session.step.clarification)
            Text(stringResource(R.string.clarification_note), style = MaterialTheme.typography.bodySmall)
        } },
        confirmButton = { TextButton(onClick = { send(Command.DISMISS_CLARIFICATION) }) { Text(stringResource(R.string.continue_step)) } },
    )
}

@Composable
private fun SettingsScreen(language: Language, error: Boolean, select: (Language) -> Unit) {
    Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium)
    Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
    Language.entries.forEach { option ->
        // A single accessible toggle target rather than separate radio and row targets.
        FilterChip(selected = language == option, onClick = { select(option) },
            label = { Text(stringResource(if (option == Language.HINDI) R.string.hindi else R.string.hinglish)) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp))
    }
    if (error) Text(stringResource(R.string.save_error), color = MaterialTheme.colorScheme.error)
    Text(stringResource(R.string.language_note), style = MaterialTheme.typography.bodySmall)
    HorizontalDivider()
    Text(stringResource(R.string.demo_setting))
    Text(stringResource(R.string.voice_status))
    Text(stringResource(R.string.capture_status))
    Text(stringResource(R.string.overlay_status))
    HorizontalDivider()
    Text(stringResource(R.string.privacy), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.privacy_detail))
}
