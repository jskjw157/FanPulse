package com.aos.fanpulse.data.remote.dto

data class AppleMusicResponse(val feed: AppleMusicFeed?)

data class AppleMusicFeed(val results: List<AppleMusicSong?>?)

data class AppleMusicSong(
    val name: String?,
    val artistName: String?,
    val artworkUrl100: String?
)
