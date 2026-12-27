package com.aos.fanpulse.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage

// 사진을 불러오는 동안에도 제목이나 재생 아이콘 뒤에 로고가 겹치지 않게 한다.
private object CoverPlaceholder : Painter() {
    override val intrinsicSize = Size.Unspecified
    private val gradient = Brush.linearGradient(
        listOf(Color(0xFF33205D), Color(0xFF7733A8), Color(0xFFCC377F))
    )

    override fun DrawScope.onDraw() {
        drawRect(gradient)
        val center = Offset(size.width * 0.85f, size.height * 0.22f)
        val unit = size.minDimension
        drawCircle(Color.White.copy(alpha = 0.09f), unit * 0.37f, center)
        repeat(6) { i ->
            drawCircle(
                Color.White.copy(alpha = 0.17f - i * 0.02f),
                unit * (0.46f + 0.12f * i), center,
                style = Stroke(width = unit * 0.008f)
            )
        }
    }
}

@Composable
internal fun MediaArtwork(
    url: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    AsyncImage(
        model = url,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop,
        placeholder = CoverPlaceholder,
        error = CoverPlaceholder,
        fallback = CoverPlaceholder
    )
}
