package com.example.util

import com.example.data.local.entity.DailyReviewEntity

enum class FollowStatus(val code: String, val label: String) {
    FOLLOWED("FOLLOWED", "Followed"),
    PARTIAL("PARTIAL", "Partial"),
    MISSED("MISSED", "Missed"),
    ;

    companion object {
        fun fromCode(raw: String?): FollowStatus? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.code.equals(raw.trim(), ignoreCase = true) }
        }
    }
}

data class MoodOption(
    val value: Int,
    val emoji: String,
    val label: String,
)

data class MistakeFixPair(
    val mistake: String,
    val suggestedFix: String,
)

data class ParsedReview(
    val wins: List<String>,
    val mistake: String,
    val fix: String,
    val followStatus: FollowStatus?,
    val note: String,
)

/**
 * Human-readable plain-text codec storing structured Daily Review fields inside
 * Room v1's existing `keyWin`, `blockerTag`, and `notes` columns.
 *
 * Benefits:
 * - Zero database migration risk (stays on Room v1 schema).
 * - Fully readable if exported JSON backups are inspected years later.
 * - Legacy plain-text reviews decode cleanly as just `note`.
 */
object ReviewCodec {

    private const val PREFIX_FIX = "FIX:"
    private const val PREFIX_FOLLOW = "FOLLOW:"
    private const val PREFIX_NOTE = "NOTE:"
    private const val WIN_SEPARATOR = " • "

    val MOOD_OPTIONS = listOf(
        MoodOption(1, "😫", "Drained"),
        MoodOption(2, "😕", "Rough"),
        MoodOption(3, "😐", "Okay"),
        MoodOption(4, "🙂", "Solid"),
        MoodOption(5, "🔥", "Locked In"),
    )

    val QUICK_WIN_CHIPS = listOf(
        "Hit target",
        "Zero phone",
        "Solved PYQs",
        "Cleared doubt",
        "Focused start",
        "Stayed calm",
    )

    val DEFAULT_MISTAKE_FIX_PAIRS = listOf(
        MistakeFixPair("Phone/Reels", "Phone in other room"),
        MistakeFixPair("Started Late", "Start 15m early"),
        MistakeFixPair("Long Breaks", "10m break cap"),
        MistakeFixPair("Skipped Revision", "Revise first 20m"),
        MistakeFixPair("Stuck on Topic", "Clear doubt first"),
        MistakeFixPair("Low Sleep", "Sleep on time"),
        MistakeFixPair("None", "Keep same rhythm"),
    )

    val DEFAULT_MISTAKE_CHIPS: List<String> = DEFAULT_MISTAKE_FIX_PAIRS.map { it.mistake }
    val DEFAULT_FIX_CHIPS: List<String> = DEFAULT_MISTAKE_FIX_PAIRS.map { it.suggestedFix }

    fun suggestedFixFor(mistake: String): String? =
        DEFAULT_MISTAKE_FIX_PAIRS.firstOrNull { it.mistake.equals(mistake.trim(), ignoreCase = true) }
            ?.suggestedFix

    fun moodFor(value: Int): MoodOption =
        MOOD_OPTIONS.firstOrNull { it.value == value } ?: MOOD_OPTIONS[2]

    fun encodeWins(wins: List<String>): String =
        wins.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(WIN_SEPARATOR)

    fun decodeWins(raw: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        return trimmed.split(WIN_SEPARATOR)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    fun encodeNotes(
        fix: String,
        followStatus: FollowStatus?,
        note: String,
    ): String {
        val cleanFix = fix.trim()
        val cleanNote = note.trim()
        if (cleanFix.isEmpty() && followStatus == null) {
            return cleanNote
        }
        val lines = mutableListOf<String>()
        if (cleanFix.isNotEmpty()) lines.add("$PREFIX_FIX $cleanFix")
        if (followStatus != null) lines.add("$PREFIX_FOLLOW ${followStatus.code}")
        if (cleanNote.isNotEmpty()) lines.add("$PREFIX_NOTE $cleanNote")
        return lines.joinToString("\n")
    }

    fun parse(review: DailyReviewEntity): ParsedReview {
        val rawNotes = review.notes.trim()
        var fix = ""
        var follow: FollowStatus? = null
        val noteLines = mutableListOf<String>()
        var hasStructuredHeader = false

        if (rawNotes.isNotEmpty()) {
            val lines = rawNotes.lines()
            var readingNote = false
            for (line in lines) {
                when {
                    !readingNote && line.startsWith(PREFIX_FIX) -> {
                        hasStructuredHeader = true
                        fix = line.removePrefix(PREFIX_FIX).trim()
                    }
                    !readingNote && line.startsWith(PREFIX_FOLLOW) -> {
                        hasStructuredHeader = true
                        follow = FollowStatus.fromCode(line.removePrefix(PREFIX_FOLLOW))
                    }
                    !readingNote && line.startsWith(PREFIX_NOTE) -> {
                        hasStructuredHeader = true
                        readingNote = true
                        val first = line.removePrefix(PREFIX_NOTE).trim()
                        if (first.isNotEmpty()) noteLines.add(first)
                    }
                    else -> {
                        if (readingNote || !hasStructuredHeader) {
                            noteLines.add(line)
                        }
                    }
                }
            }
        }

        val mistake = review.blockerTag.trim().ifEmpty { "None" }
        return ParsedReview(
            wins = decodeWins(review.keyWin),
            mistake = mistake,
            fix = fix,
            followStatus = follow,
            note = noteLines.joinToString("\n").trim(),
        )
    }

    fun displayMistakeLabel(mistake: String): String =
        if (mistake.equals("None", ignoreCase = true) || mistake.isBlank()) "No Mistake" else mistake
}
