package com.aos.fanpulse.data.remote

import com.aos.fanpulse.di.NetworkModule
import io.mockk.mockk
import okhttp3.CookieJar
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class LocalPortTest {
    @get:Rule val server = MockWebServer()

    @Test
    fun wrongLocalServiceDoesNotReceiveToken() {
        val client = NetworkModule.provideOkHttpClient(
            CookieJar.NO_COOKIES, mockk(), AuthenticationInterceptor { error("Unexpected session lookup") }
        )
        val request = Request.Builder().url(server.url("/api/v1/auth/google"))
            .post("fixture".toRequestBody()).build()
        val replies = listOf(
            MockResponse().setResponseCode(404),
            MockResponse().setResponseCode(302).setHeader("Location", "/"),
            MockResponse().setBody("<html>other service</html>"),
            MockResponse().setBody("""{"status":"UP"}"""),
            MockResponse().setBody("""{"authenticated":"false"}""")
        )
        replies.forEach { server.enqueue(it) }
        server.enqueue(MockResponse().setResponseCode(500))
        repeat(replies.size) {
            assertThrows(IOException::class.java) { client.newCall(request).execute().close() }
            val probe = server.takeRequest()
            assertEquals("GET", probe.method)
            assertEquals("/api/v1/auth/me", probe.path)
            assertEquals(0L, probe.bodySize)
        }
        assertEquals(replies.size, server.requestCount)
    }
}
