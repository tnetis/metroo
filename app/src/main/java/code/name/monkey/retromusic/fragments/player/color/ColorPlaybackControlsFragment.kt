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
package code.name.monkey.retromusic.fragments.player.color

import android.animation.Animator
import android.graphics.Color
import android.view.View
import android.view.ViewAnimationUtils
import android.view.animation.DecelerateInterpolator
import code.name.monkey.appthemehelper.util.ColorUtil
import code.name.monkey.appthemehelper.util.TintHelper
import code.name.monkey.retromusic.R
import code.name.monkey.retromusic.extensions.applyColor
import code.name.monkey.retromusic.fragments.base.StandardPlayerControlsFragment
import code.name.monkey.retromusic.util.AppMotion
import code.name.monkey.retromusic.util.color.MediaNotificationProcessor
import kotlin.math.sqrt

class ColorPlaybackControlsFragment :
    StandardPlayerControlsFragment(R.layout.fragment_color_player_playback_controls) {

    override val bounceOnPlayPause: Boolean = true

    override val playDrawableRes: Int = R.drawable.ic_play_arrow

    override fun setUpPlayPause() {
        playPauseButton?.let { button ->
            TintHelper.setTintAuto(button, Color.WHITE, true)
            TintHelper.setTintAuto(button, Color.BLACK, false)
        }
        super.setUpPlayPause()
    }

    override fun setColor(color: MediaNotificationProcessor) {
        playPauseButton?.let { button ->
            TintHelper.setTintAuto(button, color.primaryTextColor, true)
            TintHelper.setTintAuto(button, color.backgroundColor, false)
        }
        progressSlider?.applyColor(color.primaryTextColor)

        titleView?.setTextColor(color.primaryTextColor)
        textView?.setTextColor(color.secondaryTextColor)
        songInfoView?.setTextColor(color.secondaryTextColor)
        songCurrentProgress?.setTextColor(color.secondaryTextColor)
        songTotalTime?.setTextColor(color.secondaryTextColor)
        volumeFragment?.setTintableColor(color.primaryTextColor)

        lastPlaybackControlsColor = color.secondaryTextColor
        lastDisabledPlaybackControlsColor = ColorUtil.withAlpha(color.secondaryTextColor, 0.25f)

        updateRepeatState()
        updateShuffleState()
        updatePrevNextColor()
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

    fun createRevealAnimator(view: View): Animator {
        val button = playPauseButton!!
        val location = IntArray(2)
        button.getLocationOnScreen(location)
        val x = location[0] + button.measuredWidth / 2
        val y = location[1] + button.measuredHeight / 2
        val endRadius = sqrt((x * x + y * y).toFloat())
        val startRadius = button.measuredWidth.coerceAtMost(button.measuredHeight)
        return ViewAnimationUtils.createCircularReveal(
            view, x, y, startRadius.toFloat(),
            endRadius
        ).apply {
            duration = AppMotion.duration(300)
            interpolator = AppMotion.interpolator()
        }
    }
}
