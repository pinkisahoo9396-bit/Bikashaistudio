package com.example.songs78

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Raw 32-bit float stereo PCM audio buffer used for real multitrack synthesis,
 * DSP separation, noise reduction, audio extension, section replacement, and mastering.
 */
data class StereoPcmBuffer(
    val sampleRate: Int,
    val left: FloatArray,
    val right: FloatArray
) {
    val frameCount: Int get() = min(left.size, right.size)
    val durationMs: Long get() = if (sampleRate > 0) (frameCount * 1000L) / sampleRate else 0L
}

/**
 * Independently engineered pure-Kotlin DSP music synthesis, mixing, mastering,
 * vocal-separation, WAV verification, Standard MIDI export, and lyric SRT/VTT engine.
 *
 * ZERO paid APIs, ZERO fake audio files, ZERO Suno proprietary code.
 * Produces real playable 44.1kHz 16-bit stereo RIFF/WAVE PCM audio and SMF Format-1 MIDI.
 *
 * Honesty invariant: the VOCAL_GUIDE stem is a formant-filtered synthetic melody guide,
 * NOT claimed as human-like neural AI singing.
 */
object AudioDspSynthesisEngine {

    const val DEFAULT_SAMPLE_RATE = 44100
    private val NOTE_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    fun midiToFrequency(midiNote: Int): Double =
        440.0 * 2.0.pow((midiNote - 69) / 12.0)

    fun midiToKeyName(midiNote: Int, isMinor: Boolean = false): String {
        val name = NOTE_NAMES[((midiNote % 12) + 12) % 12]
        return if (isMinor) "$name Minor" else "$name Major"
    }

