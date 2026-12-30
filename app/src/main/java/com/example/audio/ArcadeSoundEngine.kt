package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import com.example.R
import com.example.data.model.DialogueCue
import com.example.game.ChaseAudioCallback
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hybrid game audio engine:
 * - Multi-track randomized retro-Iranian arcade synth music in real-time AudioTrack PCM
 *   (safe fallback replacing corrupted mus_*.m4a attachments with zero MediaPlayer errors)
 * - Random police callout playback from res/raw/police_1..police_3 when closing in on suspects
 * - Real-time AudioTrack PCM SFX synthesizer (engine RPM, siren wail, nitro roar, collisions, fanfare)
 */
class ArcadeSoundEngine(context: Context) : ChaseAudioCallback {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sampleRate = 22050
    private val bufferSamples = 512

    private val policeCalloutClips = listOf(
        R.raw.police_1,
        R.raw.police_2,
        R.raw.police_3,
    )

    private data class SynthTrack(
        val bpm: Double,
        val bassNotes: DoubleArray,
        val leadNotes: DoubleArray,
    )

    // 4 distinct 16-step arcade synth grooves (Hijaz, Minor Synthwave, Northern Mist, Phrygian Chase)
    private val synthTracks = listOf(
        SynthTrack(
            bpm = 142.0,
            bassNotes = doubleArrayOf(73.42, 73.42, 146.83, 73.42, 87.31, 87.31, 110.00, 98.00, 73.42, 73.42, 146.83, 73.42, 77.78, 77.78, 92.50, 87.31),
            leadNotes = doubleArrayOf(293.66, 311.13, 369.99, 392.00, 440.00, 392.00, 369.99, 311.13, 293.66, 0.0, 440.00, 466.16, 440.00, 392.00, 369.99, 311.13),
        ),
        SynthTrack(
            bpm = 134.0,
            bassNotes = doubleArrayOf(82.41, 82.41, 164.81, 82.41, 98.00, 98.00, 196.00, 98.00, 110.00, 110.00, 220.00, 110.00, 92.50, 92.50, 123.47, 98.00),
            leadNotes = doubleArrayOf(329.63, 392.00, 493.88, 392.00, 440.00, 493.88, 587.33, 493.88, 523.25, 493.88, 440.00, 392.00, 369.99, 392.00, 493.88, 0.0),
        ),
        SynthTrack(
            bpm = 126.0,
            bassNotes = doubleArrayOf(55.00, 55.00, 110.00, 55.00, 65.41, 65.41, 130.81, 65.41, 73.42, 73.42, 146.83, 73.42, 61.74, 61.74, 82.41, 73.42),
            leadNotes = doubleArrayOf(220.00, 261.63, 329.63, 293.66, 261.63, 329.63, 392.00, 329.63, 440.00, 392.00, 329.63, 293.66, 261.63, 246.94, 220.00, 0.0),
        ),
        SynthTrack(
            bpm = 150.0,
            bassNotes = doubleArrayOf(98.00, 98.00, 196.00, 103.83, 98.00, 98.00, 146.83, 130.81, 98.00, 98.00, 196.00, 103.83, 116.54, 103.83, 98.00, 87.31),
            leadNotes = doubleArrayOf(392.00, 415.30, 493.88, 523.25, 587.33, 523.25, 493.88, 415.30, 392.00, 415.30, 587.33, 523.25, 493.88, 415.30, 392.00, 349.23),
        ),
    )

    @Volatile private var running = false
    @Volatile private var inChaseMode = false
    @Volatile private var musicVolume = 0.7f
    @Volatile private var sfxVolume = 0.85f
    @Volatile private var voiceRadioEnabled = true
    @Volatile private var currentTrackIndex = Random.nextInt(synthTracks.size)

    // Continuous game audio params
    @Volatile private var speedRatio = 0f
    @Volatile private var nitroActive = false
    @Volatile private var sirenActive = false
    @Volatile private var chaseIntensity = 0.3f

