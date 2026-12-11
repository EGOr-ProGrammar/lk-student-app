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
            PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong()),
        ).metaData
        val base = metadata?.getString("studentAccountApiBaseUrl").orEmpty().trim()
        if (!base.startsWith("https://") || !base.endsWith("/api/v1/")) return null
        return startFeatureServices(context, base).also { services = it }
    }
}
