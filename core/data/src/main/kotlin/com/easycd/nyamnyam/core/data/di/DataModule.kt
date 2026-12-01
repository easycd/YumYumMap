package com.easycd.nyamnyam.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.easycd.nyamnyam.core.data.backup.ZipBackupStore
import com.easycd.nyamnyam.core.data.device.AndroidPermissionGate
import com.easycd.nyamnyam.core.data.device.IntentExternalLinks
import com.easycd.nyamnyam.core.data.device.SystemTime
import com.easycd.nyamnyam.core.data.geo.AndroidGeocoderResolver
import com.easycd.nyamnyam.core.data.geo.NetworkStatus
import com.easycd.nyamnyam.core.data.location.FusedLocationProvider
import com.easycd.nyamnyam.core.data.photo.FilePhotoStore
import com.easycd.nyamnyam.core.data.repository.RoomPlaceRepository
import com.easycd.nyamnyam.core.data.settings.DataStoreSettings
import com.easycd.nyamnyam.domain.port.AddressResolver
import com.easycd.nyamnyam.domain.port.BackupStore
import com.easycd.nyamnyam.domain.port.Connectivity
import com.easycd.nyamnyam.domain.port.ExternalLinks
import com.easycd.nyamnyam.domain.port.LocationProvider
import com.easycd.nyamnyam.domain.port.PermissionGate
import com.easycd.nyamnyam.domain.port.PhotoStore
import com.easycd.nyamnyam.domain.port.PlaceRepository
import com.easycd.nyamnyam.domain.port.SettingsStore
import com.easycd.nyamnyam.domain.port.ShareChannel
import com.easycd.nyamnyam.domain.port.ShareFormatter
import com.easycd.nyamnyam.domain.port.TimeProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import javax.inject.Singleton

/** 도메인의 포트와 그 구현을 한곳에서 잇는다. 구현을 바꾸려면 여기 한 줄만 고친다. */
@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds
    @Singleton
    abstract fun places(impl: RoomPlaceRepository): PlaceRepository

    @Binds
    abstract fun photos(impl: FilePhotoStore): PhotoStore

    @Binds
    abstract fun location(impl: FusedLocationProvider): LocationProvider

    @Binds
    abstract fun addresses(impl: AndroidGeocoderResolver): AddressResolver

    @Binds
    @Singleton
    abstract fun settings(impl: DataStoreSettings): SettingsStore

    @Binds
    abstract fun permissions(impl: AndroidPermissionGate): PermissionGate

    @Binds
    abstract fun links(impl: IntentExternalLinks): ExternalLinks

    @Binds
    abstract fun time(impl: SystemTime): TimeProvider

    @Binds
    abstract fun connectivity(impl: NetworkStatus): Connectivity

    @Binds
    abstract fun backups(impl: ZipBackupStore): BackupStore

    /** 보내는 곳과 모양은 구현을 더해 등록한다(ShareModule). 아무것도 없어도 빈 묶음으로 주입된다. */
    @Multibinds
    abstract fun shareChannels(): Set<ShareChannel>

    @Multibinds
    abstract fun shareFormatters(): Set<ShareFormatter>

    companion object {
        @Provides
        @Singleton
        fun preferences(
            @ApplicationContext context: Context,
        ): DataStore<Preferences> =
            PreferenceDataStoreFactory.create {
                context.preferencesDataStoreFile(DataStoreSettings.FILE_NAME)
            }
    }
}
