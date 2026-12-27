package com.aos.fanpulse.presentation.login

object LoginContract {
    data class SignInState(
        val loginStatus: LoginState = LoginState.Idle,
    )

    sealed interface SideEffect {
        object NavigateHome : SideEffect
    }
}
