package com.aos.fanpulse

import com.aos.fanpulse.data.BuildConfig as DataBuildConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class ApiEnvironmentTest {
    @Test
    fun appUsesMatchingApiAndTokenStore() {
        assertEquals(BuildConfig.BUILD_TYPE, DataBuildConfig.BUILD_TYPE)
        val (url, tokenFile) = when (BuildConfig.BUILD_TYPE) {
            "debug" -> "http://127.0.0.1:8080/api/v1/" to "user_data_debug.pb"
            "staging" -> "https://fanpulse-web.fanpulse-stage.workers.dev/api/v1/" to "user_data_staging.pb"
            "release" -> "https://api.fanpulse.com/api/v1/" to "user_data.pb"
            else -> error("서버 설정을 확인할 수 없는 빌드 유형입니다.")
        }
        assertEquals(url, DataBuildConfig.BASE_URL)
        assertEquals(tokenFile, DataBuildConfig.USER_DATA_FILE)
        assertEquals(
            if (BuildConfig.BUILD_TYPE == "debug") "http://10.0.2.2:8080/api/v1/" else "",
            DataBuildConfig.EMULATOR_BASE_URL
        )
    }
}
