package com.aos.fanpulse.presentation.settings

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.aos.fanpulse.presentation.ui.theme.FanPulseTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsIconsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun lightIcons() = checkIcons(dark = false)
    @Test fun darkIcons() = checkIcons(dark = true)

    private fun checkIcons(dark: Boolean) {
        compose.setContent {
            FanPulseTheme(darkTheme = dark) {
                SettingsContent(
                    back = {}, busy = false, logoutFailed = false, saveFailed = false,
                    push = true, granted = false, followSystem = true,
                    changePush = {}, openSystem = {}, openNotifications = {}, changeDark = {},
                    changeEnglish = {}, support = {}, logout = {}, onProfileChanged = {}
                )
            }
        }
        val labels = listOf(
            "프로필 수정", "개인정보 보호", "푸시 알림", "알림 설정", "알림 내역",
            "다크 모드", "기기 테마 사용", "언어", "고객센터", "앱 정보"
        )
        // Sample only the inner square. A flat tinted circle still contrasts with the row.
        val centerX = with(compose.density) { (16.dp + 18.dp).roundToPx() }
        val radius = with(compose.density) { 8.dp.roundToPx() }
        for (label in labels) {
            val row = compose.onNodeWithText(label).performScrollTo().captureToImage().toPixelMap()
            val centerY = row.height / 2
            var min = 1f
            var max = 0f
            for (y in centerY - radius until centerY + radius) {
                for (x in centerX - radius until centerX + radius) {
                    val value = row[x, y].luminance()
                    min = minOf(min, value)
                    max = maxOf(max, value)
                }
            }
            assertTrue("Missing glyph for $label (dark=$dark)", (max + 0.05f) / (min + 0.05f) >= 2.5f)
        }
    }
}
