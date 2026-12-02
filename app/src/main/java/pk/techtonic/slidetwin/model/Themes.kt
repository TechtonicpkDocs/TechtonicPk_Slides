package pk.techtonic.slidetwin.model

import android.graphics.Color

/**
 * The 8 v1.4 themes, with their exact colours from slidetwin-v1.4.html.
 * The HTML uses a linear-gradient(135deg, start, end) background;
 * native draws the same gradient with a GradientDrawable.
 */
enum class SlideTheme(
    val value: String,
    val gradientStart: Int,
    val gradientEnd: Int,
    val textColor: Int,
    val goldColor: Int,
    val isLight: Boolean
) {
    GREEN(
        "theme-green",
        Color.parseColor("#0B3D2E"), Color.parseColor("#145A3C"),
        Color.parseColor("#FFFFFF"), Color.parseColor("#C9A227"), false
    ),
    NAVY(
        "theme-navy",
        Color.parseColor("#0F2040"), Color.parseColor("#1B3A6B"),
        Color.parseColor("#FFFFFF"), Color.parseColor("#C9A227"), false
    ),
    LIGHT(
        "theme-light",
        Color.parseColor("#FFFFFF"), Color.parseColor("#FFFFFF"),
        Color.parseColor("#1A1A1A"), Color.parseColor("#C9A227"), true
    ),
    GOLD(
        "theme-gold",
        Color.parseColor("#241A05"), Color.parseColor("#4A3608"),
        Color.parseColor("#F7EFDC"), Color.parseColor("#E8C15A"), false
    ),
    TEAL(
        "theme-teal",
        Color.parseColor("#06383A"), Color.parseColor("#0E5E63"),
        Color.parseColor("#EAF7F5"), Color.parseColor("#E9C46A"), false
    ),
    MAROON(
        "theme-maroon",
        Color.parseColor("#3D0A12"), Color.parseColor("#701B28"),
        Color.parseColor("#FBF1F2"), Color.parseColor("#E8C15A"), false
    ),
    CHARCOAL(
        "theme-charcoal",
        Color.parseColor("#1D2126"), Color.parseColor("#3A4049"),
        Color.parseColor("#F2F3F5"), Color.parseColor("#D9A441"), false
    ),
    ACADEMIC(
        "theme-academic",
        Color.parseColor("#F2F6FC"), Color.parseColor("#DCE8F7"),
        Color.parseColor("#14264A"), Color.parseColor("#1E5AA8"), true
    );

    companion object {
        fun fromValue(v: String?): SlideTheme =
            values().firstOrNull { it.value == v } ?: GREEN

        val ALL: List<SlideTheme> = values().toList()
    }
}

/** Same colour with the given opacity (0f..1f) — for sub text and rules. */
fun withAlpha(color: Int, alpha: Float): Int {
    val a = (Color.alpha(color) * alpha).toInt().coerceIn(0, 255)
    return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
}
