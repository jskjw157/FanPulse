package com.aos.fanpulse.domain.usecase

import com.aos.fanpulse.domain.model.ChartTrack
import com.aos.fanpulse.domain.repository.MusicRepository
import javax.inject.Inject

class GetKoreaTopTracksUseCase @Inject constructor(
    private val repository: MusicRepository
) {
    suspend operator fun invoke(limit: Int = 50): Result<List<ChartTrack>> =
        repository.getKoreaTopTracks().map { it.take(limit.coerceIn(1, 50)) }
}
