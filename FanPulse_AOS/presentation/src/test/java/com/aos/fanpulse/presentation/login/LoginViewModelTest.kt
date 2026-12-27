package com.aos.fanpulse.presentation.login

import com.aos.fanpulse.domain.repository.LoginFailure
import com.aos.fanpulse.domain.usecase.LoginWithGoogleUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.orbitmvi.orbit.test.test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val login = mockk<LoginWithGoogleUseCase>()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun failedCredentialDoesNotCallServerOrExposeExceptionDetails() = runTest(dispatcher) {
        LoginViewModel(login).test(this) {
            containerHost.googleLogin(Result.failure(IllegalArgumentException("private-detail"))).join()
            val error = containerHost.container.stateFlow.value.loginStatus as LoginState.Error
            assertTrue(error.message.contains("Google"))
            assertFalse(error.message.contains("private-detail"))
            coVerify(exactly = 0) { login(any()) }
            cancelAndIgnoreRemainingItems()
        }
    }

    @Test
    fun connectionFailureAllowsRetryAndOnlySuccessNavigates() = runTest(dispatcher) {
        coEvery { login("first") } returns Result.failure(LoginFailure.ServerUnavailable(IOException()))
        coEvery { login("second") } returns Result.success(Unit)
        LoginViewModel(login).test(this) {
            containerHost.googleLogin(Result.success("first")).join()
            assertEquals(LoginState.Loading, awaitState().loginStatus)
            val error = awaitState().loginStatus as LoginState.Error
            assertTrue(error.message.contains("서버"))
            containerHost.googleLogin(Result.success("second")).join()
            assertEquals(LoginState.Loading, awaitState().loginStatus)
            assertEquals(LoginState.Success, awaitState().loginStatus)
            assertEquals(LoginContract.SideEffect.NavigateHome, awaitSideEffect())
            containerHost.googleLogin(Result.success("second")).join()
            coVerify(exactly = 1) { login("second") }
        }
    }
}
