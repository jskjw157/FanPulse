package com.aos.fanpulse.presentation.favorites

import com.aos.fanpulse.presentation.ui.theme.uiText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aos.fanpulse.presentation.artist.ArtistList
import com.aos.fanpulse.presentation.artist.ArtistMessage
import com.aos.fanpulse.presentation.artist.ArtistViewModel
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.ScreenPadding
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun FavoritesScreen(
    onBackClick: () -> Unit,
    openArtist: (String) -> Unit,
    browse: () -> Unit,
    artists: ArtistViewModel = hiltViewModel(),
    favorites: FavoritesViewModel = hiltViewModel()
) {
    val state by artists.collectAsState()
    val ids by favorites.ids.collectAsState()
    val failed by favorites.failed.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    val selected = state.artists.filter { it.id in ids.orEmpty() }
    val visible = selected.filter { artist ->
        listOfNotNull(artist.name, artist.englishName, artist.label?.koreanName)
            .any { it.contains(query.trim(), ignoreCase = true) }
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        CommonTopAppBar(
            isActiveLeftBack = true, onLeftBack = onBackClick,
            isActiveCenterTextTitle = true, centerTextTitle = uiText("즐겨찾기", "Favorites")
        )
        when {
            failed -> ArtistMessage(uiText("즐겨찾기를 확인하지 못했어요.", "Could not load favorites."), favorites::load)
            state.isLoading || ids == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.errorMessage != null -> ArtistMessage(state.errorMessage.orEmpty()) { artists.getArtists() }
            selected.isEmpty() -> Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(uiText("아티스트 옆 하트를 눌러 즐겨찾기에 추가하세요.", "Tap the heart next to an artist to add a favorite."))
                Button(onClick = browse) { Text(uiText("아티스트 둘러보기", "Browse artists")) }
            }
            else -> {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    label = { Text(uiText("즐겨찾기 검색", "Search favorites")) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 8.dp)
                )
                Text(uiText("이 기기에 저장된 아티스트 ${selected.size}팀", "Favorites on this device · ${selected.size}"), Modifier.padding(horizontal = ScreenPadding, vertical = 6.dp),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ArtistList(state.copy(artists = visible), { artists.getArtists() }, openArtist, ids, favorites::toggle)
            }
        }
    }
}

@Composable
internal fun FavoriteButton(selected: Boolean, onClick: () -> Unit) {
    IconToggleButton(checked = selected, onCheckedChange = { onClick() }) {
        Icon(
            if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (selected) uiText("즐겨찾기 해제", "Remove from favorites") else uiText("즐겨찾기 추가", "Add to favorites"),
            tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
