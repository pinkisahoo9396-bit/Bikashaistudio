package com.example.captions77

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Deterministic subtitle parser, multi-format exporter (SRT, WebVTT, TTML, ASS),
 * quality control validator, real MediaExtractor/MediaMuxer audio extractor,
 * and on-disk checkpoint persistence manager.
 */
object SubtitleFormatAndQcEngine {

    private val SRT_TIMING_REGEX =
        Regex("""(\d{2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2})[,.](\d{3})""")
    private val TERMINAL_PUNCTUATION = setOf('.', '!', '?', '।', '。', '！', '？', '؟', '…', '"', '\'')

    const val MAX_RECOMMENDED_CPS = 21.0
    const val WARNING_CPS = 17.0
    const val MAX_LINE_LENGTH = 42
    const val MAX_LINES_PER_CUE = 2
    const val MIN_CUE_DURATION_MS = 500L
    const val MAX_CUE_DURATION_MS = 7000L

    fun formatTimestampSrt(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val hours = clamped / 3_600_000L
        val minutes = (clamped % 3_600_000L) / 60_000L
        val seconds = (clamped % 60_000L) / 1_000L
        val millis = clamped % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, seconds, millis)
    }

    fun formatTimestampVtt(ms: Long): String =
        formatTimestampSrt(ms).replace(',', '.')

    private fun formatTimestampAss(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val hours = clamped / 3_600_000L
        val minutes = (clamped % 3_600_000L) / 60_000L
        val seconds = (clamped % 60_000L) / 1_000L
        val centis = (clamped % 1_000L) / 10L
        return String.format(Locale.US, "%d:%02d:%02d.%02d", hours, minutes, seconds, centis)
    }

    fun parseTimestampToMs(h: String, m: String, s: String, ms: String): Long =
        h.toLong() * 3_600_000L + m.toLong() * 60_000L + s.toLong() * 1_000L + ms.toLong()

    fun parseSrt(rawSrt: String, languageCode: String = "und"): List<SubtitleCue> {
        val normalized = rawSrt.removePrefix("\uFEFF").replace("\r\n", "\n").replace("\r", "\n").trim()
        if (normalized.isEmpty()) return emptyList()

        val blocks = normalized.split(Regex("""\n{2,}"""))
        val cues = mutableListOf<SubtitleCue>()
        var autoIdx = 1
        for (block in blocks) {
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue
            val timingLineIdx = lines.indexOfFirst { SRT_TIMING_REGEX.containsMatchIn(it) }
            if (timingLineIdx == -1) continue
            val match = SRT_TIMING_REGEX.find(lines[timingLineIdx]) ?: continue
            val startMs = parseTimestampToMs(
                match.groupValues[1], match.groupValues[2], match.groupValues[3], match.groupValues[4]
            )
            val endMs = parseTimestampToMs(
                match.groupValues[5], match.groupValues[6], match.groupValues[7], match.groupValues[8]
            )
            val indexNum = if (timingLineIdx > 0) {
                lines[timingLineIdx - 1].trim().toIntOrNull() ?: autoIdx
            } else autoIdx

            val textLines = lines.drop(timingLineIdx + 1)
            val rawText = textLines.joinToString("\n").trim()
            val (speaker, cleanedText) = extractSpeakerTag(rawText)
            if (cleanedText.isNotEmpty()) {
                cues.add(
                    SubtitleCue(
                        index = indexNum,
                        startMs = startMs,
                        endMs = endMs,
                        text = cleanedText,
                        speaker = speaker,
                        languageCode = languageCode
                    )
                )
                autoIdx++
            }
        }
        return cues
    }

    private fun extractSpeakerTag(text: String): Pair<String, String> {
        val vttVoice = Regex("""^<v\s+([^>]+)>(.*?)(?:</v>)?$""", RegexOption.DOT_MATCHES_ALL).find(text)
        if (vttVoice != null) {
            return vttVoice.groupValues[1].trim() to vttVoice.groupValues[2].trim()
        }
        val bracketSpeaker = Regex("""^\[([^\]]{1,30})]\s*:\s*(.+)$""", RegexOption.DOT_MATCHES_ALL).find(text)
        if (bracketSpeaker != null) {
            return bracketSpeaker.groupValues[1].trim() to bracketSpeaker.groupValues[2].trim()
        }
        return "" to text
    }

    fun formatSrt(cues: List<SubtitleCue>): String = buildString {
        cues.sortedWith(compareBy({ it.startMs }, { it.index })).forEachIndexed { idx, cue ->
            appendLine(idx + 1)
            append(formatTimestampSrt(cue.startMs))
            append(" --> ")
            appendLine(formatTimestampSrt(cue.endMs))
            if (cue.speaker.isNotBlank()) {
                append("[${cue.speaker}]: ")
            }
            appendLine(cue.text.trim())
            appendLine()
        }
    }

    fun formatWebVtt(cues: List<SubtitleCue>, languageCode: String = "und"): String = buildString {
        appendLine("WEBVTT")
        appendLine("NOTE Language: $languageCode | Exported by Bikash AI Studio")
        appendLine()
        cues.sortedWith(compareBy({ it.startMs }, { it.index })).forEachIndexed { idx, cue ->
            appendLine(idx + 1)
            append(formatTimestampVtt(cue.startMs))
            append(" --> ")
            appendLine(formatTimestampVtt(cue.endMs))
            if (cue.speaker.isNotBlank()) {
                appendLine("<v ${cue.speaker}>${cue.text.trim()}</v>")
            } else {
                appendLine(cue.text.trim())
            }
            appendLine()
        }
    }

    fun formatTtml(cues: List<SubtitleCue>, languageCode: String = "und"): String = buildString {
        appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        appendLine("""<tt xmlns="http://www.w3.org/ns/ttml" xml:lang="${escapeXml(languageCode)}">""")
        appendLine("  <body>")
        appendLine("    <div>")
        cues.sortedWith(compareBy({ it.startMs }, { it.index })).forEachIndexed { idx, cue ->
            val begin = formatTimestampVtt(cue.startMs)
            val end = formatTimestampVtt(cue.endMs)
            val textBody = if (cue.speaker.isNotBlank()) {
                "[${cue.speaker}]: ${cue.text.trim()}"
            } else {
                cue.text.trim()
            }
            appendLine(
                """      <p xml:id="cue${idx + 1}" begin="$begin" end="$end">${escapeXml(textBody).replace("\n", "<br/>")}</p>"""
            )
        }
        appendLine("    </div>")
        appendLine("  </body>")
        appendLine("</tt>")
    }

    fun formatAss(cues: List<SubtitleCue>, title: String = "Bikash AI Studio Subtitles"): String = buildString {
        appendLine("[Script Info]")
        appendLine("Title: $title")
        appendLine("ScriptType: v4.00+")
        appendLine("PlayResX: 1920")
        appendLine("PlayResY: 1080")
        appendLine("ScaledBorderAndShadow: yes")
        appendLine()
        appendLine("[V4+ Styles]")
        appendLine("Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding")
        appendLine("Style: Default,Noto Sans,52,&H00FFFFFF,&H0000FFFF,&H00000000,&H80000000,-1,0,0,0,100,100,0,0,1,2,1,2,40,40,48,1")
        appendLine()
        appendLine("[Events]")
        appendLine("Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text")
        cues.sortedWith(compareBy({ it.startMs }, { it.index })).forEach { cue ->
            val start = formatTimestampAss(cue.startMs)
            val end = formatTimestampAss(cue.endMs)
            val safeSpeaker = cue.speaker.replace(",", " ")
            val safeText = cue.text.trim().replace("\n", "\\N")
            appendLine("Dialogue: 0,$start,$end,Default,$safeSpeaker,0,0,0,,$safeText")
        }
    }

    fun formatByType(track: SubtitleTrack, format: SubtitleExportFormat): String = when (format) {
        SubtitleExportFormat.SRT -> formatSrt(track.cues)
        SubtitleExportFormat.VTT -> formatWebVtt(track.cues, track.languageCode)
        SubtitleExportFormat.TTML -> formatTtml(track.cues, track.languageCode)
        SubtitleExportFormat.ASS -> formatAss(track.cues, track.title)
    }

    fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    /**
     * Runs deterministic quality control checks on a subtitle track:
     * timing validity/overlaps, reading speed (CPS), line lengths, punctuation,
     * UTF-8 integrity, missing dialogue, speaker attribution, and cue parity vs source.
     */
    fun runQualityControl(
        track: SubtitleTrack,
        sourceTrack: SubtitleTrack? = null
    ): SubtitleQcReport {
        val issues = mutableListOf<SubtitleQcIssue>()
        var encodingValid = true
        var timingValid = true
        var maxCps = 0.0
        var sumCps = 0.0
        var prevEndMs = -1L

        val sorted = track.cues.sortedWith(compareBy({ it.startMs }, { it.index }))
        sorted.forEachIndexed { i, cue ->
            val text = cue.text.trim()
            if (text.isEmpty()) {
                issues.add(SubtitleQcIssue(cue.index, "EMPTY_DIALOGUE", QcSeverity.ERROR, "Cue #${cue.index} has empty dialogue text."))
            }
            if (text.contains('\uFFFD')) {
                encodingValid = false
                issues.add(SubtitleQcIssue(cue.index, "INVALID_UTF8_CHAR", QcSeverity.ERROR, "Cue #${cue.index} contains invalid replacement character (U+FFFD)."))
            }
            if (cue.startMs < 0L || cue.endMs <= cue.startMs) {
                timingValid = false
                issues.add(SubtitleQcIssue(cue.index, "INVALID_TIMING", QcSeverity.ERROR, "Cue #${cue.index} has invalid timestamp range (${cue.startMs}..${cue.endMs}ms)."))
            } else {
                if (cue.durationMs < MIN_CUE_DURATION_MS) {
                    issues.add(SubtitleQcIssue(cue.index, "TOO_SHORT", QcSeverity.WARNING, "Cue #${cue.index} duration ${cue.durationMs}ms is below ${MIN_CUE_DURATION_MS}ms."))
                }
                if (cue.durationMs > MAX_CUE_DURATION_MS) {
                    issues.add(SubtitleQcIssue(cue.index, "TOO_LONG", QcSeverity.WARNING, "Cue #${cue.index} duration ${cue.durationMs}ms exceeds ${MAX_CUE_DURATION_MS}ms."))
                }
            }
            if (i > 0 && cue.startMs < prevEndMs) {
                timingValid = false
                issues.add(SubtitleQcIssue(cue.index, "TIMING_OVERLAP", QcSeverity.ERROR, "Cue #${cue.index} overlaps previous cue (${cue.startMs}ms < ${prevEndMs}ms)."))
            }
            prevEndMs = maxOf(prevEndMs, cue.endMs)

            val cps = cue.charsPerSecond
            maxCps = maxOf(maxCps, cps)
            sumCps += cps
            if (cps > MAX_RECOMMENDED_CPS) {
                issues.add(
                    SubtitleQcIssue(
                        cue.index,
                        "READING_SPEED_HIGH",
                        QcSeverity.ERROR,
                        String.format(Locale.US, "Cue #%d speed %.1f CPS exceeds %.1f CPS max.", cue.index, cps, MAX_RECOMMENDED_CPS)
                    )
                )
            } else if (cps > WARNING_CPS) {
                issues.add(
                    SubtitleQcIssue(
                        cue.index,
                        "READING_SPEED_FAST",
                        QcSeverity.WARNING,
                        String.format(Locale.US, "Cue #%d speed %.1f CPS is above comfortable %.1f CPS.", cue.index, cps, WARNING_CPS)
                    )
                )
            }

            val lines = text.lines()
            if (lines.size > MAX_LINES_PER_CUE) {
                issues.add(SubtitleQcIssue(cue.index, "TOO_MANY_LINES", QcSeverity.WARNING, "Cue #${cue.index} has ${lines.size} lines (recommended <= $MAX_LINES_PER_CUE)."))
            }
            val longestLine = lines.maxOfOrNull { it.length } ?: 0
            if (longestLine > MAX_LINE_LENGTH) {
                issues.add(SubtitleQcIssue(cue.index, "LINE_TOO_WIDE", QcSeverity.WARNING, "Cue #${cue.index} line length $longestLine exceeds $MAX_LINE_LENGTH chars."))
            }
            val lastChar = text.lastOrNull()
            if (lastChar != null && lastChar !in TERMINAL_PUNCTUATION && text.length > 18) {
                issues.add(SubtitleQcIssue(cue.index, "MISSING_PUNCTUATION", QcSeverity.INFO, "Cue #${cue.index} does not end with sentence punctuation."))
            }
            if (sourceTrack != null && i < sourceTrack.cues.size) {
                val srcSpeaker = sourceTrack.cues[i].speaker.trim()
                if (srcSpeaker.isNotEmpty() && !srcSpeaker.equals(cue.speaker.trim(), ignoreCase = true)) {
                    issues.add(
                        SubtitleQcIssue(
                            cue.index,
                            "SPEAKER_MISMATCH",
                            QcSeverity.WARNING,
                            "Cue #${cue.index} speaker '${cue.speaker}' differs from source '$srcSpeaker'."
                        )
                    )
                }
            }
        }

        val parityMatches = if (sourceTrack != null) {
            if (sourceTrack.cues.size != track.cues.size) {
                issues.add(
                    SubtitleQcIssue(
                        cueIndex = 0,
                        code = "CUE_COUNT_MISMATCH",
                        severity = QcSeverity.ERROR,
                        message = "Translated track has ${track.cues.size} cues vs source ${sourceTrack.cues.size} cues."
                    )
                )
                false
            } else true
        } else true

        val avgCps = if (sorted.isEmpty()) 0.0 else sumCps / sorted.size
        val totalDuration = sorted.maxOfOrNull { it.endMs } ?: 0L
        return SubtitleQcReport(
            languageCode = track.languageCode,
            totalCues = sorted.size,
            errorCount = issues.count { it.severity == QcSeverity.ERROR },
            warningCount = issues.count { it.severity == QcSeverity.WARNING },
            maxCharsPerSecond = maxCps,
            averageCharsPerSecond = avgCps,
            totalDurationMs = totalDuration,
            encodingValid = encodingValid,
            timingValid = timingValid,
            parityMatchesSource = parityMatches,
            issues = issues
        )
    }

    /**
     * Extracts the raw audio track from an MP4 video into an M4A container using Android
     * MediaExtractor + MediaMuxer. Honestly reports when a video has no audio stream.
     */
    fun extractAudioTrackFromVideo(videoFile: File, outputAudioFile: File): AudioExtractionResult {
        if (!videoFile.exists() || videoFile.length() == 0L) {
            return AudioExtractionResult(
                success = false,
                message = "Video file does not exist or is empty: ${videoFile.name}"
            )
        }
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        return try {
            extractor.setDataSource(videoFile.absolutePath)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }
            if (audioTrackIndex == -1 || audioFormat == null) {
                return AudioExtractionResult(
                    success = false,
                    hasAudioTrack = false,
                    message = "No audio track detected in ${videoFile.name}. Video is silent."
                )
            }
            outputAudioFile.parentFile?.mkdirs()
            extractor.selectTrack(audioTrackIndex)
            muxer = MediaMuxer(outputAudioFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxerTrack = muxer.addTrack(audioFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(256 * 1024)
            val info = MediaCodec.BufferInfo()
            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                info.offset = 0
                info.size = sampleSize
                info.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else 0
                muxer.writeSampleData(muxerTrack, buffer, info)
                extractor.advance()
            }
            muxer.stop()
            val durationMs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                audioFormat.getLong(MediaFormat.KEY_DURATION) / 1000L
            } else 0L
            val mime = audioFormat.getString(MediaFormat.KEY_MIME)
            AudioExtractionResult(
                success = outputAudioFile.exists() && outputAudioFile.length() > 0L,
                outputFilePath = outputAudioFile.absolutePath,
                mimeType = mime,
                durationMs = durationMs,
                sizeBytes = outputAudioFile.length(),
                hasAudioTrack = true,
                message = "Extracted audio track ($mime, ${outputAudioFile.length()} bytes) to ${outputAudioFile.name}."
            )
        } catch (e: Exception) {
            AudioExtractionResult(
                success = false,
                message = "Audio extraction failed: ${e.javaClass.simpleName}: ${e.localizedMessage ?: "unknown error"}"
            )
        } finally {
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    fun exportSubtitleFile(
        outputDir: File,
        baseName: String,
        track: SubtitleTrack,
        format: SubtitleExportFormat
    ): File {
        outputDir.mkdirs()
        val safeBase = baseName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(outputDir, "${safeBase}_${track.languageCode}.${format.extension}")
        file.writeText(formatByType(track, format), StandardCharsets.UTF_8)
        return file
    }

    fun saveCheckpoint(checkpointDir: File, checkpoint: CaptionCheckpoint): File {
        checkpointDir.mkdirs()
        val file = File(checkpointDir, "${checkpoint.jobId.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.json")
        val json = JSONObject().apply {
            put("jobId", checkpoint.jobId)
            put("projectId", checkpoint.projectId)
            put("status", checkpoint.status.name)
            put("sourceLanguage", checkpoint.sourceLanguage)
            put("completedLanguages", JSONArray(checkpoint.completedLanguages))
            put("exportedFiles", JSONArray(checkpoint.exportedFiles))
            put("lastError", checkpoint.lastError ?: JSONObject.NULL)
            put("costInr", checkpoint.costInr)
            put("updatedAtMs", checkpoint.updatedAtMs)
        }
        file.writeText(json.toString(2), StandardCharsets.UTF_8)
        return file
    }

    fun loadCheckpoints(checkpointDir: File): List<CaptionCheckpoint> {
        if (!checkpointDir.isDirectory) return emptyList()
        return checkpointDir.listFiles { f -> f.extension.equals("json", ignoreCase = true) }
            .orEmpty()
            .mapNotNull { file ->
                runCatching {
                    val json = JSONObject(file.readText(StandardCharsets.UTF_8))
                    val langsArr = json.optJSONArray("completedLanguages") ?: JSONArray()
                    val filesArr = json.optJSONArray("exportedFiles") ?: JSONArray()
                    CaptionCheckpoint(
                        jobId = json.getString("jobId"),
                        projectId = json.optString("projectId", "default"),
                        status = runCatching {
                            CaptionJobStatus.valueOf(json.optString("status", "QUEUED"))
                        }.getOrDefault(CaptionJobStatus.QUEUED),
                        sourceLanguage = json.optString("sourceLanguage", "und"),
                        completedLanguages = (0 until langsArr.length()).map { langsArr.getString(it) },
                        exportedFiles = (0 until filesArr.length()).map { filesArr.getString(it) },
                        lastError = if (json.isNull("lastError")) null else json.optString("lastError"),
                        costInr = json.optDouble("costInr", 0.0),
                        updatedAtMs = json.optLong("updatedAtMs", file.lastModified())
                    )
                }.getOrNull()
            }
            .sortedByDescending { it.updatedAtMs }
    }
}
