package com.aos.fanpulse.domain.usecase

import com.aos.fanpulse.domain.model.Post
import com.aos.fanpulse.domain.repository.PostRepository
import javax.inject.Inject

class GetPostsUseCase @Inject constructor(
    private val postRepository: PostRepository,
    private val getMyProfile: GetMyProfileUseCase
) {
    suspend operator fun invoke(artistCategory: String?, currentUserId: String): Result<List<Post>> {
        return postRepository.fetchPosts(artistCategory, currentUserId).map {
            getMyProfile.applyToOwnPosts(currentUserId, it)
        }
    }

    suspend fun saved(currentUserId: String): Result<List<Post>> =
        postRepository.fetchSavedPosts(currentUserId).map {
            getMyProfile.applyToOwnPosts(currentUserId, it)
        }

    suspend fun mine(currentUserId: String): Result<List<Post>> =
        postRepository.fetchMyPosts(currentUserId)
}
