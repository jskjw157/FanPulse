package com.aos.fanpulse.data.remote

import com.aos.fanpulse.data.remote.apiservice.AuthenticationApiService
import com.aos.fanpulse.domain.model.AuthToken
import com.aos.fanpulse.domain.repository.AuthenticationRepository
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class TokenAuthenticatorTest {
    @get:Rule
    val server = MockWebServer()

    @Test
    fun queuedRequestCanRefreshWithSingleAsyncSlot() {
        val repository = FakeRepository()
        val client = client(repository)
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(
            MockResponse().setHeader("Content-Type", "application/json")
                .setBody("""{"accessToken":"new-access","refreshToken":"new-refresh"}""")
        )
        server.enqueue(MockResponse().setResponseCode(200))
        val result = CountDownLatch(1)
        var responseCode: Int? = null

        client.newCall(protectedRequest()).enqueue(object : Callback {
            override fun onResponse(call: Call, response: Response) {
                response.use { responseCode = it.code }
                result.countDown()
            }

            override fun onFailure(call: Call, e: java.io.IOException) {
                result.countDown()
            }
        })

        assertTrue("The request did not finish after refreshing", result.await(5, TimeUnit.SECONDS))
        assertEquals(200, responseCode)
        assertEquals(AuthToken("new-access", "new-refresh"), repository.authTokens.value)
    }

    @Test
    fun rejectedRefreshReturnsOriginalUnauthorizedResponse() {
        val repository = FakeRepository()
        val client = client(repository)
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setResponseCode(401))

        client.newCall(protectedRequest()).execute().use { response ->
            assertEquals(401, response.code)
        }

        assertEquals(2, server.requestCount)
        assertEquals(AuthToken(null, null), repository.authTokens.value)
    }

    private fun client(repository: AuthenticationRepository): OkHttpClient {
        lateinit var service: AuthenticationApiService
        val client = OkHttpClient.Builder()
            .dispatcher(Dispatcher().apply { maxRequestsPerHost = 1 })
            .callTimeout(5, TimeUnit.SECONDS)
            .authenticator(TokenAuthenticator({ repository }, { service }))
            .build()

        service = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AuthenticationApiService::class.java)

        return client
    }

    private fun protectedRequest() = Request.Builder()
        .url(server.url("/example"))
        .header("Cookie", "fanpulse_access_token=old-access")
        .build()

    private class FakeRepository : AuthenticationRepository {
        override val authTokens = MutableStateFlow(AuthToken("old-access", "old-refresh"))

        override suspend fun replaceTokensIfCurrent(expected: AuthToken, replacement: AuthToken) =
            authTokens.compareAndSet(expected, replacement)

        override suspend fun loginWithGoogle(googleIdToken: String) = error("Unexpected login")
        override fun getCurrentUserId(): String? = null
        override fun getCurrentUserEmail(): String? = null
        override fun getCurrentUserPhotoUrl(): String? = null
        override suspend fun logout() = error("Unexpected logout")
    }
}
