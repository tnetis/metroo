package code.name.monkey.retromusic.preferences

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.View
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import code.name.monkey.retromusic.R

class ColorPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : Preference(context, attrs, defStyleAttr) {

    private var rootView: View? = null
    private var color: Int = 0
    private var border: Int = 0

    init {
        isPersistent = false
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        rootView = holder.itemView
        invalidateColor()
    }

    fun setColor(color: Int, border: Int) {
        this.color = color
        this.border = border
        invalidateColor()
    }

    private fun invalidateColor() {
        val circle = rootView?.findViewById<View>(R.id.circle) ?: return
        if (color != 0) {
            circle.visibility = View.VISIBLE
            val stroke = (2 * circle.resources.displayMetrics.density).toInt()
            circle.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
                setStroke(stroke, border)
            }
        } else {
            circle.visibility = View.GONE
        }
    }
}
