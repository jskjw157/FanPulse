package com.aos.fanpulse.presentation.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aos.fanpulse.presentation.R
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.FeedCardShape
import com.aos.fanpulse.presentation.common.ScreenPadding
import com.aos.fanpulse.presentation.my.EditNicknameScreen
import com.aos.fanpulse.presentation.my.MyContract
import com.aos.fanpulse.presentation.my.MyViewModel
import com.aos.fanpulse.presentation.support.RequestDraft
import com.aos.fanpulse.presentation.ui.theme.LocalEnglish
import com.aos.fanpulse.presentation.ui.theme.uiText
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

private enum class Panel { PROFILE, PRIVACY, LANGUAGE, INFO, LOGOUT, WITHDRAWAL }

@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onLoggedOut: () -> Unit,
    goSupportScreen: () -> Unit,
    openNotifications: () -> Unit,
    onProfileChanged: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val logout by viewModel.logoutState.collectAsState()
    val display by viewModel.display.collectAsState()
    val push by viewModel.isNotificationEnabled.collectAsState()
    val failed by viewModel.saveFailed.collectAsState()
    val busy = logout == SettingsViewModel.LogoutState.IN_PROGRESS
    BackHandler(enabled = busy) {}
    LaunchedEffect(logout) {
        if (logout == SettingsViewModel.LogoutState.COMPLETE) onLoggedOut()
    }

    fun allowed() = NotificationManagerCompat.from(context).areNotificationsEnabled()
    var granted by remember { mutableStateOf(allowed()) }
    var requested by rememberSaveable { mutableStateOf(false) }
    var enablingInSettings by rememberSaveable { mutableStateOf(false) }
    val systemSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        granted = allowed()
        if (enablingInSettings && granted) viewModel.toggleNotification(true)
        enablingInSettings = false
    }
    val unavailable = uiText("기기 설정을 열 수 없어요.", "Unable to open device settings.")
    fun openSystem(notifications: Boolean) {
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, ("package:" + context.packageName).toUri())
        val target = if (notifications && Build.VERSION.SDK_INT >= 26) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else details
        try {
            systemSettings.launch(target)
        } catch (_: ActivityNotFoundException) {
            enablingInSettings = false
            Toast.makeText(context, unavailable, Toast.LENGTH_SHORT).show()
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = allowed()
        if (it && granted) viewModel.toggleNotification(true)
    }
    SettingsContent(
        back = { if (!busy) onBackClick() }, busy = busy,
        logoutFailed = logout == SettingsViewModel.LogoutState.FAILED,
        saveFailed = failed, push = push, granted = granted, followSystem = display?.darkTheme == null,
        changePush = { enabled ->
            when {
                !enabled || allowed() -> viewModel.toggleNotification(enabled)
                Build.VERSION.SDK_INT >= 33 && !requested -> {
                    requested = true
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                else -> {
                    enablingInSettings = true
                    openSystem(true)
                }
            }
        },
        openSystem = ::openSystem, openNotifications = openNotifications,
        changeDark = viewModel::setDarkTheme, changeEnglish = viewModel::setEnglish,
        support = goSupportScreen, logout = viewModel::logout, onProfileChanged = onProfileChanged
    )
}

