package com.aos.fanpulse.presentation.community

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.aos.fanpulse.presentation.common.shareText
import com.aos.fanpulse.presentation.ui.theme.uiText
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aos.fanpulse.domain.model.Post
import com.aos.fanpulse.presentation.R
import com.aos.fanpulse.presentation.common.CardSpacing
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.FeedCardShape
import com.aos.fanpulse.presentation.common.MediaArtwork
import com.aos.fanpulse.presentation.common.ProfileAvatar
import com.aos.fanpulse.presentation.common.ScreenPadding
import com.aos.fanpulse.presentation.common.toRelativeTime
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun CommunityScreen(
    goPostScreen: () -> Unit,
    goSearchScreen: () -> Unit,
    goPostDetailScreen: (String) -> Unit,
    goNotificationScreen: () -> Unit,
    viewModel: CommunityViewModel = hiltViewModel(),
    postsRevision: Int = 0,
){
    var showBottomSheet by remember { mutableStateOf(false) }

    val state by viewModel.collectAsState()
    val context = LocalContext.current
    RefreshChangedPosts(postsRevision) { viewModel.loadPosts() }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is CommunityContract.SideEffect.ShowToast -> {
                Toast.makeText(context, sideEffect.message, Toast.LENGTH_SHORT).show()
            }
        }
    }
    Column {

        CommonTopAppBar(
            isActiveLeftTextTitle = true,
            leftTextTitle = uiText("커뮤니티", "Community"),
            isActiveRightSearch = true,
            onRightSearch = { goSearchScreen() },
            isActiveRightNotification = true,
            onRightNotification = { goNotificationScreen() },
        )

        Box (modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .fillMaxHeight()
            ) {
                ArtistSelector(state.selectedArtist?.name, state.posts.size) { showBottomSheet = true }

                //  게시물
                LazyColumn(
                    // 마지막 게시물이 글쓰기 버튼에 가려지지 않도록 여백을 둔다.
                    contentPadding = PaddingValues(
                        start = ScreenPadding, end = ScreenPadding,
                        top = CardSpacing, bottom = 56.dp + ScreenPadding * 2
                    ),
                    verticalArrangement = Arrangement.spacedBy(CardSpacing)
                ) {
                    if (state.posts.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                                when {
                                    state.isLoading -> CircularProgressIndicator()
                                    state.error != null -> Text(uiText("게시글을 불러오지 못했습니다.", "Could not load posts."))
                                    else -> Text(uiText("아직 게시글이 없습니다.", "No posts yet."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    items(state.posts) { item ->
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
            }

            FloatingActionButton(
                onClick = {
                    goPostScreen()
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(ScreenPadding),
                shape = CircleShape,
                containerColor = colorResource(R.color.color_1),
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = uiText("게시글 작성", "New post"))
            }

            if (showBottomSheet) {
                CommunityBottomSheetScreen(
                    setShowModal = { isVisible ->
                        showBottomSheet = isVisible
                    }
                )
            }
        }
    }
}

@Composable
internal fun ArtistSelector(artist: String?, count: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(top = ScreenPadding),
        color = colors.surfaceContainer,
        contentColor = colors.onSurface,
        shape = FeedCardShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = artist?.takeUnless { it.isBlank() || it == "ALL" } ?: uiText("전체 아티스트", "All artists"),
                fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            Text(uiText("게시글 ${count}개", "Posts · ${count}"), fontSize = 13.sp, color = colors.onSurfaceVariant)
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = uiText("아티스트 선택", "Select artist"))
        }
    }
}

@Composable
fun CommunityItem(
    post: Post,
    goPostDetailScreen: () -> Unit,
    onLikeClick: () -> Unit,
    onBookmarkClick: () -> Unit,
){
    Surface(
        onClick = goPostDetailScreen,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = FeedCardShape
    ) {
        CommunityItemContent(post, onLikeClick, onBookmarkClick)
    }
}

@Composable
private fun CommunityItemContent(
    post: Post,
    onLikeClick: () -> Unit,
    onBookmarkClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(post.author.profileImageUrl, post.author.nickname, Modifier.size(40.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    post.author.nickname, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                val fandom = post.author.fandom?.takeIf { it.isNotBlank() }
                Text(
                    listOfNotNull(fandom, post.createdAt.toRelativeTime()).joinToString("  ·  "),
                    fontSize = 12.sp, lineHeight = 18.sp, color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (post.content.isNotBlank()) {
            Text(
                post.content, fontSize = 15.sp, lineHeight = 23.sp,
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 14.dp)
            )
        }
        PostArtwork(post)
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.outlineVariant)
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.weight(1f).clickable(onClick = onLikeClick).heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tint = if (post.isLikedByMe) colors.secondary else colors.onSurfaceVariant
                Icon(
                    painterResource(if (post.isLikedByMe) R.drawable.icon_heart_ena_pre else R.drawable.icon_heart_ena_nor),
                    contentDescription = if (post.isLikedByMe) uiText("좋아요 취소", "Unlike") else uiText("좋아요", "Like"),
                    modifier = Modifier.size(20.dp), tint = tint
                )
                Text(post.likeCount.toString(), color = tint, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            PostCount(R.drawable.icon_chat_ena, uiText("댓글", "Comments"), post.commentCount, Modifier.weight(1f))
            val context = LocalContext.current
            val unavailable = uiText("공유 앱을 열 수 없어요.", "Unable to open a sharing app.")
            PostCount(R.drawable.icon_share_ena, uiText("공유", "Share"), post.shareCount,
                Modifier.weight(1f).clickable { context.shareText(post.content, unavailable) })
            BookmarkButton(post, onBookmarkClick)
        }
    }
}

@Composable
internal fun BookmarkButton(post: Post, onBookmarkClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    IconButton(onClick = onBookmarkClick) {
        Icon(
            painterResource(if (post.isBookmarkedByMe) R.drawable.icon_bookmark_ena_pre else R.drawable.icon_bookmark_ena_nor),
            contentDescription = if (post.isBookmarkedByMe) uiText("저장 취소", "Remove bookmark") else uiText("저장", "Save"),
            tint = if (post.isBookmarkedByMe) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun PostCount(icon: Int, label: String, count: Int, modifier: Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        Icon(painterResource(icon), contentDescription = label, modifier = Modifier.size(20.dp), tint = color)
        Text(count.toString(), color = color, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun PostArtwork(post: Post, modifier: Modifier = Modifier) {
    val photo = post.imageUrls.firstOrNull { it.isNotBlank() }
    MediaArtwork(
        url = photo,
        modifier = modifier.fillMaxWidth().height(if (photo == null) 96.dp else 256.dp),
        contentDescription = photo?.let { uiText("첨부 이미지", "Attachment") }
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    CommunityScreen(goPostDetailScreen = {}, goSearchScreen = {}, goNotificationScreen = {}, goPostScreen = {})
}
