package code.name.monkey.retromusic.transform

import android.view.View
import androidx.viewpager.widget.ViewPager
import kotlin.math.abs
import kotlin.math.min

/**
 * Subtle iOS-like page transition for the album cover pager: outgoing pages
 * shrink and fade slightly while scrolling, instead of sliding flat.
 */
class SmoothCoverPagerTransformer : ViewPager.PageTransformer {

    override fun transformPage(page: View, position: Float) {
        val absPosition = min(abs(position), 1f)
        page.apply {
            scaleX = 1f - 0.05f * absPosition
            scaleY = 1f - 0.05f * absPosition
            alpha = 1f - 0.25f * absPosition
            translationX = -position * width * 0.04f
        }
    }
}
