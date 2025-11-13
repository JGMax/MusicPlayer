package gortea.jgmax.musicplayer.di

import android.content.Context
import com.squareup.moshi.Moshi
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import gortea.jgmax.musicplayer.app.storage.dao.PlaylistDAO
import gortea.jgmax.musicplayer.app.storage.dao.RawPlaylistDAO
import gortea.jgmax.musicplayer.app.storage.repository.MusicRepository
import gortea.jgmax.musicplayer.app.storage.repository.MusicRepositoryImpl
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides
    @Singleton
    fun provideMoshi(): Moshi {
        return Moshi.Builder().build()
    }

    @Provides
    @Singleton
    @RawDAO
    fun provideRawPlaylistDAO(
        @ApplicationContext context: Context,
        moshi: Moshi
    ): PlaylistDAO {
        return RawPlaylistDAO(moshi, context.resources)
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface MusicRepositoryBinder {

    @Binds
    @Singleton
    fun bindMusicRepository(repository: MusicRepositoryImpl): MusicRepository
}