package com.wherever.mobile.feature.plans.data.di

import com.wherever.mobile.feature.plans.data.DirectionsApi
import com.wherever.mobile.feature.plans.data.DirectionsRepositoryImpl
import com.wherever.mobile.feature.plans.data.PlanAssistantRepositoryImpl
import com.wherever.mobile.feature.plans.data.PlanBookingRepositoryImpl
import com.wherever.mobile.feature.plans.data.PlansApi
import com.wherever.mobile.feature.plans.data.PlansRepositoryImpl
import com.wherever.mobile.feature.plans.data.SharedPlansApi
import com.wherever.mobile.feature.plans.data.SharedPlansRepositoryImpl
import com.wherever.mobile.feature.plans.domain.DirectionsRepository
import com.wherever.mobile.feature.plans.domain.PlanAssistantRepository
import com.wherever.mobile.feature.plans.domain.PlanBookingRepository
import com.wherever.mobile.feature.plans.domain.PlansRepository
import com.wherever.mobile.feature.plans.domain.SharedPlansRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class PlansModule {
    @Binds
    abstract fun bindAssistant(impl: PlanAssistantRepositoryImpl): PlanAssistantRepository

    @Binds
    abstract fun bindDirections(impl: DirectionsRepositoryImpl): DirectionsRepository

    /** Singleton: comparte el caché de nombres de lugares entre pantallas. */
    @Binds
    @Singleton
    abstract fun bindPlans(impl: PlansRepositoryImpl): PlansRepository

    /** Singleton: recuerda el último resultado de «Reservar el plan» para el resumen (nv-69). */
    @Binds
    @Singleton
    abstract fun bindBooking(impl: PlanBookingRepositoryImpl): PlanBookingRepository

    @Binds
    abstract fun bindShared(impl: SharedPlansRepositoryImpl): SharedPlansRepository

    companion object {
        @Provides
        fun provideApi(retrofit: Retrofit): PlansApi = retrofit.create(PlansApi::class.java)

        @Provides
        fun provideDirectionsApi(retrofit: Retrofit): DirectionsApi = retrofit.create(DirectionsApi::class.java)

        @Provides
        fun provideSharedApi(retrofit: Retrofit): SharedPlansApi = retrofit.create(SharedPlansApi::class.java)
    }
}
