package com.aos.fanpulse.data.remote

import com.aos.fanpulse.data.BuildConfig
import com.aos.fanpulse.data.remote.apiservice.AuthenticationApiService
import com.aos.fanpulse.data.remote.dto.GoogleLoginRequest
import com.aos.fanpulse.di.NetworkModule
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okhttp3.CookieJar
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class LocalLoginGuardTest {
    @get:Rule val server = MockWebServer()

    private val api by lazy {
        val client = NetworkModule.provideOkHttpClient(
            CookieJar.NO_COOKIES, mockk(), AuthenticationInterceptor { error("Unexpected session lookup") }
        )
        Retrofit.Builder().baseUrl(server.url("/api/v1/")).client(client)
            .addConverterFactory(GsonConverterFactory.create()).build()
            .create(AuthenticationApiService::class.java)
    }

    @Test
    fun onlyDebugEmulatorUsesEmulatorAddress() {
        assertEquals(BuildConfig.BASE_URL, NetworkModule.apiBaseUrl("exynos"))
        assertEquals(BuildConfig.BASE_URL, NetworkModule.apiBaseUrl(null))
        val expected = if (BuildConfig.BUILD_TYPE == "debug") "http://10.0.2.2:8080/api/v1/" else BuildConfig.BASE_URL
        assertEquals(expected, NetworkModule.apiBaseUrl("ranchu"))
        assertEquals(expected, NetworkModule.apiBaseUrl("goldfish"))
    }

    @Test
    fun onlyDebugChecksAnonymousSessionBeforeLogin() = runBlocking {
        val local = BuildConfig.BUILD_TYPE == "debug"
        if (local) server.enqueue(MockResponse().setBody("""{"authenticated":false,"user":null}"""))
        server.enqueue(MockResponse().setBody("{}"))
        assertTrue(api.loginWithGoogle(GoogleLoginRequest("fixture")).isSuccessful)
        assertEquals(if (local) 2 else 1, server.requestCount)
        if (local) {
            val probe = server.takeRequest()
            assertEquals("GET", probe.method)
            assertEquals("/api/v1/auth/me", probe.path)
            assertEquals(0L, probe.bodySize)
            assertNull(probe.getHeader("Cookie"))
            assertNull(probe.getHeader("Authorization"))
        }
        val login = server.takeRequest()
        assertEquals("POST", login.method)
        assertEquals("/api/v1/auth/google", login.path)
        assertEquals("""{"idToken":"fixture"}""", login.body.readUtf8())
    }
}
