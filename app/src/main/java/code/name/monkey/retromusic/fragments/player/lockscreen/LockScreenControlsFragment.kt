/*
 * Copyright (c) 2020 Hemanth Savarla.
 *
 * Licensed under the GNU General Public License v3
 *
 * This is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 */
package code.name.monkey.retromusic.fragments.player.lockscreen

import android.view.animation.DecelerateInterpolator
import code.name.monkey.appthemehelper.util.ATHUtil
import code.name.monkey.appthemehelper.util.ColorUtil
import code.name.monkey.appthemehelper.util.MaterialValueHelper
import code.name.monkey.appthemehelper.util.TintHelper
import code.name.monkey.retromusic.R
import code.name.monkey.retromusic.extensions.applyColor
import code.name.monkey.retromusic.extensions.ripAlpha
import code.name.monkey.retromusic.extensions.textColorSecondary
import code.name.monkey.retromusic.fragments.base.StandardPlayerControlsFragment
import code.name.monkey.retromusic.model.Song
import code.name.monkey.retromusic.util.PreferenceUtil
import code.name.monkey.retromusic.util.color.MediaNotificationProcessor

class LockScreenControlsFragment :
    StandardPlayerControlsFragment(R.layout.fragment_lock_screen_playback_controls) {

    override val selectText: Boolean = false
    override val linkTitleToAlbum: Boolean = false
    override val linkTextToArtist: Boolean = false

    override fun subtitleFor(song: Song): String =
        String.format("%s - %s", song.artistName, song.albumName)

    override fun setColor(color: MediaNotificationProcessor) {
        val ctx = context ?: return

        val colorBg = ATHUtil.resolveColor(ctx, android.R.attr.colorBackground)
        if (ColorUtil.isColorLight(colorBg)) {
            lastPlaybackControlsColor = MaterialValueHelper.getSecondaryTextColor(ctx, true)
            lastDisabledPlaybackControlsColor =
                MaterialValueHelper.getSecondaryDisabledTextColor(ctx, true)
        } else {
            lastPlaybackControlsColor = MaterialValueHelper.getPrimaryTextColor(ctx, false)
            lastDisabledPlaybackControlsColor =
                MaterialValueHelper.getPrimaryDisabledTextColor(ctx, false)
        }

        val colorFinal = (if (PreferenceUtil.isAdaptiveColor) {
            color.primaryTextColor
        } else {
            textColorSecondary()
        }).ripAlpha()

        volumeFragment?.setTintable(colorFinal)
        progressSlider?.applyColor(colorFinal)

        updateRepeatState()
        updateShuffleState()
        updatePrevNextColor()

        val isDark = ColorUtil.isColorLight(colorFinal)
        textView?.setTextColor(colorFinal)

        playPauseButton?.let { button ->
            TintHelper.setTintAuto(
                button,
                MaterialValueHelper.getPrimaryTextColor(ctx, isDark),
                false
            )
            TintHelper.setTintAuto(button, colorFinal, true)
        }
    }

    public override fun show() {
        playPauseButton?.let { button ->
            button.animate()
                .scaleX(1f)
                .scaleY(1f)
                .rotation(360f)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    public override fun hide() {
        playPauseButton?.apply {
            scaleX = 0f
            scaleY = 0f
            rotation = 0f
        }
    }
}
