package com.future.life.data.backup

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.withTransaction
import com.future.life.data.db.AppDatabase
import com.future.life.data.prefs.ThemeMode
import com.future.life.data.prefs.TimerState
import com.future.life.data.prefs.UserPreferences
import com.future.life.data.prefs.UserPreferencesRepository
import com.future.life.domain.FocusMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

const val BACKUP_FORMAT_VERSION = 1

/** All Room tables in parent-to-child order so FK-safe inserts follow this order and deletes reverse it. */
val BACKUP_TABLES: List<String> = listOf(
    "habits",
    "habit_logs",
    "tasks",
    "subtasks",
    "events",
    "activities",
    "routines",
    "routine_items",
    "goals",
    "milestones",
    "goal_updates",
    "trackers",
    "tracker_entries",
    "notes",
    "focus_sessions"
)

data class BackupPrefs(
    val onboardingComplete: Boolean = false,
    val userName: String = "",
    val themeMode: String = ThemeMode.DARK.name,
    val paletteId: String = "graphite_cyan",
    val customAccent: Int? = null,
    val customBackground: Int? = null,
    val customSurface: Int? = null,
    val compactMode: Boolean = false,
    val geminiModel: String = "gemini-3.5-flash-lite",
    val aliyaName: String = "Aliya",
    val aliyaFace: String = "ORIGINAL",
    val aliyaPersonality: String = "TSUNDERE",
    val aliyaMood: String = "NEUTRAL",
    val aliyaProactiveEnabled: Boolean = true,
    val calmMode: Boolean = false,
    val oneHandedMode: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundsEnabled: Boolean = false,
    val focusDurationMin: Int = 25,
    val shortBreakMin: Int = 5,
    val longBreakMin: Int = 15,
    val focusCategory: String = "Study",
    val focusLabel: String = "Deep focus",
    val timerState: String = TimerState.IDLE,
    val timerMode: String = FocusMode.FOCUS.name,
    val timerEndAt: Long = 0L,
    val timerRemainingSec: Int = 0,
    val timerPlannedSec: Int = 0,
    val timerStartedAt: Long = 0L,
    val timerLabel: String = "",
    val timerCategory: String = "Study",
    val timerTaskId: Long? = null
) {
    companion object {
        fun from(p: UserPreferences): BackupPrefs = BackupPrefs(
            onboardingComplete = p.onboardingComplete,
            userName = p.userName,
            themeMode = p.themeMode.name,
            paletteId = p.paletteId,
            customAccent = p.customAccent,
            customBackground = p.customBackground,
            customSurface = p.customSurface,
            compactMode = p.compactMode,
            // Intentionally excludes geminiApiKey.
            geminiModel = p.geminiModel,
            aliyaName = p.aliyaName,
            aliyaFace = p.aliyaFace,
            aliyaPersonality = p.aliyaPersonality,
            aliyaMood = p.aliyaMood,
            aliyaProactiveEnabled = p.aliyaProactiveEnabled,
            calmMode = p.calmMode,
            oneHandedMode = p.oneHandedMode,
            hapticsEnabled = p.hapticsEnabled,
            soundsEnabled = p.soundsEnabled,
            focusDurationMin = p.focusDurationMin,
            shortBreakMin = p.shortBreakMin,
            longBreakMin = p.longBreakMin,
            focusCategory = p.focusCategory,
            focusLabel = p.focusLabel,
            timerState = p.timerState,
            timerMode = p.timerMode.name,
            timerEndAt = p.timerEndAt,
            timerRemainingSec = p.timerRemainingSec,
            timerPlannedSec = p.timerPlannedSec,
            timerStartedAt = p.timerStartedAt,
            timerLabel = p.timerLabel,
            timerCategory = p.timerCategory,
            timerTaskId = p.timerTaskId
        )
    }
}

data class BackupPayload(
    val version: Int = BACKUP_FORMAT_VERSION,
    val exportedAt: Long,
    val prefs: BackupPrefs,
    val tables: Map<String, List<Map<String, Any?>>>
)

data class BackupSummary(
    val totalRows: Int,
    val tableCount: Int
)

