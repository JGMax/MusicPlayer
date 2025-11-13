package gortea.jgmax.musicplayer.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import gortea.jgmax.musicplayer.navigation.NavStorage
import gortea.jgmax.musicplayer.navigation.controller.Coordinator
import gortea.jgmax.musicplayer.navigation.controller.CoordinatorImpl
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoordinatorModule {
    @Provides
    @Singleton
    fun provideNavStorage(): NavStorage = NavStorage()
}

@InstallIn(SingletonComponent::class)
@Module
interface CoordinatorBinder {
    @Binds
    fun bindCoordinator(coordinatorImpl: CoordinatorImpl): Coordinator
}