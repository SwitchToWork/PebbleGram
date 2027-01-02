package dev.bonki.bonkigram.feature.settings.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.bonki.bonkigram.core.ui.preview.BonkiGramPreview
import dev.bonki.bonkigram.core.ui.preview.BonkiGramPreviews
import dev.bonki.bonkigram.feature.settings.R

/**
 * "Extreme speed" (TenSeiGram's boost, TDLib's parallel sessions): a switch row, [checked] while TDLib keeps the
 * extra sessions that raise its download and upload connection counts.
 */
internal fun SettingsGroupScope.extremeSpeedItem(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) = item(key = EXTREME_SPEED) { shapes ->
    SwitchItem(
        title = stringResource(R.string.settings_extreme_speed),
        summary = stringResource(R.string.settings_extreme_speed_summary),
        checked = checked,
        shapes = shapes,
        modifier = Modifier.togglePulse(checked),
        onCheckedChange = onCheckedChange,
    )
}

private const val EXTREME_SPEED = "extreme_speed"

@BonkiGramPreviews
@Composable
private fun ExtremeSpeedItemPreview() {
    BonkiGramPreview {
        SettingsGroup(title = stringResource(R.string.settings_section_bonki_features)) {
            extremeSpeedItem(checked = true, onCheckedChange = {})
        }
    }
}
