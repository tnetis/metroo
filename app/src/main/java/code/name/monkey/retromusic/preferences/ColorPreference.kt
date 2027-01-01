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
    private var circleColor: Int = 0
    private var borderColor: Int = 0

    init {
        isPersistent = false
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        rootView = holder.itemView
        invalidateColor()
    }

    fun setColor(color: Int, border: Int) {
        circleColor = color
        borderColor = border
        invalidateColor()
    }

    private fun invalidateColor() {
        val circle = rootView?.findViewById<View>(R.id.circle) ?: return
        if (circleColor != 0) {
            circle.visibility = View.VISIBLE
            val stroke = (2 * circle.resources.displayMetrics.density).toInt()
            val drawable = GradientDrawable()
            drawable.shape = GradientDrawable.OVAL
            drawable.setColor(circleColor)
            drawable.setStroke(stroke, borderColor)
            circle.background = drawable
        } else {
            circle.visibility = View.GONE
        }
    }
}
