package code.name.monkey.retromusic.util

import android.provider.Settings
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.Interpolator
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import code.name.monkey.retromusic.App
import code.name.monkey.retromusic.BuildConfig

/**
 * Central motion policy.
 *
 * The iOS-inspired curves/durations only take effect in nightly builds
 * ([BuildConfig.NIGHTLY_MOTION]); other variants keep the platform defaults.
 * The user toggle ([PreferenceUtil.disableAnimations]) and the system animator
 * scale are respected in every variant.
 */
object AppMotion {

    private val standardInterpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
    private val emphasizedInterpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
    private val defaultInterpolator = AccelerateDecelerateInterpolator()

    fun isNightlyMotionEnabled(): Boolean =
        BuildConfig.NIGHTLY_MOTION && !PreferenceUtil.disableAnimations

    fun areAnimationsEnabled(): Boolean =
        !PreferenceUtil.disableAnimations && systemScale() > 0f

    private fun systemScale(): Float = try {
        Settings.Global.getFloat(
            App.getContext().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    } catch (e: Exception) {
        1f
    }

    fun interpolator(): Interpolator =
        if (isNightlyMotionEnabled()) standardInterpolator else defaultInterpolator

    fun emphasizedInterpolator(): Interpolator =
        if (isNightlyMotionEnabled()) emphasizedInterpolator else defaultInterpolator

    fun duration(baseMs: Long): Long {
        if (PreferenceUtil.disableAnimations) return 0
        val scale = systemScale()
        if (scale == 0f) return 0
        val scaled = baseMs * scale
        // Nightly: stretch durations toward iOS-like timings (300ms -> ~350ms)
        return if (BuildConfig.NIGHTLY_MOTION) (scaled * 1.17).toLong().coerceAtLeast(1)
        else scaled.toLong()
    }

    /** Like [duration] but without the nightly stretch (continuous progress animators). */
    fun progressDuration(baseMs: Long): Long {
        if (PreferenceUtil.disableAnimations) return 0
        val scale = systemScale()
        if (scale == 0f) return 0
        return (baseMs * scale).toLong()
    }

    fun colorTransitionDuration(): Long {
        if (PreferenceUtil.disableAnimations) return 0
        val scale = systemScale()
        if (scale == 0f) return 0
        return if (BuildConfig.NIGHTLY_MOTION) (450 * scale).toLong()
        else (ViewUtil.RETRO_MUSIC_ANIM_TIME * scale).toLong()
    }

    /** Small press-and-settle spring for icon buttons (nightly only). */
    fun springPress(view: View) {
        if (!isNightlyMotionEnabled()) return
        view.animate().cancel()
        view.animate()
            .scaleX(0.88f)
            .scaleY(0.88f)
            .setDuration(duration(110))
            .setInterpolator(emphasizedInterpolator())
            .withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(duration(260))
                    .setInterpolator(OvershootInterpolator(1.4f))
                    .start()
            }
            .start()
    }
}
