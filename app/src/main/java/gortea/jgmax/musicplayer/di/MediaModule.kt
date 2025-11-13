package gortea.jgmax.musicplayer.di

import android.content.ComponentName
import android.content.Context
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.SimpleExoPlayer
import com.google.android.exoplayer2.audio.AudioAttributes
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import gortea.jgmax.musicplayer.app.storage.repository.MusicRepository
import gortea.jgmax.musicplayer.app.media.MediaService
import gortea.jgmax.musicplayer.app.media.connection.MediaServiceConnection
import gortea.jgmax.musicplayer.app.media.storage.PlaylistStorage
import gortea.jgmax.musicplayer.app.media.storage.PlaylistStorageImpl
import gortea.jgmax.musicplayer.app.media.storage.RecentMediaStorage
import gortea.jgmax.musicplayer.app.media.storage.RecentMediaStorageImpl
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MediaModule {

    @Provides
    @Singleton
    fun provideMusicServiceConnection(@ApplicationContext context: Context): MediaServiceConnection {
        return MediaServiceConnection(
            context,
            ComponentName(context, MediaService::class.java)
        )
    }

    @Provides
    @Singleton
    fun providePlaylistStorage(repository: MusicRepository): PlaylistStorage {
        return PlaylistStorageImpl(repository)
    }

    @Provides
    @Singleton
    fun provideRecentMediaStorage(@ApplicationContext context: Context): RecentMediaStorage {
        return RecentMediaStorageImpl(context)
    }

    @Provides
    fun provideExoPlayer(@ApplicationContext context: Context): ExoPlayer {
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()
        return SimpleExoPlayer
            .Builder(context)
            .build().apply {
                setAudioAttributes(audioAttributes, true)
                setHandleAudioBecomingNoisy(true)
            }
    }
}