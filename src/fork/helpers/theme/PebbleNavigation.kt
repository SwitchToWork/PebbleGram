package desu.inugram.helpers.theme

import org.telegram.messenger.AndroidUtilities.dp
import org.telegram.ui.ActionBar.Theme

/**
 * Pebble's navigation numbers.
 *
 * Pebble does not draw a bar with a shadow and a one-pixel divider. It draws a
 * *slab*: one card radius, floating on the tinted page, with the chosen segment
 * filled by the accent's whisper and everything else in muted ink. The values
 * below are the ones Pebblify uses for `FloatingTabBar` and the segment bar —
 * 28 for the slab, 22 for a panel inside it, and a pill for anything tappable.
 *
 * Keeping them here rather than in each helper means the tab bar, the drawer
 * and anything added later read from one place, the way `PebblePalette` is one
 * place for colour.
 */
object PebbleNavigation {
    /** The slab: bar, drawer sheet, floating panel. */
    const val BAR_RADIUS = 28

    /** A group inside the slab. */
    const val PANEL_RADIUS = 22

    /** A tile or a row that is not a card. */
    const val TILE_RADIUS = 18

    /**
     * The wash behind the chosen tab. Pebble fills a chosen segment with the
     * accent, but never at full strength: the icon and label on top stay the
     * theme's own ink, so the fill has to stay light enough to read against.
     */
    const val INDICATOR_ALPHA = 0.16f

    /** Pebble's label size for a tab, in sp. */
    const val LABEL_SIZE = 13f

    /** Tab glyph size, in dp. */
    const val ICON_SIZE = 24f

    const val BAR_HEIGHT = 60
    const val COMPACT_BAR_HEIGHT = 48

    /** A pill is always half the height of the thing that wears it. */
    @JvmStatic
    fun pillRadius(height: Float): Float = height / 2f

    /** The accent at a whisper, for a chosen segment or an icon puck. */
    @JvmStatic
    fun softFill(color: Int, factor: Float = 1f): Int =
        Theme.multAlpha(color, INDICATOR_ALPHA * factor)

    @JvmStatic
    fun barRadiusPx(): Int = dp(BAR_RADIUS.toFloat())

    @JvmStatic
    fun panelRadiusPx(): Int = dp(PANEL_RADIUS.toFloat())
}
