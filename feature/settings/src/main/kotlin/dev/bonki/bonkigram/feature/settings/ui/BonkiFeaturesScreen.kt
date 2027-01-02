package dev.bonki.bonkigram.feature.settings.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.bonki.bonkigram.core.ui.preview.BonkiGramPreview
import dev.bonki.bonkigram.core.ui.preview.BonkiGramPreviews
import dev.bonki.bonkigram.core.ui.sticker.StickerProblems
import dev.bonki.bonkigram.core.ui.sticker.VideoStickerDecoder
import dev.bonki.bonkigram.feature.settings.R

/**
 * "Bonki features": the switches BonkiGram ported from entinyGram and NagramXF, gathered on one page of their own so
 * they are easy to find. Each switch keeps the store it had in Privacy and security, and a change that cannot be saved
 * is a snackbar.
 */
@Composable
@Suppress("LongParameterList", "LongMethod") // The page's switches, each its own view model.
internal fun BonkiFeaturesRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    ghostModeViewModel: GhostModeViewModel = hiltViewModel(),
    lastMessagePreviewViewModel: LastMessagePreviewViewModel = hiltViewModel(),
    keepDeletedMessagesViewModel: KeepDeletedMessagesViewModel = hiltViewModel(),
    hideSponsoredViewModel: HideSponsoredViewModel = hiltViewModel(),
    unreadFirstViewModel: UnreadFirstViewModel = hiltViewModel(),
    hideOnlineViewModel: HideOnlineViewModel = hiltViewModel(),
    zalgoFilterViewModel: ZalgoFilterViewModel = hiltViewModel(),
    hideEditedMarkViewModel: HideEditedMarkViewModel = hiltViewModel(),
    localPremiumViewModel: LocalPremiumViewModel = hiltViewModel(),
    googleTranslateViewModel: GoogleTranslateViewModel = hiltViewModel(),
    alwaysShowDownloadsViewModel: AlwaysShowDownloadsViewModel = hiltViewModel(),
    signUpPrivacyViewModel: SignUpPrivacyViewModel = hiltViewModel(),
    alwaysAnimateStickersViewModel: AlwaysAnimateStickersViewModel = hiltViewModel(),
    stickerPowerViewModel: StickerPowerViewModel = hiltViewModel(),
    stickerTimeSettingViewModel: StickerTimeSettingViewModel = hiltViewModel(),
    autoTranslateViewModel: AutoTranslateViewModel = hiltViewModel(),
    disableSecureFlagViewModel: DisableSecureFlagViewModel = hiltViewModel(),
    privateDnsViewModel: PrivateDnsViewModel = hiltViewModel(),
    bypassProtectedViewModel: BypassProtectedViewModel = hiltViewModel(),
    extremeSpeedViewModel: ExtremeSpeedViewModel = hiltViewModel(),
    recentStickersLimitViewModel: RecentStickersLimitViewModel = hiltViewModel(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    // The VP9 decoder this device plays video stickers with, asked once (it lists the decoders): the page says which.
    val videoStickerDecoder = remember { VideoStickerDecoder.decoderHere }
    // The last sticker that could not be drawn, if any: the Video stickers row says why a sticker stays still.
    val stickerProblem = remember { StickerProblems.last }
    SwitchErrors(
        snackbarHostState,
        ghostModeViewModel.errors,
        lastMessagePreviewViewModel.errors,
        keepDeletedMessagesViewModel.errors,
        hideSponsoredViewModel.errors,
        unreadFirstViewModel.errors,
        hideOnlineViewModel.errors,
        zalgoFilterViewModel.errors,
        hideEditedMarkViewModel.errors,
        localPremiumViewModel.errors,
        googleTranslateViewModel.errors,
        alwaysShowDownloadsViewModel.errors,
        signUpPrivacyViewModel.errors,
        alwaysAnimateStickersViewModel.errors,
        stickerTimeSettingViewModel.errors,
        autoTranslateViewModel.errors,
        disableSecureFlagViewModel.errors,
        privateDnsViewModel.errors,
        bypassProtectedViewModel.errors,
        extremeSpeedViewModel.errors,
        recentStickersLimitViewModel.errors,
    )
    BonkiFeaturesScreen(
        onBack = onBack,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        ghostMode = ghostModeViewModel.ghostMode.collectAsStateWithLifecycle().value,
        onGhostModeChange = ghostModeViewModel::onCheckedChange,
        hidePreview = lastMessagePreviewViewModel.hidden.collectAsStateWithLifecycle().value,
        onHidePreviewChange = lastMessagePreviewViewModel::onCheckedChange,
        keepDeleted = keepDeletedMessagesViewModel.keepDeleted.collectAsStateWithLifecycle().value,
        onKeepDeletedChange = keepDeletedMessagesViewModel::onCheckedChange,
        hideSponsored = hideSponsoredViewModel.hidden.collectAsStateWithLifecycle().value,
        onHideSponsoredChange = hideSponsoredViewModel::onCheckedChange,
        unreadFirst = unreadFirstViewModel.unreadFirst.collectAsStateWithLifecycle().value,
        onUnreadFirstChange = unreadFirstViewModel::onCheckedChange,
        hideOnline = hideOnlineViewModel.hidden.collectAsStateWithLifecycle().value,
        onHideOnlineChange = hideOnlineViewModel::onCheckedChange,
        zalgoFilter = zalgoFilterViewModel.enabled.collectAsStateWithLifecycle().value,
        onZalgoFilterChange = zalgoFilterViewModel::onCheckedChange,
        hideEditedMark = hideEditedMarkViewModel.hidden.collectAsStateWithLifecycle().value,
        onHideEditedMarkChange = hideEditedMarkViewModel::onCheckedChange,
        localPremium = localPremiumViewModel.enabled.collectAsStateWithLifecycle().value,
        onLocalPremiumChange = localPremiumViewModel::onCheckedChange,
        googleTranslate = googleTranslateViewModel.enabled.collectAsStateWithLifecycle().value,
        onGoogleTranslateChange = googleTranslateViewModel::onCheckedChange,
        alwaysShowDownloads = alwaysShowDownloadsViewModel.enabled.collectAsStateWithLifecycle().value,
        onAlwaysShowDownloadsChange = alwaysShowDownloadsViewModel::onCheckedChange,
        signUpPrivacy = signUpPrivacyViewModel.enabled.collectAsStateWithLifecycle().value,
        onSignUpPrivacyChange = signUpPrivacyViewModel::onCheckedChange,
        alwaysAnimateStickers = alwaysAnimateStickersViewModel.enabled.collectAsStateWithLifecycle().value,
        stickersHeldStill = stickerPowerViewModel.heldStill.collectAsStateWithLifecycle().value,
        onAlwaysAnimateStickersChange = alwaysAnimateStickersViewModel::onCheckedChange,
        hideStickerTime = stickerTimeSettingViewModel.enabled.collectAsStateWithLifecycle().value,
        autoTranslate = autoTranslateViewModel.enabled.collectAsStateWithLifecycle().value,
        disableSecureFlag = disableSecureFlagViewModel.enabled.collectAsStateWithLifecycle().value,
        privateDnsHost = privateDnsViewModel.host.collectAsStateWithLifecycle().value,
        bypassProtected = bypassProtectedViewModel.enabled.collectAsStateWithLifecycle().value,
        extremeSpeed = extremeSpeedViewModel.enabled.collectAsStateWithLifecycle().value,
        recentStickersLimit = recentStickersLimitViewModel.limit.collectAsStateWithLifecycle().value,
        onHideStickerTimeChange = stickerTimeSettingViewModel::onCheckedChange,
        videoStickerDecoder = videoStickerDecoder,
        stickerProblem = stickerProblem,
    )
}

