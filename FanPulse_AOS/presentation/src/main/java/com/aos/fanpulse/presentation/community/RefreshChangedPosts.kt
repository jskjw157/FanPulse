package com.aos.fanpulse.presentation.community

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

@Composable
internal fun RefreshChangedPosts(revision: Int, refresh: () -> Unit) {
    var seen by rememberSaveable { mutableIntStateOf(revision) }
    LaunchedEffect(revision) {
        if (revision != seen) {
            seen = revision
            refresh()
        }
    }
}
