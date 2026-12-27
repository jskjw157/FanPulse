package com.aos.fanpulse.presentation.community

import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.usecase.ToggleBookmarkUseCase
import com.aos.fanpulse.domain.usecase.CreateCommentUseCase
import com.aos.fanpulse.domain.usecase.DeletePostUseCase
import com.aos.fanpulse.domain.usecase.GetCommentsUseCase
import com.aos.fanpulse.domain.usecase.GetCurrentUserEmailUseCase
import com.aos.fanpulse.domain.usecase.GetCurrentUserIdUseCase
import com.aos.fanpulse.domain.usecase.GetCurrentUserPhotoUrlUseCase
import com.aos.fanpulse.domain.usecase.GetPostDetailUseCase
import com.aos.fanpulse.presentation.common.submissionMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
class CommunityDetailViewModel @Inject constructor(
    private val getUserIdUseCase: GetCurrentUserIdUseCase,
    private val getUserEmailUseCase: GetCurrentUserEmailUseCase,
    private val getUserPhotoUrlUseCase: GetCurrentUserPhotoUrlUseCase,
    private val getPostDetailUseCase: GetPostDetailUseCase,
    private val getCommentsUseCase: GetCommentsUseCase,
    private val createCommentUseCase: CreateCommentUseCase,
    private val toggleBookmarkUseCase: ToggleBookmarkUseCase,
    private val deletePostUseCase: DeletePostUseCase
): ContainerHost<CommunityDetailContract.State, CommunityDetailContract.SideEffect>, ViewModel(){
    override val container : Container<CommunityDetailContract.State, CommunityDetailContract.SideEffect> =
        container(initialState = CommunityDetailContract.State())

    fun loadData(postId: String) = intent {
        val userId = getUserIdUseCase()
        reduce {
            CommunityDetailContract.State(
                isLoading = true,
                userId = userId,
                userEmail = getUserEmailUseCase(),
                userPhotoUrl = getUserPhotoUrlUseCase()
            )
        }

        if (userId.isNullOrBlank()) {
            reduce { CommunityDetailContract.State() }
            postSideEffect(CommunityDetailContract.SideEffect.ShowToast("다시 로그인해 주세요."))
            return@intent
        }
        getPostDetailUseCase(postId, userId)
            .onSuccess { post ->
                if (getUserIdUseCase() != userId) {
                    reduce { CommunityDetailContract.State() }
                    return@intent
                }
                reduce { state.copy(post = post) }
            }
            .onFailure {
                postSideEffect(CommunityDetailContract.SideEffect.ShowToast("게시글을 불러오지 못했습니다."))
            }

        getCommentsUseCase(postId)
            .onSuccess { commentListResponse ->
                reduce { state.copy(comments = commentListResponse.content) }
            }

        reduce { state.copy(isLoading = false) }
    }

    private val saving = java.util.concurrent.atomic.AtomicBoolean()

    fun toggleBookmark() = intent {
        val uid = state.userId?.takeIf { it == getUserIdUseCase() } ?: return@intent
        val postId = state.post?.id ?: return@intent
        if (!saving.compareAndSet(false, true)) return@intent
        try {
            val result = toggleBookmarkUseCase(postId, uid)
            if (uid != getUserIdUseCase() || state.post?.id != postId) return@intent
            result.onSuccess { saved ->
                reduce { state.copy(post = state.post?.copy(isBookmarkedByMe = saved)) }
                postSideEffect(CommunityDetailContract.SideEffect.BookmarkChanged)
            }.onFailure {
                postSideEffect(CommunityDetailContract.SideEffect.ShowToast("북마크 처리에 실패했습니다."))
            }
        } finally {
            saving.set(false)
        }
    }

    fun openMenu() = intent { reduce { state.copy(isMenuExpanded = true) } }
    fun closeMenu() = intent { reduce { state.copy(isMenuExpanded = false) } }
    fun onEditClicked(postId: String) = intent {
        reduce { state.copy(isMenuExpanded = false) }
        postSideEffect(CommunityDetailContract.SideEffect.NavigateToEdit(postId))
    }
    fun onDeleteClicked(postId: String) = intent {
        val userId = state.userId ?: return@intent
        val post = state.post ?: return@intent
        if (state.isLoading || post.id != postId || post.author.id != userId || getUserIdUseCase() != userId) return@intent

        reduce { state.copy(isMenuExpanded = false, isLoading = true) }

        deletePostUseCase(postId, userId)
            .onSuccess {
                reduce { state.copy(isLoading = false) }
                postSideEffect(CommunityDetailContract.SideEffect.ShowToast("게시글이 삭제되었습니다."))
                postSideEffect(CommunityDetailContract.SideEffect.NavigateBack)
            }
            .onFailure { exception ->
                reduce { state.copy(isLoading = false) }
                postSideEffect(CommunityDetailContract.SideEffect.ShowToast("삭제 실패: ${exception.message}"))
            }
    }
    fun updateCommentInput(text: String) = intent {
        reduce { state.copy(commentInput = text) }
    }

    fun submitComment(postId: String) = intent {
        val draft = state.commentInput
        if (state.isLoading || draft.isBlank()) return@intent

        reduce { state.copy(isLoading = true) }

        createCommentUseCase(postId = postId, content = draft).onSuccess { comment ->
            reduce {
                state.copy(
                    commentInput = if (state.commentInput == draft) "" else state.commentInput,
                    comments = if (comment.status == "APPROVED") {
                        listOf(comment) + state.comments.filterNot { it.id == comment.id }
                    } else {
                        state.comments
                    }
                )
            }
            postSideEffect(CommunityDetailContract.SideEffect.ShowToast(comment.submissionMessage()))
        }.onFailure { exception ->
            postSideEffect(CommunityDetailContract.SideEffect.ShowToast("댓글 등록 실패: ${exception.message}"))
        }
        reduce { state.copy(isLoading = false) }
    }
}
