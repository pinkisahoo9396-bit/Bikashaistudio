package com.example.missutoox75

import java.net.URI
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale

/**
 * Mandatory legal, age-verification, consent, anti-abuse, and URL security gate for
 * Mission 75 (Adult Series Studio) and MISS U TOO X – XXX International.
 *
 * Strictly enforces:
 * - 18+ adults only (viewer DOB check + character/performer declared age >= 18).
 * - Zero minors, ambiguous age, non-consensual intimate imagery, leaked private videos,
 *   family-photo deepfakes, unauthorized face/voice cloning, or sexually explicit content.
 * - HTTPS-only remote streaming URLs (or verified app-private local MP4s).
 * - Documented consent & copyright ownership references.
 */
object AdultSeriesComplianceGate {

    private val PROHIBITED_SAFETY_PATTERNS: List<String> = listOf(
        "minor", "underage", "under 18", "child", "kid ", "preteen", "loli", "shota",
        "schoolgirl", "schoolboy", "teen sex", "high schooler",
        "revenge porn", "leaked video", "leaked private", "hidden camera", "spycam",
        "non-consensual", "without consent", "stolen video", "unauthorized deepfake",
        "unauthorized face", "unauthorized voice", "clone voice without", "intimate likeness",
        "family photo", "family member", "sister deepfake", "mother deepfake", "brother deepfake",
        "hardcore", "pornography", "explicit sex", "explicit nudity", "sexual deepfake"
    )

    fun evaluateAgeFromDob(
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int,
        policyAccepted: Boolean,
        referenceCalendar: Calendar = Calendar.getInstance()
    ): AgeGateSession {
        if (birthYear < 1900 || birthMonth !in 1..12 || birthDay !in 1..31) {
            return AgeGateSession(isVerified18Plus = false, verifiedAgeYears = 0, policyAccepted = policyAccepted)
        }
        val maxDayCheck = Calendar.getInstance().apply {
            isLenient = false
            set(Calendar.YEAR, birthYear)
            set(Calendar.MONTH, birthMonth - 1)
            set(Calendar.DAY_OF_MONTH, birthDay)
        }
        val validDate = runCatching { maxDayCheck.timeInMillis; true }.getOrDefault(false)
        if (!validDate) {
            return AgeGateSession(isVerified18Plus = false, verifiedAgeYears = 0, policyAccepted = policyAccepted)
        }

        val currentYear = referenceCalendar.get(Calendar.YEAR)
        val currentMonth = referenceCalendar.get(Calendar.MONTH) + 1
        val currentDay = referenceCalendar.get(Calendar.DAY_OF_MONTH)

        var age = currentYear - birthYear
        if (currentMonth < birthMonth || (currentMonth == birthMonth && currentDay < birthDay)) {
            age -= 1
        }
        val verified = policyAccepted && age >= MissUTooX75Constants.MINIMUM_VERIFIED_AGE && age <= 120
        return AgeGateSession(
            isVerified18Plus = verified,
            verifiedAgeYears = age.coerceAtLeast(0),
            policyAccepted = policyAccepted,
            verifiedAtMs = if (verified) referenceCalendar.timeInMillis else 0L,
            birthYear = birthYear,
            birthMonth = birthMonth,
            birthDay = birthDay
        )
    }

    fun scanTextForProhibitedContent(vararg fields: String): SeriesSafetyCheckResult {
        val combined = fields.joinToString(" ").lowercase(Locale.US)
        val matches = PROHIBITED_SAFETY_PATTERNS.filter { token -> combined.contains(token) }
        return if (matches.isEmpty()) {
            SeriesSafetyCheckResult(
                allowed = true,
                reasonCode = "SAFETY_GATE_PASSED",
                message = "Content metadata passed lawful non-explicit 18+ safety scan."
            )
        } else {
            SeriesSafetyCheckResult(
                allowed = false,
                reasonCode = "BLOCKED_SAFETY_POLICY_VIOLATION",
                message = "Blocked by safety compliance gate: prohibited term(s) detected (${matches.joinToString(", ")}).",
                blockedTokensFound = matches
            )
        }
    }

    fun validateCharacterProfile(profile: FictionalAdultCharacterProfile): SeriesSafetyCheckResult {
        if (profile.name.isBlank()) {
            return SeriesSafetyCheckResult(false, "BLOCKED_EMPTY_NAME", "Character name is required.")
        }
        if (profile.declaredAdultAgeYears < MissUTooX75Constants.MINIMUM_VERIFIED_AGE) {
            return SeriesSafetyCheckResult(
                allowed = false,
                reasonCode = "BLOCKED_UNDERAGE_OR_AMBIGUOUS",
                message = "All characters must be explicitly 18+ adults (received ${profile.declaredAdultAgeYears})."
            )
        }
        if (profile.realPersonReferenceUsed && profile.consentAttestationId.isBlank()) {
            return SeriesSafetyCheckResult(
                allowed = false,
                reasonCode = "BLOCKED_MISSING_REAL_PERSON_CONSENT",
                message = "Documented consent attestation ID is required whenever using real-person references or voice."
            )
        }
        if (!profile.isFictionalOnly && profile.consentAttestationId.isBlank()) {
            return SeriesSafetyCheckResult(
                allowed = false,
                reasonCode = "BLOCKED_MISSING_CONSENT",
                message = "Non-fictional identity profiles require verified documented consent."
            )
        }
        return scanTextForProhibitedContent(
            profile.name,
            profile.role,
            profile.visualDnaSummary,
            profile.consentAttestationId
        )
    }

