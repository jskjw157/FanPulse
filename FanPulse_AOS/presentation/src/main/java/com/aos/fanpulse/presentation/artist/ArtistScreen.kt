package com.aos.fanpulse.presentation.artist

import com.aos.fanpulse.presentation.ui.theme.uiText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aos.fanpulse.domain.model.Artist
import com.aos.fanpulse.domain.model.ArtistCategory
import com.aos.fanpulse.domain.model.ArtistLabel
import com.aos.fanpulse.presentation.common.CardSpacing
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.FeedCardShape
import com.aos.fanpulse.presentation.common.ProfileAvatar
import com.aos.fanpulse.presentation.common.ScreenPadding
import com.aos.fanpulse.presentation.favorites.FavoriteButton
import com.aos.fanpulse.presentation.favorites.FavoritesViewModel
import org.orbitmvi.orbit.compose.collectAsState

internal val ArtistCategory.title: String
    @Composable get() = when (this) {
        ArtistCategory.BOY_GROUP -> uiText("보이그룹", "Boy groups")
        ArtistCategory.GIRL_GROUP -> uiText("걸그룹", "Girl groups")
        ArtistCategory.SOLO -> uiText("솔로", "Solo")
        ArtistCategory.LABEL -> uiText("레이블", "Labels")
    }

@Composable
fun ArtistScreen(
    viewModel: ArtistViewModel = hiltViewModel(),
    goSearchScreen: () -> Unit = {},
    goNotificationScreen: () -> Unit = {},
    goArtistDetail: (String) -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val favorites: FavoritesViewModel = hiltViewModel()
    val favoriteIds by favorites.ids.collectAsState()
    val failed by favorites.failed.collectAsState()
    val state by viewModel.collectAsState()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        CommonTopAppBar(
            isActiveLeftBack = true, onLeftBack = onBackClick,
            isActiveCenterTextTitle = true, centerTextTitle = uiText("아티스트", "Artists"),
            isActiveRightSearch = true, onRightSearch = goSearchScreen,
            isActiveRightNotification = true, onRightNotification = goNotificationScreen
        )
        if (failed) ArtistMessage(uiText("즐겨찾기를 확인하지 못했어요.", "Could not load favorites."), favorites::load)
        ArtistList(state, { viewModel.getArtists() }, goArtistDetail, favoriteIds, favorites::toggle)
    }
}

@Composable
internal fun ArtistList(
    state: ArtistContract.ArtistState,
    onRetry: () -> Unit,
    onOpen: (String) -> Unit,
    favoriteIds: Set<String>? = null,
    onFavorite: (String) -> Unit = {}
) {
    var category by rememberSaveable { mutableStateOf<ArtistCategory?>(null) }
    val visible = remember(state.artists, category) {
        state.artists.filter { category == null || it.label?.category == category }
    }
    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        state.errorMessage != null -> ArtistMessage(state.errorMessage, onRetry)
        else -> {
            LazyRow(
                contentPadding = PaddingValues(horizontal = ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf(null) + ArtistCategory.entries) { choice ->
                    FilterChip(
                        selected = choice == category,
                        onClick = { category = choice },
                        label = { Text(choice?.title ?: uiText("전체", "All")) }
                    )
                }
            }
            if (visible.isEmpty()) {
                ArtistMessage(uiText("표시할 아티스트가 없어요.", "No matching artists."))
            } else key(category) {
                LazyColumn(
                    contentPadding = PaddingValues(ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(CardSpacing)
                ) {
                    items(visible, key = { it.id }) { artist ->
                        ArtistItem(artist, onOpen, favoriteIds?.contains(artist.id), onFavorite)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistItem(
    artist: Artist, onOpen: (String) -> Unit,
    favorite: Boolean?, onFavorite: (String) -> Unit
) {
    Surface(
        onClick = { onOpen(artist.id) },
        shape = FeedCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(CardSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(artist.profileImageUrl, artist.name, Modifier.size(52.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ArtistNames(artist.name, artist.englishName, artist.label)
                artist.agency?.takeIf(String::isNotBlank)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (favorite != null) FavoriteButton(favorite) { onFavorite(artist.id) }
        }
    }
}

@Composable
internal fun ArtistNames(name: String, englishName: String?, label: ArtistLabel?) {
    Text(name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface)
    val subtitle = listOfNotNull(label?.koreanName, englishName, label?.category?.title)
        .filter { it.isNotBlank() && !it.equals(name, ignoreCase = true) }.distinct().joinToString(" · ")
    if (subtitle.isNotEmpty()) {
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun ArtistMessage(message: String, onRetry: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (onRetry != null) TextButton(onClick = onRetry) { Text(uiText("다시 시도", "Retry")) }
    }
}