    /**
     * Generates a complete musical arrangement (chords, bass, drums/tabla/dholak,
     * melody, harmony pads, guitar/piano/flute/strings) deterministically from genre, mood,
     * BPM, key, and song sections. This runs 100% locally at ₹0.00 cost.
     */
    fun composeProceduralArrangement(
        title: String,
        genre: MusicGenre,
        mood: SongMood,
        language: SongLanguage,
        vocalStyle: VocalStyle,
        customLyrics: String = "",
        bpmOverride: Int? = null,
        totalBars: Int = 16,
        seed: Int = 42
    ): SongComposition {
        val rng = Random(seed)
        val bpm = (bpmOverride ?: genre.defaultBpm).coerceIn(58, 180)
        val root = genre.defaultRootMidi
        val scale = genre.scaleIntervals
        val isMinor = scale.contains(3) && !scale.contains(4)
        val beatsPerBar = 4.0
        val beatDurationMs = (60_000.0 / bpm)
        val totalBeats = totalBars * beatsPerBar
        val totalDurationMs = (totalBeats * beatDurationMs).toLong()

        val notes = mutableListOf<MidiNoteEvent>()
        val activeInstruments = genre.defaultInstruments.toMutableList()
        if (vocalStyle == VocalStyle.INSTRUMENTAL_ONLY) {
            activeInstruments.remove(InstrumentType.VOCAL_GUIDE)
        } else if (!activeInstruments.contains(InstrumentType.VOCAL_GUIDE)) {
            activeInstruments.add(InstrumentType.VOCAL_GUIDE)
        }

        // Authentic harmonic progressions (scale degree offsets 0..6)
        val chordDegrees = when {
            mood == SongMood.MELANCHOLIC || isMinor -> listOf(0, 5, 2, 6) // i - VI - III - VII
            mood == SongMood.DEVOTIONAL || mood == SongMood.PEACEFUL -> listOf(0, 3, 4, 0) // I - IV - V - I
            mood == SongMood.EPIC -> listOf(0, 5, 3, 4) // I - vi - IV - V
            else -> listOf(0, 4, 5, 3) // I - V - vi - IV
        }

        fun scaleMidi(degree: Int, octaveOffset: Int = 0): Int {
            val wrapped = ((degree % scale.size) + scale.size) % scale.size
            val oct = Math.floorDiv(degree, scale.size) + octaveOffset
            return (root + scale[wrapped] + oct * 12).coerceIn(28, 96)
        }

        val chordLabels = mutableListOf<String>()
        val motif = listOf(0, 2, 4, 2, 5, 4, 2, 1)

        for (bar in 0 until totalBars) {
            val barStart = bar * beatsPerBar
            val deg = chordDegrees[bar % chordDegrees.size]
            val cRoot = scaleMidi(deg, 0)
            val cThird = scaleMidi(deg + 2, 0)
            val cFifth = scaleMidi(deg + 4, 0)
            val chordName = NOTE_NAMES[((cRoot % 12) + 12) % 12] + if (isMinor && bar % 2 == 0) "m" else ""
            chordLabels.add(chordName)

            val isChorus = bar in (totalBars / 4) until (totalBars / 2) || bar >= (totalBars * 3 / 4)

            // 1. Piano chords / arpeggios
            if (activeInstruments.contains(InstrumentType.PIANO)) {
                notes.add(MidiNoteEvent(InstrumentType.PIANO, cRoot - 12, barStart, 3.8, 72))
                val pattern = if (isChorus) listOf(cRoot, cThird, cFifth, cThird) else listOf(cRoot, cFifth, cThird, cFifth)
                pattern.forEachIndexed { idx, p ->
                    notes.add(MidiNoteEvent(InstrumentType.PIANO, p, barStart + idx * 1.0, 0.9, if (idx == 0) 86 else 68))
                }
            }

            // 2. Guitar plucked arpeggio
            if (activeInstruments.contains(InstrumentType.GUITAR)) {
                val arp = listOf(cRoot, cFifth, cRoot + 12, cThird, cFifth, cThird)
                arp.forEachIndexed { idx, p ->
                    notes.add(MidiNoteEvent(InstrumentType.GUITAR, p, barStart + idx * (beatsPerBar / 6.0), 0.72, 74))
                }
            }

            // 3. Bass groove
            if (activeInstruments.contains(InstrumentType.BASS)) {
                notes.add(MidiNoteEvent(InstrumentType.BASS, cRoot - 12, barStart, 1.8, 98))
                notes.add(MidiNoteEvent(InstrumentType.BASS, cRoot - 12, barStart + 2.0, 0.9, 86))
                notes.add(MidiNoteEvent(InstrumentType.BASS, cFifth - 24, barStart + 3.0, 0.9, 82))
            }

            // 4. Orchestra / Strings & Synth sustained pads
            if (activeInstruments.contains(InstrumentType.ORCHESTRA)) {
                val boost = if (isChorus) 86 else 64
                notes.add(MidiNoteEvent(InstrumentType.ORCHESTRA, cRoot, barStart, 3.9, boost))
                notes.add(MidiNoteEvent(InstrumentType.ORCHESTRA, cFifth, barStart, 3.9, boost - 6))
                if (isChorus) notes.add(MidiNoteEvent(InstrumentType.ORCHESTRA, cThird + 12, barStart, 3.9, boost - 10))
            }
            if (activeInstruments.contains(InstrumentType.SYNTH)) {
                notes.add(MidiNoteEvent(InstrumentType.SYNTH, cRoot, barStart, 3.9, 68))
                notes.add(MidiNoteEvent(InstrumentType.SYNTH, cThird + 12, barStart + 0.5, 3.4, 58))
            }

            // 5. Indian Percussion (Tabla / Dholak)
            if (activeInstruments.contains(InstrumentType.TABLA)) {
                // Authentic 8-step Kaherwa-style cycle (Dha Ge Na Ti / Na Ka Dhi Na)
                val tablaHits = listOf(36 to 106, 48 to 72, 50 to 84, 38 to 64, 50 to 80, 48 to 66, 36 to 98, 50 to 88)
                tablaHits.forEachIndexed { i, (midi, vel) ->
                    notes.add(MidiNoteEvent(InstrumentType.TABLA, midi, barStart + i * 0.5, 0.35, vel))
                }
            }
            if (activeInstruments.contains(InstrumentType.DHOLAK)) {
                val dholakHits = listOf(35 to 110, 49 to 78, 35 to 92, 49 to 86, 47 to 76, 49 to 94)
                val dholakOffsets = listOf(0.0, 0.75, 1.5, 2.0, 2.75, 3.5)
                dholakHits.zip(dholakOffsets).forEach { (hit, off) ->
                    notes.add(MidiNoteEvent(InstrumentType.DHOLAK, hit.first, barStart + off, 0.35, hit.second))
                }
            }

            // 6. Western Drums & Percussion (kick=36, snare=38, hat=42)
            if (activeInstruments.contains(InstrumentType.DRUMS)) {
                notes.add(MidiNoteEvent(InstrumentType.DRUMS, 36, barStart + 0.0, 0.25, 114))
                notes.add(MidiNoteEvent(InstrumentType.DRUMS, 38, barStart + 1.0, 0.2, 98))
                notes.add(MidiNoteEvent(InstrumentType.DRUMS, 36, barStart + 2.0, 0.25, 108))
                if (genre == MusicGenre.K_POP || genre == MusicGenre.ELECTRONIC || genre == MusicGenre.ROCK) {
                    notes.add(MidiNoteEvent(InstrumentType.DRUMS, 36, barStart + 2.5, 0.2, 92))
                }
                notes.add(MidiNoteEvent(InstrumentType.DRUMS, 38, barStart + 3.0, 0.2, 102))
                for (h in 0 until 8) {
                    notes.add(MidiNoteEvent(InstrumentType.DRUMS, 42, barStart + h * 0.5, 0.1, if (h % 2 == 0) 64 else 46))
                }
            }

            // 7. Flute counter-melody
            if (activeInstruments.contains(InstrumentType.FLUTE)) {
                val fIdx = (bar * 2) % motif.size
                val n1 = scaleMidi(motif[fIdx] + deg, if (isChorus) 1 else 0)
                val n2 = scaleMidi(motif[(fIdx + 1) % motif.size] + deg, if (isChorus) 1 else 0)
                notes.add(MidiNoteEvent(InstrumentType.FLUTE, n1, barStart + 0.5, 1.4, 80))
                notes.add(MidiNoteEvent(InstrumentType.FLUTE, n2, barStart + 2.25, 1.5, 76))
            }

            // 8. Vocal Guide Melody (explicitly labeled synthetic guide — NOT human AI singing)
            if (activeInstruments.contains(InstrumentType.VOCAL_GUIDE)) {
                val vocalOffset = if (vocalStyle == VocalStyle.MALE_SYNTH_GUIDE) -1 else 0
                val steps = if (isChorus) 4 else 3
                for (s in 0 until steps) {
                    val mDeg = motif[(bar + s + rng.nextInt(0, 2)) % motif.size] + (if (isChorus) 2 else 0)
                    val pitch = scaleMidi(mDeg, vocalOffset).coerceIn(48, 84)
                    val dur = if (s == steps - 1) 1.25 else 0.85
                    notes.add(MidiNoteEvent(InstrumentType.VOCAL_GUIDE, pitch, barStart + s * 1.0, dur, if (isChorus) 92 else 78))
                }
            }
        }

        // Split sections evenly across totalBars (Intro/Verse/Chorus/Outro)
        val sectionLabels = listOf("Intro & Verse 1", "Chorus", "Bridge & Instrumental", "Final Chorus & Outro")
        val barsPerSection = max(1, totalBars / 4)
        val providedLines = customLyrics.lines().map { it.trim() }.filter { it.isNotBlank() }
        val sections = sectionLabels.mapIndexed { idx, label ->
            val startBar = idx * barsPerSection
            val endBar = if (idx == sectionLabels.lastIndex) totalBars else min(totalBars, (idx + 1) * barsPerSection)
            val startMs = (startBar * beatsPerBar * beatDurationMs).toLong()
            val endMs = (endBar * beatsPerBar * beatDurationMs).toLong()
            val lyricChunk = if (providedLines.isNotEmpty()) {
                val chunk = providedLines.drop(idx * 2).take(2).joinToString("\n")
                chunk.ifBlank { providedLines.joinToString("\n") }
            } else {
                defaultLyricNote(language, genre, label)
            }
            SongSection(
                label = label,
                lyrics = lyricChunk,
                startMs = startMs,
                endMs = endMs,
                chords = chordLabels.drop(startBar).take(max(1, endBar - startBar))
            )
        }

        val mix = activeInstruments.map { inst ->
            val (gain, pan) = when (inst) {
                InstrumentType.PIANO -> 0.58f to -0.22f
                InstrumentType.GUITAR -> 0.52f to 0.28f
                InstrumentType.FLUTE -> 0.56f to -0.15f
                InstrumentType.TABLA -> 0.72f to 0.12f
                InstrumentType.DHOLAK -> 0.68f to -0.18f
                InstrumentType.DRUMS -> 0.78f to 0.0f
                InstrumentType.ORCHESTRA -> 0.48f to 0.0f
                InstrumentType.BASS -> 0.76f to 0.0f
                InstrumentType.SYNTH -> 0.46f to 0.18f
                InstrumentType.VOCAL_GUIDE -> 0.50f to 0.0f
            }
            TrackMixSettings(instrument = inst, gain = gain, pan = pan)
        }

        val agentReports = MusicAgentRole.entries.map { role ->
            AgentStepReport(
                role = role,
                status = when (role) {
                    MusicAgentRole.SINGER, MusicAgentRole.VOCAL_SYNTHESIZER ->
                        "GUIDE_READY_AWAITING_NEURAL_VOICE_GPU"
                    MusicAgentRole.VIDEO_DIRECTOR -> "CUE_SHEET_READY_AWAITING_VIDEO_GPU"
                    MusicAgentRole.DISTRIBUTION_MANAGER -> "PACKAGE_DRAFT_READY_AWAITING_PAABXSTREEM"
                    else -> "EXECUTED_ON_DEVICE_DSP"
                },
                outputSummary = "${role.title}: configured for ${genre.displayName} (${bpm} BPM, ${midiToKeyName(root, isMinor)}, ${language.displayName})."
            )
        }

        return SongComposition(
            title = title.ifBlank { "ADYA ${genre.displayName} Original" },
            genre = genre,
            mood = mood,
            language = language,
            vocalStyle = vocalStyle,
            bpm = bpm,
            keyRootMidi = root,
            keyName = midiToKeyName(root, isMinor),
            totalBars = totalBars,
            durationMs = totalDurationMs,
            sections = sections,
            noteEvents = notes,
            mixSettings = mix,
            agentsReports = agentReports,
            audioSourceLabel = "ON_DEVICE_DSP_PCM_44100HZ_STEREO",
            vocalSynthesisHonestStatus = if (vocalStyle == VocalStyle.INSTRUMENTAL_ONLY) {
                "INSTRUMENTAL_ONLY"
            } else {
                "SYNTH_GUIDE_MELODY_ONLY_NOT_NEURAL_HUMAN_SINGING"
            },
            lyricsSource = if (providedLines.isNotEmpty()) "USER_LYRICS" else "TEMPLATE_PLACEHOLDER_FOR_GEMINI",
            coverArtPrompt = "Album cover art for '${title.ifBlank { genre.displayName }}', ${genre.displayName} ${mood.displayName} aesthetic, cinematic lighting, rich gold and midnight indigo, no text."
        )
    }

