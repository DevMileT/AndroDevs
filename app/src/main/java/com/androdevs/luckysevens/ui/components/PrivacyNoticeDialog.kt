package com.androdevs.luckysevens.ui.components

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 12/12/2026 at 00:2
 *Year: 2026
 */

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.androdevs.luckysevens.R

/**
 * Aviso de privacidad de las funciones online. Se muestra una sola vez, antes del primer
 * inicio de sesión. Quien lo use decide cuándo (comprueba y guarda si ya se vio) y qué
 * hacer al continuar. Tocar fuera o pulsar Atrás equivale a cancelar.
 */
@Composable
fun PrivacyNoticeDialog(
    onContinue: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.privacy_notice_title)) },
        text = { Text(stringResource(R.string.privacy_notice_text)) },
        confirmButton = {
            TextButton(onClick = onContinue) {
                Text(stringResource(R.string.privacy_notice_continue))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.privacy_notice_cancel))
            }
        }
    )
}