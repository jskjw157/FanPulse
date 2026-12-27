package com.aos.fanpulse.data.remote

import com.aos.fanpulse.domain.repository.AuthenticationRepository
import dagger.Lazy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthenticationInterceptor @Inject constructor(
    private val repository: Lazy<AuthenticationRepository>
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        if (path.endsWith("/auth/google") || path.endsWith("/auth/refresh")) {
            return chain.proceed(request)
        }

        // Read the committed session on the OkHttp worker, including the first call after login.
        val token = runBlocking { repository.get().authTokens.first().accessToken }
        if (token.isNullOrBlank()) return chain.proceed(request)
        return chain.proceed(
            request.newBuilder().header("Cookie", "fanpulse_access_token=$token").build()
        )
    }
}
