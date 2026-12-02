package pk.techtonic.slidetwin.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import pk.techtonic.slidetwin.model.Align
import pk.techtonic.slidetwin.model.Deck
import pk.techtonic.slidetwin.model.DeckLang
import pk.techtonic.slidetwin.model.Layout
import pk.techtonic.slidetwin.model.Slide
import pk.techtonic.slidetwin.model.withAlpha

/**
 * Renders one slide into a container, mirroring slideHTML() in
 * slidetwin-v1.4.html: brand, title, gold rule, body per layout,
 * footer (TECHTONICPK | deck title | page N / M), 16:9 stage.
 *
 * Phase 1 renders title / bullets / text / split fully. The other
 * 13 layouts fall back to the generic title + paragraph body until
 * Phase 2 implements their special rendering — the data model
 * already holds all 17 values, so no slide is ever lost.
 *
 * Font sizes mirror the HTML clamp() values: they are a percentage
 * of the slide width in dp, clamped to the HTML min/max, then
 * multiplied by the slide font scale, the auto-fit scale and (for
 * thumbnails) the size scale.
 */
object SlideRenderer {

    data class SlideViews(val root: View, val content: LinearLayout)

    private var nastaleeq: Typeface? = null
    private var nastaleeqTried = false

    fun nastaleeqTypeface(context: Context): Typeface? {
        if (!nastaleeqTried) {
            nastaleeqTried = true
            nastaleeq = try {
                Typeface.createFromAsset(context.assets, "fonts/JameelNooriNastaleeq.ttf")
            } catch (e: Exception) {
                null
            }
        }
        return nastaleeq
    }

    private fun clampSp(widthDp: Float, min: Float, vw: Float, max: Float): Float =
        (widthDp * vw / 100f).coerceIn(min, max)

