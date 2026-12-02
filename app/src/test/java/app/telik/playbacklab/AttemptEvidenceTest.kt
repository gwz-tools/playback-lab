package app.telik.playbacklab
import org.junit.Assert.*
import org.junit.Test
class AttemptEvidenceTest {
    @Test fun noPrematureSuccess() {
        val e=AttemptEvidence()
        assertFalse(e.canPass(true,1000)); assertFalse(e.canFail(44999)); assertTrue(e.canFail(45000))
        e.ready(); e.identity(true); e.state(true,1000)
        for(i in 0..9)e.sample(i.toDouble(),1000L+i*1000)
        assertFalse(e.canPass(true,10000))
        e.sample(10.0,11000); assertTrue(e.canPass(true,11000))
    }
    @Test fun seekPauseAndWrongIdAreNotProof() {
        val e=AttemptEvidence();e.identity(true);e.state(true,0)
        e.sample(0.0,0);e.sample(100.0,1000);assertFalse(e.canPass(true,1000))
        e.state(false,2000);e.state(true,3000);e.sample(110.0,13000);assertFalse(e.canPass(true,13000))
        e.identity(false); assertTrue(e.canFail(13000));assertFalse(e.canPass(true,13000))
    }
    @Test fun embedIsManualAndErrorsBlockPass() {
        val e=AttemptEvidence()
        assertFalse(e.canPass(false,14999)); assertTrue(e.canPass(false,15000))
        e.error("HTTP_403");assertFalse(e.canPass(false,15000));assertTrue(e.canFail(15000))
    }
}
