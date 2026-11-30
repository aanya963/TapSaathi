package `in`.tapsaath.voice

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.*
import `in`.tapsaath.MainActivity
import `in`.tapsaath.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.json.JSONObject
import java.io.File

object WakeState {
    val enabled=MutableStateFlow(false)
    val status=MutableStateFlow("off")
    /** How the last hands-free command ended, so the app and floating panel can show it. */
    val result=MutableStateFlow<HandsFreeResult?>(null)
}
data class HandsFreeResult(val status:Int,val heard:String)
/** Opt-in foreground microphone session; wake audio stays local, never stored. */
class WakeWordService:Service(),RecognitionListener {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var model:Model?=null
    private var detector:SpeechService?=null
    private var recognizer:Recognizer?=null
    private lateinit var voice:VoiceController
    private var voiceBusy=false
    private var stopping=false
    private var lastWake=0L
    private var resumeJob:Job?=null
    override fun onBind(intent:Intent?)=null
    override fun onCreate(){super.onCreate()}
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(intent?.action=="STOP"){stopSelf();return START_NOT_STICKY}
        if(WakeState.enabled.value) {
            if(intent?.action=="LISTEN"){pauseDetector();voice.recognitionLocale=`in`.tapsaath.data.SessionStore.recognitionLocale;voice.listen()}
            return START_NOT_STICKY
        }
        try {
            getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("wake",getString(R.string.wake_title),NotificationManager.IMPORTANCE_LOW))
            val stop=PendingIntent.getService(this,11,Intent(this,javaClass).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE)
            val open=PendingIntent.getActivity(this,12,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
            val notification=Notification.Builder(this,"wake").setSmallIcon(R.drawable.ic_launcher).setContentTitle(getString(R.string.wake_title))
                .setContentText(getString(R.string.wake_notification)).setContentIntent(open).setOngoing(true)
                .addAction(Notification.Action.Builder(null,getString(R.string.wake_stop),stop).build()).build()
            if(Build.VERSION.SDK_INT>=30)startForeground(44,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE) else startForeground(44,notification)
            WakeState.enabled.value=true;WakeState.status.value="loading"
            voice=VoiceController(this){AssistantInput.handle(it)}
            AudioActivity.releaseWakeInput={pauseDetector()}
            voice.onListeningChanged={ active ->
                voiceBusy=active
                if(active){WakeState.result.value=null;pauseDetector();WakeState.status.value="listening"}else scheduleArm()
            }
            voice.onOutcome={ status,heard ->
                WakeState.result.value=HandsFreeResult(status,heard)
                // A text toast is visible even when another app is in front.
                if(status!=R.string.voice_ready)android.widget.Toast.makeText(this,status,android.widget.Toast.LENGTH_LONG).show()
                // If recognition never started, nothing else would re-arm the wake phrase.
                voiceBusy=false;scheduleArm()
                if(status!=R.string.voice_ready){
                    // Someone using hands-free may not be looking at the screen. Speech output is Hindi.
                    val hindi=createConfigurationContext(android.content.res.Configuration(resources.configuration).apply{setLocale(java.util.Locale.forLanguageTag("hi"))})
                    voice.enabled=`in`.tapsaath.data.SessionStore.speechEnabled.value
                    voice.speak(hindi.getString(status))
                }
            }
            scope.launch {
                var opened:Model?=null
                try {
                    model=withContext(Dispatchers.IO){
                        val folder=File(filesDir,"wake-model-v015")
                        if(!File(folder,"complete").exists()){
                            folder.deleteRecursively();folder.mkdirs()
                            copyAssets("wake-model",folder)
                            File(folder,"complete").writeText("ready")
                        }
                        Model(folder.absolutePath).also{opened=it}
                    }
                    scheduleArm()
                }catch(error:Exception){if(model==null)opened?.close();if(error is CancellationException)throw error;WakeState.status.value="model_error";stopSelf()}
            }
            scope.launch { combine(AudioActivity.speaking,AudioActivity.recording){s,r->s||r}.collect { busy ->
                if(busy){pauseDetector();WakeState.status.value=if(AudioActivity.recording.value)"listening"else"speaking"}else scheduleArm()
            } }
        }catch(_:Exception){WakeState.status.value="microphone_error";stopSelf()}
        return START_NOT_STICKY
    }
    private fun copyAssets(path:String,dest:File){
        val children=assets.list(path)?:emptyArray()
        if(children.isEmpty()){dest.parentFile?.mkdirs();assets.open(path).use { input -> dest.outputStream().use(input::copyTo) }}
        else {dest.mkdirs();children.forEach { copyAssets("$path/$it",File(dest,it)) }}
    }
    private fun pauseDetector(){
        resumeJob?.cancel();resumeJob=null
        detector?.stop();detector?.shutdown();detector=null
        recognizer?.close();recognizer=null
    }
    private fun scheduleArm(){
        resumeJob?.cancel()
        if(stopping)return
        resumeJob=scope.launch {
            delay(1000)
            if(model==null||voiceBusy||AudioActivity.speaking.value||AudioActivity.recording.value||stopping)return@launch
            if(detector!=null)return@launch
            try {
                recognizer=Recognizer(requireNotNull(model),16000f,"[\"hello assistant\",\"[unk]\"]")
                detector=SpeechService(requireNotNull(recognizer),16000f)
                detector!!.startListening(this@WakeWordService)
                WakeState.status.value="armed"
            }catch(_:Exception){WakeState.status.value="microphone_error";stopSelf()}
        }
    }
    private fun heard(json:String?) {
        if(stopping||voiceBusy||AudioActivity.speaking.value)return
        val output=try{JSONObject(json?:"{}")}catch(_:Exception){return}
        val text=output.optString("text",output.optString("partial","")).trim()
        if(text!="hello assistant"||SystemClock.elapsedRealtime()-lastWake<5000)return
        lastWake=SystemClock.elapsedRealtime();pauseDetector();WakeState.status.value="listening"
        try {
            val tone=android.media.ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION,65)
            tone.startTone(android.media.ToneGenerator.TONE_PROP_BEEP,80)
            Handler(mainLooper).postDelayed({tone.release()},150)
        }catch(_:RuntimeException){}
        voiceBusy=true
        Handler(mainLooper).postDelayed({if(!stopping){voice.recognitionLocale=`in`.tapsaath.data.SessionStore.recognitionLocale;voice.listen()}},250)
    }
    override fun onPartialResult(hypothesis:String?){heard(hypothesis)}
    override fun onResult(hypothesis:String?){heard(hypothesis)}
    override fun onFinalResult(hypothesis:String?){heard(hypothesis)}
    override fun onError(exception:Exception?){WakeState.status.value="microphone_error";stopSelf()}
    override fun onTimeout(){scheduleArm()}
    override fun onDestroy(){
        stopping=true;AudioActivity.releaseWakeInput=null;scope.cancel();pauseDetector()
        if(::voice.isInitialized)voice.close()
        model?.close();model=null;WakeState.enabled.value=false;WakeState.result.value=null
        if(WakeState.status.value !in listOf("model_error","microphone_error"))WakeState.status.value="off"
        super.onDestroy()
    }
}
