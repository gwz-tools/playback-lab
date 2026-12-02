package app.telik.playbacklab

/** Per-attempt evidence, independent of the UI or provider. */
class AttemptEvidence {
    var ready=false; private set
    var playing=false; private set
    var matching=false; private set
    var verified=false; private set
    var firstPlayMs: Long?=null; private set
    var failure: String?=null; private set
    var position: Double?=null; private set
    private var anchorPosition: Double?=null
    private var anchorMs=0L
    private var prevMs=0L
    private fun resetSegment() { anchorPosition=null; position=null }
    fun ready() { ready=true }
    fun identity(match:Boolean) {
        matching=match
        if(!match) { verified=false; resetSegment(); failure="ID_MISMATCH" }
    }
    fun state(isPlaying:Boolean, elapsed:Long) {
        if(isPlaying && firstPlayMs==null) firstPlayMs=elapsed
        if(!isPlaying || !playing) resetSegment()
        playing=isPlaying
    }
    fun error(code:String) { failure=code; verified=false; playing=false; resetSegment() }
    fun sample(sec:Double, elapsed:Long) {
        if(!playing || !matching || failure!=null || !sec.isFinite() || sec<0)return
        val prev=position
        if(prev==null || sec<prev || sec-prev>((elapsed-prevMs).coerceAtLeast(0)/1000.0)*2+1.5 || elapsed-prevMs>4000) {
            anchorPosition=sec; anchorMs=elapsed
        }
        position=sec; prevMs=elapsed
        if(anchorPosition!=null && sec-anchorPosition!!>=10.0 && elapsed-anchorMs>=10000) verified=true
    }
    fun canPass(youtube:Boolean, elapsed:Long):Boolean =
        failure==null && if(youtube) verified else elapsed>=15000
    fun canFail(elapsed:Long):Boolean = failure!=null || elapsed>=45000
    fun summary():String = "ready=$ready playing_seen=${firstPlayMs!=null} id_match=$matching progression10s=$verified first_play_ms=${firstPlayMs ?: "NA"} error=${failure ?: "none"}"
}
