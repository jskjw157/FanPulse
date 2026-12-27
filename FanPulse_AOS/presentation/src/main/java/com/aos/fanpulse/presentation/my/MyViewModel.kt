package com.aos.fanpulse.presentation.my

import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.model.withCurrentAuthor
import com.aos.fanpulse.domain.usecase.GetCurrentUserEmailUseCase
import com.aos.fanpulse.domain.usecase.GetCurrentUserIdUseCase
import com.aos.fanpulse.domain.usecase.GetCurrentUserPhotoUrlUseCase
import com.aos.fanpulse.domain.usecase.GetMyProfileUseCase
import com.aos.fanpulse.domain.usecase.GetPostsUseCase
import com.aos.fanpulse.domain.usecase.ToggleBookmarkUseCase
import com.aos.fanpulse.domain.usecase.ToggleLikeUseCase
import com.aos.fanpulse.domain.usecase.UpdateProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container

@HiltViewModel
class MyViewModel @Inject constructor(
    private val getUserIdUseCase: GetCurrentUserIdUseCase,
    private val getUserEmailUseCase: GetCurrentUserEmailUseCase,
    private val getUserPhotoUrlUseCase: GetCurrentUserPhotoUrlUseCase,
    private val getMyProfileUseCase: GetMyProfileUseCase,
    private val getPostsUseCase: GetPostsUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase,
    private val toggleLikeUseCase: ToggleLikeUseCase,
    private val toggleBookmarkUseCase: ToggleBookmarkUseCase,
): ContainerHost<MyContract.State, MyContract.SideEffect>, ViewModel() {
    override val container: Container<MyContract.State, MyContract.SideEffect> =
        container(initialState = MyContract.State(isLoading = true))

    fun initMyData(includePosts: Boolean = true) = intent {
        val uid = getUserIdUseCase()
        if (uid.isNullOrBlank()) {
            reduce { MyContract.State() }
            postSideEffect(MyContract.SideEffect.ShowToast("다시 로그인해 주세요."))
            return@intent
        }
        reduce {
            if (state.userId == uid) state.copy(isLoading = true, error = null)
            else MyContract.State(isLoading = true, userId = uid)
        }
        val (profile, posts) = coroutineScope {
            val profileRequest = async { getMyProfileUseCase(uid).getOrNull() }
            val postsRequest = async {
                if (includePosts) getPostsUseCase.mine(uid) else Result.success(emptyList())
            }
            profileRequest.await() to postsRequest.await()
        }
        val email = getUserEmailUseCase()
        val photo = getUserPhotoUrlUseCase()
        if (uid != getUserIdUseCase()) {
            reduce { if (state.userId == uid) MyContract.State() else state }
            return@intent
        }
        reduce {
            MyContract.State(
                userId = uid,
                userNickname = profile?.username,
                userCreatedAt = profile?.createdAt,
                userEmail = email,
                userPhotoUrl = photo,
                posts = posts.getOrDefault(emptyList()).map {
                    it.withCurrentAuthor(uid, profile?.username, photo)
                },
                error = posts.exceptionOrNull()
            )
        }
        if (profile == null) {
            postSideEffect(MyContract.SideEffect.ShowToast("프로필을 확인할 수 없습니다. 로그인 상태를 확인해 주세요."))
        }
    }

    fun updateProfile(nickname: String) = intent {
        val uid = state.userId ?: return@intent
        if (state.isLoading || uid != getUserIdUseCase() || state.userNickname == null) return@intent
        reduce { state.copy(isLoading = true) }
        updateProfileUseCase(nickname = nickname, bio = null)
            .onSuccess { update ->
                if (uid != getUserIdUseCase() || !update.email.equals(state.userEmail, ignoreCase = true)) {
                    reduce { MyContract.State() }
                    postSideEffect(MyContract.SideEffect.ShowToast("계정 정보를 다시 확인해 주세요."))
                    return@intent
                }
                reduce {
                    state.copy(
                        isLoading = false,
                        userNickname = update.username,
                        posts = state.posts.map { it.withCurrentAuthor(uid, update.username, state.userPhotoUrl) }
                    )
                }
                postSideEffect(MyContract.SideEffect.NavigateBack)
            }
            .onFailure {
                reduce { state.copy(isLoading = false) }
                postSideEffect(MyContract.SideEffect.ShowToast("닉네임을 변경하지 못했습니다."))
            }
    }

    fun toggleLike(postId: String) = intent {
        val myId = state.userId?.takeIf { it == getUserIdUseCase() } ?: return@intent
        val previousPosts = state.posts
        val updatedPosts = previousPosts.map { post ->
            if (post.id == postId) {
                post.copy(
                    isLikedByMe = !post.isLikedByMe,
                    likeCount = post.likeCount + if (post.isLikedByMe) -1 else 1
                )
            } else {
                post
            }
        }

        reduce { state.copy(posts = updatedPosts) }

        toggleLikeUseCase(postId, myId).onFailure { exception ->
            reduce {
                if (state.userId == myId && state.posts === updatedPosts) state.copy(posts = previousPosts)
                else state
            }
            postSideEffect(
                MyContract.SideEffect.ShowToast(
                    message = exception.message ?: "좋아요 처리에 실패했습니다."
                )
            )
        }
    }

    private val pendingBookmarks = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    fun toggleBookmark(postId: String) = intent {
        val uid = state.userId?.takeIf { it == getUserIdUseCase() } ?: return@intent
        if (state.posts.none { it.id == postId } || !pendingBookmarks.add(postId)) return@intent
        try {
            val result = toggleBookmarkUseCase(postId, uid)
            if (state.userId != uid || getUserIdUseCase() != uid) return@intent
            result.onSuccess { saved ->
                reduce {
                    state.copy(posts = state.posts.map {
                        if (it.id == postId) it.copy(isBookmarkedByMe = saved) else it
                    })
                }
                postSideEffect(MyContract.SideEffect.BookmarkChanged)
            }.onFailure {
                postSideEffect(MyContract.SideEffect.ShowToast("북마크 처리에 실패했습니다."))
            }
        } finally {
            pendingBookmarks.remove(postId)
        }
    }
    fun goSettingScreen() = intent {
        postSideEffect(MyContract.SideEffect.NavigateSetting)
    }
}