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
package code.name.monkey.retromusic.fragments.player.blur

import android.graphics.Color
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat
import code.name.monkey.appthemehelper.util.ColorUtil
import code.name.monkey.appthemehelper.util.MaterialValueHelper
import code.name.monkey.appthemehelper.util.TintHelper
import code.name.monkey.retromusic.R
import code.name.monkey.retromusic.extensions.applyColor
import code.name.monkey.retromusic.fragments.base.StandardPlayerControlsFragment
import code.name.monkey.retromusic.model.Song
import code.name.monkey.retromusic.util.color.MediaNotificationProcessor

class BlurPlaybackControlsFragment :
    StandardPlayerControlsFragment(R.layout.fragment_blur_player_playback_controls) {

    override val bounceOnPlayPause: Boolean = true

    override fun subtitleFor(song: Song): String =
        String.format("%s \u2022 %s", song.artistName, song.albumName)

    override fun setColor(color: MediaNotificationProcessor) {
        lastPlaybackControlsColor = Color.WHITE
        lastDisabledPlaybackControlsColor = ContextCompat.getColor(
            requireContext(),
            code.name.monkey.appthemehelper.R.color.md_grey_500
        )

        titleView?.setTextColor(lastPlaybackControlsColor)
        songCurrentProgress?.setTextColor(lastPlaybackControlsColor)
        songTotalTime?.setTextColor(lastPlaybackControlsColor)

        updateRepeatState()
        updateShuffleState()
        updatePrevNextColor()

        textView?.setTextColor(lastPlaybackControlsColor)
        songInfoView?.setTextColor(lastDisabledPlaybackControlsColor)

        progressSlider?.applyColor(lastPlaybackControlsColor)
        volumeFragment?.setTintableColor(lastPlaybackControlsColor)
        playPauseButton?.let { button ->
            TintHelper.setTintAuto(
                button,
                MaterialValueHelper.getPrimaryTextColor(
                    context,
                    ColorUtil.isColorLight(lastPlaybackControlsColor)
                ),
                false
            )
            TintHelper.setTintAuto(button, lastPlaybackControlsColor, true)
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
