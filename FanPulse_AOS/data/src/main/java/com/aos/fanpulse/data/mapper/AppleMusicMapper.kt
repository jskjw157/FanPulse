package com.aos.fanpulse.data.mapper

import com.aos.fanpulse.data.remote.dto.AppleMusicResponse
import com.aos.fanpulse.domain.model.ChartTrack
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal fun AppleMusicResponse.toChartTracks(): List<ChartTrack> {
    val songs = checkNotNull(feed?.results) { "Apple Music 인기곡 목록이 없습니다." }
    val tracks = songs.mapIndexedNotNull { index, song ->
        val title = song?.name?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapIndexedNotNull null
        val artist = song.artistName?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapIndexedNotNull null
        val artwork = song.artworkUrl100?.toHttpUrlOrNull()
            ?.takeIf { it.isHttps && it.host.endsWith(".mzstatic.com") }
        ChartTrack(index + 1, title, artist, artwork?.toString())
    }
    check(songs.isEmpty() || tracks.isNotEmpty()) { "Apple Music 인기곡 정보를 읽을 수 없습니다." }
    return tracks
}
