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
    private lateinit var input: EditText
    private lateinit var output: TextView
    private lateinit var stage: FrameLayout
    private var sdkView: YouTubePlayerView? = null
    private var web: WebView? = null
    private var generation = 0
    private var start = 0L
    private var lastSecond = -1
    private val lines = ArrayDeque<String>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(16,12,16,12) }
        root.addView(TextView(this).apply {
            text="TELIK Playback Lab 0.2 • тест для взрослых\nТолько публичные разрешённые ролики. Вход в аккаунт не нужен."
            textSize=16f
        })
        input=EditText(this).apply { hint="Вставь ссылку или выбери готовый тест"; setSingleLine(true); inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI }
        root.addView(input)
        val presets=Button(this).apply {
            text="Готовые тесты · Маша / контроль / RUTUBE"
            setOnClickListener { choosePreset() }
            isFocusable=true
        }
        root.addView(presets)
        val row1=LinearLayout(this)
        val row2=LinearLayout(this)
        fun button(row: LinearLayout, title: String, action: ()->Unit) {
            row.addView(Button(this).apply { text=title; setOnClickListener { action() }; isFocusable=true },LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f))
        }
        button(row1,"YT SDK") { youtubeInput()?.let { hideKeyboard(); launchSdk(it) } ?: invalid("YouTube") }
        button(row1,"YT raw") { youtubeInput()?.let { hideKeyboard(); launchRaw(it) } ?: invalid("YouTube") }
        button(row1,"Стоп") { stop(); event("stopped") }
        button(row2,"RUTUBE") { Inputs.rutube(input.text.toString())?.let { hideKeyboard(); launchEmbed("rutube",it) } ?: invalid("RUTUBE") }
        button(row2,"VK Видео") { Inputs.vk(input.text.toString())?.let { hideKeyboard(); launchEmbed("vk",it) } ?: invalid("VK") }
        button(row2,"Отчёт") {
            val i=Intent(Intent.ACTION_SEND).apply { type="text/plain"; putExtra(Intent.EXTRA_TEXT,lines.joinToString("\n")) }
            startActivity(Intent.createChooser(i,"Диагностика"))
        }
        root.addView(row1); root.addView(row2)
        output=TextView(this).apply { textSize=13f; maxLines=4; setTextIsSelectable(true) }
        root.addView(output)
        stage=FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        root.addView(stage,LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1f))
        setContentView(root)
        val w=if(android.os.Build.VERSION.SDK_INT>=26) WebView.getCurrentWebViewPackage() else null
        event("device sdk=${android.os.Build.VERSION.SDK_INT} webview=${w?.packageName ?: "unknown"} version=${w?.versionName ?: "unknown"}")
    }
    private fun event(s: String) {
        val line="t=${if(start==0L) 0 else SystemClock.elapsedRealtime()-start}ms $s"
        Log.i("TELIK_LAB",line)
        lines.addLast(line)
        while(lines.size>100) lines.removeFirst()
        if(::output.isInitialized) output.text=lines.takeLast(4).joinToString("\n")
    }
    private data class Preset(val title: String, val url: String, val provider: String)
    private val presets = listOf(
        Preset("YouTube • Маша и Медведь — Первая встреча", "https://www.youtube.com/watch?v=1V3ZY_TXKwU", "youtube"),
        Preset("YouTube • Маша и Медведь — первые серии", "https://www.youtube.com/watch?v=5AaCJZ4xhcM", "youtube"),
        Preset("YouTube • контрольный пример IFrame API", "https://www.youtube.com/watch?v=M7lc1UVf-VE", "youtube"),
        Preset("RUTUBE • Зебра в клеточку — Сезон дождей (Союзмультфильм)", "https://rutube.ru/video/06d0c487ca68637a3c7bc89ac44b0213/", "rutube"),
        Preset("RUTUBE • Зебра в клеточку — Мостик (Союзмультфильм)", "https://rutube.ru/video/f4ecb7842ad3d26d6770c6eeb96a1564/", "rutube")
    )
    private fun hideKeyboard() {
        (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
            .hideSoftInputFromWindow(input.windowToken,0)
        input.clearFocus()
    }
    private fun choosePreset() {
        hideKeyboard()
        android.app.AlertDialog.Builder(this).setTitle("Готовые тесты (не результаты поиска)")
            .setItems(presets.map { it.title }.toTypedArray()) { _, which ->
                val p=presets[which]; input.setText(p.url)
                if(p.provider=="youtube") {
                    android.app.AlertDialog.Builder(this).setTitle("Выбери тест для этого же видео")
                        .setItems(arrayOf("YT SDK","YT raw")) { _, mode ->
                            Inputs.youtube(p.url)?.let { if(mode==0) launchSdk(it) else launchRaw(it) }
                        }.setNegativeButton("Отмена",null).show()
                } else Inputs.rutube(p.url)?.let { launchEmbed("rutube",it) }
            }.setNegativeButton("Отмена",null).show()
    }
    private fun youtubeInput(): String? {
        val s=input.text.toString().trim()
        return Inputs.youtube(s)
    }
    private fun invalid(provider: String) {
        hideKeyboard()
        event("invalid_input provider=$provider (player_not_started)")
        val help=when(provider) {
            "YouTube" -> "Введи ссылку youtube.com/watch?v=… или 11-символьный ID. Для Маши выбери готовый тест."
            "RUTUBE" -> "Введи ссылку rutube.ru/video/… или выбери готовый тест."
            else -> "На сайте VK Видео выбери публичный ролик и скопируй исходную ссылку video_ext.php из кода встраивания. Не вводи закрытые ссылки."
        }
        android.app.AlertDialog.Builder(this).setTitle("Нужна ссылка, не название")
            .setMessage(help)
            .setPositiveButton("Готовые тесты") { _,_ -> choosePreset() }
            .setNegativeButton("Закрыть",null).show()
    }
    private fun stop() {
        generation++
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
                event("sdk ready; cue exact id=$id"); youTubePlayer.cueVideo(id,0f)
            }
            override fun onVideoId(youTubePlayer: YouTubePlayer, videoId: String) {
                if(g!=generation)return
                event(if(videoId==id) "sdk id_match" else "sdk id_mismatch")
                if(videoId!=id) youTubePlayer.pause()
            }
            override fun onStateChange(youTubePlayer: YouTubePlayer,state: PlayerConstants.PlayerState) {
                if(g==generation) event("sdk state=${state.name}")
            }
            override fun onError(youTubePlayer: YouTubePlayer,error: PlayerConstants.PlayerError) {
                if(g!=generation)return
                event("sdk error=${error.name} (101/150 share one enum; use YT raw for exact code)")
            }
            override fun onCurrentSecond(youTubePlayer: YouTubePlayer,second: Float) {
                if(g!=generation)return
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
                if(g==generation && request.isForMainFrame) event("web main_error=${error.errorCode}")
            }
            override fun onReceivedHttpError(view: WebView,request: WebResourceRequest,errorResponse: WebResourceResponse) {
                if(g==generation && request.isForMainFrame) event("web main_http=${errorResponse.statusCode}")
            }
        }
        w.webChromeClient=object: WebChromeClient() {
            override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                if(raw && g==generation && Regex("LAB:(ready|error:[0-9]{1,3}|state:-?[0-9]{1,2}|id_match|id_mismatch)").matches(message.message())) event("raw "+message.message().removePrefix("LAB:"))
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
}
</script><script src="https://www.youtube.com/iframe_api"></script></body></html>"""
        w.loadDataWithBaseURL("https://app.telik.playbacklab",html,"text/html","UTF-8",null)
        stage.postDelayed({ if(g==generation)event("raw checkpoint 20s; inspect callbacks") },20000)
    }
    override fun onStop() { stop(); super.onStop() }
    override fun onDestroy() { stop(); super.onDestroy() }
}
