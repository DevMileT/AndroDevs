package com.androdevs.luckysevens.ui.util

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 11/12/2026 at 12:5
 *Year: 2026
 */

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.androdevs.luckysevens.R
import com.androdevs.luckysevens.domain.RemoteError
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/** Lo que devuelve la ventana de cuentas de Google. */
sealed interface GoogleSignInResult {
    /** El jugador eligió una cuenta: este es el token que hay que cambiar por una sesión de Firebase. */
    data class Token(val idToken: String) : GoogleSignInResult

    /** El jugador cerró la ventana sin elegir. No es un error. */
    data object Cancelled : GoogleSignInResult

    /** No se pudo obtener la cuenta (sin cuenta de Google, sin Google Play Services...). */
    data class Failed(val error: RemoteError) : GoogleSignInResult
}

/**
 * Abre la ventana de cuentas de Google con Credential Manager. Necesita una Activity,
 * por eso vive en la capa de interfaz y no en el ViewModel. Se usa el botón explícito
 * (GetSignInWithGoogleOption): el jugador inicia sesión pulsando una opción, no al abrir la app.
 */
object GoogleSignInHelper {

    /** `context` debe ser el de la Activity. Se llama desde una corrutina. */
    suspend fun requestToken(context: Context): GoogleSignInResult {
        // default_web_client_id lo genera el plugin de Google Services a partir de google-services.json.
        val option = GetSignInWithGoogleOption.Builder(
            serverClientId = context.getString(R.string.default_web_client_id)
        ).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return try {
            val result = CredentialManager.create(context).getCredential(
                context = context,
                request = request
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                GoogleSignInResult.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                GoogleSignInResult.Failed(RemoteError.OTHER)
            }
        } catch (e: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (e: GoogleIdTokenParsingException) {
            GoogleSignInResult.Failed(RemoteError.OTHER)
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Failed(RemoteError.OTHER)
        }
    }
}