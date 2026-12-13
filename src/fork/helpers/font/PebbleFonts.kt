package desu.inugram.helpers.font

import android.content.Context
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLog
import org.telegram.messenger.MessagesController
import java.io.File

/**
 * The face Pebble is drawn in.
 *
 * Pebblify and PebbleTube both ship `onegit_sans.ttf` (Google Sans Flex under the
 * hood) as the default face, with SF Pro Display as the alternative. Pebble fixes
 * sizes and weights, not the drawing of the letters, so the app should start in
 * this one rather than in Roboto.
 *
 * It is installed into the app's own font library on first launch, which is the
 * same path the "import a font" action takes — so it shows up in Settings →
 * fonts like any imported family and survives updates. It is not forced: a user
 * who has picked another font keeps it.
 */
object PebbleFonts {
    private const val ASSET = "fonts/onegit_sans.ttf"
    private const val FILE_NAME = "onegit_sans.ttf"
    private const val PREF = "pebble_font_bundled_v1"

    /** Cheap, idempotent, safe to call on every start. */
    @JvmStatic
    fun ensureInstalled() {
        val context: Context = ApplicationLoader.applicationContext ?: return
        val prefs = MessagesController.getGlobalMainSettings()
        if (prefs.getBoolean(PREF, false)) return
        try {
            val dir = File(context.cacheDir, "pebble_bundled").apply { mkdirs() }
            val out = File(dir, FILE_NAME)
            context.assets.open(ASSET).use { input ->
                out.outputStream().use { output -> input.copyTo(output, 256 * 1024) }
            }
            FontLibrary.importQueue.postRunnable {
                try {
                    val result = FontLibrary.importFromFiles(listOf(out))
                    if (result.addedFaces > 0) {
                        FontLibrary.invalidateEditorRoster()
                        prefs.edit().putBoolean(PREF, true).apply()
                    }
                } catch (t: Throwable) {
                    FileLog.e(t)
                }
            }
        } catch (t: Throwable) {
            FileLog.e(t)
        }
    }
}
