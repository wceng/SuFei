package dev.wceng.sufei.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppFontTest {

    @Test
    fun `fromId returns matching font for valid ids`() {
        AppFont.entries.forEach { font ->
            assertEquals(font, AppFont.fromId(font.id))
        }
    }

    @Test
    fun `fromId maps legacy and invalid values to Noto Serif SC`() {
        assertEquals(AppFont.NOTO_SERIF_SC, AppFont.fromId(null))
        assertEquals(AppFont.NOTO_SERIF_SC, AppFont.fromId(""))
        assertEquals(AppFont.NOTO_SERIF_SC, AppFont.fromId("Serif"))
        assertEquals(AppFont.NOTO_SERIF_SC, AppFont.fromId("unknown"))
    }
}
