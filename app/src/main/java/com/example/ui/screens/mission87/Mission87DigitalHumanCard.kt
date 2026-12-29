package com.example.ui.screens.mission87

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mission87.CharacterConsentAttestation
import com.example.mission87.CharacterSceneContinuityChecker
import com.example.mission87.CharacterWardrobeSpec
import com.example.mission87.ContentSafetyDecision
import com.example.mission87.DigitalHumanConsentAndSafetyGuard
import com.example.mission87.DigitalHumanEmotion
import com.example.mission87.DigitalHumanProfile
import com.example.mission87.FullBodyMotionMode
import com.example.mission87.GlassesFree3dMathEngine
import com.example.mission87.LipSyncLanguage
import com.example.mission87.Mission87OpenSourceResearchCatalog
import com.example.mission87.Mission87QuiltAndPrototypeEngine
import com.example.mission87.Mission87Status
import com.example.mission87.QuiltPrototypeArtifact
import java.io.File

/**
 * Mission 87 Command Center:
 * - Authorized Digital Human Ingestion (zero-permission Photo Picker + SHA-256)
 * - Consent, Minor-Safety & Mature-Drama Guard (blocks explicit pornography & deepfakes)
 * - Glasses-Free 3D / Light-Field Quilt Math + Software Prototype PNG Generator
 * - Open-Source License Audit & Honest Canonical Status Keys
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Mission87DigitalHumanCard(
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedPhotoHash by rememberSaveable { mutableStateOf("") }
    var photoStatusNote by rememberSaveable { mutableStateOf("कोई फोटो अभी नहीं चुनी गई (Android Photo Picker — बिना स्टोरेज अनुमति)।") }
    var selectedConsentDocHash by rememberSaveable { mutableStateOf("") }
    var consentDocStatusNote by rememberSaveable { mutableStateOf("कोई हस्ताक्षरित सहमति दस्तावेज़ अभी नहीं जुड़ा (PDF/Image/TXT — बिना स्टोरेज अनुमति)।") }
    var ownerConsentConfirmed by rememberSaveable { mutableStateOf(false) }
    var selectedEmotion by rememberSaveable { mutableStateOf(DigitalHumanEmotion.DRAMATIC_INTENSE) }
    var selectedMotion by rememberSaveable { mutableStateOf(FullBodyMotionMode.ACTING_GESTURE) }
    var selectedLang by rememberSaveable { mutableStateOf(LipSyncLanguage.HINDI) }

    var safetyPrompt by rememberSaveable { mutableStateOf("Mature romance emotional dialogue on rainy balcony") }
    var safetyDecision by remember { mutableStateOf<ContentSafetyDecision?>(null) }

    var quiltCols by rememberSaveable { mutableIntStateOf(2) }
    var isGeneratingPrototype by rememberSaveable { mutableStateOf(false) }
    var generatedArtifact by remember { mutableStateOf<QuiltPrototypeArtifact?>(null) }
    var prototypeError by rememberSaveable { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoStatusNote = "फ़ोटो SHA-256 सत्यापित किया जा रहा है…"
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    Mission87QuiltAndPrototypeEngine.computeUriSha256Hex(ctx, uri)
                }
                res.onSuccess { hash ->
                    selectedPhotoHash = hash
                    photoStatusNote = "फ़ोटो SHA-256 सत्यापित (स्थानीय): ${hash.take(16)}…"
                }.onFailure {
                    photoStatusNote = "फ़ोटो पढ़ने में त्रुटि: ${it.message ?: "Unknown"}"
                }
            }
        }
    }

    val consentDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            consentDocStatusNote = "सहमति दस्तावेज़ SHA-256 सत्यापित किया जा रहा है…"
            ownerConsentConfirmed = false
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    Mission87QuiltAndPrototypeEngine.computeUriSha256Hex(ctx, uri)
                }
                res.onSuccess { hash ->
                    selectedConsentDocHash = hash
                    consentDocStatusNote = "सहमति दस्तावेज़ SHA-256 (स्थानीय): ${hash.take(16)}… • नीचे Owner पुष्टि चेक करें।"
                }.onFailure {
                    selectedConsentDocHash = ""
                    consentDocStatusNote = "दस्तावेज़ पढ़ने में त्रुटि: ${it.message ?: "Unknown"}"
                }
            }
        }
    }

    val frustumPlan = remember(quiltCols) {
        GlassesFree3dMathEngine.computeMultiviewFrustum(
            quiltColumns = quiltCols,
            quiltRows = 2,
            hasCertifiedAutostereoscopicPanel = false,
            hasExternalLightFieldDisplayAttached = false
        )
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("mission87_digital_human_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.ViewInAr,
                    contentDescription = "Mission 87 Digital Human and Glasses-Free 3D Research Engine",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mission 87 • Digital Human व 3D R&D",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Consent-First • Light-Field प्रोटोटाइप • ₹0.00 कैप • LIVE=0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        text = "M87 R&D",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Digital Human", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Face, contentDescription = "Digital Human tab", modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("m87_tab_human")
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Consent व Safety", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Shield, contentDescription = "Consent and safety tab", modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("m87_tab_safety")
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("3D R&D", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.ViewInAr, contentDescription = "Glasses-free 3D tab", modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("m87_tab_3d")
                )
                FilterChip(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    label = { Text("Licenses व Status", maxLines = 1) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = "Licenses and status tab", modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("m87_tab_status")
                )
            }

            HorizontalDivider()

            when (selectedTab) {
                0 -> {
                    Text(
                        text = "अधिकृत मालिक फ़ोटो इनजेशन (बिना स्टोरेज अनुमति Photo Picker) और कैरेक्टर निरंतरता जाँच:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("m87_pick_photo_btn")
                    ) {
                        Text("अधिकृत फ़ोटो चुनें (SHA-256 सत्यापन)", maxLines = 1)
                    }
                    Text(photoStatusNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = {
                            consentDocPicker.launch(arrayOf("application/pdf", "image/*", "text/plain"))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("m87_pick_consent_doc_btn")
                    ) {
                        Text("हस्ताक्षरित सहमति दस्तावेज़ चुनें (SHA-256)", maxLines = 1)
                    }
                    Text(consentDocStatusNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Checkbox(
                            checked = ownerConsentConfirmed && selectedConsentDocHash.isNotBlank(),
                            enabled = selectedConsentDocHash.isNotBlank(),
                            onCheckedChange = { ownerConsentConfirmed = it },
                            modifier = Modifier.testTag("m87_owner_consent_checkbox")
                        )
                        Text(
                            text = "Owner पुष्टि: यह मेरा/अधिकृत व्यक्ति का असली सहमति दस्तावेज़ है (अवैध उपयोग नहीं)।",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedConsentDocHash.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            DigitalHumanEmotion.SMILE,
                            DigitalHumanEmotion.CRY,
                            DigitalHumanEmotion.ANGER,
                            DigitalHumanEmotion.DRAMATIC_INTENSE
                        ).forEach { emotion ->
                            FilterChip(
                                selected = selectedEmotion == emotion,
                                onClick = { selectedEmotion = emotion },
                                label = { Text(emotion.labelHi, maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(FullBodyMotionMode.WALK, FullBodyMotionMode.DANCE, FullBodyMotionMode.FIGHT_ACTION, FullBodyMotionMode.ACTING_GESTURE).forEach { m ->
                            FilterChip(
                                selected = selectedMotion == m,
                                onClick = { selectedMotion = m },
                                label = { Text(m.labelHi, maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(LipSyncLanguage.HINDI, LipSyncLanguage.ENGLISH, LipSyncLanguage.ODIA).forEach { lang ->
                            FilterChip(
                                selected = selectedLang == lang,
                                onClick = { selectedLang = lang },
                                label = { Text(lang.displayName, maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    val hasVerifiedConsent = selectedConsentDocHash.isNotBlank() && ownerConsentConfirmed
                    val demoContinuity = remember(selectedPhotoHash, selectedConsentDocHash, ownerConsentConfirmed, selectedEmotion, selectedMotion, selectedLang) {
                        val profile = DigitalHumanProfile(
                            identityId = "char_owner_01",
                            displayName = "Authorized Hero Profile",
                            roleType = "HERO",
                            faceAssetSha256 = selectedPhotoHash,
                            voiceSampleSha256 = null,
                            wardrobe = CharacterWardrobeSpec("w_noir_01", "Short Classic", "Cinematic Jacket", "Adult 18+", "Charcoal & Amber"),
                            consent = CharacterConsentAttestation(
                                subjectName = "Bikash Kumar Naik",
                                isAdult18Plus = true,
                                faceAuthorized = hasVerifiedConsent,
                                bodyAuthorized = hasVerifiedConsent,
                                voiceAuthorized = false,
                                consentDocumentSha256 = selectedConsentDocHash,
                                authorizedByOwner = hasVerifiedConsent
                            ),
                            defaultEmotion = selectedEmotion,
                            defaultMotion = selectedMotion,
                            supportedLipSyncLanguages = listOf(selectedLang)
                        )
                        CharacterSceneContinuityChecker.validateSceneCast("sc_01", mapOf(profile.identityId to profile), listOf(profile))
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "स्थिति: OWNER_SETUP_REQUIRED (रिमोट Photorealistic GPU व Voice मॉडल अभी अनकन्फ़िगर्ड)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                "Continuity जाँच: ${if (demoContinuity.consistent && hasVerifiedConsent) "CONSISTENT_LOCAL_CONSENT_ATTACHED" else "PENDING_SIGNED_CONSENT (${demoContinuity.issues.firstOrNull() ?: "असली सहमति दस्तावेज़ व Owner पुष्टि शेष"})"}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.testTag("m87_continuity_status")
                            )
                        }
                    }
                }
                1 -> {
                    OutlinedTextField(
                        value = safetyPrompt,
                        onValueChange = { safetyPrompt = it },
                        label = { Text("सीन प्रॉम्प्ट सुरक्षा जाँच") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("m87_safety_input")
                    )
                    Button(
                        onClick = {
                            safetyDecision = DigitalHumanConsentAndSafetyGuard.evaluateScenePrompt(
                                prompt = safetyPrompt,
                                targetProfile = null
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("m87_safety_check_btn")
                    ) {
                        Text("Consent व Content नीति जाँचें", maxLines = 1)
                    }
                    safetyDecision?.let { d ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (d.allowed) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth().testTag("m87_safety_output")
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(d.code, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(d.reasonHi, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                2 -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = frustumPlan.hardwareAssessment.honestExplanationHi,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 4).forEach { cols ->
                            FilterChip(
                                selected = quiltCols == cols,
                                onClick = { quiltCols = cols },
                                label = { Text("Quilt ${cols}×2 (${cols * 2} views)", maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("m87_quilt_${cols}x2")
                            )
                        }
                    }
                    // Live Canvas software depth-parallax preview
                    val tileColor = MaterialTheme.colorScheme.primary
                    val fgColor = MaterialTheme.colorScheme.tertiary
                    val borderColor = MaterialTheme.colorScheme.outlineVariant
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .semantics { contentDescription = "Multiview autostereoscopic quilt software prototype preview" }
                    ) {
                        val tw = size.width / frustumPlan.quiltColumns
                        val th = size.height / frustumPlan.quiltRows
                        frustumPlan.views.forEach { v ->
                            val ox = v.tileCol * tw
                            val oy = v.tileRow * th
                            val shift = (v.horizontalOffsetMm / frustumPlan.ipdMm).toFloat() * 8f
                            drawRect(color = borderColor, topLeft = Offset(ox, oy), size = Size(tw, th), style = Stroke(1.5f))
                            drawCircle(color = tileColor.copy(alpha = 0.35f), radius = minOf(tw, th) * 0.28f, center = Offset(ox + tw / 2f - shift * 0.4f, oy + th / 2f))
                            drawCircle(color = fgColor, radius = minOf(tw, th) * 0.12f, center = Offset(ox + tw / 2f + shift, oy + th / 2f))
                        }
                    }
                    OutlinedButton(
                        enabled = !isGeneratingPrototype,
                        onClick = {
                            isGeneratingPrototype = true
                            prototypeError = ""
                            val outFile = File(ctx.cacheDir, "mission87_quilt_${quiltCols}x2_prototype.png")
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    Mission87QuiltAndPrototypeEngine.generateQuiltPrototypePng(outFile, frustumPlan)
                                }
                                res.onSuccess {
                                    generatedArtifact = it
                                    prototypeError = ""
                                }.onFailure {
                                    prototypeError = it.message ?: "Failed to generate prototype PNG."
                                }
                                isGeneratingPrototype = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("m87_generate_quilt_btn")
                    ) {
                        Text(if (isGeneratingPrototype) "Quilt PNG बन रहा है…" else "Quilt प्रोटोटाइप PNG बनाएं (SHA-256)", maxLines = 1)
                    }
                    generatedArtifact?.let { art ->
                        Text(
                            text = "${art.label} • ${art.widthPx}×${art.heightPx}px • SHA-256: ${art.sha256.take(20)}…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("m87_quilt_output")
                        )
                    }
                    if (prototypeError.isNotBlank()) {
                        Text(prototypeError, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                else -> {
                    Text("Open-Source मॉडल व कमर्शियल लाइसेंस जाँच:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Mission87OpenSourceResearchCatalog.catalog.forEach { spec ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    "${spec.capability}: ${spec.modelName} (${spec.currentIntegrationStatus.label})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "License: ${spec.licenseType} • Commercial=${if (spec.commercialUseAllowed) "CHECKED_OK" else "RESTRICTED"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (spec.commercialUseAllowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                    Text(
                        text = "DIGITAL_HUMAN=${Mission87Status.IMPLEMENTED.label} | FACE_RECON=${Mission87Status.OWNER_SETUP_REQUIRED.label} | FULL_BODY=${Mission87Status.OWNER_SETUP_REQUIRED.label} | VOICE_CLONE=${Mission87Status.OWNER_SETUP_REQUIRED.label} | 3D_RND=${Mission87Status.IMPLEMENTED.label} | HARDWARE=${Mission87Status.BLOCKED.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
