package com.example.noaread

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageSizingTest {

    @Test
    fun smallImageIsNotUpscaled() {
        assertEquals(1000 to 800, ImageSizing.fit(1000, 800))
    }

    @Test
    fun landscapeIsDownscaledToMaxLongEdge() {
        assertEquals(2000 to 1500, ImageSizing.fit(4000, 3000))
    }

    @Test
    fun portraitIsDownscaledToMaxLongEdge() {
        assertEquals(1500 to 2000, ImageSizing.fit(3000, 4000))
    }

    @Test
    fun exactMaxIsUntouched() {
        assertEquals(2000 to 1000, ImageSizing.fit(2000, 1000))
    }

    @Test
    fun invalidDimensionsGiveZero() {
        assertEquals(0 to 0, ImageSizing.fit(0, 100))
        assertEquals(0 to 0, ImageSizing.fit(100, -5))
    }
}
