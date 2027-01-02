package dev.bonki.bonkigram.feature.settings.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import dev.bonki.bonkigram.core.domain.repository.RecentStickersLimitRepository
import dev.bonki.bonkigram.core.ui.preview.BonkiGramPreview
import dev.bonki.bonkigram.core.ui.preview.BonkiGramPreviews
import dev.bonki.bonkigram.feature.settings.R

/**
 * "Recent stickers limit" (TenSeiGram's setting): a row showing the limit in force ([limit], null until read), which
 * opens the choices — 20, 50, 100, 150 or 200 — and saves the one picked ([onLimitChange]).
 */
internal fun SettingsGroupScope.recentStickersLimitItem(
    limit: Int?,
    onLimitChange: (Int) -> Unit,
) = item(key = RECENT_STICKERS_LIMIT) { shapes ->
    var open by remember { mutableStateOf(false) }
    SettingsListItem(
        onClick = { open = true },
        shapes = shapes,
        supportingContent = { Text(stringResource(R.string.settings_recent_stickers_limit_summary)) },
        trailingContent = { limit?.let { Text(it.toString()) } },
    ) {
        Text(stringResource(R.string.settings_recent_stickers_limit))
    }
    if (open) {
        RecentStickersLimitDialog(
            current = limit ?: RecentStickersLimitRepository.DEFAULT,
            onPick = { picked ->
                open = false
                onLimitChange(picked)
            },
            onDismiss = { open = false },
        )
    }
}

/** The limits to choose from, the one in force checked. */
@Composable
private fun RecentStickersLimitDialog(
    current: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_recent_stickers_limit)) },
        text = {
            Column {
                RecentStickersLimitRepository.CHOICES.forEach { choice ->
                    TextButton(onClick = { onPick(choice) }, shapes = ButtonDefaults.shapes()) {
                        Text(if (choice == current) "✓ $choice" else choice.toString())
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.settings_recent_stickers_limit_close))
            }
        },
    )
}

private const val RECENT_STICKERS_LIMIT = "recent_stickers_limit"

@BonkiGramPreviews
@Composable
private fun RecentStickersLimitItemPreview() {
    BonkiGramPreview {
        SettingsGroup(title = stringResource(R.string.settings_section_bonki_features)) {
            recentStickersLimitItem(limit = 200, onLimitChange = {})
        }
    }
}
