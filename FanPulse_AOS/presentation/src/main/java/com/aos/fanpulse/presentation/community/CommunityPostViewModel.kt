package com.aos.fanpulse.presentation.community

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.model.Artist
import com.aos.fanpulse.domain.usecase.CreatePostUseCase
import com.aos.fanpulse.domain.usecase.GetArtistUseCase
import com.aos.fanpulse.domain.usecase.GetCurrentUserIdUseCase
import com.aos.fanpulse.domain.usecase.GetCurrentUserPhotoUrlUseCase
import com.aos.fanpulse.domain.usecase.GetMyProfileUseCase
import com.aos.fanpulse.domain.usecase.UploadImagesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container

@HiltViewModel
class CommunityPostViewModel @Inject constructor(
    private val getUserIdUseCase: GetCurrentUserIdUseCase,
    private val getUserPhotoUrlUseCase: GetCurrentUserPhotoUrlUseCase,
    private val getMyProfileUseCase: GetMyProfileUseCase,
    private val createPostUseCase: CreatePostUseCase,
    private val uploadImagesUseCase: UploadImagesUseCase,
    private val getArtistUseCase: GetArtistUseCase,
): ContainerHost<CommunityPostContract.State, CommunityPostContract.SideEffect>, ViewModel() {

    private val draftOwnerId = getUserIdUseCase()

    override val container: Container<CommunityPostContract.State, CommunityPostContract.SideEffect> =
        container(initialState = CommunityPostContract.State()){
            fetchArtists()
        }

    fun updateSelectedArtist(artist: Artist) = intent {
        reduce { state.copy(selectedArtist = artist) }
    }

    fun updateContent(text: String) = intent {
        if (text.length <= 500) {
            reduce { state.copy(content = text) }
        }
    }

    fun addTag(tag: String) = intent {
        val cleanTag = tag.trim()
        if (cleanTag.isBlank()) return@intent

        if (state.tags.size >= 5) {
            postSideEffect(CommunityPostContract.SideEffect.ShowToast("태그는 최대 5개까지만 가능합니다."))
            return@intent
        }

        if (state.tags.contains(cleanTag)) {
            postSideEffect(CommunityPostContract.SideEffect.ShowToast("이미 추가된 태그입니다."))
            return@intent
        }

        reduce { state.copy(tags = state.tags + cleanTag) }
    }

    fun removeTag(tag: String) = intent {
        reduce { state.copy(tags = state.tags - tag) }
    }

    fun createPost(artistCategory: String) = intent {
        if (state.isLoading) return@intent

        val draft = state
        if (draft.content.isBlank()) {
            postSideEffect(CommunityPostContract.SideEffect.ShowToast("내용을 입력해주세요."))
            return@intent
        }

        val myId = getUserIdUseCase()
        if (myId.isNullOrBlank() || myId != draftOwnerId) {
            postSideEffect(CommunityPostContract.SideEffect.ShowToast("로그인 계정을 확인하고 글쓰기를 다시 열어 주세요."))
            return@intent
        }

        reduce { state.copy(isLoading = true) }
        try {
            val profile = getMyProfileUseCase(myId).getOrNull()
            if (profile == null) {
                postSideEffect(CommunityPostContract.SideEffect.ShowToast("계정 정보를 확인할 수 없습니다. 다시 로그인해 주세요."))
                return@intent
            }
            val myNickname = profile.username.trim()
            if (myNickname.isEmpty()) {
                postSideEffect(CommunityPostContract.SideEffect.ShowToast("닉네임 정보가 없습니다."))
                return@intent
            }

            val uploadedUrls = if (draft.selectedImages.isEmpty()) {
                emptyList()
            } else {
                val uploadResult = uploadImagesUseCase(draft.selectedImages.map { it.toString() })
                if (uploadResult.isFailure) {
                    postSideEffect(CommunityPostContract.SideEffect.ShowToast("이미지 업로드에 실패했습니다."))
                    return@intent
                }
                uploadResult.getOrThrow()
            }

            val photoUrl = getUserPhotoUrlUseCase().orEmpty()
            if (getUserIdUseCase() != myId) {
                postSideEffect(CommunityPostContract.SideEffect.ShowToast("계정이 변경되어 게시를 중단했습니다."))
                return@intent
            }
            createPostUseCase(
                artistCategory = artistCategory,
                content = draft.content,
                imageUrls = uploadedUrls,
                tags = draft.tags,
                authorId = myId,
                authorNickname = myNickname,
                authorFandom = null,
                authorProfileUrl = photoUrl
            ).onSuccess {
                postSideEffect(CommunityPostContract.SideEffect.ShowToast("게시글이 작성되었습니다."))
                postSideEffect(CommunityPostContract.SideEffect.NavigateBack)
            }.onFailure { exception ->
                postSideEffect(CommunityPostContract.SideEffect.ShowToast(exception.message ?: "게시글 작성에 실패했습니다."))
            }
        } finally {
            reduce { state.copy(isLoading = false) }
        }
    }

    fun addImages(newImages: List<Uri>) = intent {
        val combinedImages = (state.selectedImages + newImages).distinct().take(5)
        reduce { state.copy(selectedImages = combinedImages) }
    }

    fun removeImage(uri: Uri) = intent {
        reduce { state.copy(selectedImages = state.selectedImages - uri) }
    }

    fun fetchArtists() = intent {
        val response = getArtistUseCase.allActive()
        if (response.isSuccess) {
            val artistList = response.getOrThrow()
            reduce {
                state.copy(artists = artistList)
            }
        }
    }
}