object BackupCodec {
    fun encode(payload: BackupPayload): String {
        val prefsMap = linkedMapOf<String, Any?>(
            "onboardingComplete" to payload.prefs.onboardingComplete,
            "userName" to payload.prefs.userName,
            "themeMode" to payload.prefs.themeMode,
            "paletteId" to payload.prefs.paletteId,
            "customAccent" to payload.prefs.customAccent,
            "customBackground" to payload.prefs.customBackground,
            "customSurface" to payload.prefs.customSurface,
            "compactMode" to payload.prefs.compactMode,
            "geminiModel" to payload.prefs.geminiModel,
            "aliyaName" to payload.prefs.aliyaName,
            "aliyaFace" to payload.prefs.aliyaFace,
            "aliyaPersonality" to payload.prefs.aliyaPersonality,
            "aliyaMood" to payload.prefs.aliyaMood,
            "aliyaProactiveEnabled" to payload.prefs.aliyaProactiveEnabled,
            "calmMode" to payload.prefs.calmMode,
            "oneHandedMode" to payload.prefs.oneHandedMode,
            "hapticsEnabled" to payload.prefs.hapticsEnabled,
            "soundsEnabled" to payload.prefs.soundsEnabled,
            "focusDurationMin" to payload.prefs.focusDurationMin,
            "shortBreakMin" to payload.prefs.shortBreakMin,
            "longBreakMin" to payload.prefs.longBreakMin,
            "focusCategory" to payload.prefs.focusCategory,
            "focusLabel" to payload.prefs.focusLabel,
            "timerState" to payload.prefs.timerState,
            "timerMode" to payload.prefs.timerMode,
            "timerEndAt" to payload.prefs.timerEndAt,
            "timerRemainingSec" to payload.prefs.timerRemainingSec,
            "timerPlannedSec" to payload.prefs.timerPlannedSec,
            "timerStartedAt" to payload.prefs.timerStartedAt,
            "timerLabel" to payload.prefs.timerLabel,
            "timerCategory" to payload.prefs.timerCategory,
            "timerTaskId" to payload.prefs.timerTaskId
        )
        val root = linkedMapOf<String, Any?>(
            "version" to payload.version,
            "exportedAt" to payload.exportedAt,
            "prefs" to prefsMap,
            "tables" to BACKUP_TABLES.associateWith { name -> payload.tables[name].orEmpty() }
        )
        return SimpleJson.stringify(root)
    }

    @Suppress("UNCHECKED_CAST")
    fun decodeAndValidate(raw: String): Result<BackupPayload> = runCatching {
        if (raw.isBlank()) error("Backup file is empty.")
        val root = SimpleJson.parse(raw) as? Map<String, Any?>
            ?: error("Backup file must be a JSON object.")

        val versionNum = root["version"] as? Number
            ?: error("Missing or invalid backup version.")
        val version = versionNum.toInt()
        if (version != BACKUP_FORMAT_VERSION) {
            error("Unsupported backup version: $version (expected $BACKUP_FORMAT_VERSION).")
        }

        val exportedAt = (root["exportedAt"] as? Number)?.toLong()
            ?: error("Missing or invalid exportedAt timestamp.")

        val prefsObj = root["prefs"] as? Map<String, Any?>
            ?: error("Missing or invalid prefs section.")
        val prefs = parsePrefs(prefsObj)

        val tablesObj = root["tables"] as? Map<String, Any?>
            ?: error("Missing or invalid tables section.")
        val validatedTables = linkedMapOf<String, List<Map<String, Any?>>>()
        for (table in BACKUP_TABLES) {
            val rowsRaw = tablesObj[table] as? List<*>
                ?: error("Missing or invalid table '$table'.")
            val rows = rowsRaw.mapIndexed { idx, item ->
                val map = item as? Map<String, Any?>
                    ?: error("Invalid row $idx in table '$table'.")
                map
            }
            validatedTables[table] = rows
        }

        BackupPayload(
            version = version,
            exportedAt = exportedAt,
            prefs = prefs,
            tables = validatedTables
        )
    }

