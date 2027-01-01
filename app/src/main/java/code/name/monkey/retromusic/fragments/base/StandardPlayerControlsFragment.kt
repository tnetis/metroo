package code.name.monkey.retromusic.fragments.base

import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import androidx.lifecycle.lifecycleScope
import code.name.monkey.retromusic.R
import code.name.monkey.retromusic.extensions.getSongInfo
import code.name.monkey.retromusic.extensions.hide
import code.name.monkey.retromusic.extensions.show
import code.name.monkey.retromusic.helper.MusicPlayerRemote
import code.name.monkey.retromusic.helper.PlayPauseButtonOnClickHandler
import code.name.monkey.retromusic.model.Song
import code.name.monkey.retromusic.util.PreferenceUtil
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.slider.Slider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shared implementation for the playback-control fragments of every player theme.
 *
 * Views are looked up by the ids shared across the theme layouts, so themes no
 * longer duplicate ViewBinding plumbing, play/pause handlers, song updates and
 * the common [AbsPlayerControlsFragment] callbacks. Theme-specific styling
 * (colors, icons, animations) stays in the small subclasses.
 */
abstract class StandardPlayerControlsFragment(@LayoutRes layout: Int) :
    AbsPlayerControlsFragment(layout) {

    protected var controlsView: View? = null
        private set

    override val shuffleButton: ImageButton?
        get() = controlsView?.findViewById(R.id.shuffleButton)

    override val repeatButton: ImageButton?
        get() = controlsView?.findViewById(R.id.repeatButton)

    override val nextButton: ImageButton?
        get() = controlsView?.findViewById(R.id.nextButton)

    override val previousButton: ImageButton?
        get() = controlsView?.findViewById(R.id.previousButton)

    private val progressView: View?
        get() = controlsView?.findViewById(R.id.progressSlider)

    override val progressSlider: Slider?
        get() = progressView as? Slider

    override val seekBar: SeekBar?
        get() = progressView as? SeekBar

    override val songTotalTime: TextView?
        get() = controlsView?.findViewById(R.id.songTotalTime)

    override val songCurrentProgress: TextView?
        get() = controlsView?.findViewById(R.id.songCurrentProgress)

    protected val playPauseButton: View?
        get() = controlsView?.findViewById(R.id.playPauseButton)

    protected val titleView: TextView?
        get() = controlsView?.findViewById(R.id.title)

    protected val textView: TextView?
        get() = controlsView?.findViewById(R.id.text)

    protected val songInfoView: TextView?
        get() = controlsView?.findViewById(R.id.songInfo)

    @DrawableRes
    protected open val playDrawableRes: Int = R.drawable.ic_play_arrow_white_32dp

    @DrawableRes
    protected open val pauseDrawableRes: Int = R.drawable.ic_pause

    /** Use the bounce feedback on play/pause instead of the plain click handler. */
    protected open val bounceOnPlayPause: Boolean = false

    protected open val selectTitle: Boolean = true
    protected open val selectText: Boolean = true
    protected open val linkTitleToAlbum: Boolean = true
    protected open val linkTextToArtist: Boolean = true

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        controlsView = view
        super.onViewCreated(view, savedInstanceState)
        setUpTitleViews()
        setUpPlayPause()
        setUpExtraControls()
    }

    /** Hook for theme-specific wiring (favorite button, menu, initial tint...). */
    protected open fun setUpExtraControls() {}

    protected open fun setUpTitleViews() {
        titleView?.let { title ->
            if (selectTitle) title.isSelected = true
            if (linkTitleToAlbum) title.setOnClickListener { goToAlbum(requireActivity()) }
        }
        textView?.let { text ->
            if (selectText) text.isSelected = true
            if (linkTextToArtist) text.setOnClickListener { goToArtist(requireActivity()) }
        }
    }

    protected open fun setUpPlayPause() {
        val button = playPauseButton ?: return
        if (bounceOnPlayPause) {
            button.setOnClickListener {
                if (MusicPlayerRemote.isPlaying) {
                    MusicPlayerRemote.pauseSong()
                } else {
                    MusicPlayerRemote.resumePlaying()
                }
                it.showBounceAnimation()
            }
        } else {
            button.setOnClickListener(PlayPauseButtonOnClickHandler())
        }
    }

    protected open fun updatePlayPauseDrawableState() {
        val button = playPauseButton ?: return
        val res = if (MusicPlayerRemote.isPlaying) pauseDrawableRes else playDrawableRes
        when (button) {
            is ImageView -> button.setImageResource(res)
            is FloatingActionButton -> button.setImageResource(res)
        }
    }

    protected open fun subtitleFor(song: Song): String = song.artistName

    protected open fun updateSong() {
        val song = MusicPlayerRemote.currentSong
        titleView?.text = song.title
        textView?.text = subtitleFor(song)
        updateSongInfo(song)
    }

    private var songInfoJob: Job? = null

    protected fun updateSongInfo(song: Song) {
        val info = songInfoView ?: return
        songInfoJob?.cancel()
        if (PreferenceUtil.isSongInfo) {
            info.show()
            songInfoJob = viewLifecycleOwner.lifecycleScope.launch {
                val value = withContext(Dispatchers.IO) { getSongInfo(song) }
                if (MusicPlayerRemote.currentSong.id == song.id) {
                    songInfoView?.text = value
                }
            }
        } else {
            info.hide()
        }
    }

    override fun onServiceConnected() {
        updatePlayPauseDrawableState()
        updateRepeatState()
        updateShuffleState()
        updateSong()
    }

    override fun onPlayingMetaChanged() {
        super.onPlayingMetaChanged()
        updateSong()
    }

    override fun onPlayStateChanged() {
        updatePlayPauseDrawableState()
    }

    override fun onRepeatModeChanged() {
        updateRepeatState()
    }

    override fun onShuffleModeChanged() {
        updateShuffleState()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        songInfoJob?.cancel()
        songInfoJob = null
        controlsView = null
    }
}
