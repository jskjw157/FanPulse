package com.aos.fanpulse.di

import android.os.Build
import com.aos.fanpulse.MainNetwork
import com.aos.fanpulse.data.BuildConfig
import com.aos.fanpulse.data.remote.LocalLoginGuard
import com.aos.fanpulse.data.remote.apiservice.AppleMusicService
import com.aos.fanpulse.data.remote.apiservice.ArtistChannelsApiService
import com.aos.fanpulse.data.remote.apiservice.ArtistsApiService
import com.aos.fanpulse.data.remote.AuthenticationInterceptor
import com.aos.fanpulse.data.remote.apiservice.AuthenticationApiService
import com.aos.fanpulse.data.remote.apiservice.ChartsApiService
import com.aos.fanpulse.data.remote.apiservice.CommentsApiService
import com.aos.fanpulse.data.remote.apiservice.NewsApiService
import com.aos.fanpulse.data.remote.apiservice.SearchApiService
import com.aos.fanpulse.data.remote.apiservice.StreamingEventsApiService
import com.aos.fanpulse.data.remote.TokenAuthenticator
import com.aos.fanpulse.data.remote.apiservice.UserProfileApiService
import com.aos.fanpulse.data.remote.apiservice.WikipediaService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.CookieJar
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.net.Proxy
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    // Only the tokens committed after Firebase sign-in may authenticate requests.
    fun provideCookieJar(): CookieJar = CookieJar.NO_COOKIES

    @Provides
    @Singleton
    @MainNetwork
    fun provideOkHttpClient(
        cookieJar: CookieJar,
        tokenAuthenticator: TokenAuthenticator,
        authInterceptor: AuthenticationInterceptor
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .cookieJar(cookieJar)
        if (BuildConfig.BUILD_TYPE == "debug") {
            builder.proxy(Proxy.NO_PROXY).followRedirects(false)
            // Keep the anonymous check independent of the session and token refresh logic.
            builder.addInterceptor(LocalLoginGuard(builder.build()))
        }
        return builder
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                    })
                }
            }
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @MainNetwork
    fun provideRetrofit(
        @MainNetwork okHttpClient: OkHttpClient
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(apiBaseUrl(Build.HARDWARE))
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    internal fun apiBaseUrl(hardware: String?): String =
        if (BuildConfig.EMULATOR_BASE_URL.isNotEmpty() && (hardware == "ranchu" || hardware == "goldfish")) {
            BuildConfig.EMULATOR_BASE_URL
        } else {
            BuildConfig.BASE_URL
        }

    @Provides
    @Singleton
    fun provideWikipediaService(): WikipediaService {
        // Public requests must never use the FanPulse authentication client.
        val client = OkHttpClient.Builder()
            .callTimeout(5, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
        return Retrofit.Builder()
            .baseUrl("https://ko.wikipedia.org/api/rest_v1/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WikipediaService::class.java)
    }

    @Provides
    @Singleton
    fun provideAppleMusicService(): AppleMusicService {
        // Keep FanPulse authentication and refresh interceptors off public feed requests.
        val client = OkHttpClient.Builder()
            .callTimeout(15, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl("https://rss.marketingtools.apple.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AppleMusicService::class.java)
    }

    @Provides
    @Singleton
    fun provideAuthenticationApiService(@MainNetwork retrofit: Retrofit): AuthenticationApiService {
        return retrofit.create(AuthenticationApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideArtistsApiService(@MainNetwork retrofit: Retrofit): ArtistsApiService {
        return retrofit.create(ArtistsApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideArtistChannelsApiService(@MainNetwork retrofit: Retrofit): ArtistChannelsApiService {
        return retrofit.create(ArtistChannelsApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideChartsApiService(@MainNetwork retrofit: Retrofit): ChartsApiService {
        return retrofit.create(ChartsApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideCommentsApiService(@MainNetwork retrofit: Retrofit): CommentsApiService {
        return retrofit.create(CommentsApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideNewsApiService(@MainNetwork retrofit: Retrofit): NewsApiService {
        return retrofit.create(NewsApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideSearchApiService(@MainNetwork retrofit: Retrofit): SearchApiService {
        return retrofit.create(SearchApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideStreamingEventsApiService(@MainNetwork retrofit: Retrofit): StreamingEventsApiService {
        return retrofit.create(StreamingEventsApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideUserProfileApiService(@MainNetwork retrofit: Retrofit): UserProfileApiService {
        return retrofit.create(UserProfileApiService::class.java)
    }
}
