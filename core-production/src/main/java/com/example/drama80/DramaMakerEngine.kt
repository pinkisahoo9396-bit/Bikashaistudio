package com.example.drama80

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Deterministic Drama Production Engine powering episode blueprints,
 * tension-arc auditing, screenplay export, SRT timing, and director shot lists.
 *
 * Works 100% offline with ₹0.00 cost and preserves strict honesty about whether
 * content came from Firebase AI Logic (Gemini) or the local structured blueprint.
 */
object DramaMakerEngine {

    fun defaultCastFor(genre: DramaGenre, language: DramaLanguage): List<DramaCharacter> = when {
        language == DramaLanguage.ODIA || genre == DramaGenre.ODIA_HERITAGE -> listOf(
            DramaCharacter(
                name = "Ananya",
                role = CharacterRole.PROTAGONIST,
                motivation = "Save her ancestral handloom house before the monsoon auction.",
                secret = "She holds the missing deed signed twenty years ago.",
                signatureLine = "Some threads bend in the storm, they never break.",
                voicePitch = 1.08f,
                voiceRate = 0.96f
            ),
            DramaCharacter(
                name = "Debashish",
                role = CharacterRole.ANTAGONIST,
                motivation = "Consolidate the coastal estates under one commercial trust.",
                secret = "He secretly funds the anonymous bidder.",
                signatureLine = "Tradition survives only when someone can afford the roof.",
                voicePitch = 0.88f,
                voiceRate = 0.92f
            ),
            DramaCharacter(
                name = "Bapa",
                role = CharacterRole.MENTOR,
                motivation = "Reconcile the family before truth tears the village apart.",
                secret = "He knows why Debashish's father left Puri in silence.",
                signatureLine = "Listen to the silence between two harsh words.",
                voicePitch = 0.82f,
                voiceRate = 0.86f
            )
        )
        genre == DramaGenre.CRIME_NOIR || genre == DramaGenre.ROMANTIC_THRILLER -> listOf(
            DramaCharacter(
                name = "Meera",
                role = CharacterRole.PROTAGONIST,
                motivation = "Uncover who altered the midnight harbor manifest.",
                secret = "Her own badge signed the release order.",
                signatureLine = "Every clean alibi leaves one smudge in the rain.",
                voicePitch = 1.04f,
                voiceRate = 0.98f
            ),
            DramaCharacter(
                name = "Raghav",
                role = CharacterRole.ANTAGONIST,
                motivation = "Keep the city council inquiry permanently buried.",
                secret = "He once risked everything to protect Meera.",
                signatureLine = "Truth is expensive. Quiet is free.",
                voicePitch = 0.86f,
                voiceRate = 0.90f
            ),
            DramaCharacter(
                name = "Kabir",
                role = CharacterRole.CATALYST,
                motivation = "Clear his brother's name before dawn.",
                secret = "He recorded the phone call nobody remembers.",
                signatureLine = "Ten minutes can rewrite ten years.",
                voicePitch = 0.98f,
                voiceRate = 1.02f
            )
        )
        else -> listOf(
            DramaCharacter(
                name = "Aarav",
                role = CharacterRole.PROTAGONIST,
                motivation = "Protect the family promise while building his own path.",
                secret = "He rejected a foreign offer to stay home silently.",
                signatureLine = "We carry yesterday only so tomorrow walks taller.",
                voicePitch = 0.92f,
                voiceRate = 0.96f
            ),
            DramaCharacter(
                name = "Kavya",
                role = CharacterRole.CATALYST,
                motivation = "Force the hidden ledger out into the open.",
                secret = "She already knows the letter was written twice.",
                signatureLine = "Politeness hides more wounds than anger ever does.",
                voicePitch = 1.10f,
                voiceRate = 0.99f
            ),
            DramaCharacter(
                name = "Vikram",
                role = CharacterRole.ANTAGONIST,
                motivation = "Hold legacy control regardless of who pays the price.",
                secret = "He fears losing the respect of the one person he opposes.",
                signatureLine = "A house stands on iron rules, not soft wishes.",
                voicePitch = 0.82f,
                voiceRate = 0.88f
            )
        )
    }

