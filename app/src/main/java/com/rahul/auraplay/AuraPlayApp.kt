package com.rahul.auraplay

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.rahul.auraplay.data.AuraPreferencesRepository

class AuraPlayApp : Application(), ImageLoaderFactory {

    lateinit var preferencesRepository: AuraPreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = AuraPreferencesRepository(applicationContext)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("video_thumbs"))
                    .maxSizePercent(0.05)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
