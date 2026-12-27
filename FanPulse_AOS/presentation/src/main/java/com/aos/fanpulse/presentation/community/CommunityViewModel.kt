package com.aos.fanpulse.presentation.community

import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.model.Artist
import com.aos.fanpulse.domain.usecase.GetArtistUseCase
import com.aos.fanpulse.domain.usecase.GetCurrentUserEmailUseCase
import com.aos.fanpulse.domain.usecase.GetCurrentUserIdUseCase
import com.aos.fanpulse.domain.usecase.GetCurrentUserPhotoUrlUseCase
import com.aos.fanpulse.domain.usecase.GetPostsUseCase
import com.aos.fanpulse.domain.usecase.ToggleBookmarkUseCase
import com.aos.fanpulse.domain.usecase.ToggleLikeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container

@HiltViewModel
class CommunityViewModel @Inject constructor(
    private val getUserIdUseCase: GetCurrentUserIdUseCase,
    private val getUserEmailUseCase: GetCurrentUserEmailUseCase,
    private val getUserPhotoUrlUseCase: GetCurrentUserPhotoUrlUseCase,
    private val getArtistUseCase: GetArtistUseCase,
    private val getPostsUseCase: GetPostsUseCase,
    private val toggleLikeUseCase: ToggleLikeUseCase,
    private val toggleBookmarkUseCase: ToggleBookmarkUseCase,
): ContainerHost<CommunityContract.State, CommunityContract.SideEffect>, ViewModel() {
    override val container: Container<CommunityContract.State, CommunityContract.SideEffect> =
        container(initialState = CommunityContract.State()) {
            initData()
        }

    fun initData() = intent {
        reduce { state.copy(isLoading = true) }
        val userId = getUserIdUseCase()
        val userEmail = getUserEmailUseCase()
        val userPhotoUrl = getUserPhotoUrlUseCase()

        reduce {
            state.copy(
                userId = userId,
                userEmail = userEmail,
                userPhotoUrl = userPhotoUrl
            )
        }
        fetchArtists()
        loadPosts()
    }

    fun fetchArtists() = intent {
        val response = getArtistUseCase.allActive()
        if (response.isSuccess) {
            val artistList = response.getOrThrow()

            val allArtist = Artist(
                id = 0.toString(),
                name = "ALL",
                englishName = "ALL",
                agency = "",
                profileImageUrl = "",
                isGroup = false
            )

            val finalArtistList = listOf(allArtist) + artistList

            reduce {
                state.copy(artists = finalArtistList)
            }
        }
    }

    fun updateSelectedArtist(artist: Artist) = intent {
        if (state.selectedArtist?.id == artist.id) return@intent
        reduce { state.copy(selectedArtist = artist, posts = emptyList()) }
        loadPosts()
    }

    fun loadPosts() = intent {
        val selected = state.selectedArtist
        val artistCategory = selected?.takeUnless { it.id == "0" }?.name

        val myId = getUserIdUseCase()
        if (myId.isNullOrBlank()) {
            reduce { state.copy(isLoading = false, userId = null, posts = emptyList()) }
            postSideEffect(CommunityContract.SideEffect.ShowToast("로그인 정보가 없습니다."))
            return@intent
        }

        reduce {
            state.copy(isLoading = true, error = null, userId = myId,
                posts = if (myId == state.userId) state.posts else emptyList())
        }

        val result = getPostsUseCase(artistCategory, myId)
        if (state.selectedArtist?.id != selected?.id || state.userId != myId) return@intent
        if (getUserIdUseCase() != myId) {
            reduce { CommunityContract.State() }
            return@intent
        }
        result
            .onSuccess { posts ->
                reduce {
                    state.copy(isLoading = false, posts = posts)
                }
            }
            .onFailure { exception ->
                reduce {
                    state.copy(isLoading = false, error = exception)
                }
                postSideEffect(
                    CommunityContract.SideEffect.ShowToast(
                        message = exception.message ?: "게시글을 불러오는 데 실패했습니다."
                    )
                )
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
                CommunityContract.SideEffect.ShowToast(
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
            }.onFailure {
                postSideEffect(CommunityContract.SideEffect.ShowToast("북마크 처리에 실패했습니다."))
            }
        } finally {
            pendingBookmarks.remove(postId)
        }
    }
}