    fun defaultSeriesProject(
        title: String = "Dawn Over Konark",
        logline: String = "When a locked family ledger resurfaces before a festival night, three loyalties collide under one roof.",
        genre: DramaGenre = DramaGenre.FAMILY_SAGA,
        tone: DramaTone = DramaTone.HEARTFELT,
        language: DramaLanguage = DramaLanguage.HINDI,
        format: DramaFormat = DramaFormat.MINI_EPISODE
    ): DramaSeriesProject {
        val cast = defaultCastFor(genre, language)
        val ep1 = buildStructuredEpisodeScaffold(
            seriesTitle = title,
            logline = logline,
            genre = genre,
            tone = tone,
            language = language,
            format = format,
            cliffhangerStyle = CliffhangerStyle.SHOCK_REVEAL,
            episodeNumber = 1,
            characters = cast
        )
        return DramaSeriesProject(
            title = title,
            logline = logline,
            genre = genre,
            tone = tone,
            language = language,
            format = format,
            characters = cast,
            episodes = listOf(ep1)
        )
    }

    fun buildStructuredEpisodeScaffold(
        seriesTitle: String,
        logline: String,
        genre: DramaGenre,
        tone: DramaTone,
        language: DramaLanguage,
        format: DramaFormat,
        cliffhangerStyle: CliffhangerStyle,
        episodeNumber: Int,
        characters: List<DramaCharacter>
    ): DramaEpisode {
        val cast = if (characters.size >= 2) characters else defaultCastFor(genre, language)
        val lead = cast[0]
        val rival = cast.firstOrNull { it.role == CharacterRole.ANTAGONIST } ?: cast.last()
        val third = cast.firstOrNull { it.id != lead.id && it.id != rival.id } ?: lead

        val sceneCount = format.targetScenes.coerceIn(3, 6)
        val templates = listOf(
            Triple("COLD OPEN", "INT. COURTYARD — NIGHT", 0.42f),
            Triple("ACT I • INCITING", "INT. LIVING HALL — MORNING", 0.56f),
            Triple("ACT II • CONFRONTATION", "EXT. VERANDA — DUSK", 0.72f),
            Triple("ACT II • TURNING POINT", "INT. STUDY ROOM — NIGHT", 0.84f),
            Triple("ACT III • CRISIS", "EXT. ROOFTOP — STORM", 0.92f),
            Triple("CLIFFHANGER TAG", "INT. THRESHOLD — MIDNIGHT", 0.98f)
        )
        val activeTemplates = if (sceneCount == 3) {
            listOf(templates[0], templates[2], templates[5])
        } else {
            templates.take(sceneCount - 1) + templates.last()
        }

        val pace = tone.pacingMultiplier
        val scenes = activeTemplates.mapIndexed { idx, (act, slug, baseTension) ->
            val isLast = idx == activeTemplates.lastIndex
            val framing = when (idx) {
                0 -> "WS → Slow Push-In MS"
                activeTemplates.lastIndex -> "ECU Reaction → Hard Cut"
                else -> if (idx % 2 == 1) "OTS Two-Shot" else "Low-Angle CU"
            }
            val lighting = when {
                isLast -> "High-contrast chiaroscuro, rim silhouette"
                idx == 0 -> "Warm practical lamps against cool night shadow"
                else -> "Natural key light with deepening amber falloff"
            }
            val lines = if (isLast) {
                listOf(
                    DramaDialogueLine(
                        speaker = rival.name,
                        emotion = "Cold & Measured",
                        text = cliffhangerLineFor(language, cliffhangerStyle, true),
                        cameraCue = "OTS",
                        durationSec = (5 * pace).roundToInt().coerceAtLeast(3)
                    ),
                    DramaDialogueLine(
                        speaker = lead.name,
                        emotion = "Stunned Whisper",
                        text = cliffhangerLineFor(language, cliffhangerStyle, false),
                        cameraCue = "ECU",
                        durationSec = (4 * pace).roundToInt().coerceAtLeast(2)
                    )
                )
            } else {
                listOf(
                    DramaDialogueLine(
                        speaker = lead.name,
                        emotion = if (idx == 0) "Guarded" else "Determined",
                        text = openingBeatLine(language, idx, seriesTitle, lead.name, rival.name),
                        cameraCue = "MS",
                        durationSec = (5 * pace).roundToInt().coerceAtLeast(3)
                    ),
                    DramaDialogueLine(
                        speaker = if (idx % 2 == 0) third.name else rival.name,
                        emotion = if (idx % 2 == 0) "Concerned" else "Sharp",
                        text = counterBeatLine(language, idx, genre, third.name, rival.name),
                        cameraCue = "CU",
                        durationSec = (5 * pace).roundToInt().coerceAtLeast(3)
                    )
                )
            }

            DramaSceneBeat(
                sceneNumber = idx + 1,
                actLabel = act,
                slugline = slug,
                summary = if (isLast) {
                    "${cliffhangerStyle.displayName}: ${cliffhangerStyle.hookTemplate}"
                } else {
                    "Beat ${idx + 1} escalates ${genre.signatureMotif.lowercase(Locale.ROOT)} inside \"$seriesTitle\"."
                },
                conflictNote = if (isLast) {
                    "Unresolved hook forces viewer into Episode ${episodeNumber + 1}."
                } else {
                    "${lead.name} resists ${rival.name}'s pressure while protecting a hidden stake."
                },
                cameraFraming = framing,
                lightingMood = lighting,
                emotionIntensity = baseTension.coerceIn(0.15f, 1.0f),
                isCliffhangerBeat = isLast,
                dialogueLines = lines
            )
        }

        return DramaEpisode(
            episodeNumber = episodeNumber,
            title = if (episodeNumber == 1) "The Unopened Promise" else "Echoes of Act $episodeNumber",
            synopsis = "$logline (${tone.displayName} • ${format.displayName} • Local structured blueprint ready for Gemini AI refinement.)",
            cliffhangerStyle = cliffhangerStyle,
            cliffhangerHook = cliffhangerStyle.hookTemplate,
            scenes = scenes,
            generatedBySource = "LOCAL_BLUEPRINT"
        )
    }

