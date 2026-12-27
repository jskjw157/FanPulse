package com.aos.fanpulse.data.repository

import androidx.datastore.core.DataStore
import com.aos.fanpulse.data.remote.apiservice.AuthenticationApiService
import com.aos.fanpulse.data.remote.dto.GoogleLoginRequest
import com.aos.fanpulse.datastore.UserData
import com.aos.fanpulse.domain.model.AuthToken
import com.aos.fanpulse.domain.repository.AuthenticationRepository
import com.aos.fanpulse.domain.repository.LoginFailure
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import okhttp3.ResponseBody
import java.io.IOException
import javax.inject.Inject

/**
 * 데이터의 입구와 출구 역할
 * 데이터를 어떻게 가져오고 보낼 것인가?
 * */
class AuthRepositoryImpl @Inject constructor(
    private val authApiService: AuthenticationApiService,
    private val userDataStore: DataStore<UserData>,
    private val firebaseAuth: FirebaseAuth,
) : AuthenticationRepository {

    private fun UserData.tokens() = AuthToken(
        accessToken.ifEmpty { null },
        refreshToken.ifEmpty { null }
    )

    override val authTokens: Flow<AuthToken> = userDataStore.data.map { it.tokens() }

    private fun UserData.withTokens(tokens: AuthToken): UserData = toBuilder()
        .setAccessToken(tokens.accessToken.orEmpty())
        .setRefreshToken(tokens.refreshToken.orEmpty())
        .build()

    override suspend fun replaceTokensIfCurrent(expected: AuthToken, replacement: AuthToken): Boolean {
        var replaced = false
        userDataStore.updateData { current ->
            replaced = current.tokens() == expected
            if (replaced) current.withTokens(replacement) else current
        }
        return replaced
    }

    override suspend fun loginWithGoogle(googleIdToken: String): Result<AuthToken> {
        return try {
            val response = try {
                authApiService.loginWithGoogle(GoogleLoginRequest(googleIdToken))
            } catch (e: IOException) {
                throw LoginFailure.ServerUnavailable(e)
            }
            if (!response.isSuccessful) {
                if (response.code() == 401 && response.errorBody()?.isInvalidGoogleToken() == true) {
                    throw LoginFailure.InvalidGoogleToken()
                }
                throw LoginFailure.ServerRejected(response.code())
            }
            val cookies = response.headers().values("Set-Cookie")
            val tokens = AuthToken(
                extractToken(cookies, "fanpulse_access_token"),
                extractToken(cookies, "fanpulse_refresh_token")
            )
            if (tokens.accessToken.isNullOrBlank() || tokens.refreshToken.isNullOrBlank()) {
                throw LoginFailure.MissingSession()
            }

            try {
                val credential = GoogleAuthProvider.getCredential(googleIdToken, null)
                firebaseAuth.signInWithCredential(credential).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw LoginFailure.FirebaseSignIn(e)
            }
            userDataStore.updateData { it.withTokens(tokens) }
            Result.success(tokens)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logout()
            Result.failure(e)
        }
    }

    // Only use the documented error code. Never display or log the raw authentication response.
    private fun ResponseBody.isInvalidGoogleToken(): Boolean = use { body ->
        try {
            val problem = JsonParser.parseReader(body.charStream())
            val code = problem.takeIf { it.isJsonObject }?.asJsonObject?.get("errorCode")
            code?.isJsonPrimitive == true && code.asString == "INVALID_GOOGLE_TOKEN"
        } catch (_: JsonParseException) {
            false
        } catch (_: IOException) {
            false
        }
    }

    private fun extractToken(cookies: List<String>, key: String): String? {
        return cookies.find { it.startsWith("$key=") }
            ?.substringAfter("$key=")
            ?.substringBefore(";")
            ?.trim()
    }

    override fun getCurrentUserId(): String? {
        val currentUser = firebaseAuth.currentUser
        return currentUser?.uid
    }

    override fun getCurrentUserEmail(): String? {
        return firebaseAuth.currentUser?.email
    }

    override fun getCurrentUserPhotoUrl(): String? {
        return firebaseAuth.currentUser?.photoUrl?.toString()
    }

    override suspend fun logout(): Result<Unit> {
        return try {
            try {
                userDataStore.updateData { it.withTokens(AuthToken(null, null)) }
            } finally {
                firebaseAuth.signOut()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
