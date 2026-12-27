package com.aos.fanpulse.presentation.community

import com.aos.fanpulse.presentation.ui.theme.uiText
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aos.fanpulse.domain.model.Comment
import com.aos.fanpulse.domain.model.Post
import com.aos.fanpulse.presentation.R
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.MessageInputBar
import com.aos.fanpulse.presentation.common.ProfileAvatar
import com.aos.fanpulse.presentation.common.ScreenPadding
import com.aos.fanpulse.presentation.common.toRelativeTime
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun CommunityDetailScreen (
    viewModel: CommunityDetailViewModel = hiltViewModel(),
    postId: String = "",
    onBackClick: () -> Unit = {},
    onNavigateToEdit: ((String) -> Unit)? = null,
    onPostDeleted: () -> Unit = onBackClick,
    onBookmarkChanged: () -> Unit = {},
){

    val state by viewModel.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(postId) {
        viewModel.loadData(postId)
    }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            CommunityDetailContract.SideEffect.BookmarkChanged -> onBookmarkChanged()
            is CommunityDetailContract.SideEffect.NavigateBack -> onPostDeleted()
            is CommunityDetailContract.SideEffect.ShowToast -> {
                Toast.makeText(context, sideEffect.message, Toast.LENGTH_SHORT).show()
            }
            is CommunityDetailContract.SideEffect.NavigateToEdit -> {
                onNavigateToEdit?.invoke(sideEffect.postId)
            }
        }
    }

    CommunityDetailContent(
        state = state,
        onCommentChange = { viewModel.updateCommentInput(it) },
        onSendComment = { viewModel.submitComment(postId) },
        onBookmark = { viewModel.toggleBookmark() },
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentSize(Alignment.TopEnd)
            ) {
                CommonTopAppBar(
                    isActiveLeftBack = true,
                    onLeftBack = { onBackClick() },
                    isActiveCenterTextTitle = true,
                    centerTextTitle = uiText("게시글", "Post"),
                    isActiveRightThreeDot = state.userId != null && state.post?.author?.id == state.userId,
                    onRightThreeDot = { viewModel.openMenu() },
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(
                            end = 8.dp)
                ) {
                    DropdownMenu(
                        expanded = state.isMenuExpanded,
                        onDismissRequest = { viewModel.closeMenu() }
                    ) {
                        if (onNavigateToEdit != null) {
                            DropdownMenuItem(
                                text = { Text(uiText("수정", "Edit")) },
                                onClick = { viewModel.onEditClicked(postId) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(uiText("삭제", "Delete")) },
                            onClick = { viewModel.onDeleteClicked(postId) }
                        )
                    }
                }
            }
        }
    )
}

@Composable
internal fun CommunityDetailContent(
    state: CommunityDetailContract.State,
    onCommentChange: (String) -> Unit,
    onSendComment: () -> Unit,
    onBookmark: (() -> Unit)? = null,
    topBar: @Composable () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        topBar = topBar,
        bottomBar = {
            MessageInputBar(
                text = state.commentInput,
                onTextChange = onCommentChange,
                onSendClick = onSendComment
            )
        }
    ) { paddingValues ->

        if (state.isLoading && state.post == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colorResource(R.color.color_1))
            }
        } else {

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                item {
                    state.post?.let { post ->
                        PostDetailHeader(post, onBookmark)
                        Spacer(Modifier.height(16.dp))
                        Text(post.content)

                        Spacer(Modifier.height(12.dp))
                        PostArtwork(post, Modifier.clip(RoundedCornerShape(16.dp)))
                        Spacer(Modifier.height(24.dp))

                        Text(
                            text = uiText("댓글 ${state.comments.size}", "Comments · ${state.comments.size}"),
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.W700,
                                fontSize = 16.sp,
                                lineHeight = 24.sp,
                            )
                        )
                    }
                }

                items(state.comments) { comment ->
                    SetCommentItem(comment)
                }
            }
        }
    }
}
@Composable
fun PostDetailHeader(post: Post, onBookmark: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ProfileAvatar(post.author.profileImageUrl, post.author.nickname, Modifier.size(40.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row {
                Text(post.author.nickname, fontWeight = FontWeight.Bold)
            }
            Text(post.createdAt.toRelativeTime(), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        if (onBookmark != null) BookmarkButton(post, onBookmark)
    }
}

@Composable
fun SetCommentItem(
    comment: Comment
){
    Row (
        modifier = Modifier
            .fillMaxWidth()
            .background(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp))
    ){
        Image(
            painter = painterResource(id = R.drawable.fanpulse_placeholder),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(40.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(100.dp))
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Row {
                Text(
                    text = comment.userId,
                    modifier = Modifier.weight(1f)
                )
                Text(text = comment.createdAt, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
            Text(text = comment.content)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CommunityPostDetailPreview() {
    CommunityDetailScreen()
}