    private fun openingBeatLine(
        language: DramaLanguage,
        sceneIndex: Int,
        seriesTitle: String,
        lead: String,
        rival: String
    ): String = when (language) {
        DramaLanguage.HINDI -> when (sceneIndex) {
            0 -> "आज की रात $seriesTitle की खामोशी टूटने वाली है।"
            1 -> "$rival, अगर सच सामने आया तो सबसे पहले तुम्हारा भरोसा टूटेगा।"
            else -> "मैंने सब कुछ खो दिया, लेकिन अपनी इज़्ज़त नहीं बेच सकती।"
        }
        DramaLanguage.ODIA -> when (sceneIndex) {
            0 -> "ଆଜି ରାତି $seriesTitle ର ସବୁ ଲୁଚା ସତ ବାହାରକୁ ଆସିବ।"
            1 -> "$rival, ସମୟ ସବୁ ଉତ୍ତର ଦେବ—ତୁମେ ଅଟକାଇ ପାରିବ ନାହିଁ।"
            else -> "ଏହି ଘରର ମର୍ଯ୍ୟାଦା ପାଇଁ ମୁଁ ଶେଷ ପର୍ଯ୍ୟନ୍ତ ଲଢ଼ିବି।"
        }
        DramaLanguage.HINGLISH -> when (sceneIndex) {
            0 -> "Aaj raat $seriesTitle ka sabse bada raaz khulne wala hai."
            1 -> "$rival, sach jitna chhupaoge, utna zor se wapas aayega."
            else -> "Main khamosh thi, kamzor nahi."
        }
        else -> when (sceneIndex) {
            0 -> "By midnight, everything quiet about $seriesTitle ends."
            1 -> "Look me in the eye, $rival, and tell me the record wasn't changed."
            else -> "If I stay silent tonight, $lead loses more than a name."
        }
    }

    private fun counterBeatLine(
        language: DramaLanguage,
        sceneIndex: Int,
        genre: DramaGenre,
        third: String,
        rival: String
    ): String = when (language) {
        DramaLanguage.HINDI -> if (sceneIndex % 2 == 0) {
            "धीरे बोलो—दीवारें भी आज गवाह बन चुकी हैं।"
        } else {
            "तुम जिसे सच समझ रही हो, उसकी कीमत पूरे परिवार को चुकानी होगी।"
        }
        DramaLanguage.ODIA -> if (sceneIndex % 2 == 0) {
            "ଆସ୍ତେ କହ—ଏହି ଘରର ପ୍ରତିଟି କାନ୍ଥ ଆଜି ଶୁଣୁଛି।"
        } else {
            "ସତ ଖୋଲିଲେ କେବଳ $rival ନୁହେଁ, ସମସ୍ତଙ୍କ ସ୍ୱପ୍ନ ଭାଙ୍ଗିଯିବ।"
        }
        DramaLanguage.HINGLISH -> if (sceneIndex % 2 == 0) {
            "Dheere bolo $third—aaj har deewar sun rahi hai."
        } else {
            "Har sach ka ek daam hota hai. Kya tum taiyaar ho?"
        }
        else -> if (sceneIndex % 2 == 0) {
            "Lower your voice—not everyone inside this house wants the answer."
        } else {
            "In a ${genre.displayName.lowercase(Locale.ROOT)}, winning once only starts the real price."
        }
    }

