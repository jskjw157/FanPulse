package com.aos.fanpulse.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import com.aos.fanpulse.ApplicationScope
import com.aos.fanpulse.data.BuildConfig
import com.aos.fanpulse.data.local.UserDataSerializer
import com.aos.fanpulse.datastore.UserData
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {

    @Provides
    @Singleton
    fun provideUserDataStore(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope
    ): DataStore<UserData> {
        return DataStoreFactory.create(
            serializer = UserDataSerializer,
            produceFile = { context.dataStoreFile(BuildConfig.USER_DATA_FILE) },
            corruptionHandler = ReplaceFileCorruptionHandler(
                produceNewData = { UserData.getDefaultInstance() }
            ),
            migrations = emptyList(),
            scope = scope
        )
    }
}
