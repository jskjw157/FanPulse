package com.aos.fanpulse.presentation.live

import com.aos.fanpulse.presentation.ui.theme.uiText
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.aos.fanpulse.presentation.R
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.ScreenPadding
import java.util.Locale
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun LiveDetailScreen(
    viewModel: LiveDetailViewModel = hiltViewModel(),
    liveId: String? = null,
    onBackClick: () -> Unit = {},
) {
    val state by viewModel.collectAsState()
    LaunchedEffect(liveId) {
        if (liveId != null) {
            viewModel.getLiveDetail(liveId)
        }
    }
    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            LiveDetailContract.SideEffect.NavigateHome -> {}
            is LiveDetailContract.SideEffect.ShowToast -> {}
        }
    }

    val event = state.streamingEventDetailItem
    if (event?.status != "LIVE" || state.isLoading || state.errorMessage != null) {
        VodDetailContent(
            state = state,
            onBackClick = onBackClick,
            onRetry = { liveId?.let { viewModel.getLiveDetail(it) } }
        )
        return
    }

    var messageInput by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        CommonTopAppBar(
            isActiveLeftBack = true, onLeftBack = onBackClick,
            isActiveCenterTextTitle = true, centerTextTitle = uiText("라이브", "Live")
        )
        // 1. 라이브 썸네일 + 오버레이
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
        ) {
            YouTubeWebPlayer(videoUrl = event.streamUrl.orEmpty(), modifier = Modifier.fillMaxSize())

            ViewerCount(
                count = String.format(Locale.KOREA, "%,d", event.viewerCount),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = ScreenPadding, top = 12.dp)
            )

            // 하단 채널 정보 + 팔로우 버튼
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0x99000000))
                        )
                    )
                    .padding(horizontal = ScreenPadding, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // TODO: 채널 아바타   사용자 이미지 필요
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD63384)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("N", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = event.artistName,
                        color = Color(0xFFDDDDDD),
                        fontSize = 12.sp
                    )
                }

                // 팔로우 버튼
                Button(
                    onClick = {},
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(R.color.color_15)),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Text("팔로우", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // TODO: 2. 액션 바 (좋아요 / 댓글 / 선물 / 공유) // 공유는 상단바에 있고 좋아요는 따로 해놓는게 좋을꺼 같음 나머지는 필요 없음
        ActionBar()

        HorizontalDivider(color = colorResource(R.color.color_17), thickness = 1.dp)

        // 3. 실시간 채팅
        ChatSection(
            modifier = Modifier.weight(1f),
            messages = viewModel.sampleChats
        )

        HorizontalDivider(color = colorResource(R.color.color_17), thickness = 1.dp)

        // 4. 채팅 입력
        ChatInputBar(
            value = messageInput,
            onValueChange = { messageInput = it },
            onSend = { messageInput = "" }
        )
    }
}

@Composable
internal fun VodDetailContent(
    state: LiveDetailContract.LiveDetailState,
    onBackClick: () -> Unit,
    onRetry: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val event = state.streamingEventDetailItem
    Column(Modifier.fillMaxSize().background(colors.surface)) {
        CommonTopAppBar(
            isActiveLeftBack = true,
            onLeftBack = onBackClick,
            isActiveCenterTextTitle = true,
            centerTextTitle = "VOD"
        )
        when {
            state.isLoading || (event == null && state.errorMessage == null) -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.errorMessage != null || event == null -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(ScreenPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(uiText("영상 정보를 불러오지 못했습니다.", "Could not load video details."), color = colors.onSurface)
                    TextButton(onClick = onRetry) { Text(uiText("다시 시도", "Retry")) }
                }
            }
            else -> {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                ) {
                    val url = event.streamUrl
                    if (!url.isNullOrBlank()) {
                        YouTubeWebPlayer(
                            videoUrl = url,
                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                        )
                    } else {
                        VideoThumbnail(
                            url = event.thumbnailUrl,
                            status = event.status,
                            viewerCount = 0,
                            modifier = Modifier.fillMaxWidth(),
                            showPlay = false
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(ScreenPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            event.title,
                            fontSize = 20.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        if (event.artistName.isNotBlank()) {
                            Text(event.artistName, color = colors.onSurface, fontWeight = FontWeight.Medium)
                        }
                        val date = videoDateLabel(event.status, event.startedAt, event.scheduledAt)
                        val count = if (event.viewerCount > 0 && event.status != "SCHEDULED") {
                            String.format(Locale.KOREA, "시청자 %,d명", event.viewerCount)
                        } else null
                        val metadata = listOfNotNull(date.takeIf { it.isNotEmpty() }, count).joinToString("  ·  ")
                        if (metadata.isNotEmpty()) {
                            Text(metadata, color = colors.onSurfaceVariant, fontSize = 13.sp)
                        }
                        if (event.streamUrl.isNullOrBlank() && event.status != "SCHEDULED") {
                            Text(uiText("재생할 영상이 없습니다.", "No videos to play."), color = colors.onSurfaceVariant)
                        }
                    }
                    event.description?.takeIf { it.isNotBlank() }?.let { description ->
                        HorizontalDivider(Modifier.padding(horizontal = ScreenPadding))
                        Text(
                            description,
                            modifier = Modifier.padding(ScreenPadding),
                            color = colors.onSurfaceVariant,
                            fontSize = 15.sp,
                            lineHeight = 23.sp
                        )
                    }
                }
            }
        }
    }
}

