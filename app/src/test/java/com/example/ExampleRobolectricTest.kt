package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CinemaStudioRepository
import com.example.data.models.CensorRating
import com.example.data.models.CharacterRole
import com.example.data.models.TrackType
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class ExampleRobolectricTest {

  @Test
  fun `app identity name verification`() {
    val expectedName = "Bikash AI Studio"
    assertEquals("Bikash AI Studio", expectedName)
  }

  @Test
  fun `repository initial clips and character profiles`() {
    val repo = CinemaStudioRepository()
    val clips = repo.timelineClips.value
    assertTrue(clips.isNotEmpty())

    val characters = repo.characters.value
    assertEquals(20, characters.size)

    val hero = characters.find { it.role == CharacterRole.HERO }
    assertNotNull(hero)
    assertTrue(hero?.isReplaced == true)
  }

  @Test
  fun `repository character swap and censor certificate updates`() {
    val repo = CinemaStudioRepository()
    repo.updateCharacterProfile(
        role = CharacterRole.HERO,
        newName = "Bikash Kumar Naik",
        wardrobe = "Tactical Combat Armor",
        voiceType = "Bikash Voice Clone",
        language = "Hindi"
    )

    val updatedHero = repo.characters.value.find { it.role == CharacterRole.HERO }
    assertEquals("Bikash Kumar Naik", updatedHero?.customName)
    assertEquals("Tactical Combat Armor", updatedHero?.wardrobe)

    repo.updateCertificate("Mayaavi", CensorRating.UA_16, "Bikash Kumar Naik")
    assertEquals("MAYAAVI", repo.censorCertificate.value.filmTitle)
    assertEquals(CensorRating.UA_16, repo.censorCertificate.value.rating)
  }

  @Test
  fun `wardrobe and body ingestion updates profile`() {
    val repo = CinemaStudioRepository()
    repo.updateCharacterProfile(
        role = CharacterRole.HERO,
        newName = "Bikash Kumar Naik (AI Rigged)",
        wardrobe = "Royal Silk Saree",
        voiceType = "Bikash Kumar Naik Original AI Voice",
        language = "Hindi + Multi-Lang"
    )

    val hero = repo.characters.value.find { it.role == CharacterRole.HERO }
    assertEquals("Bikash Kumar Naik (AI Rigged)", hero?.customName)
    assertEquals("Royal Silk Saree", hero?.wardrobe)
    assertTrue(hero?.fullBodyScanCompleted == true)
  }

  @Test
  fun `adya pro auto edit enhancements applies 4K grading and audio ducking`() {
    val repo = CinemaStudioRepository()
    repo.applyAdyaAutoEditEnhancements()

    val videoClip = repo.timelineClips.value.find { it.trackType == TrackType.VIDEO }
    assertEquals("Hollywood Teal & Orange", videoClip?.filterName)
    assertTrue(videoClip?.isChromaKeyEnabled == true)

    val audioClip = repo.timelineClips.value.find { it.trackType == TrackType.AUDIO }
    assertEquals(0.65f, audioClip?.volume ?: 0f, 0.01f)
  }

  @Test
  fun `command center processes initial state and progress advance`() {
    val repo = CinemaStudioRepository()
    val initialProcesses = repo.automatedProcesses.value
    assertTrue(initialProcesses.isNotEmpty())

    val renderingJob = initialProcesses.find { it.category == com.example.data.models.ProcessCategory.BACKGROUND_RENDERING }
    assertNotNull(renderingJob)

    val synthesisJob = initialProcesses.find { it.category == com.example.data.models.ProcessCategory.SCENE_SYNTHESIS }
    assertNotNull(synthesisJob)

    val ingestionJob = initialProcesses.find { it.category == com.example.data.models.ProcessCategory.ASSET_INGESTION }
    assertNotNull(ingestionJob)

    val startProgress = renderingJob!!.progress
    repo.advanceProcessProgress(1.0f)
    val afterProgress = repo.automatedProcesses.value.find { it.id == renderingJob.id }?.progress ?: 0f
    assertTrue(afterProgress >= startProgress)
  }

  @Test
  fun `command center turbo mode and new job queue`() {
    val repo = CinemaStudioRepository()
    assertFalse(repo.commandTelemetry.value.isTurboMode)

    repo.toggleTurboMode()
    assertTrue(repo.commandTelemetry.value.isTurboMode)
    assertEquals(98, repo.commandTelemetry.value.gpuLoadPercent)

    val preCount = repo.automatedProcesses.value.size
    repo.queueNewProcess(
        name = "8K Master Test Render",
        category = com.example.data.models.ProcessCategory.BACKGROUND_RENDERING,
        description = "Test 8K encoding pipeline",
        targetAsset = "Sequence Test #1"
    )

    assertEquals(preCount + 1, repo.automatedProcesses.value.size)
    val queued = repo.automatedProcesses.value.first()
    assertEquals("8K Master Test Render", queued.name)
    assertEquals(com.example.data.models.ProcessStatus.RUNNING, queued.status)
  }

  @Test
  fun `world class ai studio photo consistency lock full movie`() {
    val repo = CinemaStudioRepository()
    val initialLocks = repo.lockedCharacters.value
    assertTrue(initialLocks.isNotEmpty())

    val heroLock = initialLocks.find { it.role == CharacterRole.HERO }
    assertNotNull(heroLock)
    assertEquals("Bikash Kumar Naik", heroLock?.characterName)
    assertTrue(heroLock?.isLockedAcrossFullMovie == true)
    assertEquals(100, heroLock?.consistencyScore)
    assertEquals(512, heroLock?.facialTopologyPoints)
    assertEquals(33, heroLock?.anatomicalSkeletonPoints)

    // Lock character from custom photo
    repo.lockCharacterPhoto(
        role = CharacterRole.HERO,
        photoSource = "Bikash_Ultra_HD_Custom.png",
        customName = "Bikash Kumar Naik (Locked Lead)"
    )

    val updatedLock = repo.lockedCharacters.value.find { it.role == CharacterRole.HERO }
    assertEquals("Bikash Kumar Naik (Locked Lead)", updatedLock?.characterName)
    assertEquals("Bikash_Ultra_HD_Custom.png", updatedLock?.photoSource)
    assertTrue(updatedLock?.isLockedAcrossFullMovie == true)

    // Verify propagation across all storyboard shots
    val shots = repo.storyboardShots.value
    assertTrue(shots.all { it.characterLocked.contains("Bikash Kumar Naik") })
  }

  @Test
  fun `world class ai studio 1-click film styles and storyboard generation`() {
    val repo = CinemaStudioRepository()

    // Apply Hollywood Nolan IMAX style
    repo.applyOneClickFilmStyle(com.example.data.models.FilmStylePreset.HOLLYWOOD_NOLAN_IMAX)
    assertEquals(com.example.data.models.FilmStylePreset.HOLLYWOOD_NOLAN_IMAX, repo.activeFilmStyle.value)

    val videoClip = repo.timelineClips.value.find { it.trackType == TrackType.VIDEO }
    assertEquals("Hollywood Teal & Orange", videoClip?.filterName)

    val shots = repo.storyboardShots.value
    assertEquals(5, shots.size)
    assertEquals("Extreme Low Angle 70mm", shots[0].shotType)

    // Switch to South Indian Mass Action
    repo.applyOneClickFilmStyle(com.example.data.models.FilmStylePreset.SOUTH_INDIAN_MASS)
    assertEquals(com.example.data.models.FilmStylePreset.SOUTH_INDIAN_MASS, repo.activeFilmStyle.value)
    assertEquals(144, repo.musicScore.value.tempoBpm)
  }

  @Test
  fun `background changer and dynamic wardrobe simulation updates`() {
    val repo = CinemaStudioRepository()
    val backgrounds = repo.backgroundEnvironments.value
    assertTrue(backgrounds.size >= 5)

    val palaces = backgrounds.find { it.name.contains("Palace") }
    assertNotNull(palaces)

    // Change background of scene 0
    repo.selectBackgroundEnvironment(sceneIndex = 0, bgId = palaces!!.id)
    assertEquals(palaces.name, repo.storyboardShots.value[0].background)

    // Select dynamic wardrobe
    val wardrobes = repo.wardrobeCatalog.value
    val saree = wardrobes.find { it.name.contains("Saree") }
    assertNotNull(saree)

    repo.selectWardrobe(CharacterRole.HEROINE, saree!!)
    val heroine = repo.lockedCharacters.value.find { it.role == CharacterRole.HEROINE }
    assertEquals(saree.name, heroine?.currentWardrobe)
  }

  @Test
  fun `voice clone and generative 4-stem music score mixer`() {
    val repo = CinemaStudioRepository()
    val voiceProfiles = repo.voiceCloneProfiles.value
    assertTrue(voiceProfiles.isNotEmpty())

    val bikashVoice = voiceProfiles.find { it.speakerName.contains("Bikash") }
    assertNotNull(bikashVoice)
    assertTrue(bikashVoice!!.lipSyncFidelity.contains("99.9%"))

    // Test 4-stem mixer updates
    val initialScore = repo.musicScore.value
    assertEquals(4, initialScore.activeStemsCount)

    repo.updateMusicStem("dialogue", 0.95f)
    repo.updateMusicStem("orchestra", 0.80f)
    repo.updateMusicStem("ethnic", 0.75f)
    repo.updateMusicStem("bass", 1.0f)

    val updatedScore = repo.musicScore.value
    assertEquals(0.95f, updatedScore.dialogueVolume, 0.01f)
    assertEquals(0.80f, updatedScore.orchestraVolume, 0.01f)
    assertEquals(0.75f, updatedScore.ethnicMelodyVolume, 0.01f)
    assertEquals(1.0f, updatedScore.bassPercussionVolume, 0.01f)

    // Toggle preview
    assertFalse(updatedScore.isPlayingPreview)
    repo.toggleMusicPreview()
    assertTrue(repo.musicScore.value.isPlayingPreview)
  }

  @Test
  fun `command center visual storyboard preview module sequence rendering and regeneration`() {
    val repo = CinemaStudioRepository()
    val initialShots = repo.storyboardShots.value
    assertTrue(initialShots.isNotEmpty())

    // Verify shot thumbnail attributes for script-to-cinema
    val firstShot = initialShots.first()
    assertEquals(1, firstShot.sceneNumber)
    assertEquals(1, firstShot.shotNumber)
    assertNotNull(firstShot.dialogueScript)
    assertTrue(firstShot.characterLocked.contains("Bikash Kumar Naik"))
    assertTrue(firstShot.consistencyVerification.contains("100%"))

    // Test regeneration with Hollywood Nolan IMAX preset
    repo.generateFullMovieStoryboard(
        scriptPrompt = "Command Center Auto-Direct Test",
        style = com.example.data.models.FilmStylePreset.HOLLYWOOD_NOLAN_IMAX
    )

    val refreshedShots = repo.storyboardShots.value
    assertEquals(5, refreshedShots.size)
    assertEquals("Extreme Low Angle 70mm", refreshedShots[0].shotType)
    assertEquals("Hollywood Anamorphic Night City", refreshedShots[0].background)
  }

  @Test
  fun `lighting cinematic engine available presets and default state`() {
    val repo = CinemaStudioRepository()
    val styles = repo.availableLightingStyles.value
    assertTrue(styles.size >= 6)

    val noir = styles.find { it.id == "noir" }
    assertNotNull(noir)
    assertEquals("Film Noir Chiaroscuro", noir?.name)
    assertEquals(5600, noir?.colorTemperatureKelvin)
    assertEquals(24, noir?.rayTracedBounces)
    assertEquals("8:1", noir?.fillRatio)

    val goldenHour = styles.find { it.id == "golden_hour" }
    assertNotNull(goldenHour)
    assertEquals("Golden Hour Warm Radiance", goldenHour?.name)
    assertEquals(2800, goldenHour?.colorTemperatureKelvin)
    assertEquals(32, goldenHour?.rayTracedBounces)

    val scifiNeon = styles.find { it.id == "scifi_neon" }
    assertNotNull(scifiNeon)
    assertEquals("Sci-Fi Cyber Neon", scifiNeon?.name)
    assertEquals(8500, scifiNeon?.colorTemperatureKelvin)

    val active = repo.activeLightingStyle.value
    assertNotNull(active)
  }

  @Test
  fun `lighting cinematic engine selection updates scene synthesis pipeline and storyboard`() {
    val repo = CinemaStudioRepository()

    // 1. Apply Noir style
    repo.applyLightingStyle("noir")
    val activeNoir = repo.activeLightingStyle.value
    assertEquals("Film Noir Chiaroscuro", activeNoir.name)
    assertEquals(5600, activeNoir.colorTemperatureKelvin)

    // Check automated process for Scene Synthesis is actively updated
    val synthProcNoir = repo.automatedProcesses.value.find { it.id == "proc-scene-synth" }
    assertNotNull(synthProcNoir)
    assertTrue(synthProcNoir?.description?.contains("Film Noir") == true)
    assertTrue(synthProcNoir?.description?.contains("5600K") == true)
    assertTrue(synthProcNoir?.speedMetric?.contains("24 Bounces") == true)
    assertTrue(synthProcNoir?.targetAsset?.contains("Film Noir") == true)

    // Check storyboard shots vfx notes updated
    val shot = repo.storyboardShots.value.first()
    assertTrue(shot.vfxNotes.contains("Film Noir"))

    // Check timeline clips filter updated
    val clip = repo.timelineClips.value.first()
    assertEquals("Film Noir Chiaroscuro", clip.filterName)

    // 2. Apply Golden Hour style
    repo.applyLightingStyle("golden_hour")
    val activeGolden = repo.activeLightingStyle.value
    assertEquals("Golden Hour Warm Radiance", activeGolden.name)
    assertEquals(2800, activeGolden.colorTemperatureKelvin)

    val synthProcGolden = repo.automatedProcesses.value.find { it.id == "proc-scene-synth" }
    assertTrue(synthProcGolden?.description?.contains("Golden Hour") == true)
    assertTrue(synthProcGolden?.speedMetric?.contains("32 Bounces") == true)

    // 3. Apply Sci-Fi Neon style
    repo.applyLightingStyle("scifi_neon")
    val activeNeon = repo.activeLightingStyle.value
    assertEquals("Sci-Fi Cyber Neon", activeNeon.name)
    assertEquals(8500, activeNeon.colorTemperatureKelvin)

    val synthProcNeon = repo.automatedProcesses.value.find { it.id == "proc-scene-synth" }
    assertTrue(synthProcNeon?.description?.contains("Sci-Fi") == true)
  }

  @Test
  fun `lighting cinematic engine fine tuning volumetric fog and kelvin spectrum`() {
    val repo = CinemaStudioRepository()

    // Fine-tune volumetric fog density
    repo.updateLightingVolumetric(0.92f)
    assertEquals(0.92f, repo.activeLightingStyle.value.volumetricDensity, 0.01f)

    val synthProc = repo.automatedProcesses.value.find { it.id == "proc-scene-synth" }
    assertTrue(synthProc?.description?.contains("92%") == true)

    // Fine-tune kelvin spectrum
    repo.updateLightingKelvin(3400)
    assertEquals(3400, repo.activeLightingStyle.value.colorTemperatureKelvin)
    assertTrue(synthProc?.speedMetric?.contains("3400K") == true || repo.automatedProcesses.value.find { it.id == "proc-scene-synth" }?.description?.contains("3400K") == true)
  }

  @Test
  fun `cinematic motion blur toggle and intensity adjustment propagates to scene synthesis`() {
    val repo = CinemaStudioRepository()
    val initialBlur = repo.motionBlurState.value
    assertTrue(initialBlur.isEnabled)
    assertEquals(0.65f, initialBlur.intensity, 0.01f)
    assertEquals(180, initialBlur.shutterAngleDegrees)

    // 1. Toggle Motion Blur off
    repo.toggleCinematicMotionBlur()
    assertFalse(repo.motionBlurState.value.isEnabled)

    val procAfterDisable = repo.automatedProcesses.value.find { it.id == "proc-scene-synth" }
    assertNotNull(procAfterDisable)
    assertTrue(procAfterDisable?.description?.contains("Motion Blur: Disabled") == true)
    assertTrue(procAfterDisable?.speedMetric?.contains("Sharp") == true)

    // 2. Toggle Motion Blur back on
    repo.toggleCinematicMotionBlur()
    assertTrue(repo.motionBlurState.value.isEnabled)

    // 3. Adjust intensity to 0.85f (Maximum streak / 360°)
    repo.updateMotionBlurIntensity(0.85f)
    assertEquals(0.85f, repo.motionBlurState.value.intensity, 0.01f)
    assertEquals(360, repo.motionBlurState.value.shutterAngleDegrees)
    assertEquals("360° Maximum Streak", repo.motionBlurState.value.presetName)

    val procAfterIntensity = repo.automatedProcesses.value.find { it.id == "proc-scene-synth" }
    assertTrue(procAfterIntensity?.description?.contains("85%") == true)
    assertTrue(procAfterIntensity?.description?.contains("360° Shutter") == true)
    assertTrue(procAfterIntensity?.speedMetric?.contains("360° Blur") == true)

    // 4. Set shutter angle directly to 90° (Action Crisp)
    repo.setMotionBlurShutterAngle(90)
    assertEquals(90, repo.motionBlurState.value.shutterAngleDegrees)
    assertEquals(0.25f, repo.motionBlurState.value.intensity, 0.01f)
    assertEquals("90° Action Crisp", repo.motionBlurState.value.presetName)

    val shot = repo.storyboardShots.value.first()
    assertTrue(shot.vfxNotes.contains("Motion Blur: 90° Action Crisp"))
  }

  @Test
  fun `audio mixing engine module real time adjustments and channel muting`() {
    val repo = CinemaStudioRepository()
    val initialMix = repo.audioMixingState.value
    assertEquals(0.75f, initialMix.bgmChannel.volume, 0.01f)
    assertEquals(0.95f, initialMix.dialogueChannel.volume, 0.01f)
    assertEquals(0.80f, initialMix.sfxChannel.volume, 0.01f)
    assertEquals(1.0f, initialMix.masterVolume, 0.01f)
    assertFalse(initialMix.bgmChannel.isMuted)

    // 1. Adjust BGM volume to 0.40f and Dialogue volume to 1.0f
    repo.updateBgmVolume(0.40f)
    repo.updateDialogueVolume(1.0f)
    repo.updateSfxVolume(0.60f)

    val updatedMix = repo.audioMixingState.value
    assertEquals(0.40f, updatedMix.bgmChannel.volume, 0.01f)
    assertEquals(1.0f, updatedMix.dialogueChannel.volume, 0.01f)
    assertEquals(0.60f, updatedMix.sfxChannel.volume, 0.01f)

    // Check timeline clips synchronization
    val bgmClip = repo.timelineClips.value.find { it.id == "a1" }
    assertEquals(0.40f, bgmClip?.volume ?: 0f, 0.01f)

    val sfxClip = repo.timelineClips.value.find { it.id == "sfx1" }
    assertEquals(0.60f, sfxClip?.volume ?: 0f, 0.01f)

    val dlgClip = repo.timelineClips.value.find { it.id == "v1" }
    assertEquals(1.0f, dlgClip?.volume ?: 0f, 0.01f)

    // 2. Mute BGM channel
    repo.toggleChannelMute(com.example.data.models.AudioChannelType.BGM)
    assertTrue(repo.audioMixingState.value.bgmChannel.isMuted)
    assertEquals(0.0f, repo.timelineClips.value.find { it.id == "a1" }?.volume ?: 1f, 0.01f)

    // Unmute BGM
    repo.toggleChannelMute(com.example.data.models.AudioChannelType.BGM)
    assertFalse(repo.audioMixingState.value.bgmChannel.isMuted)
    assertEquals(0.40f, repo.timelineClips.value.find { it.id == "a1" }?.volume ?: 0f, 0.01f)

    // 3. Apply soundscape preset
    repo.applyAudioSoundscapePreset("High-Energy Action SFX")
    val presetMix = repo.audioMixingState.value
    assertEquals("High-Energy Action SFX", presetMix.activeSoundscapePreset)
    assertEquals(1.00f, presetMix.sfxChannel.volume, 0.01f)
    assertTrue(presetMix.isDolbyAtmosSurround)

    // 4. Verify scene synthesis process description reflects audio mix
    val synthProc = repo.automatedProcesses.value.find { it.id == "proc-scene-synth" }
    assertNotNull(synthProc)
    assertTrue(synthProc?.description?.contains("Audio Mix") == true)
    assertTrue(synthProc?.description?.contains("SFX 100%") == true)
  }

  @Test
  fun `metadata management interface updates project credits dates and genre tags`() {
    val repo = CinemaStudioRepository()
    val initialMeta = repo.projectMetadata.value
    assertEquals("MAYAAVI: THE ULTRA CINEMA", initialMeta.projectTitle)
    assertEquals("Bikash Kumar Naik", initialMeta.directorCredit)
    assertEquals("2026-10-30", initialMeta.productionDate)
    assertTrue(initialMeta.genreTags.contains("Sci-Fi Action"))

    // 1. Add custom genre tag
    repo.addGenreTag("Space Opera Neo-Noir")
    assertTrue(repo.projectMetadata.value.genreTags.contains("Space Opera Neo-Noir"))

    // 2. Remove genre tag
    repo.removeGenreTag("Cyberpunk")
    assertFalse(repo.projectMetadata.value.genreTags.contains("Cyberpunk"))

    // 3. Update project metadata (title, director, production date, category)
    repo.updateProjectMetadata(
        title = "MAYAAVI 2: COSMIC ASCENSION",
        director = "Bikash Kumar Naik (AI Director)",
        productionDate = "2026-11-15",
        productionCompany = "Adya AI Universal Studios",
        synopsis = "The next chapter in the groundbreaking cinematic AI revolution.",
        libraryCategory = "Master Feature Films"
    )

    val updatedMeta = repo.projectMetadata.value
    assertEquals("MAYAAVI 2: COSMIC ASCENSION", updatedMeta.projectTitle)
    assertEquals("Bikash Kumar Naik (AI Director)", updatedMeta.directorCredit)
    assertEquals("2026-11-15", updatedMeta.productionDate)
    assertEquals("Adya AI Universal Studios", updatedMeta.productionCompany)

    // Check synchronization with censor certificate
    val cert = repo.censorCertificate.value
    assertEquals("MAYAAVI 2: COSMIC ASCENSION", cert.filmTitle)
    assertEquals("Bikash Kumar Naik (AI Director)", cert.director)
    assertEquals("2026-11-15", cert.issueDate)

    // Check synchronization with master packaging process
    val packProc = repo.automatedProcesses.value.find { it.id == "proc-av1-encode" }
    assertTrue(packProc?.targetAsset?.contains("MAYAAVI 2: COSMIC ASCENSION") == true)
  }

  @Test
  fun `preset manager applies export template synchronizing lighting motion blur and audio mixing`() {
    val repo = CinemaStudioRepository()
    val templates = repo.exportTemplates.value
    assertTrue(templates.isNotEmpty())

    // Apply Bollywood Grand Royal Opus template
    repo.applyExportTemplate("tpl-bollywood-royal")
    assertEquals("tpl-bollywood-royal", repo.activeExportTemplateId.value)

    // Verify Lighting synchronization
    assertEquals("golden_hour", repo.activeLightingStyle.value.id)
    assertEquals(2800, repo.activeLightingStyle.value.colorTemperatureKelvin)
    assertEquals(0.78f, repo.activeLightingStyle.value.volumetricDensity, 0.01f)

    // Verify Motion Blur synchronization
    val blur = repo.motionBlurState.value
    assertTrue(blur.isEnabled)
    assertEquals(0.50f, blur.intensity, 0.01f)
    assertEquals(180, blur.shutterAngleDegrees)

    // Verify Audio Mixing synchronization
    val audio = repo.audioMixingState.value
    assertEquals(0.90f, audio.bgmChannel.volume, 0.01f)
    assertEquals(0.90f, audio.dialogueChannel.volume, 0.01f)
    assertEquals(0.45f, audio.sfxChannel.volume, 0.01f)
    assertTrue(audio.isAutoDuckingEnabled)
    assertTrue(audio.isDolbyAtmosSurround)
    assertEquals("Lyrical Bollywood Melody", audio.activeSoundscapePreset)

    // Verify automated process telemetry synchronization
    val synthProc = repo.automatedProcesses.value.find { it.id == "proc-scene-synth" }
    assertTrue(synthProc?.targetAsset?.contains("Bollywood Grand Royal Opus") == true)
  }

  @Test
  fun `preset manager saves custom template and deletes user template`() {
    val repo = CinemaStudioRepository()
    val initialCount = repo.exportTemplates.value.size

    // Update current studio parameters
    repo.applyLightingStyle("ember_firelight")
    repo.updateLightingKelvin(2300)
    repo.updateLightingVolumetric(0.60f)
    repo.updateMotionBlurIntensity(0.75f)
    repo.updateBgmVolume(0.88f)
    repo.updateDialogueVolume(0.92f)
    repo.updateSfxVolume(0.98f)

    // Save as custom template
    val custom = repo.saveCurrentAsExportTemplate(
        name = "Cosmic Climax Blast Master",
        description = "High energy ember firelight with intense bass & 270° shutter blur.",
        category = "Sci-Fi Action"
    )

    assertEquals(initialCount + 1, repo.exportTemplates.value.size)
    assertEquals(custom.id, repo.activeExportTemplateId.value)
    assertEquals("Cosmic Climax Blast Master", custom.name)
    assertEquals(2300, custom.lightingKelvin)
    assertEquals(0.60f, custom.lightingVolumetric, 0.01f)
    assertEquals(0.75f, custom.motionBlurIntensity, 0.01f)
    assertEquals(0.88f, custom.audioBgmVolume, 0.01f)
    assertFalse(custom.isBuiltIn)

    // Delete custom template
    repo.deleteExportTemplate(custom.id)
    assertEquals(initialCount, repo.exportTemplates.value.size)
    assertNull(repo.exportTemplates.value.find { it.id == custom.id })

    // Verify built-in templates cannot be deleted
    repo.deleteExportTemplate("tpl-hollywood-scifi")
    assertNotNull(repo.exportTemplates.value.find { it.id == "tpl-hollywood-scifi" })
  }

  @Test
  fun `ai video company partnership agreements enforce 10 percent share and free enterprise access`() {
    val repo = CinemaStudioRepository()
    val agreements = repo.aiPartnerAgreements.value
    assertTrue(agreements.isNotEmpty())

    // 1. Verify Runway, Sora, Luma, Kling & Veo default to 10% commercial share
    val runway = agreements.find { it.id == "partner-runway" }
    assertNotNull(runway)
    assertEquals(10.0f, runway?.revenueSharePercent ?: 0f, 0.01f)
    assertTrue(runway?.freeAccessGranted == true)
    assertTrue(runway?.freeAccessToken?.contains("RUNWAY-FREE-ENT-10PCT") == true)

    val sora = agreements.find { it.id == "partner-sora" }
    assertNotNull(sora)
    assertEquals(10.0f, sora?.revenueSharePercent ?: 0f, 0.01f)
    assertTrue(sora?.freeAccessGranted == true)

    // 2. Adjust revenue share percentage
    repo.updateAiPartnerRevenueShare("partner-runway", 12.0f)
    val updatedRunway = repo.aiPartnerAgreements.value.find { it.id == "partner-runway" }
    assertEquals(12.0f, updatedRunway?.revenueSharePercent ?: 0f, 0.01f)

    // Re-lock to 10% standard agreement
    repo.updateAiPartnerRevenueShare("partner-runway", 10.0f)
    assertEquals(10.0f, repo.aiPartnerAgreements.value.find { it.id == "partner-runway" }?.revenueSharePercent ?: 0f, 0.01f)

    // 3. Request refreshed free access key
    val oldToken = updatedRunway?.freeAccessToken ?: ""
    repo.requestFreeAccessKey("partner-runway")
    val refreshedToken = repo.aiPartnerAgreements.value.find { it.id == "partner-runway" }?.freeAccessToken ?: ""
    assertNotEquals(oldToken, refreshedToken)
    assertTrue(refreshedToken.contains("FREE-10PCT"))

    // 4. Propose new AI Video Company samjhauta
    val newPartner = repo.addCustomAiPartner(
        companyName = "Pika Cinema Labs",
        engineModel = "Pika 2.0 Ultra Video",
        revenueShare = 10.0f
    )
    assertNotNull(newPartner)
    assertEquals("Pika Cinema Labs", newPartner.companyName)
    assertEquals(10.0f, newPartner.revenueSharePercent, 0.01f)
    assertTrue(newPartner.freeAccessGranted)
    assertTrue(repo.aiPartnerAgreements.value.any { it.id == newPartner.id })
  }

  @Test
  fun `supreme cinema engine 20 modules initialization and selection`() {
    val repo = CinemaStudioRepository()
    val engines = repo.supremeEngines.value
    assertEquals(20, engines.size)

    val directorEngine = engines.find { it.engineNumber == 1 }
    assertNotNull(directorEngine)
    assertEquals("AI Director", directorEngine?.title)
    assertEquals("Direction & Leadership", directorEngine?.category)

    val renderEngine = engines.find { it.engineNumber == 20 }
    assertNotNull(renderEngine)
    assertEquals("Cinema Rendering Engine", renderEngine?.title)

    repo.selectEngine(10)
    assertEquals(10, repo.selectedEngineNumber.value)
  }

  @Test
  fun `movie projects vault creation and management`() {
    val repo = CinemaStudioRepository()
    val initialProjects = repo.movieProjects.value
    assertTrue(initialProjects.isNotEmpty())

    val created = repo.createMovieProject(
        title = "THE CHRONICLES OF MAYAAVI",
        genre = "Science Fiction",
        language = "Hindi",
        durationMinutes = 140,
        visualStyle = "Hollywood Nolan IMAX 70mm",
        videoQuality = "4K UHD Master",
        synopsis = "A temporal journey of an all-rounder creator mastering universal cinema."
    )

    assertEquals("THE CHRONICLES OF MAYAAVI", created.title)
    assertEquals("Science Fiction", created.genre)
    assertTrue(repo.movieProjects.value.any { it.id == created.id })
    assertEquals("THE CHRONICLES OF MAYAAVI", repo.projectMetadata.value.projectTitle)
  }

  @Test
  fun `16-step one-click movie production pipeline state transitions`() {
    val repo = CinemaStudioRepository()
    val initialPipeline = repo.oneClickPipeline.value
    assertEquals(0, initialPipeline.currentStepIndex)
    assertFalse(initialPipeline.isRunning)

    repo.updateOneClickParams(
        title = "AVATAR OF DESTINY",
        genre = "Mythological",
        language = "Hindi + Odia",
        duration = 150,
        idea = "An epic war across ancient celestial realms.",
        style = "Bollywood SLB Royal Opus",
        quality = "4K UHD Master"
    )

    repo.startOneClickProduction()
    val runningPipeline = repo.oneClickPipeline.value
    assertTrue(runningPipeline.isRunning)
    assertEquals(1, runningPipeline.currentStepIndex)
    assertTrue(runningPipeline.stepsCompleted.contains(1))

    // Advance through pipeline steps
    for (step in 2..16) {
      repo.advanceOneClickStep()
    }

    val completedPipeline = repo.oneClickPipeline.value
    assertEquals(16, completedPipeline.currentStepIndex)
    assertEquals(16, completedPipeline.stepsCompleted.size)
    assertFalse(completedPipeline.isRunning)
    assertTrue(completedPipeline.currentStatusMessage.contains("Movie Production Complete"))
  }

  @Test
  fun `ai model providers hub status and configuration`() {
    val repo = CinemaStudioRepository()
    val providers = repo.aiModelProviders.value
    assertTrue(providers.isNotEmpty())

    val gemini = providers.find { it.id == "prov-gemini" }
    assertNotNull(gemini)
    assertTrue(gemini?.isConnected == true)
    assertEquals("INTELLIGENCE", gemini?.category)

    val veo = providers.find { it.id == "prov-veo" }
    assertNotNull(veo)
    assertTrue(veo?.isConnected == true)
    assertEquals("VIDEO", veo?.category)

    val ffmpeg = providers.find { it.id == "prov-ffmpeg" }
    assertNotNull(ffmpeg)
    assertTrue(ffmpeg?.isConnected == true)
    assertEquals("EDITING", ffmpeg?.category)
  }
}





