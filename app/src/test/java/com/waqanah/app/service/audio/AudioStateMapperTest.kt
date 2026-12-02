package com.waqanah.app.service.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioStateMapperTest {

    private companion object {
        const val STATE_IDLE = 1
        const val STATE_BUFFERING = 2
        const val STATE_READY = 3
        const val STATE_ENDED = 4
    }

    @Test
    fun `idle state returns not playing and not loading`() {
        val state = AudioStateMapper.map(isPlaying = false, playbackState = STATE_IDLE, hasError = false)
        assertFalse(state.isPlaying)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `buffering state returns loading and not playing`() {
        val state = AudioStateMapper.map(isPlaying = true, playbackState = STATE_BUFFERING, hasError = false)
        assertFalse(state.isPlaying)
        assertTrue(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `ready state when playing returns isPlaying true and isLoading false`() {
        val state = AudioStateMapper.map(
            isPlaying = true,
            playbackState = STATE_READY,
            hasError = false,
            currentPositionMs = 5000L,
            durationMs = 30000L
        )
        assertTrue(state.isPlaying)
        assertFalse(state.isLoading)
        assertEquals(5000L, state.currentPositionMs)
        assertEquals(30000L, state.durationMs)
        assertNull(state.error)
    }

    @Test
    fun `ready state when paused returns isPlaying false and isLoading false`() {
        val state = AudioStateMapper.map(isPlaying = false, playbackState = STATE_READY, hasError = false)
        assertFalse(state.isPlaying)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `ended state returns not playing and not loading`() {
        val state = AudioStateMapper.map(isPlaying = false, playbackState = STATE_ENDED, hasError = false)
        assertFalse(state.isPlaying)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `error overrides playbackState and returns error message`() {
        for (pbState in listOf(STATE_IDLE, STATE_BUFFERING, STATE_READY, STATE_ENDED)) {
            val state = AudioStateMapper.map(
                isPlaying = true,
                playbackState = pbState,
                hasError = true,
                errorMessage = "Network timeout"
            )
            assertFalse(state.isPlaying)
            assertFalse(state.isLoading)
            assertEquals("Network timeout", state.error)
        }
    }
}