    private fun defaultLyricNote(language: SongLanguage, genre: MusicGenre, label: String): String =
        when (language) {
            SongLanguage.HINDI -> "[$label] (Gemini AI se original Hindi ${genre.displayName} lyrics generate karein ya apni line likhein)"
            SongLanguage.ODIA -> "[$label] (Gemini AI ରୁ ମୂଳ ଓଡ଼ିଆ ଗୀତ ଲେଖନ୍ତୁ)"
            else -> "[$label] (Use Gemini AI Logic or type original ${language.displayName} ${genre.displayName} lyrics)"
        }

    /**
     * Renders a SongComposition into a genuine stereo 32-bit float PCM buffer ready for
     * effects, vocal separation, mixing, mastering, and WAV export.
     */
    fun renderSongToPcm(
        composition: SongComposition,
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        applyMastering: Boolean = true,
        applyNoiseGate: Boolean = true
    ): StereoPcmBuffer {
        val beatSec = 60.0 / composition.bpm.coerceIn(40, 240)
        val totalSec = max(1.0, (composition.totalBars * 4.0 * beatSec) + 1.2) // +1.2s reverb tail
        val totalSamples = (totalSec * sampleRate).toInt()
        val left = FloatArray(totalSamples)
        val right = FloatArray(totalSamples)

        val mixMap = composition.mixSettings.associateBy { it.instrument }
        val anySolo = composition.mixSettings.any { it.solo }

        for (event in composition.noteEvents) {
            val cfg = mixMap[event.instrument] ?: TrackMixSettings(event.instrument)
            if (cfg.muted || (anySolo && !cfg.solo)) continue

            val startIdx = (event.startBeat * beatSec * sampleRate).toInt()
            val durSec = max(0.06, event.durationBeats * beatSec)
            val noteLen = (durSec * sampleRate).toInt()
            if (startIdx >= totalSamples) continue

            val velGain = (event.velocity / 127f) * cfg.gain * 0.24f
            val panAngle = ((cfg.pan.coerceIn(-1f, 1f) + 1f) * 0.25 * PI)
            val gL = (kotlin.math.cos(panAngle) * velGain).toFloat()
            val gR = (sin(panAngle) * velGain).toFloat()

            synthesizeNoteInto(
                instrument = event.instrument,
                midiNote = event.midiNote,
                startIdx = startIdx,
                noteLen = noteLen,
                sampleRate = sampleRate,
                gainL = gL,
                gainR = gR,
                left = left,
                right = right,
                formantHz = composition.vocalStyle.formantCenterHz
            )
        }

        // Apply subtle stereo Schroeder-style feedback delay/reverb for studio depth
        val reverbBuffer = applyStereoStudioReverb(StereoPcmBuffer(sampleRate, left, right), mix = 0.14f)
        val cleaned = if (applyNoiseGate) {
            applyNoiseReductionAndHighPass(reverbBuffer, cutoffHz = 45.0, gateThreshold = 0.0012f)
        } else {
            reverbBuffer
        }
        return if (applyMastering) {
            applyMasteringChain(cleaned, targetPeakDbfs = -1.0f, stereoWidth = 1.12f)
        } else {
            cleaned
        }
    }

