package dev.bonki.bonkigram.core.data.repository

import dev.bonki.bonkigram.core.common.ApplicationScope
import dev.bonki.bonkigram.core.common.result.Outcome
import dev.bonki.bonkigram.core.common.result.getOrNull
import dev.bonki.bonkigram.core.common.result.map
import dev.bonki.bonkigram.core.data.di.AccountScoped
import dev.bonki.bonkigram.core.data.mapper.toSticker
import dev.bonki.bonkigram.core.data.updates.TdlibUpdateRouter
import dev.bonki.bonkigram.core.data.updates.updateRouter
import dev.bonki.bonkigram.core.domain.model.Sticker
import dev.bonki.bonkigram.core.domain.model.StickerSetKind
import dev.bonki.bonkigram.core.domain.model.StickerSetSummary
import dev.bonki.bonkigram.core.domain.repository.RecentStickersLimitOff
import dev.bonki.bonkigram.core.domain.repository.RecentStickersLimitRepository
import dev.bonki.bonkigram.core.domain.repository.RecentStickersOff
import dev.bonki.bonkigram.core.domain.repository.RecentStickersRepository
import dev.bonki.bonkigram.core.domain.repository.StickerRepository
import dev.bonki.bonkigram.core.tdlib.TdlibClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import kotlin.reflect.KClass

/**
 * [StickerRepository] on TDLib's sticker lists: `getInstalledStickerSets`, `getRecentStickers` (sent, not attached to
 * photos) and `getFavoriteStickers`, each read again on its update (`updateInstalledStickerSets`,
 * `updateRecentStickers`, `updateFavoriteStickers`), which carry only ids; `getStickerSet` for a set's stickers; and
 * `getStickers` (the installed sets' only) with `searchStickers` (public sets) for the stickers of an emoji.
 * TDLib keeps all of them in its database and answers from it, so reading again costs little. No cache of its own:
 * the panel reads the lists only while it shows.
 */
@AccountScoped
class TdlibStickerRepository
    @Inject
    constructor(
        private val client: TdlibClient,
        @ApplicationScope private val scope: CoroutineScope,
        // Nothing kept where the local list is not wired; the app always has one.
        private val localRecent: RecentStickersRepository = RecentStickersOff,
        // "Recent stickers limit" (TenSeiGram's setting): how many recent stickers the panel shows.
        private val recentLimit: RecentStickersLimitRepository = RecentStickersLimitOff,
    ) : StickerRepository {
        override fun installedSets(): Flow<Outcome<List<StickerSetSummary>>> =
            client.updateRouter(scope).readOn(setOf(TdApi.UpdateInstalledStickerSets::class), { it.isRegular() }) {
                client.request(TdApi.GetInstalledStickerSets(TdApi.StickerTypeRegular())).map { result ->
                    result.sets.orEmpty().map { it.toStickerSetSummary() }
                }
            }

        /**
         * Telegram's recent stickers (30 at most) with the [RecentStickersRepository] kept on this device ahead of them
         * (up to 200, inugram's "show all recent stickers"): what the user sent here first, then Telegram's others.
         */
        override fun recentStickers(): Flow<Outcome<List<Sticker>>> =
            combine(
                client.updateRouter(scope).readOn(setOf(TdApi.UpdateRecentStickers::class), { it.isSent() }) {
                    client.request(TdApi.GetRecentStickers(false)).map { it.toStickers() }
                },
                localRecent.recent,
                recentLimit.limit,
            ) { remote, local, limit ->
                remote.map { list -> mergedRecent(local, list, limit) }
            }

        override fun favoriteStickers(): Flow<Outcome<List<Sticker>>> =
            client.updateRouter(scope).readOn(setOf(TdApi.UpdateFavoriteStickers::class)) {
                client.request(TdApi.GetFavoriteStickers()).map { it.toStickers() }
            }

        override suspend fun stickerSet(setId: Long): Outcome<List<Sticker>> =
            client.request(TdApi.GetStickerSet(setId)).map { set ->
                set.stickers.orEmpty().mapNotNull { it.toSticker() }
            }

        override suspend fun stickersForEmoji(
            emoji: String,
            chatId: Long,
            allSets: Boolean,
        ): Outcome<List<Sticker>> {
            val mine = installedStickersFor(emoji, chatId)
            if (!allSets || mine !is Outcome.Success) return mine
            val public =
                client
                    .request(TdApi.SearchStickers(TdApi.StickerTypeRegular(), emoji, "", emptyArray(), 0, LIMIT))
                    .map { it.toStickers() }
                    .getOrNull()
                    .orEmpty()
            return Outcome.Success((mine.value + public).distinctBy { it.file.id })
        }

        /**
         * The installed sets' stickers for [emoji]: getStickers mixes in favorite, recent and trending stickers, so
         * only those of a set the user installed stay.
         */
        private suspend fun installedStickersFor(
            emoji: String,
            chatId: Long,
        ): Outcome<List<Sticker>> {
            val sets = client.request(TdApi.GetInstalledStickerSets(TdApi.StickerTypeRegular()))
            val installed =
                (sets as? Outcome.Success)
                    ?.value
                    ?.sets
                    .orEmpty()
                    .mapTo(HashSet()) { it.id }
            if (sets is Outcome.Failure) return sets
            return client
                .request(TdApi.GetStickers(TdApi.StickerTypeRegular(), emoji, LIMIT, chatId))
                .map { found -> found.toStickers().filter { it.setId in installed } }
        }

        private fun TdApi.Stickers.toStickers(): List<Sticker> = stickers.orEmpty().mapNotNull { it.toSticker() }

        private companion object {
            /** The most stickers suggested for an emoji, from each source. */
            const val LIMIT = 20
        }
    }