    private fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value,
            context.resources.displayMetrics
        ).toInt()

    fun decodeSampled(path: String, reqWidthPx: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > reqWidthPx) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Measure whether the rendered content overflows the space
     * available above the footer. Mirrors the fitSlide() check in
     * v1.4 (scrollHeight > clientHeight). Callers shrink fitScale
     * by 0.05 and re-render, down to the 0.55 floor, max 12 passes.
     */
    fun contentOverflows(content: LinearLayout, availableHeightPx: Int): Boolean {
        if (content.width <= 0) return false
        val wSpec = View.MeasureSpec.makeMeasureSpec(content.width, View.MeasureSpec.EXACTLY)
        val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        content.measure(wSpec, hSpec)
        return content.measuredHeight > availableHeightPx
    }

    fun render(
        context: Context,
        container: ViewGroup,
        deck: Deck,
        slide: Slide,
        index: Int,
        total: Int,
        widthDp: Float,
        sizeScale: Float = 1f,
        fitScale: Float = 1f
    ): SlideViews {
        container.removeAllViews()
        val theme = deck.theme
        val isUrdu = deck.lang == DeckLang.URDU
        val typeface = if (isUrdu) nastaleeqTypeface(context) else null
        val fontScale = slide.fontScale * fitScale * sizeScale
        val density = context.resources.displayMetrics.density
        val sidePad = (widthDp * 0.06f * sizeScale).toInt()
        val topPad = (widthDp * 0.035f * sizeScale).toInt()
        val bottomPad = (widthDp * 0.12f * sizeScale).toInt()

        val root = FrameLayout(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            layoutDirection =
                if (isUrdu) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(theme.gradientStart, theme.gradientEnd)
            ).apply {
                if (theme.isLight) {
                    val border = if (theme == pk.techtonic.slidetwin.model.SlideTheme.ACADEMIC) {
                        android.graphics.Color.parseColor("#C9D6E8")
                    } else {
                        android.graphics.Color.parseColor("#D8DED8")
                    }
                    setStroke(dp(context, 1f), border)
                }
            }
        }

        val align = resolveAlign(slide, deck)
        val centered = slide.layout == Layout.TITLE ||
            slide.layout == Layout.DIVIDER ||
            slide.layout == Layout.THANKS
        val gravity = when {
            centered -> Gravity.CENTER_HORIZONTAL
            align == Align.CENTER -> Gravity.CENTER_HORIZONTAL
            align == Align.LEFT -> Gravity.START
            else -> Gravity.END
        }
        val textGravity = when {
            centered -> Gravity.CENTER
            align == Align.CENTER -> Gravity.CENTER
            align == Align.LEFT -> Gravity.LEFT
            else -> Gravity.RIGHT
        }

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setPadding(sidePad, topPad, sidePad, bottomPad)
            this.gravity = Gravity.CENTER_VERTICAL
        }

        fun textView(sp: Float, bold: Boolean, color: Int, lineMult: Float): TextView =
            TextView(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * fontScale)
                setTextColor(color)
                if (bold) setTypeface(typeface ?: Typeface.DEFAULT, Typeface.BOLD)
                else typeface?.let { setTypeface(it) }
                setLineSpacing(0f, lineMult)
                this.gravity = textGravity
                includeFontPadding = true
            }

        val titleSize = clampSp(widthDp, 22f, 6.2f, 40f)
        val headSize = clampSp(widthDp, 19f, 5.0f, 32f)
        val bodySize = clampSp(widthDp, 13f, 3.4f, 20f)
        val smallSize = clampSp(widthDp, 10f, 2.2f, 13f)
        val footSize = clampSp(widthDp, 9f, 2.2f, 12f)

        // Brand / kicker — on every slide, as in v1.4.
        val brand = textView(smallSize, true, theme.goldColor, 1.4f).apply {
            text = "SlideTwin"
            letterSpacing = 0.3f
        }
        content.addView(brand)

        val isTitleLayout = slide.layout == Layout.TITLE
        val titleView = textView(
            if (isTitleLayout) titleSize else headSize,
            false, theme.textColor, 1.7f
        ).apply { text = slide.title }
        content.addView(titleView)

        val rule = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                (widthDp * 0.18f * sizeScale * density).toInt(),
                dp(context, 4f)
            ).apply {
                topMargin = dp(context, 6f)
                bottomMargin = dp(context, 6f)
                if (centered || align == Align.CENTER) this.gravity = Gravity.CENTER_HORIZONTAL
            }
            setBackgroundColor(theme.goldColor)
        }
        content.addView(rule)

        val lines = slide.bodyLines()
        val bodyHolder = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        when (slide.layout) {
            Layout.BULLETS, Layout.CONCLUSION -> {
                val bullets = textView(bodySize, false, theme.textColor, 2.0f).apply {
                    text = bulletSpans(lines, theme.goldColor)
                }
                bodyHolder.addView(bullets)
            }
            Layout.TITLE -> {
                val sub = textView(bodySize, false, withAlpha(theme.textColor, 0.92f), 1.9f).apply {
                    text = lines.joinToString("\n")
                }
                bodyHolder.addView(sub)
            }
            else -> {
                // text layout, and the Phase 2 layouts until they land.
                val body = textView(bodySize, false, theme.textColor, 2.0f).apply {
                    text = lines.joinToString("\n")
                }
                bodyHolder.addView(body)
            }
        }

        if (slide.hasPhoto && slide.layout != Layout.FULLIMG && slide.layout != Layout.IMGCAP) {
            // Split mode — text | gold divider | framed photo (v1.4 automatic split).
            val split = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.MATCH_PARENT
                )
                this.gravity = Gravity.CENTER_VERTICAL
            }
            val textCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
                this.gravity = Gravity.CENTER_VERTICAL
            }
            textCol.addView(bodyHolder)
            val divider = View(context).apply {
                layoutParams = LinearLayout.LayoutParams(dp(context, 2f), LinearLayout.LayoutParams.MATCH_PARENT).apply {
                    leftMargin = dp(context, 8f)
                    rightMargin = dp(context, 8f)
                }
                setBackgroundColor(withAlpha(theme.goldColor, 0.55f))
            }
            val frame = FrameLayout(context).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 0.72f
                )
                setBackgroundColor(android.graphics.Color.parseColor("#22000000"))
            }
            val photo = ImageView(context).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                scaleType = ImageView.ScaleType.CENTER_CROP
                val bmp = decodeSampled(slide.imgPath, (widthDp * density * 0.42f).toInt().coerceAtLeast(200))
                if (bmp != null) setImageBitmap(bmp)
                scaleX = slide.imgScale
                scaleY = slide.imgScale
                translationX = slide.imgX * density
                translationY = slide.imgY * density
            }
            frame.addView(photo)
            if (slide.swapPhoto) {
                split.addView(frame)
                split.addView(divider)
                split.addView(textCol)
            } else {
                split.addView(textCol)
                split.addView(divider)
                split.addView(frame)
            }
            content.addView(split, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f
            ))
        } else {
            content.addView(bodyHolder)
        }

        root.addView(content)

        // Footer — TECHTONICPK | deck title | page N / M.
        val footer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
            setPadding(sidePad, 0, sidePad, (widthDp * 0.03f * sizeScale).toInt())
            this.gravity = Gravity.CENTER_VERTICAL
        }
        val footColor = withAlpha(theme.textColor, 0.75f)
        val footLeft = textView(footSize, false, footColor, 1.4f).apply { text = "TECHTONICPK" }
        val footMid = textView(footSize, false, footColor, 1.4f).apply {
            text = deck.title
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            this.gravity = Gravity.CENTER
        }
        val footPage = textView(footSize, false, footColor, 1.4f).apply {
            text = "${index + 1} / $total"
        }
        footer.addView(footLeft)
        footer.addView(footMid)
        footer.addView(footPage)
        root.addView(footer)

        container.addView(root)
        return SlideViews(root, content)
    }

    private fun resolveAlign(slide: Slide, deck: Deck): Align {
        if (slide.align != Align.DEFAULT) return slide.align
        return if (deck.lang == DeckLang.URDU) Align.RIGHT else Align.LEFT
    }

    /** "◆ " in gold before each line — mirrors li::before in v1.4. */
    private fun bulletSpans(lines: List<String>, gold: Int): SpannableStringBuilder {
        val out = SpannableStringBuilder()
        lines.forEachIndexed { i, line ->
            if (i > 0) out.append("\n")
            val start = out.length
            out.append("◆ ")
            out.setSpan(
                ForegroundColorSpan(gold), start, out.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            out.append(line)
        }
        return out
    }
}
