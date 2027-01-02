package dev.bonki.bonkigram.core.domain.repository

import dev.bonki.bonkigram.core.common.result.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * "Recent stickers limit" (TenSeiGram's setting): how many of the stickers the user sent BonkiGram keeps and shows
 * ahead of Telegram's own list (30). One of [CHOICES], [DEFAULT] until the user picks another, kept on this device.
 */
interface RecentStickersLimitRepository {
    /** The most recent stickers kept and shown, one of [CHOICES]. Never fails: unreadable reads as [DEFAULT]. */
    val limit: Flow<Int>

    /** Saves it; fails with `DomainError.Unknown` if it cannot be written (a full disk). */
    suspend fun setLimit(limit: Int): Outcome<Unit>

    companion object {
        /** The limits the user may choose, as TenSeiGram offers them. */
        val CHOICES: List<Int> = listOf(20, 50, 100, 150, 200)

        /** The limit until the user chooses another: the most BonkiGram keeps. */
        const val DEFAULT = 200
    }
}

/** A [RecentStickersLimitRepository] at [RecentStickersLimitRepository.DEFAULT]: code built without the setting. */
object RecentStickersLimitOff : RecentStickersLimitRepository {
    override val limit: Flow<Int> = flowOf(RecentStickersLimitRepository.DEFAULT)

    override suspend fun setLimit(limit: Int): Outcome<Unit> = Outcome.Success(Unit)
}
