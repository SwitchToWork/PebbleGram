package dev.bonki.bonkigram.core.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.bonki.bonkigram.core.common.BonkiGramDispatchers.IO
import dev.bonki.bonkigram.core.common.Dispatcher
import dev.bonki.bonkigram.core.data.di.AccountScoped
import dev.bonki.bonkigram.core.domain.model.FileRef
import dev.bonki.bonkigram.core.domain.model.Sticker
import dev.bonki.bonkigram.core.domain.model.StickerFormat
import dev.bonki.bonkigram.core.domain.model.Thumbnail
import dev.bonki.bonkigram.core.domain.model.ThumbnailFormat
import dev.bonki.bonkigram.core.domain.repository.RecentStickersLimitOff
import dev.bonki.bonkigram.core.domain.repository.RecentStickersLimitRepository
import dev.bonki.bonkigram.core.domain.repository.RecentStickersRepository
import dev.bonki.bonkigram.core.tdlib.AccountSlot
import dev.bonki.bonkigram.core.tdlib.TdlibDirectories
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.inject.Inject

/**
 * [RecentStickersRepository] kept in this account's own directory (`recent_stickers.json`, beside TDLib's files): the
 * 200 stickers the user sent, newest first, across restarts. Telegram's own list stops at 30; this one goes ahead of it
 * in the sticker panel (inugram's "show all recent stickers", entinyGram I036).
 */
@AccountScoped
class LocalRecentStickersRepository
    @Inject
    constructor(
        @ApplicationContext context: Context,
        slot: AccountSlot,
        @Dispatcher(IO) private val io: CoroutineDispatcher,
        // "Recent stickers limit" (TenSeiGram's setting): how many to keep; the default keeps them all.
        private val limit: RecentStickersLimitRepository = RecentStickersLimitOff,
    ) : RecentStickersRepository {
        private val file = TdlibDirectories.of(context.filesDir, slot).root.resolve(FILE_NAME)

        private val stickers = MutableStateFlow(read())

        override val recent: Flow<List<Sticker>> = stickers

        override suspend fun remember(sticker: Sticker) {
            val most = limit.limit.first().coerceAtMost(RecentStickersRepository.MAX)
            stickers.update { list ->
                (listOf(sticker) + list.filterNot { it.file.id == sticker.file.id }).take(most)
            }
            withContext(io) { write(stickers.value) }
        }

        /** What was kept last time; an unreadable file is no list. */
        private fun read(): List<Sticker> =
            try {
                if (!file.exists()) {
                    emptyList()
                } else {
                    val array = JSONArray(file.readText())
                    (0 until array.length()).mapNotNull { index -> array.optJSONObject(index)?.toSticker() }
                }
            } catch (_: Exception) {
                emptyList()
            }

        private fun write(list: List<Sticker>) {
            try {
                file.parentFile?.mkdirs()
                val array = JSONArray()
                list.forEach { array.put(it.toJson()) }
                file.writeText(array.toString())
            } catch (_: Exception) {
                // A list that cannot be written is kept in memory for the session.
            }
        }

        private companion object {
            const val FILE_NAME = "recent_stickers.json"
        }
    }

private fun Sticker.toJson(): JSONObject =
    JSONObject().apply {
        put("setId", setId)
        put("width", width)
        put("height", height)
        put("emoji", emoji)
        put("format", format.name)
        put("file", file.toJson())
        put("customEmojiId", customEmojiId)
        thumbnail?.let { thumb ->
            put(
                "thumbnail",
                JSONObject().apply {
                    put("format", thumb.format.name)
                    put("width", thumb.width)
                    put("height", thumb.height)
                    put("file", thumb.file.toJson())
                },
            )
        }
    }

private fun JSONObject.toSticker(): Sticker? {
    val file = optJSONObject("file")?.toFile()
    val format = StickerFormat.entries.firstOrNull { it.name == optString("format") }
    return if (file == null || format == null) {
        null
    } else {
        Sticker(
            setId = optLong("setId"),
            width = optInt("width"),
            height = optInt("height"),
            emoji = optString("emoji"),
            format = format,
            thumbnail = optJSONObject("thumbnail")?.toThumbnail(),
            file = file,
            customEmojiId = optLong("customEmojiId"),
        )
    }
}

/** The thumbnail [this] describes, or null where it names no file or no format it can read. */
private fun JSONObject.toThumbnail(): Thumbnail? {
    val file = optJSONObject("file")?.toFile()
    val format = ThumbnailFormat.entries.firstOrNull { it.name == optString("format") }
    return if (file == null || format == null) {
        null
    } else {
        Thumbnail(format, optInt("width"), optInt("height"), file)
    }
}

private fun JSONObject.toFile(): FileRef = FileRef(id = optInt("id"), size = optLong("size"))

private fun FileRef.toJson(): JSONObject =
    JSONObject().apply {
        put("id", id)
        put("size", size)
    }
