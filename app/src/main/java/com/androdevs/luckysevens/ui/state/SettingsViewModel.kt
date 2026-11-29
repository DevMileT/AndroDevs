package com.androdevs.luckysevens.ui.state

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 28/11/2026 at 01:0
 *Year: 2026
 */
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.androdevs.luckysevens.data.AppPreferences

/** Lo que muestra la pantalla de Ajustes en su parte de sonido. */
data class SettingsUiState(
    val musicEnabled: Boolean = true,
    val effectsEnabled: Boolean = true,
    val melodyChoice: String = AppPreferences.MELODY_OFFICIAL,
    val deviceMusicName: String? = null
)

/**
 * Ajustes del jugador (D-17). Guarda los cambios en AppPreferences; avisar al servicio
 * de audio lo hace MainNavigation con AudioConnection (opción A, 2026-11-28).
 */
class SettingsViewModel(
    private val preferences: AppPreferences
) : ViewModel() {

    var uiState by mutableStateOf(
        SettingsUiState(
            musicEnabled = preferences.musicEnabled,
            effectsEnabled = preferences.effectsEnabled,
            melodyChoice = preferences.melodyChoice,
            deviceMusicName = preferences.deviceMusicName
        )
    )
        private set

    fun onMusicChange(enabled: Boolean) {
        preferences.musicEnabled = enabled
        uiState = uiState.copy(musicEnabled = enabled)
    }
    fun onEffectsChange(enabled: Boolean) {
        preferences.effectsEnabled = enabled
        uiState = uiState.copy(effectsEnabled = enabled)
    }

    fun onOfficialMelodySelected() {
        preferences.melodyChoice = AppPreferences.MELODY_OFFICIAL
        uiState = uiState.copy(melodyChoice = AppPreferences.MELODY_OFFICIAL)
    }
    // Activa la canción del dispositivo que ya estaba guardada, sin abrir el selector.
    fun onDeviceMelodySelected() {
        // Si todavía no hay ninguna guardada, no hay nada que activar.
        if (preferences.deviceMusicUri == null) return
        preferences.melodyChoice = AppPreferences.MELODY_DEVICE
        uiState = uiState.copy(melodyChoice = AppPreferences.MELODY_DEVICE)
    }

    fun onDeviceMusicPicked(uri: String, name: String) {
        preferences.deviceMusicUri = uri
        preferences.deviceMusicName = name
        preferences.melodyChoice = AppPreferences.MELODY_DEVICE
        uiState = uiState.copy(
            melodyChoice = AppPreferences.MELODY_DEVICE,
            deviceMusicName = name
        )
    }
}