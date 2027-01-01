package com.future.life.data.db

import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy

class AppDatabaseMigrationTest {

    @Test
    fun migration1To2CreatesAllNewIndicesFromSchema2() {
        val executedSql = mutableListOf<String>()
        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0] as String)
                return@newProxyInstance null
            }
            error("Unexpected method call in migration test: ${method.name}")
        } as SupportSQLiteDatabase

        AppDatabase.MIGRATION_1_2.migrate(fakeDb)

        val schemaDir = listOf(
            File("schemas/com.future.life.data.db.AppDatabase"),
            File("app/schemas/com.future.life.data.db.AppDatabase")
        ).firstOrNull { it.exists() } ?: error("Exported Room schemas directory not found.")

        val v1Indices = extractIndexNames(File(schemaDir, "1.json").readText())
        val v2Indices = extractIndexNames(File(schemaDir, "2.json").readText())
        val expectedNew = v2Indices - v1Indices

        val migratedIndices = executedSql.mapNotNull { sql ->
            Regex("""CREATE INDEX IF NOT EXISTS\s+(\S+)\s+ON""").find(sql)?.groupValues?.get(1)
        }.toSet()

        assertTrue("Expected at least one new index in v2 schema", expectedNew.isNotEmpty())
        assertEquals(expectedNew, migratedIndices)
        assertEquals(expectedNew.size, executedSql.size)
    }

    private fun extractIndexNames(schemaJson: String): Set<String> =
        Regex(""""name":\s*"(index_[^"]+)"""")
            .findAll(schemaJson)
            .map { it.groupValues[1] }
            .toSet()
}
