package com.aos.fanpulse.presentation.community

import com.aos.fanpulse.presentation.ui.theme.uiText
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil.compose.AsyncImage
import com.aos.fanpulse.domain.model.Artist
import com.aos.fanpulse.presentation.R
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.ScreenPadding
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun CommunityPostScreen(
    onBackClick: () -> Unit = {},
    viewModel: CommunityPostViewModel = hiltViewModel(),
    onPostCreated: () -> Unit = onBackClick
) {
    val state by viewModel.collectAsState()
    val context = LocalContext.current

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is CommunityPostContract.SideEffect.ShowToast -> {
                Toast.makeText(context, sideEffect.message, Toast.LENGTH_SHORT).show()
            }
            is CommunityPostContract.SideEffect.NavigateBack -> {
                onPostCreated()
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(Modifier.fillMaxSize()) {
            CommonTopAppBar(
                isActiveLeftTextTitle = true,
                leftTextTitle = uiText("취소", "Cancel"),
                onLeftTextTitle = { onBackClick() },
                isActiveCenterTextTitle = true,
                centerTextTitle = uiText("게시글 작성", "New post"),
                isActiveRightTextTitle = true,
                rightTextTitle = uiText("게시", "Publish"),
                rightTextEnabled = !state.isLoading && state.content.isNotBlank(),
                onRightTextTitle = {
                    viewModel.createPost(state.selectedArtist?.name ?: "All")
                },
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Text(text = uiText("아티스트 선택 *", "Select artist *"))
                        Spacer(Modifier.height(12.dp))
                    }
                }

                // 아티스트 목록
                items(state.artists) { artist ->
                    CommunityRadioButtonItem(
                        artist = artist,
                        isSelected = (state.selectedArtist == artist),
                        onClick = {
                            viewModel.updateSelectedArtist(it)
                        }
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Spacer(Modifier.height(16.dp))
                        Text(text = uiText("내용 *", "Content *"))
                        Spacer(Modifier.height(12.dp))

                        LimitedTextField(
                            text = state.content,
                            onTextChange = { viewModel.updateContent(it) }
                        )

                        Spacer(Modifier.height(16.dp))
                        Text(text = uiText("이미지 첨부", "Attach image"))
                        Spacer(Modifier.height(12.dp))

                        if (state.selectedImages.isNotEmpty()) {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(state.selectedImages) { uri ->
                                    Box {
                                        AsyncImage(
                                            model = uri,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(100.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        IconButton(
                                            onClick = { viewModel.removeImage(uri) },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(24.dp)
                                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = uiText("삭제", "Delete"), tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        ImageUploadSection(
                            currentImageCount = state.selectedImages.size,
                            onImagesSelected = { newUris ->
                                viewModel.addImages(newUris)
                            }
                        )

                        Spacer(Modifier.height(16.dp))
                        Text(text = uiText("태그 (최대 5개)", "Tags (up to 5)"))
                        Spacer(Modifier.height(12.dp))
                        TagInputSection(
                            tags = state.tags,
                            onAddTag = { viewModel.addTag(it) },
                            onRemoveTag = { viewModel.removeTag(it) }
                        )

                        Spacer(Modifier.height(24.dp))
                        GuideSection()
                    }
                }
            }
        }
    }
}

@Composable
fun LimitedTextField(
    text: String,
    onTextChange: (String) -> Unit
) {
    val maxLength = 500

    Column(modifier = Modifier.fillMaxWidth()) {
        TextField(
            value = text,
            onValueChange = { onTextChange(it) }, // 상위로 전달
            textStyle = TextStyle(fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(8.dp)),
            placeholder = {
                Text(
                    uiText("팬 여러분과 공유하고 싶은 이야기를 작성해주세요...", "Share your story with other fans…"),
                    style = TextStyle(fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
        )

        Text(
            text = "${text.length} / $maxLength",
            color = if (text.length >= maxLength) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun ImageUploadSection(
    currentImageCount: Int,
    onImagesSelected: (List<Uri>) -> Unit
) {
    val remainingSlots = 5 - currentImageCount
    if (remainingSlots <= 0) return

    val singlePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { onImagesSelected(listOf(it)) } }
    )
    val multiplePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(
            maxItems = remainingSlots.coerceAtLeast(2)
        ),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                onImagesSelected(uris)
            }
        }
    )

    val stroke = Stroke(
        width = 2f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
    )
    val cornerColor = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(128.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp))
            .drawBehind {
                drawRoundRect(
                    color = cornerColor,
                    style = stroke,
                    cornerRadius = CornerRadius(12.dp.toPx())
                )
            }
            .clickable {
                val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                if (remainingSlots == 1) {
                    singlePhotoPickerLauncher.launch(request)
                } else {
                    multiplePhotoPickerLauncher.launch(request)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(id = R.drawable.icon_image_add),
                contentDescription = "Camera",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "이미지 추가 ($currentImageCount/5)",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagInputSection(
    tags: List<String>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit
) {
    var tagInput by remember { mutableStateOf("") }

    val handleAddTag = {
        if (tagInput.isNotBlank()) {
            onAddTag(tagInput)
            tagInput = ""
        }
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                value = tagInput,
                onValueChange = { tagInput = it },
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(16.dp)),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { handleAddTag() }),
                textStyle = TextStyle(fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface),
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (tagInput.isEmpty()) {
                            Text(text = uiText("태그 입력 후 엔터", "Enter a tag and press return"), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        innerTextField()
                    }
                }
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier
                    .height(40.dp)
                    .width(60.dp)
                    .background(
                        color = colorResource(R.color.color_1),
                        shape = RoundedCornerShape(100.dp)
                    )
                    .clickable { handleAddTag() },
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = uiText("추가", "Add"), fontSize = 14.sp, color = Color.White)
            }
        }

        FlowRow(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tags.forEach { tag ->
                AssistChip(
                    onClick = { onRemoveTag(tag) },
                    label = { Text("#$tag", color = MaterialTheme.colorScheme.onSurface) },
                )
            }
        }
    }
}

@Composable
fun GuideSection(){
    Row (
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp)
            )
    ){
        Row (
            modifier = Modifier.padding(16.dp)
        ){
            Icon(painter = painterResource(id = R.drawable.icon_post_warning), contentDescription = null, tint = colorResource(R.color.color_1))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = uiText("게시글 작성 가이드", "Posting guidelines"),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "• 타인을 존중하는 내용을 작성해주세요\n• 욕설, 비방, 허위사실은 삭제될 수 있습니다\n• 저작권을 침해하는 콘텐츠는 게시할 수 없습니다",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
fun CommunityRadioButtonItem(
    artist: Artist,
    isSelected: Boolean,
    onClick: (Artist) -> Unit
) {

    Box(
        modifier = Modifier
            .background(
                color = if (isSelected) colorResource(id = R.color.color_1) else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(100.dp)
            )
            .clickable { onClick(artist) }
    ) {
        Text(
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
            text = artist.name,
            modifier = Modifier
                .padding(
                    top = 4.dp,
                    bottom = 4.dp,
                    start = 12.dp,
                    end = 12.dp
                ),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CommunityPreview() {
    CommunityPostScreen()
}