    private fun parsePrefs(m: Map<String, Any?>): BackupPrefs {
        fun bool(k: String, d: Boolean) = (m[k] as? Boolean) ?: d
        fun str(k: String, d: String) = (m[k] as? String) ?: d
        fun int(k: String, d: Int) = (m[k] as? Number)?.toInt() ?: d
        fun intOrNull(k: String) = (m[k] as? Number)?.toInt()
        fun long(k: String, d: Long) = (m[k] as? Number)?.toLong() ?: d
        fun longOrNull(k: String) = (m[k] as? Number)?.toLong()

        val themeMode = str("themeMode", ThemeMode.DARK.name)
        require(ThemeMode.entries.any { it.name == themeMode }) { "Invalid themeMode: $themeMode" }
        val timerMode = str("timerMode", FocusMode.FOCUS.name)
        require(FocusMode.entries.any { it.name == timerMode }) { "Invalid timerMode: $timerMode" }

        return BackupPrefs(
            onboardingComplete = bool("onboardingComplete", false),
            userName = str("userName", ""),
            themeMode = themeMode,
            paletteId = str("paletteId", "graphite_cyan"),
            customAccent = intOrNull("customAccent"),
            customBackground = intOrNull("customBackground"),
            customSurface = intOrNull("customSurface"),
            compactMode = bool("compactMode", false),
            geminiModel = str("geminiModel", "gemini-3.5-flash-lite"),
            aliyaName = str("aliyaName", "Aliya"),
            aliyaFace = str("aliyaFace", "ORIGINAL"),
            aliyaPersonality = str("aliyaPersonality", "TSUNDERE"),
            aliyaMood = str("aliyaMood", "NEUTRAL"),
            aliyaProactiveEnabled = bool("aliyaProactiveEnabled", true),
            calmMode = bool("calmMode", false),
            oneHandedMode = bool("oneHandedMode", false),
            hapticsEnabled = bool("hapticsEnabled", true),
            soundsEnabled = bool("soundsEnabled", false),
            focusDurationMin = int("focusDurationMin", 25).coerceIn(1, 180),
            shortBreakMin = int("shortBreakMin", 5).coerceIn(1, 60),
            longBreakMin = int("longBreakMin", 15).coerceIn(1, 90),
            focusCategory = str("focusCategory", "Study"),
            focusLabel = str("focusLabel", "Deep focus"),
            timerState = str("timerState", TimerState.IDLE),
            timerMode = timerMode,
            timerEndAt = long("timerEndAt", 0L),
            timerRemainingSec = int("timerRemainingSec", 0),
            timerPlannedSec = int("timerPlannedSec", 0),
            timerStartedAt = long("timerStartedAt", 0L),
            timerLabel = str("timerLabel", ""),
            timerCategory = str("timerCategory", "Study"),
            timerTaskId = longOrNull("timerTaskId")
        )
    }
}

class BackupManager(
    private val db: AppDatabase,
    private val prefsRepo: UserPreferencesRepository
) {
    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val currentPrefs = prefsRepo.preferences.first()
        val sqlite = db.openHelper.readableDatabase
        val tables = linkedMapOf<String, List<Map<String, Any?>>>()
        for (table in BACKUP_TABLES) {
            tables[table] = sqlite.query("SELECT * FROM `$table`").use { cursor ->
                readAllRows(cursor)
            }
        }
        BackupCodec.encode(
            BackupPayload(
                version = BACKUP_FORMAT_VERSION,
                exportedAt = System.currentTimeMillis(),
                prefs = BackupPrefs.from(currentPrefs),
                tables = tables
            )
        )
    }

    suspend fun importJson(raw: String): Result<BackupSummary> = withContext(Dispatchers.IO) {
        val payload = BackupCodec.decodeAndValidate(raw).getOrElse { return@withContext Result.failure(it) }
        runCatching {
            val totalRows = db.withTransaction {
                val sqlite = db.openHelper.writableDatabase
                for (table in BACKUP_TABLES.asReversed()) {
                    sqlite.delete(table, null, null)
                }
                var count = 0
                for (table in BACKUP_TABLES) {
                    val rows = payload.tables[table].orEmpty()
                    for (row in rows) {
                        val values = toContentValues(row)
                        val id = sqlite.insert(table, SQLiteDatabase.CONFLICT_ABORT, values)
                        if (id == -1L) error("Failed to insert row into $table.")
                        count++
                    }
                }
                count
            }
            prefsRepo.restoreFromBackup(payload.prefs)
            BackupSummary(totalRows = totalRows, tableCount = BACKUP_TABLES.size)
        }
    }

    private fun readAllRows(cursor: Cursor): List<Map<String, Any?>> {
        val rows = mutableListOf<Map<String, Any?>>()
        val cols = cursor.columnNames
        while (cursor.moveToNext()) {
            val map = linkedMapOf<String, Any?>()
            for (i in cols.indices) {
                map[cols[i]] = when (cursor.getType(i)) {
                    Cursor.FIELD_TYPE_NULL -> null
                    Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i)
                    Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(i)
                    Cursor.FIELD_TYPE_STRING -> cursor.getString(i)
                    else -> null
                }
            }
            rows.add(map)
        }
        return rows
    }

    private fun toContentValues(row: Map<String, Any?>): ContentValues {
        val cv = ContentValues(row.size)
        for ((k, v) in row) {
            when (v) {
                null -> cv.putNull(k)
                is Boolean -> cv.put(k, if (v) 1 else 0)
                is Long -> cv.put(k, v)
                is Int -> cv.put(k, v)
                is Double -> cv.put(k, v)
                is Number -> cv.put(k, v.toLong())
                is String -> cv.put(k, v)
                else -> error("Unsupported value type for column '$k': ${v::class.simpleName}")
            }
        }
        return cv
    }
}

/** Minimal zero-dependency JSON codec so backup round-trip and validation tests run on JVM without stubs. */
internal object SimpleJson {
    fun stringify(value: Any?): String = buildString { writeValue(value, this) }

