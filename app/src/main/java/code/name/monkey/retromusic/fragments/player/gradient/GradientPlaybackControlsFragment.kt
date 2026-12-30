/*
 * Copyright (c) 2020 Hemanth Savarla.
 *
 * Licensed under the GNU General Public License v3
 *
 * This is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 */
package code.name.monkey.retromusic.fragments.player.gradient

import android.graphics.PorterDuff
import android.graphics.drawable.AnimatedVectorDrawable
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import androidx.appcompat.widget.PopupMenu
import androidx.lifecycle.lifecycleScope
import code.name.monkey.appthemehelper.util.ColorUtil
import code.name.monkey.appthemehelper.util.VersionUtils
import code.name.monkey.retromusic.R
import code.name.monkey.retromusic.extensions.applyColor
import code.name.monkey.retromusic.extensions.ripAlpha
import code.name.monkey.retromusic.fragments.LibraryViewModel
import code.name.monkey.retromusic.fragments.base.StandardPlayerControlsFragment
import code.name.monkey.retromusic.helper.MusicPlayerRemote
import code.name.monkey.retromusic.util.PreferenceUtil
import code.name.monkey.retromusic.util.color.MediaNotificationProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class GradientPlaybackControlsFragment :
    StandardPlayerControlsFragment(R.layout.fragment_gradient_controls),
    PopupMenu.OnMenuItemClickListener {

    private val libraryViewModel: LibraryViewModel by activityViewModel()

    private val playerMenu: View?
        get() = controlsView?.findViewById(R.id.playerMenu)

    private val songFavourite: View?
        get() = controlsView?.findViewById(R.id.songFavourite)

    override val playDrawableRes: Int = R.drawable.ic_play_arrow_white_64dp
    override val pauseDrawableRes: Int = R.drawable.ic_pause_white_64dp

    override fun setUpExtraControls() {
        playerMenu?.setOnClickListener {
            val popupMenu = PopupMenu(requireContext(), it)
            popupMenu.setOnMenuItemClickListener(this)
            popupMenu.inflate(R.menu.menu_player)
            popupMenu.menu.findItem(R.id.action_toggle_favorite).isVisible = false
            popupMenu.menu.findItem(R.id.action_toggle_lyrics).isChecked = PreferenceUtil.showLyrics
            popupMenu.show()
        }
        songFavourite?.setOnClickListener {
            (parentFragment as? GradientPlayerFragment)?.onFavoriteToggled()
        }
    }

    override fun onMenuItemClick(item: MenuItem?): Boolean {
        if (item == null) return false
        return (parentFragment as? GradientPlayerFragment)?.onMenuItemClick(item) ?: false
    }

    public override fun show() {}

    public override fun hide() {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        updateIsFavoriteIcon()
    }

    override fun onFavoriteStateChanged() {
        updateIsFavoriteIcon(animate = true)
    }

    override fun setColor(color: MediaNotificationProcessor) {
        lastPlaybackControlsColor = color.primaryTextColor
        lastDisabledPlaybackControlsColor = ColorUtil.withAlpha(color.primaryTextColor, 0.3f)

        titleView?.setTextColor(lastPlaybackControlsColor)
        textView?.setTextColor(lastDisabledPlaybackControlsColor)
        (playPauseButton as? ImageView)?.setColorFilter(
            lastPlaybackControlsColor,
            PorterDuff.Mode.SRC_IN
        )
        (nextButton as? ImageView)?.setColorFilter(
            lastPlaybackControlsColor,
            PorterDuff.Mode.SRC_IN
        )
        (previousButton as? ImageView)?.setColorFilter(
            lastPlaybackControlsColor,
            PorterDuff.Mode.SRC_IN
        )
        (songFavourite as? ImageView)?.setColorFilter(
            lastPlaybackControlsColor,
            PorterDuff.Mode.SRC_IN
        )
        (playerMenu as? ImageView)?.setColorFilter(
            lastPlaybackControlsColor,
            PorterDuff.Mode.SRC_IN
        )
        songCurrentProgress?.setTextColor(lastDisabledPlaybackControlsColor)
        songTotalTime?.setTextColor(lastDisabledPlaybackControlsColor)
        songInfoView?.setTextColor(lastDisabledPlaybackControlsColor)

        volumeFragment?.setTintableColor(lastPlaybackControlsColor.ripAlpha())
        progressSlider?.applyColor(lastPlaybackControlsColor.ripAlpha())

        updatePrevNextColor()
    }

    private fun updateIsFavoriteIcon(animate: Boolean = false) {
        lifecycleScope.launch(Dispatchers.IO) {
            val isFavorite: Boolean =
                libraryViewModel.isSongFavorite(MusicPlayerRemote.currentSong.id)
            withContext(Dispatchers.Main) {
                val icon = if (animate && VersionUtils.hasMarshmallow()) {
                    if (isFavorite) R.drawable.avd_favorite else R.drawable.avd_unfavorite
                } else {
                    if (isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border
                }
                (songFavourite as? ImageView)?.apply {
                    setImageResource(icon)
                    drawable?.also {
                        if (it is AnimatedVectorDrawable) {
                            it.start()
                        }
                    }
                }
            }
        }
    }
}
