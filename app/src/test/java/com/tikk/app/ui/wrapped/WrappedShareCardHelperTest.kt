package com.tikk.app.ui.wrapped

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class WrappedShareCardHelperTest {

    @Test
    fun `clampWrappedSlideIndex clamps below zero and past last slide`() {
        assertEquals(0, clampWrappedSlideIndex(-5))
        assertEquals(0, clampWrappedSlideIndex(-1))
        assertEquals(0, clampWrappedSlideIndex(0))
        assertEquals(4, clampWrappedSlideIndex(4))
        assertEquals(9, clampWrappedSlideIndex(9))
        assertEquals(9, clampWrappedSlideIndex(10))
        assertEquals(9, clampWrappedSlideIndex(99))
    }

    @Test
    fun `clampWrappedSlideIndex handles empty or single slide`() {
        assertEquals(0, clampWrappedSlideIndex(3, totalSlides = 0))
        assertEquals(0, clampWrappedSlideIndex(1, totalSlides = 1))
    }

    @Test
    fun `wrappedShareFileName uses expected png name`() {
        assertEquals("tikk-wrapped-2026.png", wrappedShareFileName(2026))
    }

    @Test
    fun `file_paths xml declares cache-path shared`() {
        val candidates = listOf(
            File("src/main/res/xml/file_paths.xml"),
            File("app/src/main/res/xml/file_paths.xml")
        )
        val filePathsXml = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate file_paths.xml from ${File(".").absolutePath}")
        val content = filePathsXml.readText()
        assert(content.contains("""<cache-path name="shared" path="shared/" />""")) {
            "Expected file_paths.xml to declare <cache-path name=\"shared\" path=\"shared/\" />, got:\n$content"
        }
    }
}

