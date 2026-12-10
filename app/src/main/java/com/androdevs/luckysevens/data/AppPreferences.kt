package com.androdevs.luckysevens.data

/**
 *Project: Luchy Sevens
 *Created by: Milena
 *On: 28/11/2026 at 00:0
 *Year: 2026
 */
import android.content.Context
import android.content.SharedPreferences

/**
 * Ajustes del jugador guardados en SharedPreferences.
 * Una sola instancia, creada en LuckySevensApp.
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /** ¿Debe sonar la música de fondo? Por defecto, sí. */
    var musicEnabled: Boolean
        get() = prefs.getBoolean(KEY_MUSIC_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_MUSIC_ENABLED, value).apply()
        }
    /** ¿Deben sonar los efectos de sonido del juego? Por defecto, sí. */
    var effectsEnabled: Boolean
        get() = prefs.getBoolean(KEY_EFFECTS_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_EFFECTS_ENABLED, value).apply()
        }

    /** Qué melodía suena: MELODY_OFFICIAL (por defecto) o MELODY_DEVICE. */
    var melodyChoice: String
        get() = prefs.getString(KEY_MELODY_CHOICE, MELODY_OFFICIAL) ?: MELODY_OFFICIAL
        set(value) {
            prefs.edit().putString(KEY_MELODY_CHOICE, value).apply()
        }

    /** Dirección (URI) de la música elegida en el dispositivo, o null si no hay ninguna. */
    var deviceMusicUri: String?
        get() = prefs.getString(KEY_DEVICE_MUSIC_URI, null)
        set(value) {
            prefs.edit().putString(KEY_DEVICE_MUSIC_URI, value).apply()
        }

    /** Nombre del archivo elegido, para enseñarlo en Ajustes. */
    var deviceMusicName: String?
        get() = prefs.getString(KEY_DEVICE_MUSIC_NAME, null)
        set(value) {
            prefs.edit().putString(KEY_DEVICE_MUSIC_NAME, value).apply()
        }


    /** ¿Ya se mostró el diálogo de permisos de la primera victoria? Solo se pregunta una vez. */
    var permissionsAsked: Boolean
        get() = prefs.getBoolean(KEY_PERMISSIONS_ASKED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_PERMISSIONS_ASKED, value).apply()
        }
    /** ¿Ya vio el jugador el aviso de privacidad de las funciones online? Solo se muestra una vez (D-40). */
    var onlinePrivacySeen: Boolean
        get() = prefs.getBoolean(KEY_ONLINE_PRIVACY_SEEN, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ONLINE_PRIVACY_SEEN, value).apply()
        }
    companion object {
        private const val FILE_NAME = "lucky_sevens_prefs"
        private const val KEY_MUSIC_ENABLED = "music_enabled"
        private const val KEY_EFFECTS_ENABLED = "effects_enabled"
        const val MELODY_OFFICIAL = "official"
        const val MELODY_DEVICE = "device"
        private const val KEY_MELODY_CHOICE = "melody_choice"
        private const val KEY_DEVICE_MUSIC_URI = "device_music_uri"
        private const val KEY_DEVICE_MUSIC_NAME = "device_music_name"

        private const val KEY_PERMISSIONS_ASKED = "permissions_asked_v2"
        private const val KEY_ONLINE_PRIVACY_SEEN = "online_privacy_seen"
    }
}