    private fun writeValue(v: Any?, out: StringBuilder) {
        when (v) {
            null -> out.append("null")
            is Boolean -> out.append(if (v) "true" else "false")
            is Int, is Long -> out.append(v.toString())
            is Double -> {
                require(v.isFinite()) { "Cannot encode non-finite number: $v" }
                out.append(v.toString())
            }
            is Number -> out.append(v.toString())
            is String -> writeString(v, out)
            is Map<*, *> -> {
                out.append('{')
                var first = true
                for ((k, mv) in v) {
                    if (!first) out.append(',')
                    first = false
                    writeString(k.toString(), out)
                    out.append(':')
                    writeValue(mv, out)
                }
                out.append('}')
            }
            is List<*> -> {
                out.append('[')
                for (i in v.indices) {
                    if (i > 0) out.append(',')
                    writeValue(v[i], out)
                }
                out.append(']')
            }
            else -> error("Unsupported JSON type: ${v::class.simpleName}")
        }
    }

    private fun writeString(s: String, out: StringBuilder) {
        out.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\b' -> out.append("\\b")
                '\u000C' -> out.append("\\f")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> if (ch.code < 0x20) {
                    out.append("\\u%04x".format(ch.code))
                } else {
                    out.append(ch)
                }
            }
        }
        out.append('"')
    }

    fun parse(input: String): Any? {
        val p = Parser(input)
        val result = p.parseValue()
        p.skipWs()
        if (!p.eof()) error("Unexpected trailing content at index ${p.i}")
        return result
    }

    private class Parser(private val s: String) {
        var i = 0
        fun eof() = i >= s.length
        fun skipWs() {
            while (i < s.length && s[i] <= ' ') i++
        }

        fun parseValue(): Any? {
            skipWs()
            if (eof()) error("Unexpected end of JSON")
            return when (s[i]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> expectLiteral("true", true)
                'f' -> expectLiteral("false", false)
                'n' -> expectLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected character '${s[i]}' at index $i")
            }
        }

        private fun expectLiteral(lit: String, value: Any?): Any? {
            if (!s.startsWith(lit, i)) error("Expected '$lit' at index $i")
            i += lit.length
            return value
        }

        private fun parseObject(): Map<String, Any?> {
            i++ // {
            val map = linkedMapOf<String, Any?>()
            skipWs()
            if (!eof() && s[i] == '}') { i++; return map }
            while (true) {
                skipWs()
                if (eof() || s[i] != '"') error("Expected string key at index $i")
                val key = parseString()
                skipWs()
                if (eof() || s[i] != ':') error("Expected ':' at index $i")
                i++
                map[key] = parseValue()
                skipWs()
                if (eof()) error("Unterminated object")
                when (s[i]) {
                    ',' -> i++
                    '}' -> { i++; return map }
                    else -> error("Expected ',' or '}' at index $i")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            i++ // [
            val list = mutableListOf<Any?>()
            skipWs()
            if (!eof() && s[i] == ']') { i++; return list }
            while (true) {
                list.add(parseValue())
                skipWs()
                if (eof()) error("Unterminated array")
                when (s[i]) {
                    ',' -> i++
                    ']' -> { i++; return list }
                    else -> error("Expected ',' or ']' at index $i")
                }
            }
        }

        private fun parseString(): String {
            i++ // "
            val out = StringBuilder()
            while (i < s.length) {
                val ch = s[i++]
                if (ch == '"') return out.toString()
                if (ch == '\\') {
                    if (eof()) error("Unterminated escape sequence")
                    when (val esc = s[i++]) {
                        '"' -> out.append('"')
                        '\\' -> out.append('\\')
                        '/' -> out.append('/')
                        'b' -> out.append('\b')
                        'f' -> out.append('\u000C')
                        'n' -> out.append('\n')
                        'r' -> out.append('\r')
                        't' -> out.append('\t')
                        'u' -> {
                            if (i + 4 > s.length) error("Invalid unicode escape")
                            val hex = s.substring(i, i + 4)
                            out.append(hex.toInt(16).toChar())
                            i += 4
                        }
                        else -> error("Invalid escape '\\$esc'")
                    }
                } else {
                    out.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = i
            if (s[i] == '-') i++
            while (i < s.length && s[i] in '0'..'9') i++
            var isFloat = false
            if (i < s.length && s[i] == '.') {
                isFloat = true
                i++
                while (i < s.length && s[i] in '0'..'9') i++
            }
            if (i < s.length && (s[i] == 'e' || s[i] == 'E')) {
                isFloat = true
                i++
                if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
                while (i < s.length && s[i] in '0'..'9') i++
            }
            val token = s.substring(start, i)
            return if (isFloat) token.toDouble() else token.toLong()
        }
    }
}
