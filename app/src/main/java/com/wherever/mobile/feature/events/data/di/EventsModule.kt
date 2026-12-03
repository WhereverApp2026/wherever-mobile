package com.wherever.mobile.feature.events.data.di

import com.wherever.mobile.feature.events.data.EventsApi
import com.wherever.mobile.feature.events.data.EventsRepositoryImpl
import com.wherever.mobile.feature.events.domain.EventsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class EventsModule {
    @Binds
    abstract fun bindRepository(impl: EventsRepositoryImpl): EventsRepository

    companion object {
        @Provides
        fun provideApi(retrofit: Retrofit): EventsApi = retrofit.create(EventsApi::class.java)
    }
}
