package com.egorroman.studentaccount.platform

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class CampusTime(
    private val clock: Clock = Clock.System,
    private val zone: TimeZone = TimeZone.of("Europe/Moscow"),
) {
    fun now() = clock.now()
    fun today() = now().toLocalDateTime(zone).date
}

interface NetworkStatus {
    fun isOnline(): Boolean
}
