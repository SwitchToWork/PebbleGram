package dev.bonki.bonkigram.feature.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.bonki.bonkigram.core.common.result.DomainError
import dev.bonki.bonkigram.core.common.result.onFailure
import dev.bonki.bonkigram.core.domain.repository.RecentStickersLimitRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * "Recent stickers limit" (TenSeiGram's setting): how many recent stickers the panel keeps and shows
 * ([RecentStickersLimitRepository]), null until read, then the limit saved; a change that cannot be saved is an error.
 */
@HiltViewModel
class RecentStickersLimitViewModel
    @Inject
    constructor(
        private val repository: RecentStickersLimitRepository,
    ) : ViewModel() {
        /** The limit saved, one of [RecentStickersLimitRepository.CHOICES]; null until read. */
        val limit: StateFlow<Int?> =
            repository.limit.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

        private val errorChannel = Channel<DomainError>(Channel.BUFFERED)

        /** Settings changes that could not be saved, each once. */
        val errors: Flow<DomainError> = errorChannel.receiveAsFlow()

        /** Saves [limit]; a change that cannot be saved is an error. */
        fun onLimitChange(limit: Int) {
            viewModelScope.launch { repository.setLimit(limit).onFailure { errorChannel.trySend(it) } }
        }

        private companion object {
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
