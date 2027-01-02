package dev.bonki.bonkigram.core.data.di

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.bonki.bonkigram.core.common.BonkiGramDispatchers.Default
import dev.bonki.bonkigram.core.common.BonkiGramDispatchers.IO
import dev.bonki.bonkigram.core.common.Dispatcher
import dev.bonki.bonkigram.core.common.time.WallClock
import dev.bonki.bonkigram.core.data.account.SignedInUsers
import dev.bonki.bonkigram.core.data.attachment.UploadFiles
import dev.bonki.bonkigram.core.data.export.DocumentTree
import dev.bonki.bonkigram.core.data.repository.AndroidNetworkRepository
import dev.bonki.bonkigram.core.domain.repository.AppLockRepository
import dev.bonki.bonkigram.core.domain.repository.BypassProtectedRepository
import dev.bonki.bonkigram.core.domain.repository.CleanLinksRepository
import dev.bonki.bonkigram.core.domain.repository.ComposerSettingsRepository
import dev.bonki.bonkigram.core.domain.repository.ContactSyncSettingsRepository
import dev.bonki.bonkigram.core.domain.repository.DeviceContactsRepository
import dev.bonki.bonkigram.core.domain.repository.ExtremeSpeedRepository
import dev.bonki.bonkigram.core.domain.repository.GhostModeRepository
import dev.bonki.bonkigram.core.domain.repository.KeepDeletedMessagesRepository
import dev.bonki.bonkigram.core.domain.repository.KeywordAlertsRepository
import dev.bonki.bonkigram.core.domain.repository.LinkPreviewSettingsRepository
import dev.bonki.bonkigram.core.domain.repository.LocalPinnedChatsRepository
import dev.bonki.bonkigram.core.domain.repository.LocalPremiumRepository
import dev.bonki.bonkigram.core.domain.repository.LockedChatIdsRepository
import dev.bonki.bonkigram.core.domain.repository.PasscodeRepository
import dev.bonki.bonkigram.core.domain.repository.PushTokenSource
import dev.bonki.bonkigram.core.domain.repository.SignUpPrivacyRepository
import dev.bonki.bonkigram.core.domain.repository.UnreadFirstRepository
import kotlinx.coroutines.CoroutineDispatcher
import java.util.Optional

/**
 * What an account's graph ([AccountComponent]) takes from the app's: the device's parts, the app's own settings and
 * the dispatchers; its scope is its own ([AccountComponent.Factory]). `:app` hands it over from Hilt's graph, which
 * holds one of each for every account. A new account repository that needs something else from the app adds it here.
 */
@Suppress("TooManyFunctions")
interface AccountDependencies {
    @ApplicationContext
    fun context(): Context

    @Dispatcher(IO)
    fun ioDispatcher(): CoroutineDispatcher

    @Dispatcher(Default)
    fun defaultDispatcher(): CoroutineDispatcher

    fun wallClock(): WallClock

    fun uploadFiles(): UploadFiles

    fun androidNetworkRepository(): AndroidNetworkRepository

    fun documentTree(): DocumentTree

    fun deviceContactsRepository(): DeviceContactsRepository

    fun passcodeRepository(): PasscodeRepository

    /** The passcode lock is the app's (`DeviceModule`); the chat lock of each account follows it. */
    fun appLockRepository(): AppLockRepository

    fun linkPreviewSettingsRepository(): LinkPreviewSettingsRepository

    /** Whether a text loses its links' tracking parameters as it is sent (`OutgoingLinkCleaner`, FR-X8). */
    fun cleanLinksRepository(): CleanLinksRepository

    /** Whether messages go without sound unless the user picks otherwise (`SendDefaults`, FR-X11). */
    fun composerSettingsRepository(): ComposerSettingsRepository

    fun contactSyncSettingsRepository(): ContactSyncSettingsRepository

    fun lockedChatIdsRepository(): LockedChatIdsRepository

    /** Keyword alerts' words and where they look are the app's; each account matches its own messages with them. */
    fun keywordAlertsRepository(): KeywordAlertsRepository

    fun pushTokenSource(): Optional<PushTokenSource>

    /** The other accounts' users, which an account's push registration names. */
    fun signedInUsers(): SignedInUsers

    /** Ghost mode (entinyGram FE001): whether read receipts, presence and typing are hidden. */
    fun ghostModeRepository(): GhostModeRepository

    /** Keep deleted messages (entinyGram FE002): whether a deleted message stays in the chat. */
    fun keepDeletedMessagesRepository(): KeepDeletedMessagesRepository

    /** Unread chats first (entinyGram): whether the chat list puts unread chats above the rest. */
    fun unreadFirstRepository(): UnreadFirstRepository

    /** Local Telegram Premium (AyuGram, entinyGram E047): whether the user counts as premium on this device. */
    fun localPremiumRepository(): LocalPremiumRepository

    /** Sign-up privacy (entinyGram FE009): whether registering asks Telegram not to tell contacts the user joined. */
    fun signUpPrivacyRepository(): SignUpPrivacyRepository

    /** Chats pinned on this device beyond Telegram's limit (entinyGram's unlimited pinned chats). */
    fun localPinnedChatsRepository(): LocalPinnedChatsRepository

    /** "Protected chats" (entinyGram's protected chats bypass): protected messages offered as saveable. */
    fun bypassProtectedRepository(): BypassProtectedRepository

    /** "Extreme speed" (TenSeiGram's boost): TDLib's parallel sessions, while the setting is on. */
    fun extremeSpeedRepository(): ExtremeSpeedRepository

    /** "Recent stickers limit" (TenSeiGram's setting): how many recent stickers the panel keeps and shows. */
    fun recentStickersLimitRepository(): RecentStickersLimitRepository
}
