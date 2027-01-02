package dev.bonki.bonkigram.core.data.repository

import dev.bonki.bonkigram.core.common.ApplicationScope
import dev.bonki.bonkigram.core.data.di.AccountScoped
import dev.bonki.bonkigram.core.domain.repository.ExtremeSpeedOff
import dev.bonki.bonkigram.core.domain.repository.ExtremeSpeedRepository
import dev.bonki.bonkigram.core.tdlib.AuthState
import dev.bonki.bonkigram.core.tdlib.TdlibClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.drinkless.tdlib.TdApi
import javax.inject.Inject

/**
 * "Extreme speed" (TenSeiGram's boost, as far as TDLib allows): sets TDLib's `session_count` option to
 * [EXTREME_SESSIONS] while the setting is on and back to [DEFAULT_SESSIONS] while it is off, at every login and every
 * change of the setting. TDLib then keeps that many parallel sessions to Telegram, runs 8 upload and 8 download
 * connections instead of 4 and 2, turns on its packet-flow splitting, and lifts its download resource limit eightfold
 * (`td/telegram/net/NetQueryDispatcher.cpp`, `td/telegram/files/FileDownloadManager.cpp`).
 */
@AccountScoped
class TdlibExtremeSpeed
    @Inject
    constructor(
        private val client: TdlibClient,
        @ApplicationScope private val scope: CoroutineScope,
        private val extremeSpeed: ExtremeSpeedRepository = ExtremeSpeedOff,
    ) {
        /** Follows the setting and the login: applied once TDLib is ready, and again at every change after that. */
        fun start() {
            combine(client.authState, extremeSpeed.enabled) { state, on -> state == AuthState.Ready to on }
                .distinctUntilChanged()
                .onEach { (ready, on) -> if (ready) apply(on) }
                .launchIn(scope)
        }

        /**
         * Tells TDLib how many sessions to keep: the boosted count or the default one. A TDLib that refuses the option
         * keeps its own count; the next login tries again.
         */
        private suspend fun apply(on: Boolean) {
            val sessions = if (on) EXTREME_SESSIONS else DEFAULT_SESSIONS
            client.request(TdApi.SetOption(SESSION_COUNT_OPTION, TdApi.OptionValueInteger(sessions)))
        }

        companion object {
            /** TDLib's option for the number of parallel sessions to a data center. */
            const val SESSION_COUNT_OPTION = "session_count"

            /** The sessions asked for while "Extreme speed" is on: TDLib's boosted connection counts start at 2. */
            const val EXTREME_SESSIONS = 8L

            /** TDLib's own count, restored while the setting is off. */
            const val DEFAULT_SESSIONS = 1L
        }
    }
