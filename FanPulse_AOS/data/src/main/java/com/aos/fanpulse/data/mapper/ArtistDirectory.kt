package com.aos.fanpulse.data.mapper

import com.aos.fanpulse.domain.model.ArtistCategory
import com.aos.fanpulse.domain.model.ArtistCategory.*
import com.aos.fanpulse.domain.model.ArtistLabel

// Match known FanPulse names only. A label channel is not a group or its parent company.
internal class ArtistEntry(
    koreanName: String,
    category: ArtistCategory,
    val title: String? = null,
    val entityId: String? = null
) {
    val label = ArtistLabel(koreanName, category)
}

private val directory = mapOf(
    "AESPA" to ArtistEntry("에스파", GIRL_GROUP, "Aespa", "Q100877982"),
    "ATEEZ" to ArtistEntry("에이티즈", BOY_GROUP, "에이티즈", "Q59793088"),
    "BLACKPINK" to ArtistEntry("블랙핑크", GIRL_GROUP, "BLACKPINK", "Q25056945"),
    "ENHYPEN" to ArtistEntry("엔하이픈", BOY_GROUP, "ENHYPEN", "Q99479445"),
    "EXO" to ArtistEntry("엑소", BOY_GROUP, "EXO", "Q494717"),
    "(G)I-DLE" to ArtistEntry("아이들", GIRL_GROUP, "I-dle", "Q51885404"),
    "HYBE LABELS" to ArtistEntry("하이브 레이블즈", LABEL),
    "ITZY" to ArtistEntry("있지", GIRL_GROUP, "ITZY", "Q60732823"),
    "IU" to ArtistEntry("아이유", SOLO, "아이유", "Q20145"),
    "IVE" to ArtistEntry("아이브", GIRL_GROUP, "IVE", "Q109375061"),
    "KEP1ER" to ArtistEntry("케플러", GIRL_GROUP, "케플러_(음악_그룹)", "Q109077000"),
    "LE SSERAFIM" to ArtistEntry("르세라핌", GIRL_GROUP, "LE_SSERAFIM", "Q111381707"),
    "NCT 127" to ArtistEntry("엔시티 127", BOY_GROUP, "NCT_127", "Q55624444"),
    "NCT DREAM" to ArtistEntry("엔시티 드림", BOY_GROUP, "NCT_DREAM", "Q47002841"),
    "NEWJEANS" to ArtistEntry("뉴진스", GIRL_GROUP, "NewJeans", "Q113189277"),
    "RED VELVET" to ArtistEntry("레드벨벳", GIRL_GROUP, "레드벨벳_(음악_그룹)", "Q17466114"),
    "RIIZE" to ArtistEntry("라이즈", BOY_GROUP, "RIIZE", "Q121075203"),
    "SEVENTEEN" to ArtistEntry("세븐틴", BOY_GROUP, "세븐틴_(음악_그룹)", "Q14524548"),
    "STRAY KIDS" to ArtistEntry("스트레이 키즈", BOY_GROUP, "Stray_Kids", "Q46134670"),
    "THE BOYZ" to ArtistEntry("더보이즈", BOY_GROUP, "더보이즈_(음악_그룹)", "Q41949104"),
    "TWICE" to ArtistEntry("트와이스", GIRL_GROUP, "트와이스", "Q20645861"),
    "TXT" to ArtistEntry("투모로우바이투게더", BOY_GROUP, "투모로우바이투게더", "Q60550265")
)

internal fun artistEntry(name: String): ArtistEntry? = directory[name.trim().uppercase()]
