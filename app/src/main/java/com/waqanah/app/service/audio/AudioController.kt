package com.waqanah.app.service.audio

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// All public functions are intended to be called on the main thread.
class AudioController(context: Context) {

    private val appContext = context.applicationContext

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingAction: (() -> Unit)? = null

    private val _playerState = MutableStateFlow(AudioPlayerState())
    val playerState: StateFlow<AudioPlayerState> = _playerState.asStateFlow()

    private fun ensureController(onReady: (MediaController) -> Unit) {
        val existing = controller
        if (existing != null) {
            onReady(existing)
            return
        }

        pendingAction = {
            controller?.let(onReady)
        }

        if (controllerFuture == null) {
            _playerState.value = _playerState.value.copy(isLoading = true)
            try {
                val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
                val future = MediaController.Builder(appContext, token)
                    .setListener(object : MediaController.Listener {
                        override fun onDisconnected(controller: MediaController) {
                            this@AudioController.controller = null
                            this@AudioController.controllerFuture = null
                            this@AudioController.pendingAction = null
                            _playerState.value = AudioStateMapper.map(
                                isPlaying = false,
                                playbackState = Player.STATE_IDLE,
                                hasError = false
                            )
                        }
                    })
                    .buildAsync()
                controllerFuture = future

                future.addListener({
                    try {
                        val ctrl = future.get()
                        controller = ctrl
                        attachListener(ctrl)
                        val action = pendingAction
                        pendingAction = null
                        action?.invoke()
                    } catch (e: Exception) {
                        Log.e(TAG, "MediaController connection failed: ${e.javaClass.simpleName}")
                        controllerFuture?.let { MediaController.releaseFuture(it) }
                        controllerFuture = null
                        _playerState.value = AudioStateMapper.map(
                            isPlaying = false,
                            playbackState = Player.STATE_IDLE,
                            hasError = true,
                            errorMessage = "MediaController connection failed: ${e.javaClass.simpleName}"
                        )
                        pendingAction = null
                    }
                }, ContextCompat.getMainExecutor(appContext))
            } catch (e: Exception) {
                Log.e(TAG, "Failed initializing SessionToken: ${e.javaClass.simpleName}")
                controllerFuture?.let { MediaController.releaseFuture(it) }
                controllerFuture = null
                _playerState.value = AudioStateMapper.map(
                    isPlaying = false,
                    playbackState = Player.STATE_IDLE,
                    hasError = true,
                    errorMessage = "Failed initializing SessionToken: ${e.javaClass.simpleName}"
                )
            }
        }
    }

    private fun attachListener(ctrl: MediaController) {
        ctrl.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updateState(ctrl, hasError = false)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                updateState(ctrl, hasError = false)
            }

            override fun onPlayerError(error: PlaybackException) {
                updateState(ctrl, hasError = true, errorMsg = error.javaClass.simpleName)
            }
        })
        updateState(ctrl, hasError = false)
    }

    private fun updateState(ctrl: MediaController, hasError: Boolean, errorMsg: String? = null) {
        val mapped = AudioStateMapper.map(
            isPlaying = ctrl.isPlaying,
            playbackState = ctrl.playbackState,
            hasError = hasError,
            errorMessage = errorMsg,
            currentPositionMs = ctrl.currentPosition.coerceAtLeast(0L),
            durationMs = ctrl.duration.coerceAtLeast(0L)
        )
        _playerState.value = mapped
    }

    fun playAyah(url: String, title: String? = null, artist: String? = null) {
        if (url.isBlank()) return
        ensureController { ctrl ->
            val currentItem = ctrl.currentMediaItem
            val currentUri = currentItem?.localConfiguration?.uri?.toString()

            if (currentUri == url && ctrl.playbackState != Player.STATE_ENDED) {
                ctrl.play()
            } else {
                val mediaItem = MediaItem.Builder()
                    .setUri(url)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(title)
                            .setArtist(artist)
                            .build()
                    )
                    .build()
                ctrl.setMediaItem(mediaItem)
                ctrl.prepare()
                ctrl.play()
            }
        }
    }

    fun pauseAudio() {
        pendingAction = null
        val ctrl = controller
        if (ctrl != null) {
            ctrl.pause()
        } else {
            _playerState.value = AudioStateMapper.map(
                isPlaying = false,
                playbackState = Player.STATE_IDLE,
                hasError = false
            )
        }
    }

    fun stopAudio() {
        pendingAction = null
        val ctrl = controller
        if (ctrl != null) {
            ctrl.stop()
            ctrl.clearMediaItems()
        }
        _playerState.value = AudioStateMapper.map(
            isPlaying = false,
            playbackState = Player.STATE_IDLE,
            hasError = false
        )
    }

    fun releaseController() {
        controllerFuture?.let { future ->
            MediaController.releaseFuture(future)
        }
        controllerFuture = null
        controller = null
        pendingAction = null
    }

    companion object {
        private const val TAG = "AudioController"
    }
}
