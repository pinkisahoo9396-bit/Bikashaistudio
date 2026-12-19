#!/usr/bin/env kotlin

import java.io.File

/**
 * Phase 21 Cleanup Roadmap — TODO & FIXME Source Scanner
 *
 * Recursively scans `app/src/main/java` (or a custom directory passed as args[0])
 * for `// TODO` and `// FIXME` comments and prints a structured Markdown summary
 * table prioritized for Phase 21 stabilization.
 *
 * Usage:
 *   kotlin scripts/phase21_todo_audit.kts
 *   kotlin scripts/phase21_todo_audit.kts app/src/main/java
 */

data class AuditFinding(
    val relativePath: String,
    val lineNumber: Int,
    val marker: String,
    val priority: String,
    val comment: String
)

val targetPath = args.firstOrNull()?.takeIf { it.isNotBlank() } ?: "app/src/main/java"
val rootDir = File(targetPath)

require(rootDir.exists() && rootDir.isDirectory) {
    "Target directory not found: ${rootDir.absolutePath}"
}

val markerPattern = Regex("""//\s*(TODO|FIXME)\b\s*:?\s*(.*)""", RegexOption.IGNORE_CASE)
val findings = mutableListOf<AuditFinding>()
var scannedFiles = 0

rootDir.walkTopDown()
    .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
    .sortedBy { it.path }
    .forEach { file ->
        scannedFiles++
        val relPath = file.path.replace(File.separatorChar, '/')
        file.useLines { lines ->
            lines.forEachIndexed { idx, line ->
                val match = markerPattern.find(line)
                if (match != null) {
                    val marker = match.groupValues[1].uppercase()
                    val text = match.groupValues[2].trim().ifEmpty { "(no description)" }
                    val priority = when {
                        marker == "FIXME" -> "P0 - High"
                        text.contains("security", ignoreCase = true) ||
                            text.contains("crash", ignoreCase = true) ||
                            text.contains("leak", ignoreCase = true) -> "P0 - High"
                        text.contains("api", ignoreCase = true) ||
                            text.contains("placeholder", ignoreCase = true) ||
                            text.contains("stub", ignoreCase = true) -> "P1 - Medium"
                        else -> "P2 - Normal"
                    }
                    findings += AuditFinding(
                        relativePath = relPath,
                        lineNumber = idx + 1,
                        marker = marker,
                        priority = priority,
                        comment = text.replace("|", "\\|")
                    )
                }
            }
        }
    }

val sortedFindings = findings.sortedWith(
    compareBy<AuditFinding> { it.priority }
        .thenBy { it.relativePath }
        .thenBy { it.lineNumber }
)

println("# Phase 21 Cleanup Roadmap — TODO & FIXME Audit")
println()
println("- **Scanned Directory:** `$targetPath`")
println("- **Source Files Scanned:** $scannedFiles")
println("- **Files With Matches:** ${sortedFindings.map { it.relativePath }.distinct().size}")
println("- **Total `// FIXME` Hits:** ${sortedFindings.count { it.marker == "FIXME" }}")
println("- **Total `// TODO` Hits:** ${sortedFindings.count { it.marker == "TODO" }}")
println()

if (sortedFindings.isEmpty()) {
    println("| Priority | Marker | File Path | Line | Comment |")
    println("| :---: | :---: | :--- | :-: | :--- |")
    println("| Clean | — | *(No `// TODO` or `// FIXME` comments found in `$targetPath`)* | — | — |")
} else {
    println("| Priority | Marker | File Path | Line | Comment |")
    println("| :---: | :---: | :--- | :-: | :--- |")
    sortedFindings.forEach { item ->
        println("| ${item.priority} | `${item.marker}` | `${item.relativePath}` | ${item.lineNumber} | ${item.comment} |")
    }
}