    private fun cliffhangerLineFor(
        language: DramaLanguage,
        style: CliffhangerStyle,
        isFirst: Boolean
    ): String = when (language) {
        DramaLanguage.HINDI -> if (isFirst) {
            "लिफ़ाफ़ा खोलने से पहले आखिरी दस्तख़त पढ़ लेना..."
        } else {
            "यह तो... तुम्हारी नहीं, मेरे पिता की लिखावट है!"
        }
        DramaLanguage.ODIA -> if (isFirst) {
            "ଚିଠିଟି ଖୋଲିବା ଆଗରୁ ଶେଷ ଦସ୍ତଖତ ପଢ଼ିନେଅ..."
        } else {
            "ଏହା ତ... ମୋ ବାପାଙ୍କ ହାତଲେଖା!"
        }
        DramaLanguage.HINGLISH -> if (isFirst) {
            "Envelope kholne se pehle neeche ka naam padh lena..."
        } else {
            "Yeh signature... toh kal raat ka hai!"
        }
        else -> if (isFirst) {
            "Before you blame me for ${style.displayName.lowercase(Locale.ROOT)}, read the final line."
        } else {
            "Wait—that timestamp is from after we locked the doors."
        }
    }

    fun analyzeEpisodeTension(episode: DramaEpisode): DramaProductionAudit {
        val scenes = episode.scenes
        val curve = scenes.map { it.emotionIntensity.coerceIn(0f, 1f) }
        val allLines = scenes.flatMap { it.dialogueLines }
        val totalWords = allLines.sumOf { line ->
            line.text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        }
        val lineCounts = allLines.groupingBy { it.speaker.ifBlank { "UNKNOWN" } }.eachCount()
        val peak = curve.maxOrNull() ?: 0f
        val avg = if (curve.isEmpty()) 0f else curve.average().toFloat()
        val hasCliff = scenes.lastOrNull()?.isCliffhangerBeat == true || episode.cliffhangerHook.isNotBlank()

        val notes = mutableListOf<String>()
        if (scenes.size < 3) notes += "Add at least 3 scenes for a complete Setup -> Escalation -> Hook arc."
        if (peak < 0.75f) notes += "Peak dramatic intensity is mild; raise crisis or cliffhanger beat above 0.80."
        if (lineCounts.size == 1 && allLines.size >= 2) notes += "Only one speaker detected; add counter-dialogue to sharpen conflict."
        if (!hasCliff) notes += "Mark the final scene as a cliffhanger beat to drive Episode ${episode.episodeNumber + 1} retention."
        if (notes.isEmpty()) notes += "Strong dramatic escalation with balanced dialogue and verified cliffhanger close."

        val score = buildList {
            add(if (scenes.size >= 3) 25 else scenes.size * 8)
            add((peak * 25).roundToInt())
            add(if (hasCliff) 25 else 5)
            add(if (lineCounts.size >= 2) 25 else if (allLines.isNotEmpty()) 12 else 0)
        }.sum().coerceIn(0, 100)

        return DramaProductionAudit(
            totalScenes = scenes.size,
            totalLines = allLines.size,
            totalWords = totalWords,
            estimatedRuntimeSec = episode.estimatedRuntimeSec,
            peakTension = peak,
            averageTension = avg,
            tensionCurve = curve,
            characterLineCounts = lineCounts,
            hasCliffhangerEnding = hasCliff,
            readinessScore = score,
            pacingNotes = notes
        )
    }

    fun formatStandardScreenplay(series: DramaSeriesProject, episode: DramaEpisode): String = buildString {
        appendLine("TITLE: ${series.title.uppercase(Locale.ROOT)}")
        appendLine("EPISODE ${episode.episodeNumber}: ${episode.title.uppercase(Locale.ROOT)}")
        appendLine("GENRE: ${series.genre.displayName} | TONE: ${series.tone.displayName} | LANG: ${series.language.displayName}")
        appendLine("FORMAT: ${series.format.displayName} (${series.format.aspectHint}) | SOURCE: ${episode.generatedBySource}")
        appendLine("LOGLINE: ${series.logline}")
        appendLine("=".repeat(56))
        appendLine()
        episode.scenes.forEach { beat ->
            appendLine("[${beat.actLabel}]")
            appendLine("${beat.sceneNumber}. ${beat.slugline}")
            appendLine("   CAMERA: ${beat.cameraFraming} | LIGHT: ${beat.lightingMood} | TENSION: ${(beat.emotionIntensity * 100).roundToInt()}%")
            appendLine()
            appendLine(beat.summary)
            appendLine()
            beat.dialogueLines.forEach { line ->
                appendLine("                ${line.speaker.uppercase(Locale.ROOT)}")
                appendLine("             (${line.emotion} | ${line.cameraCue})")
                appendLine("        ${line.text}")
                appendLine()
            }
            if (beat.isCliffhangerBeat) {
                appendLine("                                              SMASH CUT TO:")
                appendLine("   >> CLIFFHANGER (${episode.cliffhangerStyle.displayName}): ${episode.cliffhangerHook}")
                appendLine()
            }
        }
        appendLine("END OF EPISODE ${episode.episodeNumber}")
    }

