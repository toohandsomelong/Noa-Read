package com.example.noaread

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedTest {

    @Test
    fun slowIsSlowest() {
        assertEquals(0.75f, Speed.rate(0), 0.0001f)
    }

    @Test
    fun normalIsDefault() {
        assertEquals(0.85f, Speed.rate(1), 0.0001f)
    }

    @Test
    fun fastIsOne() {
        assertEquals(1.0f, Speed.rate(2), 0.0001f)
    }

    @Test
    fun invalidIndexFallsBackToNormal() {
        assertEquals(0.85f, Speed.rate(-1), 0.0001f)
        assertEquals(0.85f, Speed.rate(99), 0.0001f)
    }

    @Test
    fun orderIsIncreasing() {
        assertTrue(Speed.rate(0) < Speed.rate(1))
        assertTrue(Speed.rate(1) < Speed.rate(2))
    }

    @Test
    fun invalidStoredSpeedFallsBackToNormal() {
        assertEquals(1, ReaderViewModel.validSpeed(9))
        assertEquals(1, ReaderViewModel.validSpeed(-3))
        assertEquals(0, ReaderViewModel.validSpeed(0))
        assertEquals(1, ReaderViewModel.validSpeed(1))
        assertEquals(2, ReaderViewModel.validSpeed(2))
    }
}
