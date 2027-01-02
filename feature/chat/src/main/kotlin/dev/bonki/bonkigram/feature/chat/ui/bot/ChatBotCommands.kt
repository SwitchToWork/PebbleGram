package dev.bonki.bonkigram.feature.chat.ui.bot

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import dev.bonki.bonkigram.core.common.result.Outcome
import dev.bonki.bonkigram.core.common.result.onFailure
import dev.bonki.bonkigram.core.domain.model.BotCommand
import dev.bonki.bonkigram.core.domain.model.ChatBots
import dev.bonki.bonkigram.core.domain.model.FormattedText
import dev.bonki.bonkigram.core.domain.model.GroupMember
import dev.bonki.bonkigram.core.domain.model.MemberFilter
import dev.bonki.bonkigram.core.domain.model.MessageSender
import dev.bonki.bonkigram.core.domain.model.SendOptions
import dev.bonki.bonkigram.core.domain.model.User
import dev.bonki.bonkigram.core.domain.repository.ChatRepository
import dev.bonki.bonkigram.core.domain.repository.GroupInfoRepository
import dev.bonki.bonkigram.core.domain.repository.MessageRepository
import dev.bonki.bonkigram.core.domain.repository.UserRepository
import dev.bonki.bonkigram.core.navigation.MiniAppRoute
import dev.bonki.bonkigram.core.ui.text.UiText
import dev.bonki.bonkigram.core.ui.text.fullName
import dev.bonki.bonkigram.feature.chat.ui.BotEvent
import dev.bonki.bonkigram.feature.chat.ui.ChatContent
import dev.bonki.bonkigram.feature.chat.ui.ChatEffect
import dev.bonki.bonkigram.feature.chat.ui.ChatLog
import dev.bonki.bonkigram.feature.chat.ui.ChatUiState
import dev.bonki.bonkigram.feature.chat.ui.composer.ChatComposer
import dev.bonki.bonkigram.feature.chat.ui.composer.ComposerBar
import dev.bonki.bonkigram.feature.chat.ui.composer.ComposerMode
import dev.bonki.bonkigram.feature.chat.ui.composer.ComposerUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The bots of chat [chatId] for `ChatViewModel` (`REQUIREMENTS.md` FR-C5): their commands, a bot's menu button, its
 * description in the empty chat, and starting it.
 *
 * - **Bots** come from [BotInfoRepository.chatBots], following every change of the full info while the screen collects;
 *   a failure counts as no bots (logged without details), so the composer stays as in any chat.
 * - **Button** ([state]): where the bots offer commands or a bot has a menu button, the composer's pill starts with the
 *   bot button ([ComposerBotButton]): a bot's menu button, which opens a Mini App, takes the place of its commands'
 *   menu, as td_api.tl `botInfo.menu_button` says; without one it is "/", the commands. Not while editing.
 * - **Sheet** ([sheet], kept out of `ChatUiState`): the commands with their bots, following changes while it is open.
 * - **Suggestions** ([suggestions], kept out of `ChatUiState` as only the composer shows them): while the field holds a
 *   command being typed ([commandQuery]), and does not edit, the commands it starts.
 * - **Sending** ([BotEvent.SendCommand]): the command goes out as a text message through [messages] (the topic's, in a
 *   topic), replying where the composer replies ([ChatComposer.takeReply], given back if it is refused); a command
 *   being typed in the field goes with it. Telegram finds the command in the text itself. While "Confirm bot
 *   commands" is on (FR-X12) it waits in [commandToConfirm], kept across process death, until
 *   [BotEvent.ConfirmCommand] or [BotEvent.CancelCommand]. **Inserting** ([BotEvent.InsertCommand]) puts it into the
 *   field with a space, for its arguments, and focuses the field.
 * - **Start** ([BotEvent.Start]): a private chat with a bot whose history is empty (no last message), or that a start
 *   link opened ([BotStartInbox], its parameter kept in [savedState] across process death), shows "Start" in the
 *   composer's place ([withBots]); a tap sends `sendBotStartMessage`, once at a time, with the parameter. Never by
 *   itself.
 * - **Mini Apps**: a bot's menu button opens its Mini App ([MiniAppOpener]: the Mini App screen, or a snackbar while
 *   Settings' "Mini Apps" is off or the chat is secret).
 *
 * Runs in [scope], the view model's, on the main thread, as the text field.
 */
