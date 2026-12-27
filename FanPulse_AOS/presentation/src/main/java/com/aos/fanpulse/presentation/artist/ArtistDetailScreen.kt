package com.aos.fanpulse.presentation.artist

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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aos.fanpulse.domain.model.ArtistDetail
import com.aos.fanpulse.domain.model.ArtistIntroduction
import com.aos.fanpulse.presentation.artist.ArtistDetailContract.ArtistDetailState
import com.aos.fanpulse.presentation.common.CardSpacing
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.FeedCardShape
import com.aos.fanpulse.presentation.common.ProfileAvatar
import com.aos.fanpulse.presentation.common.ScreenPadding
import com.aos.fanpulse.presentation.favorites.FavoriteButton
import com.aos.fanpulse.presentation.favorites.FavoritesViewModel
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun ArtistDetailScreen(
    artistId: String,
    goNewsDetail: (String) -> Unit,
    onBackClick: () -> Unit,
    viewModel: ArtistDetailViewModel = hiltViewModel()
) {
    val favorites: FavoritesViewModel = hiltViewModel()
    val favoriteIds by favorites.ids.collectAsState()
    val failed by favorites.failed.collectAsState()
    val state by viewModel.collectAsState()
    LaunchedEffect(artistId) { viewModel.getArtistDetail(artistId) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        CommonTopAppBar(
            isActiveLeftBack = true, onLeftBack = onBackClick,
            isActiveCenterTextTitle = true, centerTextTitle = uiText("아티스트", "Artists")
        )
        if (failed) ArtistMessage(uiText("즐겨찾기를 확인하지 못했어요.", "Could not load favorites."), favorites::load)
        ArtistDetailContent(
            state = state,
            favorite = favoriteIds?.contains(artistId),
            onFavorite = { favorites.toggle(artistId) },
            onRetry = { viewModel.getArtistDetail(artistId) },
            onRetryIntroduction = { viewModel.loadIntroduction() },
            onLoadNews = { viewModel.loadNews() },
            onOpenNews = goNewsDetail
        )
    }
}

@Composable
internal fun ArtistDetailContent(
    state: ArtistDetailState,
    onRetry: () -> Unit,
    onRetryIntroduction: () -> Unit,
    onLoadNews: () -> Unit,
    onOpenNews: (String) -> Unit,
    favorite: Boolean? = null,
    onFavorite: () -> Unit = {}
) {
    val artist = state.artistDetail
    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        artist == null -> ArtistMessage(state.errorMessage ?: uiText("아티스트를 찾을 수 없어요.", "Artist not found."), onRetry)
        else -> {
            var showNews by rememberSaveable(artist.id) { mutableStateOf(false) }
            LaunchedEffect(artist.id, showNews) { if (showNews) onLoadNews() }
            LazyColumn(
                contentPadding = PaddingValues(ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(CardSpacing)
            ) {
                item { ArtistHeader(artist, favorite, onFavorite) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(!showNews, { showNews = false }, { Text(uiText("프로필", "Profile")) })
                        FilterChip(showNews, { showNews = true }, { Text(uiText("관련 뉴스", "Related news")) })
                    }
                }
                if (!showNews) {
                    item { ArtistOverview(artist, state, onRetryIntroduction) }
                } else when {
                    state.newsFailed -> item { ArtistMessage(uiText("관련 뉴스를 불러오지 못했어요.", "Could not load related news."), onLoadNews) }
                    state.newsItems == null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    state.newsItems.isEmpty() -> item { ArtistMessage(uiText("등록된 관련 뉴스가 없어요.", "No related news yet.")) }
                    else -> items(state.newsItems, key = { it.id }) { news ->
                        Surface(
                            onClick = { onOpenNews(news.id) },
                            shape = FeedCardShape, color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(Modifier.fillMaxWidth().padding(ScreenPadding)) {
                                Text(news.title, fontWeight = FontWeight.SemiBold)
                                Text(formatPublishedAt(news.publishedAt), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistHeader(artist: ArtistDetail, favorite: Boolean?, onFavorite: () -> Unit) {
    Surface(shape = FeedCardShape, color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier.fillMaxWidth().padding(ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(CardSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(artist.profileImageUrl, artist.name, Modifier.size(76.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ArtistNames(artist.name, artist.englishName, artist.label)
            }
            if (favorite != null) FavoriteButton(favorite, onFavorite)
        }
    }
}

@Composable
private fun ArtistOverview(artist: ArtistDetail, state: ArtistDetailState, onRetry: () -> Unit) {
    val description = artist.description?.takeIf(String::isNotBlank) ?: state.introduction?.text
    val fields = listOf(
        uiText("소속사", "Agency") to artist.agency,
        uiText("데뷔일", "Debut date") to artist.debutDate,
        uiText("멤버", "Members") to artist.members.joinToString(" · "),
        uiText("소개", "About") to description
    ).filterNot { it.second.isNullOrBlank() }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CardSpacing)) {
        fields.forEach { (label, value) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(value.orEmpty(), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        when {
            state.loadingIntroduction -> LinearProgressIndicator(Modifier.fillMaxWidth())
            state.introductionFailed -> ArtistMessage(uiText("소개를 불러오지 못했어요.", "Could not load the introduction."), onRetry)
            state.introduction != null && artist.description.isNullOrBlank() -> Attribution(state.introduction)
            fields.isEmpty() -> ArtistMessage(uiText("아직 등록된 상세 정보가 없어요.", "No details yet."))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Attribution(introduction: ArtistIntroduction) {
    val handler = LocalUriHandler.current
    var failed by remember { mutableStateOf(false) }
    fun open(url: String) {
        failed = try {
            handler.openUri(url)
            false
        } catch (_: IllegalArgumentException) {
            true
        }
    }
    FlowRow {
        TextButton(onClick = { open(introduction.sourceUrl) }) { Text(uiText("위키백과 원문 및 기여자", "Wikipedia article and contributors")) }
        TextButton(onClick = { open("https://creativecommons.org/licenses/by-sa/4.0/") }) {
            Text("CC BY-SA 4.0")
        }
    }
    if (failed) ArtistMessage(uiText("링크를 열 수 있는 브라우저가 없어요.", "No browser available."))
}

fun formatPublishedAt(isoString: String): String {
    return try {
        isoString.substring(0, 10).replace("-", ".")
    } catch (e: Exception) {
        isoString
    }
}
