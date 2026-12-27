package com.aos.fanpulse.presentation.home

import com.aos.fanpulse.presentation.ui.theme.uiText
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aos.fanpulse.domain.model.NewsDetail
import com.aos.fanpulse.domain.model.Post
import com.aos.fanpulse.presentation.community.RefreshChangedPosts
import com.aos.fanpulse.domain.model.StreamingEventItem
import com.aos.fanpulse.presentation.R
import com.aos.fanpulse.presentation.artist.formatPublishedAt
import com.aos.fanpulse.presentation.chart.ChartSongItem
import com.aos.fanpulse.presentation.common.CardSpacing
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.FeedCardShape
import com.aos.fanpulse.presentation.common.MediaArtwork
import com.aos.fanpulse.presentation.common.ScreenPadding
import com.aos.fanpulse.presentation.live.VideoThumbnail
import com.aos.fanpulse.presentation.live.subtitle
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    goSearchScreen: () -> Unit = {},
    goNotificationScreen: () -> Unit = {},
    goArtistScreen: () -> Unit = {},
    goChartScreen: () -> Unit = {},
    goNewsScreen: () -> Unit = {},
    goNewsDetailScreen: (String) -> Unit = {},
    goConcertScreen: () -> Unit = {},
    goCommunityScreen:() -> Unit = {},
    goCommunityDetailScreen:(String) -> Unit = {},
    goTicketsScreen: () -> Unit = {},
    goMembershipScreen: () -> Unit = {},
    goAdsScreen: () -> Unit = {},
    goFavoritesScreen: () -> Unit = {},
    goSavedScreen: () -> Unit = {},
    goSettingsScreen: () -> Unit = {},
    goSupportScreen: () -> Unit = {},
    goLiveScreen:() -> Unit = {},
    goLiveDetailScreen:(String) -> Unit = {},
    postsRevision: Int = 0,
) {

    val state by viewModel.collectAsState()
    RefreshChangedPosts(postsRevision) { viewModel.refreshPosts() }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            HomeContract.SideEffect.NavigateAds -> {
                goAdsScreen()
            }
            HomeContract.SideEffect.NavigateArtist -> goArtistScreen()
            HomeContract.SideEffect.NavigateChart -> goChartScreen()
            HomeContract.SideEffect.NavigateConcert -> goConcertScreen()
            HomeContract.SideEffect.NavigateFavorites -> goFavoritesScreen()
            HomeContract.SideEffect.NavigateLive -> {
                goLiveScreen()
            }
            is HomeContract.SideEffect.NavigateLiveDetail -> {
                goLiveDetailScreen(sideEffect.liveId)
            }
            HomeContract.SideEffect.NavigateNews -> goNewsScreen()
            is HomeContract.SideEffect.NavigateNewsDetail -> {
                goNewsDetailScreen(sideEffect.newsId)
            }
            HomeContract.SideEffect.NavigateNotification -> goNotificationScreen()
            HomeContract.SideEffect.NavigateMembership -> goMembershipScreen()
            HomeContract.SideEffect.NavigateSaved -> goSavedScreen()
            HomeContract.SideEffect.NavigateSearch -> goSearchScreen()
            HomeContract.SideEffect.NavigateSettings -> goSettingsScreen()
            HomeContract.SideEffect.NavigateSupport -> goSupportScreen()
            HomeContract.SideEffect.NavigateTickets -> goTicketsScreen()
            is HomeContract.SideEffect.ShowToast -> {

            }
            HomeContract.SideEffect.NavigateCommunity -> {
                goCommunityScreen()
            }
            is HomeContract.SideEffect.NavigateCommunityDetail -> {
                goCommunityDetailScreen(sideEffect.postId)
            }
        }
    }

    var isDrawerOpen by remember { mutableStateOf(false) }

    //  Pull-to-refresh
