package com.aos.fanpulse.domain.repository

sealed class LoginFailure(cause: Throwable? = null) : Exception(cause) {
    class ServerUnavailable(cause: Throwable) : LoginFailure(cause)
    class ServerRejected(val status: Int) : LoginFailure()
    class InvalidGoogleToken : LoginFailure()
    class MissingSession : LoginFailure()
    class FirebaseSignIn(cause: Throwable) : LoginFailure(cause)
}
