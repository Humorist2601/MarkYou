package com.ay.markyou

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Plain text rules, kept free of Android so they can be unit tested. */
object NoteText {
    private val stamp = DateTimeFormatter.ofPattern("d MMM HH.mm", Locale.ENGLISH)

    /** "Quick note 22 Dec 14.05". A dot, not a colon: shared storage does not allow ':' in file names. */
    fun quickName(now: LocalDateTime): String = "Quick note " + now.format(stamp)

    /** A name that is free among [taken] (compared without case), adding " 2", " 3" and so on. */
    fun freeName(base: String, taken: Collection<String>): String {
        val used = taken.map { it.lowercase() }.toSet()
        if ("$base.md".lowercase() !in used) return "$base.md"
        var n = 2
        while ("$base $n.md".lowercase() in used) n++
        return "$base $n.md"
    }

    /** A typed folder name made safe for a file system; empty if nothing usable is left. */
    fun folderName(typed: String): String = typed.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "").trim().trimStart('.')

    /** The card preview: Markdown marks removed, task boxes shown as symbols, lines joined. */
    fun preview(markdown: String, limit: Int = 160): String {
        var body = markdown.replace("\r", "")
        if (body.startsWith("---\n")) {
            val end = body.indexOf("\n---", 3)
            if (end >= 0) body = body.substring(end + 4)
        }
        return body.lineSequence()
            .map { line ->
                line.trim()
                    .replace(Regex("^#{1,6}\\s+"), "")
                    .replace(Regex("^>\\s?"), "")
                    .replace(Regex("^[-*+]\\s+\\[ ]\\s*"), "☐ ")
                    .replace(Regex("^[-*+]\\s+\\[[xX]]\\s*"), "☑ ")
                    .replace(Regex("^[-*+]\\s+"), "• ")
                    .replace(Regex("!\\[[^\\]]*]\\([^)]*\\)"), "")
                    .replace(Regex("\\[([^\\]]*)]\\([^)]*\\)"), "$1")
                    .replace(Regex("\\*\\*|__|~~|==|`"), "")
                    .replace(Regex("(?<![\\w*])\\*(?=\\S)|(?<=\\S)\\*(?![\\w*])"), "")
            }
            .filter { it.isNotBlank() && !it.startsWith("---") }
            .joinToString(" ")
            .take(limit)
    }

    /** The list section a note falls in. */
    fun section(modified: LocalDate, today: LocalDate): String = if (modified >= today) "Today" else "Earlier"

    /** The .stignore text with [rule] added once. */
    fun withIgnoreRule(current: String, rule: String = "/.trash"): String = when {
        current.lineSequence().any { it.trim() == rule } -> current
        current.isEmpty() || current.endsWith("\n") -> "$current$rule\n"
        else -> "$current\n$rule\n"
    }
}
