package com.future.life.data.backup

import com.future.life.data.prefs.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    @Test
    fun roundTripPreservesTablesAndPrefsAndExcludesGeminiApiKey() {
        val prefs = UserPreferences(
            onboardingComplete = true,
            userName = "Alex",
            paletteId = "arctic_steel",
            geminiApiKey = "SECRET_KEY_DO_NOT_EXPORT",
            hapticsEnabled = true,
            soundsEnabled = true,
            focusDurationMin = 45
        )
        val tables = BACKUP_TABLES.associateWith { emptyList<Map<String, Any?>>() }.toMutableMap()
        tables["tasks"] = listOf(
            linkedMapOf(
                "id" to 1L,
                "title" to "Ship backup",
                "completed" to 0L,
                "notes" to "line1\n\"quoted\""
            )
        )
        tables["habits"] = listOf(
            linkedMapOf(
                "id" to 7L,
                "name" to "Walk",
                "targetValue" to 2.5
            )
        )
        val original = BackupPayload(
            version = BACKUP_FORMAT_VERSION,
            exportedAt = 1_700_000_000_000L,
            prefs = BackupPrefs.from(prefs),
            tables = tables
        )

        val json = BackupCodec.encode(original)
        assertFalse("API key must never appear in backup JSON", json.contains("SECRET_KEY_DO_NOT_EXPORT"))
        assertFalse("geminiApiKey field must never appear in backup JSON", json.contains("geminiApiKey"))

        val decoded = BackupCodec.decodeAndValidate(json).getOrThrow()
        assertEquals(BACKUP_FORMAT_VERSION, decoded.version)
        assertEquals(1_700_000_000_000L, decoded.exportedAt)
        assertEquals("Alex", decoded.prefs.userName)
        assertEquals("arctic_steel", decoded.prefs.paletteId)
        assertEquals(45, decoded.prefs.focusDurationMin)
        assertEquals(true, decoded.prefs.soundsEnabled)

        val taskRow = decoded.tables.getValue("tasks").single()
        assertEquals(1L, taskRow["id"])
        assertEquals("Ship backup", taskRow["title"])
        assertEquals("line1\n\"quoted\"", taskRow["notes"])

        val habitRow = decoded.tables.getValue("habits").single()
        assertEquals(2.5, habitRow["targetValue"])
    }

    @Test
    fun rejectEmptyAndMalformedJson() {
        assertTrue(BackupCodec.decodeAndValidate("").isFailure)
        assertTrue(BackupCodec.decodeAndValidate("not json").isFailure)
        assertTrue(BackupCodec.decodeAndValidate("[]").isFailure)
    }

    @Test
    fun rejectUnsupportedVersion() {
        val raw = """{"version":99,"exportedAt":1,"prefs":{},"tables":{}}"""
        val res = BackupCodec.decodeAndValidate(raw)
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull()?.message.orEmpty().contains("Unsupported backup version"))
    }

    @Test
    fun rejectMissingTable() {
        val raw = """{"version":1,"exportedAt":1,"prefs":{},"tables":{"tasks":[]}}"""
        val res = BackupCodec.decodeAndValidate(raw)
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull()?.message.orEmpty().contains("Missing or invalid table"))
    }

    @Test
    fun rejectInvalidRowAndInvalidEnum() {
        val tablesJson = BACKUP_TABLES.joinToString(",") { name ->
            if (name == "tasks") """"$name":["bad-row"]""" else """"$name":[]"""
        }
        val badRow = """{"version":1,"exportedAt":1,"prefs":{},"tables":{$tablesJson}}"""
        assertTrue(BackupCodec.decodeAndValidate(badRow).isFailure)

        val emptyTablesJson = BACKUP_TABLES.joinToString(",") { """"$it":[]""" }
        val badEnum = """{"version":1,"exportedAt":1,"prefs":{"themeMode":"NEON"},"tables":{$emptyTablesJson}}"""
        assertTrue(BackupCodec.decodeAndValidate(badEnum).isFailure)
    }
}
