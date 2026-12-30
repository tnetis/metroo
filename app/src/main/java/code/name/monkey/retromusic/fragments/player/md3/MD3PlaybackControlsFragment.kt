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
package code.name.monkey.retromusic.fragments.player.md3

import code.name.monkey.appthemehelper.util.ATHUtil
import code.name.monkey.appthemehelper.util.ColorUtil
import code.name.monkey.appthemehelper.util.MaterialValueHelper
import code.name.monkey.appthemehelper.util.TintHelper
import code.name.monkey.retromusic.R
import code.name.monkey.retromusic.extensions.accentColor
import code.name.monkey.retromusic.extensions.animateRadius
import code.name.monkey.retromusic.extensions.animateToCircle
import code.name.monkey.retromusic.extensions.applyColor
import code.name.monkey.retromusic.extensions.ripAlpha
import code.name.monkey.retromusic.fragments.base.StandardPlayerControlsFragment
import code.name.monkey.retromusic.helper.MusicPlayerRemote
import code.name.monkey.retromusic.util.color.MediaNotificationProcessor
import com.google.android.material.card.MaterialCardView

class MD3PlaybackControlsFragment :
    StandardPlayerControlsFragment(R.layout.fragment_md3_player_playback_controls) {

    override val playDrawableRes: Int = R.drawable.ic_play_arrow_outline_small
    override val pauseDrawableRes: Int = R.drawable.ic_pause_outline_small

    override fun setUpExtraControls() {
        updatePlayPauseDrawableState()
    }

    override fun updatePlayPauseDrawableState() {
        super.updatePlayPauseDrawableState()
        val card = controlsView?.findViewById<MaterialCardView>(R.id.playPauseCard) ?: return
        if (MusicPlayerRemote.isPlaying) {
            card.animateRadius(40F)
        } else {
            card.animateToCircle()
        }
    }

    override fun setColor(color: MediaNotificationProcessor) {
        val colorBg = ATHUtil.resolveColor(requireContext(), android.R.attr.colorBackground)
        if (ColorUtil.isColorLight(colorBg)) {
            lastPlaybackControlsColor =
                MaterialValueHelper.getSecondaryTextColor(requireContext(), true)
            lastDisabledPlaybackControlsColor =
                MaterialValueHelper.getSecondaryDisabledTextColor(requireContext(), true)
        } else {
            lastPlaybackControlsColor =
                MaterialValueHelper.getPrimaryTextColor(requireContext(), false)
            lastDisabledPlaybackControlsColor =
                MaterialValueHelper.getPrimaryDisabledTextColor(requireContext(), false)
        }

        val colorFinal = accentColor().ripAlpha()

        playPauseButton?.let { button ->
            TintHelper.setTintAuto(
                button,
                MaterialValueHelper.getPrimaryTextColor(
                    requireContext(),
                    ColorUtil.isColorLight(colorFinal)
                ),
                false
            )
        }
        controlsView?.findViewById<MaterialCardView>(R.id.playPauseCard)
            ?.setCardBackgroundColor(colorFinal)

        progressSlider?.applyColor(colorFinal)
        volumeFragment?.setTintable(colorFinal)
        updateRepeatState()
        updateShuffleState()
        updatePrevNextColor()
        updatePlayPauseDrawableState()
    }

    public override fun show() {}

    public override fun hide() {}
}
