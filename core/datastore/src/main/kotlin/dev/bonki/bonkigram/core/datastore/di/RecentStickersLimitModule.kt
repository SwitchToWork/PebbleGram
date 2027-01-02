package dev.bonki.bonkigram.core.datastore.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.bonki.bonkigram.core.datastore.DataStoreRecentStickersLimitRepository
import dev.bonki.bonkigram.core.domain.repository.RecentStickersLimitRepository

/** "Recent stickers limit" (TenSeiGram's setting), in the settings file. */
@Module
@InstallIn(SingletonComponent::class)
interface RecentStickersLimitModule {
    @Binds
    fun recentStickersLimitRepository(repository: DataStoreRecentStickersLimitRepository): RecentStickersLimitRepository
}
