package com.aos.fanpulse.presentation.search

import com.aos.fanpulse.presentation.ui.theme.uiText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import coil.compose.AsyncImage
import com.aos.fanpulse.domain.model.SearchLiveItem
import com.aos.fanpulse.domain.model.SearchNewsItem
import com.aos.fanpulse.presentation.R
import com.aos.fanpulse.presentation.artist.formatPublishedAt
import com.aos.fanpulse.presentation.common.CardSpacing
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.FeedCardShape
import com.aos.fanpulse.presentation.common.ScreenPadding
import com.aos.fanpulse.presentation.search.SearchViewModel.RecentSearchTag
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {},
    goNewsScreen: (String) -> Unit = {},
    goLiveScreen: (String) -> Unit = {},
) {

    val state by viewModel.collectAsState()
    SearchContent(
        state = state,
        onBackClick = onBackClick,
        onSearch = viewModel::getSearchResult,
        onSearchCleared = viewModel::clearSearch,
        onDeleteAll = { viewModel.deleteAllRecentSearch() },
        onDeleteTag = { viewModel.deleteRecentSearch(it) },
        goNewsScreen = goNewsScreen,
        goLiveScreen = goLiveScreen
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchContent(
    state: SearchContract.SearchState,
    onBackClick: () -> Unit,
    onSearch: (String) -> Unit,
    onSearchCleared: () -> Unit,
    onDeleteAll: () -> Unit,
    onDeleteTag: (RecentSearchTag) -> Unit,
    goNewsScreen: (String) -> Unit,
    goLiveScreen: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {

        CommonTopAppBar(
            isActiveLeftBack = true,
            onLeftBack = onBackClick,
            isActiveSearchFunction = true,
            onSearchFunction = onSearch,
            onSearchCleared = onSearchCleared
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(CardSpacing)
        ) {
            when {
                state.isLoading -> item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.errorMessage != null -> item {
                    Text(state.errorMessage.orEmpty())
                }
                state.query.isNotEmpty() && state.newsItems.isEmpty() && state.liveItems.isEmpty() -> item {
                    Text(uiText("검색 결과가 없습니다.", "No results."))
                }
                state.query.isEmpty() -> item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiText("최근 검색어", "Recent searches"),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = uiText("전체 삭제", "Clear all"),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable(onClick = onDeleteAll)
                        )
                    }

                    if (state.recentSearchTags.isEmpty()) {
                        Text(
                            uiText("최근 검색어가 없습니다.", "No recent searches."),
                            modifier = Modifier.padding(top = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = if (state.recentSearchTags.isEmpty()) 0.dp else 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.recentSearchTags.forEach { tag ->
                            SearchChip(
                                tag = tag,
                                onRemove = onDeleteTag
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer, FeedCardShape)
                            .padding(16.dp)
                    ) {
                        Column {
                            Text(
                                text = uiText("인기 검색어", "Popular searches"),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            state.popularSearches.forEachIndexed { index, search ->
                                PopularSearchItem(search = search)
                                if (index != state.popularSearches.lastIndex) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }
                    }
                }
            }
            if (state.newsItems.isNotEmpty()){
                item {
                    Text(
                        text = uiText("뉴스", "News"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            items(state.newsItems) { item ->
                NewsItemCard(item){
                    goNewsScreen(it)
                }
            }
            if (state.liveItems.isNotEmpty()){
                item {
                    Text(
                        text = uiText("라이브", "Live"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            items(state.liveItems) { item ->
                LiveItemCard(item){
                    goLiveScreen(it)
                }
            }
        }
    }
}

@Composable
fun SearchChip(
    tag: RecentSearchTag,
    onRemove: (RecentSearchTag) -> Unit
) {
    Surface(
        modifier = Modifier.wrapContentSize(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .height(36.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.icon_clock),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = tag.text,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )

            Icon(
                painter = painterResource(id = R.drawable.icon_close),
                contentDescription = uiText("검색어 삭제", "Clear search"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .clickable(onClick = { onRemove(tag) })
            )
        }
    }
}

@Composable
fun PopularSearchItem(search: SearchViewModel.PopularSearch) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        val rankColor = if (search.rank <= 3) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant

        Text(
            text = search.rank.toString(),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = rankColor,
            modifier = Modifier.width(24.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = search.text,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun LiveItemCard(
    liveItem: SearchLiveItem,
    onLiveClick: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onLiveClick(liveItem.id) },
        shape = FeedCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            AsyncImage(
                model = liveItem.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.LightGray),
                contentScale = ContentScale.Crop
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = liveItem.status,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = liveItem.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp
                    )
                }

                val date = liveItem.scheduledAt?.takeIf { it.isNotBlank() }?.let(::formatPublishedAt)
                Text(
                    text = listOfNotNull(liveItem.artistName, date).joinToString(" · "),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun NewsItemCard(
    newsItem: SearchNewsItem,
    onNewsClick: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNewsClick(newsItem.id) },
        shape = FeedCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {

                    Text(
                        text = newsItem.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = newsItem.sourceName ?: "Unknown",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Box(
                        modifier = Modifier
                            .size(2.dp)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant, shape = CircleShape)
                    )

                    Text(
                        text = formatPublishedAt(newsItem.publishedAt), // 시간 포맷팅 함수 필요
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SearchScreenPreview() {
    SearchContent(
        state = SearchContract.SearchState(),
        onBackClick = {}, onSearch = {}, onSearchCleared = {},
        onDeleteAll = {}, onDeleteTag = {}, goNewsScreen = {}, goLiveScreen = {}
    )
}