/**
 * "Bonki features": one group of the switches entinyGram and NagramXF brought, each null, and not shown, until it is
 * read:
 * - "Ghost mode" ([ghostMode]): reading, presence and typing stay on this device;
 * - "Hide last message preview" ([hidePreview]): the chat list shows no last message;
 * - "Keep deleted messages" ([keepDeleted]): a deleted message stays, marked deleted;
 * - "Hide sponsored messages" ([hideSponsored]): no sponsored message is placed;
 * - "Unread chats first" ([unreadFirst]): chats with unread messages are listed above the rest;
 * - "Hide online indicator" ([hideOnline]): the chat list shows no online dot;
 * - "Zalgo filter" ([zalgoFilter]): stacked combining marks are stripped from what is sent.
 */
@Composable
@Suppress("LongParameterList", "CyclomaticComplexMethod") // The page's switches and their rows.
internal fun BonkiFeaturesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    ghostMode: Boolean? = null,
    onGhostModeChange: (Boolean) -> Unit = {},
    hidePreview: Boolean? = null,
    onHidePreviewChange: (Boolean) -> Unit = {},
    keepDeleted: Boolean? = null,
    onKeepDeletedChange: (Boolean) -> Unit = {},
    hideSponsored: Boolean? = null,
    onHideSponsoredChange: (Boolean) -> Unit = {},
    unreadFirst: Boolean? = null,
    onUnreadFirstChange: (Boolean) -> Unit = {},
    hideOnline: Boolean? = null,
    onHideOnlineChange: (Boolean) -> Unit = {},
    zalgoFilter: Boolean? = null,
    onZalgoFilterChange: (Boolean) -> Unit = {},
    hideEditedMark: Boolean? = null,
    onHideEditedMarkChange: (Boolean) -> Unit = {},
    localPremium: Boolean? = null,
    onLocalPremiumChange: (Boolean) -> Unit = {},
    googleTranslate: Boolean? = null,
    onGoogleTranslateChange: (Boolean) -> Unit = {},
    alwaysShowDownloads: Boolean? = null,
    onAlwaysShowDownloadsChange: (Boolean) -> Unit = {},
    signUpPrivacy: Boolean? = null,
    onSignUpPrivacyChange: (Boolean) -> Unit = {},
    alwaysAnimateStickers: Boolean? = null,
    stickersHeldStill: Boolean? = null,
    onAlwaysAnimateStickersChange: (Boolean) -> Unit = {},
    hideStickerTime: Boolean? = null,
    onHideStickerTimeChange: (Boolean) -> Unit = {},
    autoTranslate: Boolean? = null,
    disableSecureFlag: Boolean? = null,
    privateDnsHost: String? = null,
    bypassProtected: Boolean? = null,
    extremeSpeed: Boolean? = null,
    recentStickersLimit: Int? = null,
    onAutoTranslateChange: (Boolean) -> Unit = {},
    onDisableSecureFlagChange: (Boolean) -> Unit = {},
    onPrivateDnsHostChange: (String) -> Unit = {},
    onBypassProtectedChange: (Boolean) -> Unit = {},
    onExtremeSpeedChange: (Boolean) -> Unit = {},
    onRecentStickersLimitChange: (Int) -> Unit = {},
    videoStickerDecoder: String? = null,
    stickerProblem: String? = null,
) {
    SettingsPageScaffold(
        title = stringResource(R.string.settings_bonki_features),
        onBack = onBack,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
    ) {
        SettingsGroup(
            title = stringResource(R.string.settings_section_entinyspoof),
            footer = stringResource(R.string.settings_section_entinyspoof_footer),
        ) {
            ghostMode?.let { ghostModeItem(it, onGhostModeChange) }
            hideOnline?.let { hideOnlineItem(it, onHideOnlineChange) }
            hidePreview?.let { hidePreviewItem(it, onHidePreviewChange) }
        }
        SettingsGroup(
            title = stringResource(R.string.settings_section_bypass),
            footer = stringResource(R.string.settings_section_bypass_footer),
        ) {
            disableSecureFlag?.let { disableSecureFlagItem(it, onDisableSecureFlagChange) }
            bypassProtected?.let { bypassProtectedItem(it, onBypassProtectedChange) }
            extremeSpeed?.let { extremeSpeedItem(it, onExtremeSpeedChange) }
            recentStickersLimitItem(recentStickersLimit, onRecentStickersLimitChange)
            privateDnsHost?.let { privateDnsItem(it, onPrivateDnsHostChange) }
        }
        SettingsGroup(
            title = stringResource(R.string.settings_section_translator),
            footer = stringResource(R.string.settings_section_translator_footer),
        ) {
            googleTranslate?.let { googleTranslateItem(it, onGoogleTranslateChange) }
            autoTranslate?.let { autoTranslateItem(it, onAutoTranslateChange) }
        }
        SettingsGroup(title = stringResource(R.string.settings_section_bonki_features)) {
            keepDeleted?.let { keepDeletedItem(it, onKeepDeletedChange) }
            hideSponsored?.let { hideSponsoredItem(it, onHideSponsoredChange) }
            unreadFirst?.let { unreadFirstItem(it, onUnreadFirstChange) }
            zalgoFilter?.let { zalgoFilterItem(it, onZalgoFilterChange) }
            hideEditedMark?.let { hideEditedMarkItem(it, onHideEditedMarkChange) }
            localPremium?.let { localPremiumItem(it, onLocalPremiumChange) }
            alwaysShowDownloads?.let { alwaysShowDownloadsItem(it, onAlwaysShowDownloadsChange) }
            signUpPrivacy?.let { signUpPrivacyItem(it, onSignUpPrivacyChange) }
            alwaysAnimateStickers?.let { alwaysAnimateStickersItem(it, onAlwaysAnimateStickersChange) }
            hideStickerTime?.let { hideStickerTimeItem(it, onHideStickerTimeChange) }
            videoStickerCheckItem(videoStickerDecoder, stickerProblem)
            stickerPowerItem(stickersHeldStill)
        }
    }
}

@BonkiGramPreviews
@Composable
private fun BonkiFeaturesScreenPreview() {
    BonkiGramPreview {
        BonkiFeaturesScreen(
            onBack = {},
            ghostMode = true,
            hidePreview = true,
            keepDeleted = false,
            hideSponsored = true,
            unreadFirst = true,
            hideOnline = false,
            zalgoFilter = true,
        )
    }
}

@BonkiGramPreviews
@Composable
private fun BonkiFeaturesScreenOnPreview() {
    BonkiGramPreview {
        BonkiFeaturesScreen(
            onBack = {},
            ghostMode = true,
            hidePreview = true,
            keepDeleted = true,
            hideSponsored = true,
            unreadFirst = true,
            hideOnline = true,
            zalgoFilter = true,
        )
    }
}
