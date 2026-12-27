package com.aos.fanpulse.presentation.chart

import com.aos.fanpulse.presentation.ui.theme.uiText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil.compose.AsyncImage
import com.aos.fanpulse.domain.model.ChartTrack
import com.aos.fanpulse.presentation.R
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.FeedCardShape
import com.aos.fanpulse.presentation.common.ScreenPadding
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun ChartScreen(
    viewModel: ChartViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {},
) {

    val state by viewModel.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {

        CommonTopAppBar(
            isActiveLeftBack = true,
            onLeftBack = { onBackClick() },
            isActiveCenterTextTitle = true,
            centerTextTitle = uiText("한국 인기 차트", "Top charts in Korea"),
        )

        // Songs List
        LazyColumn(
            contentPadding = PaddingValues(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    "Apple Music · TOP 50",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
            when {
                state.isLoading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.errorMessage != null -> item {
                    Column {
                        Text(state.errorMessage.orEmpty())
                        TextButton(onClick = { viewModel.getChartItems() }) { Text(uiText("다시 시도", "Retry")) }
                    }
                }
                state.chartTracks.isEmpty() -> item {
                    Text(uiText("표시할 차트가 없습니다.", "No charts available."))
                }
            }
            items(state.chartTracks, key = { it.rank }) { track ->
                ChartSongItem(track)
            }
        }
    }
}

@Composable
internal fun ChartSongItem(song: ChartTrack, modifier: Modifier = Modifier) {
    val placeholder = painterResource(R.drawable.fanpulse_placeholder)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, FeedCardShape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = song.rank.toString(),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (song.rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(24.dp)
        )
        Spacer(Modifier.width(12.dp))
        AsyncImage(
            model = song.imageUrl,
            contentDescription = null,
            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)),
            placeholder = placeholder,
            error = placeholder,
            fallback = placeholder,
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = song.artistName,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// Preview
@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun ChartScreenPreview() {
    ChartScreen()
}
