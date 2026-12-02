package pk.techtonic.slidetwin.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import pk.techtonic.slidetwin.model.Deck
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Deck persistence — the native equivalent of the v1.4 LocalStorage
 * autosave (KEY = 'slidetwin_deck_v1'). One JSON file in internal
 * storage; no cloud, no account. Photos are stored as JPEG files
 * under filesDir/photos/ and referenced by path from the slide
 * (the HTML stored them as base64 data-URLs inside the JSON —
 * files keep the deck JSON small and avoid storage quota failures).
 */
class DeckStore(private val context: Context) {

    private val deckFile: File get() = File(context.filesDir, DECK_FILE_NAME)
    private val photosDir: File get() = File(context.filesDir, PHOTOS_DIR_NAME)

    /** Load the saved deck, or the Urdu sample deck on first run. */
    fun load(): Deck {
        return try {
            val f = deckFile
            if (!f.exists()) return SampleDecks.urdu()
            val deck = Deck.fromJson(JSONObject(f.readText()))
            if (deck.slides.isEmpty()) SampleDecks.urdu() else deck
        } catch (e: Exception) {
            SampleDecks.urdu()
        }
    }

    /** Write the deck now. Returns false when the write fails. */
    fun save(deck: Deck): Boolean {
        return try {
            deckFile.writeText(deck.toJson().toString())
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Downscale a picked photo to max 900 px on its long side and
     * save it as JPEG quality 80 — the same limits as the v1.4
     * canvas downscale. Returns the stored file path, or "" on failure.
     */
    fun savePhoto(sourcePath: String): String {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourcePath, bounds)
            val w = bounds.outWidth
            val h = bounds.outHeight
            if (w <= 0 || h <= 0) return ""
            var sample = 1
            val longest = maxOf(w, h)
            while (longest / sample > MAX_PHOTO_PX) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeFile(sourcePath, opts) ?: return ""
            var finalBmp = bmp
            val lw = maxOf(bmp.width, bmp.height)
            if (lw > MAX_PHOTO_PX) {
                val scale = MAX_PHOTO_PX.toFloat() / lw.toFloat()
                finalBmp = Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).toInt().coerceAtLeast(1),
                    (bmp.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            }
            if (!photosDir.exists()) photosDir.mkdirs()
            val out = File(photosDir, UUID.randomUUID().toString() + ".jpg")
            FileOutputStream(out).use { stream ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 80, stream)
            }
            if (finalBmp !== bmp) bmp.recycle()
            out.absolutePath
        } catch (e: Exception) {
            ""
        }
    }

    /** Copy a content-Uri photo into a temp file first (GetContent gives a Uri). */
    fun copyUriToTemp(uri: android.net.Uri): String {
        return try {
            val tmp = File(context.cacheDir, "pick_" + UUID.randomUUID().toString() + ".jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmp).use { output -> input.copyTo(output) }
            }
            tmp.absolutePath
        } catch (e: Exception) {
            ""
        }
    }

    fun deletePhoto(path: String) {
        try {
            if (path.isNotEmpty()) File(path).delete()
        } catch (e: Exception) {
            // Photo already gone — nothing to do.
        }
    }

    companion object {
        const val DECK_FILE_NAME = "deck.json"
        const val PHOTOS_DIR_NAME = "photos"
        const val MAX_PHOTO_PX = 900
    }
}
