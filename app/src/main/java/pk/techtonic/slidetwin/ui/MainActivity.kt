package pk.techtonic.slidetwin.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import pk.techtonic.slidetwin.R
import pk.techtonic.slidetwin.data.DeckStore
import pk.techtonic.slidetwin.data.SampleDecks
import pk.techtonic.slidetwin.databinding.ActivityMainBinding
import pk.techtonic.slidetwin.model.Align
import pk.techtonic.slidetwin.model.Deck
import pk.techtonic.slidetwin.model.DeckLang
import pk.techtonic.slidetwin.model.Layout
import pk.techtonic.slidetwin.model.Slide
import pk.techtonic.slidetwin.model.SlideTheme
import pk.techtonic.slidetwin.model.UiLang
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The SlideTwin editor — the native equivalent of slidetwin-v1.4.html.
 * Phase 1: stage + thumbnails, add/duplicate/delete/move, 4 basic
 * layouts (title / bullets / text / split), font size, align,
 * 8 themes, slide + UI language, photo pick/remove/swap, autosave,
 * sample decks, auto-fit. Present mode, print/PDF, share, templates
 * and photo drag/zoom land in Phase 2.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var store: DeckStore
    private lateinit var deck: Deck
    private var cur: Int = 0
    private var uiLang: UiLang = UiLang.URDU

    private val saveHandler = Handler(Looper.getMainLooper())
    private var saveRunnable: Runnable? = null
    private var isSyncingFields = false
    private var isSyncingChips = false
    private var fitScale: Float = 1f
    private var lastStageWidth: Int = 0

    private lateinit var thumbsAdapter: ThumbsAdapter

    private val pickPhoto = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        val slide = deck.slides[cur]
        val tmp = store.copyUriToTemp(uri)
        if (tmp.isEmpty()) {
            Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        val saved = store.savePhoto(tmp)
        if (saved.isEmpty()) {
            Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        if (slide.imgPath.isNotEmpty()) store.deletePhoto(slide.imgPath)
        slide.imgPath = saved
        slide.imgX = 0f
        slide.imgY = 0f
        slide.imgScale = 1f
        renderAll()
        saveSoon()
    }

    override fun attachBaseContext(newBase: Context) {
        val lang = newBase.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_UI_LANG, "ur") ?: "ur"
        uiLang = UiLang.fromValue(lang)
        super.attachBaseContext(wrapLocale(newBase, lang))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        store = DeckStore(this)
        deck = store.load()
        if (deck.slides.isEmpty()) deck = SampleDecks.urdu()

        setupThumbs()
        setupChips()
        setupFields()
        setupButtons()
        applyNastaleeqToInputs()

        binding.stage.addOnLayoutChangeListener { _, left, _, right, _, _, _, _, _ ->
            val w = right - left
            if (w > 0 && w != lastStageWidth) {
                lastStageWidth = w
                renderStageWithFit()
            }
        }
        renderAll()
    }

    override fun onPause() {
        super.onPause()
        saveHandler.removeCallbacksAndMessages(null)
        store.save(deck)
    }

    // ---------- rendering ----------

    private fun currentSlide(): Slide = deck.slides[cur]

    private fun stageWidthDp(): Float {
        val w = binding.stage.width
        if (w <= 0) return 360f
        return w / resources.displayMetrics.density
    }

    /** Render the stage, shrinking the auto-fit scale until the
     *  content fits (floor 0.55, max 12 passes — as in v1.4). */
    private fun renderStageWithFit() {
        fitScale = 1f
        var guard = 0
        fun attempt() {
            val slide = currentSlide()
            val views = SlideRenderer.render(
                this, binding.stage, deck, slide, cur, deck.slides.size,
                widthDp = stageWidthDp(), fitScale = fitScale
            )
            binding.stage.post {
                if (guard >= 12) return@post
                val avail = binding.stage.height -
                    (binding.stage.height * 0.12f).toInt() -
                    (binding.stage.height * 0.035f).toInt()
                if (avail > 0 && SlideRenderer.contentOverflows(views.content, avail) && fitScale > 0.55f) {
                    fitScale = ((fitScale - 0.05f) * 100).roundToInt() / 100f
                    guard++
                    attempt()
                }
            }
        }
        attempt()
    }

    private fun renderAll() {
        renderStageWithFit()
        syncFields()
        syncChips()
        syncButtons()
        thumbsAdapter.update(deck, cur)
        binding.counter.text = getString(R.string.page_counter, cur + 1, deck.slides.size)
    }

    private fun syncFields() {
        val slide = currentSlide()
        isSyncingFields = true
        binding.deckTitle.setText(deck.title)
        binding.fTitle.setText(slide.title)
        binding.fBody.setText(slide.body)
        binding.fontVal.text = getString(
            R.string.font_percent, (slide.fontScale * 100).roundToInt()
        )
        binding.layHint.text = when (slide.layout) {
            Layout.TITLE -> getString(R.string.hint_title)
            Layout.BULLETS -> getString(R.string.hint_bullets)
            else -> getString(R.string.hint_text)
        }
        val hasPhoto = slide.hasPhoto
        binding.photoTools.visibility = if (hasPhoto) View.VISIBLE else View.GONE
        binding.removePhotoBtn.visibility = if (hasPhoto) View.VISIBLE else View.GONE
        if (hasPhoto) {
            val bmp = SlideRenderer.decodeSampled(slide.imgPath, 600)
            binding.photoPreview.setImageBitmap(bmp)
            binding.photoPreview.visibility = View.VISIBLE
        } else {
            binding.photoPreview.visibility = View.GONE
        }
        isSyncingFields = false
    }

    private fun syncButtons() {
        binding.prevBtn.isEnabled = cur > 0
        binding.nextBtn.isEnabled = cur < deck.slides.size - 1
        binding.movePrevBtn.isEnabled = cur > 0
        binding.moveNextBtn.isEnabled = cur < deck.slides.size - 1
        binding.delBtn.isEnabled = deck.slides.size > 1
    }

    // ---------- chips ----------

    private val chipIds = mutableMapOf<String, Int>()

    private fun addChip(group: ChipGroup, key: String, label: String): Chip {
        val chip = Chip(this).apply {
            id = View.generateViewId()
            text = label
            isCheckable = true
            isCheckedIconVisible = false
        }
        chipIds[key] = chip.id
        group.addView(chip)
        return chip
    }

    private fun setupChips() {
        // Layout chips — Phase 1 layouts only.
        Layout.PHASE_1.forEach { layout ->
            addChip(
                binding.layChipGroup, "lay_" + layout.value,
                when (layout) {
                    Layout.TITLE -> getString(R.string.lay_title)
                    Layout.BULLETS -> getString(R.string.lay_bullets)
                    else -> getString(R.string.lay_text)
                }
            )
        }
        binding.layChipGroup.setOnCheckedStateChangeListener { _, ids ->
            if (isSyncingChips || ids.isEmpty()) return@setOnCheckedStateChangeListener
            val key = chipIds.entries.firstOrNull { it.value == ids[0] }?.key ?: return@setOnCheckedStateChangeListener
            val layout = Layout.fromValue(key.removePrefix("lay_"))
            if (currentSlide().layout != layout) {
                currentSlide().layout = layout
                renderAll()
                saveSoon()
            }
        }

        // Theme chips — all 8.
        SlideTheme.ALL.forEach { theme ->
            addChip(binding.themeChipGroup, "th_" + theme.value, themeLabel(theme))
        }
        binding.themeChipGroup.setOnCheckedStateChangeListener { _, ids ->
            if (isSyncingChips || ids.isEmpty()) return@setOnCheckedStateChangeListener
            val key = chipIds.entries.firstOrNull { it.value == ids[0] }?.key ?: return@setOnCheckedStateChangeListener
            val theme = SlideTheme.fromValue(key.removePrefix("th_"))
            if (deck.theme != theme) {
                deck.theme = theme
                renderAll()
                saveSoon()
            }
        }

        // Align chips.
        listOf(Align.RIGHT to R.string.align_right, Align.CENTER to R.string.align_center, Align.LEFT to R.string.align_left)
            .forEach { (align, res) ->
                addChip(binding.alignChipGroup, "al_" + align.value, getString(res))
            }
        binding.alignChipGroup.setOnCheckedStateChangeListener { _, ids ->
            if (isSyncingChips || ids.isEmpty()) return@setOnCheckedStateChangeListener
            val key = chipIds.entries.firstOrNull { it.value == ids[0] }?.key ?: return@setOnCheckedStateChangeListener
            val align = Align.fromValue(key.removePrefix("al_"))
            if (currentSlide().align != align) {
                currentSlide().align = align
                renderAll()
                saveSoon()
            }
        }

        // Slide language chips.
        addChip(binding.langChipGroup, "lg_ur", getString(R.string.lang_urdu))
        addChip(binding.langChipGroup, "lg_en", getString(R.string.lang_english))
        binding.langChipGroup.setOnCheckedStateChangeListener { _, ids ->
            if (isSyncingChips || ids.isEmpty()) return@setOnCheckedStateChangeListener
            val key = chipIds.entries.firstOrNull { it.value == ids[0] }?.key ?: return@setOnCheckedStateChangeListener
            val lang = if (key == "lg_en") DeckLang.ENGLISH else DeckLang.URDU
            if (deck.lang != lang) {
                deck.lang = lang
                renderAll()
                saveSoon()
            }
        }

        // UI language chips.
        addChip(binding.uiLangChipGroup, "ulg_ur", getString(R.string.lang_urdu_short))
        addChip(binding.uiLangChipGroup, "ulg_en", getString(R.string.lang_english_short))
        binding.uiLangChipGroup.setOnCheckedStateChangeListener { _, ids ->
            if (isSyncingChips || ids.isEmpty()) return@setOnCheckedStateChangeListener
            val key = chipIds.entries.firstOrNull { it.value == ids[0] }?.key ?: return@setOnCheckedStateChangeListener
            val lang = if (key == "ulg_en") "en" else "ur"
            if (uiLang.value != lang) {
                getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(KEY_UI_LANG, lang).apply()
                recreate()
            }
        }
    }

    private fun themeLabel(theme: SlideTheme): String = when (theme) {
        SlideTheme.GREEN -> getString(R.string.theme_green)
        SlideTheme.NAVY -> getString(R.string.theme_navy)
        SlideTheme.LIGHT -> getString(R.string.theme_light)
        SlideTheme.GOLD -> getString(R.string.theme_gold)
        SlideTheme.TEAL -> getString(R.string.theme_teal)
        SlideTheme.MAROON -> getString(R.string.theme_maroon)
        SlideTheme.CHARCOAL -> getString(R.string.theme_charcoal)
        SlideTheme.ACADEMIC -> getString(R.string.theme_academic)
    }

    private fun checkChip(group: ChipGroup, key: String) {
        val id = chipIds[key] ?: return
        if (group.checkedChipId != id) group.check(id)
    }

    private fun syncChips() {
        isSyncingChips = true
        checkChip(binding.layChipGroup, "lay_" + currentSlide().layout.value)
        checkChip(binding.themeChipGroup, "th_" + deck.theme.value)
        val align = if (currentSlide().align != Align.DEFAULT) currentSlide().align
            else if (deck.lang == DeckLang.URDU) Align.RIGHT else Align.LEFT
        checkChip(binding.alignChipGroup, "al_" + align.value)
        checkChip(binding.langChipGroup, if (deck.lang == DeckLang.ENGLISH) "lg_en" else "lg_ur")
        checkChip(binding.uiLangChipGroup, if (uiLang == UiLang.ENGLISH) "ulg_en" else "ulg_ur")
        isSyncingChips = false
    }

    // ---------- fields ----------

    private fun setupFields() {
        binding.deckTitle.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isSyncingFields) return
                deck.title = s.toString()
                renderStageWithFit()
                saveSoon()
            }
        })
        binding.fTitle.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isSyncingFields) return
                currentSlide().title = s.toString()
                renderStageWithFit()
                saveSoon()
            }
        })
        binding.fBody.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isSyncingFields) return
                currentSlide().body = s.toString()
                renderStageWithFit()
                saveSoon()
            }
        })
    }

    private fun applyNastaleeqToInputs() {
        if (uiLang != UiLang.URDU) return
        val tf: Typeface? = SlideRenderer.nastaleeqTypeface(this)
        if (tf == null) return
        binding.deckTitle.typeface = tf
        binding.fTitle.typeface = tf
        binding.fBody.typeface = tf
        binding.headerLogo.typeface = tf
    }

    // ---------- buttons ----------

    private fun setupButtons() {
        binding.prevBtn.setOnClickListener { if (cur > 0) { cur--; renderAll() } }
        binding.nextBtn.setOnClickListener {
            if (cur < deck.slides.size - 1) { cur++; renderAll() }
        }
        binding.addBtn.setOnClickListener {
            deck.slides.add(
                cur + 1,
                Slide(
                    layout = Layout.BULLETS,
                    title = getString(R.string.new_slide_title),
                    body = getString(R.string.new_slide_body)
                )
            )
            cur++
            renderAll()
            saveSoon()
        }
        binding.dupBtn.setOnClickListener {
            deck.slides.add(cur + 1, currentSlide().copy())
            cur++
            renderAll()
            saveSoon()
        }
        binding.delBtn.setOnClickListener {
            if (deck.slides.size <= 1) return@setOnClickListener
            AlertDialog.Builder(this)
                .setMessage(R.string.del_confirm)
                .setPositiveButton(R.string.delete) { _, _ ->
                    val removed = deck.slides.removeAt(cur)
                    if (removed.imgPath.isNotEmpty()) store.deletePhoto(removed.imgPath)
                    if (cur >= deck.slides.size) cur = deck.slides.size - 1
                    renderAll()
                    saveSoon()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
        binding.movePrevBtn.setOnClickListener {
            if (cur <= 0) return@setOnClickListener
            val s = deck.slides[cur]
            deck.slides[cur] = deck.slides[cur - 1]
            deck.slides[cur - 1] = s
            cur--
            renderAll()
            saveSoon()
        }
        binding.moveNextBtn.setOnClickListener {
            if (cur >= deck.slides.size - 1) return@setOnClickListener
            val s = deck.slides[cur]
            deck.slides[cur] = deck.slides[cur + 1]
            deck.slides[cur + 1] = s
            cur++
            renderAll()
            saveSoon()
        }
        binding.fontUp.setOnClickListener { setFont(0.1f) }
        binding.fontDown.setOnClickListener { setFont(-0.1f) }
        binding.pickPhotoBtn.setOnClickListener { pickPhoto.launch("image/*") }
        binding.removePhotoBtn.setOnClickListener {
            val slide = currentSlide()
            if (slide.imgPath.isNotEmpty()) store.deletePhoto(slide.imgPath)
            slide.imgPath = ""
            slide.imgX = 0f
            slide.imgY = 0f
            slide.imgScale = 1f
            renderAll()
            saveSoon()
        }
        binding.swapPhotoBtn.setOnClickListener {
            currentSlide().swapPhoto = !currentSlide().swapPhoto
            renderAll()
            saveSoon()
        }
        binding.sampleBtn.setOnClickListener {
            confirmLoad(R.string.sample_confirm) {
                deck = SampleDecks.urdu()
                cur = 0
                renderAll()
                saveSoon()
            }
        }
        binding.sampleEnBtn.setOnClickListener {
            confirmLoad(R.string.sample_en_confirm) {
                deck = SampleDecks.english()
                cur = 0
                renderAll()
                saveSoon()
            }
        }
        binding.newBtn.setOnClickListener {
            confirmLoad(R.string.new_confirm) {
                deck = Deck.empty(getString(R.string.new_deck_title))
                cur = 0
                renderAll()
                saveSoon()
            }
        }
    }

    private fun confirmLoad(messageRes: Int, action: () -> Unit) {
        AlertDialog.Builder(this)
            .setMessage(messageRes)
            .setPositiveButton(android.R.string.ok) { _, _ -> action() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun setFont(delta: Float) {
        val slide = currentSlide()
        val next = ((slide.fontScale + delta) * 10).roundToInt() / 10f
        slide.fontScale = next.coerceIn(0.7f, 1.5f)
        renderAll()
        saveSoon()
    }

    // ---------- thumbs + save ----------

    private fun setupThumbs() {
        thumbsAdapter = ThumbsAdapter(deck, cur) { index ->
            cur = index
            renderAll()
        }
        binding.thumbs.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.thumbs.adapter = thumbsAdapter
    }

    /** Autosave 400 ms after the last change — as in v1.4. */
    private fun saveSoon() {
        binding.saveState.text = getString(R.string.saving)
        saveRunnable?.let { saveHandler.removeCallbacks(it) }
        val task = Runnable {
            val ok = store.save(deck)
            binding.saveState.text = if (ok) {
                val time = SimpleDateFormat("h:mm:ss a", Locale.forLanguageTag("ur-PK"))
                    .format(Date())
                getString(R.string.saved, time)
            } else {
                getString(R.string.save_failed)
            }
        }
        saveRunnable = task
        saveHandler.postDelayed(task, 400)
    }

    private fun wrapLocale(context: Context, lang: String): Context {
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    companion object {
        const val PREFS = "slidetwin_prefs"
        const val KEY_UI_LANG = "slidetwin_ui_lang"
    }
}
