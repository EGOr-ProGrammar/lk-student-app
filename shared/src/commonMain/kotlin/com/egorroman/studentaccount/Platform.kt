package com.egorroman.studentaccount

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
