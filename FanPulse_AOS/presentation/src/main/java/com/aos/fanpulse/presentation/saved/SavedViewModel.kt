package com.aos.fanpulse.presentation.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aos.fanpulse.domain.model.Post
import com.aos.fanpulse.domain.repository.BookmarkRepository
import com.aos.fanpulse.domain.usecase.GetCurrentUserIdUseCase
import com.aos.fanpulse.domain.usecase.GetPostsUseCase
import com.aos.fanpulse.domain.usecase.ToggleLikeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SavedState(
    val posts: List<Post> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false,
    val pending: Set<String> = emptySet(),
    val actionFailed: Boolean = false
)

@HiltViewModel
class SavedViewModel @Inject constructor(
    private val currentUser: GetCurrentUserIdUseCase,
    private val getPosts: GetPostsUseCase,
    private val bookmarks: BookmarkRepository,
    private val like: ToggleLikeUseCase
) : ViewModel() {
    private val owner = currentUser()
    private val mutable = MutableStateFlow(SavedState())
    val state = mutable.asStateFlow()
    private var request: Job? = null

    fun refresh() {
        request?.cancel()
        val uid = owner
        if (uid.isNullOrBlank() || uid != currentUser()) {
            mutable.value = SavedState(loading = false, failed = true)
            return
        }
        // A returning screen must not replace an in-flight removal with an older snapshot.
        if (state.value.pending.isNotEmpty()) return
        request = viewModelScope.launch {
            mutable.value = SavedState()
            val result = getPosts.saved(uid)
            mutable.value = if (uid == currentUser()) {
                SavedState(posts = result.getOrDefault(emptyList()), loading = false, failed = result.isFailure)
            } else SavedState(loading = false, failed = true)
        }
    }

    fun update(post: Post, remove: Boolean, onChanged: () -> Unit) {
        val uid = owner ?: return
        if (uid != currentUser()) {
            mutable.value = SavedState(loading = false, failed = true)
            return
        }
        if (post.id in state.value.pending || post !in state.value.posts) return
        mutable.update { it.copy(pending = it.pending + post.id, actionFailed = false) }
        viewModelScope.launch {
            val result = if (remove) bookmarks.removeBookmark(post.id, uid).map { null }
                else like(post.id, uid).map { liked ->
                    val delta = liked.compareTo(post.isLikedByMe)
                    post.copy(isLikedByMe = liked, likeCount = (post.likeCount + delta).coerceAtLeast(0))
                }
            if (uid != currentUser()) {
                mutable.value = SavedState(loading = false, failed = true)
                return@launch
            }
            mutable.update { old ->
                old.copy(
                    pending = old.pending - post.id,
                    actionFailed = result.isFailure,
                    posts = old.posts.mapNotNull { item ->
                        if (item.id == post.id && result.isSuccess) result.getOrNull() else item
                    }
                )
            }
            if (result.isSuccess) onChanged()
        }
    }
}
