package com.aos.fanpulse.data.repository

import com.aos.fanpulse.data.mapper.toChartTracks
import com.aos.fanpulse.data.remote.apiservice.AppleMusicService
import com.aos.fanpulse.domain.model.ChartTrack
import com.aos.fanpulse.domain.repository.MusicRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

class MusicRepositoryImpl @Inject constructor(
    private val service: AppleMusicService
) : MusicRepository {
    private val mutex = Mutex()
    private var cachedTracks: List<ChartTrack> = emptyList()
    private var expiresAt = TimeSource.Monotonic.markNow()

    // Both the home preview and the full chart use the same ordered feed.
    override suspend fun getKoreaTopTracks(): Result<List<ChartTrack>> = mutex.withLock {
        if (cachedTracks.isNotEmpty() && expiresAt.hasNotPassedNow()) {
            return@withLock Result.success(cachedTracks)
        }
        try {
            val tracks = service.getKoreaTopTracks().toChartTracks()
            cachedTracks = tracks
            expiresAt = TimeSource.Monotonic.markNow() + 5.minutes
            Result.success(tracks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
