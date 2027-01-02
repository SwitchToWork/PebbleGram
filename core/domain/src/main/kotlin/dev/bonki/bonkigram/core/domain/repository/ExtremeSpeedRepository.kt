package dev.bonki.bonkigram.core.domain.repository

import dev.bonki.bonkigram.core.common.result.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * "Extreme speed" (TenSeiGram's boost, as far as TDLib allows): while it is on, TDLib runs several parallel sessions
 * to Telegram (`session_count`), which raises the download and upload connection counts from 2/4 to 8 each, turns on
 * its packet-flow splitting and lifts its download resource limit eightfold. Off by default, kept on this device.
 */
interface ExtremeSpeedRepository {
    /** Whether the extra sessions are asked for, then every change. Never fails: unreadable reads as off. */
    val enabled: Flow<Boolean>

    /** Saves it; fails with `DomainError.Unknown` if it cannot be written (a full disk). */
    suspend fun setEnabled(enabled: Boolean): Outcome<Unit>
}

/** An [ExtremeSpeedRepository] that is always off: the default of code built without the setting. */
object ExtremeSpeedOff : ExtremeSpeedRepository {
    override val enabled: Flow<Boolean> = flowOf(false)

    override suspend fun setEnabled(enabled: Boolean): Outcome<Unit> = Outcome.Success(Unit)
}
