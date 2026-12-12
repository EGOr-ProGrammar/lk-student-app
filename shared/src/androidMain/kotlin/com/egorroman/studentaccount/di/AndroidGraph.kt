package com.egorroman.studentaccount.di

import android.content.Context
import io.ktor.client.HttpClient
import com.egorroman.studentaccount.data.local.ScheduleCache
import com.egorroman.studentaccount.data.remote.ApiRequests
import com.egorroman.studentaccount.data.local.StudentDatabase
import com.egorroman.studentaccount.data.local.openSchedulePreferences
import com.egorroman.studentaccount.data.local.openStudentDatabase
import com.egorroman.studentaccount.data.remote.createApiClient
import com.egorroman.studentaccount.data.session.AndroidSessionStore
import com.egorroman.studentaccount.domain.repository.SessionStore
import com.egorroman.studentaccount.platform.AndroidNetworkStatus
import com.egorroman.studentaccount.platform.CampusTime
import com.egorroman.studentaccount.platform.NetworkStatus
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.dsl.module
import org.koin.plugin.module.dsl.startKoin

class ApiConfiguration(val baseUrl: String, val allowLocalDeviceApi: Boolean)

@Module
class AndroidPlatformModule {
    @Single fun database(context: Context) = openStudentDatabase(context)
    @Single fun schedule(database: StudentDatabase) = database.schedule()
    @Single fun schedulePreferences(context: Context) = openSchedulePreferences(context)
    @Single fun sessionStore(context: Context): SessionStore = AndroidSessionStore(context)
    @Single fun networkStatus(context: Context): NetworkStatus = AndroidNetworkStatus(context)
    @Single fun scheduleCache(database: StudentDatabase) = ScheduleCache(database)
    @Single fun api(client: HttpClient, sessions: SessionStore) = ApiRequests(client, sessions)
    @Single fun campusTime() = CampusTime()
    @Single fun http(configuration: ApiConfiguration) = createApiClient(OkHttp.create(), configuration.baseUrl, configuration.allowLocalDeviceApi)
}

@KoinApplication(modules = [AndroidPlatformModule::class])
class AndroidGraph

fun startAndroidGraph(context: Context, baseUrl: String) = startKoin<AndroidGraph> {
    modules(module {
        single<Context> { context.applicationContext }
        single { ApiConfiguration(baseUrl, context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) }
    })
}
