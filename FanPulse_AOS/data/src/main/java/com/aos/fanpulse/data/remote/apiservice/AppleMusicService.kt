package com.aos.fanpulse.data.remote.apiservice

import com.aos.fanpulse.data.remote.dto.AppleMusicResponse
import retrofit2.http.GET

interface AppleMusicService {
    @GET("api/v2/kr/music/most-played/50/songs.json")
    suspend fun getKoreaTopTracks(): AppleMusicResponse
}
