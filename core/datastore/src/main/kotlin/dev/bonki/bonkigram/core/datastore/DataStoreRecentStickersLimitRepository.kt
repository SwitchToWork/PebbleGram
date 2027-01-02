package dev.bonki.bonkigram.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import dev.bonki.bonkigram.core.common.result.DomainError
import dev.bonki.bonkigram.core.common.result.Outcome
import dev.bonki.bonkigram.core.domain.repository.RecentStickersLimitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** [RecentStickersLimitRepository] in the app's settings ([SettingsDataStore]); a missing key reads as the default. */
@Singleton
class DataStoreRecentStickersLimitRepository
    @Inject
    constructor(
        @param:SettingsDataStore private val dataStore: DataStore<Preferences>,
    ) : RecentStickersLimitRepository {
        override val limit: Flow<Int> =
            dataStore.data
                .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
                .map { preferences -> preferences.limit() }
                .distinctUntilChanged()

        override suspend fun setLimit(limit: Int): Outcome<Unit> =
            try {
                dataStore.edit { it[RECENT_STICKERS_LIMIT] = limit }
                Outcome.Success(Unit)
            } catch (error: IOException) {
                Outcome.Failure(DomainError.Unknown(code = 0, message = "Settings not saved: ${error.message}"))
            }
    }

/** The limit saved in this settings file: a value not offered reads as the default. */
private fun Preferences.limit(): Int =
    this[RECENT_STICKERS_LIMIT]
        ?.takeIf { it in RecentStickersLimitRepository.CHOICES }
        ?: RecentStickersLimitRepository.DEFAULT

// The key in the settings file; renaming it loses what users saved under it.
private val RECENT_STICKERS_LIMIT = intPreferencesKey("bonki.recent_stickers_limit")
