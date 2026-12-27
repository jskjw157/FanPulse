package com.aos.fanpulse.presentation.common

import com.aos.fanpulse.presentation.ui.theme.uiText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aos.fanpulse.presentation.R

@Composable
fun CommonTopAppBar(
    isActiveLeftTextTitle: Boolean = false,     //  왼쪽 제목
    leftTextTitle: String? = null,
    onLeftTextTitle: (() -> Unit)? = null,
    isActiveLeftImage: Boolean = false,         //  왼쪽 제목 이미지
    leftImage: Int? = null,
    isActiveLeftBack: Boolean = false,          //  왼쪽 뒤로가기
    onLeftBack: () -> Unit = {},
    isActiveCenterTextTitle: Boolean = false,   //  중앙 제목
    centerTextTitle: String? = null,
    isActiveRightClose: Boolean = false,        //  오른쪽 X
    onRightClose: () -> Unit = {},
    isActiveRightSetting: Boolean = false,      //  오른쪽 설정
    onRightSetting: () -> Unit = {},
    isActiveRightShare: Boolean = false,        //  오른쪽 공유
    onRightShare: () -> Unit = {},
    isActiveSearchFunction: Boolean = false,
    onSearchFunction: (String) -> Unit = {},
    onSearchCleared: () -> Unit = {},
    isActiveRightSearch: Boolean = false,       //  오른쪽 검색
    onRightSearch: () -> Unit = {},
    isActiveRightNotification: Boolean = false, //  오른쪽 알림
    onRightNotification: () -> Unit = {},
    isActiveRightMenu: Boolean = false,         //  오른쪽 메뉴
    onRightMenu: () -> Unit = {},
    isActiveRightTextTitle: Boolean = false,    //  오른쪽 제목
    rightTextTitle: String? = null,
    onRightTextTitle: () -> Unit = {},
    isActiveRightThreeDot: Boolean = false,     //  오른쪽 세개 점
    onRightThreeDot: () -> Unit = {},
    rightTextEnabled: Boolean = true,
    applyTopInset: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val insets = if (applyTopInset) WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
        else WindowInsets(0, 0, 0, 0)
    Surface(color = colors.surfaceContainer, contentColor = colors.onSurface) {
        Column(Modifier.fillMaxWidth().windowInsetsPadding(insets)) {
            BarLayout(
                centered = isActiveCenterTextTitle,
                search = isActiveSearchFunction,
                leading = {
                    if (isActiveLeftBack) {
                        BarIcon(Icons.AutoMirrored.Outlined.ArrowBack, uiText("뒤로 가기", "Back"), onLeftBack)
                    } else if (isActiveCenterTextTitle && isActiveLeftTextTitle) {
                        TextButton(
                            onClick = { onLeftTextTitle?.invoke() },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = colors.onSurfaceVariant)
                        ) {
                            Text(leftTextTitle.orEmpty(), fontSize = 15.sp, maxLines = 1)
                        }
                    }
                },
                title = {
                    val modifier = if (!isActiveCenterTextTitle && onLeftTextTitle != null) {
                        Modifier.clickable(onClick = onLeftTextTitle)
                    } else Modifier
                    when {
                        isActiveSearchFunction -> SearchField(onSearchFunction, onSearchCleared)
                        isActiveLeftImage -> BrandIcon(
                            leftImage ?: R.drawable.home_title,
                            contentDescription = "FanPulse",
                            modifier = modifier.size(width = 100.dp, height = 26.dp)
                        )
                        isActiveCenterTextTitle || isActiveLeftTextTitle -> Text(
                            text = (if (isActiveCenterTextTitle) centerTextTitle else leftTextTitle).orEmpty(),
                            modifier = modifier.semantics { heading() },
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isActiveCenterTextTitle) 18.sp else 21.sp,
                            lineHeight = if (isActiveCenterTextTitle) 24.sp else 28.sp,
                            letterSpacing = (-0.4).sp,
                            textAlign = if (isActiveCenterTextTitle) TextAlign.Center else TextAlign.Start,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (isActiveRightClose) BarIcon(Icons.Outlined.Close, uiText("닫기", "Close"), onRightClose)
                    if (isActiveRightSetting) BarIcon(Icons.Outlined.Settings, uiText("설정", "Settings"), onRightSetting)
                    if (isActiveRightShare) BarIcon(Icons.Outlined.Share, uiText("공유", "Share"), onRightShare)
                    if (isActiveRightSearch) BarIcon(Icons.Outlined.Search, uiText("검색", "Search"), onRightSearch)
                    if (isActiveRightNotification) BarIcon(Icons.Outlined.Notifications, uiText("알림", "Notifications"), onRightNotification)
                    if (isActiveRightMenu) BarIcon(Icons.Outlined.Menu, uiText("메뉴", "Menu"), onRightMenu)
                    if (isActiveRightThreeDot) BarIcon(Icons.Outlined.MoreVert, uiText("더보기", "More"), onRightThreeDot)
                    if (isActiveRightTextTitle) {
                        Button(
                            onClick = onRightTextTitle,
                            enabled = rightTextEnabled,
                            shape = CircleShape,
                            modifier = Modifier.padding(end = 12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(rightTextTitle.orEmpty(), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            )
            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.65f))
        }
    }
}

@Composable
private fun BarIcon(icon: ImageVector, label: String, action: () -> Unit) {
    IconButton(onClick = action, modifier = Modifier.size(48.dp)) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp))
    }
}

// Measure the controls first. A short title stays at the screen center even with unequal action counts.
@Composable
private fun BarLayout(
    centered: Boolean,
    search: Boolean,
    leading: @Composable () -> Unit,
    title: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit
) {
    Layout(
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 4.dp, vertical = 6.dp),
        content = {
            Box { leading() }
            Box { title() }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    ) { (start, middle, end), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val nav = start.measure(loose)
        val controls = end.measure(loose.copy(maxWidth = (constraints.maxWidth - nav.width).coerceAtLeast(0)))
        val inset = (ScreenPadding - 4.dp).roundToPx()
        val left = maxOf(nav.width, inset)
        val right = maxOf(controls.width, if (search || controls.width == 0) inset else 0)
        val available = (constraints.maxWidth - left - right).coerceAtLeast(0)
        val label = middle.measure(loose.copy(maxWidth = available))
        val width = constraints.maxWidth
        val height = maxOf(constraints.minHeight, nav.height, controls.height, label.height)
        val x = if (centered) ((width - label.width) / 2).coerceIn(left, left + available - label.width) else left
        layout(width, height) {
            nav.placeRelative(0, (height - nav.height) / 2)
            label.placeRelative(x, (height - label.height) / 2)
            controls.placeRelative(width - controls.width, (height - controls.height) / 2)
        }
    }
}

@Composable
private fun SearchField(onSearch: (String) -> Unit, onClear: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    val submit = {
        focus.clearFocus()
        onSearch(query)
    }
    BasicTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainerHigh),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit() }),
        decorationBox = { input ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                BarIcon(Icons.Outlined.Search, uiText("검색", "Search"), submit)
                Box(Modifier.weight(1f).padding(vertical = 6.dp)) {
                    if (query.isEmpty()) {
                        Text(
                            uiText("검색어를 입력하세요", "Enter search terms"), fontSize = 15.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, color = colors.onSurfaceVariant
                        )
                    }
                    input()
                }
                if (query.isNotEmpty()) {
                    BarIcon(Icons.Outlined.Close, uiText("지우기", "Clear")) {
                        query = ""
                        onClear()
                    }
                } else {
                    Spacer(Modifier.width(12.dp))
                }
            }
        }
    )
}
