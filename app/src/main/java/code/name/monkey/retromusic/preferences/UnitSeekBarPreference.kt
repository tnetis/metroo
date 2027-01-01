package code.name.monkey.retromusic.preferences

import android.content.Context
import android.text.Editable
import android.util.AttributeSet
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.content.withStyledAttributes
import androidx.core.widget.doAfterTextChanged
import androidx.preference.PreferenceViewHolder
import androidx.preference.SeekBarPreference
import code.name.monkey.retromusic.R
import code.name.monkey.retromusic.theme.AccentStore
import code.name.monkey.retromusic.theme.TintHelper

class UnitSeekBarPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = -1,
    defStyleRes: Int = -1
) : SeekBarPreference(context, attrs, defStyleAttr, defStyleRes) {

    var unit: String = ""

    init {
        context.withStyledAttributes(attrs, R.styleable.UnitSeekBarPreference, 0, 0) {
            getString(R.styleable.UnitSeekBarPreference_prefUnit)?.let { unit = it }
        }
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        (holder.findViewById(androidx.preference.R.id.seekbar) as? SeekBar)?.let {
            TintHelper.setTintAuto(it, AccentStore.accentColor(context), false)
        }
        (holder.findViewById(androidx.preference.R.id.seekbar_value) as? TextView)?.apply {
            appendUnit(editableText)
            doAfterTextChanged { appendUnit(it) }
        }
    }

    private fun TextView.appendUnit(editable: Editable?) {
        if (!editable.toString().endsWith(unit)) append(unit)
    }
}
