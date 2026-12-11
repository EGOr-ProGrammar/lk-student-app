package com.egorroman.studentaccount

import com.egorroman.studentaccount.data.remote.dto.*
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PilotContractTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun staffProfileAllowsNullGroupAndYear() {
        val profile = json.decodeFromString<ProfileDto>(
            """{"id":"staff","fullName":"Иван Петров","role":"staff","group":null,"year":null,"extra":true}""",
        )
        assertEquals(RoleDto.Staff, profile.role)
        assertNull(profile.group)
        assertNull(profile.year)
    }

    @Test
    fun unknownRoleFailsClosed() {
        assertFailsWith<IllegalArgumentException> {
            json.decodeFromString<RoleDto>("\"unknown\"")
        }
    }

    @Test
    fun refreshUsesExactContractName() {
        assertEquals("""{"refreshToken":"sample"}""", json.encodeToString(RefreshInputDto("sample")))
    }
}
