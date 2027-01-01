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
package code.name.monkey.retromusic.fragments.player.classic

import code.name.monkey.appthemehelper.util.ColorUtil
import code.name.monkey.appthemehelper.util.TintHelper
import code.name.monkey.retromusic.R
import code.name.monkey.retromusic.extensions.applyColor
import code.name.monkey.retromusic.fragments.base.StandardPlayerControlsFragment
import code.name.monkey.retromusic.util.color.MediaNotificationProcessor

class ClassicPlaybackControlsFragment :
    StandardPlayerControlsFragment(R.layout.fragment_classic_playback_controls) {

    override val playDrawableRes: Int = R.drawable.ic_play_arrow

    override fun setColor(color: MediaNotificationProcessor) {
        lastPlaybackControlsColor = color.primaryTextColor
        lastDisabledPlaybackControlsColor = ColorUtil.withAlpha(color.primaryTextColor, 0.3f)

        songInfoView?.setTextColor(color.primaryTextColor)
        songCurrentProgress?.setTextColor(lastPlaybackControlsColor)
        songTotalTime?.setTextColor(lastPlaybackControlsColor)
        progressSlider?.applyColor(color.primaryTextColor)
        volumeFragment?.setTintableColor(color.primaryTextColor)

        playPauseButton?.let { button ->
            TintHelper.setTintAuto(button, color.primaryTextColor, true)
            TintHelper.setTintAuto(button, color.backgroundColor, false)
        }

        updateRepeatState()
        updateShuffleState()
        updatePrevNextColor()
    }

    public override fun show() {}

    public override fun hide() {}
}
