package app.telik.playbacklab
import org.junit.Assert.*
import org.junit.Test
class InputsTest {
    @Test fun youtube() {
        assertEquals("M7lc1UVf-VE", Inputs.youtube("https://www.youtube.com/watch?v=M7lc1UVf-VE"))
        assertNull(Inputs.youtube("https://youtube.com/watch?v=M7lc1UVf-VE&v=aaaaaaaaaaa"))
        assertNull(Inputs.youtube("https://youtube.com.evil.example/watch?v=M7lc1UVf-VE"))
    }
    @Test fun rutube() {
        val id="7716bd3e665725c3c008ae7ab4ff02e2"
        assertEquals("https://rutube.ru/play/embed/$id",Inputs.rutube(id))
        assertNull(Inputs.rutube("https://rutube.ru/video/$id/?p=secret"))
    }
    @Test fun vk() {
        assertEquals("https://vkvideo.ru/video_ext.php?oid=-1&id=2&autoplay=0", Inputs.vk("https://vkvideo.ru/video_ext.php?oid=-1&id=2&autoplay=1"))
        assertNull(Inputs.vk("https://evil.example/video_ext.php?oid=-1&id=2"))
        assertNull(Inputs.vk("https://vk.com/video_ext.php?oid=-1&id=2&access_key=secret"))
    }
}
