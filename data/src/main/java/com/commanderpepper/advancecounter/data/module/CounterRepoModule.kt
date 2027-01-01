package com.commanderpepper.advancecounter.data.module

import com.commanderpepper.advancecounter.data.repository.CounterRepository
import com.commanderpepper.advancecounter.data.repository.CounterRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface CounterRepoModule {

    @Singleton
    @Binds
    fun bindsCounterRepository(
        counterRepositoryImpl: CounterRepositoryImpl
    ): CounterRepository
}