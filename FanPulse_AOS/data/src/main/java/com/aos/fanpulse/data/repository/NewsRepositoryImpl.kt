package com.aos.fanpulse.data.repository

import com.aos.fanpulse.data.mapper.toDomain
import com.aos.fanpulse.data.remote.apiservice.NewsApiService
import com.aos.fanpulse.data.remote.dto.BaseResponse as ApiResponse
import com.aos.fanpulse.domain.model.BaseResponse
import com.aos.fanpulse.domain.model.NewsDetail
import com.aos.fanpulse.domain.model.NewsListResponse
import com.aos.fanpulse.domain.repository.NewsRepository
import retrofit2.HttpException
import retrofit2.Response
import javax.inject.Inject

class NewsRepositoryImpl @Inject constructor(
    private val apiService: NewsApiService
) : NewsRepository {
    /**
     * 아티스트 관련 뉴스/활동 목록 조회
     */
    override suspend fun getNewsList(
        artistId: String?,
        category: String?,
        page: Int,
        size: Int,
        sortBy: String,
        sortDir: String
    ): NewsListResponse {
        val response = apiService.getNewsList(
            artistId = artistId,
            category = category,
            page = page,
            size = size,
            sortBy = sortBy,
            sortDir = sortDir
        )

        return response.requireNewsData().toDomain()
    }

    /**
     * 특정 뉴스 상세 정보 조회
     * @param newsId 조회할 뉴스의 UUID
     */
    override suspend fun getNewsDetail(newsId: String): NewsDetail {
        val response = apiService.getNewsDetail(newsId)
        if (response.success) {
            return response.data.toDomain()
        } else {
            throw Exception("서버 응답 실패")
        }
    }

    /**
     * 뉴스 검색 (제목 또는 내용)
     */
    override suspend fun searchNews(
        query: String,
        page: Int,
        size: Int
    ): NewsListResponse {
        val response = apiService.searchNews(
            query = query,
            page = page,
            size = size
        )

        return response.requireNewsData().toDomain()
    }

    override suspend fun getLatestNews(limit: Int): BaseResponse<List<NewsDetail>> {
        val articles = apiService.getLatestNews(limit).requireNewsData()
        return BaseResponse(success = true, data = articles.map { it.toDomain() })
    }

    private fun <T : Any> Response<ApiResponse<T?>>.requireNewsData(): T {
        if (!isSuccessful) throw HttpException(this)
        val response = checkNotNull(body()) { "뉴스 응답이 비어 있습니다." }
        check(response.success) { "뉴스 조회에 실패했습니다." }
        return checkNotNull(response.data) { "뉴스 응답에 데이터가 없습니다." }
    }
}