    fun formatDramaSrt(episode: DramaEpisode): String = buildString {
        var cueIndex = 1
        var cursorSec = 0
        episode.scenes.forEach { beat ->
            cursorSec += 2 // brief establishing pause
            beat.dialogueLines.forEach { line ->
                val dur = line.durationSec.coerceAtLeast(2)
                val start = formatSrtTime(cursorSec * 1000L)
                val end = formatSrtTime((cursorSec + dur) * 1000L)
                appendLine(cueIndex++)
                appendLine("$start --> $end")
                appendLine("${line.speaker}: ${line.text}")
                appendLine()
                cursorSec += dur
            }
            cursorSec += 4 // transition tail
        }
    }.trimEnd()

    fun formatDirectorShotList(episode: DramaEpisode): List<DramaShotSpec> =
        episode.scenes.flatMap { beat ->
            val shots = mutableListOf<DramaShotSpec>()
            shots += DramaShotSpec(
                shotCode = "S${beat.sceneNumber}A",
                sceneNumber = beat.sceneNumber,
                framing = beat.cameraFraming,
                subject = beat.slugline,
                lighting = beat.lightingMood,
                durationSec = 4,
                note = beat.summary
            )
            beat.dialogueLines.forEachIndexed { idx, line ->
                shots += DramaShotSpec(
                    shotCode = "S${beat.sceneNumber}${'B' + idx}",
                    sceneNumber = beat.sceneNumber,
                    framing = line.cameraCue,
                    subject = "${line.speaker} (${line.emotion})",
                    lighting = beat.lightingMood,
                    durationSec = line.durationSec.coerceAtLeast(2),
                    note = line.text
                )
            }
            shots
        }

    fun formatSrtTime(millis: Long): String {
        val safe = millis.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe % 3_600_000L) / 60_000L
        val seconds = (safe % 60_000L) / 1_000L
        val ms = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, seconds, ms)
    }

    fun addBlankScene(episode: DramaEpisode, defaultSpeaker: String = "LEAD"): DramaEpisode {
        val nextNum = episode.scenes.size + 1
        val blank = DramaSceneBeat(
            sceneNumber = nextNum,
            actLabel = "ACT II • NEW BEAT",
            slugline = "INT. NEW LOCATION — NIGHT",
            summary = "Describe the emotional turning point or visual reveal in this scene.",
            conflictNote = "Raise the stakes between two opposing desires.",
            cameraFraming = "MS → Slow Push-In CU",
            lightingMood = "Directional key with warm shadow falloff",
            emotionIntensity = 0.72f,
            isCliffhangerBeat = false,
            dialogueLines = listOf(
                DramaDialogueLine(
                    speaker = defaultSpeaker.ifBlank { "LEAD" },
                    emotion = "Measured",
                    text = "Say what you came here to say before time runs out.",
                    cameraCue = "CU",
                    durationSec = 4
                )
            )
        )
        return episode.copy(scenes = episode.scenes + blank)
    }

    fun moveScene(episode: DramaEpisode, fromIndex: Int, delta: Int): DramaEpisode {
        val toIndex = fromIndex + delta
        if (fromIndex !in episode.scenes.indices || toIndex !in episode.scenes.indices || fromIndex == toIndex) {
            return episode
        }
        val list = episode.scenes.toMutableList()
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        return episode.copy(
            scenes = list.mapIndexed { idx, beat -> beat.copy(sceneNumber = idx + 1) }
        )
    }

    fun toggleCliffhangerScene(episode: DramaEpisode, sceneId: String): DramaEpisode =
        episode.copy(
            scenes = episode.scenes.map { beat ->
                if (beat.id == sceneId) beat.copy(isCliffhangerBeat = !beat.isCliffhangerBeat) else beat
            }
        )
}