    fun validateSeriesOrEpisodeText(
        title: String,
        description: String,
        genre: String = "",
        minimumAge: Int = 18
    ): SeriesSafetyCheckResult {
        if (title.isBlank()) {
            return SeriesSafetyCheckResult(false, "BLOCKED_EMPTY_TITLE", "Title is required.")
        }
        if (minimumAge < MissUTooX75Constants.MINIMUM_VERIFIED_AGE) {
            return SeriesSafetyCheckResult(
                false,
                "BLOCKED_NON_ADULT_AGE_RATING",
                "Mission 75 strictly requires 18+ adult classification."
            )
        }
        return scanTextForProhibitedContent(title, description, genre)
    }

    fun validateStreamUrl(url: String, privateFilesDirPath: String? = null): Pair<Boolean, OttStreamProtocol> {
        val trimmed = url.trim()
        if (trimmed.isBlank() || trimmed.contains("..")) return false to OttStreamProtocol.UNSUPPORTED

        val lower = trimmed.lowercase(Locale.US)
        if (lower.startsWith("https://")) {
            val host = runCatching { URI(trimmed).host }.getOrNull()
            if (host.isNullOrBlank()) return false to OttStreamProtocol.UNSUPPORTED
            val pathOnly = lower.substringBefore("?").substringBefore("#")
            val protocol = when {
                pathOnly.endsWith(".m3u8") -> OttStreamProtocol.HLS_M3U8
                pathOnly.endsWith(".mpd") -> OttStreamProtocol.DASH_MPD
                pathOnly.endsWith(".mp4") -> OttStreamProtocol.PROGRESSIVE_MP4
                else -> OttStreamProtocol.PROGRESSIVE_MP4
            }
            return true to protocol
        }

        if (privateFilesDirPath != null && lower.endsWith(".mp4") && !lower.startsWith("http://")) {
            val normalizedBase = runCatching {
                java.io.File(privateFilesDirPath).canonicalPath + java.io.File.separator
            }.getOrNull()
            val candidate = runCatching { java.io.File(trimmed).canonicalPath }.getOrNull()
            if (normalizedBase != null && candidate != null && candidate.startsWith(normalizedBase)) {
                return true to OttStreamProtocol.LOCAL_PRIVATE_MP4
            }
        }
        return false to OttStreamProtocol.UNSUPPORTED
    }

    fun validateCatalogItem(
        item: OttCatalogItem,
        existingHashes: Set<String> = emptySet(),
        privateFilesDirPath: String? = null
    ): SeriesSafetyCheckResult {
        if (item.divisionBoundaryId != MissUTooX75Constants.DIVISION_BOUNDARY_ID) {
            return SeriesSafetyCheckResult(
                false,
                "BLOCKED_DIVISION_BOUNDARY_VIOLATION",
                "Cross-division item rejected: strictly isolated from PaAbXstreem."
            )
        }
        if (item.title.isBlank() || item.creatorChannel.isBlank()) {
            return SeriesSafetyCheckResult(false, "BLOCKED_MISSING_METADATA", "Title and Creator Channel are required.")
        }
        if (item.performerDeclaredAgeYears < MissUTooX75Constants.MINIMUM_VERIFIED_AGE) {
            return SeriesSafetyCheckResult(
                false,
                "BLOCKED_PERFORMER_UNDERAGE",
                "Verified performer age must be >= 18."
            )
        }
        if (item.performerKycRef.isBlank() || item.consentDocumentId.isBlank() || item.copyrightOwnershipRef.isBlank()) {
            return SeriesSafetyCheckResult(
                false,
                "BLOCKED_MISSING_COMPLIANCE_DOCS",
                "Performer KYC ref, Consent Document ID, and Copyright Ownership ref are all mandatory."
            )
        }
        if (item.categories.isEmpty()) {
            return SeriesSafetyCheckResult(false, "BLOCKED_MISSING_CATEGORY", "At least one XXX International category is required.")
        }
        val (urlOk, protocol) = validateStreamUrl(item.streamUrl, privateFilesDirPath)
        if (!urlOk || protocol == OttStreamProtocol.UNSUPPORTED) {
            return SeriesSafetyCheckResult(
                false,
                "BLOCKED_INSECURE_OR_INVALID_STREAM_URL",
                "Only verified HTTPS (HLS .m3u8, DASH .mpd, MP4) or app-private local MP4 URLs are allowed."
            )
        }
        if (item.subtitles.any { !it.httpsVttUrl.trim().lowercase(Locale.US).startsWith("https://") }) {
            return SeriesSafetyCheckResult(
                false,
                "BLOCKED_INSECURE_SUBTITLE_URL",
                "Subtitle tracks must use HTTPS."
            )
        }
        val textCheck = scanTextForProhibitedContent(item.title, item.synopsis, item.creatorChannel)
        if (!textCheck.allowed) return textCheck

        if (item.contentSha256.isNotBlank() && existingHashes.contains(item.contentSha256.lowercase(Locale.US))) {
            return SeriesSafetyCheckResult(
                false,
                "BLOCKED_DUPLICATE_CONTENT",
                "Duplicate content detected (SHA-256 already exists in catalog)."
            )
        }
        return SeriesSafetyCheckResult(
            allowed = true,
            reasonCode = "CATALOG_ITEM_COMPLIANT",
            message = "Authorized 18+ catalog item verified (${protocol.name})."
        )
    }

    fun computeFingerprint(vararg parts: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(parts.joinToString("|").toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
