package com.aos.fanpulse.domain.repository

import com.aos.fanpulse.domain.model.ChartTrack

interface MusicRepository {
    suspend fun getKoreaTopTracks(): Result<List<ChartTrack>>
}
