package `in`.tapsaath.capture

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.*
import android.os.*
import `in`.tapsaath.MainActivity
import `in`.tapsaath.R
import `in`.tapsaath.ai.*
import `in`.tapsaath.data.SessionStore
import `in`.tapsaath.ui.contentStrings
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.suspendCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ScreenCaptureService : Service() {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val worker=HandlerThread("screen-frame")
    private lateinit var frameHandler: Handler
    private var projection: MediaProjection?=null
    private var display: VirtualDisplay?=null
    private var reader: ImageReader?=null
    private val requested=AtomicBoolean(false)
    private val processing=AtomicBoolean(false)
    private val ocr=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    @Volatile private var api:GuidanceApiClient?=null
    private var lastRequest=0L
    private var stopped=false
    private var activeBitmap: Bitmap?=null
    private var notification: Notification.Builder?=null
    private var voice: `in`.tapsaath.voice.VoiceController?=null
    override fun onBind(intent: Intent?)=null
    private val callback=object:MediaProjection.Callback(){
        override fun onStop(){stopSelf()}
        override fun onCapturedContentResize(width: Int,height: Int) {
            if(display!=null && !stopped) configureReader(width,height)
        }
    }
    override fun onCreate(){super.onCreate();worker.start();frameHandler=Handler(worker.looper)}
    override fun onStartCommand(intent: Intent?,flags:Int,startId:Int):Int {
        if(intent?.action=="STOP"){stopSelf();return START_NOT_STICKY}
        if(projection!=null)return START_NOT_STICKY
        try {
            val connection=AiConnectionStore(this).load()
            require(connection.valid){"SETUP_REQUIRED"}
            val notificationManager=getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(NotificationChannel("screen",getString(R.string.screen_title),NotificationManager.IMPORTANCE_LOW))
            val stop=PendingIntent.getService(this,3,Intent(this,javaClass).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE)
            val open=PendingIntent.getActivity(this,4,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
            val builder=Notification.Builder(this,"screen").setSmallIcon(R.drawable.ic_launcher).setContentTitle(getString(R.string.screen_title))
                .setContentText(getString(R.string.screen_notification)).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
                .addAction(Notification.Action.Builder(null,getString(R.string.screen_stop),stop).build())
            notification=builder
            if(Build.VERSION.SDK_INT>=29)startForeground(43,builder.build(),ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION) else startForeground(43,builder.build())
            val data=if(Build.VERSION.SDK_INT>=33)intent?.getParcelableExtra("consent",Intent::class.java) else @Suppress("DEPRECATION") intent?.getParcelableExtra("consent")
            requireNotNull(data)
            val code=intent?.getIntExtra("result",Activity.RESULT_CANCELED)?:Activity.RESULT_CANCELED
            require(code==Activity.RESULT_OK)
            projection=getSystemService(MediaProjectionManager::class.java).getMediaProjection(code,data)
            projection!!.registerCallback(callback,Handler(mainLooper))
            val metrics=resources.displayMetrics
            configureReader(metrics.widthPixels,metrics.heightPixels)
            SessionStore.useLiveContext()
            ScreenContextStore.sharing.value=true
            ScreenContextStore.error.value=null
            voice=`in`.tapsaath.voice.VoiceController(this) { false }
            observeReplies()
            scope.launch {
                val initial=ScreenContextStore.stopRequests.value
                ScreenContextStore.stopRequests.collect { if(it!=initial)stopSelf() }
            }
            scope.launch {
                var previousTask=SessionStore.session.value?.id
                SessionStore.session.collect { session ->
                    if(session?.id!=previousTask){previousTask=session?.id;ScreenContextStore.guide.value=null;ScreenContextStore.error.value=null;ScreenContextStore.question=null}
                    if(session!=null && session.mode!=`in`.tapsaath.domain.GuidanceMode.LIVE)SessionStore.useLiveContext()
                }
            }
            scope.launch {
                var last=ScreenContextStore.requests.value
                ScreenContextStore.requests.collect { value ->
                    if(value!=last){last=value;capture()}
                }
            }
        }catch(_:Exception){ScreenContextStore.error.value="SETUP_OR_CAPTURE_FAILED";stopSelf()}
        return START_NOT_STICKY
    }
    private fun configureReader(rawWidth:Int,rawHeight:Int) {
        // Setting a new surface can fire the resize callback again, so an unchanged size must be a no-op.
        val size=CaptureSize.next(rawWidth,rawHeight,reader?.let { CaptureSize(it.width,it.height) })?:return
        attachSurface(size)
    }
    /** Connects a new buffer to the display. Android sends the current screen to a newly connected surface. */
    private fun attachSurface(size: CaptureSize) {
        val (width,height)=size
        val old=reader
        old?.setOnImageAvailableListener(null,null)
        val fresh=ImageReader.newInstance(width,height,android.graphics.PixelFormat.RGBA_8888,2)
        reader=fresh
        fresh.setOnImageAvailableListener({ source ->
            val image=try{source.acquireLatestImage()}catch(_:IllegalStateException){null}?:return@setOnImageAvailableListener
            try {
                if(!requested.compareAndSet(true,false)||!processing.compareAndSet(false,true))return@setOnImageAvailableListener
                val plane=image.planes[0];val pixelStride=plane.pixelStride;val rowStride=plane.rowStride
                require(pixelStride==4)
                val paddedWidth=rowStride/pixelStride
                val padded=Bitmap.createBitmap(paddedWidth,image.height,Bitmap.Config.ARGB_8888)
                padded.copyPixelsFromBuffer(plane.buffer)
                val bitmap=Bitmap.createBitmap(padded,0,0,image.width,image.height)
                if(bitmap!==padded)padded.recycle()
                scope.launch { analyze(bitmap) }
            }catch(error:Exception){trace("failed: CAPTURE_FAILED (${error.javaClass.simpleName})");processing.set(false);scope.launch{ScreenContextStore.busy.value=false;ScreenContextStore.overlayHidden.value=false;ScreenContextStore.error.value="CAPTURE_FAILED"}}
            finally{image.close()}
        },frameHandler)
        if(display==null) display=projection!!.createVirtualDisplay("TapSaathScreen",width,height,resources.displayMetrics.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,fresh.surface,null,frameHandler)
        else { display!!.resize(width,height,resources.displayMetrics.densityDpi);display!!.surface=fresh.surface }
        // A frame from the old buffer may still be being read on the frame thread; close it after that.
        if(old!=null)frameHandler.post { old.close() }
    }
    /**
     * Presents a reply from this service, because the app screen is paused while another app is in front.
     * The floating assistant speaks for itself when it is on, but some system screens hide its panel.
     */
    private fun deliver(shown: String, spoken: String) {
        val builder=notification ?: return
        getSystemService(NotificationManager::class.java).notify(43,builder.setContentText(shown).setStyle(Notification.BigTextStyle().bigText(shown)).build())
        if(SessionStore.overlayActive.value)return
        android.widget.Toast.makeText(this,shown,android.widget.Toast.LENGTH_LONG).show()
        say(spoken)
    }
    private fun say(text: String) {
        val speaker=voice ?: return
        speaker.enabled=SessionStore.speechEnabled.value;speaker.speed=SessionStore.speechSpeed
        speaker.speak(text)
        trace("speaking from screen service")
    }
    private fun textIn(tag: String, id: Int) = createConfigurationContext(
        android.content.res.Configuration(resources.configuration).apply { setLocale(java.util.Locale.forLanguageTag(tag)) }).getString(id)
    private fun paused() = SessionStore.session.value?.state==`in`.tapsaath.domain.AssistantState.PAUSED
    private fun observeReplies() {
        scope.launch { ScreenContextStore.guide.collect { guide -> if(guide!=null && !paused())deliver(guide.instruction,guide.spoken) } }
        scope.launch { ScreenContextStore.error.collect { code ->
            if(code!=null){
                val id=`in`.tapsaath.ui.screenErrorMessage(code)
                // Speech output is Hindi.
                deliver(textIn(SessionStore.language.tag,id),textIn("hi",id))
            }
        } }
        scope.launch {
            var previous=ScreenContextStore.repeats.value
            ScreenContextStore.repeats.collect { count ->
                if(count!=previous){previous=count;if(!SessionStore.overlayActive.value && !paused())ScreenContextStore.guide.value?.let { say(it.spoken) }}
            }
        }
        scope.launch { SessionStore.session.collect { if(paused() || !SessionStore.speechEnabled.value)voice?.stop() } }
    }
    /** Debug diagnostics. Never pass screen text, tokens or user speech. */
    private fun trace(message:String){ if(`in`.tapsaath.BuildConfig.DEBUG)android.util.Log.i("TapSaathScreen",message) }
    private fun capture() {
        trace("analysis requested")
        if(ScreenContextStore.busy.value)return
        if(SystemClock.elapsedRealtime()-lastRequest<8000){ScreenContextStore.error.value="WAIT_BETWEEN_ANALYSES";return}
        lastRequest=SystemClock.elapsedRealtime();ScreenContextStore.busy.value=true
        ScreenContextStore.error.value=null;ScreenContextStore.overlayHidden.value=true
        scope.launch {
            delay(450);requested.set(true)
            // A still screen produces no new frames, and earlier ones were discarded. Ask for the current one.
            // This runs only once per tap; the resize callback it may trigger is ignored for an unchanged size.
            try { reader?.let { attachSurface(CaptureSize(it.width,it.height)) } }
            catch(_:RuntimeException){trace("could not refresh the capture surface")}
            delay(4000)
            if(requested.compareAndSet(true,false)){
                trace("no frame within 4s")
                ScreenContextStore.busy.value=false;ScreenContextStore.overlayHidden.value=false;ScreenContextStore.error.value="NO_FRAME"
            }
        }
    }
    private suspend fun analyze(bitmap: Bitmap) {
        activeBitmap=bitmap
        try {
            // This is only a conservative warning, never a promise of perfect redaction.
            val recognized=suspendCoroutine<com.google.mlkit.vision.text.Text> { continuation ->
                ocr.process(InputImage.fromBitmap(bitmap,0)).addOnSuccessListener { continuation.resume(it) }
                    .addOnFailureListener { continuation.resumeWithException(it) }
            }
            val visible=recognized.text
            trace("frame ${bitmap.width}x${bitmap.height}, text characters=${visible.length}")
            val sensitive=Regex("(?i)\\b(password|passcode|otp|one.time.password|credit.card|debit.card|bank.account|cvv|upi.pin|captcha|aadhaar)\\b|पासवर्ड|ओटीपी|आधार")
            require(!sensitive.containsMatchIn(visible)){"SENSITIVE_SCREEN_BLOCKED"}
            require(visible.isNotBlank()){"SCREEN_BLANK_OR_PROTECTED"}
            val session=SessionStore.session.value
            if(session?.state==`in`.tapsaath.domain.AssistantState.PAUSED)return
            val task=SessionStore.userTask.ifBlank { session?.let { getString(contentStrings.getValue(it.workflow.title)) }?:"Explain the visible screen and ask what I want to do" }
            val instruction=ScreenContextStore.guide.value?.instruction ?: session?.lastInstruction?.let { getString(contentStrings.getValue(it)) }?:"Observe the current screen. Do not assume progress."
            val guide=withContext(Dispatchers.IO){
                val client=GuidanceApiClient(AiConnectionStore(this@ScreenCaptureService).load());api=client
                if(stopped){client.cancel();throw CancellationException()}
                client.analyze(bitmap,task,instruction,(session?.language?:SessionStore.language).tag,ScreenContextStore.question)}
            trace("reply received, confidence=${guide.confidence}, sensitive=${guide.sensitive}")
            if(SessionStore.session.value?.id!=session?.id || SessionStore.session.value?.state==`in`.tapsaath.domain.AssistantState.PAUSED){trace("reply discarded: task changed or paused");return}
            if(guide.sensitive){ScreenContextStore.guide.value=null;ScreenContextStore.error.value="SENSITIVE_SCREEN_BLOCKED"}
            else ScreenContextStore.guide.value=guide.copy(elements=guide.elements.mapNotNull { element ->
                if(guide.confidence<0.85)return@mapNotNull null
                val line=recognized.textBlocks.flatMap { it.lines }.firstOrNull { it.text.trim().equals(element.label.trim(),ignoreCase=true) }?:return@mapNotNull null
                val box=line.boundingBox?:return@mapNotNull null
                element.copy(bounds=listOf(box.left.toFloat()/bitmap.width,box.top.toFloat()/bitmap.height,box.width().toFloat()/bitmap.width,box.height().toFloat()/bitmap.height))
            })
            // Completion and step advancement are never inferred from a screenshot difference.
        }catch(error:Exception){if(error is CancellationException)throw error
            val code=error.message?.takeIf { it.matches(Regex("[A-Z_]+")) }?:"ANALYSIS_FAILED"
            // Only the code and exception type: messages could contain screen or connection details.
            trace("failed: $code (${error.javaClass.simpleName})")
            ScreenContextStore.error.value=code}
        finally {
            bitmap.recycle();activeBitmap=null;processing.set(false)
            ScreenContextStore.busy.value=false;ScreenContextStore.overlayHidden.value=false
        }
    }
    override fun onDestroy(){
        stopped=true;requested.set(false);api?.cancel();api=null;scope.cancel();ScreenContextStore.reset();SessionStore.endLiveSession()
        display?.release();display=null;reader?.close();reader=null
        projection?.unregisterCallback(callback);projection?.stop();projection=null
        voice?.close();voice=null;notification=null
        worker.quitSafely();ocr.close();super.onDestroy()
    }
}
