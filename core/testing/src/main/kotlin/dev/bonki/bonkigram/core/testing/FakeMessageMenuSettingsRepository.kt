package dev.bonki.bonkigram.core.testing

import dev.bonki.bonkigram.core.common.result.Outcome
import dev.bonki.bonkigram.core.domain.model.MessageMenuItem
import dev.bonki.bonkigram.core.domain.model.MessageMenuStyle
import dev.bonki.bonkigram.core.domain.repository.MessageMenuSettingsRepository
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** [MessageMenuSettingsRepository] in memory: next to the message with nothing switched off at first, as in the app. */
class FakeMessageMenuSettingsRepository(
    style: MessageMenuStyle = MessageMenuStyle.FromBottom,
    switchedOff: PersistentSet<MessageMenuItem> = persistentSetOf(),
) : MessageMenuSettingsRepository {
    override val style = MutableStateFlow(style)
    override val switchedOff = MutableStateFlow(switchedOff)

    override suspend fun setStyle(style: MessageMenuStyle): Outcome<Unit> {
        this.style.value = style
        return Outcome.Success(Unit)
    }

    override suspend fun setShown(
        item: MessageMenuItem,
        shown: Boolean,
    ): Outcome<Unit> {
        switchedOff.update { if (shown) it.removing(item) else it.adding(item) }
        return Outcome.Success(Unit)
    }
}
