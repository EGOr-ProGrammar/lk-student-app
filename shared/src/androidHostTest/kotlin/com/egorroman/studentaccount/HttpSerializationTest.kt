package com.egorroman.studentaccount

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals

class HttpSerializationTest {
    @Serializable
    data class Response(val fullName: String)

    @Test
    fun decodesCamelCaseJson() = runTest {
        val engine = MockEngine {
            respond(
                content = """{"fullName":"Иван Петров"}""",
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        HttpClient(engine) { install(ContentNegotiation) { json() } }.use { client ->
            val response = client.get("https://example.test/api/v1/me").body<Response>()
            assertEquals("Иван Петров", response.fullName)
        }
    }
}