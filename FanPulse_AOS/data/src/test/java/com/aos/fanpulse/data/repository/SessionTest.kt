package com.aos.fanpulse.data.repository

import androidx.datastore.core.DataStoreFactory
import com.aos.fanpulse.data.local.UserDataSerializer
import com.aos.fanpulse.data.remote.AuthenticationInterceptor
import com.aos.fanpulse.data.remote.apiservice.AuthenticationApiService
import com.aos.fanpulse.di.NetworkModule
import com.aos.fanpulse.domain.model.AuthToken
import com.aos.fanpulse.domain.repository.LoginFailure
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SessionTest {
    @get:Rule val server = MockWebServer()
    @get:Rule val temp = TemporaryFolder()
    private val firebase = mockk<FirebaseAuth>(relaxed = true)
    private lateinit var repository: AuthRepositoryImpl
    private lateinit var service: AuthenticationApiService

    @Before
    fun setUp() {
        val store = DataStoreFactory.create(serializer = UserDataSerializer) { temp.root.resolve("user.pb") }
        val client = OkHttpClient.Builder()
            .cookieJar(NetworkModule.provideCookieJar())
            .addInterceptor(AuthenticationInterceptor { repository })
            .build()
        service = Retrofit.Builder().baseUrl(server.url("/api/v1/")).client(client)
            .addConverterFactory(GsonConverterFactory.create()).build()
            .create(AuthenticationApiService::class.java)
        repository = AuthRepositoryImpl(service, store, firebase)
        mockkStatic(GoogleAuthProvider::class)
        every { GoogleAuthProvider.getCredential("fixture", null) } returns mockk()
    }

    private fun enqueueLogin() {
        server.enqueue(
            MockResponse().setBody("{}")
                .addHeader("Set-Cookie", "fanpulse_access_token=access; HttpOnly; Path=/")
                .addHeader("Set-Cookie", "fanpulse_refresh_token=refresh; HttpOnly; Path=/")
        )
    }

    @After
    fun tearDown() = unmockkStatic(GoogleAuthProvider::class)

    private suspend fun sentCookie(): String? {
        server.enqueue(MockResponse().setBody("""{"authenticated":false}"""))
        service.getAuthStatus()
        return server.takeRequest().getHeader("Cookie")
    }

    @Test
    fun logoutRemovesCookieAndRejectsLateRefresh() = runBlocking {
        enqueueLogin()
        every { firebase.signInWithCredential(any()) } returns Tasks.forResult(mockk<AuthResult>())
        val session = repository.loginWithGoogle("fixture").getOrThrow()
        server.takeRequest()
        assertEquals("fanpulse_access_token=access", sentCookie())
        repository.logout().getOrThrow()
        assertFalse(repository.replaceTokensIfCurrent(session, AuthToken("late", "late-refresh")))
        assertEquals(AuthToken(null, null), repository.authTokens.first())
        assertNull(sentCookie())
    }

    @Test
    fun failedFirebaseSignInDoesNotSendServerCookies() = runBlocking {
        enqueueLogin()
        every { firebase.signInWithCredential(any()) } returns Tasks.forException(IllegalStateException())
        assertTrue(repository.loginWithGoogle("fixture").exceptionOrNull() is LoginFailure.FirebaseSignIn)
        server.takeRequest()
        assertNull(sentCookie())
    }

    @Test
    fun serverRejectionAndMissingCookieAreSeparateFromGoogleSignIn() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setBody("{}").addHeader("Set-Cookie", "fanpulse_access_token=access"))
        val rejected = repository.loginWithGoogle("fixture").exceptionOrNull() as LoginFailure.ServerRejected
        assertEquals(401, rejected.status)
        val request = server.takeRequest()
        assertEquals("/api/v1/auth/google", request.path)
        assertEquals("""{"idToken":"fixture"}""", request.body.readUtf8())
        assertTrue(repository.loginWithGoogle("fixture").exceptionOrNull() is LoginFailure.MissingSession)
        verify(exactly = 0) { firebase.signInWithCredential(any()) }
        assertEquals(AuthToken(null, null), repository.authTokens.first())
    }

    @Test
    fun invalidGoogleTokenIsDistinguishedFromOtherUnauthorizedResponses() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401).setBody(
            """{"errorCode":"INVALID_GOOGLE_TOKEN","detail":"private details"}"""
        ))
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"errorCode":"INVALID_TOKEN"}"""))
        server.enqueue(MockResponse().setResponseCode(401).setBody("<html>Unauthorized</html>"))
        assertTrue(repository.loginWithGoogle("fixture").exceptionOrNull() is LoginFailure.InvalidGoogleToken)
        repeat(2) {
            val failure = repository.loginWithGoogle("fixture").exceptionOrNull() as LoginFailure.ServerRejected
            assertEquals(401, failure.status)
        }
        verify(exactly = 0) { firebase.signInWithCredential(any()) }
        assertEquals(AuthToken(null, null), repository.authTokens.first())
    }

    @Test
    fun unreachableServerStopsBeforeFirebase() = runBlocking {
        server.shutdown()
        assertTrue(repository.loginWithGoogle("fixture").exceptionOrNull() is LoginFailure.ServerUnavailable)
        verify(exactly = 0) { firebase.signInWithCredential(any()) }
    }
}