//    val pullToRefreshState = rememberPullToRefreshState()   //  특별한 커스텀 애니메이션이 필요할때

    Box (modifier = Modifier.fillMaxSize()){
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            CommonTopAppBar(
                isActiveLeftImage = true,
                isActiveRightSearch = true,
                onRightSearch = { viewModel.goSearchScreen() },
                isActiveRightNotification = true,
                onRightNotification = {  viewModel.goNotificationScreen() },
                isActiveRightMenu = true,
                onRightMenu = { isDrawerOpen = true }
            )

            PullToRefreshBox(
                isRefreshing = state.isLoading,
                onRefresh = { viewModel.getHomeItems() },
//                state = pullToRefreshState,   //  특별한 커스텀 애니메이션이 필요할때
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface),
                    contentPadding = PaddingValues(ScreenPadding)
                ) {
                    state.errorMessage?.let { message ->
                        item { Text(message, modifier = Modifier.padding(vertical = 8.dp)) }
                    }
                    state.newsItem.firstOrNull()?.let { headline ->
                        item {
                            HeadlineCard(headline) { viewModel.goNewsDetailScreen(headline.id) }
                        }
                    }
                    item {
                        HomeSectionHeader(uiText("최신 뉴스", "Latest news"), uiText("전체보기", "View all")) { viewModel.goNewsScreen() }
                        if (state.newsItem.size > 1) {
                            Surface(shape = FeedCardShape, color = MaterialTheme.colorScheme.surfaceContainer) {
                                Column {
                                    state.newsItem.drop(1).forEachIndexed { index, item ->
                                        if (index > 0) {
                                            HorizontalDivider(
                                                Modifier.padding(horizontal = ScreenPadding),
                                                color = MaterialTheme.colorScheme.outlineVariant
                                            )
                                        }
                                        LatestNewsItem(item) { viewModel.goNewsDetailScreen(it) }
                                    }
                                }
                            }
                        } else if (!state.isLoading) {
                            Text(uiText("추가 뉴스가 없습니다.", "No more news."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    item {
                        HomeSectionHeader("VOD", uiText("전체보기", "View all")) { viewModel.goLiveScreen() }
                        if (!state.isLoading && state.streamingEventItem.isEmpty()) {
                            Text(uiText("표시할 영상이 없습니다.", "No videos available."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(CardSpacing)) {
                            items(state.streamingEventItem) { item ->
                                LiveNowItem(item) { viewModel.goLiveDetailScreen(it) }
                            }
                        }
                    }

                    item {
                        HomeSectionHeader(uiText("인기 게시글", "Popular posts"), uiText("전체보기", "View all")) { viewModel.goCommunityScreen() }
                        if (!state.isLoading && state.posts.isEmpty()) {
                            Text(uiText("아직 게시글이 없습니다.", "No posts yet."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(CardSpacing)) {
                            state.posts.take(3).forEach { post ->
                                SetPopularPostItem(post) { viewModel.goCommunityDetailScreen(post.id) }
                            }
                        }
                    }

                    item {
                        HomeSectionHeader(uiText("한국 인기 차트", "Top charts in Korea"), uiText("전체보기", "View all")) { viewModel.goChartScreen() }
                        Text("Apple Music · TOP 5", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        Spacer(Modifier.height(4.dp))
                    }

                    if (state.chartUnavailable) {
                        item {
                            Text(
                                if (state.chartTracks.isEmpty()) uiText("지금은 차트를 불러올 수 없습니다.", "Charts are unavailable right now.")
                                else uiText("차트를 갱신하지 못해 이전 순위를 표시합니다.", "Refresh failed. Showing previous rankings."),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                    } else if (!state.isLoading && state.chartTracks.isEmpty()) {
                        item { Text(uiText("표시할 차트가 없습니다.", "No charts available.")) }
                    }
                    items(state.chartTracks, key = { it.rank }) { track ->
                        ChartSongItem(track, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        }

        //  메뉴
        RightDrawer(
            viewModel = viewModel,
            isOpen = isDrawerOpen,
            onDismiss = { isDrawerOpen = false },
            onMenuItemClick = { menuItem ->
                isDrawerOpen = false
                when(menuItem){
                    "artist" -> {
                        viewModel.goArtistScreen()
                    }
                    "chart" -> {
                        viewModel.goChartScreen()
                    }
                    "news" -> {
                        viewModel.goNewsScreen()
                    }
                    "concert" -> {
                        viewModel.goConcertScreen()
                    }
                    "tickets" -> {
                        viewModel.goTicketsScreen()
                    }
                    "membership" -> {
                        viewModel.goMembershipScreen()
                    }
                    "ads" -> {
                        viewModel.goAdsScreen()
                    }
                    "favorites" -> {
                        viewModel.goFavoritesScreen()
                    }
                    "saved" -> {
                        viewModel.goSavedScreen()
                    }
                    "settings" -> {
                        viewModel.goSettingsScreen()
                    }
                    "customer_service" -> {
                        viewModel.goSupportScreen()
                    }
                }
            }
        )
    }
}

@Composable
fun RightDrawer(
    viewModel: HomeViewModel,
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onMenuItemClick: (String) -> Unit
) {
    val density = LocalDensity.current
    val drawerWidth = 280.dp
    val drawerWidthPx = with(density) { drawerWidth.toPx() }

    val offsetX by animateFloatAsState(
        targetValue = if (isOpen) 0f else drawerWidthPx,
        animationSpec = tween(durationMillis = 300),
        label = "drawerOffset"
    )

    AnimatedVisibility(
        visible = isOpen,
        enter = fadeIn(animationSpec = tween(300)),
        exit = fadeOut(animationSpec = tween(300))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(
                    onClick = onDismiss,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = offsetX
            },
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            modifier = Modifier
                .width(drawerWidth)
                .fillMaxHeight(),
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                CommonTopAppBar(
                    isActiveLeftTextTitle = true,
                    leftTextTitle = uiText("메뉴", "Menu"),
                    isActiveRightClose = true,
                    onRightClose = { onDismiss() },
                )

                // Menu Items
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    viewModel.setDrawerMenuItems().forEach { item ->
                        DrawerMenuItem(
                            iconRes = item.iconRes,
                            text = uiText(item.text, when (item.id) {
                                "artist" -> "Artists"
                                "chart" -> "Charts"
                                "news" -> "News"
                                "favorites" -> "Favorites"
                                "saved" -> "Saved"
                                "settings" -> "Settings"
                                "customer_service" -> "Help center"
                                else -> item.text
                            }),
                            onClick = { onMenuItemClick(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerMenuItem(
    iconRes: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = text,
                tint = Color.Unspecified,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = text,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Normal,
                fontFamily = FontFamily.SansSerif
            )
        }
    }
}

@Composable
internal fun HeadlineCard(headline: NewsDetail, onOpen: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 192.dp)
            .clip(FeedCardShape).clickable(onClick = onOpen),
        contentAlignment = Alignment.BottomStart
    ) {
        MediaArtwork(headline.thumbnailUrl, Modifier.matchParentSize())
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color(0x7A120B20), Color(0xF0120B20)))
            )
        )
        Text(
            uiText("주요 뉴스", "Featured news"),
            modifier = Modifier.align(Alignment.TopStart).padding(16.dp)
                .background(Color(0x990E0922), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            color = Color.White, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold
        )
        Column(
            Modifier.padding(top = 64.dp).padding(horizontal = ScreenPadding).padding(bottom = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                headline.title, color = Color.White, fontSize = 20.sp, lineHeight = 27.sp,
                fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            val source = listOfNotNull(headline.sourceName, formatPublishedAt(headline.publishedAt))
                .filter { it.isNotBlank() }.joinToString("  ·  ")
            if (source.isNotEmpty()) {
                Text(source, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun HomeSectionHeader(title: String, action: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onClick),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(action, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun LatestNewsItem(newsDetail: NewsDetail, goNewsDetail: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable { goNewsDetail(newsDetail.id) }
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            newsDetail.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp, lineHeight = 21.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (newsDetail.category.isNotBlank()) {
                Text(
                    newsDetail.category, color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.widthIn(max = 135.dp), maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                formatPublishedAt(newsDetail.publishedAt),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LiveNowItem(
    streamingEventItem: StreamingEventItem,
    goLiveDetail: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .width(260.dp)
            .clip(FeedCardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { goLiveDetail(streamingEventItem.id) }
            .padding(bottom = 12.dp)
    ) {
        VideoThumbnail(
            streamingEventItem.thumbnailUrl,
            streamingEventItem.status,
            streamingEventItem.viewerCount,
            Modifier.fillMaxWidth(),
            showPlay = true
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = streamingEventItem.title,
            modifier = Modifier.padding(horizontal = 12.dp),
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        val subtitle = streamingEventItem.subtitle()
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                modifier = Modifier.padding(horizontal = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SetPopularPostItem(
    post: Post,
    goCommunityDetailScreen: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { goCommunityDetailScreen() },
        shape = FeedCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val photo = post.imageUrls.firstOrNull { it.isNotBlank() }
            MediaArtwork(
                url = photo,
                modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp)),
                contentDescription = photo?.let { uiText("썸네일", "Thumbnail") }
            )
            Spacer(Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = post.content,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = post.author.nickname,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = if (post.isLikedByMe) painterResource(id = R.drawable.icon_heart_ena_pre) else painterResource(id = R.drawable.icon_heart_ena_nor),
                            contentDescription = uiText("좋아요", "Like"),
                            modifier = Modifier.size(16.dp),
                            tint = if (post.isLikedByMe) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = post.likeCount.toString(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    // 댓글 영역
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = R.drawable.icon_chat_ena),
                            contentDescription = uiText("댓글", "Comments"),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = post.commentCount.toString(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    HomeScreen ()
}
