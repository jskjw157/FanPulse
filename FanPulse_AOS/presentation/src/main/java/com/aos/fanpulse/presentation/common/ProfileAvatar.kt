package com.aos.fanpulse.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import coil.compose.AsyncImage
import com.aos.fanpulse.presentation.R

@Composable
internal fun ProfileAvatar(photoUrl: String?, name: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.clip(CircleShape).background(colors.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (photoUrl.isNullOrBlank()) {
            val initial = name.trim().takeIf { it.isNotEmpty() }?.let {
                it.substring(0, it.offsetByCodePoints(0, 1))
            }
            Text(initial ?: "F", fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
        } else {
            AsyncImage(
                model = photoUrl, contentDescription = null,
                placeholder = painterResource(R.drawable.default_user),
                error = painterResource(R.drawable.default_user),
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
            )
        }
    }
}
