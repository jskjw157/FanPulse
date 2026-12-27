package com.aos.fanpulse.presentation.news

import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.repository.CommentsUnavailableException
import com.aos.fanpulse.domain.usecase.CreateCommentUseCase
import com.aos.fanpulse.domain.usecase.GetNewsDetailUseCase
import com.aos.fanpulse.domain.usecase.GetNewsListUseCase
import com.aos.fanpulse.domain.usecase.GetCommentsUseCase
import com.aos.fanpulse.presentation.common.submissionMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
class NewsDetailViewModel @Inject constructor(
    private val getNewsDetailUseCase: GetNewsDetailUseCase,
    private val getNewsListUseCase: GetNewsListUseCase,
    private val getCommentsUseCase: GetCommentsUseCase,
    private val createCommentUseCase: CreateCommentUseCase,
): ContainerHost<NewsDetailContract.NewsDetailState, NewsDetailContract.SideEffect>, ViewModel(){
    override val container: Container<NewsDetailContract.NewsDetailState, NewsDetailContract.SideEffect> =
        container(
            initialState = NewsDetailContract.NewsDetailState()
        )

    fun getNewsDetail(newsId: String) = intent {
        reduce { state.copy(isLoading = true, errorMessage = null, commentsUnavailable = false) }

        val news = getNewsDetailUseCase(newsId).getOrNull()
        if (news == null) {
            reduce {
                state.copy(
                    isLoading = false,
                    newsDetail = null,
                    relatedNewsItem = emptyList(),
                    commentsItem = emptyList(),
                    errorMessage = "뉴스 상세 정보를 불러오지 못했습니다."
                )
            }
            return@intent
        }

        reduce {
            state.copy(isLoading = false, newsDetail = news, isLoadingComments = true, commentsItem = emptyList())
        }
        val comments = getCommentsUseCase(newsId)
        val unavailable = comments.exceptionOrNull() is CommentsUnavailableException
        reduce {
            state.copy(
                isLoadingComments = false,
                commentsUnavailable = unavailable,
                commentsItem = comments.getOrNull()?.content.orEmpty()
            )
        }
        if (comments.isFailure && !unavailable) {
            postSideEffect(NewsDetailContract.SideEffect.ShowToast("댓글을 불러오지 못했습니다."))
        }
        val related = getNewsListUseCase(news.artistId).getOrNull()?.content.orEmpty()
        reduce { state.copy(relatedNewsItem = related) }
    }

    fun updateCommentInput(text: String) = intent {
        reduce { state.copy(commentInput = text) }
    }

    fun submitComment(newsId: String) = intent {
        val draft = state.commentInput
        if (state.isLoading || state.isLoadingComments || state.commentsUnavailable ||
            state.isSubmittingComment || draft.isBlank()
        ) return@intent

        reduce { state.copy(isSubmittingComment = true) }

        createCommentUseCase(postId = newsId, content = draft).onSuccess { comment ->
            reduce {
                state.copy(
                    commentInput = if (state.commentInput == draft) "" else state.commentInput,
                    commentsItem = if (comment.status == "APPROVED") {
                        listOf(comment) + state.commentsItem.filterNot { it.id == comment.id }
                    } else {
                        state.commentsItem
                    }
                )
            }
            postSideEffect(NewsDetailContract.SideEffect.ShowToast(comment.submissionMessage()))
        }.onFailure { exception ->
            if (exception is CommentsUnavailableException) {
                reduce { state.copy(commentsUnavailable = true) }
            } else {
                postSideEffect(NewsDetailContract.SideEffect.ShowToast("댓글 등록에 실패했습니다. 다시 시도해 주세요."))
            }
        }
        reduce { state.copy(isSubmittingComment = false) }
    }
}