    private fun synthesizeNoteInto(
        instrument: InstrumentType,
        midiNote: Int,
        startIdx: Int,
        noteLen: Int,
        sampleRate: Int,
        gainL: Float,
        gainR: Float,
        left: FloatArray,
        right: FloatArray,
        formantHz: Double
    ) {
        val freq = midiToFrequency(midiNote)
        val endIdx = min(left.size, startIdx + noteLen)
        val rng = Random(midiNote * 31 + startIdx)

        if (instrument == InstrumentType.GUITAR) {
            // Simple Karplus-Strong plucked string buffer
            val period = max(2, (sampleRate / freq).toInt())
            val line = FloatArray(period) { (rng.nextFloat() * 2f - 1f) }
            var ptr = 0
            for (i in startIdx until endIdx) {
                val t = (i - startIdx).toDouble() / noteLen
                val nextPtr = (ptr + 1) % period
                val y = 0.996f * 0.5f * (line[ptr] + line[nextPtr])
                line[ptr] = y
                ptr = nextPtr
                val env = (1.0 - t * 0.35).toFloat()
                val s = y * env
                left[i] += s * gainL
                right[i] += s * gainR
            }
            return
        }

        var phase = 0.0
        for (i in startIdx until endIdx) {
            val n = i - startIdx
            val tSec = n.toDouble() / sampleRate
            val progress = n.toDouble() / max(1, noteLen)
            val sample = when (instrument) {
                InstrumentType.PIANO -> {
                    val env = exp(-4.2 * progress) * min(1.0, tSec / 0.006)
                    val w = 2.0 * PI * freq * tSec
                    (0.62 * sin(w) + 0.25 * sin(2.0 * w) + 0.13 * sin(3.0 * w)) * env
                }
                InstrumentType.FLUTE -> {
                    val env = min(1.0, tSec / 0.08) * min(1.0, (1.0 - progress) / 0.15)
                    val vib = 1.0 + 0.005 * sin(2.0 * PI * 5.2 * tSec)
                    phase += 2.0 * PI * freq * vib / sampleRate
                    val breath = (rng.nextDouble() * 2.0 - 1.0) * 0.04 * exp(-5.0 * progress)
                    (0.85 * sin(phase) + 0.15 * sin(2.0 * phase) + breath) * env
                }
                InstrumentType.TABLA -> {
                    val isBayan = midiNote < 44
                    val pitchSweep = if (isBayan) freq * (1.0 + 0.45 * exp(-18.0 * tSec)) else freq * (1.0 + 0.12 * exp(-35.0 * tSec))
                    phase += 2.0 * PI * pitchSweep / sampleRate
                    val env = exp(-(if (isBayan) 6.5 else 14.0) * tSec) * min(1.0, tSec / 0.002)
                    val rim = (rng.nextDouble() * 2.0 - 1.0) * 0.18 * exp(-60.0 * tSec)
                    (0.82 * sin(phase) + 0.2 * sin(2.0 * phase) + rim) * env
                }
                InstrumentType.DHOLAK -> {
                    val low = midiNote < 44
                    val pitch = (if (low) 92.0 else 310.0) * (1.0 + 0.35 * exp(-22.0 * tSec))
                    phase += 2.0 * PI * pitch / sampleRate
                    val env = exp(-(if (low) 7.5 else 16.0) * tSec)
                    val slap = (rng.nextDouble() * 2.0 - 1.0) * (if (low) 0.08 else 0.22) * exp(-55.0 * tSec)
                    (sin(phase) + slap) * env
                }
                InstrumentType.DRUMS -> {
                    when (midiNote) {
                        36 -> { // Kick
                            val f = 145.0 * exp(-28.0 * tSec) + 48.0
                            phase += 2.0 * PI * f / sampleRate
                            sin(phase) * exp(-9.0 * tSec) * 1.15
                        }
                        38 -> { // Snare
                            val body = sin(2.0 * PI * 190.0 * tSec) * exp(-18.0 * tSec)
                            val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-15.0 * tSec)
                            (0.45 * body + 0.72 * noise)
                        }
                        else -> { // Hi-hat
                            (rng.nextDouble() * 2.0 - 1.0) * exp(-42.0 * tSec) * 0.55
                        }
                    }
                }
                InstrumentType.ORCHESTRA -> {
                    val env = min(1.0, tSec / 0.18) * min(1.0, (1.0 - progress) / 0.22)
                    val detune = 0.004
                    val w1 = 2.0 * PI * freq * (1.0 - detune) * tSec
                    val w2 = 2.0 * PI * freq * (1.0 + detune) * tSec
                    (0.42 * sin(w1) + 0.42 * sin(w2) + 0.16 * sin(2.0 * w1)) * env
                }
                InstrumentType.BASS -> {
                    val env = min(1.0, tSec / 0.012) * exp(-2.4 * progress)
                    val w = 2.0 * PI * freq * tSec
                    (0.75 * sin(w) + 0.25 * sin(2.0 * w)) * env
                }
                InstrumentType.SYNTH -> {
                    val env = min(1.0, tSec / 0.06) * min(1.0, (1.0 - progress) / 0.18)
                    val w = 2.0 * PI * freq * tSec
                    val sawApprox = (sin(w) + 0.5 * sin(2.0 * w) + 0.3 * sin(3.0 * w)) * 0.55
                    sawApprox * env
                }
                InstrumentType.VOCAL_GUIDE -> {
                    // Synthetic formant-colored guide melody (NOT claimed as real AI singing)
                    val env = min(1.0, tSec / 0.035) * min(1.0, (1.0 - progress) / 0.12)
                    val vib = 1.0 + 0.008 * sin(2.0 * PI * 5.6 * tSec)
                    phase += 2.0 * PI * freq * vib / sampleRate
                    val fRatio = if (formantHz > 0.0) (formantHz / max(80.0, freq)).coerceIn(1.0, 6.0) else 2.0
                    (0.65 * sin(phase) + 0.25 * sin(2.0 * phase) + 0.10 * sin(fRatio * phase)) * env
                }
                InstrumentType.GUITAR -> 0.0
            }.toFloat()

            left[i] += sample * gainL
            right[i] += sample * gainR
        }
    }

    private fun applyStereoStudioReverb(input: StereoPcmBuffer, mix: Float): StereoPcmBuffer {
        val sr = input.sampleRate
        val delayL = (sr * 0.043).toInt().coerceAtLeast(1)
        val delayR = (sr * 0.061).toInt().coerceAtLeast(1)
        val outL = input.left.copyOf()
        val outR = input.right.copyOf()
        for (i in 0 until input.frameCount) {
            if (i >= delayL) outL[i] += outR[i - delayL] * 0.28f * mix * 3f
            if (i >= delayR) outR[i] += outL[i - delayR] * 0.26f * mix * 3f
        }
        return StereoPcmBuffer(sr, outL, outR)
    }

    /**
     * Real DSP vocal/center vs instrumental/side stem separation (zero external model required).
     */
    fun separateVocalsMidSide(input: StereoPcmBuffer): VocalSeparationResult {
        val n = input.frameCount
        val centerL = FloatArray(n)
        val centerR = FloatArray(n)
        val sideL = FloatArray(n)
        val sideR = FloatArray(n)
        for (i in 0 until n) {
            val mid = 0.5f * (input.left[i] + input.right[i])
            val side = 0.5f * (input.left[i] - input.right[i])
            centerL[i] = mid
            centerR[i] = mid
            sideL[i] = side
            sideR[i] = -side
        }
        return VocalSeparationResult(
            centerVocalEstimate = StereoPcmBuffer(input.sampleRate, centerL, centerR),
            sideInstrumentalEstimate = StereoPcmBuffer(input.sampleRate, sideL, sideR)
        )
    }

    /**
     * Removes DC offset, applies a 1st-order high-pass rumble filter, and soft noise gate.
     */
    fun applyNoiseReductionAndHighPass(
        input: StereoPcmBuffer,
        cutoffHz: Double = 60.0,
        gateThreshold: Float = 0.002f
    ): StereoPcmBuffer {
        val n = input.frameCount
        if (n == 0) return input
        val meanL = input.left.average().toFloat()
        val meanR = input.right.average().toFloat()

        val rc = 1.0 / (2.0 * PI * max(10.0, cutoffHz))
        val dt = 1.0 / input.sampleRate
        val alpha = (rc / (rc + dt)).toFloat()

        val outL = FloatArray(n)
        val outR = FloatArray(n)
        var prevInL = 0f
        var prevOutL = 0f
        var prevInR = 0f
        var prevOutR = 0f

        for (i in 0 until n) {
            val xL = input.left[i] - meanL
            val xR = input.right[i] - meanR
            val yL = alpha * (prevOutL + xL - prevInL)
            val yR = alpha * (prevOutR + xR - prevInR)
            prevInL = xL; prevOutL = yL
            prevInR = xR; prevOutR = yR
            val amp = max(abs(yL), abs(yR))
            val gate = if (amp < gateThreshold) amp / max(1e-6f, gateThreshold) else 1f
            outL[i] = yL * gate
            outR[i] = yR * gate
        }
        return StereoPcmBuffer(input.sampleRate, outL, outR)
    }

    /**
     * Mastering stage: stereo width enhancement, soft-clip harmonic limiter, peak normalization,
     * and smooth click-free fade-in / fade-out.
     */
    fun applyMasteringChain(
        input: StereoPcmBuffer,
        targetPeakDbfs: Float = -1.0f,
        stereoWidth: Float = 1.12f,
        fadeInMs: Int = 80,
        fadeOutMs: Int = 450
    ): StereoPcmBuffer {
        val n = input.frameCount
        if (n == 0) return input
        val outL = FloatArray(n)
        val outR = FloatArray(n)

        // Stereo width + warm soft limiter
        var maxPeak = 0f
        for (i in 0 until n) {
            val m = 0.5f * (input.left[i] + input.right[i])
            val s = 0.5f * (input.left[i] - input.right[i]) * stereoWidth
            val l = tanh((m + s).toDouble()).toFloat()
            val r = tanh((m - s).toDouble()).toFloat()
            outL[i] = l
            outR[i] = r
            maxPeak = max(maxPeak, max(abs(l), abs(r)))
        }

        val targetLinear = 10.0.pow(targetPeakDbfs / 20.0).toFloat().coerceIn(0.1f, 0.99f)
        val normGain = if (maxPeak > 1e-5f) targetLinear / maxPeak else 1f

        val fadeInSamples = min(n / 4, (input.sampleRate * fadeInMs) / 1000)
        val fadeOutSamples = min(n / 4, (input.sampleRate * fadeOutMs) / 1000)

        for (i in 0 until n) {
            var env = normGain
            if (i < fadeInSamples) env *= i.toFloat() / max(1, fadeInSamples)
            if (i >= n - fadeOutSamples) env *= (n - i).toFloat() / max(1, fadeOutSamples)
            outL[i] = (outL[i] * env).coerceIn(-0.999f, 0.999f)
            outR[i] = (outR[i] * env).coerceIn(-0.999f, 0.999f)
        }
        return StereoPcmBuffer(input.sampleRate, outL, outR)
    }

    /**
     * Real Audio Extension with equal-power crossfade splice.
     */
    fun extendAudioWithCrossfade(
        base: StereoPcmBuffer,
        extension: StereoPcmBuffer,
        crossfadeMs: Int = 350
    ): StereoPcmBuffer {
        val xf = min(min(base.frameCount, extension.frameCount) / 2, (base.sampleRate * crossfadeMs) / 1000)
        val total = base.frameCount + extension.frameCount - xf
        val outL = FloatArray(total)
        val outR = FloatArray(total)
        for (i in 0 until base.frameCount - xf) {
            outL[i] = base.left[i]; outR[i] = base.right[i]
        }
        for (i in 0 until xf) {
            val t = i.toFloat() / max(1, xf)
            val wA = kotlin.math.cos(t * 0.5 * PI).toFloat()
            val wB = sin(t * 0.5 * PI).toFloat()
            val bi = base.frameCount - xf + i
            outL[bi] = base.left[bi] * wA + extension.left[i] * wB
            outR[bi] = base.right[bi] * wA + extension.right[i] * wB
        }
        for (i in xf until extension.frameCount) {
            val dst = base.frameCount - xf + i
            outL[dst] = extension.left[i]; outR[dst] = extension.right[i]
        }
        return StereoPcmBuffer(base.sampleRate, outL, outR)
    }

    /**
     * Real Section Replacement between startMs..endMs with smooth crossfades.
     */
    fun replaceAudioSection(
        base: StereoPcmBuffer,
        replacement: StereoPcmBuffer,
        startMs: Long,
        endMs: Long,
        crossfadeMs: Int = 120
    ): StereoPcmBuffer {
        val sIdx = ((startMs * base.sampleRate) / 1000L).toInt().coerceIn(0, base.frameCount)
        val eIdx = ((endMs * base.sampleRate) / 1000L).toInt().coerceIn(sIdx, base.frameCount)
        val targetLen = eIdx - sIdx
        if (targetLen <= 0 || replacement.frameCount == 0) return base

        val outL = base.left.copyOf()
        val outR = base.right.copyOf()
        val xf = min(targetLen / 3, (base.sampleRate * crossfadeMs) / 1000)

        for (i in 0 until targetLen) {
            val repIdx = i.coerceAtMost(replacement.frameCount - 1)
            val w = when {
                i < xf -> i.toFloat() / max(1, xf)
                i >= targetLen - xf -> (targetLen - i).toFloat() / max(1, xf)
                else -> 1f
            }
            val dst = sIdx + i
            outL[dst] = base.left[dst] * (1f - w) + replacement.left[repIdx] * w
            outR[dst] = base.right[dst] * (1f - w) + replacement.right[repIdx] * w
        }
        return StereoPcmBuffer(base.sampleRate, outL, outR)
    }

    /**
     * Mixes a real consent-based recorded microphone vocal take (mono PCM) with optional
     * harmony doubling & studio echo into the instrumental bed.
     */
    fun mixRecordedVocalIntoMix(
        instrumental: StereoPcmBuffer,
        vocalMono: FloatArray,
        vocalGain: Float = 0.95f,
        harmonyGain: Float = 0.25f,
        echoMix: Float = 0.16f
    ): StereoPcmBuffer {
        val n = instrumental.frameCount
        val outL = instrumental.left.copyOf()
        val outR = instrumental.right.copyOf()
        val echoDelay = (instrumental.sampleRate * 0.22).toInt()
        val vCount = min(n, vocalMono.size)
        for (i in 0 until vCount) {
            val v = vocalMono[i] * vocalGain
            val echo = if (i >= echoDelay) vocalMono[i - echoDelay] * echoMix else 0f
            // Simple subtle stereo third-style pitch-modulated double (naive stride shift kept clean)
            val doubleIdx = ((i * 1.006).toInt()).coerceIn(0, vocalMono.lastIndex)
            val harm = vocalMono[doubleIdx] * harmonyGain
            outL[i] = (outL[i] + v + echo * 0.7f + harm * 0.5f).coerceIn(-0.999f, 0.999f)
            outR[i] = (outR[i] + v + echo * 0.5f + harm * 0.7f).coerceIn(-0.999f, 0.999f)
        }
        return StereoPcmBuffer(instrumental.sampleRate, outL, outR)
    }

    /**
     * Writes standards-compliant RIFF/WAVE 16-bit PCM Little-Endian stereo audio file.
     */
    fun writeWav16BitStereo(buffer: StereoPcmBuffer, outFile: File): File {
        outFile.parentFile?.mkdirs()
        val channels = 2
        val bitsPerSample = 16
        val byteRate = buffer.sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = channels * (bitsPerSample / 8)
        val dataBytes = buffer.frameCount * blockAlign

        outFile.outputStream().buffered().use { os ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray(Charsets.US_ASCII))
            header.putInt(36 + dataBytes)
            header.put("WAVE".toByteArray(Charsets.US_ASCII))
            header.put("fmt ".toByteArray(Charsets.US_ASCII))
            header.putInt(16) // PCM fmt chunk size
            header.putShort(1) // PCM format tag = 1
            header.putShort(channels.toShort())
            header.putInt(buffer.sampleRate)
            header.putInt(byteRate)
            header.putShort(blockAlign.toShort())
            header.putShort(bitsPerSample.toShort())
            header.put("data".toByteArray(Charsets.US_ASCII))
            header.putInt(dataBytes)
            os.write(header.array())

            val chunkFrames = 4096
            val pcmBytes = ByteBuffer.allocate(chunkFrames * blockAlign).order(ByteOrder.LITTLE_ENDIAN)
            var idx = 0
            while (idx < buffer.frameCount) {
                val count = min(chunkFrames, buffer.frameCount - idx)
                pcmBytes.clear()
                for (j in 0 until count) {
                    val l = (buffer.left[idx + j].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    val r = (buffer.right[idx + j].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    pcmBytes.putShort(l)
                    pcmBytes.putShort(r)
                }
                os.write(pcmBytes.array(), 0, count * blockAlign)
                idx += count
            }
        }
        return outFile
    }

    /**
     * Reads back an actual WAV file from disk, verifies RIFF/WAVE/fmt/data chunks,
     * measures true duration, sample rate, channels, bit depth, peak/RMS dBFS, DC offset,
     * clipping count, non-silence status, and SHA-256 checksum.
     */
    fun verifyWavFile(file: File): WavAudioVerification {
        require(file.exists() && file.length() > 44L) { "WAV file missing or truncated: ${file.absolutePath}" }
        val bytes = file.readBytes()
        val sha256 = sha256Hex(bytes)
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        val fmt = String(bytes, 12, 4, Charsets.US_ASCII)
        val audioFormat = bb.getShort(20).toInt()
        val channels = bb.getShort(22).toInt()
        val sampleRate = bb.getInt(24)
        val bitDepth = bb.getShort(34).toInt()

        var dataOffset = 36
        var dataSize = 0
        while (dataOffset + 8 <= bytes.size) {
            val chunkId = String(bytes, dataOffset, 4, Charsets.US_ASCII)
            val chunkSize = bb.getInt(dataOffset + 4)
            if (chunkId == "data") {
                dataOffset += 8
                dataSize = min(chunkSize, bytes.size - dataOffset)
                break
            }
            dataOffset += 8 + max(0, chunkSize)
        }

        val headerValid = riff == "RIFF" && wave == "WAVE" && fmt == "fmt " && audioFormat == 1 && dataSize > 0 && channels >= 1 && sampleRate >= 8000 && bitDepth == 16
        val bytesPerFrame = max(1, channels * (bitDepth / 8))
        val frameCount = (dataSize / bytesPerFrame).toLong()
        val durationMs = if (sampleRate > 0) (frameCount * 1000L) / sampleRate else 0L

        var peak = 0f
        var sumSq = 0.0
        var sum = 0.0
        var clipped = 0L
        val totalSamples = dataSize / 2
        var pos = dataOffset
        while (pos + 2 <= dataOffset + dataSize) {
            val s = bb.getShort(pos).toInt()
            if (s >= 32767 || s <= -32767) clipped++
            val norm = s / 32768.0
            val a = abs(norm).toFloat()
            if (a > peak) peak = a
            sum += norm
            sumSq += norm * norm
            pos += 2
        }

        val rms = if (totalSamples > 0) sqrt(sumSq / totalSamples) else 0.0
        val dc = if (totalSamples > 0) sum / totalSamples else 0.0
        val peakDbfs = if (peak > 1e-6f) 20.0 * log10(peak.toDouble()) else -120.0
        val rmsDbfs = if (rms > 1e-6) 20.0 * log10(rms) else -120.0

        return WavAudioVerification(
            filePath = file.absolutePath,
            headerValid = headerValid,
            codec = if (audioFormat == 1) "PCM_S16LE" else "FORMAT_$audioFormat",
            sampleRateHz = sampleRate,
            channels = channels,
            bitDepth = bitDepth,
            frameCount = frameCount,
            durationMs = durationMs,
            fileSizeBytes = file.length(),
            peakAmplitude = peak,
            peakDbfs = peakDbfs,
            rmsAmplitude = rms,
            rmsDbfs = rmsDbfs,
            dcOffset = dc,
            clippedSamples = clipped,
            isNonSilent = rms > 0.002 && peak > 0.02f,
            sha256 = sha256
        )
    }

    /**
     * Reads back a 16-bit PCM stereo WAV file into a float StereoPcmBuffer.
     */
    fun readWav16BitStereo(file: File): StereoPcmBuffer {
        val raf = RandomAccessFile(file, "r")
        val bytes = ByteArray(raf.length().toInt())
        raf.readFully(bytes)
        raf.close()
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val channels = bb.getShort(22).toInt().coerceAtLeast(1)
        val sampleRate = bb.getInt(24)
        var dataOffset = 36
        var dataSize = 0
        while (dataOffset + 8 <= bytes.size) {
            val chunkId = String(bytes, dataOffset, 4, Charsets.US_ASCII)
            val chunkSize = bb.getInt(dataOffset + 4)
            if (chunkId == "data") {
                dataOffset += 8
                dataSize = min(chunkSize, bytes.size - dataOffset)
                break
            }
            dataOffset += 8 + max(0, chunkSize)
        }
        val frames = dataSize / (channels * 2)
        val left = FloatArray(frames)
        val right = FloatArray(frames)
        var pos = dataOffset
        for (i in 0 until frames) {
            val l = bb.getShort(pos).toFloat() / 32768f
            val r = if (channels >= 2) bb.getShort(pos + 2).toFloat() / 32768f else l
            left[i] = l
            right[i] = r
            pos += channels * 2
        }
        return StereoPcmBuffer(sampleRate, left, right)
    }

    /**
     * Exports a SongComposition as a genuine Standard MIDI File (SMF Format 1)
     * playable in FL Studio, Logic Pro, Ableton, GarageBand, and DiffSinger pipelines.
     */
    fun writeStandardMidiFile(composition: SongComposition, outFile: File): File {
        outFile.parentFile?.mkdirs()
        val ppq = 480
        val tempoUsPerQuarter = (60_000_000 / composition.bpm.coerceIn(40, 240))

        // Group events by channel/instrument
        val grouped = composition.noteEvents.groupBy { it.instrument }
        val tracks = mutableListOf<ByteArray>()

        // Track 0: Tempo & title meta track
        tracks.add(buildMidiTrack { dos ->
            writeVarLen(dos, 0)
            dos.writeByte(0xFF); dos.writeByte(0x51); dos.writeByte(0x03)
            dos.writeByte((tempoUsPerQuarter shr 16) and 0xFF)
            dos.writeByte((tempoUsPerQuarter shr 8) and 0xFF)
            dos.writeByte(tempoUsPerQuarter and 0xFF)

            val titleBytes = composition.title.toByteArray(Charsets.UTF_8).take(120).toByteArray()
            writeVarLen(dos, 0)
            dos.writeByte(0xFF); dos.writeByte(0x03); writeVarLen(dos, titleBytes.size); dos.write(titleBytes)

            writeVarLen(dos, 0)
            dos.writeByte(0xFF); dos.writeByte(0x2F); dos.writeByte(0x00)
        })

        // Instrument note tracks
        grouped.forEach { (inst, events) ->
            val ch = inst.midiChannel and 0x0F
            data class RawEv(val tick: Long, val order: Int, val bytes: ByteArray)
            val raw = mutableListOf<RawEv>()
            events.forEach { ev ->
                val startTick = (ev.startBeat * ppq).toLong().coerceAtLeast(0L)
                val endTick = ((ev.startBeat + ev.durationBeats) * ppq).toLong().coerceAtLeast(startTick + 1L)
                val note = ev.midiNote.coerceIn(0, 127)
                val vel = ev.velocity.coerceIn(1, 127)
                raw.add(RawEv(startTick, 1, byteArrayOf((0x90 or ch).toByte(), note.toByte(), vel.toByte())))
                raw.add(RawEv(endTick, 0, byteArrayOf((0x80 or ch).toByte(), note.toByte(), 0)))
            }
            raw.sortWith(compareBy<RawEv> { it.tick }.thenBy { it.order })

            tracks.add(buildMidiTrack { dos ->
                if (ch != 9) {
                    writeVarLen(dos, 0)
                    dos.writeByte(0xC0 or ch); dos.writeByte(inst.midiProgram and 0x7F)
                }
                var lastTick = 0L
                raw.forEach { ev ->
                    writeVarLen(dos, (ev.tick - lastTick).coerceAtLeast(0L).toInt())
                    dos.write(ev.bytes)
                    lastTick = ev.tick
                }
                writeVarLen(dos, 0)
                dos.writeByte(0xFF); dos.writeByte(0x2F); dos.writeByte(0x00)
            })
        }

        DataOutputStream(outFile.outputStream().buffered()).use { dos ->
            dos.write("MThd".toByteArray(Charsets.US_ASCII))
            dos.writeInt(6)
            dos.writeShort(1) // SMF Format 1
            dos.writeShort(tracks.size)
            dos.writeShort(ppq)
            tracks.forEach { track ->
                dos.write("MTrk".toByteArray(Charsets.US_ASCII))
                dos.writeInt(track.size)
                dos.write(track)
            }
        }
        return outFile
    }

    private fun buildMidiTrack(block: (DataOutputStream) -> Unit): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use(block)
        return baos.toByteArray()
    }

    private fun writeVarLen(dos: DataOutputStream, value: Int) {
        var v = value.coerceAtLeast(0)
        var buffer = v and 0x7F
        while ((v shr 7) > 0) {
            v = v shr 7
            buffer = (buffer shl 8) or ((v and 0x7F) or 0x80)
        }
        while (true) {
            dos.writeByte(buffer and 0xFF)
            if ((buffer and 0x80) != 0) buffer = buffer shr 8 else break
        }
    }

    fun exportLyricsAsSrt(composition: SongComposition): String = buildString {
        composition.sections.forEachIndexed { i, sec ->
            appendLine(i + 1)
            appendLine("${formatSrtTime(sec.startMs)} --> ${formatSrtTime(sec.endMs)}")
            appendLine(sec.lyrics.trim())
            appendLine()
        }
    }.trimEnd()

    fun exportLyricsAsVtt(composition: SongComposition): String = buildString {
        appendLine("WEBVTT")
        appendLine()
        composition.sections.forEachIndexed { i, sec ->
            appendLine(i + 1)
            appendLine("${formatSrtTime(sec.startMs).replace(',', '.')} --> ${formatSrtTime(sec.endMs).replace(',', '.')}")
            appendLine("<v ${composition.artistCredit}>${sec.lyrics.trim()}")
            appendLine()
        }
    }.trimEnd()

    private fun formatSrtTime(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val h = clamped / 3_600_000L
        val m = (clamped % 3_600_000L) / 60_000L
        val s = (clamped % 60_000L) / 1_000L
        val rem = clamped % 1_000L
        return "%02d:%02d:%02d,%03d".format(h, m, s, rem)
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
