package `in`.tapsaath.overlay

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*
import `in`.tapsaath.MainActivity
import `in`.tapsaath.R
import `in`.tapsaath.data.SessionStore
import `in`.tapsaath.domain.*
import `in`.tapsaath.ui.contentStrings
import `in`.tapsaath.voice.VoiceController
import `in`.tapsaath.voice.WakeState
import `in`.tapsaath.voice.WakeWordService
import `in`.tapsaath.capture.ScreenContextStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import java.util.Locale
import kotlin.math.abs

/** Explicitly started from the visible Activity. No microphone or screen capture. */
class FloatingGuidanceService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var wm: WindowManager
    private lateinit var params: WindowManager.LayoutParams
    private var root: LinearLayout? = null
    private var windowAdded = false
    private var expanded = false
    private var highlight:android.view.View?=null
    private var dragging = false
    private var closeTarget: TextView? = null
    private var closeTargetActive: Boolean? = null
    private lateinit var voice: VoiceController
    private var lastSpeech = ""
    private val indigo = Color.rgb(52,63,133)
    override fun onBind(intent: Intent?) = null
    override fun onCreate() {
        super.onCreate()
        voice = VoiceController(this) { false }
        wm = getSystemService(WindowManager::class.java)
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 12; y = 170 }
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") { stopSelf(); return START_NOT_STICKY }
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        val channel = NotificationChannel("guidance", getString(R.string.floating_title), NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val open = PendingIntent.getActivity(this, 1, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val stop = PendingIntent.getService(this, 2, Intent(this, javaClass).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = Notification.Builder(this, "guidance")
            .setSmallIcon(R.drawable.ic_launcher).setContentTitle(getString(R.string.floating_title))
            .setContentText(getString(R.string.floating_notice)).setContentIntent(open).setOngoing(true)
            .addAction(Notification.Action.Builder(null, getString(R.string.hide_floating), stop).build()).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(42, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(42, notification)
        if (!SessionStore.overlayActive.value) {
            SessionStore.overlayActive.value = true
            render()
            scope.launch { ScreenContextStore.overlayHidden.collect { hidden ->
                root?.visibility=if(hidden)android.view.View.INVISIBLE else android.view.View.VISIBLE
                highlight?.visibility=if(hidden)android.view.View.INVISIBLE else android.view.View.VISIBLE
            } }
            scope.launch { ScreenContextStore.busy.collect { render() } }
            scope.launch { ScreenContextStore.error.collect { render() } }
            scope.launch { WakeState.status.collect { render() } }
            scope.launch { WakeState.result.collect { render() } }
            scope.launch { ScreenContextStore.guide.collect { guide ->
                render();showHighlight()
                if(guide!=null && SessionStore.session.value?.state!=AssistantState.PAUSED)voice.speak(guide.spoken)
            } }
            scope.launch { var previous=ScreenContextStore.repeats.value;ScreenContextStore.repeats.collect { count ->
                if(count!=previous){previous=count;if(SessionStore.session.value?.state!=AssistantState.PAUSED)ScreenContextStore.guide.value?.let{voice.speak(it.spoken)}}
            } }
            scope.launch { ScreenContextStore.sharing.collect { render();if(!it)showHighlight() } }
            scope.launch {
                SessionStore.speechEnabled.collect { enabled -> voice.enabled=enabled; if(!enabled) voice.stop() }
            }
            scope.launch {
                SessionStore.session.collect { session ->
                    render()
                    val key = session?.let { "${it.id}:${it.stepIndex}:${it.state}:${it.repeatCount}" } ?: ""
                    if (key != lastSpeech) {
                        lastSpeech = key
                        if (!ScreenContextStore.sharing.value && session != null && !session.terminal && session.state != AssistantState.PAUSED) {
                            val content = if (session.state == AssistantState.NEEDS_CLARIFICATION) session.step.clarification else session.lastInstruction
                            val hindi = createConfigurationContext(Configuration(resources.configuration).apply { setLocale(Locale.forLanguageTag("hi")) })
                            voice.speed=SessionStore.speechSpeed
                            voice.speak(hindi.getString(contentStrings.getValue(content)))
                        } else voice.stop()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }
    private fun localized(): Context {
        val language = SessionStore.session.value?.language ?: SessionStore.language
        return createConfigurationContext(Configuration(resources.configuration).apply { setLocale(Locale.forLanguageTag(language.tag)) })
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun render() {
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return }
        // Rebuilding the views would replace the handle under the finger and break the drag.
        if (dragging) return
        val ctx = localized()
        val box = root ?: LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10),dp(8),dp(10),dp(8))
            background = GradientDrawable().apply { setColor(Color.rgb(255,252,245)); cornerRadius = dp(22).toFloat(); setStroke(dp(1),indigo) }
            elevation = dp(8).toFloat()
        }.also { root = it }
        box.background=GradientDrawable().apply {
            setColor(if(expanded)Color.rgb(250,251,255)else indigo);cornerRadius=dp(24).toFloat()
            if(expanded)setStroke(dp(1),Color.rgb(224,228,240))
        }
        box.removeAllViews()
        params.width = if (expanded) minOf(dp(280), resources.displayMetrics.widthPixels - dp(24)) else dp(64)
        params.height = if(expanded) minOf(dp(450), resources.displayMetrics.heightPixels-dp(96)) else WindowManager.LayoutParams.WRAP_CONTENT
        if(expanded) params.x=params.x.coerceAtMost(maxOf(0,resources.displayMetrics.widthPixels-params.width))
        if(expanded) params.y=params.y.coerceAtMost(maxOf(0,resources.displayMetrics.heightPixels-params.height-dp(32)))
        val handle = TextView(this).apply {
            text = if (expanded) ctx.getString(R.string.floating_title) else if(WakeState.status.value=="listening") "…" else "S"
            textSize = if (expanded) 18f else 24f
            setTextColor(if(expanded)indigo else Color.WHITE); gravity = Gravity.CENTER
            contentDescription = ctx.getString(R.string.floating_drag)
            minHeight = dp(48)
            setOnClickListener { expanded = !expanded; render() }
        }
        var startX = 0; var startY = 0; var downX = 0f; var downY = 0f; var moved = false
        handle.setOnTouchListener { view, event ->
            when(event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { startX=params.x; startY=params.y; downX=event.rawX; downY=event.rawY; moved=false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx=event.rawX-downX; val dy=event.rawY-downY
                    if (abs(dx)+abs(dy)>dp(8)) moved=true
                    if(moved) {
                        if(!dragging){dragging=true;showCloseTarget()}
                        highlightCloseTarget(overCloseTarget(event.rawX,event.rawY))
                        params.x=(startX+dx.toInt()).coerceIn(0, maxOf(0,resources.displayMetrics.widthPixels-box.width))
                        params.y=(startY+dy.toInt()).coerceIn(0, maxOf(0,resources.displayMetrics.heightPixels-box.height-dp(32)))
                        try { wm.updateViewLayout(box,params) } catch (_: IllegalArgumentException) { stopSelf() }
                    }; true
                }
                MotionEvent.ACTION_UP -> {
                    if(!moved) view.performClick()
                    else {
                        val close=overCloseTarget(event.rawX,event.rawY)
                        endDrag()
                        // Closes only the floating assistant, the same as its Hide button.
                        if(close) stopSelf() else render()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> { if(dragging){endDrag();render()}; true }
                else -> true
            }
        }
        box.addView(handle)
        val content = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        if(expanded) box.addView(ScrollView(this).apply { addView(content) }, LinearLayout.LayoutParams(-1,0,1f))
        fun label(text: String) { content.addView(TextView(this).apply { this.text=text; textSize=16f; setTextColor(Color.rgb(32,36,57)); setPadding(dp(6),dp(6),dp(6),dp(6)) }) }
        fun button(text: String, enabled: Boolean = true, action: () -> Unit) {
            val button=Button(this).apply {
                this.text=text;isAllCaps=false;minHeight=dp(48);textSize=14f;isEnabled=enabled
                setTextColor(if(enabled)indigo else Color.GRAY)
                background=GradientDrawable().apply{setColor(Color.rgb(233,236,248));cornerRadius=dp(14).toFloat()}
                stateListAnimator=null;setPadding(dp(8),dp(8),dp(8),dp(8));setOnClickListener{action()}
            }
            content.addView(button,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(6);bottomMargin=dp(2)})
        }
        if (expanded) {
            val session = SessionStore.session.value
            label(ctx.getString(if(ScreenContextStore.sharing.value)R.string.screen_ai_notice else R.string.floating_notice))
            if(WakeState.enabled.value)label(ctx.getString(if(WakeState.status.value=="armed")R.string.wake_armed else if(WakeState.status.value=="listening")R.string.voice_listening else R.string.wake_loading))
            WakeState.result.value?.let { result ->
                if(result.heard.isNotBlank())label(ctx.getString(R.string.hands_free_heard,result.heard))
                if(result.status!=R.string.voice_ready)label(ctx.getString(result.status))
            }
            if(ScreenContextStore.sharing.value) {
                val guide=ScreenContextStore.guide.value
                if(guide!=null)label(guide.instruction)
                ScreenContextStore.error.value?.let { label(ctx.getString(`in`.tapsaath.ui.screenErrorMessage(it))) }
                button(ctx.getString(if(ScreenContextStore.busy.value)R.string.analyzing_screen else R.string.analyze_screen),!ScreenContextStore.busy.value && session?.state!=AssistantState.PAUSED){ScreenContextStore.request()}
                if(guide!=null)button(ctx.getString(R.string.repeat),session?.state!=AssistantState.PAUSED){voice.speak(guide.spoken)}
                if(session!=null){
                    button(ctx.getString(if(session.state==AssistantState.PAUSED)R.string.resume else R.string.pause)){SessionStore.send(if(session.state==AssistantState.PAUSED)Command.RESUME else Command.PAUSE)}
                    button(ctx.getString(R.string.task_finished)){SessionStore.send(Command.COMPLETE);ScreenContextStore.stopRequests.value++}
                }
                button(ctx.getString(R.string.screen_stop)){stopService(Intent(this,`in`.tapsaath.capture.ScreenCaptureService::class.java))}
            } else if (session == null || session.terminal) {
                if (session != null) label(ctx.getString(if(session.state==AssistantState.COMPLETED) R.string.completed else R.string.cancelled))
                WorkflowId.entries.forEach { id ->
                    val workflow = `in`.tapsaath.data.DemoWorkflowRepository.get(id)
                    button(ctx.getString(contentStrings.getValue(workflow.title))) { SessionStore.start(id) }
                }
            } else {
                val scroll = ScrollView(this)
                val text = TextView(this).apply {
                    this.text = ctx.getString(contentStrings.getValue(session.lastInstruction)); textSize=18f; setTextColor(indigo); setPadding(dp(6),dp(8),dp(6),dp(8))
                }
                scroll.addView(text); content.addView(scroll, LinearLayout.LayoutParams(-1,dp(100)))
                label(ctx.getString(if(session.state==AssistantState.PAUSED) R.string.status_paused else R.string.step_count,session.stepIndex+1,session.workflow.steps.size))
                button(ctx.getString(if(session.stepIndex==session.workflow.steps.lastIndex) R.string.finish else R.string.next),session.state==AssistantState.WAITING_FOR_USER_ACTION) { SessionStore.send(Command.NEXT) }
                button(ctx.getString(R.string.repeat)) { SessionStore.send(Command.REPEAT) }
                button(ctx.getString(if(session.state==AssistantState.PAUSED) R.string.resume else R.string.pause)) { SessionStore.send(if(session.state==AssistantState.PAUSED) Command.RESUME else Command.PAUSE) }
                button(ctx.getString(R.string.stop)) { SessionStore.send(Command.STOP) }
            }
            button(ctx.getString(if(WakeState.enabled.value)R.string.mic_label else R.string.floating_ask)) {
                voice.stop();expanded=false;render()
                if(WakeState.enabled.value)startService(Intent(this,WakeWordService::class.java).setAction("LISTEN"))
                else startActivity(Intent(this,MainActivity::class.java).setAction("ASK_VOICE").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            }
            button(ctx.getString(R.string.hide_floating)) { stopSelf() }
        }
        try {
            if(windowAdded) wm.updateViewLayout(box,params) else { wm.addView(box,params); windowAdded=true }
        } catch (error: RuntimeException) { android.util.Log.w("FloatingGuidance", "Unable to show overlay", error); stopSelf() }
    }
    private fun showCloseTarget() {
        if (closeTarget != null) return
        val cross = TextView(this).apply {
            text = "✕"; textSize = 28f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            contentDescription = localized().getString(R.string.hide_floating)
        }
        val layout = WindowManager.LayoutParams(dp(72), dp(72), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, PixelFormat.TRANSLUCENT)
            .apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = dp(48) }
        try { wm.addView(cross, layout); closeTarget = cross } catch (_: RuntimeException) { return }
        closeTargetActive = null
        highlightCloseTarget(false)
    }
    private fun highlightCloseTarget(active: Boolean) {
        val cross = closeTarget ?: return
        if (closeTargetActive == active) return
        closeTargetActive = active
        cross.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (active) Color.rgb(198, 40, 40) else Color.argb(210, 40, 40, 48))
            setStroke(dp(2), Color.WHITE)
        }
        val scale = if (active) 1f else 0.85f
        cross.scaleX = scale; cross.scaleY = scale
    }
    private fun overCloseTarget(x: Float, y: Float): Boolean {
        val cross = closeTarget ?: return false
        if (cross.width == 0) return false
        val location = IntArray(2)
        cross.getLocationOnScreen(location)
        // Slightly larger than the circle, so it is easy to drop onto.
        return DismissTarget.contains(x, y, location[0] + cross.width / 2f, location[1] + cross.height / 2f, dp(60).toFloat())
    }
    private fun endDrag() {
        dragging = false
        closeTarget?.let { try { wm.removeView(it) } catch (_: RuntimeException) {} }
        closeTarget = null
    }
    private fun showHighlight() {
        highlight?.let { try{wm.removeView(it)}catch(_:Exception){} };highlight=null
        if(!ScreenContextStore.sharing.value)return
        val guide=ScreenContextStore.guide.value?:return
        if(guide.confidence<0.85)return
        val target=guide.elements.firstOrNull { it.bounds!=null && guide.instruction.contains(it.label,ignoreCase=true) }?:return
        val bounds=target.bounds?:return
        val marker=object:android.view.View(this){
            val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=Color.rgb(74,151,126);style=android.graphics.Paint.Style.STROKE;strokeWidth=dp(3).toFloat()}
            override fun onDraw(canvas:android.graphics.Canvas){
                val rect=android.graphics.RectF(bounds[0]*width-6,bounds[1]*height-6,(bounds[0]+bounds[2])*width+6,(bounds[1]+bounds[3])*height+6)
                canvas.drawRoundRect(rect,dp(10).toFloat(),dp(10).toFloat(),paint)
            }
        }
        val layout=WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT)
        layout.gravity=Gravity.TOP or Gravity.START;layout.alpha=0.7f
        if(Build.VERSION.SDK_INT>=30)layout.setFitInsetsTypes(0)
        try{wm.addView(marker,layout);highlight=marker}catch(_:RuntimeException){}
    }
    override fun onDestroy() {
        scope.cancel(); voice.close(); endDrag()
        highlight?.let { try{wm.removeView(it)}catch(_:Exception){} };highlight=null
        root?.let { if(windowAdded) wm.removeView(it) }; windowAdded=false; root=null
        SessionStore.overlayActive.value=false
        super.onDestroy()
    }
}
