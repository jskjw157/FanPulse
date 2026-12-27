package com.aos.fanpulse.presentation.support

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aos.fanpulse.presentation.common.*
import com.aos.fanpulse.presentation.ui.theme.uiText

@Composable
fun SupportScreen(onBackClick: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var draft by rememberSaveable { mutableStateOf(false) }
    val questions = listOf(
        uiText("저장한 게시물은 어디에 있나요?", "Where are saved posts?") to
            uiText("커뮤니티에서 북마크를 누른 뒤 홈 메뉴의 저장됨을 열어 보세요. 같은 계정으로 로그인해야 하며 삭제된 게시물은 표시되지 않아요.",
                "Tap the bookmark on a community post, then open Saved in the Home menu. Use the same account. Deleted posts are hidden."),
        uiText("아티스트 즐겨찾기는 어떻게 관리하나요?", "How do I manage favorite artists?") to
            uiText("아티스트 목록이나 상세 화면의 하트를 누르세요. 홈 메뉴의 즐겨찾기에서 찾을 수 있어요. 이 기기에만 계정별로 저장되며 앱 데이터를 지우면 사라져요.",
                "Tap a heart in the artist list or profile. Open Favorites in the Home menu. Favorites are stored per account on this device and are lost if you clear app data."),
        uiText("알림이 오지 않아요.", "Why am I missing notifications?") to
            uiText("설정에서 푸시 알림을 켜고 알림 설정에서 Android 알림 권한과 알림 카테고리를 확인하세요.",
                "Turn on push notifications, then check Android permissions and notification categories under Notification settings."),
        uiText("닉네임을 바꾸고 싶어요.", "How can I change my nickname?") to
            uiText("설정에서 프로필 수정을 열어 새 닉네임을 입력하세요. 계정 확인이 실패하면 연결 상태와 로그인 계정을 확인하세요.",
                "Choose Edit profile in Settings. If verification fails, check your connection and signed-in account.")
    ).filter { (q, a) -> q.contains(query.trim(), true) || a.contains(query.trim(), true) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        CommonTopAppBar(isActiveLeftBack = true, onLeftBack = onBackClick,
            isActiveCenterTextTitle = true, centerTextTitle = uiText("고객센터", "Help center"))
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(uiText("도움말 검색", "Search help")) })
            Text(uiText("자주 묻는 질문", "Frequently asked questions"), style = MaterialTheme.typography.titleMedium)
            if (questions.isEmpty()) Text(uiText("검색 결과가 없어요.", "No results."))
            questions.forEach { (question, answer) ->
                Surface(shape = FeedCardShape, color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth().clickable {
                        expanded = if (expanded == question) null else question
                    }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row {
                            Text(question, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            Text(if (expanded == question) "−" else "+", color = MaterialTheme.colorScheme.primary)
                        }
                        if (expanded == question) Text(answer, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Button({ draft = true }, Modifier.fillMaxWidth()) { Text(uiText("문의 초안 작성", "Draft an inquiry")) }
        }
    }
    if (draft) RequestDraft(false) { draft = false }
}

@Composable
internal fun RequestDraft(withdrawal: Boolean, onDismiss: () -> Unit) {
    val initial = if (withdrawal) uiText("FanPulse 계정과 관련 데이터의 삭제를 요청합니다. 본인 확인 절차를 안내해 주세요.",
        "Please delete my FanPulse account and associated data. How can I verify my identity?") else ""
    var body by rememberSaveable(withdrawal) { mutableStateOf(initial) }
    val context = LocalContext.current
    val unavailable = uiText("공유 앱을 열 수 없어요.", "Unable to open a sharing app.")
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(if (withdrawal) uiText("회원 탈퇴 요청 초안", "Account deletion request") else uiText("문의 초안", "Inquiry draft")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (withdrawal) uiText("앱에서 계정을 직접 삭제할 수 없습니다. 공식 문의처를 확인한 뒤 직접 전달해 주세요. 공유만으로는 탈퇴가 완료되지 않습니다.",
                    "This app cannot delete your account directly. Verify the official contact before sending. Sharing this draft does not delete your account.")
                    else uiText("자동으로 접수되지 않습니다. 공식 문의처를 확인한 뒤 직접 전달해 주세요. 비밀번호나 인증 코드는 포함하지 마세요.",
                        "This draft is not submitted automatically. Verify the official contact before sending. Never include passwords or codes."))
                OutlinedTextField(body, { body = it }, label = { Text(uiText("내용", "Message")) }, minLines = 3, maxLines = 6)
            }
        },
        confirmButton = { TextButton({ context.shareText(body.trim(), unavailable) }, enabled = body.isNotBlank()) {
            Text(uiText("초안 공유", "Share draft"))
        } },
        dismissButton = { TextButton(onDismiss) { Text(uiText("닫기", "Close")) } }
    )
}
