package com.aos.fanpulse.presentation.saved

import com.aos.fanpulse.presentation.ui.theme.uiText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aos.fanpulse.domain.model.Post
import com.aos.fanpulse.presentation.common.*
import com.aos.fanpulse.presentation.community.CommunityItem

@Composable
fun SavedScreen(
    onBackClick: () -> Unit,
    openPost: (String) -> Unit,
    openCommunity: () -> Unit,
    onChanged: () -> Unit,
    viewModel: SavedViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    SavedContent(state, onBackClick, openPost, openCommunity, viewModel::refresh) { post, remove ->
        viewModel.update(post, remove, onChanged)
    }
}

@Composable
internal fun SavedContent(
    state: SavedState,
    back: () -> Unit,
    openPost: (String) -> Unit,
    openCommunity: () -> Unit,
    retry: () -> Unit,
    update: (Post, Boolean) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val visible = remember(query, state.posts) {
        val term = query.trim()
        state.posts.filter { post ->
            listOf(post.content, post.author.nickname, post.targetArtist).plus(post.tags)
                .any { it.contains(term, ignoreCase = true) }
        }
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        CommonTopAppBar(
            isActiveLeftBack = true, onLeftBack = back,
            isActiveCenterTextTitle = true, centerTextTitle = uiText("저장한 게시물", "Saved posts")
        )
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.failed || state.posts.isEmpty() -> Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(if (state.failed) uiText("저장한 게시물을 불러오지 못했어요.", "Could not load saved posts.") else uiText("아직 저장한 게시물이 없어요.", "No saved posts yet."))
                Button(onClick = if (state.failed) retry else openCommunity) {
                    Text(if (state.failed) uiText("다시 시도", "Retry") else uiText("커뮤니티 둘러보기", "Explore community"))
                }
            }
            else -> {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    label = { Text(uiText("저장한 게시물 검색", "Search saved posts")) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 8.dp)
                )
                if (state.actionFailed) {
                    Text(uiText("변경하지 못했어요. 다시 시도해 주세요.", "Could not save changes. Try again."), Modifier.padding(horizontal = ScreenPadding),
                        color = MaterialTheme.colorScheme.error)
                }
                LazyColumn(
                    contentPadding = PaddingValues(ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(CardSpacing)
                ) {
                    item { Text(if (visible.isEmpty()) uiText("검색 결과가 없어요.", "No results.") else uiText("저장한 게시물 ${visible.size}개", "Saved posts · ${visible.size}")) }
                    items(visible, key = { it.id }) { post ->
                        Column {
                            CommunityItem(post, { openPost(post.id) }, { update(post, false) }, { update(post, true) })
                            if (post.id in state.pending) LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}
