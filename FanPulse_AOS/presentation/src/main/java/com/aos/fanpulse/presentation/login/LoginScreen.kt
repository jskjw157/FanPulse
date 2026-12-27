package com.aos.fanpulse.presentation.login

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aos.fanpulse.presentation.R
import com.aos.fanpulse.presentation.common.BrandIcon
import com.aos.fanpulse.presentation.common.FeedCardShape
import com.aos.fanpulse.presentation.login.auth.GoogleAuthClient
import com.aos.fanpulse.presentation.ui.theme.FanPulseTheme
import com.aos.fanpulse.presentation.ui.theme.uiText
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun LoginScreen(
    googleWebClientId: String,
    viewModel: LoginViewModel = hiltViewModel(),
    onGoHome: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val googleAuthClient = remember(googleWebClientId) { GoogleAuthClient(googleWebClientId) }
    val state by viewModel.collectAsState()
    var requestingAccount by remember { mutableStateOf(false) }
    val busy = requestingAccount || state.loginStatus == LoginState.Loading ||
        state.loginStatus == LoginState.Success
    viewModel.collectSideEffect { effect ->
        when (effect) {
            LoginContract.SideEffect.NavigateHome -> onGoHome()
        }
    }

    LoginContent(busy, (state.loginStatus as? LoginState.Error)?.message) {
        if (requestingAccount) return@LoginContent
        requestingAccount = true
        scope.launch {
            try {
                viewModel.googleLogin(googleAuthClient.executeGoogleLogin(context)).join()
            } finally {
                requestingAccount = false
            }
        }
    }
}

@Composable
internal fun LoginContent(busy: Boolean, error: String?, onSignIn: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    val showError = !busy && !error.isNullOrBlank()
    LaunchedEffect(showError, error) {
        if (showError) scroll.animateScrollTo(scroll.maxValue)
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(colors.surface).safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 540.dp
        Column(
            modifier = Modifier
                .widthIn(max = 448.dp)
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp, bottom = if (compact) 20.dp else 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            BrandIcon(
                R.drawable.fanpulse_mark,
                contentDescription = null,
                modifier = Modifier.size(if (compact) 64.dp else 92.dp)
            )
            Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
            Icon(
                painterResource(R.drawable.home_title),
                contentDescription = "FanPulse",
                tint = colors.onSurface,
                modifier = Modifier.width(if (compact) 140.dp else 176.dp).aspectRatio(81f / 21f)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                uiText("좋아하는 마음이 모이는 곳", "Where K-pop fans come together"),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.weight(1.15f))
            Spacer(Modifier.height(32.dp))
            GoogleLoginButton(busy, onSignIn)
            if (showError) {
                Text(
                    text = error.orEmpty(),
                    modifier = Modifier.padding(top = 16.dp)
                        .fillMaxWidth()
                        .background(colors.errorContainer, FeedCardShape)
                        .padding(14.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = colors.onErrorContainer
                )
            }
        }
    }
}

@Composable
private fun GoogleLoginButton(busy: Boolean, onSignIn: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        enabled = !busy,
        onClick = onSignIn,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = FeedCardShape,
        border = BorderStroke(1.dp, colors.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surfaceContainer,
            contentColor = colors.onSurface,
            disabledContainerColor = colors.surfaceContainer,
            disabledContentColor = colors.onSurfaceVariant
        )
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.primary)
        } else {
            Icon(
                painterResource(R.drawable.icon_google), contentDescription = null,
                modifier = Modifier.size(20.dp), tint = Color.Unspecified
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            if (busy) uiText("로그인 중…", "Signing in…") else uiText("Google로 로그인", "Sign in with Google"),
            fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true, locale = "ko")
@Composable
private fun LoginPreview() {
    FanPulseTheme { LoginContent(busy = false, error = null) {} }
}
