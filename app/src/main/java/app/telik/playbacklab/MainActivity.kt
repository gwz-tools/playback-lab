package app.telik.playbacklab

import android.app.Activity
import android.os.Bundle
import android.os.SystemClock
import android.content.Intent
import android.graphics.Color
import android.util.Log
import android.view.ViewGroup
import android.webkit.*
import android.widget.*
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.*
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

class MainActivity : Activity() {
    private lateinit var output: TextView
    private lateinit var heading: TextView
    private lateinit var hint: TextView
    private lateinit var progress: ProgressBar
    private lateinit var startButton: Button
    private lateinit var resultRow: LinearLayout
    private lateinit var reportButton: Button
    private lateinit var modeButton: Button
    private lateinit var timerText: TextView
    private var mode=""
    private var evidence=AttemptEvidence()
    private var initialNetwork=""
    private val clock=android.os.Handler(android.os.Looper.getMainLooper())
    private var tick: Runnable?=null
    private fun elapsed()=if(start==0L) 0L else SystemClock.elapsedRealtime()-start
    private fun isYoutube()=step<tests.size && tests[step].engine in setOf("sdk","raw")
    private fun networkSnapshot():String {
        val cm=getSystemService(CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val c=cm.getNetworkCapabilities(cm.activeNetwork) ?: return "network=none"
        return "system_vpn="+c.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN)+
            " wifi="+c.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)+
            " cellular="+c.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR)+
            " ethernet="+c.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)+
            " validated="+c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
    private fun deviceInfo():String {
        val w=if(android.os.Build.VERSION.SDK_INT>=26) WebView.getCurrentWebViewPackage() else null
        val tv=(getSystemService(UI_MODE_SERVICE) as android.app.UiModeManager).currentModeType==android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
        return "device sdk=${android.os.Build.VERSION.SDK_INT} tv=$tv webview=${w?.packageName ?: "unknown"} version=${w?.versionName ?: "unknown"} lab=0.4"
    }
    private fun selectMode() {
        if(started || step!=0)return
        android.app.AlertDialog.Builder(this).setTitle("Как сейчас подключено устройство?")
            .setItems(arrayOf("VPN","Без VPN и ByeDPI","Внешний ByeDPI")) { _,n ->
                mode=listOf("VPN","DIRECT","EXTERNAL_BYEDPI")[n]
                event("declared_mode=$mode "+networkSnapshot())
                render()
            }.setNegativeButton("Отмена",null).show()
    }
    private fun updateGate() {
        if(!::timerText.isInitialized || !started || step>=tests.size)return
        val e=elapsed()
        val pass=evidence.canPass(isYoutube(),e)
        val fail=evidence.canFail(e)
        resultRow.getChildAt(0).isEnabled=pass
        resultRow.getChildAt(1).isEnabled=fail
        timerText.text=when {
            evidence.failure!=null -> "Ошибка: ${evidence.failure} · отметь результат"
            pass -> if(isYoutube()) "10 секунд движения подтверждены. Проверь звук и изображение." else "Можно оценить изображение и звук вручную."
            fail -> "45 секунд прошло. Если видео не идёт — отметь отказ; можно продолжить ждать."
            else -> "Наблюдение: ${e/1000} с · "+if(isYoutube()) "ждём 10 секунд реального движения" else "оценка доступна через 15 секунд"
        }
    }
    private fun startTicker() {
        tick?.let { clock.removeCallbacks(it) }
        val g=generation
        val task=object:Runnable {
            override fun run() {
                if(g!=generation || !started)return
                updateGate()
                clock.postDelayed(this,250)
            }
        }
        tick=task; clock.post(task)
    }
    private lateinit var stage: FrameLayout
    private var sdkView: YouTubePlayerView? = null
    private var web: WebView? = null
    private var generation = 0
    private var start = 0L
    private var lastSecond = -1
    private val lines = ArrayDeque<String>()
    private val results = ArrayList<String>()
    private var step = 0
    private var started = false
    private var attempt = 0
    private data class Test(val title: String, val engine: String, val value: String)
    private val tests = listOf(
        Test("Маша и Медведь · YouTube, способ 1", "sdk", "1V3ZY_TXKwU"),
        Test("Маша и Медведь · YouTube, способ 2", "raw", "1V3ZY_TXKwU"),
        Test("Смешарики · сборник 7 сезона, способ 1", "sdk", "DknIVRDykZw"),
        Test("Смешарики · тот же сборник, способ 2", "raw", "DknIVRDykZw"),
        Test("YouTube · контрольное видео", "sdk", "M7lc1UVf-VE"),
        Test("Зебра в клеточку · Сезон дождей · RUTUBE", "rutube", "06d0c487ca68637a3c7bc89ac44b0213"),
        Test("Зебра в клеточку · Мостик · RUTUBE", "rutube", "f4ecb7842ad3d26d6770c6eeb96a1564"),
        Test("VK Видео · публичный мультфильм", "vk", "")
    )
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        step=(savedInstanceState?.getInt("step") ?: 0).coerceIn(0,tests.size)
        attempt=savedInstanceState?.getInt("attempt") ?: 0
        mode=savedInstanceState?.getString("mode") ?: ""
        savedInstanceState?.getStringArrayList("results")?.let { results.addAll(it) }
        savedInstanceState?.getStringArrayList("lines")?.let { lines.addAll(it) }
        val root = LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            val p=(12*resources.displayMetrics.density).toInt()
            setPadding(p,p,p,p)
        }
        heading=TextView(this).apply { textSize=20f; setTextColor(Color.WHITE) }
        root.addView(heading)
        progress=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply { max=tests.size }
        root.addView(progress,LinearLayout.LayoutParams(-1,-2))
        modeButton=Button(this).apply { setOnClickListener { selectMode() }; isFocusable=true }
        root.addView(modeButton)
        timerText=TextView(this).apply { textSize=13f }
        root.addView(timerText)
        hint=TextView(this).apply { textSize=15f }
        root.addView(hint)
        startButton=Button(this).apply { setOnClickListener { runStep() }; isFocusable=true }
        root.addView(startButton)
        stage=FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        root.addView(stage,LinearLayout.LayoutParams(-1,0,1f))
        output=TextView(this).apply { textSize=12f; maxLines=2; setTextIsSelectable(true) }
        root.addView(output)
        resultRow=LinearLayout(this)
        fun answer(label: String, value: String) {
            resultRow.addView(Button(this).apply { text=label; isFocusable=true; setOnClickListener { mark(value) } },
                LinearLayout.LayoutParams(0,-2,1f))
        }
        answer("Показывает","PASS_VISUAL")
        answer("Не показывает","FAIL_VISUAL")
        answer("Пропустить","SKIPPED")
        root.addView(resultRow)
        reportButton=Button(this).apply { text="Отправить отчёт"; setOnClickListener { shareReport() }; isFocusable=true }
        root.addView(reportButton)
        setContentView(root)
        event(deviceInfo())
        render()
    }
    private fun event(s: String) {
        val line="t=${if(start==0L) 0 else SystemClock.elapsedRealtime()-start}ms $s"
        Log.i("TELIK_LAB",line)
        lines.addLast(line)
        while(lines.size>500) lines.removeFirst()
        if(::output.isInitialized) output.text=lines.takeLast(2).joinToString("\n")
    }
    private fun render() {
        progress.progress=step
        val done=step>=tests.size
        heading.text=if(done) "Все тесты завершены" else "Шаг ${step+1} из ${tests.size}"
        modeButton.text=if(mode.isEmpty()) "Выбери сетевой режим" else "Режим: "+when(mode) { "VPN"->"VPN"; "DIRECT"->"Без VPN / DPI"; else->"Внешний ByeDPI" }
        modeButton.isEnabled=step==0 && !started
        if(!started) timerText.text=if(done) "Отправь отчёт, затем начни новый прогон." else ""
        hint.text=if(done) "Результаты: ${results.count { it.contains("result=PASS_VISUAL ") }} показывает, ${results.count { it.contains("result=FAIL_VISUAL ") }} не показывает, ${results.count { it.contains("result=SKIPPED ") }} пропущено; ${results.count { it.contains("result=NETWORK_CHANGED ") }} сеть изменилась."
            else tests[step].title + if(started) "\nНажми ▶ внутри плеера. Посмотри 10–15 секунд, проверь звук и изображение, затем отметь результат." else "\nНажми кнопку ниже. Это тест для взрослого."
        startButton.text=if(done) "Начать заново" else if(started) "Повторить этот шаг" else "Запустить шаг ${step+1}"
        startButton.isEnabled=done || mode.isNotEmpty()
        for(k in 0 until resultRow.childCount) {
            resultRow.getChildAt(k).isEnabled=!done && mode.isNotEmpty() && k==2
        }
        resultRow.visibility=if(done) android.view.View.GONE else android.view.View.VISIBLE
        reportButton.text=if(done) "Готово · отправить полный отчёт" else "Отправить текущий отчёт"
        updateGate()
        if(done) reportButton.requestFocus() else if(!started) { if(mode.isEmpty()) modeButton.requestFocus() else startButton.requestFocus() }
    }
    private fun runStep() {
        if(step>=tests.size) {
            stop(); results.clear(); lines.clear(); step=0; attempt=0; started=false; start=0L
            mode=""; event(deviceInfo()); event("new_session"); render(); return
        }
        if(mode.isEmpty()) { selectMode(); return }
        val t=tests[step]
        if(t.engine=="vk") {
            val field=EditText(this).apply { hint="https://vkvideo.ru/video_ext.php?..."; setSingleLine(true); inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI }
            val dialog=android.app.AlertDialog.Builder(this).setTitle("VK Видео (необязательно)")
                .setMessage("Вставь оригинальную embed-ссылку публичного ролика от правообладателя без 18+ и без входа. Если её нет, пропусти этот шаг.")
                .setView(field).setPositiveButton("Запустить",null).setNegativeButton("Отмена",null).create()
            dialog.setOnShowListener {
                dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val url=Inputs.vk(field.text.toString())
                    if(url==null) { field.error="Нужна публичная ссылка video_ext.php"; return@setOnClickListener }
                    dialog.dismiss(); runSelected(t,url)
                }
            }
            dialog.show()
        } else runSelected(t,t.value)
    }
    private fun runSelected(t: Test,value: String) {
        started=true; attempt++
        stop(); start=0L
        evidence=AttemptEvidence(); initialNetwork=networkSnapshot()
        event("step=${step+1} attempt=$attempt engine=${t.engine} declared_mode=$mode $initialNetwork")
        when(t.engine) {
            "sdk" -> launchSdk(requireNotNull(Inputs.youtube(value)))
            "raw" -> launchRaw(requireNotNull(Inputs.youtube(value)))
            "rutube" -> launchEmbed("rutube",requireNotNull(Inputs.rutube(value)))
            "vk" -> launchEmbed("vk",value)
        }
        render(); startTicker()
    }
    private fun mark(value: String) {
        if(step>=tests.size || mode.isEmpty() || (!started && value!="SKIPPED"))return
        if(value=="PASS_VISUAL" && !evidence.canPass(isYoutube(),elapsed()))return
        if(value=="FAIL_VISUAL" && !evidence.canFail(elapsed()))return
        val t=tests[step]
        val endNet=networkSnapshot()
        val changed=started && initialNetwork!=endNet
        val verdict=if(changed && value!="SKIPPED") "NETWORK_CHANGED" else value
        val entry="step=${step+1} ${t.title} engine=${t.engine} result=$verdict operator=$value elapsed_ms=${elapsed()} ${if(started) evidence.summary() else "not_started"} end_$endNet"
        if(changed) event("network_snapshot_changed; repeat for comparable evidence")
        results.add(entry); event(entry)
        stop(); start=0L; started=false; step++; attempt=0
        render()
    }
    private fun shareReport() {
        val report="TELIK Playback Lab 0.4\n"+deviceInfo()+"\nРежим (выбран вручную): $mode\nШагов завершено: $step/${tests.size}\nОценка оператора + технические признаки (не окончательная приёмка):\n"+
            results.joinToString("\n")+"\n\nДиагностика:\n"+lines.joinToString("\n")
        val i=Intent(Intent.ACTION_SEND).apply { type="text/plain"; putExtra(Intent.EXTRA_TEXT,report) }
        startActivity(Intent.createChooser(i,"Диагностика"))
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("step",step); outState.putInt("attempt",attempt); outState.putString("mode",mode)
        outState.putStringArrayList("results",ArrayList(results))
        outState.putStringArrayList("lines",ArrayList(lines))
        super.onSaveInstanceState(outState)
    }
    private fun stop() {
        generation++
        tick?.let { clock.removeCallbacks(it) }; tick=null
        sdkView?.release(); sdkView=null
        web?.let { it.stopLoading(); stage.removeView(it); it.destroy() }; web=null
        if(::stage.isInitialized) stage.removeAllViews()
        lastSecond=-1
    }
    private fun begin(label: String): Int {
        stop(); start=SystemClock.elapsedRealtime(); event(label)
        return generation
    }
    private fun launchSdk(id: String) {
        val g=begin("engine=yt_sdk lib=13.1.0 id=$id")
        val v=layoutInflater.inflate(R.layout.youtube_view,stage,false) as YouTubePlayerView
        sdkView=v; stage.addView(v)
        val options=IFramePlayerOptions.Builder(this).controls(1).autoplay(0).rel(0).fullscreen(0).privacyEnhancedMode(true).build()
        v.initialize(object: AbstractYouTubePlayerListener() {
            override fun onReady(youTubePlayer: YouTubePlayer) {
                if(g!=generation)return
                evidence.ready(); event("sdk ready; cue exact id=$id"); youTubePlayer.cueVideo(id,0f)
            }
            override fun onVideoId(youTubePlayer: YouTubePlayer, videoId: String) {
                if(g!=generation)return
                evidence.identity(videoId==id); event(if(videoId==id) "sdk id_match" else "sdk id_mismatch")
                if(videoId!=id) youTubePlayer.pause()
            }
            override fun onStateChange(youTubePlayer: YouTubePlayer,state: PlayerConstants.PlayerState) {
                if(g==generation) { evidence.state(state==PlayerConstants.PlayerState.PLAYING,elapsed()); event("sdk state=${state.name}") }
            }
            override fun onError(youTubePlayer: YouTubePlayer,error: PlayerConstants.PlayerError) {
                if(g!=generation)return
                evidence.error("SDK_"+error.name); event("sdk error=${error.name} (101/150 share one enum; use YT raw for exact code)")
            }
            override fun onCurrentSecond(youTubePlayer: YouTubePlayer,second: Float) {
                if(g!=generation)return
                evidence.sample(second.toDouble(),elapsed())
                val sec=second.toInt()
                if(sec>=0 && sec/10!=lastSecond) { lastSecond=sec/10; event("sdk position_s=$sec") }
            }
        },false,options)
        stage.postDelayed({ if(g==generation) event("sdk checkpoint 20s; inspect player and press play if cued") },20000)
    }
    @Suppress("SetJavaScriptEnabled")
    private fun createWeb(g: Int, allowed: String?, raw: Boolean): WebView {
        val w=WebView(this); web=w
        w.settings.apply {
            javaScriptEnabled=true; domStorageEnabled=true
            allowFileAccess=false; allowContentAccess=false
            mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
            mediaPlaybackRequiresUserGesture=true
            setSupportMultipleWindows(false)
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(w,false)
        w.webViewClient=object: WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView,request: WebResourceRequest): Boolean {
                if(!request.isForMainFrame)return false
                val block=request.url.toString()!=allowed
                if(block && g==generation)event("main_navigation_blocked")
                return block
            }
            override fun onPageFinished(view: WebView,url: String) {
                if(g==generation)event("web page_finished (NOT proof of playback)")
            }
            override fun onReceivedError(view: WebView,request: WebResourceRequest,error: WebResourceError) {
                if(g==generation && request.isForMainFrame) { evidence.error("WEB_"+error.errorCode); event("web main_error=${error.errorCode}") }
            }
            override fun onReceivedHttpError(view: WebView,request: WebResourceRequest,errorResponse: WebResourceResponse) {
                if(g==generation && request.isForMainFrame) { evidence.error("HTTP_"+errorResponse.statusCode); event("web main_http=${errorResponse.statusCode}") }
            }
        }
        w.webChromeClient=object: WebChromeClient() {
            override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                val m=message.message()
                if(raw && g==generation && Regex("LAB:(ready|error:[0-9]{1,3}|state:-?[0-9]{1,2}|id_match|id_mismatch|pos:[0-9]{1,7})").matches(m)) {
                    val v=m.removePrefix("LAB:")
                    when {
                        v=="ready" -> evidence.ready()
                        v=="id_match" -> evidence.identity(true)
                        v=="id_mismatch" -> evidence.identity(false)
                        v.startsWith("state:") -> evidence.state(v=="state:1",elapsed())
                        v.startsWith("error:") -> evidence.error("IFRAME_"+v.substringAfter(":"))
                        v.startsWith("pos:") -> evidence.sample(v.substringAfter(":").toDouble()/1000.0,elapsed())
                    }
                    if(!v.startsWith("pos:") || v.substringAfter(":").toInt()/10000!=lastSecond) {
                        if(v.startsWith("pos:"))lastSecond=v.substringAfter(":").toInt()/10000
                        event("raw "+v)
                    }
                }
                // Never echo arbitrary console text, URLs, credentials or signed query strings.
                return true
            }
        }
        stage.addView(w,FrameLayout.LayoutParams(-1,-1))
        return w
    }
    private fun launchEmbed(provider: String,url: String) {
        val g=begin("engine=$provider embed; manual verification required")
        createWeb(g,url,false).loadUrl(url)
        stage.postDelayed({ if(g==generation)event("embed checkpoint 20s; verify image/audio manually") },20000)
    }
    private fun launchRaw(id: String) {
        val g=begin("engine=yt_raw id=$id")
        val w=createWeb(g,null,true)
        // The raw official API test preserves numeric errors that the library maps to enums.
        val html="""<!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1"><style>html,body,#p{margin:0;width:100%;height:100%;background:#000}</style></head><body><div id="p"></div>
<script>
var p;
function onYouTubeIframeAPIReady(){
p=new YT.Player('p',{width:'100%',height:'100%',host:'https://www.youtube-nocookie.com',videoId:'$id',
playerVars:{origin:'https://app.telik.playbacklab',autoplay:0,controls:1,rel:0,fs:0},
events:{onReady:function(){console.log('LAB:ready');},onError:function(e){console.log('LAB:error:'+Number(e.data));},onStateChange:function(e){console.log('LAB:state:'+Number(e.data));if(e.data===1){var match=p.getVideoData().video_id==='$id';console.log(match?'LAB:id_match':'LAB:id_mismatch');if(!match)p.pauseVideo();}}}});
setInterval(function(){try{if(p.getPlayerState()===1&&p.getVideoData().video_id==='$id'){var v=Math.floor(p.getCurrentTime()*1000);if(v>=0&&v<=9999999)console.log('LAB:pos:'+v);}}catch(e){}},1000);
}
</script><script src="https://www.youtube.com/iframe_api"></script></body></html>"""
        w.loadDataWithBaseURL("https://app.telik.playbacklab",html,"text/html","UTF-8",null)
        stage.postDelayed({ if(g==generation)event("raw checkpoint 20s; inspect callbacks") },20000)
    }
    override fun onStop() { if(started)event("attempt_interrupted; restart current step"); stop(); started=false; if(::heading.isInitialized) render(); super.onStop() }
    override fun onDestroy() { stop(); super.onDestroy() }
}
