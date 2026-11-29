package com.androdevs.luckysevens.audio

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 27/11/2026 at 21:0
 *Year: 2026
 */
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Binder
import android.os.IBinder
import com.androdevs.luckysevens.R
import com.androdevs.luckysevens.LuckySevensApp
import com.androdevs.luckysevens.data.AppPreferences
import android.media.SoundPool
import com.androdevs.luckysevens.domain.SpinOutcome
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.net.Uri
import android.widget.Toast

/**
 * Servicio de audio de la app: iniciado y enlazado.
 * En este primer bloque solo reproduce la melodía oficial en bucle.
 */
class AudioService : Service() {

    // Binder local: lo que recibe la Activity al enlazarse para poder llamar al servicio.
    inner class LocalBinder : Binder() {
        fun getService(): AudioService = this@AudioService
    }

    private val binder = LocalBinder()
    companion object {
        // Volumen de la música respecto al del archivo (0.0 = silencio, 1.0 = original).
        private const val MUSIC_VOLUME = 0.2f
        // Volumen de los efectos. Más alto que la música para que se oigan por encima.
        private const val EFFECTS_VOLUME = 1.0f
        // Cuántos efectos pueden sonar a la vez (por ejemplo, la cola del giro y el resultado).
        private const val MAX_EFFECT_STREAMS = 3
    }
    private var player: MediaPlayer? = null
    private var isPrepared = false
    private var playingSource: String? = null  // melodía con la que se creó el reproductor actual
    private var wantsToPlay = false

    private val audioManager: AudioManager by lazy { getSystemService(AudioManager::class.java) }
    private var focusRequest: AudioFocusRequest? = null
    private var hasFocus = false
    private var focusLostTemporarily = false
    // Efectos cortos. Los números son los identificadores que devuelve load().
    private var soundPool: SoundPool? = null
    private var spinSoundId = 0
    private var winSoundId = 0
    private var drawSoundId = 0
    private var lossSoundId = 0

