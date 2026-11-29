package com.termicast.app.player

import android.content.Context
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.exoplayer.ExoPlayer
import com.termicast.app.AppGraph
import com.termicast.app.data.EpisodeMatcher
import com.termicast.app.data.RepeatMode
import com.termicast.app.data.TermiMedia
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TrackOption(
    val id: String,
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int
)

data class PlayerUiState(
    val current: TermiMedia? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val speed: Float = 1f,
    val volume: Float = 1f,
    val repeatMode: RepeatMode = RepeatMode.ORDER,
    val error: String? = null,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val audioTracks: List<TrackOption> = emptyList(),
    val selectedAudioTrackId: String? = null,
    val subtitlesEnabled: Boolean = false,
    val decoder: String = "HW",
    val abStartMs: Long? = null,
    val abEndMs: Long? = null,
    val sleepTimerMinutes: Int? = null,
    val brightness: Float = 100f,
    val contrast: Float = 100f,
    val saturation: Float = 100f,
    val nightTint: Float = 0f,
    val volumeBoost: Int = 100,
    val mirror: Boolean = false,
    val aspectRatio: String = "Fit",
    val equalizerBands: List<Int> = listOf(0, 0, 0, 0, 0)
)

class PlayerManager {
    private lateinit var appContext: Context
    lateinit var player: ExoPlayer
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var currentMedia: TermiMedia? = null
    private var subtitleUri: Uri? = null
    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var abJob: Job? = null
    private var sleepJob: Job? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        player = ExoPlayer.Builder(appContext).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            setHandleAudioBecomingNoisy(true)
            setWakeMode(C.WAKE_MODE_LOCAL)
            repeatMode = Player.REPEAT_MODE_OFF
            addListener(listener)
        }
        startProgressLoop()
    }

    fun current(): TermiMedia? = currentMedia

    fun play(media: TermiMedia, autoPlay: Boolean = true) {
        if (!::player.isInitialized) return
        if (currentMedia?.uri != media.uri) subtitleUri = null
        currentMedia = media
        val builder = ExoMediaItem.Builder()
            .setUri(Uri.parse(media.uri))
            .setMimeType(media.mimeType)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(media.title)
                    .build()
            )
        subtitleUri?.let { subtitle ->
            builder.setSubtitleConfigurations(
                listOf(
                    ExoMediaItem.SubtitleConfiguration.Builder(subtitle)
                        .setMimeType(subtitleMimeType(subtitle))
                        .setLanguage("und")
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                )
            )
        }
        player.setMediaItem(builder.build())
        player.prepare()
        if (autoPlay) player.play()
        _state.update {
            it.copy(
                current = media,
                durationMs = media.durationMs,
                positionMs = 0L,
                bufferedMs = 0L,
                error = null,
                isPlaying = autoPlay
            )
        }
        PlaybackService.start(appContext)
    }

    private fun subtitleMimeType(uri: Uri): String {
        val name = uri.lastPathSegment.orEmpty().lowercase()
        return when {
            name.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            name.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
            else -> MimeTypes.APPLICATION_SUBRIP
        }
    }

    fun togglePlayPause() {
        if (!::player.isInitialized) return
        when (player.playbackState) {
            Player.STATE_ENDED -> {
                player.seekTo(0)
                player.play()
            }
            Player.STATE_IDLE -> {
                player.prepare()
                player.play()
            }
            else -> if (player.isPlaying) player.pause() else player.play()
        }
    }

    fun playPause() = togglePlayPause()

    fun pause() {
        if (::player.isInitialized) player.pause()
    }

    fun seekTo(positionMs: Long) {
        if (::player.isInitialized) player.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun seekBy(deltaMs: Long) {
        if (!::player.isInitialized) return
        seekTo(player.currentPosition + deltaMs)
    }

    fun setSpeed(speed: Float) {
        if (!::player.isInitialized) return
        player.setPlaybackSpeed(speed.coerceIn(0.25f, 4f))
        _state.update { it.copy(speed = speed.coerceIn(0.25f, 4f)) }
    }

    fun setVolume(volume: Float) {
        if (!::player.isInitialized) return
        player.volume = volume.coerceIn(0f, 1f)
        _state.update { it.copy(volume = volume.coerceIn(0f, 1f)) }
    }

    fun setRepeatMode(mode: RepeatMode) {
        _state.update { it.copy(repeatMode = mode) }
    }

    fun next() {
        val media = currentMedia ?: return
        val repeat = _state.value.repeatMode
        AppGraph.queue.next(media.uri, repeat)?.let { play(it) }
    }

    fun previous() {
        val media = currentMedia ?: return
        val repeat = _state.value.repeatMode
        AppGraph.queue.previous(media.uri, repeat)?.let { play(it) }
    }

    fun setAbRepeat(startMs: Long?, endMs: Long?) {
        _state.update { it.copy(abStartMs = startMs, abEndMs = endMs) }
        abJob?.cancel()
        if (startMs != null && endMs != null && endMs > startMs) {
            abJob = scope.launch {
                while (isActive) {
                    delay(180)
                    if (::player.isInitialized && player.currentPosition >= endMs) {
                        player.seekTo(startMs)
                    }
                }
            }
        }
    }

    fun clearAbRepeat() = setAbRepeat(null, null)

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        _state.update { it.copy(sleepTimerMinutes = minutes) }
        if (minutes != null && minutes > 0) {
            sleepJob = scope.launch {
                delay(minutes * 60_000L)
                player.pause()
                _state.update { it.copy(sleepTimerMinutes = null) }
            }
        }
    }

    fun setBrightness(value: Float) {
        _state.update { it.copy(brightness = value.coerceIn(0f, 200f)) }
        applyVideoEffects()
    }

    fun setContrast(value: Float) {
        _state.update { it.copy(contrast = value.coerceIn(0f, 200f)) }
        applyVideoEffects()
    }

    fun setSaturation(value: Float) {
        _state.update { it.copy(saturation = value.coerceIn(0f, 200f)) }
        applyVideoEffects()
    }

    fun setNightTint(value: Float) {
        _state.update { it.copy(nightTint = value.coerceIn(-100f, 100f)) }
        applyVideoEffects()
    }

    fun setMirror(enabled: Boolean) {
        _state.update { it.copy(mirror = enabled) }
    }

    fun setAspectRatio(value: String) {
        _state.update { it.copy(aspectRatio = value) }
        applyVideoEffects()
    }

    fun setVolumeBoost(percent: Int) {
        val safe = percent.coerceIn(100, 200)
        _state.update { it.copy(volumeBoost = safe) }
        applyLoudness(safe)
    }

    fun setEqualizerBands(bands: List<Int>) {
        _state.update { it.copy(equalizerBands = bands) }
        applyEqualizer(bands)
    }

    fun setSubtitleEnabled(enabled: Boolean) {
        _state.update { it.copy(subtitlesEnabled = enabled) }
        if (::player.isInitialized) {
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled)
                .build()
        }
    }

    fun loadSubtitle(uri: Uri) {
        subtitleUri = uri
        val media = currentMedia ?: return
        val position = if (::player.isInitialized) player.currentPosition else 0L
        val wasPlaying = ::player.isInitialized && player.isPlaying
        play(media, autoPlay = false)
        player.seekTo(position)
        if (wasPlaying) player.play()
        setSubtitleEnabled(true)
    }

    fun selectAudioTrack(option: TrackOption) {
        if (!::player.isInitialized) return
        val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
        val override = TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(override)
            .build()
        _state.update { it.copy(selectedAudioTrackId = option.id) }
    }

    fun setDecoder(mode: String) {
        _state.update { it.copy(decoder = mode) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun clear() {
        if (::player.isInitialized) {
            runCatching { player.stop() }
            runCatching { player.clearMediaItems() }
        }
        releaseAudioEffects()
        currentMedia = null
        subtitleUri = null
        abJob?.cancel()
        sleepJob?.cancel()
        _state.value = PlayerUiState()
        if (::appContext.isInitialized) {
            PlaybackService.stop(appContext)
        }
    }

    private fun applyVideoEffects() {
        if (!::player.isInitialized) return
        val state = _state.value
        val effects = mutableListOf<Effect>()
        val brightness = (state.brightness / 100f).coerceIn(0.05f, 2f)
        val tint = (state.nightTint / 100f).coerceIn(-1f, 1f)
        effects += RgbAdjustment.Builder()
            .setRedScale((brightness * (1f + tint * 0.28f)).coerceIn(0f, 2f))
            .setGreenScale((brightness * (1f + tint * 0.06f)).coerceIn(0f, 2f))
            .setBlueScale((brightness * (1f - tint * 0.32f)).coerceIn(0f, 2f))
            .build()
        effects += HslAdjustment.Builder()
            .adjustSaturation((state.saturation - 100f).coerceIn(-100f, 100f))
            .build()
        effects += Contrast(((state.contrast - 100f) / 100f).coerceIn(-1f, 1f))
        aspectRatioValue(state.aspectRatio)?.let { ratio ->
            // Fill/Stretch are handled by the real PlayerView resize mode using the
            // actual decoded video aspect. Explicit ratios are letterboxed here.
            effects += Presentation.createForAspectRatio(ratio, Presentation.LAYOUT_SCALE_TO_FIT)
        }
        runCatching { player.setVideoEffects(effects) }
    }

    private fun aspectRatioValue(label: String): Float? {
        return when (label) {
            "Fit", "Original", "Fill", "Stretch" -> null
            "16:9" -> 16f / 9f
            "4:3" -> 4f / 3f
            "18:9" -> 18f / 9f
            "19.5:9" -> 19.5f / 9f
            "20:9" -> 20f / 9f
            "21:9" -> 21f / 9f
            "1.85:1" -> 1.85f
            "2.21:1" -> 2.21f
            "2.35:1" -> 2.35f
            "2.39:1" -> 2.39f
            else -> null
        }
    }

    private fun releaseAudioEffects() {
        runCatching { equalizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        loudnessEnhancer = null
    }

    private fun applyLoudness(percent: Int) {
        if (!::player.isInitialized) return
        val session = player.audioSessionId
        if (session == C.AUDIO_SESSION_ID_UNSET) return
        runCatching {
            if (loudnessEnhancer == null) loudnessEnhancer = LoudnessEnhancer(session)
            loudnessEnhancer?.setTargetGain(((percent - 100) * 20).coerceAtLeast(0))
            loudnessEnhancer?.enabled = percent > 100
        }
    }

    private fun applyEqualizer(bands: List<Int>) {
        if (!::player.isInitialized) return
        val session = player.audioSessionId
        if (session == C.AUDIO_SESSION_ID_UNSET) return
        runCatching {
            if (equalizer == null) equalizer = Equalizer(0, session).apply { enabled = true }
            val eq = equalizer ?: return
            val count = eq.numberOfBands.toInt()
            bands.forEachIndexed { index, db ->
                if (index < count) {
                    eq.setBandLevel(index.toShort(), (db * 100).toShort())
                }
            }
        }
    }

    private fun startProgressLoop() {
        scope.launch {
            while (isActive) {
                if (::player.isInitialized) {
                    val duration = player.duration.takeIf { it > 0L } ?: currentMedia?.durationMs ?: 0L
                    _state.update {
                        it.copy(
                            isPlaying = player.isPlaying,
                            isBuffering = player.playbackState == Player.STATE_BUFFERING,
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                            durationMs = duration,
                            bufferedMs = player.bufferedPosition.coerceAtLeast(0L)
                        )
                    }
                }
                delay(500)
            }
        }
    }

    private fun handleEnded() {
        val media = currentMedia ?: return
        val repeat = _state.value.repeatMode
        if (repeat == RepeatMode.STOP) {
            _state.update { it.copy(isPlaying = false) }
            return
        }
        if (repeat == RepeatMode.ONE) {
            player.seekTo(0)
            player.play()
            return
        }
        val next = AppGraph.queue.next(media.uri, repeat)
        if (next != null) {
            play(next)
            return
        }
        if (repeat == RepeatMode.ALL) {
            AppGraph.queue.snapshot().firstOrNull()?.let {
                play(it)
                return
            }
        }
        val aiNext = EpisodeMatcher.findNext(media, AppGraph.media.cached(), includeLaterSeasons = true)
        if (aiNext != null) {
            AppGraph.queue.add(aiNext)
            play(aiNext)
            return
        }
        _state.update { it.copy(isPlaying = false) }
    }

    private fun updateTracks(tracks: Tracks = player.currentTracks) {
        val audio = mutableListOf<TrackOption>()
        tracks.groups.forEachIndexed { groupIndex, group ->
            if (group.type == C.TRACK_TYPE_AUDIO) {
                for (trackIndex in 0 until group.length) {
                    val format = group.getTrackFormat(trackIndex)
                    val label = format.label?.toString()
                        ?: format.language?.toString()
                        ?: "Audio ${audio.size + 1}"
                    audio += TrackOption(
                        id = "${groupIndex}_$trackIndex",
                        label = label,
                        groupIndex = groupIndex,
                        trackIndex = trackIndex
                    )
                }
            }
        }
        _state.update { it.copy(audioTracks = audio) }
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) PlaybackService.start(appContext)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update { it.copy(isBuffering = playbackState == Player.STATE_BUFFERING) }
            if (playbackState == Player.STATE_READY) {
                updateTracks()
                applyVideoEffects()
            }
            if (playbackState == Player.STATE_ENDED) {
                handleEnded()
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _state.update { it.copy(error = error.message ?: "Playback error") }
        }

        override fun onTracksChanged(tracks: Tracks) {
            updateTracks(tracks)
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            releaseAudioEffects()
            val state = _state.value
            if (state.volumeBoost > 100) applyLoudness(state.volumeBoost)
            if (state.equalizerBands.any { it != 0 }) applyEqualizer(state.equalizerBands)
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            _state.update { it.copy(videoWidth = videoSize.width, videoHeight = videoSize.height) }
        }
    }
}