/** A sticker set as the panel and Settings → Stickers show it: its first cover stands for it. */
internal fun TdApi.StickerSetInfo.toStickerSetSummary() =
    StickerSetSummary(
        id = id,
        title = title.orEmpty(),
        size = size,
        cover = covers?.firstOrNull()?.toSticker(),
        name = name.orEmpty(),
        isInstalled = isInstalled,
        isArchived = isArchived,
        isOfficial = isOfficial,
        isViewed = isViewed,
        kind = stickerType.toStickerSetKind(),
    )

/** What a set of td_api.tl's [TdApi.StickerType] holds: custom emoji, or stickers (masks among them). */
internal fun TdApi.StickerType?.toStickerSetKind(): StickerSetKind =
    if (this is TdApi.StickerTypeCustomEmoji) StickerSetKind.Emoji else StickerSetKind.Stickers

/**
 * [read] once subscribed to the updates of [types], so no change in between is missed, then again on every one of them
 * that [changes] says is about it. Updates that come while a read is under way wait for it (the router buffers them),
 * so each read sees the list as it is after them.
 */
internal fun <T> TdlibUpdateRouter.readOn(
    types: Set<KClass<out TdApi.Update>>,
    changes: (TdApi.Update) -> Boolean = { true },
    read: suspend () -> Outcome<T>,
): Flow<Outcome<T>> =
    updates(types) { emit(ReadNow) }
        .filter { it === ReadNow || changes(it) }
        .map { read() }

private fun TdApi.Update.isRegular() =
    this is TdApi.UpdateInstalledStickerSets && stickerType is TdApi.StickerTypeRegular

private fun TdApi.Update.isSent() = this is TdApi.UpdateRecentStickers && !isAttached

/** Marks the point of subscription in [readOn]: the first read; never sent by TDLib. */
private object ReadNow : TdApi.Update() {
    override fun getConstructor() = 0
}

/**
 * [local] (newest first) ahead of Telegram's [remote], without repeats, at most [limit] (the "Recent stickers limit"
 * setting, never more than [RecentStickersRepository.MAX]).
 */
private fun mergedRecent(
    local: List<Sticker>,
    remote: List<Sticker>,
    limit: Int,
): List<Sticker> {
    val seen = local.mapTo(mutableSetOf()) { it.file.id }
    val most = limit.coerceAtMost(RecentStickersRepository.MAX)
    return (local + remote.filter { it.file.id !in seen }).take(most)
}
