package com.aos.fanpulse.data.repository

import com.aos.fanpulse.data.mapper.toData
import com.aos.fanpulse.data.mapper.toDomain
import com.aos.fanpulse.domain.model.Comment
import com.aos.fanpulse.domain.model.CommentListResponse
import com.aos.fanpulse.domain.model.CommentRequest
import com.aos.fanpulse.data.remote.apiservice.CommentsApiService
import com.aos.fanpulse.domain.repository.CommentsRepository
import com.aos.fanpulse.domain.repository.CommentsUnavailableException
import retrofit2.HttpException
import javax.inject.Inject

class CommentsRepositoryImpl @Inject constructor(
    private val apiService: CommentsApiService
) : CommentsRepository {
    /**
     * 특정 게시글의 댓글 목록 조회
     * @param postId 대상 게시글 ID
     * @param page 페이지 번호 (기본값 0)
     * @param size 한 페이지당 개수 (기본값 20)
     */
    override suspend fun getComments(
        postId: String,
        page: Int,
        size: Int
    ): CommentListResponse {
        val response = apiService.getComments(
            postId = postId,
            page = page,
            size = size
        )

        if (response.isSuccessful) {
            return response.body()?.toDomain() ?: error("댓글 목록 응답이 비어 있습니다.")
        } else {
            if (response.code() == 404) throw CommentsUnavailableException()
            throw HttpException(response)
        }
    }

    /**
     * 새 댓글 또는 답글 작성
     * @param request 댓글 작성에 필요한 데이터 (게시글 ID, 내용 등)
     */
    override suspend fun createComment(
        request: CommentRequest
    ): Comment {
        val response = apiService.createComment(request.toData())

        if (response.isSuccessful) {
            return response.body()?.toDomain() ?: throw Exception("Comment Creation Failed")
        } else {
            if (response.code() == 404) throw CommentsUnavailableException()
            throw HttpException(response)
        }
    }
}
