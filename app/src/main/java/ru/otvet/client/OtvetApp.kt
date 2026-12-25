package ru.otvet.client

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.SvgDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import ru.otvet.client.data.network.ApiClient
import ru.otvet.client.data.network.BlocklistManager
import ru.otvet.client.data.network.InteractionLogManager
import ru.otvet.client.data.network.SessionManager

class OtvetApp : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        SessionManager.init(this)
        BlocklistManager.init(this)
        InteractionLogManager.init(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { ApiClient.imageOkHttpClient }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(120L * 1024L * 1024L)
                    .build()
            }
            .components {
                add(SvgDecoder.Factory())
            }
            .crossfade(true)
            .build()
    }
}
