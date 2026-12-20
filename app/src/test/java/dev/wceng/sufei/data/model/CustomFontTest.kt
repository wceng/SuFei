package dev.wceng.sufei.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomFontTest {

    @Test
    fun `isCustomId identifies custom font IDs correctly`() {
        assertTrue(FontOption.isCustomId("custom:wenkai.ttf"))
        assertTrue(FontOption.isCustomId("custom:font_123.otf"))

        assertFalse(FontOption.isCustomId("noto_serif_sc"))
        assertFalse(FontOption.isCustomId("system_default"))
        assertFalse(FontOption.isCustomId("system_serif"))
        assertFalse(FontOption.isCustomId(""))
        assertFalse(FontOption.isCustomId(null))
    }

    @Test
    fun `extractFileName extracts filename from custom ID`() {
        assertEquals("wenkai.ttf", FontOption.extractFileName("custom:wenkai.ttf"))
        assertEquals("my_font.otf", FontOption.extractFileName("custom:my_font.otf"))

        assertNull(FontOption.extractFileName("noto_serif_sc"))
        assertNull(FontOption.extractFileName("system_serif"))
        assertNull(FontOption.extractFileName(null))
    }
}
