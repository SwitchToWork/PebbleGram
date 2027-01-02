package dev.bonki.bonkigram.core.datastore.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.bonki.bonkigram.core.datastore.DataStoreExtremeSpeedRepository
import dev.bonki.bonkigram.core.domain.repository.ExtremeSpeedRepository

/** "Extreme speed" (TenSeiGram's boost, TDLib's parallel sessions), in the settings file. */
@Module
@InstallIn(SingletonComponent::class)
interface ExtremeSpeedModule {
    @Binds
    fun extremeSpeedRepository(repository: DataStoreExtremeSpeedRepository): ExtremeSpeedRepository
}
