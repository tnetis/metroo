package code.name.monkey.retromusic.activities.base

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Menu
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import code.name.monkey.retromusic.theme.ATHUtil
import code.name.monkey.retromusic.theme.AccentStore
import code.name.monkey.retromusic.theme.ToolbarContentTintHelper

/**
 * App-owned base activity (replaces old ATE toolbar activity): tints toolbar
 * content and recreates the activity when the theme/accent changed.
 */
abstract class AppToolbarActivity : AppCompatActivity() {

    private var themeUpdateTime: Long = -1
    private var toolbar: Toolbar? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        themeUpdateTime = System.currentTimeMillis()
    }

    override fun onResume() {
        super.onResume()
        if (AccentStore.changedSince(this, themeUpdateTime)) {
            postRecreate()
        }
    }

    fun postRecreate() {
        Handler(Looper.getMainLooper()).post { recreate() }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        toolbar?.let {
            ToolbarContentTintHelper.handleOnCreateOptionsMenu(
                this, it, menu, getToolbarBackgroundColor(it)
            )
        }
        return super.onCreateOptionsMenu(menu)
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        toolbar?.let { ToolbarContentTintHelper.handleOnPrepareOptionsMenu(this, it) }
        return super.onPrepareOptionsMenu(menu)
    }

    override fun setSupportActionBar(toolbar: Toolbar?) {
        this.toolbar = toolbar
        super.setSupportActionBar(toolbar)
    }

    companion object {
        @JvmStatic
        fun getToolbarBackgroundColor(toolbar: Toolbar?): Int {
            return if (toolbar != null) {
                ATHUtil.resolveColor(toolbar.context, com.google.android.material.R.attr.colorSurface)
            } else {
                Color.BLACK
            }
        }
    }
}
