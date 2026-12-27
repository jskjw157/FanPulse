package com.aos.fanpulse.domain.repository

interface BookmarkRepository {
    suspend fun removeBookmark(postId: String, userId: String): Result<Unit>
    suspend fun toggleBookmark(postId: String, userId: String): Result<Boolean>
}