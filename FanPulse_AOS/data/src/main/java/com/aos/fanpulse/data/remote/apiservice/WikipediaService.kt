package com.aos.fanpulse.data.remote.apiservice

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path

interface WikipediaService {
    @Headers("User-Agent: FanPulseAndroid/1.0 (https://fanpulse.com)")
    @GET("page/summary/{title}")
    suspend fun summary(@Path("title") title: String): WikipediaSummary
}

data class WikipediaSummary(
    @SerializedName("type") val type: String?,
    @SerializedName("wikibase_item") val entityId: String?,
    @SerializedName("extract") val extract: String?
)
