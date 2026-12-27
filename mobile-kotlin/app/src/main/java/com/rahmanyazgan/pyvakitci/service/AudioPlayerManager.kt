package com.rahmanyazgan.pyvakitci.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import com.rahmanyazgan.pyvakitci.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class AudioPlayerManager(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    var onCompletionListener: (() -> Unit)? = null

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null

    private val playbackAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .setUsage(AudioAttributes.USAGE_ALARM)
        .build()

    companion object {
        private val playbackLock = Any()

        @Volatile
        var activeInstance: AudioPlayerManager? = null

        @Volatile
        var currentPlayingTag: String? = null

        @Volatile
        var lastTriggeredKey: String? = null

        private val _currentPlayingTagFlow = MutableStateFlow<String?>(null)
        val currentPlayingTagFlow: StateFlow<String?> = _currentPlayingTagFlow.asStateFlow()

        private val _isEzanPlaying = MutableStateFlow(false)
        val isEzanPlayingFlow: StateFlow<Boolean> = _isEzanPlaying.asStateFlow()
        val isEzanPlaying: Boolean
            get() = _isEzanPlaying.value

        fun isScheduledTag(tag: String?): Boolean =
            tag != null && (tag.startsWith("ezan_") || tag.startsWith("uyari_"))

        fun isAnyAudioPlaying(): Boolean = synchronized(playbackLock) {
            activeInstance?.isPlaying() == true
        }

        val isScheduledAudioPlaying: Boolean
            get() = synchronized(playbackLock) {
                activeInstance?.isPlaying() == true && isScheduledTag(currentPlayingTag)
            }

        fun stopActiveSound() {
            synchronized(playbackLock) {
                stopActiveSoundLocked()
            }
        }

        private fun stopActiveSoundLocked() {
            try {
                activeInstance?.stopSoundInternal()
            } catch (_: Exception) {}
            activeInstance = null
            currentPlayingTag = null
            _currentPlayingTagFlow.value = null
            _isEzanPlaying.value = false
        }
    }

    fun isInCall(): Boolean = try {
        audioManager.mode == AudioManager.MODE_IN_CALL ||
            audioManager.mode == AudioManager.MODE_IN_COMMUNICATION ||
            audioManager.mode == AudioManager.MODE_RINGTONE
    } catch (_: Exception) {
        false
    }

    private fun requestAudioFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                    .setAudioAttributes(playbackAudioAttributes)
                    .setWillPauseWhenDucked(false)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener { /* Exclusive alarm playback */ }
                    .build()
                audioFocusRequest = request
                audioManager.requestAudioFocus(request)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_ALARM,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
                )
            }
        } catch (_: Exception) {}
    }

    private fun abandonAudioFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(null)
            }
        } catch (_: Exception) {}
    }

    private fun invokeCompletion() {
        val cb = onCompletionListener
        onCompletionListener = null
        cb?.invoke()
    }

    private fun configureAndStartLocked(player: MediaPlayer, tag: String) {
        try {
            player.setWakeMode(context.applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
        } catch (_: Exception) {}
        player.setOnCompletionListener {
            stopSound()
            invokeCompletion()
        }
        player.setOnErrorListener { _, _, _ ->
            stopSound()
            invokeCompletion()
            true
        }
        mediaPlayer = player
        activeInstance = this
        currentPlayingTag = tag
        _currentPlayingTagFlow.value = tag
        _isEzanPlaying.value = tag.startsWith("ezan_")
        player.start()
    }

    private fun canStartLocked(tag: String): Boolean {
        val playing = activeInstance?.isPlaying() == true
        if (playing && tag.startsWith("preview_") && isScheduledTag(currentPlayingTag)) {
            return false
        }
        if (playing && tag.isNotEmpty() && tag == currentPlayingTag) {
            return false
        }
        return true
    }

    fun playSound(rawResId: Int, tag: String = "") {
        if (isInCall()) {
            invokeCompletion()
            return
        }
        synchronized(playbackLock) {
            if (!canStartLocked(tag)) return

            stopActiveSoundLocked()
            try {
                requestAudioFocus()
                val player = MediaPlayer.create(
                    context,
                    rawResId,
                    playbackAudioAttributes,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                if (player == null) {
                    abandonAudioFocus()
                    invokeCompletion()
                    return
                }
                configureAndStartLocked(player, tag)
            } catch (_: Exception) {
                stopSoundInternal()
                invokeCompletion()
            }
        }
    }

    fun playAudio(soundSource: String, tag: String = "") {
        val isCustomFile = soundSource.startsWith("/") ||
            soundSource.startsWith("content://") ||
            File(soundSource).exists()

        if (!isCustomFile) {
            val resId = getRawResourceId(soundSource)
            if (resId != 0) {
                playSound(resId, tag)
            } else {
                invokeCompletion()
            }
            return
        }

        if (isInCall()) {
            invokeCompletion()
            return
        }
        synchronized(playbackLock) {
            if (!canStartLocked(tag)) return

            stopActiveSoundLocked()
            try {
                requestAudioFocus()
                val player = MediaPlayer().apply {
                    setAudioAttributes(playbackAudioAttributes)
                    if (soundSource.startsWith("content://")) {
                        setDataSource(context, Uri.parse(soundSource))
                    } else {
                        setDataSource(soundSource)
                    }
                    prepare()
                }
                configureAndStartLocked(player, tag)
            } catch (_: Exception) {
                stopSoundInternal()
                invokeCompletion()
            }
        }
    }

    fun playByName(soundName: String, tag: String = "") {
        playAudio(soundName, tag)
    }

    fun stopSound() {
        synchronized(playbackLock) {
            stopSoundInternal()
        }
    }

    private fun stopSoundInternal() {
        abandonAudioFocus()
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (_: Exception) {}
        mediaPlayer = null
        if (activeInstance === this) {
            activeInstance = null
            currentPlayingTag = null
            _currentPlayingTagFlow.value = null
            _isEzanPlaying.value = false
        }
    }

    fun isPlaying(): Boolean = mediaPlayer?.isPlaying == true

    fun getRawResourceId(name: String): Int {
        val clean = name.lowercase().removeSuffix(".mp3")
        return when (clean) {
            "sabah_saba" -> R.raw.sabah_saba
            "ogle_rast" -> R.raw.ogle_rast
            "ikindi_hicaz" -> R.raw.ikindi_hicaz
            "aksam_segah" -> R.raw.aksam_segah
            "yatsi_ussak" -> R.raw.yatsi_ussak
            "ezan_duasi" -> R.raw.ezan_duasi
            "ezan_duasi_ar_tr" -> R.raw.ezan_duasi_ar_tr
            "sela" -> R.raw.sela
            "uyari" -> R.raw.uyari
            "besmele" -> R.raw.besmele
            else -> R.raw.uyari
        }
    }
}
