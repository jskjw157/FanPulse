package com.aos.fanpulse.presentation.live

import com.aos.fanpulse.presentation.ui.theme.uiText
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aos.fanpulse.domain.model.StreamingEventItem
import com.aos.fanpulse.domain.model.StreamingEventSimpleItem
import com.aos.fanpulse.presentation.R
import com.aos.fanpulse.presentation.common.CardSpacing
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.FeedCardShape
import com.aos.fanpulse.presentation.common.MediaArtwork
import com.aos.fanpulse.presentation.common.ScreenPadding
import com.aos.fanpulse.presentation.tickets.InfoRow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun LiveScreen(
    viewModel: LiveViewModel = hiltViewModel(),
    goSearchScreen: () -> Unit = {},
    goNotificationScreen: () -> Unit = {},
    goLiveDetailScreen: (String) -> Unit = {},
) {

    val state by viewModel.collectAsState()

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            LiveContract.SideEffect.NavigateHome -> {}
            is LiveContract.SideEffect.NavigateLiveDetail -> {
                goLiveDetailScreen(sideEffect.liveId)
            }
            is LiveContract.SideEffect.ShowToast -> {}
        }
    }

    VodContent(
        state = state,
        onSearch = goSearchScreen,
        onNotifications = goNotificationScreen,
        onRetry = { viewModel.getEvents() },
        onOpen = { viewModel.goLiveDetailScreen(it) }
    )
}

@Composable
internal fun VodContent(
    state: LiveContract.LiveState,
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    onRetry: () -> Unit,
    onOpen: (String) -> Unit
) {
    val live = state.liveItem.firstOrNull()
    val first = state.streamingEventItem.firstOrNull()
    val featuredId = live?.id ?: first?.id
    val remaining = state.streamingEventItem.filterNot { it.id == featuredId }
    val colors = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize().background(colors.surface)) {
        CommonTopAppBar(
            isActiveLeftTextTitle = true,
            leftTextTitle = "VOD",
            isActiveRightSearch = true,
            onRightSearch = onSearch,
            isActiveRightNotification = true,
            onRightNotification = onNotifications
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(CardSpacing)
        ) {
            if (state.isLoading) {
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            state.errorMessage?.let { message ->
                item {
                    Column {
                        Text(message, color = colors.onSurface)
                        TextButton(onClick = onRetry) { Text(uiText("다시 시도", "Retry")) }
                    }
                }
            }
            if (live != null) {
                item {
                    FeaturedVideo(
                        live.title, live.platform.orEmpty(), live.thumbnailUrl, live.status,
                        live.viewerCount, onClick = { onOpen(live.id) }
                    )
                }
            } else if (first != null) {
                item {
                    FeaturedVideo(
                        first.title, first.subtitle(), first.thumbnailUrl, first.status,
                        first.viewerCount, onClick = { onOpen(first.id) }
                    )
                }
            } else if (!state.isLoading && state.errorMessage == null) {
                item {
                    Text(uiText("표시할 영상이 없습니다.", "No videos available."), color = colors.onSurfaceVariant)
                }
            }
            if (remaining.isNotEmpty()) {
                item {
                    Text(
                        uiText("다른 영상", "More videos"),
                        modifier = Modifier.padding(top = 8.dp),
                        color = colors.onSurface,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(remaining) { video ->
                    LiveStreamListItem(video, onOpen)
                }
            }
        }
    }
}

private val videoDate = DateTimeFormatter.ofPattern("yyyy.MM.dd", Locale.KOREA)
private val scheduledDate = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm", Locale.KOREA)

internal fun videoDateLabel(
    status: String,
    startedAt: String?,
    scheduledAt: String,
    zone: ZoneId = ZoneId.systemDefault()
): String {
    val scheduled = status == "SCHEDULED"
    val formatter = if (scheduled) scheduledDate else videoDate
    val timestamps = if (scheduled) listOf(scheduledAt) else listOfNotNull(startedAt, scheduledAt)
    for (timestamp in timestamps) {
        try {
            return Instant.parse(timestamp).atZone(zone).format(formatter)
        } catch (_: DateTimeParseException) {
            // 실제 시작 시각이 없는 영상은 예정 시각을 사용한다.
        }
    }
    return ""
}

internal fun StreamingEventItem.subtitle(): String =
    listOf(artistName, videoDateLabel(status, startedAt, scheduledAt))
        .filter { it.isNotBlank() }.joinToString("  ·  ")

@Composable
private fun FeaturedVideo(
    title: String,
    subtitle: String,
    thumbnail: String?,
    status: String,
    viewerCount: Int,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = FeedCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        VideoThumbnail(thumbnail, status, viewerCount, Modifier.fillMaxWidth(), showPlay = true)
        Column(Modifier.padding(14.dp)) {
            VideoTitle(title, large = true)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                VideoMetadata(subtitle)
            }
        }
    }
}