    // One-shot SFX envelopes
    @Volatile private var crashEnv = 0f
    @Volatile private var ramEnv = 0f
    @Volatile private var nearMissEnv = 0f
    @Volatile private var radioBeepTimer = 0f
    @Volatile private var fanfareTimer = 0f
    @Volatile private var fanfareWin = true

    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    @Volatile private var isAppPaused = false
    @Volatile private var duckMusicForVoice = false

    private var policePlayer: MediaPlayer? = null
    private var lastPoliceClipResId: Int? = null

    private var tts: TextToSpeech? = null
    @Volatile private var ttsPersianReady = false

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale("fa", "IR"))
                ttsPersianReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
    }

    fun applySettings(musicVol: Float, sfxVol: Float, voiceEnabled: Boolean) {
        musicVolume = musicVol.coerceIn(0f, 1f)
        sfxVolume = sfxVol.coerceIn(0f, 1f)
        voiceRadioEnabled = voiceEnabled
        mainHandler.post {
            val vol = sfxVolume.coerceIn(0f, 1f)
            runCatching { policePlayer?.setVolume(vol, vol) }
        }
    }

    fun setChaseMode(active: Boolean) {
        inChaseMode = active
        if (!active) {
            speedRatio = 0f
            nitroActive = false
            sirenActive = false
            mainHandler.post { stopPoliceCallout() }
        } else {
            pickNextRandomMusicTrack()
        }
    }

    private fun pickNextRandomMusicTrack() {
        val nextOptions = (synthTracks.indices).filter { it != currentTrackIndex }
        currentTrackIndex = if (nextOptions.isNotEmpty()) nextOptions.random() else 0
    }

    fun onAppPause() {
        isAppPaused = true
        mainHandler.post {
            runCatching {
                if (policePlayer?.isPlaying == true) policePlayer?.pause()
            }
        }
    }

    fun onAppResume() {
        isAppPaused = false
    }

    private fun playRandomPoliceCallout() {
        if (!voiceRadioEnabled || isAppPaused || sfxVolume <= 0.01f) return
        val alreadyPlaying = runCatching { policePlayer?.isPlaying == true }.getOrDefault(false)
        if (alreadyPlaying) return

        val candidates = policeCalloutClips.filter { it != lastPoliceClipResId }.ifEmpty { policeCalloutClips }
        val chosen = candidates.random()
        lastPoliceClipResId = chosen

        stopPoliceCallout()
        val player = MediaPlayer()
        policePlayer = player

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            val afd = appContext.resources.openRawResourceFd(chosen)
            if (afd == null) {
                runCatching { player.release() }
                if (policePlayer === player) policePlayer = null
                return
            }
            try {
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            } finally {
                runCatching { afd.close() }
            }

            player.setOnErrorListener { mp, _, _ ->
                duckMusicForVoice = false
                runCatching { mp.release() }
                if (policePlayer === mp) policePlayer = null
                true
            }
            player.setOnCompletionListener { mp ->
                duckMusicForVoice = false
                runCatching { mp.release() }
                if (policePlayer === mp) policePlayer = null
            }
            player.setOnPreparedListener { mp ->
                if (isAppPaused || !running || policePlayer !== mp) {
                    duckMusicForVoice = false
                    runCatching { mp.release() }
                    if (policePlayer === mp) policePlayer = null
                    return@setOnPreparedListener
                }
                val vol = sfxVolume.coerceIn(0f, 1f)
                runCatching {
                    mp.setVolume(vol, vol)
                    duckMusicForVoice = true
                    mp.start()
                }.onFailure {
                    duckMusicForVoice = false
                    runCatching { mp.release() }
                    if (policePlayer === mp) policePlayer = null
                }
            }
            player.prepareAsync()
        } catch (_: Throwable) {
            duckMusicForVoice = false
            runCatching { player.release() }
            if (policePlayer === player) policePlayer = null
        }
    }

    private fun stopPoliceCallout() {
        duckMusicForVoice = false
        val player = policePlayer
        policePlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
    }

    fun start() {
        if (running) return
        running = true
        pickNextRandomMusicTrack()

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(bufferSamples * 4)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        runCatching { track.play() }

        audioThread = thread(start = true, name = "ArcadeAudioSynth") {
            val pcm = ShortArray(bufferSamples)
            val rng = Random(1337)
            var timeSec = 0.0
            var enginePhase = 0.0
            var sirenPhase = 0.0
            var fanfarePhase = 0.0
            var bassPhase = 0.0
            var leadPhase = 0.0
            var stepAccSec = 0.0
            var stepIndex = 0
            var barCount = 0

            val dt = 1.0 / sampleRate
            while (running) {
                val mVol = musicVolume * (if (duckMusicForVoice) 0.40f else 1.0f)
                val sVol = sfxVolume
                val chasing = inChaseMode
                val spd = speedRatio
                val nitro = nitroActive
                val siren = sirenActive
                val intensity = chaseIntensity
                val activeTrack = synthTracks[currentTrackIndex.coerceIn(0, synthTracks.lastIndex)]
                val stepDurSec = 60.0 / activeTrack.bpm / 4.0 // 16th-note step

                for (i in 0 until bufferSamples) {
                    timeSec += dt
                    stepAccSec += dt
                    if (stepAccSec >= stepDurSec) {
                        stepAccSec -= stepDurSec
                        stepIndex = (stepIndex + 1) % 16
                        if (stepIndex == 0) {
                            barCount++
                            if (barCount >= 16) {
                                barCount = 0
                                pickNextRandomMusicTrack()
                            }
                        }
                    }

                    var musicSample = 0.0
                    if (mVol > 0.01f && !isAppPaused) {
                        val stepProgress = (stepAccSec / stepDurSec).coerceIn(0.0, 1.0)
                        val bassFreq = activeTrack.bassNotes[stepIndex]
                        bassPhase += bassFreq * dt
                        val bassEnv = exp(-stepProgress * 3.8)
                        val bassWave = ((bassPhase % 1.0) * 2.0 - 1.0) * 0.55 + sin(2.0 * PI * bassPhase) * 0.45
                        musicSample += bassWave * bassEnv * 0.24

                        val leadFreq = activeTrack.leadNotes[stepIndex]
                        if (leadFreq > 0.0) {
                            leadPhase += leadFreq * dt
                            val leadEnv = exp(-stepProgress * 2.6)
                            val leadWave = if ((leadPhase % 1.0) < 0.35) 1.0 else -1.0
                            val leadGain = if (chasing) 0.14 + intensity * 0.07 else 0.10
                            musicSample += leadWave * leadEnv * leadGain
                        }

                        // Kick on 0, 4, 8, 12
                        if (stepIndex % 4 == 0) {
                            val kickEnv = exp(-stepProgress * 12.0)
                            val kickFreq = 48.0 + 115.0 * exp(-stepProgress * 18.0)
                            musicSample += sin(2.0 * PI * kickFreq * stepAccSec) * kickEnv * 0.34
                        }
                        // Snare on 4 and 12
                        if (stepIndex == 4 || stepIndex == 12) {
                            val snareEnv = exp(-stepProgress * 10.0)
                            musicSample += (rng.nextDouble() * 2.0 - 1.0) * snareEnv * (if (chasing) 0.20 else 0.12)
                        }
                        // Hi-hat on offbeats during chase
                        if (chasing && stepIndex % 2 == 1) {
                            val hatEnv = exp(-stepProgress * 20.0)
                            musicSample += (rng.nextDouble() * 2.0 - 1.0) * hatEnv * 0.08
                        }
                    }

                    var sfxSample = 0.0
                    if (sVol > 0.01f && !isAppPaused) {
                        if (chasing) {
                            val engineFreq = 42.0 + spd * 88.0 + if (nitro) 30.0 else 0.0
                            enginePhase += engineFreq * dt
                            val eng = sin(2.0 * PI * enginePhase) * 0.6 + ((enginePhase % 1.0) * 2.0 - 1.0) * 0.4
                            sfxSample += eng * (0.09 + spd * 0.08)

                            if (siren) {
                                val lfo = sin(2.0 * PI * 1.9 * timeSec)
                                val sirenFreq = 780.0 + lfo * 240.0
                                sirenPhase += sirenFreq * dt
                                sfxSample += sin(2.0 * PI * sirenPhase) * 0.11
                            }

                            if (nitro) {
                                sfxSample += (rng.nextDouble() * 2.0 - 1.0) * 0.14
                            }
                        }

                        if (crashEnv > 0.005f) {
                            sfxSample += (rng.nextDouble() * 2.0 - 1.0) * crashEnv * 0.55
                            crashEnv *= 0.9991f
                        }
                        if (ramEnv > 0.005f) {
                            val thump = sin(2.0 * PI * 95.0 * timeSec) * 0.4 + (rng.nextDouble() * 2.0 - 1.0) * 0.6
                            sfxSample += thump * ramEnv * 0.55
                            ramEnv *= 0.9992f
                        }
                        if (nearMissEnv > 0.005f) {
                            sfxSample += sin(2.0 * PI * (480.0 + nearMissEnv * 420.0) * timeSec) * nearMissEnv * 0.22
                            nearMissEnv *= 0.9985f
                        }
                        if (radioBeepTimer > 0f) {
                            radioBeepTimer -= dt.toFloat()
                            val beepFreq = if (radioBeepTimer > 0.07f) 1420.0 else 1760.0
                            sfxSample += sin(2.0 * PI * beepFreq * timeSec) * 0.18
                        }
                        if (fanfareTimer > 0f) {
                            fanfareTimer -= dt.toFloat()
                            val fFreq = if (fanfareWin) {
                                when {
                                    fanfareTimer > 0.45f -> 523.25
                                    fanfareTimer > 0.28f -> 659.25
                                    else -> 783.99
                                }
                            } else {
                                if (fanfareTimer > 0.3f) 311.13 else 233.08
                            }
                            fanfarePhase += fFreq * dt
                            sfxSample += sin(2.0 * PI * fanfarePhase) * 0.24
                        }
                    }

                    val mixed = (musicSample * mVol + sfxSample * sVol).coerceIn(-0.95, 0.95)
                    pcm[i] = (mixed * 32767.0).toInt().toShort()
                }
                val written = track.write(pcm, 0, pcm.size)
                if (written < 0) break
            }
        }
    }

    fun stop() {
        running = false
        mainHandler.post { stopPoliceCallout() }
        runCatching {
            audioThread?.join(250)
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioThread = null
        audioTrack = null
    }

    fun release() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
    }

    override fun onCollision(heavy: Boolean) {
        crashEnv = if (heavy) 1.0f else 0.6f
    }

    override fun onSuspectRam(critical: Boolean) {
        ramEnv = if (critical) 1.0f else 0.8f
    }

    override fun onNearMiss() {
        nearMissEnv = 0.85f
    }

    override fun onNitroStart() {
        nearMissEnv = 0.7f
    }

    override fun onCloseToSuspect() {
        mainHandler.post { playRandomPoliceCallout() }
    }

    override fun onDialogueCue(cue: DialogueCue) {
        if (!voiceRadioEnabled) return
        radioBeepTimer = 0.14f
        val rawId = appContext.resources.getIdentifier(cue.voiceAssetKey, "raw", appContext.packageName)
        if (rawId == 0 && ttsPersianReady && (policePlayer == null)) {
            runCatching {
                tts?.speak(cue.textFa, TextToSpeech.QUEUE_FLUSH, null, cue.id)
            }
        }
    }

    override fun onMissionWin() {
        fanfareWin = true
        fanfareTimer = 0.65f
        mainHandler.post { stopPoliceCallout() }
    }

    override fun onMissionFail() {
        fanfareWin = false
        fanfareTimer = 0.6f
        mainHandler.post { stopPoliceCallout() }
    }

    override fun updateContinuousAudio(
        speedRatio: Float,
        nitroActive: Boolean,
        sirenActive: Boolean,
        intensity: Float,
    ) {
        this.speedRatio = speedRatio
        this.nitroActive = nitroActive
        this.sirenActive = sirenActive
        this.chaseIntensity = intensity
    }
}
