package com.example.data.backup

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.BuildConfig
import com.example.data.local.StudyDatabase
import com.example.data.local.entity.DailyReviewEntity
import com.example.data.local.entity.StudyPlanEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Pure offline JSON / ZIP Backup & Restore engine built on Android Storage Access Framework (SAF).
 * Zero storage permissions required; atomic database validation and parsing.
 */
class BackupManager(private val context: Context) {

    companion object {
        const val FORMAT_VERSION = 1
        private const val ZIP_DATA_ENTRY = "studylog_backup.json"
        private const val ZIP_META_ENTRY = "manifest.json"
        private const val MAX_BACKUP_BYTES = 50L * 1024L * 1024L // 50 MB safety cap
        private const val PREFS_NAME = "studylog_backup_prefs"
        private const val KEY_LAST_BACKUP_MILLIS = "last_backup_millis"
        private const val KEY_LAST_BACKUP_FORMAT = "last_backup_format"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLastBackupMillis(): Long = prefs.getLong(KEY_LAST_BACKUP_MILLIS, 0L)

    fun getLastBackupFormat(): String = prefs.getString(KEY_LAST_BACKUP_FORMAT, "") ?: ""

    private fun recordBackup(format: String) {
        prefs.edit()
            .putLong(KEY_LAST_BACKUP_MILLIS, System.currentTimeMillis())
            .putString(KEY_LAST_BACKUP_FORMAT, format)
            .apply()
    }

    fun suggestedFileName(asZip: Boolean): String {
        val stamp = DateUtils.formatTimestampForFile()
        val ext = if (asZip) "zip" else "json"
        return "studylog_backup_$stamp.$ext"
    }

    suspend fun exportToUri(
        uri: Uri,
        payload: BackupPayload,
        asZip: Boolean,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonBytes = serializePayload(payload).toByteArray(StandardCharsets.UTF_8)
            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: error("Could not open selected location for writing.")
            outputStream.use { out ->
                if (asZip) {
                    val manifest = JSONObject().apply {
                        put("app", "StudyLog")
                        put("formatVersion", FORMAT_VERSION)
                        put("databaseVersion", payload.databaseVersion)
                        put("exportedAtMillis", payload.exportedAtMillis)
                        put("sha256", sha256Hex(jsonBytes))
                        put("subjects", payload.subjects.size)
                        put("plans", payload.plans.size)
                        put("sessions", payload.sessions.size)
                        put("reviews", payload.reviews.size)
                    }.toString(2).toByteArray(StandardCharsets.UTF_8)

                    ZipOutputStream(out).use { zip ->
                        zip.putNextEntry(ZipEntry(ZIP_META_ENTRY))
                        zip.write(manifest)
                        zip.closeEntry()

                        zip.putNextEntry(ZipEntry(ZIP_DATA_ENTRY))
                        zip.write(jsonBytes)
                        zip.closeEntry()
                    }
                } else {
                    out.write(jsonBytes)
                }
                out.flush()
            }
            recordBackup(if (asZip) "ZIP" else "JSON")
        }
    }

    suspend fun readAndValidateUri(uri: Uri): Result<BackupPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveDisplayName(uri) ?: "backup"
            val rawBytes = readBoundedBytes(uri)
            val looksZip = rawBytes.size >= 4 &&
                rawBytes[0] == 0x50.toByte() &&
                rawBytes[1] == 0x4B.toByte() &&
                (rawBytes[2] == 0x03.toByte() || rawBytes[2] == 0x05.toByte())

