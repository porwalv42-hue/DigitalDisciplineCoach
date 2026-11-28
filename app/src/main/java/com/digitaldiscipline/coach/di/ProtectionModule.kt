package com.digitaldiscipline.coach.di

import com.digitaldiscipline.coach.domain.repository.ProtectionSystemInspector
import com.digitaldiscipline.coach.protection.permission.AndroidProtectionPermissionManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Binds Android platform safeguard inspectors to domain-layer contracts.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ProtectionModule {

    @Binds
    @Singleton
    abstract fun bindProtectionSystemInspector(
        manager: AndroidProtectionPermissionManager,
    ): ProtectionSystemInspector
}
