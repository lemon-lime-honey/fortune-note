package com.fortunenote.app

import android.app.Application
import android.content.Context
import com.fortunenote.app.data.AndroidBackupFileGateway
import com.fortunenote.app.data.BackupDataSource
import com.fortunenote.app.data.BackupFileGateway
import com.fortunenote.app.data.BundledLocationSeedSource
import com.fortunenote.app.data.FortuneRepository
import com.fortunenote.app.data.HoraryDataSource
import com.fortunenote.app.data.LocationHistoryStore
import com.fortunenote.app.data.LocationSearchRepository
import com.fortunenote.app.data.NominatimClient
import com.fortunenote.app.data.PlatformGeocoderDataSource
import com.fortunenote.app.data.ProfileDataSource
import com.fortunenote.app.ui.ChartErrorMessages
import uniffi.fortune_backend.FortuneClient
import java.io.File

class AppContainer(
    appContext: Context
) : AutoCloseable {
    private val dbFile: File = File(appContext.filesDir, "fortune_note.db")
    private val fortuneClient: FortuneClient = FortuneClient(dbFile.absolutePath)

    val repository: FortuneRepository = FortuneRepository(fortuneClient)
    val profiles: ProfileDataSource get() = repository.profiles
    val horary: HoraryDataSource get() = repository.horary
    val backup: BackupDataSource get() = repository.backup
    val backupFileGateway: BackupFileGateway = AndroidBackupFileGateway(appContext)
    val chartErrorMessages: ChartErrorMessages = ChartErrorMessages(
        sajuFailed = appContext.getString(R.string.err_saju_calc_failed),
        westernFailed = appContext.getString(R.string.err_western_calc_failed),
        vedicFailed = appContext.getString(R.string.err_vedic_calc_failed)
    )

    val locationSearchRepository: LocationSearchRepository = LocationSearchRepository(
        seedSource = BundledLocationSeedSource(appContext),
        historyStore = LocationHistoryStore(appContext),
        nominatimClient = NominatimClient(BuildConfig.VERSION_NAME),
        geocoderDataSource = PlatformGeocoderDataSource(appContext)
    )

    override fun close() {
        fortuneClient.close()
    }
}

class FortuneApp : Application() {
    val container: AppContainer by lazy { AppContainer(applicationContext) }

    override fun onTerminate() {
        container.close()
        super.onTerminate()
    }
}

fun Context.appContainer(): AppContainer =
    (applicationContext as FortuneApp).container
