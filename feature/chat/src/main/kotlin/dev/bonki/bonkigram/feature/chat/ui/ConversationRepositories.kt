package dev.bonki.bonkigram.feature.chat.ui

import dev.bonki.bonkigram.core.domain.repository.AttachmentRepository
import dev.bonki.bonkigram.core.domain.repository.ChatRepository
import dev.bonki.bonkigram.core.domain.repository.GroupInfoRepository
import dev.bonki.bonkigram.core.domain.repository.GroupRepository
import dev.bonki.bonkigram.core.domain.repository.LinkPreviewRepository
import dev.bonki.bonkigram.core.domain.repository.MessageRepository
import dev.bonki.bonkigram.core.domain.repository.SearchRepository
import dev.bonki.bonkigram.core.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * What most parts of a conversation reach, which [ChatViewModel] hands to the holders of its parts beside their own
 * repositories: the users, chats, groups and search, and the history, texts sent and attachments ([messages] and
 * [attachments] the topic's in a topic's conversation).
 */
internal class ConversationRepositories(
    val users: UserRepository,
    val chats: ChatRepository,
    val search: SearchRepository,
    val groups: GroupRepository,
    val messages: MessageRepository,
    val attachments: AttachmentRepository,
    val linkPreviews: LinkPreviewRepository? = null,
    val zalgoFilter: Flow<Boolean> = flowOf(false),
    // The chat's members, for the mentions being typed ("@ali"); null where none are looked up.
    val groupInfo: GroupInfoRepository? = null,
)
