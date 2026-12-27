package com.aos.fanpulse.data.repository

import com.aos.fanpulse.domain.repository.BookmarkRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class BookmarkRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : BookmarkRepository {
    // Removing a stale item must never toggle it back on.
    override suspend fun removeBookmark(postId: String, userId: String): Result<Unit> = try {
        require(userId.isNotBlank() && postId.isNotBlank())
        firestore.collection("bookmarks").document("${userId}_${postId}").delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun toggleBookmark(postId: String, userId: String): Result<Boolean> {
        return try {
            require(userId.isNotBlank() && postId.isNotBlank())
            val isBookmarkedNow = firestore.runTransaction { transaction ->
                val bookmarkRef = firestore.collection("bookmarks").document("${userId}_${postId}")
                val bookmarkSnapshot = transaction.get(bookmarkRef)

                if (bookmarkSnapshot.exists()) {
                    transaction.delete(bookmarkRef)
                    false
                } else {
                    val bookmarkData = hashMapOf(
                        "userId" to userId,
                        "postId" to postId,
                        "createdAt" to System.currentTimeMillis()
                    )
                    transaction.set(bookmarkRef, bookmarkData)
                    true
                }
            }.await()

            Result.success(isBookmarkedNow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}