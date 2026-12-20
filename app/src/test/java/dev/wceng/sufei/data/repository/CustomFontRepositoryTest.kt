package dev.wceng.sufei.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CustomFontRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `isValidFontFileHeader rejects plain text or non-font file`() {
        val textFile = tempFolder.newFile("sample.txt")
        textFile.writeText("This is plain text, not a font file. Adding extra characters to exceed 12 bytes.")

        assertFalse(isValidFontFileHeader(textFile))
    }

    @Test
    fun `isValidFontFileHeader rejects empty or tiny file`() {
        val tinyFile = tempFolder.newFile("tiny.ttf")
        tinyFile.writeBytes(byteArrayOf(0x00, 0x01, 0x00, 0x00)) // length < 12 bytes

        assertFalse(isValidFontFileHeader(tinyFile))
    }

    @Test
    fun `isValidFontFileHeader accepts TrueType v1 header`() {
        val ttfFile = tempFolder.newFile("valid_ttf.ttf")
        val header = byteArrayOf(0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00)
        ttfFile.writeBytes(header)

        assertTrue(isValidFontFileHeader(ttfFile))
    }

    @Test
    fun `isValidFontFileHeader accepts OpenType OTTO header`() {
        val otfFile = tempFolder.newFile("valid_otf.otf")
        val header = byteArrayOf('O'.code.toByte(), 'T'.code.toByte(), 'T'.code.toByte(), 'O'.code.toByte(), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
        otfFile.writeBytes(header)

        assertTrue(isValidFontFileHeader(otfFile))
    }

    @Test
    fun `isValidFontFileHeader accepts TrueType Collection ttcf header`() {
        val ttcFile = tempFolder.newFile("valid_ttc.ttc")
        val header = byteArrayOf('t'.code.toByte(), 't'.code.toByte(), 'c'.code.toByte(), 'f'.code.toByte(), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
        ttcFile.writeBytes(header)

        assertTrue(isValidFontFileHeader(ttcFile))
    }
}
