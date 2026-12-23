package com.localvideo.player

import android.app.Application
import com.localvideo.player.data.MediaStoreRepository
import com.localvideo.player.data.SettingsDataStore
import com.localvideo.player.data.ThumbnailLoader
import com.localvideo.player.data.db.AppDatabase

class LocalVideoApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val settingsStore: SettingsDataStore by lazy { SettingsDataStore(this) }
    val mediaRepository: MediaStoreRepository by lazy { MediaStoreRepository(this, database.videoDao()) }
    val thumbnailLoader: ThumbnailLoader by lazy { ThumbnailLoader(this) }
}
