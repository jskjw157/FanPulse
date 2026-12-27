package com.aos.fanpulse.domain.usecase

import com.aos.fanpulse.domain.model.MyProfile
import com.aos.fanpulse.domain.model.Post
import com.aos.fanpulse.domain.model.withCurrentAuthor
import com.aos.fanpulse.domain.repository.AuthenticationRepository
import com.aos.fanpulse.domain.repository.UserProfileRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class GetMyProfileUseCase @Inject constructor(
    private val userProfileRepository: UserProfileRepository,
    private val auth: AuthenticationRepository
) {
    suspend operator fun invoke(uid: String): Result<MyProfile> = try {
        check(uid.isNotBlank() && auth.getCurrentUserId() == uid)
        val profile = userProfileRepository.getMyProfile()
        // Google sign-in establishes both sessions. Only combine matching accounts.
        val email = auth.getCurrentUserEmail()?.trim()
        check(auth.getCurrentUserId() == uid && !email.isNullOrEmpty() &&
            email.equals(profile.email.trim(), ignoreCase = true)) {
            "로그인 계정이 일치하지 않습니다. 다시 로그인해 주세요."
        }
        Result.success(profile)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun applyToOwnPosts(uid: String, posts: List<Post>): List<Post> {
        if (posts.none { it.author.id == uid }) return posts
        val profile = invoke(uid).getOrNull() ?: return posts
        val photo = auth.getCurrentUserPhotoUrl()
        if (auth.getCurrentUserId() != uid) return posts
        return posts.map { it.withCurrentAuthor(uid, profile.username, photo) }
    }
}
