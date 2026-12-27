package com.aos.fanpulse.domain.usecase

import com.aos.fanpulse.domain.model.Artist
import com.aos.fanpulse.domain.model.ArtistListResponse
import com.aos.fanpulse.domain.model.BaseResponse
import com.aos.fanpulse.domain.repository.ArtistsRepository
import javax.inject.Inject
import kotlinx.coroutines.CancellationException

class GetArtistUseCase @Inject constructor(
    private val artistsRepository: ArtistsRepository
) {
    suspend fun allActive(): Result<List<Artist>> = try {
        val artists = linkedMapOf<String, Artist>()
        var page = 0
        do {
            val response = artistsRepository.getArtists(page = page, size = 100)
            check(response.success)
            val data = response.data
            val before = artists.size
            data.content.forEach { artists[it.id] = it }
            page++
            if (page >= data.totalPages) break
            check(artists.size > before) { "아티스트 페이지가 반복됩니다." }
        } while (true)
        Result.success(artists.values.toList())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend operator fun invoke(
        activeOnly: Boolean = true,
        page: Int = 0,
        size: Int = 20,
        sortBy: String = "name",
        sortDir: String = "asc"
    ): Result<BaseResponse<ArtistListResponse>> = runCatching {

        artistsRepository.getArtists(
            activeOnly = activeOnly,
            page = page,
            size = size,
            sortBy = sortBy,
            sortDir = sortDir
        )
    }
}