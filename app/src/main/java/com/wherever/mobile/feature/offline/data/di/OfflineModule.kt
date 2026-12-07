package com.wherever.mobile.feature.offline.data.di

import com.wherever.mobile.core.common.SessionCleaner
import com.wherever.mobile.core.database.WhereverDatabase
import com.wherever.mobile.feature.offline.data.OfflineApi
import com.wherever.mobile.feature.offline.data.OfflineCleaner
import com.wherever.mobile.feature.offline.data.OfflineDao
import com.wherever.mobile.feature.offline.data.OfflineRepositoryImpl
import com.wherever.mobile.feature.offline.data.WorkManagerSyncScheduler
import com.wherever.mobile.feature.offline.domain.OfflineRepository
import com.wherever.mobile.feature.offline.domain.SyncScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class OfflineModule {
    @Binds
    abstract fun bindRepository(impl: OfflineRepositoryImpl): OfflineRepository

    @Binds
    abstract fun bindScheduler(impl: WorkManagerSyncScheduler): SyncScheduler

    @Binds
    @IntoSet
    abstract fun bindCleaner(impl: OfflineCleaner): SessionCleaner

    companion object {
        @Provides
        fun provideApi(retrofit: Retrofit): OfflineApi = retrofit.create(OfflineApi::class.java)

        @Provides
        fun provideDao(database: WhereverDatabase): OfflineDao = database.offlineDao()
    }
}
