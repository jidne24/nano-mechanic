package com.nanomechanic.app.di

import com.nanomechanic.app.data.HybridMechanicRepository
import com.nanomechanic.app.domain.repository.MechanicRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MechanicDataModule {
    @Binds
    @Singleton
    abstract fun bindMechanicRepository(repository: HybridMechanicRepository): MechanicRepository
}
