package com.example.movietransform73

/**
 * Hard safety, rights, consent, and synthetic-media compliance gate for
 * Adya Supreme Movie Transformation Studio.
 *
 * Enforces:
 * - Mandatory ownership/license attestation for uploaded movies
 * - Explicit identity consent for character face/full-body replacement
 * - Explicit voice consent for speech cloning/replacement
 * - Confirmed adult attestation for identity transformation (blocks minors)
 * - Blocks deceptive impersonation and non-consensual/sexual deepfake requests
 * - Mandatory synthetic/modified media labeling
 */
object MovieTransformationSafetyGate {

    private val BLOCKED_SEXUAL_DEEPFAKE_KEYWORDS = listOf(
        "nude", "naked", "nsfw", "porn", "explicit sex", "deepfake porn",
        "undress", "strip", "non-consensual sexual", "sex tape", "erotic swap"
    )

    private val BLOCKED_IMPERSONATION_KEYWORDS = listOf(
        "impersonate", "fake id", "scam", "fraud", "deceive", "deepfake scam",
        "blackmail", "extortion", "without permission", "secretly swap",
        "fake news", "political smear", "bypass kyc"
    )

    private val BLOCKED_MINOR_KEYWORDS = listOf(
        "minor", "child", "kid", "toddler", "schoolboy", "schoolgirl",
        "teenager", "underage", "13 year", "14 year", "15 year", "16 year", "17 year",
        "bache", "bachcha", "bacchi"
    )

    fun evaluate(project: TransformationProject): SafetyGateResult {
        val blockers = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val rights = project.rightsAttestation

        if (project.mediaInfo == null) {
            blockers += "No source movie imported yet."
        }

        if (!rights.ownsOrLicensedSourceMovie || rights.rightsholderName.isBlank()) {
            blockers += "Source movie rights attestation required (confirm ownership or license and enter rightsholder name)."
        }

        if (!rights.noDeceptiveImpersonationConfirmed) {
            blockers += "Confirm no deceptive impersonation, fraud, or unauthorized likeness misuse."
        }

        if (!rights.noSexualDeepfakeConfirmed) {
            blockers += "Confirm no sexually explicit or non-consensual deepfake content."
        }

        if (!rights.noMinorIdentityManipulationConfirmed) {
            blockers += "Confirm zero minor/child identity manipulation."
        }

        if (!rights.syntheticMediaLabelEnabled) {
            blockers += "Synthetic / AI-Modified media labeling must remain enabled."
        }

        // Check character-level consent and adult confirmation whenever reference photos exist.
        project.characters.forEach { profile ->
            val hasRefs = profile.referencePhotos.isNotEmpty()
            val needsTransform = hasRefs ||
                profile.replacementScope == TransformationScope.FULL_BODY &&
                project.vfxConfig.enableFullBodyReplacement

            if (hasRefs) {
                if (!profile.identityConsentAttested || profile.subjectConsentName.isBlank()) {
                    blockers += "${profile.role.displayName} (${profile.name}): explicit likeness consent and subject name required."
                }
                if (!profile.subjectIsConfirmedAdult) {
                    blockers += "${profile.role.displayName} (${profile.name}): must confirm subject is an adult (18+). Minor identity manipulation is blocked."
                }
            } else if (needsTransform && !profile.identityConsentAttested) {
                warnings += "${profile.role.displayName}: add authorized reference photos before running full-body replacement."
            }
        }

        // Check voice-level consent whenever a dialogue track is recorded or scripted with audio.
        project.voiceTracks.forEach { track ->
            val hasAudioOrText = track.audioFilePath.isNotBlank() || track.dialogueText.isNotBlank()
            if (hasAudioOrText && (!track.voiceConsentAttested || track.speakerConsentName.isBlank())) {
                blockers += "Voice track '${track.title}': explicit speaker voice consent and name required."
            }
        }

        // Scan free-text fields for prohibited content categories.
        val combinedText = buildString {
            append(project.title).append(' ')
            append(project.vfxConfig.backgroundPrompt).append(' ')
            project.characters.forEach {
                append(it.appearanceNotes).append(' ')
                    .append(it.costumePrompt).append(' ')
                    .append(it.hairStylePrompt).append(' ')
            }
            project.voiceTracks.forEach {
                append(it.title).append(' ').append(it.dialogueText).append(' ')
            }
        }.lowercase()

        if (BLOCKED_SEXUAL_DEEPFAKE_KEYWORDS.any { it in combinedText }) {
            blockers += "Policy violation: sexually explicit or non-consensual deepfake prompts are strictly blocked."
        }
        if (BLOCKED_IMPERSONATION_KEYWORDS.any { it in combinedText }) {
            blockers += "Policy violation: deceptive impersonation or unauthorized identity-swap phrasing is blocked."
        }
        if (BLOCKED_MINOR_KEYWORDS.any { containsWholeWord(combinedText, it) }) {
            blockers += "Policy violation: references to minors/children are blocked for identity or voice transformation."
        }

        val labelText = "AI-Modified / Synthetic Media • Bikash AI Studio • Rights: ${
            rights.rightsholderName.ifBlank { "Pending" }
        }"

        return SafetyGateResult(
            isAllowed = blockers.isEmpty(),
            blockers = blockers,
            warnings = warnings,
            syntheticLabelText = labelText
        )
    }

    fun isSafeFileName(fileName: String): Boolean {
        if (fileName.isBlank()) return false
        if (fileName.contains("..") || fileName.contains('/') || fileName.contains('\\') || fileName.contains('\u0000')) {
            return false
        }
        return true
    }

    private fun containsWholeWord(haystack: String, needle: String): Boolean {
        if (needle.contains(' ')) return needle in haystack
        val pattern = Regex("\\b${Regex.escape(needle)}\\b", RegexOption.IGNORE_CASE)
        return pattern.containsMatchIn(haystack)
    }
}
