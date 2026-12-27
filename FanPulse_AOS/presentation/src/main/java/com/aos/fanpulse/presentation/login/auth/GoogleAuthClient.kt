package com.aos.fanpulse.presentation.login.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import java.util.UUID

private class MissingGoogleClientId : IllegalStateException()

internal class GoogleAuthClient(private val clientId: String) {
    internal fun signInRequest(): GetCredentialRequest {
        if (clientId.isBlank()) throw MissingGoogleClientId()
        val option = GetSignInWithGoogleOption.Builder(clientId)
            .setNonce(UUID.randomUUID().toString())
            .build()
        return GetCredentialRequest.Builder().addCredentialOption(option).build()
    }

    suspend fun executeGoogleLogin(context: Context): Result<String> {
        return try {
            val credential = CredentialManager.create(context)
                .getCredential(context, signInRequest()).credential
            check(credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
            val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
            check(token.isNotBlank())
            Result.success(token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

internal fun googleSignInMessage(error: Throwable): String = when {
    error is MissingGoogleClientId -> "Google 로그인 설정이 누락되었습니다."
    error is GetCredentialCancellationException -> "Google 로그인이 완료되지 않았습니다. 다시 시도해 주세요."
    error is NoCredentialException -> "기기의 Google 계정과 로그인 상태를 확인해 주세요."
    error is GetCredentialProviderConfigurationException -> "Google Play 서비스 설치 및 업데이트 상태를 확인해 주세요."
    else -> "Google 인증에 실패했습니다. 기기의 Google 계정과 네트워크를 확인해 주세요."
}
