package desu.inugram.helpers.theme

import android.graphics.Color
import org.telegram.ui.ActionBar.Theme

/**
 * Pebble's colour engine, Material You first and sage second.
 *
 * All three reference apps work the same way: the palette is *read out of the
 * device* rather than shipped — Minus Plus asks Compose for
 * `dynamicLightColorScheme`, Pebblify and PebbleTube read their sleeve through
 * `PebblePalette.of(artwork, dark)`. Pebble's own rule is the same one:
 *
 * > The artwork decides the colour; Pebble decides what to do with it.
 *
 * So a PebbleGram session on a phone with a wallpaper gets that wallpaper's
 * accent, and only a device without Material You (or a user who picked a Pebble
 * theme) falls back to the sage numbers the design was drawn in.
 *
 * Nothing here paints anything by itself. It answers one question — "what is
 * the card, the panel, the ink, the accent right now?" — and the callers that
 * already draw (the tab helpers, the message cells through the theme) use the
 * answer. [messages] is the one exception worth naming: it hands back the four
 * colours a bubble needs so the chat can be Material You without the theme file
 * having to know which wallpaper is on screen.
 */
object PebbleThemeEngine {

    // ── sage: the palette the language was drawn in ──────────────────────────
    private const val SAGE_PAGE_L = 0xFFE9EDE2.toInt()
    private const val SAGE_CARD_L = 0xFFFFFFFF.toInt()
    private const val SAGE_PANEL_L = 0xFFF2F5EA.toInt()
    private const val SAGE_INK_L = 0xFF1D2A17.toInt()
    private const val SAGE_MUTED_L = 0xFF5C6B55.toInt()
    private const val SAGE_HAIR_L = 0xFFE2E7D8.toInt()
    private const val SAGE_ACCENT_L = 0xFF4C6B2F.toInt()
    private const val SAGE_SOFT_L = 0xFFE3EAD6.toInt()

    private const val SAGE_PAGE_D = 0xFF191C17.toInt()
    private const val SAGE_CARD_D = 0xFF272B23.toInt()
    private const val SAGE_PANEL_D = 0xFF31352B.toInt()
    private const val SAGE_INK_D = 0xFFF1F3EC.toInt()
    private const val SAGE_MUTED_D = 0xFFAAB3A1.toInt()
    private const val SAGE_HAIR_D = 0xFF3A3F34.toInt()
    private const val SAGE_ACCENT_D = 0xFFA8C97D.toInt()
    private const val SAGE_SOFT_D = 0xFF37402C.toInt()

    /** True when the device can give us Material You colours (Android 12+). */
    @JvmStatic
    fun hasMaterialYou(): Boolean =
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S

    /**
     * One Pebble role, resolved. Material You role names come from the system
     * palette (`n1_*` neutrals, `a1_*` accent); when the platform has no answer
     * — an old device, or a theme that is not Monet — the sage number is used.
     */
    private fun role(monetRole: String, sage: Int): Int {
        if (!hasMaterialYou()) return sage
        val monet = try {
            MonetHelper.getColor(monetRole)
        } catch (_: Throwable) {
            0
        }
        return if (monet != 0 && Color.alpha(monet) != 0) monet else sage
    }

    @JvmStatic fun page(dark: Boolean): Int = role(if (dark) "n1_950" else "n1_50", if (dark) SAGE_PAGE_D else SAGE_PAGE_L)
    @JvmStatic fun card(dark: Boolean): Int = role(if (dark) "n1_900" else "n1_100", if (dark) SAGE_CARD_D else SAGE_CARD_L)
    @JvmStatic fun panel(dark: Boolean): Int = role(if (dark) "n2_800" else "n2_100", if (dark) SAGE_PANEL_D else SAGE_PANEL_L)
    @JvmStatic fun ink(dark: Boolean): Int = role(if (dark) "n1_50" else "n1_900", if (dark) SAGE_INK_D else SAGE_INK_L)
    @JvmStatic fun muted(dark: Boolean): Int = role(if (dark) "n1_200" else "n1_700", if (dark) SAGE_MUTED_D else SAGE_MUTED_L)
    @JvmStatic fun hair(dark: Boolean): Int = role(if (dark) "n2_700" else "n2_200", if (dark) SAGE_HAIR_D else SAGE_HAIR_L)
    @JvmStatic fun accent(dark: Boolean): Int = role(if (dark) "a1_200" else "a1_600", if (dark) SAGE_ACCENT_D else SAGE_ACCENT_L)

    /** The accent at a whisper over the card — Pebble's `soft`. */
    @JvmStatic
    fun soft(dark: Boolean): Int = Theme.multAlpha(accent(dark), if (dark) 0.22f else 0.16f)

    /** What reads on top of [accent]. */
    @JvmStatic
    fun onAccent(dark: Boolean): Int =
        if (Color.luminance(accent(dark)) > 0.45f) 0xFF1D2A17.toInt() else 0xFFFFFFFF.toInt()

    /** What reads on top of [card]. */
    @JvmStatic
    fun onCard(dark: Boolean): Int = if (dark) 0xFFFFFFFF.toInt() else 0xFF1D2A17.toInt()

    /**
     * The four colours a message bubble needs, in Pebble's terms.
     *
     * Incoming is the card; outgoing is the accent wash, never the accent at
     * full strength — the accent is a fill for small things, and a bubble is not
     * small. Both take ink from the same role, so a wallpaper that tints the
     * page does not tint the text with it.
     */
    @JvmStatic
    fun messages(dark: Boolean): MessageColors = MessageColors(
        inBubble = card(dark),
        outBubble = soft(dark),
        inText = ink(dark),
        outText = ink(dark),
        meta = muted(dark),
    )

    /**
     * Paints the chat from the engine.
     *
     * Called at the end of every theme switch, so a wallpaper change or a new
     * theme lands on the bubbles too. `setColor` is a write, so this cannot
     * recurse into [role] the way a read hook would.
     */
    @JvmStatic
    fun applyMessages() {
        val dark = try {
            Theme.isCurrentThemeDark()
        } catch (_: Throwable) {
            false
        }
        val m = messages(dark)
        Theme.setColor(Theme.key_chat_inBubble, m.inBubble, false)
        Theme.setColor(Theme.key_chat_inBubbleSelected, m.inBubble, false)
        Theme.setColor(Theme.key_chat_outBubble, m.outBubble, false)
        Theme.setColor(Theme.key_chat_outBubbleSelected, m.outBubble, false)
        Theme.setColor(Theme.key_chat_messageTextIn, m.inText, false)
        Theme.setColor(Theme.key_chat_messageTextOut, m.outText, false)
        Theme.setColor(Theme.key_chat_inTimeText, m.meta, false)
        Theme.setColor(Theme.key_chat_outTimeText, m.meta, false)
        Theme.setColor(Theme.key_chat_inTimeSelectedText, m.meta, false)
        Theme.setColor(Theme.key_chat_outTimeSelectedText, m.meta, false)
    }

    data class MessageColors(
        val inBubble: Int,
        val outBubble: Int,
        val inText: Int,
        val outText: Int,
        val meta: Int,
    )
}