@Composable
internal fun SettingsContent(
    back: () -> Unit,
    busy: Boolean,
    logoutFailed: Boolean,
    saveFailed: Boolean,
    push: Boolean?,
    granted: Boolean,
    followSystem: Boolean,
    changePush: (Boolean) -> Unit,
    openSystem: (Boolean) -> Unit,
    openNotifications: () -> Unit,
    changeDark: (Boolean?) -> Unit,
    changeEnglish: (Boolean) -> Unit,
    support: () -> Unit,
    logout: () -> Unit,
    onProfileChanged: () -> Unit
) {
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    val close = { panel = null }
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val english = LocalEnglish.current
    val privacy = uiText("개인정보 보호", "Privacy")
    val language = uiText("언어", "Language")
    val info = uiText("앱 정보", "About FanPulse")
    val signOut = uiText("로그아웃", "Sign out")
    val withdrawal = uiText("회원 탈퇴", "Delete account")
    val context = LocalContext.current
    SettingsLayout(back) {
        if (busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(uiText("로그아웃 중…", "Signing out…"), Modifier.padding(ScreenPadding))
            return@SettingsLayout
        }
        if (saveFailed) Text(
            uiText("설정 저장 또는 알림 동기화에 실패했어요. 다시 시도해 주세요.", "Could not save settings or sync notifications. Try again."),
            Modifier.padding(ScreenPadding), color = MaterialTheme.colorScheme.error
        )
        Section(uiText("계정", "Account")) {
            Option(R.drawable.icon_setting_1, uiText("프로필 수정", "Edit profile")) { panel = Panel.PROFILE }
            Option(R.drawable.icon_setting_3, privacy) { panel = Panel.PRIVACY }
        }
        Section(uiText("알림", "Notifications")) {
            Option(R.drawable.icon_setting_4, uiText("푸시 알림", "Push notifications"),
                checked = push == true && granted, enabled = push != null) { changePush(push != true || !granted) }
            Option(R.drawable.icon_setting_5, uiText("알림 설정", "Notification settings"),
                detail = if (!granted) uiText("기기에서 차단됨", "Blocked on device") else null) { openSystem(true) }
            Option(R.drawable.icon_settings_history, uiText("알림 내역", "Notification history"), action = openNotifications)
        }
        Section(uiText("화면", "Display")) {
            Option(R.drawable.icon_setting_6, uiText("다크 모드", "Dark mode"), checked = dark) { changeDark(!dark) }
            Option(R.drawable.icon_settings_device, uiText("기기 테마 사용", "Use device theme"), checked = followSystem) {
                changeDark(if (followSystem) dark else null)
            }
            Option(R.drawable.icon_setting_7, language, detail = if (english) "English" else "한국어") { panel = Panel.LANGUAGE }
        }
        Section(uiText("지원", "Support")) {
            Option(R.drawable.icon_setting_9, uiText("고객센터", "Help center"), action = support)
            Option(R.drawable.icon_setting_10, info) { panel = Panel.INFO }
        }
        if (logoutFailed) Text(uiText("로그아웃하지 못했습니다. 다시 시도해 주세요.", "Sign out failed. Please try again."),
            Modifier.padding(ScreenPadding), color = MaterialTheme.colorScheme.error)
        OutlinedButton({ panel = Panel.LOGOUT }, Modifier.fillMaxWidth().padding(ScreenPadding)) { Text(signOut) }
        TextButton({ panel = Panel.WITHDRAWAL }, Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            Text(withdrawal, color = MaterialTheme.colorScheme.error)
        }
    }
    val cancel = uiText("취소", "Cancel")
    when (panel) {
        null -> Unit
        Panel.PROFILE -> EditProfileDialog(close, onProfileChanged)
        Panel.WITHDRAWAL -> RequestDraft(withdrawal = true, onDismiss = close)
        Panel.LANGUAGE -> AlertDialog(onDismissRequest = close, title = { Text(language) }, text = {
            Column {
                listOf("한국어", "English").forEachIndexed { index, name ->
                    Row(Modifier.fillMaxWidth().clickable { changeEnglish(index == 1); close() }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = (index == 1) == english, onClick = null)
                        Text(name, Modifier.padding(start = 16.dp))
                    }
                }
            }
        }, confirmButton = { TextButton(close) { Text(cancel) } })
        Panel.PRIVACY -> AlertDialog(onDismissRequest = close, title = { Text(privacy) }, text = {
            Text(uiText("저장한 게시물은 로그인한 계정에 연결됩니다. 즐겨찾기는 이 기기에서 계정별로 저장되고, 화면과 알림 설정은 이 기기의 모든 계정에 적용됩니다. 앱 권한은 Android 설정에서 변경할 수 있어요.",
                "Saved posts are linked to your account. Favorites are stored per account on this device. Display and notification preferences apply to all accounts here. Manage permissions in Android settings."))
        }, confirmButton = { TextButton({ openSystem(false) }) { Text(uiText("앱 권한 관리", "App permissions")) } },
            dismissButton = { TextButton(close) { Text(uiText("닫기", "Close")) } })
        Panel.INFO -> AlertDialog(onDismissRequest = close, title = { Text(info) }, text = {
            val version = remember(context) { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            Text("FanPulse " + version.orEmpty() + "\n" + context.packageName)
        }, confirmButton = { TextButton(close) { Text(uiText("확인", "OK")) } })
        Panel.LOGOUT -> AlertDialog(onDismissRequest = close, title = { Text(signOut) },
            text = { Text(uiText("이 기기에서 로그아웃할까요?", "Sign out on this device?")) },
            confirmButton = { TextButton({ close(); logout() }) { Text(signOut) } },
            dismissButton = { TextButton(close) { Text(cancel) } })
    }
}

@Composable
private fun EditProfileDialog(close: () -> Unit, changed: () -> Unit, model: MyViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val state by model.collectAsState()
    LaunchedEffect(model) { model.initMyData(includePosts = false) }
    model.collectSideEffect {
        when (it) {
            is MyContract.SideEffect.ShowToast -> Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show()
            MyContract.SideEffect.NavigateBack -> { changed(); close() }
            MyContract.SideEffect.BookmarkChanged, MyContract.SideEffect.NavigateSetting -> Unit
        }
    }
    Dialog(onDismissRequest = { if (!state.isLoading || state.userNickname == null) close() }) {
        Surface(shape = FeedCardShape) {
            when {
                state.userNickname != null -> EditNicknameScreen(model)
                state.isLoading -> Box(Modifier.padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                else -> TextButton({ model.initMyData(includePosts = false) }) { Text(uiText("프로필 다시 불러오기", "Reload profile")) }
            }
        }
    }
}

@Composable
internal fun SettingsLayout(onBackClick: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        CommonTopAppBar(
            isActiveLeftBack = true, onLeftBack = onBackClick,
            isActiveCenterTextTitle = true, centerTextTitle = uiText("설정", "Settings")
        )
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) { content() }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = ScreenPadding).padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Surface(shape = FeedCardShape, color = MaterialTheme.colorScheme.surfaceContainer) {
            Column { content() }
        }
    }
}

@Composable
private fun Option(icon: Int, label: String, detail: String? = null, checked: Boolean? = null,
                   enabled: Boolean = true, action: () -> Unit) {
    val click = if (checked == null) Modifier.clickable(enabled, onClick = action)
        else Modifier.toggleable(checked, enabled, Role.Switch) { action() }
    Row(Modifier.fillMaxWidth().then(click).heightIn(min = 58.dp).padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // The circle and its glyph have separate colors in each vector.
        Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(36.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (checked != null) Switch(checked, onCheckedChange = null, enabled = enabled)
        else Icon(painterResource(R.drawable.icon_right_arrow), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
