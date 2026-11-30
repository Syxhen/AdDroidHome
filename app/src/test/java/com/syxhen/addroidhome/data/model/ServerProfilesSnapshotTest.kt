package com.syxhen.addroidhome.data.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerProfilesSnapshotTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `displayLabel prefers trimmed custom name and falls back to displayHost`() {
        val labeled = ServerConfig(
            baseUrl = "http://192.168.1.2:3000",
            name = "  Home Primary  ",
        )
        assertEquals("Home Primary", labeled.displayLabel)

        val unlabeled = ServerConfig(
            baseUrl = "http://192.168.1.2:3000",
            name = "   ",
        )
        assertEquals("192.168.1.2:3000", unlabeled.displayLabel)
    }

    @Test
    fun `upsert adds multiple profiles, deduplicates by url and username, and edits by id`() {
        var counter = 0
        val nextId = { "srv-${++counter}" }

        val first = ServerProfilesSnapshot().upsert(
            ServerConfig(
                baseUrl = "192.168.1.2:3000/control",
                username = " admin ",
                password = "pw1",
                name = " Home ",
            ),
            idGenerator = nextId,
        )
        assertEquals(1, first.profiles.size)
        assertEquals("srv-1", first.activeProfileId)
        assertEquals("http://192.168.1.2:3000", first.activeProfile?.baseUrl)
        assertEquals("admin", first.activeProfile?.username)
        assertEquals("Home", first.activeProfile?.name)

        // Upserting a second server appends it and switches activeProfileId
        val second = first.upsert(
            ServerConfig(
                baseUrl = "https://dns.lab.local",
                username = "ops",
                password = "pw2",
                name = "Lab",
            ),
            idGenerator = nextId,
        )
        assertEquals(2, second.profiles.size)
        assertEquals("srv-2", second.activeProfileId)

        // Upserting without id but matching URL + username updates existing entry in place
        val deduped = second.upsert(
            ServerConfig(
                baseUrl = "HTTP://192.168.1.2:3000/",
                username = "admin",
                password = "new-password",
                name = "Home Primary",
            ),
            idGenerator = nextId,
        )
        assertEquals(2, deduped.profiles.size)
        assertEquals("srv-1", deduped.activeProfileId)
        assertEquals("new-password", deduped.activeProfile?.password)
        assertEquals("Home Primary", deduped.activeProfile?.name)

        // Editing by id updates URL and credentials in place without duplicating
        val edited = deduped.upsert(
            ServerConfig(
                id = "srv-2",
                baseUrl = "https://dns2.lab.local",
                username = "ops2",
                password = "pw3",
                name = "Lab Renamed",
            ),
            idGenerator = nextId,
        )
        assertEquals(2, edited.profiles.size)
        assertEquals("srv-2", edited.activeProfileId)
        assertEquals("https://dns2.lab.local", edited.activeProfile?.baseUrl)
        assertEquals("Lab Renamed", edited.activeProfile?.name)
    }

    @Test
    fun `withActiveProfile and withoutProfile manage active selection safely`() {
        val snapshot = ServerProfilesSnapshot(
            profiles = listOf(
                ServerConfig(id = "a", baseUrl = "http://192.168.1.2:3000", name = "A"),
                ServerConfig(id = "b", baseUrl = "https://dns.lab.local", name = "B"),
            ),
            activeProfileId = "a",
        )

        val cleared = snapshot.withActiveProfile(null)
        assertNull(cleared.activeProfileId)
        assertNull(cleared.activeProfile)
        assertEquals(2, cleared.profiles.size)

        val unknown = snapshot.withActiveProfile("nonexistent")
        assertNull(unknown.activeProfileId)

        val switched = cleared.withActiveProfile("b")
        assertEquals("b", switched.activeProfileId)
        assertEquals("B", switched.activeProfile?.name)

        val removedInactive = switched.withoutProfile("a")
        assertEquals(1, removedInactive.profiles.size)
        assertEquals("b", removedInactive.activeProfileId)

        val removedActive = removedInactive.withoutProfile("b")
        assertTrue(removedActive.profiles.isEmpty())
        assertNull(removedActive.activeProfileId)
    }

    @Test
    fun `legacy single-server JSON deserializes into ServerConfig with default id and name`() {
        val legacyJson = """{"baseUrl":"http://192.168.1.2:3000","username":"admin","password":"secret","trustSelfSignedCerts":true}"""
        val decoded = json.decodeFromString<ServerConfig>(legacyJson)

        assertEquals("http://192.168.1.2:3000", decoded.baseUrl)
        assertEquals("admin", decoded.username)
        assertEquals("secret", decoded.password)
        assertTrue(decoded.trustSelfSignedCerts)
        assertEquals("", decoded.id)
        assertEquals("", decoded.name)
        assertEquals("192.168.1.2:3000", decoded.displayLabel)
    }
}
