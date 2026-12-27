package com.aos.fanpulse.domain.usecase

import com.aos.fanpulse.domain.model.ArtistDetail
import com.aos.fanpulse.domain.model.ArtistIntroduction
import com.aos.fanpulse.domain.repository.ArtistsRepository
import javax.inject.Inject

class GetArtistDetailUseCase @Inject constructor(
    private val artistsRepository: ArtistsRepository
) {
    suspend operator fun invoke(
        artistId: String
    ) = artistsRepository.getArtistDetail(artistId)

    suspend fun introductionFor(artist: ArtistDetail): ArtistIntroduction? {
        if (!artist.description.isNullOrBlank()) return null
        return artistsRepository.getPublicIntroduction(artist.name)
    }
}