//  .m3u8 /OR/ .mp4
@Composable
fun HlsVideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            val mediaItem = MediaItem.fromUri(videoUrl)
            setMediaItem(mediaItem)
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = true
            }
        },
        modifier = modifier.fillMaxSize()
    )
}

@Composable
fun YouTubeWebPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier
) {
    val videoId = remember(videoUrl) { extractYouTubeVideoId(videoUrl) }

    if (videoId == null) {
        Box(
            modifier = modifier.background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Text(uiText("유효하지 않은 비디오 경로입니다.", "Invalid video link."), color = Color.White)
        }
        return
    }

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val url = request?.url?.toString() ?: return false
                        return !(url.contains("youtube.com") || url.contains("youtu.be"))
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)
//                        Log.e("WebViewTest", "접속 에러 발생: ${error?.description}")
                    }
                }

                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    mediaPlaybackRequiresUserGesture = false

                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                        return super.onConsoleMessage(consoleMessage)
                    }
                }
            }
        },
        update = { webView ->
            val htmlData = """
                <html>
                    <body style="margin:0;padding:0;background-color:#000000;">
                        <iframe width="100%" height="100%" 
                                src="https://www.youtube.com/embed/$videoId?autoplay=1&playsinline=1" 
                                frameborder="0" 
                                allow="autoplay; encrypted-media; picture-in-picture" 
                                allowfullscreen> 
                        </iframe>
                    </body>
                </html>
            """.trimIndent()

            webView.loadDataWithBaseURL(
                "https://www.youtube.com",
                htmlData,
                "text/html",
                "utf-8",
                null
            )
        },
        modifier = modifier
    )
}

fun extractYouTubeVideoId(url: String): String? {
    val extractRegex = Regex("(?<=watch\\?v=|/videos/|embed\\/|youtu.be\\/|\\/v\\/|\\/e\\/|watch\\?v%3D|watch\\?feature=player_embedded&v=|%2Fvideos%2F|embed%\u200C\u200B2F|youtu.be%2F|%2Fv%2F)[^#\\&\\?\\n]*")
    val extracted = extractRegex.find(url)?.value ?: return null
    val safePattern = Regex("^[a-zA-Z0-9_-]{11}$")

    return if (safePattern.matches(extracted)) {
        extracted
    } else {
        null
    }
}

@Composable
fun ViewerCount(count: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(Color(0xCC101018), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.icon_viewer), contentDescription = null,
                tint = Color.White, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                count,
                color = Color.White,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ActionBar(
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        ActionBarItem(icon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null,
            tint = colorResource(R.color.color_19), modifier = Modifier.size(24.dp)) },
            count = "15.2K", label = null)

        ActionBarItem(icon = { Icon(painterResource(R.drawable.icon_chat), contentDescription = null,
            tint = colorResource(R.color.color_19), modifier = Modifier.size(24.dp)) },
            count = "8.5K", label = null)

        ActionBarItem(icon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null,
            tint = colorResource(R.color.color_19), modifier = Modifier.size(24.dp)) },
            count = null, label = "선물")

        ActionBarItem(icon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null,
            tint = colorResource(R.color.color_19), modifier = Modifier.size(24.dp)) },
            count = null, label = "공유")
    }
}

@Composable
fun ActionBarItem(
    icon: @Composable () -> Unit,
    count: String?,
    label: String?
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        icon()
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = count ?: label ?: "",
            fontSize = 12.sp,
            color = colorResource(R.color.color_19),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun ChatSection(
    modifier: Modifier = Modifier,
    messages: List<LiveDetailViewModel.ChatMessage>
) {
    Column(modifier = modifier.background(Color.White)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "실시간 채팅",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = colorResource(R.color.color_18)
            )
            Text(
                text = "8,542명 참여중",
                fontSize = 12.sp,
                color = colorResource(R.color.color_19)
            )
        }

        // 채팅 목록
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(messages) { msg ->
                ChatMessageItem(msg)
            }
        }
    }
}

@Composable
fun ChatMessageItem(message: LiveDetailViewModel.ChatMessage) {
    Row(verticalAlignment = Alignment.Top) {
        // 아바타
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(message.avatarColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message.avatarInitial,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = message.userName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = colorResource(R.color.color_18)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = message.timeAgo,
                    fontSize = 11.sp,
                    color = colorResource(R.color.color_19)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = message.message,
                fontSize = 13.sp,
                color = colorResource(R.color.color_18),
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
fun ChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding()
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = {
                Text(uiText("메시지를 입력하세요...", "Enter a message…"), color = Color(0xFFBBBBBB), fontSize = 14.sp)
            },
            colors = TextFieldDefaults.colors(
                focusedTextColor = colorResource(R.color.color_new_1),
            unfocusedTextColor = colorResource(R.color.color_new_1),
            focusedContainerColor   = colorResource(R.color.color_16),
                unfocusedContainerColor = colorResource(R.color.color_16),
                focusedIndicatorColor   = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor             = colorResource(R.color.color_15)
            ),
            shape = RoundedCornerShape(24.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.width(8.dp))

        // 전송 버튼
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colorResource(R.color.color_15)),
            contentAlignment = Alignment.Center
        ) {
            IconButton(onClick = onSend) {
                Icon(
                    Icons.Outlined.Send,
                    contentDescription = uiText("전송", "Send"),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun LiveDetailScreenPreview() {
    LiveDetailScreen()
}