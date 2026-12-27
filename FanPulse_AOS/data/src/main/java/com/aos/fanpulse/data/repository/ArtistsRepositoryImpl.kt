package com.aos.fanpulse.data.repository

import com.aos.fanpulse.data.mapper.artistEntry
import com.aos.fanpulse.data.mapper.toDomain
import com.aos.fanpulse.data.remote.apiservice.ArtistsApiService
import com.aos.fanpulse.data.remote.apiservice.WikipediaService
import com.aos.fanpulse.domain.model.ArtistDetail
import com.aos.fanpulse.domain.model.ArtistIntroduction
import com.aos.fanpulse.domain.model.ArtistListResponse
import com.aos.fanpulse.domain.model.BaseResponse
import com.aos.fanpulse.domain.repository.ArtistsRepository
import javax.inject.Inject

class ArtistsRepositoryImpl @Inject constructor(
    private val apiService: ArtistsApiService,
    private val wikipedia: WikipediaService
) : ArtistsRepository {
    override suspend fun getPublicIntroduction(name: String): ArtistIntroduction? {
        val entry = artistEntry(name) ?: return null
        val title = entry.title ?: return null
        val summary = wikipedia.summary(title)
        if (summary.type != "standard" || summary.entityId != entry.entityId) return null
        val text = summary.extract?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return ArtistIntroduction(text, "https://ko.wikipedia.org/wiki/$title")
    }

    /**
     * 아티스트 목록 조회 (개별 파라미터 사용)
     * @param activeOnly 활동 중인 아티스트만 조회 여부 (기본값 true)
     * @param page 페이지 번호 (기본값 0)
     * @param size 한 페이지당 개수 (기본값 20)
     * @param sortBy 정렬 기준 (기본값 name)
     * @param sortDir 정렬 방향 (기본값 asc)
     */
    override suspend fun getArtists(
        activeOnly: Boolean,
        page: Int,
        size: Int,
        sortBy: String,
        sortDir: String
    ): BaseResponse<ArtistListResponse> {
        val dtoResponse = apiService.getArtists(
            activeOnly = activeOnly,
            page = page,
            size = size,
            sortBy = sortBy,
            sortDir = sortDir
        )
        return BaseResponse(
            success = dtoResponse.success,
            data = dtoResponse.data.toDomain()
        )
    }

    /**
     * 아티스트 목록 조회 (Map을 사용한 동적 필터링)
     * @param options 다양한 쿼리 파라미터를 담은 Map
     */
    override suspend fun getArtists(
        options: Map<String, String>
    ): BaseResponse<ArtistListResponse> {
        val dtoResponse = apiService.getArtists(options)
        return BaseResponse(
            success = dtoResponse.success,
            data = dtoResponse.data.toDomain()
        )
    }

    /**
     * 특정 아티스트 상세 정보 조회
     * @param artistId UUID 형태의 아티스트 아이디
     */
    override suspend fun getArtistDetail(
        artistId: String
    ): BaseResponse<ArtistDetail> {
        val dtoResponse = apiService.getArtistDetail(artistId)

        return BaseResponse(
            success = dtoResponse.success,
            data = dtoResponse.data.toDomain()
        )
    }

    /**
     * 아티스트 이름으로 검색
     * @param query 검색어 (예: 아티스트 이름)
     * @param page 페이지 번호 (기본값 0)
     * @param size 페이지 크기 (기본값 20)
     */
    override suspend fun searchArtists(
        query: String,
        page: Int,
        size: Int
    ): BaseResponse<ArtistListResponse> {
        val dtoResponse = apiService.searchArtists(
            query = query,
            page = page,
            size = size
        )

        return BaseResponse(
            success = dtoResponse.success,
            data = dtoResponse.data.toDomain()
        )
    }
}