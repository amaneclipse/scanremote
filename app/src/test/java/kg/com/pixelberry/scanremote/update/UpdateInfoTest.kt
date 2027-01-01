package kg.com.pixelberry.scanremote.update

import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateInfoTest {
    @Test
    fun readsPublishedFileAndFallsBackToEnglish() {
        val info = Updater.parse(
            """{"versionCode":5,"versionName":"1.1.1","sha256":"ab","size":10,"notes":{"en":"New","ru":"Новое"},"later":1}"""
        )
        assertEquals(5L, info.versionCode)
        assertEquals("Новое", info.notesFor("ru"))
        assertEquals("New", info.notesFor("de"))
    }
}
