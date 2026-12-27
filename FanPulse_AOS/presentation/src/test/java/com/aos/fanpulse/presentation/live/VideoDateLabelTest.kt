package com.aos.fanpulse.presentation.live

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class VideoDateLabelTest {
    private val seoul = ZoneId.of("Asia/Seoul")

    @Test fun replayUsesActualStartInLocalTime() {
        assertEquals(
            "2026.11.27",
            videoDateLabel("ENDED", "2026-11-26T16:05:00Z", "2026-11-26T10:00:00Z", seoul)
        )
    }

    @Test fun scheduledVideoShowsLocalTime() {
        assertEquals(
            "2026.11.26 19:01",
            videoDateLabel("SCHEDULED", null, "2026-11-26T10:01:13Z", seoul)
        )
    }

    @Test fun invalidDatesDoNotLeakRawValues() {
        assertEquals("2026.11.26", videoDateLabel("ENDED", "bad", "2026-11-26T10:01:13Z", seoul))
        assertEquals("", videoDateLabel("ENDED", null, "", seoul))
    }
}
