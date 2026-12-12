package com.egorroman.studentaccount

import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.egorroman.studentaccount.di.startFeatureServices
import com.egorroman.studentaccount.feature.FeatureServices
import com.egorroman.studentaccount.feature.StudentApplication

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val services = RuntimeGraph.services(applicationContext)
        setContent { StudentApplication(services) }
    }
}

private object RuntimeGraph {
    private var services: FeatureServices? = null

    @Synchronized
    fun services(context: Context): FeatureServices? {
        services?.let { return it }
        val metadata = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA,
        ).metaData
        val base = metadata?.getString("studentAccountApiBaseUrl").orEmpty().trim()
        val debug = context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (!com.egorroman.studentaccount.data.remote.isSupportedApiUrl(base, debug)) return null
        return startFeatureServices(context, base).also { services = it }
    }
}
