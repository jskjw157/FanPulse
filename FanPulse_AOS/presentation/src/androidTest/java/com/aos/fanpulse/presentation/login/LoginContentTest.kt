package com.aos.fanpulse.presentation.login

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.aos.fanpulse.presentation.ui.theme.FanPulseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LoginContentTest {
    @get:Rule val compose = createComposeRule()

    @Test fun loginDisablesWhileBusyAndAllowsRetry() {
        val busy = mutableStateOf(false)
        val error = mutableStateOf<String?>(null)
        var requests = 0
        compose.setContent {
            FanPulseTheme(darkTheme = false) {
                LoginContent(busy.value, error.value) {
                    requests++
                    busy.value = true
                }
            }
        }
        compose.onNodeWithContentDescription("FanPulse").assertIsDisplayed()
        compose.onNodeWithText("Google로 로그인").assertIsDisplayed().performClick()
        compose.onNodeWithText("로그인 중…").assertIsNotEnabled()
        compose.runOnIdle {
            error.value = "다시 로그인해 주세요."
            busy.value = false
        }
        compose.onNodeWithText("다시 로그인해 주세요.").assertIsDisplayed()
        compose.onNodeWithText("Google로 로그인").assertIsEnabled().performClick()
        compose.onNodeWithText("다시 로그인해 주세요.").assertDoesNotExist()
        compose.runOnIdle { assertEquals(2, requests) }
    }

    @Test fun darkModeWithLargeTextKeepsLongErrorAndButtonReachable() {
        val message = "Please check your connection and sign in again. ".repeat(4)
        val failure = mutableStateOf<String?>(null)
        compose.setContent {
            FanPulseTheme(darkTheme = true, english = true) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 1.6f)) {
                    Box(Modifier.size(320.dp, 440.dp)) {
                        LoginContent(busy = false, error = failure.value) { failure.value = message }
                    }
                }
            }
        }
        val button = compose.onNodeWithText("Sign in with Google")
        button.performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText(message).assertIsDisplayed()
        button.performScrollTo().assertIsDisplayed().assertIsEnabled()
    }
}
