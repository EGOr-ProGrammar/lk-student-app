package com.egorroman.studentaccount.di

import com.egorroman.studentaccount.data.repository.*
import com.egorroman.studentaccount.data.remote.ApiRequests
import com.egorroman.studentaccount.feature.FeatureServices
import org.koin.core.Koin

fun Koin.featureServices(): FeatureServices {
    val api = get<ApiRequests>()
    return FeatureServices(
        KtorAuthRepository(api), KtorProfileRepository(api), KtorAcademicRepository(api),
        KtorAttendanceRepository(api), KtorGradesRepository(api), get(), get(), get(), get(), get(),
    )
}

fun startFeatureServices(context: android.content.Context, baseUrl: String): FeatureServices =
    startAndroidGraph(context, baseUrl).koin.featureServices()