    private val preferences: AppPreferences
        get() = (application as LuckySevensApp).appPreferences
    override fun onCreate() {
        super.onCreate()
        soundPool = createSoundPool()
    }
    override fun onBind(intent: Intent): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Si Android mata el servicio por falta de memoria, que no lo reinicie solo.
        return START_NOT_STICKY
    }

    /** La app está a la vista: la música suena si el jugador la tiene activada. */
    fun playMusic() {
        wantsToPlay = true
        updatePlayback()
    }

    /** La app ya no está a la vista: se pausa la música. */
    fun pauseMusic() {
        wantsToPlay = false
        updatePlayback()
    }

    /** Se llama cuando cambia un ajuste (por ejemplo, el interruptor de música). */
    fun refreshSettings() {
        updatePlayback()
    }
    /** Suena el efecto del giro. */
    fun playSpin() {
        playEffect(spinSoundId)
    }

    /** Suena el efecto del resultado del giro (victoria, empate o derrota). */
    fun playResult(outcome: SpinOutcome) {
        val soundId = when (outcome) {
            SpinOutcome.WIN -> winSoundId
            SpinOutcome.DRAW -> drawSoundId
            SpinOutcome.LOSS -> lossSoundId
        }
        playEffect(soundId)
    }

    // Respeta el interruptor de efectos: se lee justo antes de sonar, así el ajuste vale al instante.
    private fun playEffect(soundId: Int) {
        if (!preferences.effectsEnabled) return
        if (focusLostTemporarily) return
        soundPool?.play(soundId, EFFECTS_VOLUME, EFFECTS_VOLUME, 1, 0, 1f)
    }

    private fun createSoundPool(): SoundPool {
        val pool = SoundPool.Builder()
            .setMaxStreams(MAX_EFFECT_STREAMS)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
        spinSoundId = pool.load(this, R.raw.sfx_spin, 1)
        winSoundId = pool.load(this, R.raw.sfx_win, 1)
        drawSoundId = pool.load(this, R.raw.sfx_draw, 1)
        lossSoundId = pool.load(this, R.raw.sfx_loss, 1)
        return pool
    }
    // Único sitio que decide si suena o no: app a la vista, música activada Y foco de audio.
    // Único sitio que decide si suena o no: app a la vista, música activada Y foco de audio.
    private fun updatePlayback() {
        val shouldPlay = wantsToPlay && preferences.musicEnabled
        if (shouldPlay) {
            // Llamada o alarma en curso: se reanuda sola cuando el sistema nos devuelva el foco.
            if (focusLostTemporarily) return
            // Sin foco no se suena.
            if (!hasFocus && !requestFocus()) return
            // Si el jugador ha cambiado de melodía, se suelta el reproductor viejo.
            if (player != null && playingSource != wantedSource()) releasePlayer()
            val p = player ?: createPlayer()
            if (isPrepared && !p.isPlaying) p.start()
        } else {
            pausePlayer()
            abandonFocus()
        }
    }

    private fun pausePlayer() {
        val p = player
        if (isPrepared && p != null && p.isPlaying) p.pause()
    }

    // El sistema nos avisa aquí cuando otra app (o una llamada) nos quita o nos devuelve el foco.
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                focusLostTemporarily = false
                updatePlayback()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                focusLostTemporarily = true
                pausePlayer()
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                pausePlayer()
                abandonFocus()
            }
            // AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK: no hacemos nada, el sistema baja el volumen solo.
        }
    }

    private fun requestFocus(): Boolean {
        val request = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setOnAudioFocusChangeListener(focusListener, Handler(Looper.getMainLooper()))
            .build()
            .also { focusRequest = it }
        hasFocus =
            audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasFocus
    }

    private fun abandonFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        hasFocus = false
        focusLostTemporarily = false
    }
    private fun createPlayer(): MediaPlayer {
        val source = wantedSource()
        val p = MediaPlayer()
        p.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        try {
            if (source == AppPreferences.MELODY_OFFICIAL) {
                resources.openRawResourceFd(R.raw.music_official).use { afd ->
                    p.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
            } else {
                p.setDataSource(applicationContext, Uri.parse(source))
            }
        } catch (e: Exception) {
            // El archivo elegido no se puede abrir: se vuelve a la oficial.
            p.release()
            if (source == AppPreferences.MELODY_OFFICIAL) throw e
            fallBackToOfficial()
            return createPlayer()
        }
        p.isLooping = true
        p.setVolume(MUSIC_VOLUME, MUSIC_VOLUME)
        p.setOnPreparedListener {
            isPrepared = true
            updatePlayback()
        }
        p.setOnErrorListener { _, _, _ ->
            onPlayerError()
            true
        }
        p.prepareAsync()
        player = p
        playingSource = source
        return p
    }

    // Qué melodía toca ahora: la URI elegida, o la oficial.
    private fun wantedSource(): String {
        val uri = preferences.deviceMusicUri
        return if (preferences.melodyChoice == AppPreferences.MELODY_DEVICE && uri != null) {
            uri
        } else {
            AppPreferences.MELODY_OFFICIAL
        }
    }

    private fun releasePlayer() {
        player?.release()
        player = null
        isPrepared = false
        playingSource = null
    }

    // Vuelve a la melodía oficial y avisa al jugador de por qué.
    private fun fallBackToOfficial() {
        preferences.melodyChoice = AppPreferences.MELODY_OFFICIAL
        Toast.makeText(applicationContext, R.string.audio_melody_error, Toast.LENGTH_LONG).show()
    }

    // El reproductor ha fallado: se suelta y, si era un archivo del dispositivo, se vuelve a la oficial.
    private fun onPlayerError() {
        val failedSource = playingSource
        releasePlayer()
        if (failedSource != null && failedSource != AppPreferences.MELODY_OFFICIAL) {
            fallBackToOfficial()
            updatePlayback()
        }
    }

    override fun onDestroy() {
        abandonFocus()
        player?.release()
        player = null
        isPrepared = false
        soundPool?.release()
        soundPool = null
        super.onDestroy()
    }
}