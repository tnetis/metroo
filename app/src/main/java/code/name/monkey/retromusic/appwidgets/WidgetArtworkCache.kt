package code.name.monkey.retromusic.appwidgets

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import androidx.palette.graphics.Palette
import code.name.monkey.retromusic.glide.RetroGlideExtension
import code.name.monkey.retromusic.glide.RetroGlideExtension.asBitmapPalette
import code.name.monkey.retromusic.glide.RetroGlideExtension.songCoverOptions
import code.name.monkey.retromusic.glide.palette.BitmapPaletteWrapper
import code.name.monkey.retromusic.model.Song
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.request.transition.Transition
import android.graphics.drawable.Drawable

/**
 * One shared, downscaled cover + palette per song for all home-screen widgets.
 *
 * Previously each widget re-decoded the full cover and re-extracted the palette
 * on every metadata/play-state change (5 widgets × Glide + Palette per track).
 */
object WidgetArtworkCache {

    const val ARTWORK_SIZE = 384

    data class Artwork(val bitmap: Bitmap, val palette: Palette)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pending = ArrayList<(Artwork?) -> Unit>()
    private var cachedKey: String? = null
    private var cachedArtwork: Artwork? = null
    private var loadingKey: String? = null
    private var target: Target<BitmapPaletteWrapper>? = null
    private var appContext: Context? = null

    private fun keyOf(song: Song) = "${song.id}:${song.dateModified}"

    fun load(context: Context, song: Song, onReady: (Artwork?) -> Unit) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { load(context, song, onReady) }
            return
        }
        val key = keyOf(song)
        if (cachedKey == key) {
            onReady(cachedArtwork)
            return
        }
        if (loadingKey == key) {
            pending.add(onReady)
            return
        }
        if (loadingKey != null) {
            // Another song was loading: drop its pending callbacks and request
            pending.clear()
            val ctx = appContext
            val oldTarget = target
            if (ctx != null && oldTarget != null) {
                Glide.with(ctx).clear(oldTarget)
            }
            target = null
        }
        pending.add(onReady)
        loadingKey = key
        val applicationContext = context.applicationContext
        appContext = applicationContext
        target = Glide.with(applicationContext)
            .asBitmapPalette()
            .songCoverOptions(song)
            .load(RetroGlideExtension.getSongModel(song))
            .centerCrop()
            .into(object : CustomTarget<BitmapPaletteWrapper>(ARTWORK_SIZE, ARTWORK_SIZE) {
                override fun onResourceReady(
                    resource: BitmapPaletteWrapper,
                    transition: Transition<in BitmapPaletteWrapper>?
                ) {
                    cachedKey = key
                    cachedArtwork = Artwork(resource.bitmap, resource.palette)
                    loadingKey = null
                    target = null
                    deliver(cachedArtwork)
                }

                override fun onLoadFailed(errorDrawable: Drawable?) {
                    loadingKey = null
                    target = null
                    deliver(null)
                }

                override fun onLoadCleared(placeholder: Drawable?) {}
            })
    }

    private fun deliver(artwork: Artwork?) {
        if (pending.isEmpty()) return
        val callbacks = pending.toList()
        pending.clear()
        callbacks.forEach { it(artwork) }
    }
}
