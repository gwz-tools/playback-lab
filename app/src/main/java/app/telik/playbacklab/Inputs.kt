package app.telik.playbacklab
import java.net.URI

object Inputs {
    private val yt = Regex("[A-Za-z0-9_-]{11}")
    private val rt = Regex("[a-fA-F0-9]{32}")
    private fun https(s: String): URI? = runCatching { URI(s) }.getOrNull()?.takeIf {
        it.scheme == "https" && it.host != null && it.userInfo == null && it.port == -1 && it.fragment == null
    }
    private fun params(u: URI): Map<String,String>? {
        val out = linkedMapOf<String,String>()
        for (pair in (u.rawQuery ?: "").split("&").filter { it.isNotEmpty() }) {
            val kv = pair.split("=", limit=2)
            if(kv.size != 2 || out.put(kv[0],kv[1]) != null) return null
        }
        return out
    }
    fun youtube(s: String): String? {
        val v=s.trim()
        if(yt.matches(v)) return v
        val u=https(v) ?: return null
        val id=when {
            u.host == "youtu.be" -> u.rawPath.removePrefix("/")
            u.host in setOf("www.youtube.com","youtube.com","m.youtube.com") && u.rawPath=="/watch" -> params(u)?.get("v")
            else -> null
        }
        return id?.takeIf(yt::matches)
    }
    fun rutube(s: String): String? {
        val v=s.trim()
        val id=if(rt.matches(v)) v else {
            val u=https(v) ?: return null
            if(u.host !in setOf("rutube.ru","www.rutube.ru") || u.rawQuery != null) return null
            Regex("^/(?:video|play/embed)/([a-fA-F0-9]{32})/?$").matchEntire(u.rawPath)?.groupValues?.get(1) ?: return null
        }
        return "https://rutube.ru/play/embed/$id"
    }
    fun vk(s: String): String? {
        val u=https(s.trim()) ?: return null
        if(u.host !in setOf("vk.com","vkvideo.ru","www.vk.com","www.vkvideo.ru") || u.rawPath != "/video_ext.php") return null
        val p=params(u) ?: return null
        if(p.keys.any { it !in setOf("oid","id","hd","autoplay","hash") }) return null
        if(!Regex("-?[0-9]{1,20}").matches(p["oid"] ?: "") || !Regex("[0-9]{1,20}").matches(p["id"] ?: "")) return null
        if(p["hash"]?.let { !Regex("[A-Za-z0-9_-]{1,128}").matches(it) } == true) return null
        if(p["hd"]?.let { !Regex("[0-4]").matches(it) } == true) return null
        // Use the provider's original copied public embed parameters; no generated hashes.
        return "https://${u.host}/video_ext.php?" + (p.filterKeys { it!="autoplay" } + ("autoplay" to "0")).entries.joinToString("&") { "${it.key}=${it.value}" }
    }
}