            val jsonText = if (looksZip) {
                extractJsonFromZip(rawBytes)
            } else {
                String(rawBytes, StandardCharsets.UTF_8)
            }
            val payload = parseAndValidatePayload(jsonText)
            BackupPreview(fileName = fileName, isZip = looksZip, payload = payload)
        }
    }

    fun buildPayload(
        subjects: List<SubjectEntity>,
        plans: List<StudyPlanEntity>,
        sessions: List<StudySessionEntity>,
        reviews: List<DailyReviewEntity>,
        dailyGoalMinutes: Int? = null,
        examName: String? = null,
        examDateIso: String? = null,
        customMistakeChips: List<String>? = null,
        customFixChips: List<String>? = null,
    ): BackupPayload = BackupPayload(
        formatVersion = FORMAT_VERSION,
        databaseVersion = StudyDatabase.DB_VERSION,
        exportedAtMillis = System.currentTimeMillis(),
        appVersionName = BuildConfig.VERSION_NAME,
        subjects = subjects,
        plans = plans,
        sessions = sessions,
        reviews = reviews,
        dailyGoalMinutes = dailyGoalMinutes,
        examName = examName,
        examDateIso = examDateIso,
        customMistakeChips = customMistakeChips,
        customFixChips = customFixChips,
    )

    private fun readBoundedBytes(uri: Uri): ByteArray {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: error("Could not open selected file.")
        return inputStream.use { input ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var total = 0L
            while (true) {
                val read = input.read(chunk)
                if (read == -1) break
                total += read
                if (total > MAX_BACKUP_BYTES) {
                    error("Backup file exceeds the 50 MB safety limit.")
                }
                buffer.write(chunk, 0, read)
            }
            if (total == 0L) error("The selected file is empty.")
            buffer.toByteArray()
        }
    }

    private fun extractJsonFromZip(zipBytes: ByteArray): String {
        var dataJson: String? = null
        var fallbackJson: String? = null
        ZipInputStream(zipBytes.inputStream()).use { zis ->
            var entry = zis.nextEntry
            var totalExtracted = 0L
            while (entry != null) {
                val name = entry.name.substringAfterLast('/')
                if (!entry.isDirectory && name.endsWith(".json", ignoreCase = true)) {
                    val out = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    while (true) {
                        val read = zis.read(chunk)
                        if (read == -1) break
                        totalExtracted += read
                        if (totalExtracted > MAX_BACKUP_BYTES) {
                            error("Archive contents exceed the 50 MB safety limit.")
                        }
                        out.write(chunk, 0, read)
                    }
                    val text = out.toString(StandardCharsets.UTF_8.name())
                    if (name.equals(ZIP_DATA_ENTRY, ignoreCase = true)) {
                        dataJson = text
                    } else if (!name.equals(ZIP_META_ENTRY, ignoreCase = true)) {
                        fallbackJson = text
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return dataJson ?: fallbackJson
            ?: error("ZIP archive does not contain a valid StudyLog JSON backup.")
    }

    internal fun serializePayload(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("app", "StudyLog")
        root.put("formatVersion", payload.formatVersion)
        root.put("databaseVersion", payload.databaseVersion)
        root.put("exportedAtMillis", payload.exportedAtMillis)
        root.put("appVersionName", payload.appVersionName)
        if (payload.dailyGoalMinutes != null) {
            root.put("dailyGoalMinutes", payload.dailyGoalMinutes)
        }
        if (!payload.examName.isNullOrBlank()) {
            root.put("examName", payload.examName)
        }
        if (!payload.examDateIso.isNullOrBlank()) {
            root.put("examDateIso", payload.examDateIso)
        }
        if (!payload.customMistakeChips.isNullOrEmpty()) {
            val arr = JSONArray()
            payload.customMistakeChips.forEach { arr.put(it) }
            root.put("customMistakeChips", arr)
        }
        if (!payload.customFixChips.isNullOrEmpty()) {
            val arr = JSONArray()
            payload.customFixChips.forEach { arr.put(it) }
            root.put("customFixChips", arr)
        }

        val subjectsArr = JSONArray()
        payload.subjects.forEach { s ->
            subjectsArr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("colorHex", s.colorHex)
                    put("targetHours", s.targetHours)
                    put("isArchived", s.isArchived)
                    put("createdAtMillis", s.createdAtMillis)
                    put("updatedAtMillis", s.updatedAtMillis)
                },
            )
        }
        root.put("subjects", subjectsArr)

        val plansArr = JSONArray()
        payload.plans.forEach { p ->
            plansArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("subjectId", p.subjectId)
                    put("title", p.title)
                    put("targetDate", p.targetDate)
                    put("isCompleted", p.isCompleted)
                    if (p.completedAtMillis != null) {
                        put("completedAtMillis", p.completedAtMillis)
                    } else {
                        put("completedAtMillis", JSONObject.NULL)
                    }
                    put("notes", p.notes)
                    put("createdAtMillis", p.createdAtMillis)
                },
            )
        }
        root.put("plans", plansArr)

        val sessionsArr = JSONArray()
        payload.sessions.forEach { s ->
            sessionsArr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("subjectId", s.subjectId)
                    put("sessionDate", s.sessionDate)
                    put("durationMinutes", s.durationMinutes)
                    put("topic", s.topic)
                    put("notes", s.notes)
                    put("createdAtMillis", s.createdAtMillis)
                },
            )
        }
        root.put("sessions", sessionsArr)

        val reviewsArr = JSONArray()
        payload.reviews.forEach { r ->
            reviewsArr.put(
                JSONObject().apply {
                    put("reviewDate", r.reviewDate)
                    put("mood", r.mood)
                    put("keyWin", r.keyWin)
                    put("blockerTag", r.blockerTag)
                    put("notes", r.notes)
                    put("updatedAtMillis", r.updatedAtMillis)
                },
            )
        }
        root.put("reviews", reviewsArr)
        return root.toString(2)
    }

    internal fun parseAndValidatePayload(jsonText: String): BackupPayload {
        val trimmed = jsonText.trim()
        if (!trimmed.startsWith("{")) {
            error("Selected file is not a valid JSON object.")
        }
        val root = JSONObject(trimmed)
        val appTag = root.optString("app", "")
        if (appTag.isNotEmpty() && !appTag.equals("StudyLog", ignoreCase = true)) {
            error("This backup belongs to a different app ($appTag).")
        }
        val formatVersion = root.optInt("formatVersion", 1)
        if (formatVersion > FORMAT_VERSION) {
            error("Backup format v$formatVersion is newer than this app supports.")
        }
        val dbVersion = root.optInt("databaseVersion", 1)
        val exportedAt = root.optLong("exportedAtMillis", System.currentTimeMillis())
        val appVersionName = root.optString("appVersionName", "1.0")

        val subjectsArr = root.optJSONArray("subjects")
            ?: error("Backup is missing the 'subjects' array.")
        val subjects = mutableListOf<SubjectEntity>()
        val subjectIds = mutableSetOf<Long>()
        for (i in 0 until subjectsArr.length()) {
            val obj = subjectsArr.getJSONObject(i)
            val id = obj.getLong("id")
            val name = obj.optString("name", "").trim()
            if (name.isEmpty()) error("Invalid subject entry at index $i: name is empty.")
            subjectIds.add(id)
            subjects.add(
                SubjectEntity(
                    id = id,
                    name = name,
                    colorHex = obj.optLong("colorHex", 0xFF22C55EL),
                    targetHours = obj.optInt("targetHours", 50).coerceAtLeast(0),
                    isArchived = obj.optBoolean("isArchived", false),
                    createdAtMillis = obj.optLong("createdAtMillis", exportedAt),
                    updatedAtMillis = obj.optLong("updatedAtMillis", exportedAt),
                ),
            )
        }

        val plansArr = root.optJSONArray("plans") ?: JSONArray()
        val plans = mutableListOf<StudyPlanEntity>()
        for (i in 0 until plansArr.length()) {
            val obj = plansArr.getJSONObject(i)
            val subjectId = obj.getLong("subjectId")
            if (subjectId !in subjectIds) {
                error("Plan entry references missing subject ID $subjectId.")
            }
            val title = obj.optString("title", "").trim()
            if (title.isEmpty()) continue
            val targetDate = obj.optString("targetDate", "").trim()
            val safeDate = if (targetDate.isNotEmpty() && DateUtils.isValidIso(targetDate)) targetDate else ""
            val completedAt = if (obj.has("completedAtMillis") && !obj.isNull("completedAtMillis")) {
                obj.getLong("completedAtMillis")
            } else {
                null
            }
            plans.add(
                StudyPlanEntity(
                    id = obj.getLong("id"),
                    subjectId = subjectId,
                    title = title,
                    targetDate = safeDate,
                    isCompleted = obj.optBoolean("isCompleted", false),
                    completedAtMillis = completedAt,
                    notes = obj.optString("notes", ""),
                    createdAtMillis = obj.optLong("createdAtMillis", exportedAt),
                ),
            )
        }

        val sessionsArr = root.optJSONArray("sessions") ?: JSONArray()
        val sessions = mutableListOf<StudySessionEntity>()
        for (i in 0 until sessionsArr.length()) {
            val obj = sessionsArr.getJSONObject(i)
            val subjectId = obj.getLong("subjectId")
            if (subjectId !in subjectIds) {
                error("Session entry references missing subject ID $subjectId.")
            }
            val date = obj.optString("sessionDate", "")
            if (!DateUtils.isValidIso(date)) {
                error("Invalid session date '$date' at index $i.")
            }
            val minutes = obj.optInt("durationMinutes", 0)
            if (minutes <= 0) {
                error("Session duration must be positive at index $i.")
            }
            sessions.add(
                StudySessionEntity(
                    id = obj.getLong("id"),
                    subjectId = subjectId,
                    sessionDate = date,
                    durationMinutes = minutes,
                    topic = obj.optString("topic", "").trim(),
                    notes = obj.optString("notes", ""),
                    createdAtMillis = obj.optLong("createdAtMillis", exportedAt),
                ),
            )
        }

        val reviewsArr = root.optJSONArray("reviews") ?: JSONArray()
        val reviews = mutableListOf<DailyReviewEntity>()
        for (i in 0 until reviewsArr.length()) {
            val obj = reviewsArr.getJSONObject(i)
            val date = obj.optString("reviewDate", "")
            if (!DateUtils.isValidIso(date)) {
                error("Invalid review date '$date' at index $i.")
            }
            reviews.add(
                DailyReviewEntity(
                    reviewDate = date,
                    mood = obj.optInt("mood", 3).coerceIn(1, 5),
                    keyWin = obj.optString("keyWin", ""),
                    blockerTag = obj.optString("blockerTag", "None"),
                    notes = obj.optString("notes", ""),
                    updatedAtMillis = obj.optLong("updatedAtMillis", exportedAt),
                ),
            )
        }

        val dailyGoalMinutes = if (root.has("dailyGoalMinutes") && !root.isNull("dailyGoalMinutes")) {
            root.optInt("dailyGoalMinutes", 240).coerceIn(15, 960)
        } else {
            null
        }
        val examName = if (root.has("examName") && !root.isNull("examName")) {
            root.optString("examName", "").trim().takeIf { it.isNotEmpty() }
        } else {
            null
        }
        val examDateIso = if (root.has("examDateIso") && !root.isNull("examDateIso")) {
            root.optString("examDateIso", "").trim().takeIf { DateUtils.isValidIso(it) }
        } else {
            null
        }

        val customMistakeChips = root.optJSONArray("customMistakeChips")?.let { arr ->
            (0 until arr.length()).mapNotNull { i -> arr.optString(i, "").trim().takeIf { it.isNotEmpty() } }
        }
        val customFixChips = root.optJSONArray("customFixChips")?.let { arr ->
            (0 until arr.length()).mapNotNull { i -> arr.optString(i, "").trim().takeIf { it.isNotEmpty() } }
        }

        return BackupPayload(
            formatVersion = formatVersion,
            databaseVersion = dbVersion,
            exportedAtMillis = exportedAt,
            appVersionName = appVersionName,
            subjects = subjects,
            plans = plans,
            sessions = sessions,
            reviews = reviews,
            dailyGoalMinutes = dailyGoalMinutes,
            examName = examName,
            examDateIso = examDateIso,
            customMistakeChips = customMistakeChips,
            customFixChips = customFixChips,
        )
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
