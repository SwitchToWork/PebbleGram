package desu.inugram.helpers.theme

import android.graphics.drawable.Drawable
import android.view.ViewOutlineProvider
import desu.inugram.InuConfig
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.utils.ViewOutlineProviderImpl
import org.telegram.ui.ActionBar.Theme

object M3FabHelper {
    // Pebble: a floating button is a tile, not a pill and not a circle — 18dp,
    // the same radius as a card's inner surface. Ported from NagramXF's
    // "square floating button", stated in Pebble's numbers instead of its own.
    // literal so it stays a compile-time constant; matches PebbleNavigation.TILE_RADIUS
    private const val RADIUS_DP = 18f

    @JvmStatic
    fun outlineProvider(): ViewOutlineProvider =
        if (InuConfig.MATERIAL3_FABS.value) {
            ViewOutlineProviderImpl.boundsWithPaddingRoundRect(0, AndroidUtilities.dpf2(RADIUS_DP))
        } else {
            ViewOutlineProviderImpl.BOUNDS_OVAL
        }

    @JvmStatic
    fun makeSelectorBackground(sizeDp: Int, accent: Int, pressed: Int): Drawable =
        if (InuConfig.MATERIAL3_FABS.value) {
            Theme.createSimpleSelectorRoundRectDrawable(AndroidUtilities.dp(RADIUS_DP), accent, pressed)
        } else {
            Theme.createSimpleSelectorCircleDrawable(AndroidUtilities.dp(sizeDp.toFloat()), accent, pressed)
        }
}