@Suppress("LongParameterList", "TooManyFunctions") // The chat, where its bots, messages and composer come from.
internal class ChatBotCommands(
    private val chatId: Long,
    private val sources: SlashSources,
    private val users: UserRepository,
    chats: ChatRepository,
    private val messages: MessageRepository,
    private val composer: ChatComposer,
    private val inbox: BotStartInbox,
    private val savedState: SavedStateHandle,
    private val scope: CoroutineScope,
    private val onEffect: (ChatEffect) -> Unit,
    private val log: ChatLog,
    confirmsCommands: Flow<Boolean> = flowOf(false),
    // The chat's members, for the mentions being typed ("@ali"); null where none are looked up.
    private val groups: GroupInfoRepository? = null,
) {
    private val confirms = confirmsCommands.stateIn(scope, SharingStarted.Eagerly, false)

    private val miniApps = MiniAppOpener(chatId, sources.miniApps, chats)

    /** The command waiting for "Send" in its question; null while none is. */
    val commandToConfirm: StateFlow<String?> = savedState.getStateFlow(KEY_COMMAND_TO_CONFIRM, null)

    private val chatBots: SharedFlow<ChatBots> =
        sources.bots
            .chatBots(chatId)
            .map { found ->
                when (found) {
                    is Outcome.Success -> {
                        found.value
                    }

                    is Outcome.Failure -> {
                        log.warn("Bots not loaded: ${found.error::class.simpleName}")
                        ChatBots.None
                    }
                }
            }.distinctUntilChanged()
            .shareIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), replay = 1)

    /** The commands with their bots' names, photos and usernames. */
    private val commands: Flow<ImmutableList<BotCommandItem>> =
        combine(chatBots, users.profiles) { bots, known ->
            bots.commands.map { it.toItem(inGroup = bots.bot == null, known) }.toImmutableList()
        }.distinctUntilChanged()

    private val startParameter = savedState.getStateFlow<String?>(KEY_START_PARAMETER, null)
    private val starting = MutableStateFlow(false)
    private val sheetOpen = MutableStateFlow(false)
    private val snippetSheetOpen = MutableStateFlow(false)

    /**
     * What the composer and the empty chat show of the bots: none at first, so the conversation never waits for a bot's
     * full info, which TDLib may ask the server for the first time.
     */
    val state: Flow<ChatBotState> =
        combine(
            chatBots.onStart { emit(ChatBots.None) },
            chats.chat(chatId).map { it != null && it.lastMessage == null }.distinctUntilChanged(),
            startParameter,
            starting,
            sources.snippets.snippets
                .map { it.isNotEmpty() }
                .distinctUntilChanged(),
        ) { bots, hasNoMessages, parameter, isStarting, hasSnippets ->
            val bot = bots.bot
            val menu = bot?.menuButton
            ChatBotState(
                button =
                    when {
                        menu != null -> ComposerBotButton.MiniApp(menu.text)
                        bots.commands.isNotEmpty() -> ComposerBotButton.Commands
                        else -> null
                    },
                intro =
                    bot?.takeIf { it.description.isNotEmpty() || it.photo != null || it.animation != null }?.let {
                        BotIntro(it.description, it.photo, it.animation)
                    },
                isBotChat = bot != null,
                hasNoMessages = hasNoMessages,
                startParameter = parameter,
                isStarting = isStarting,
                hasSnippets = hasSnippets,
            )
        }.distinctUntilChanged()

    /** The commands sheet, or the snippets sheet of the field's menu, while it is open; null while neither is. */
    val sheet: StateFlow<BotCommandsSheet?> =
        combine(
            sheetOpen,
            snippetSheetOpen,
            commands,
            sources.snippets.snippets,
        ) { open, snippetsOpen, commands, snippets ->
            when {
                open -> BotCommandsSheet(commands)
                snippetsOpen -> BotCommandsSheet(persistentListOf(), snippets)
                else -> null
            }
        }.stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    /**
     * The commands suggested for the command being typed, then the snippets for the "/" word before the cursor; null
     * while neither is typed or nothing matches, and while a message is edited.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val suggestions: StateFlow<CommandSuggestions?> =
        combine(
            snapshotFlow { typedQueries() }.distinctUntilChanged(),
            composer.mode,
        ) { words, mode -> words to mode }
            .flatMapLatest { (words, mode) ->
                val mention = words.mention
                when {
                    mode is ComposerMode.Editing -> flowOf(null)

                    // A mention being typed: the chat's members, as entinyGram's mention list shows them.
                    mention != null -> mentionSuggestions(mention)

                    else -> commandSuggestions(words)
                }
            }.distinctUntilChanged()
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    /** The commands for the command being typed, then the snippets for the "/" word before the cursor. */
    private fun commandSuggestions(words: TypedWords): Flow<CommandSuggestions?> =
        combine(commands, sources.snippets.snippets) { commands, snippets ->
            val matching =
                words.command
                    ?.let(commands::startingWith)
                    .orEmpty()
                    .toImmutableList()
            val named =
                words.snippet
                    ?.query
                    ?.let(snippets::namedFrom)
                    .orEmpty()
                    .toImmutableList()
            if (matching.isEmpty() && named.isEmpty()) {
                null
            } else {
                CommandSuggestions(words.command ?: words.snippet?.query.orEmpty(), matching, named)
            }
        }

    /** The chat's members whose names or usernames start with the mention [word] being typed. */
    private fun mentionSuggestions(word: MentionWord): Flow<CommandSuggestions?> =
        flow {
            val known = users.users.first()
            val found = groups?.members(chatId, MemberFilter.Recent, word.query, limit = MENTION_LIMIT)
            val members =
                (found as? Outcome.Success)
                    ?.value
                    ?.members
                    .orEmpty()
                    .mapNotNull { member -> candidate(member, known) }
                    .toImmutableList()
            emit(
                if (members.isEmpty()) {
                    null
                } else {
                    CommandSuggestions(word.query, persistentListOf(), persistentListOf(), members)
                },
            )
        }

    /** [member] as a mention suggestion: a user with a username, the only ones an "@name" can name. */
    private fun candidate(
        member: GroupMember,
        known: ImmutableMap<Long, User>,
    ): MentionCandidate? {
        val userId = (member.sender as? MessageSender.User)?.userId
        val user = userId?.let(known::get)
        val username = user?.usernames?.firstOrNull()
        return if (user != null && username != null) {
            MentionCandidate(user.id, user.fullName(), username, user.profilePhoto)
        } else {
            null
        }
    }

    /** The command, the snippet name and the mention being typed in the field, each null when there is none. */
    private fun typedQueries(): TypedWords {
        val state = composer.text.state
        val cursor = state.selection.takeIf { it.collapsed }?.end ?: -1
        return TypedWords(
            command = commandQuery(state.text),
            snippet = snippetQuery(state.text, cursor),
            mention = mentionQuery(state.text, cursor),
        )
    }

    /** Takes the start parameter of a link to this bot as it comes, also while the conversation is open. */
    fun start() {
        scope.launch {
            inbox.deliveredTo(chatId).filterNotNull().collect { parameter ->
                if (inbox.take(chatId, parameter)) savedState[KEY_START_PARAMETER] = parameter
            }
        }
    }

    fun onEvent(event: BotEvent) {
        when (event) {
            BotEvent.OpenMenu -> {
                openMenu()
            }

            BotEvent.DismissCommands -> {
                closeSheets()
            }

            BotEvent.OpenSnippets -> {
                snippetSheetOpen.value = true
            }

            is BotEvent.PickSnippet -> {
                pickSnippet(event.id)
            }

            is BotEvent.SendCommand -> {
                if (confirms.value) {
                    sheetOpen.value = false
                    savedState[KEY_COMMAND_TO_CONFIRM] = event.text
                } else {
                    send(event.text)
                }
            }

            BotEvent.ConfirmCommand -> {
                savedState.get<String>(KEY_COMMAND_TO_CONFIRM)?.let { command ->
                    savedState[KEY_COMMAND_TO_CONFIRM] = null
                    send(command)
                }
            }

            BotEvent.CancelCommand -> {
                savedState[KEY_COMMAND_TO_CONFIRM] = null
            }

            is BotEvent.InsertCommand -> {
                insert(event.text)
            }

            is BotEvent.InsertSnippet -> {
                insertSnippet(event.id)
            }

            is BotEvent.InsertMention -> {
                insertMention(event.userId)
            }

            BotEvent.Start -> {
                startBot()
            }
        }
    }

    private fun openMenu() {
        scope.launch {
            val bots = chatBots.first()
            val bot = bots.bot
            val menu = bot?.menuButton
            when {
                // The menu button opens the bot's Mini App (`openWebApp`, as an inline keyboard button).
                bot != null && menu != null -> {
                    onEffect(miniApps.open(bot.botUserId, MiniAppRoute.SOURCE_BUTTON, menu.url))
                }

                bots.commands.isNotEmpty() -> {
                    sheetOpen.value = true
                }
            }
        }
    }

    private fun send(text: String) {
        sheetOpen.value = false
        // The command being typed is what goes out.
        if (commandQuery(composer.text.state.text) != null) composer.text.setContent(FormattedText.Empty)
        val replyTo = composer.takeReply()
        scope.launch {
            val command = FormattedText(text, persistentListOf())
            messages.sendText(chatId, command, SendOptions(), replyTo).onFailure { error ->
                replyTo?.let(composer::restoreReply)
                onEffect(ChatEffect.ShowError(error))
            }
        }
    }

    private fun insert(text: String) {
        sheetOpen.value = false
        val field = composer.text
        val command = "$text "
        if (field.isBlank || commandQuery(field.state.text) != null) {
            field.setContent(FormattedText(command, persistentListOf()))
        } else {
            field.prepend(command)
        }
        onEffect(ChatEffect.FocusComposer)
    }

    private fun closeSheets() {
        sheetOpen.value = false
        snippetSheetOpen.value = false
    }

    private fun pickSnippet(id: Long) {
        val text =
            sheet.value
                ?.snippets
                ?.firstOrNull { it.id == id }
                ?.text ?: return
        closeSheets()
        composer.text.insert(text)
        onEffect(ChatEffect.FocusComposer)
    }

    private fun insertSnippet(id: Long) {
        val word = snippetQuery(composer.text.state.text, composer.text.state.selection.end) ?: return
        val text =
            suggestions.value
                ?.snippets
                ?.firstOrNull { it.id == id }
                ?.text ?: return
        composer.text.replaceRange(word.start, word.end, text)
        onEffect(ChatEffect.FocusComposer)
    }

    /** Puts the mention of [userId] in place of the "@word" typed for it, and focuses the field. */
    private fun insertMention(userId: Long) {
        val state = composer.text.state
        val word = mentionQuery(state.text, state.selection.end)
        val member = suggestions.value?.members?.firstOrNull { it.userId == userId }
        val username = member?.username?.takeIf { it.isNotEmpty() }
        if (word != null && username != null) {
            composer.text.replaceRange(word.start, word.end, "@$username ")
            onEffect(ChatEffect.FocusComposer)
        }
    }

    private fun startBot() {
        if (starting.value) return
        starting.value = true
        scope.launch {
            val bot = chatBots.first().bot
            if (bot == null) {
                starting.value = false
                return@launch
            }
            when (val started = sources.bots.sendStartMessage(bot.botUserId, chatId, startParameter.value.orEmpty())) {
                is Outcome.Success -> savedState[KEY_START_PARAMETER] = null
                is Outcome.Failure -> onEffect(ChatEffect.ShowError(started.error))
            }
            starting.value = false
        }
    }

    internal companion object {
        /** The start parameter of a link to this bot, until "Start" sent it. */
        const val KEY_START_PARAMETER = "chat.botStartParameter"

        /** The command waiting for "Send" in its question. */
        const val KEY_COMMAND_TO_CONFIRM = "chat.botCommandToConfirm"

        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

/**
 * What the composer and the empty chat show of the chat's bots: the pill's bot [button], the bot's [intro], and
 * whether "Start" shows: a private chat with a bot ([isBotChat]) without messages ([hasNoMessages], from the chat's
 * last message) or with a link's [startParameter]; [isStarting] while Telegram is asked.
 */
internal data class ChatBotState(
    val button: ComposerBotButton? = null,
    val intro: BotIntro? = null,
    val isBotChat: Boolean = false,
    val hasNoMessages: Boolean = false,
    val startParameter: String? = null,
    val isStarting: Boolean = false,
    val hasSnippets: Boolean = false,
)

/**
 * This state with [bots]: "Start" in the place of a composer the user could write in, where the bot chat has no
 * messages (the history is empty, or loading and the chat has no last message) or a start link opened it; otherwise
 * the composer with the bot button, except while editing; and the bot's intro for the empty chat.
 */
internal fun ChatUiState.withBots(bots: ChatBotState): ChatUiState {
    val available = composer as? ComposerUiState.Available
    val isEmpty = content == ChatContent.Empty || (content == ChatContent.Loading && bots.hasNoMessages)
    val composer =
        when {
            available == null -> {
                composer
            }

            bots.isBotChat && (bots.startParameter != null || isEmpty) -> {
                ComposerUiState.BotStart(bots.isStarting)
            }

            else -> {
                val editing = available.bar is ComposerBar.Edit
                available.copy(bot = bots.button.takeIf { !editing }, hasSnippets = bots.hasSnippets && !editing)
            }
        }
    return copy(composer = composer, botIntro = bots.intro)
}

/**
 * The command as the sheet and the suggestions show it: in a group ([inGroup]) with its bot from [users] and addressed
 * to it ("/start@helper_bot"), so other bots of the group leave it alone; a bot without a username takes "/start".
 */
private fun BotCommand.toItem(
    inGroup: Boolean,
    users: ImmutableMap<Long, User>,
): BotCommandItem {
    if (!inGroup) return BotCommandItem(command, "/$command", description)
    val bot = users[botUserId]
    val username = bot?.usernames?.firstOrNull()
    return BotCommandItem(
        command = command,
        text = if (username != null) "/$command@$username" else "/$command",
        description = description,
        bot = CommandBot(botUserId, bot?.fullName() ?: UiText.Plain(""), bot?.profilePhoto),
    )
}

/** The command, the snippet name and the mention being typed in the composer's field, each null when there is none. */
private data class TypedWords(
    val command: String?,
    val snippet: SlashWord?,
    val mention: MentionWord?,
)

/** The most members a mention suggests at once. */
private const val MENTION_LIMIT = 20