@Composable
fun LiveStreamListItem(
    streamingEventItem: StreamingEventItem,
    goLiveDetail: (String) -> Unit
) {
    val video = streamingEventItem
    Card(
        onClick = { goLiveDetail(video.id) },
        modifier = Modifier.fillMaxWidth(),
        shape = FeedCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VideoThumbnail(
                video.thumbnailUrl, video.status, video.viewerCount,
                Modifier.fillMaxWidth(0.40f).clip(RoundedCornerShape(8.dp))
            )
            Column(Modifier.weight(1f)) {
                VideoTitle(video.title)
                if (video.artistName.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    VideoMetadata(video.artistName)
                }
                val date = videoDateLabel(video.status, video.startedAt, video.scheduledAt)
                if (date.isNotEmpty()) VideoMetadata(date)
            }
        }
    }
}

@Composable
private fun VideoTitle(title: String, large: Boolean = false) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
        fontSize = if (large) 18.sp else 15.sp,
        lineHeight = if (large) 24.sp else 20.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun VideoMetadata(text: String) {
    Text(
        text,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun VideoThumbnail(
    url: String?,
    status: String,
    viewerCount: Int,
    modifier: Modifier = Modifier,
    showPlay: Boolean = false
) {
    Box(modifier.aspectRatio(16f / 9f)) {
        MediaArtwork(url, Modifier.fillMaxSize())
        if (showPlay && status != "SCHEDULED") {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.Center).size(48.dp)
                    .background(Color.Black.copy(alpha = 0.58f), CircleShape).padding(8.dp)
            )
        }
        if (status == "LIVE" || status == "SCHEDULED") {
            val live = status == "LIVE"
            Box(Modifier.align(Alignment.TopStart).padding(6.dp)) {
                Badge(
                    backgroundColor = if (live) Color(0xFFBE123C) else Color(0xFF6B21A8),
                    text = if (live) "LIVE" else "예정",
                    showDot = live
                )
            }
        }
        if (status != "SCHEDULED" && viewerCount > 0) {
            ViewerCount(
                count = String.format(Locale.KOREA, "%,d", viewerCount),
                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
            )
        }
    }
}

@Composable
fun UpcomingConcertItem(
    streamingEventSimpleItem: StreamingEventSimpleItem,
    goLiveDetail: (String) -> Unit,
    ) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.width(200.dp)
            .clickable{
                goLiveDetail(streamingEventSimpleItem.id)
            }
    ) {
        Column {
            // 포스터 이미지 영역 (그라데이션 플레이스홀더)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                Image(
                    painter = painterResource(id = android.R.drawable.ic_menu_gallery),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.3f),
                    contentScale = ContentScale.Crop
                )
                // 상태 뱃지
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    // TODO:
//                    when (streamingEventSimpleItem.status) {
//                        "" -> Badge(backgroundColor = colorResource(R.color.color_13), text = "On Sale")
//                        "" -> Badge(backgroundColor = colorResource(R.color.color_text_3), text = "Sold Out")
//                    }
                }
            }

            // 공연 정보 영역
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = streamingEventSimpleItem.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.height(40.dp) // 두 줄 확보
                )
                Spacer(modifier = Modifier.height(8.dp))

                // 날짜
                InfoRow(icon = Icons.Default.DateRange, text = streamingEventSimpleItem.scheduledAt)
                streamingEventSimpleItem.platform?.let { platform ->
                    Spacer(modifier = Modifier.height(4.dp))
                    InfoRow(icon = Icons.Default.LocationOn, text = platform)
                }
            }
        }
    }
}

// 작은 뱃지 (Live, On Sale 등)
@Composable
fun Badge(
    backgroundColor: Color,
    text: String,
    showDot: Boolean = false,
    scale: Float = 1f
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .padding(horizontal = (8 * scale).dp, vertical = (4 * scale).dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size((6 * scale).dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
            Spacer(modifier = Modifier.width((4 * scale).dp))
        }
        Text(
            text = text,
            color = Color.White,
            fontSize = (11 * scale).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    VodContent(LiveContract.LiveState(), {}, {}, {}, {})
}