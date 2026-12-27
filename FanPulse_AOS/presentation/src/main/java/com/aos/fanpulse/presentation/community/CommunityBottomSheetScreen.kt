package com.aos.fanpulse.presentation.community

import com.aos.fanpulse.presentation.ui.theme.uiText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aos.fanpulse.domain.model.Artist
import com.aos.fanpulse.presentation.R
import com.aos.fanpulse.presentation.common.ProfileAvatar
import com.aos.fanpulse.presentation.common.ScreenPadding
import org.orbitmvi.orbit.compose.collectAsState
import com.aos.fanpulse.presentation.common.CommonTopAppBar

@Composable
fun CommunityBottomSheetScreen(
    viewModel: CommunityViewModel = hiltViewModel(),
    setShowModal: (Boolean) -> Unit
) {

    val state by viewModel.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.fetchArtists()
    }

    var searchQuery by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable { setShowModal(false) }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f)
                .align(Alignment.BottomCenter)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column {
                CommonTopAppBar(
                    isActiveLeftTextTitle = true, leftTextTitle = uiText("아티스트 선택", "Select artist"),
                    isActiveRightClose = true, onRightClose = { setShowModal(false) },
                    applyTopInset = false
                )

                val textColor = MaterialTheme.colorScheme.onSurface
                val hintColor = MaterialTheme.colorScheme.onSurfaceVariant
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ScreenPadding),
                    placeholder = { Text(uiText("아티스트 검색...", "Find an artist…"), fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.icon_search),
                            contentDescription = null,
                        )
                    },
                    shape = RoundedCornerShape(100.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        focusedPlaceholderColor = hintColor,
                        unfocusedPlaceholderColor = hintColor,
                        focusedLeadingIconColor = hintColor,
                        unfocusedLeadingIconColor = hintColor,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,      // 커서가 깜빡일 때(포커스) 배경색
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh     // 평상시(언포커스) 배경색
                    ),
                    singleLine = true
                )

                val allLabel = uiText("전체", "All")
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(
                        start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.artists.filter {
                        it.name.contains(searchQuery, ignoreCase = true) ||
                            (it.name == "ALL" && allLabel.contains(searchQuery, ignoreCase = true))
                    }) { artist ->
                        ArtistCard(
                            artist = artist,
                            isSelected = state.selectedArtist?.name == artist.name,
                            onClick = {
                                viewModel.updateSelectedArtist(it)
                                setShowModal(false)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArtistCard(
    artist: Artist,
    isSelected: Boolean,
    onClick: (Artist) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clickable(onClick = { onClick(artist) }),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            2.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                ProfileAvatar(artist.profileImageUrl, artist.name, Modifier.size(42.dp))
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (artist.name == "ALL") uiText("전체", "All") else artist.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}
@Preview(showBackground = true)
@Composable
fun CommunityBottomSheetPreview() {
    CommunityBottomSheetScreen(setShowModal = {})
}