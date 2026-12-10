package com.androdevs.luckysevens.domain

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 10/12/2026 at 23:5
 *Year: 2026
 */

/** Los cuatro tipos de fallo de las funciones online (D-38). Sin reintentos automáticos. */
enum class RemoteError {
    /** Sin red o tiempo agotado. */
    NO_CONNECTION,

    /** No hay usuario o no se consigue su token. */
    NO_SESSION,

    /** Las reglas de seguridad rechazaron la operación. */
    REJECTED,

    /** Cualquier otro fallo (servidor, respuesta que no se puede leer...). */
    OTHER
}

/**
 * Excepción que lleva dentro el tipo de fallo. En RxJava los errores viajan como excepciones:
 * el repositorio real traduce lo que lance Firebase a esta clase y el ViewModel solo mira
 * `error`, sin conocer Firebase.
 */
class RemoteException(
    val error: RemoteError,
    cause: Throwable? = null
) : Exception(error.name, cause)