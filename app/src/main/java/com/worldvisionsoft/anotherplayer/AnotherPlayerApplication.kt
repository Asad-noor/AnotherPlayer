package com.worldvisionsoft.anotherplayer

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import dagger.hilt.android.HiltAndroidApp
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath

@HiltAndroidApp
class AnotherPlayerApplication :
    Application(),
    SingletonImageLoader.Factory {
    /**
     * Artwork is remote, and a catalogue is mostly artwork.
     *
     * Configured here rather than at the call sites so that every image in the application
     * shares one memory and disk cache. A disk cache matters more than usual: cover art does
     * not change, and re-fetching it on every launch is the difference between a catalogue
     * that appears instantly and one that fills in.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader
            .Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { artworkHttpClient() })) }
            .crossfade(true)
            .diskCache {
                DiskCache
                    .Builder()
                    .directory(cacheDir.resolve("artwork").toOkioPath())
                    .maxSizeBytes(ARTWORK_CACHE_BYTES)
                    .build()
            }.build()

    /**
     * Identifies the application to the hosts serving the artwork.
     *
     * Wikimedia, which hosts the poster art in this catalogue, rejects requests carrying a
     * generic user agent with HTTP 403 — their policy requires a descriptive one naming the
     * client. The default OkHttp agent is refused, and the failure is silent from the user
     * interface's side because a failed image simply falls back to a placeholder.
     */
    private fun artworkHttpClient(): OkHttpClient = OkHttpClient
        .Builder()
        .addInterceptor { chain ->
            chain.proceed(
                chain
                    .request()
                    .newBuilder()
                    .header("User-Agent", ARTWORK_USER_AGENT)
                    .build(),
            )
        }.build()

    private companion object {
        const val ARTWORK_CACHE_BYTES = 64L * 1024 * 1024
        const val ARTWORK_USER_AGENT =
            "AnotherPlayer/1.0 (open-source Android sample; contact via repository)"
    }
}
