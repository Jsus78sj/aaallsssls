package com.natormail.app.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.natormail.app.core.common.Clock
import com.natormail.app.core.common.DefaultDispatcher
import com.natormail.app.core.common.IoDispatcher
import com.natormail.app.data.local.CachedMessageDao
import com.natormail.app.data.local.NatorMailDatabase
import com.natormail.app.data.local.SavedAddressDao
import com.natormail.app.data.prefs.DataStoreUserPrefsRepository
import com.natormail.app.data.prefs.UserPrefsRepository
import com.natormail.app.data.remote.ConnectivityNetworkMonitor
import com.natormail.app.data.remote.EmailnatorApi
import com.natormail.app.data.remote.EmailnatorApiClient
import com.natormail.app.data.remote.EmailnatorCookieStore
import com.natormail.app.data.remote.NetworkMonitor
import com.natormail.app.data.repository.DefaultEmailnatorRepository
import com.natormail.app.data.repository.EmailnatorRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoroutinesModule {
    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @DefaultDispatcher
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.System
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    @Provides
    @Singleton
    fun provideCookieStore(): EmailnatorCookieStore = EmailnatorCookieStore()

    @Provides
    @Singleton
    fun provideEmailnatorApi(
        okHttpClient: OkHttpClient,
        json: Json,
        cookieStore: EmailnatorCookieStore,
        clock: Clock,
    ): EmailnatorApi = EmailnatorApiClient(
        callFactory = okHttpClient,
        json = json,
        cookieStore = cookieStore,
        clock = clock,
    )
}

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): NatorMailDatabase =
        Room.databaseBuilder(
            context,
            NatorMailDatabase::class.java,
            NatorMailDatabase.DB_NAME,
        ).build()

    @Provides
    fun provideSavedAddressDao(db: NatorMailDatabase): SavedAddressDao = db.savedAddressDao()

    @Provides
    fun provideCachedMessageDao(db: NatorMailDatabase): CachedMessageDao = db.cachedMessageDao()

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile(DataStoreUserPrefsRepository.DATASTORE_FILE_NAME)
        }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryBindingsModule {
    @Binds
    @Singleton
    abstract fun bindUserPrefsRepository(
        impl: DataStoreUserPrefsRepository,
    ): UserPrefsRepository

    @Binds
    @Singleton
    abstract fun bindNetworkMonitor(
        impl: ConnectivityNetworkMonitor,
    ): NetworkMonitor

    @Binds
    @Singleton
    abstract fun bindEmailnatorRepository(
        impl: DefaultEmailnatorRepository,
    ): EmailnatorRepository
}
