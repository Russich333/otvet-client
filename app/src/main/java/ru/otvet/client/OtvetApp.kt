package ru.otvet.client

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.SvgDecoder
import ru.otvet.client.data.network.ApiClient
import ru.otvet.client.data.network.BlocklistManager
import ru.otvet.client.data.network.SessionManager

class OtvetApp : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        SessionManager.init(this)
        BlocklistManager.init(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { ApiClient.imageOkHttpClient }
            .components {
                add(SvgDecoder.Factory())
            }
            .crossfade(true)
            .build()
    }
}
