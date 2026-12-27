package com.aos.fanpulse.presentation.my


import com.aos.fanpulse.presentation.ui.theme.uiText
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aos.fanpulse.presentation.common.CardSpacing
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.FeedCardShape
import com.aos.fanpulse.presentation.common.ProfileAvatar
import com.aos.fanpulse.presentation.common.ScreenPadding
import com.aos.fanpulse.presentation.community.CommunityItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun MyScreen (
    viewModel: MyViewModel = hiltViewModel(),
    goSettingScreen: () -> Unit = {},
    onProfileChanged: () -> Unit = {},
    goPostDetailScreen: (String) -> Unit,
){
    val state by viewModel.collectAsState()
    val context = LocalContext.current
    var showDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) { viewModel.initMyData() }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is MyContract.SideEffect.ShowToast -> {
                Toast.makeText(context, sideEffect.message, Toast.LENGTH_SHORT).show()
            }
            is MyContract.SideEffect.NavigateSetting -> {
                goSettingScreen()
            }
            MyContract.SideEffect.BookmarkChanged -> onProfileChanged()
            is MyContract.SideEffect.NavigateBack -> {
                showDialog = false
                onProfileChanged()
            }
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        CommonTopAppBar(
            isActiveLeftTextTitle = true,
            leftTextTitle = uiText("마이페이지", "My profile"),
            isActiveRightSetting = true,
            onRightSetting = { viewModel.goSettingScreen() }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(CardSpacing)
        ) {
            item {
                ProfileCard(state) {
                    if (state.userNickname == null) viewModel.initMyData() else showDialog = true
                }
            }
            item {
                Text(
                    uiText("내가 작성한 게시글", "My posts"), modifier = Modifier.padding(top = 8.dp),
                    fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (state.posts.isEmpty() && state.isLoading) {
                item { CircularProgressIndicator(Modifier.size(24.dp)) }
            } else if (state.posts.isEmpty()) {
                item {
                    Text(
                        if (state.error != null) uiText("게시글을 불러오지 못했습니다.", "Could not load posts.") else uiText("아직 작성한 게시글이 없습니다.", "You have no posts yet."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(state.posts, key = { it.id }) { item ->
                CommunityItem(
                    item,
                    goPostDetailScreen = {
                        goPostDetailScreen(item.id)
                    },
                    onLikeClick = {
                        viewModel.toggleLike(item.id)
                    },
                    onBookmarkClick = {
                        viewModel.toggleBookmark(item.id)
                    }
                )
            }
        }
        if (showDialog) {
            Dialog(
                onDismissRequest = {
                    showDialog = false
                }
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    EditNicknameScreen(
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
internal fun ProfileCard(state: MyContract.State, onEditNickname: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val name = state.userNickname?.takeIf { it.isNotBlank() }
        ?: when {
            state.isLoading -> uiText("프로필 확인 중", "Checking profile")
            state.userId != null && state.userNickname == null -> uiText("프로필 다시 불러오기", "Reload profile")
            else -> uiText("닉네임 설정", "Set nickname")
        }
    val datePattern = uiText("yyyy.MM.dd 가입", "'Joined' yyyy.MM.dd")
    val joined = remember(state.userCreatedAt, datePattern) {
        state.userCreatedAt?.let { date ->
            runCatching {
                Instant.parse(date).atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern(datePattern, Locale.KOREA))
            }.getOrNull()
        }
    }
    Surface(shape = FeedCardShape, color = colors.surfaceContainer, contentColor = colors.onSurface) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ProfileAvatar(state.userPhotoUrl, name, Modifier.size(64.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    Modifier.clickable(onClick = onEditNickname),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        name, modifier = Modifier.weight(1f, fill = false),
                        fontSize = 19.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Icon(Icons.Default.Edit, contentDescription = if (state.userId != null && state.userNickname == null) uiText("프로필 새로고침", "Refresh profile") else uiText("닉네임 변경", "Change nickname"), tint = colors.primary, modifier = Modifier.size(16.dp))
                }
                state.userEmail?.takeIf { it.isNotBlank() }?.let {
                    Text(it, fontSize = 14.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                joined?.let { Text(it, fontSize = 12.sp, color = colors.onSurfaceVariant) }
            }
        }
    }
}

@Composable
fun EditNicknameScreen(
    viewModel: MyViewModel
) {
    val state by viewModel.collectAsState()

    var nicknameInput by rememberSaveable(state.userId) { mutableStateOf(state.userNickname.orEmpty()) }

    Column(
        modifier = Modifier
            .wrapContentHeight()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        OutlinedTextField(
            value = nicknameInput,
            onValueChange = { nicknameInput = it },
            label = { Text(uiText("새 닉네임", "New nickname")) },
            supportingText = { Text(uiText("앞뒤 공백 제외 2~50자", "2–50 characters after trimming")) },
            placeholder = { Text(uiText("닉네임을 2~50자로 입력하세요", "Enter 2 to 50 characters")) },
            singleLine = true,
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                viewModel.updateProfile(nicknameInput.trim())
            },
            enabled = nicknameInput.trim().length in 2..50 && nicknameInput.trim() != state.userNickname && !state.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text(text = uiText("닉네임 변경", "Change nickname"))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    MyScreen(){}
}