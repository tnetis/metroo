package code.name.monkey.retromusic.theme

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Build
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import code.name.monkey.retromusic.R

/**
 * App-owned replacement for the old appthemehelper ThemeStore. It keeps the same
 * SharedPreferences file/keys so existing users keep their selected accent.
 */
object AccentStore {
    private const val PREFS_NAME = "[[kabouzeid_app-theme-helper]]"
    private const val KEY_ACCENT_COLOR = "accent_color"
    private const val KEY_WALLPAPER_COLOR_LIGHT = "wallpaper_color_light"
    private const val KEY_WALLPAPER_COLOR_DARK = "wallpaper_color_dark"
    private const val KEY_VALUES_CHANGED = "values_changed"
    private const val KEY_IS_CONFIGURED = "is_configured"
    private const val KEY_IS_CONFIGURED_VERSION = "is_configured_version"
    private const val KEY_APPLY_PRIMARY_NAVBAR = "apply_primary_navbar"
    private const val KEY_MATERIAL_YOU = "material_you"
    private const val KEY_DESATURATED = "desaturated_color"
    private const val KEY_WALLPAPER_ACCENT = "wallpaper_accent"

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isConfigured(context: Context, version: Int): Boolean {
        val prefs = prefs(context)
        val lastVersion = prefs.getInt(KEY_IS_CONFIGURED_VERSION, -1)
        if (version > lastVersion) {
            prefs.edit { putInt(KEY_IS_CONFIGURED_VERSION, version) }
            return false
        }
        return true
    }

    fun setDefaultTheme(context: Context) {
        prefs(context).edit(commit = true) {
            putInt(KEY_ACCENT_COLOR, ContextCompat.getColor(context, R.color.md_deep_purple_A200))
            putBoolean(KEY_APPLY_PRIMARY_NAVBAR, true)
            putLong(KEY_VALUES_CHANGED, System.currentTimeMillis())
            putBoolean(KEY_IS_CONFIGURED, true)
        }
    }

    fun markChanged(context: Context) {
        prefs(context).edit(commit = true) {
            putLong(KEY_VALUES_CHANGED, System.currentTimeMillis())
            putBoolean(KEY_IS_CONFIGURED, true)
        }
    }

    fun changedSince(context: Context, since: Long): Boolean =
        prefs(context).getBoolean(KEY_IS_CONFIGURED, false) &&
                prefs(context).getLong(KEY_VALUES_CHANGED, -1) > since

    fun setAccentColor(context: Context, @ColorInt color: Int) {
        prefs(context).edit(commit = true) {
            putInt(KEY_ACCENT_COLOR, color)
            putLong(KEY_VALUES_CHANGED, System.currentTimeMillis())
            putBoolean(KEY_IS_CONFIGURED, true)
        }
    }

    fun setWallpaperColor(context: Context, @ColorInt color: Int) {
        prefs(context).edit(commit = true) {
            if (ColorUtil.isColorLight(color)) {
                putInt(KEY_WALLPAPER_COLOR_DARK, color)
                putInt(KEY_WALLPAPER_COLOR_LIGHT, ColorUtil.getReadableColorLight(color, Color.WHITE))
            } else {
                putInt(KEY_WALLPAPER_COLOR_LIGHT, color)
                putInt(KEY_WALLPAPER_COLOR_DARK, ColorUtil.getReadableColorDark(color, Color.parseColor("#202124")))
            }
            putLong(KEY_VALUES_CHANGED, System.currentTimeMillis())
            putBoolean(KEY_IS_CONFIGURED, true)
        }
    }

    @ColorInt
    fun accentColor(context: Context): Int {
        if (isMD3Enabled(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ContextCompat.getColor(context, R.color.m3_accent_color)
        }
        val desaturated = prefs(context).getBoolean(KEY_DESATURATED, false)
        val color = if (isWallpaperAccentEnabled(context)) {
            wallpaperColor(context, ATHUtil.isWindowBackgroundDark(context))
        } else {
            prefs(context).getInt(
                KEY_ACCENT_COLOR,
                ATHUtil.resolveColor(context, androidx.appcompat.R.attr.colorAccent, Color.parseColor("#263238"))
            )
        }
        return if (ATHUtil.isWindowBackgroundDark(context) && desaturated) {
            ColorUtil.desaturateColor(color, 0.4f)
        } else color
    }

    @ColorInt
    fun wallpaperColor(context: Context, isDarkMode: Boolean): Int {
        return prefs(context).getInt(
            if (isDarkMode) KEY_WALLPAPER_COLOR_DARK else KEY_WALLPAPER_COLOR_LIGHT,
            ATHUtil.resolveColor(context, androidx.appcompat.R.attr.colorAccent, Color.parseColor("#263238"))
        )
    }

    fun isMD3Enabled(context: Context): Boolean {
        return PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(KEY_MATERIAL_YOU, Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
    }

    private fun isWallpaperAccentEnabled(context: Context): Boolean {
        return PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(KEY_WALLPAPER_ACCENT, false)
    }
}
