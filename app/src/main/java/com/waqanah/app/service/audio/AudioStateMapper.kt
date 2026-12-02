package com.waqanah.app.service.audio

object AudioStateMapper {

    private const val STATE_IDLE = 1
    private const val STATE_BUFFERING = 2
    private const val STATE_READY = 3
    private const val STATE_ENDED = 4

    fun map(
        isPlaying: Boolean,
        playbackState: Int,
        hasError: Boolean,
        errorMessage: String? = null,
        currentPositionMs: Long = 0L,
        durationMs: Long = 0L
    ): AudioPlayerState {
        if (hasError) {
            return AudioPlayerState(
                isPlaying = false,
                isLoading = false,
                currentPositionMs = 0L,
                durationMs = 0L,
                error = errorMessage ?: "Audio playback error"
            )
        }

        return when (playbackState) {
            STATE_BUFFERING -> AudioPlayerState(
                isPlaying = false,
                isLoading = true,
                currentPositionMs = currentPositionMs,
                durationMs = durationMs,
                error = null
            )
            STATE_READY -> AudioPlayerState(
                isPlaying = isPlaying,
                isLoading = false,
                currentPositionMs = currentPositionMs,
                durationMs = durationMs,
                error = null
            )
            STATE_IDLE, STATE_ENDED -> AudioPlayerState(
                isPlaying = false,
                isLoading = false,
                currentPositionMs = 0L,
                durationMs = durationMs,
                error = null
            )
            else -> AudioPlayerState(
                isPlaying = false,
                isLoading = false,
                currentPositionMs = 0L,
                durationMs = 0L,
                error = null
            )
        }
    }
}
