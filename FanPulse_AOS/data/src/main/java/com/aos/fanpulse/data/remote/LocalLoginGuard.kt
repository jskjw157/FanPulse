package com.aos.fanpulse.data.remote

import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Guard against accidentally posting a Google token to another local app on the Docker port. */
internal class LocalLoginGuard(client: OkHttpClient) : Interceptor {
    private val probe = client.newBuilder().callTimeout(4, TimeUnit.SECONDS).build()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.encodedPath.endsWith("/auth/google")) {
            val url = request.url.newBuilder().removePathSegment(request.url.pathSize - 1)
                .addPathSegment("me").query(null).build()
            val anonymous = Request.Builder().url(url).build()
            val ready = probe.newCall(anonymous).execute().use { response ->
                if (response.code != 200) return@use false
                try {
                    val json = JsonParser.parseString(response.peekBody(4096).string())
                    val flag = json.takeIf { it.isJsonObject }?.asJsonObject?.get("authenticated")
                    flag?.isJsonPrimitive == true && flag.asJsonPrimitive.isBoolean && !flag.asBoolean
                } catch (_: JsonParseException) {
                    false
                }
            }
            if (!ready) throw IOException("Unexpected local FanPulse session response")
        }
        return chain.proceed(request)
    }
}
