package com.aos.fanpulse.presentation.login

import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.repository.LoginFailure
import com.aos.fanpulse.domain.usecase.LoginWithGoogleUseCase
import com.aos.fanpulse.presentation.BuildConfig
import com.aos.fanpulse.presentation.login.auth.googleSignInMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val googleLoginUseCase: LoginWithGoogleUseCase,
) : ContainerHost<LoginContract.SignInState, LoginContract.SideEffect>, ViewModel() {
    override val container: Container<LoginContract.SignInState, LoginContract.SideEffect> =
        container(initialState = LoginContract.SignInState())

    fun googleLogin(credential: Result<String>) = intent {
        if (state.loginStatus == LoginState.Loading || state.loginStatus == LoginState.Success) return@intent
        val token = credential.getOrElse { error ->
            reduce { state.copy(loginStatus = LoginState.Error(googleSignInMessage(error))) }
            return@intent
        }
        reduce { state.copy(loginStatus = LoginState.Loading) }
        googleLoginUseCase(token)
            .onSuccess {
                reduce { state.copy(loginStatus = LoginState.Success) }
                postSideEffect(LoginContract.SideEffect.NavigateHome)
            }
            .onFailure { error ->
                reduce { state.copy(loginStatus = LoginState.Error(loginFailureMessage(error))) }
            }
    }
}

internal fun loginFailureMessage(error: Throwable): String = when (error) {
    is LoginFailure.ServerUnavailable -> when (BuildConfig.BUILD_TYPE) {
        "debug" -> "로컬 서버에 연결할 수 없어요. 실기기라면 USB 또는 무선 디버깅을 연결한 뒤 잠시 후 다시 로그인해 주세요. 계속 실패하면 맥에서 Docker와 로컬 API 상태를 확인해 주세요."
        "staging" -> "FanPulse 테스트 서버에 연결할 수 없습니다. 네트워크를 확인해 주세요."
        else -> "FanPulse 서버에 연결할 수 없습니다. 네트워크를 확인해 주세요."
    }
    is LoginFailure.InvalidGoogleToken -> "FanPulse 서버에서 Google ID 토큰을 확인하지 못했습니다. (HTTP 401 · INVALID_GOOGLE_TOKEN)"
    is LoginFailure.ServerRejected -> "FanPulse 로그인 요청이 실패했습니다. (HTTP ${error.status})"
    is LoginFailure.MissingSession -> "FanPulse 서버에서 로그인 세션을 받지 못했습니다."
    is LoginFailure.FirebaseSignIn -> "Firebase 인증에 실패했습니다. 잠시 후 다시 시도해 주세요."
    else -> "FanPulse 로그인을 완료하지 못했습니다. 다시 시도해 주세요."
}
