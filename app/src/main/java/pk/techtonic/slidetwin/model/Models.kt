package pk.techtonic.slidetwin.model

import org.json.JSONArray
import org.json.JSONObject

/** Slide language / direction — mirrors deck.lang in slidetwin-v1.4.html. */
enum class DeckLang(val value: String) {
    URDU("ur"),
    ENGLISH("en");

    companion object {
        fun fromValue(v: String?): DeckLang = if (v == "en") ENGLISH else URDU
    }
}

/** App UI language — mirrors slidetwin_ui_lang in v1.4. */
enum class UiLang(val value: String) {
    URDU("ur"),
    ENGLISH("en");

    companion object {
        fun fromValue(v: String?): UiLang = if (v == "en") ENGLISH else URDU
    }
}

/** Text alignment on a slide. DEFAULT follows the deck language
 *  (Urdu = right, English = left), exactly as in v1.4. */
enum class Align(val value: String) {
    RIGHT("right"),
    CENTER("center"),
    LEFT("left"),
    DEFAULT("default");

    companion object {
        fun fromValue(v: String?): Align = when (v) {
            "right" -> RIGHT
            "center" -> CENTER
            "left" -> LEFT
            else -> DEFAULT
        }
    }
}

enum class LayoutGroup { BASIC, STRUCTURE, VISUAL, CLOSING }

/**
 * All 17 v1.4 layout values, in the same groups as the HTML picker.
 * The 18th layout, image+text split, is NOT a value here either —
 * it is the automatic mode when a photo is set (see SlideRenderer),
 * exactly as in v1.4.
 */
enum class Layout(val value: String, val group: LayoutGroup) {
    TITLE("title", LayoutGroup.BASIC),
    BULLETS("bullets", LayoutGroup.BASIC),
    TEXT("text", LayoutGroup.BASIC),
    DIVIDER("divider", LayoutGroup.STRUCTURE),
    TWOCOL("twocol", LayoutGroup.STRUCTURE),
    COMPARE("compare", LayoutGroup.STRUCTURE),
    TIMELINE("timeline", LayoutGroup.STRUCTURE),
    PROCESS("process", LayoutGroup.STRUCTURE),
    ORG("org", LayoutGroup.STRUCTURE),
    TABLE("table", LayoutGroup.STRUCTURE),
    STATS("stats", LayoutGroup.STRUCTURE),
    FULLIMG("fullimg", LayoutGroup.VISUAL),
    IMGCAP("imgcap", LayoutGroup.VISUAL),
    QUOTE("quote", LayoutGroup.VISUAL),
    CONCLUSION("conclusion", LayoutGroup.CLOSING),
    THANKS("thanks", LayoutGroup.CLOSING),
    CONTACT("contact", LayoutGroup.CLOSING);

    companion object {
        fun fromValue(v: String?): Layout =
            values().firstOrNull { it.value == v } ?: BULLETS

        /** Layouts the Phase 1 editor can render and edit. */
        val PHASE_1: List<Layout> = listOf(TITLE, BULLETS, TEXT)
    }
}

/**
 * One slide. Field names and defaults mirror the v1.4 slide object:
 * {layout, title, body, img, imgX, imgY, imgScale, fontScale,
 *  align, swapPhoto}. The photo is stored as an internal-storage
 * file path in [imgPath] (native equivalent of the HTML base64
 * data-URL in img) — "" means no photo.
 */
data class Slide(
    var layout: Layout = Layout.BULLETS,
    var title: String = "",
    var body: String = "",
    var imgPath: String = "",
    var imgX: Float = 0f,
    var imgY: Float = 0f,
    var imgScale: Float = 1f,
    var fontScale: Float = 1f,
    var align: Align = Align.DEFAULT,
    var swapPhoto: Boolean = false
) {
    val hasPhoto: Boolean get() = imgPath.isNotEmpty()

    /** Non-empty body lines, in order — mirrors nonEmpty() in v1.4. */
    fun bodyLines(): List<String> =
        body.split("\n").map { it.trim() }.filter { it.isNotEmpty() }

    fun toJson(): JSONObject = JSONObject().apply {
        put("layout", layout.value)
        put("title", title)
        put("body", body)
        put("imgPath", imgPath)
        put("imgX", imgX.toDouble())
        put("imgY", imgY.toDouble())
        put("imgScale", imgScale.toDouble())
        put("fontScale", fontScale.toDouble())
        put("align", align.value)
        put("swapPhoto", swapPhoto)
    }

    companion object {
        fun fromJson(o: JSONObject): Slide = Slide(
            layout = Layout.fromValue(o.optString("layout", "bullets")),
            title = o.optString("title", ""),
            body = o.optString("body", ""),
            imgPath = o.optString("imgPath", ""),
            imgX = o.optDouble("imgX", 0.0).toFloat(),
            imgY = o.optDouble("imgY", 0.0).toFloat(),
            imgScale = o.optDouble("imgScale", 1.0).toFloat(),
            fontScale = o.optDouble("fontScale", 1.0).toFloat(),
            align = Align.fromValue(o.optString("align", "default")),
            swapPhoto = o.optBoolean("swapPhoto", false)
        )
    }
}

/**
 * One deck. Mirrors the v1.4 deck object {title, lang, theme, slides}.
 * The JSON carries a version field ("v") for future migrations.
 */
data class Deck(
    var title: String = "SlideTwin",
    var lang: DeckLang = DeckLang.URDU,
    var theme: SlideTheme = SlideTheme.GREEN,
    var slides: MutableList<Slide> = mutableListOf()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("v", 1)
        put("title", title)
        put("lang", lang.value)
        put("theme", theme.value)
        put("slides", JSONArray().apply {
            slides.forEach { put(it.toJson()) }
        })
    }

    companion object {
        fun fromJson(o: JSONObject): Deck {
            val slides = mutableListOf<Slide>()
            val arr = o.optJSONArray("slides")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    slides.add(Slide.fromJson(arr.getJSONObject(i)))
                }
            }
            return Deck(
                title = o.optString("title", "SlideTwin"),
                lang = DeckLang.fromValue(o.optString("lang", "ur")),
                theme = SlideTheme.fromValue(o.optString("theme", "theme-green")),
                slides = slides
            )
        }

        fun empty(title: String): Deck = Deck(
            title = title,
            lang = DeckLang.URDU,
            theme = SlideTheme.GREEN,
            slides = mutableListOf(
                Slide(layout = Layout.TITLE, title = "", body = "")
            )
        )
    }
}
