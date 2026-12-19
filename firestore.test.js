const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_director_01";
const BOB_UID = "bob_editor_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validTimestamp() {
  return new Date(Date.now() - 1000);
}

function validPresetPayload(uid, presetId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    presetId,
    name: "Theatrical Scope 4K Master",
    resolution: "4K",
    frameRate: 24,
    aspectRatio: "2.39:1",
    width: 3840,
    height: 1606,
    bitrateMbps: 45,
    codec: "H.265 (HEVC)",
    colorProfile: "ACEScg 10-bit Rec.2020",
    includeSubtitles: true,
    includeTitleCard: true,
    isDefault: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validProjectPayload(uid, projectId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    projectId,
    title: "MAYAAVI: THE ULTRA CINEMA",
    genre: "Science Fiction",
    visualStyle: "Hollywood Nolan IMAX 70mm",
    synopsis: "A legendary warrior emerges across dimensions.",
    videoQuality: "4K UHD Master",
    status: "Active Production",
    durationMinutes: 154,
    completionPercent: 92,
    scenesCount: 42,
    director: "Bikash Kumar Naik",
    language: "Hindi + Multi-Lang",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validScriptDraftPayload(uid, draftId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    draftId,
    projectId: "proj_mayaavi_01",
    title: "ECHOES OF VARANASI",
    prompt: "A quantum physicist discovers an ancient doorway beneath Kashi Ghats.",
    genre: "Science Fiction",
    visualStyle: "Hollywood Nolan IMAX 70mm",
    language: "Hindi + English",
    logline: "When time fractures beneath the ghats, one physicist must rewrite a century of fate.",
    theme: "Destiny vs Memory",
    targetDurationMinutes: 132,
    actsCount: 3,
    scenesCount: 3,
    characterRoster: ["DR. AARAV", "INSPECTOR VIKRAM"],
    acts: [
      {
        actNumber: 1,
        actTitle: "ACT I: THE FRACTURE",
        summary: "Discovery of the temporal resonance chamber.",
        scenes: [
          {
            sceneNumber: 1,
            slugline: "EXT. DASHASHWAMEDH GHAT - DAWN",
            summary: "Aarav detects gravitational ripples during morning aarti.",
            characters: ["DR. AARAV"],
            cameraNote: "IMAX 65mm sweeping Steadicam push-in",
            audioCue: "Sub-bass temple bell resonance",
            estimatedDurationSec: 90,
          },
        ],
      },
    ],
    status: "Draft",
    modelUsed: "gemini-3.8-flash",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot list, get, create, or delete export presets", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/export_presets`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/export_presets/preset_1`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/export_presets/preset_1`).set(validPresetPayload(ALICE_UID, "preset_1"))
  );
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/export_presets/preset_1`).delete());
});

test("Authenticated owner: can create, read, list, update, and delete valid 4K & 1080p cinema presets", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const presetRef = aliceDb.doc(`users/${ALICE_UID}/export_presets/preset_4k_scope`);

  await assertSucceeds(presetRef.set(validPresetPayload(ALICE_UID, "preset_4k_scope")));

  const docSnap = await assertSucceeds(presetRef.get());
  assert.equal(docSnap.exists, true);
  assert.equal(docSnap.data().resolution, "4K");
  assert.equal(docSnap.data().aspectRatio, "2.39:1");

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/export_presets`).get());

  // Partial update: toggle 4K -> 1080p, 24fps -> 60fps, 2.39:1 -> 16:9
  await assertSucceeds(
    presetRef.update({
      resolution: "1080p",
      frameRate: 60,
      aspectRatio: "16:9",
      width: 1920,
      height: 1080,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(presetRef.delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's export presets", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/export_presets/alice_master`).set(validPresetPayload(ALICE_UID, "alice_master"))
  );

  await assertFails(bobDb.doc(`users/${ALICE_UID}/export_presets/alice_master`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/export_presets`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/export_presets/alice_master`).update({
      name: "Hijacked Preset",
      updatedAt: validTimestamp(),
    })
  );
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/export_presets/bob_inject`).set(validPresetPayload(BOB_UID, "bob_inject"))
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/export_presets/alice_master`).delete());
});

test("Dirty Dozen: rejects ghost fields, invalid resolution/fps/aspectRatio, mismatched presetId, and immutable tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // 1. Ghost field injection
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/export_presets/ghost_1`).set(
      validPresetPayload(ALICE_UID, "ghost_1", { isAdminOverride: true })
    )
  );

  // 2. Invalid resolution enum
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/export_presets/bad_res`).set(
      validPresetPayload(ALICE_UID, "bad_res", { resolution: "8K" })
    )
  );

  // 3. Invalid frame rate
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/export_presets/bad_fps`).set(
      validPresetPayload(ALICE_UID, "bad_fps", { frameRate: 120 })
    )
  );

  // 4. Invalid aspect ratio
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/export_presets/bad_ar`).set(
      validPresetPayload(ALICE_UID, "bad_ar", { aspectRatio: "4:3" })
    )
  );

  // 5. Mismatched presetId vs path
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/export_presets/path_id`).set(
      validPresetPayload(ALICE_UID, "different_id")
    )
  );

  // 6. Immutable createdAt tampering on update
  const validRef = aliceDb.doc(`users/${ALICE_UID}/export_presets/immutable_test`);
  await assertSucceeds(validRef.set(validPresetPayload(ALICE_UID, "immutable_test")));
  await assertFails(
    validRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: validTimestamp(),
    })
  );
});

test("Projects: Unauthenticated user cannot list, get, create, or delete projects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/projects/proj_1`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/projects/proj_1`).set(validProjectPayload(ALICE_UID, "proj_1"))
  );
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/projects/proj_1`).delete());
});

test("Projects: Authenticated owner can create, list recent by updatedAt, update, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projRef = aliceDb.doc(`users/${ALICE_UID}/projects/proj_mayaavi_01`);

  await assertSucceeds(projRef.set(validProjectPayload(ALICE_UID, "proj_mayaavi_01")));

  const snap = await assertSucceeds(projRef.get());
  assert.equal(snap.exists, true);
  assert.equal(snap.data().title, "MAYAAVI: THE ULTRA CINEMA");

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/projects`).orderBy("updatedAt", "desc").limit(25).get()
  );

  await assertSucceeds(
    projRef.update({
      status: "Post-VFX Master",
      completionPercent: 98,
      updatedAt: new Date(Date.now() - 250),
    })
  );

  await assertSucceeds(projRef.delete());
});

test("Projects: Cross-user isolation prevents Bob from accessing or mutating Alice projects", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_alice`).set(validProjectPayload(ALICE_UID, "proj_alice"))
  );

  await assertFails(bobDb.doc(`users/${ALICE_UID}/projects/proj_alice`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/projects/proj_alice`).update({
      title: "Unauthorized Hijack",
      updatedAt: validTimestamp(),
    })
  );
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/projects/proj_bob_injected`).set(validProjectPayload(BOB_UID, "proj_bob_injected"))
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/projects/proj_alice`).delete());
});

test("Projects Dirty Dozen: rejects ghost fields, out-of-range completionPercent, mismatched projectId, and createdAt tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Ghost field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_ghost`).set(
      validProjectPayload(ALICE_UID, "proj_ghost", { extraAdminFlag: true })
    )
  );

  // Invalid completionPercent > 100
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_bad_pct`).set(
      validProjectPayload(ALICE_UID, "proj_bad_pct", { completionPercent: 140 })
    )
  );

  // Mismatched projectId vs doc path
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_path_a`).set(
      validProjectPayload(ALICE_UID, "proj_body_b")
    )
  );

  // Immutable createdAt on update
  const validRef = aliceDb.doc(`users/${ALICE_UID}/projects/proj_immut`);
  await assertSucceeds(validRef.set(validProjectPayload(ALICE_UID, "proj_immut")));
  await assertFails(
    validRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: validTimestamp(),
    })
  );
});

test("ScriptDrafts: Unauthenticated user cannot list, get, create, or delete screenplay drafts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/script_drafts`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/script_drafts/draft_1`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/script_drafts/draft_1`).set(validScriptDraftPayload(ALICE_UID, "draft_1"))
  );
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/script_drafts/draft_1`).delete());
});

test("ScriptDrafts: Authenticated owner can create, list, update, and delete structured screenplay drafts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const draftRef = aliceDb.doc(`users/${ALICE_UID}/script_drafts/draft_kashi_01`);

  await assertSucceeds(draftRef.set(validScriptDraftPayload(ALICE_UID, "draft_kashi_01")));

  const snap = await assertSucceeds(draftRef.get());
  assert.equal(snap.exists, true);
  assert.equal(snap.data().status, "Draft");
  assert.equal(snap.data().acts.length, 1);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/script_drafts`).orderBy("updatedAt", "desc").limit(25).get()
  );

  await assertSucceeds(
    draftRef.update({
      title: "ECHOES OF VARANASI: DIRECTOR CUT",
      status: "Sent to Studio",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertSucceeds(draftRef.delete());
});

test("ScriptDrafts: Cross-user isolation blocks Bob from Alice's screenplay drafts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/script_drafts/draft_alice`).set(validScriptDraftPayload(ALICE_UID, "draft_alice"))
  );

  await assertFails(bobDb.doc(`users/${ALICE_UID}/script_drafts/draft_alice`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/script_drafts`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/script_drafts/draft_alice`).update({
      title: "Hijacked Script",
      updatedAt: validTimestamp(),
    })
  );
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/script_drafts/draft_bob`).set(validScriptDraftPayload(BOB_UID, "draft_bob"))
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/script_drafts/draft_alice`).delete());
});

test("ScriptDrafts Dirty Dozen: rejects ghost fields, invalid status, empty acts, mismatched draftId, and createdAt tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Ghost field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/script_drafts/draft_ghost`).set(
      validScriptDraftPayload(ALICE_UID, "draft_ghost", { approvedByAdmin: true })
    )
  );

  // Invalid status enum
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/script_drafts/draft_bad_status`).set(
      validScriptDraftPayload(ALICE_UID, "draft_bad_status", { status: "Published" })
    )
  );

  // Empty acts array
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/script_drafts/draft_empty_acts`).set(
      validScriptDraftPayload(ALICE_UID, "draft_empty_acts", { acts: [] })
    )
  );

  // Mismatched draftId
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/script_drafts/draft_path_1`).set(
      validScriptDraftPayload(ALICE_UID, "draft_body_2")
    )
  );

  // Immutable createdAt tampering on update
  const validRef = aliceDb.doc(`users/${ALICE_UID}/script_drafts/draft_immut`);
  await assertSucceeds(validRef.set(validScriptDraftPayload(ALICE_UID, "draft_immut")));
  await assertFails(
    validRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: validTimestamp(),
    })
  );
});

test("ScriptDrafts Auto-Save: allows bounded scriptBody create & partial updates and rejects oversized scriptBody", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const draftRef = aliceDb.doc(`users/${ALICE_UID}/script_drafts/draft_autosave_01`);

  await assertSucceeds(
    draftRef.set(
      validScriptDraftPayload(ALICE_UID, "draft_autosave_01", {
        scriptBody: "INT. GHAT OBSERVATORY - NIGHT\n\nDR. AARAV\n(whispering)\nTime is bending.\n\nCUT TO:",
      })
    )
  );

  // Partial auto-save update touching only title, scriptBody, updatedAt
  await assertSucceeds(
    draftRef.update({
      title: "ECHOES OF VARANASI - AUTO SAVED",
      scriptBody: "EXT. VARANASI GHAT - DAWN\n\n**Golden mist** rolls across the river.\n\nFADE OUT.",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject oversized scriptBody (> 100,000 chars)
  await assertFails(
    draftRef.update({
      scriptBody: "A".repeat(100005),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

function validCharacterDnaPayload(uid, profileId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    profileId,
    projectId: "proj_mayaavi_01",
    name: "DR. AARAV SHARMA",
    role: "Lead Protagonist",
    ageAppearance: "34 years old, focused quantum physicist",
    facialFeatures: "Sharp jawline, faint scar over left eyebrow, trimmed stubble",
    eyeDetails: "Warm dark amber eyes with intense gaze",
    hairStyle: "Short textured dark wavy hair, slight temple silver",
    skinTone: "Warm wheatish bronze under moody tungsten light",
    buildAndHeight: "6'0 lean athletic frame, poised stance",
    signatureWardrobe: "Charcoal Nehru-collar weatherproof field jacket over slate thermal weave",
    accessories: "Vintage brass astrolabe pocket chronometer, matte titanium wristwatch",
    lightingStyle: "Anamorphic rim light with teal-amber atmospheric contrast",
    colorPalette: "Obsidian charcoal, antique brass gold, deep teal",
    personality: "Analytical, fiercely loyal, calm under crisis",
    voiceTimbre: "Measured baritone with warm Hindi-English cadence",
    consistencySeed: 748291,
    identityLocked: true,
    scenePromptAnchor: "DR. AARAV SHARMA (Seed #748291): 34yo South Asian physicist, sharp jawline, faint left-brow scar, warm amber eyes, charcoal field jacket, brass chronometer",
    styleTags: ["IMAX 70mm", "Photorealistic", "Consistent Face", "Sci-Fi Noir"],
    sceneUsageCount: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("CharacterDNA: Unauthenticated user cannot list, get, create, or delete visual profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/character_dna_profiles`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_aarav`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_aarav`).set(
      validCharacterDnaPayload(ALICE_UID, "dna_aarav")
    )
  );
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_aarav`).delete());
});

test("CharacterDNA: Authenticated owner can create, list by updatedAt, toggle lock, update traits, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const dnaRef = aliceDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_aarav_01`);

  await assertSucceeds(dnaRef.set(validCharacterDnaPayload(ALICE_UID, "dna_aarav_01")));

  const snap = await assertSucceeds(dnaRef.get());
  assert.equal(snap.exists, true);
  assert.equal(snap.data().identityLocked, true);
  assert.equal(snap.data().consistencySeed, 748291);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/character_dna_profiles`).orderBy("updatedAt", "desc").limit(50).get()
  );

  // Partial update: toggle identityLocked & increment sceneUsageCount
  await assertSucceeds(
    dnaRef.update({
      identityLocked: false,
      sceneUsageCount: 4,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertSucceeds(dnaRef.delete());
});

test("CharacterDNA: Cross-user isolation blocks Bob from Alice's character visual profiles", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_alice_lead`).set(
      validCharacterDnaPayload(ALICE_UID, "dna_alice_lead")
    )
  );

  await assertFails(bobDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_alice_lead`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/character_dna_profiles`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_alice_lead`).update({
      name: "Hijacked Character",
      updatedAt: validTimestamp(),
    })
  );
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_bob_inject`).set(
      validCharacterDnaPayload(BOB_UID, "dna_bob_inject")
    )
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_alice_lead`).delete());
});

test("CharacterDNA Dirty Dozen: rejects ghost fields, invalid seed, >12 tags, mismatched profileId, and createdAt tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Ghost field injection
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_ghost`).set(
      validCharacterDnaPayload(ALICE_UID, "dna_ghost", { adminOverride: true })
    )
  );

  // Invalid consistencySeed (0)
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_bad_seed`).set(
      validCharacterDnaPayload(ALICE_UID, "dna_bad_seed", { consistencySeed: 0 })
    )
  );

  // Excessive styleTags (> 12)
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_too_many_tags`).set(
      validCharacterDnaPayload(ALICE_UID, "dna_too_many_tags", {
        styleTags: Array.from({ length: 13 }, (_, i) => `tag_${i}`),
      })
    )
  );

  // Mismatched profileId vs document path
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_path_a`).set(
      validCharacterDnaPayload(ALICE_UID, "dna_body_b")
    )
  );

  // Immutable createdAt tampering on update
  const validRef = aliceDb.doc(`users/${ALICE_UID}/character_dna_profiles/dna_immut`);
  await assertSucceeds(validRef.set(validCharacterDnaPayload(ALICE_UID, "dna_immut")));
  await assertFails(
    validRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: validTimestamp(),
    })
  );
});

// ==================== PHASE 33: BIKASH AI CEO FIRESTORE RULES TESTS ====================

function validAiDepartmentPayload(uid, departmentId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    departmentId,
    code: "A",
    departmentName: "AI CTO Department",
    assignedAgentName: "Arjun AI CTO",
    status: "ACTIVE",
    permissionBoundary: "ROUTINE_OPERATIONS_ONLY",
    healthScorePercent: 98,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validAiAgentPayload(uid, agentId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    agentId,
    departmentId: "dept_ai_cto",
    agentName: "Arjun AI CTO",
    roleTitle: "Chief Technology Architect",
    status: "READY",
    canSelfEscalate: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validAiCeoTaskPayload(uid, taskId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    taskId,
    dedupKey: "cmd_marketing_1001",
    departmentId: "dept_ai_marketing",
    title: "Generate Weekly Global Marketing Campaign",
    priority: "HIGH",
    status: "QUEUED",
    retryCount: 0,
    requiresOwnerApproval: false,
    resultSummary: "Draft ready",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validAiTaskLogPayload(uid, logId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    logId,
    taskId: "task_1001",
    departmentId: "dept_ai_marketing",
    action: "TASK_QUEUED",
    summary: "Queued weekly global campaign generation task.",
    severity: "INFO",
    createdAt: ts,
    ...overrides,
  };
}

function validAiApprovalPayload(uid, approvalId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    approvalId,
    category: "AD_SPEND_ABOVE_LIMIT",
    requestedByDepartmentId: "dept_ai_marketing",
    title: "Approve $250 YouTube Launch Campaign",
    riskLevel: "HIGH",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validAiReportPayload(uid, reportId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    reportId,
    periodType: "DAILY",
    dataProvenance: "VERIFIED_ACTUAL",
    summary: "Verified actual ledger snapshot: $0.00 unverified claims excluded.",
    verifiedRevenueUsd: 149.5,
    operatingExpensesUsd: 24.0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validAiMetricPayload(uid, metricId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    metricId,
    departmentId: "dept_ai_finance",
    metricKey: "verified_mrr_usd",
    metricValue: 299.0,
    dataProvenance: "VERIFIED_ACTUAL",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validAiCompanySettingsPayload(uid, settingId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    settingId,
    ownerName: "Bikash Kumar Naik",
    operatingMode: "SUPERVISED",
    globalAiPaused: false,
    emergencyStopped: false,
    monthlyAdBudgetLimitUsd: 500,
    maxTasksPerHour: 24,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Phase 33 AI CEO: Unauthenticated user is blocked from all 8 CEO collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const paths = [
    ["departments", "dept_ai_cto", validAiDepartmentPayload(ALICE_UID, "dept_ai_cto")],
    ["agents", "agent_cto", validAiAgentPayload(ALICE_UID, "agent_cto")],
    ["tasks", "task_1", validAiCeoTaskPayload(ALICE_UID, "task_1")],
    ["task_logs", "log_1", validAiTaskLogPayload(ALICE_UID, "log_1")],
    ["approvals", "appr_1", validAiApprovalPayload(ALICE_UID, "appr_1")],
    ["business_reports", "rep_1", validAiReportPayload(ALICE_UID, "rep_1")],
    ["performance_metrics", "met_1", validAiMetricPayload(ALICE_UID, "met_1")],
    ["company_settings", "primary", validAiCompanySettingsPayload(ALICE_UID, "primary")],
  ];
  for (const [col, id, payload] of paths) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 33 AI CEO: Owner can manage departments, agents, tasks, reports, metrics, settings; Bob is isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const deptRef = aliceDb.doc(`users/${ALICE_UID}/departments/dept_ai_cto`);
  await assertSucceeds(deptRef.set(validAiDepartmentPayload(ALICE_UID, "dept_ai_cto")));
  await assertSucceeds(deptRef.update({ status: "PAUSED", updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/departments/dept_ai_cto`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/departments/dept_ai_cto`).delete());

  const agentRef = aliceDb.doc(`users/${ALICE_UID}/agents/agent_cto`);
  await assertSucceeds(agentRef.set(validAiAgentPayload(ALICE_UID, "agent_cto")));
  await assertSucceeds(agentRef.update({ status: "RUNNING", updatedAt: new Date(Date.now() - 200) }));

  const taskRef = aliceDb.doc(`users/${ALICE_UID}/tasks/task_1001`);
  await assertSucceeds(taskRef.set(validAiCeoTaskPayload(ALICE_UID, "task_1001")));
  await assertSucceeds(taskRef.update({ status: "COMPLETED", resultSummary: "Done", updatedAt: new Date(Date.now() - 200) }));

  const reportRef = aliceDb.doc(`users/${ALICE_UID}/business_reports/rep_daily_1`);
  await assertSucceeds(reportRef.set(validAiReportPayload(ALICE_UID, "rep_daily_1")));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/business_reports`).get());

  const metricRef = aliceDb.doc(`users/${ALICE_UID}/performance_metrics/met_mrr_1`);
  await assertSucceeds(metricRef.set(validAiMetricPayload(ALICE_UID, "met_mrr_1")));
  await assertSucceeds(metricRef.update({ metricValue: 350.0, updatedAt: new Date(Date.now() - 200) }));

  const settingsRef = aliceDb.doc(`users/${ALICE_UID}/company_settings/primary_config`);
  await assertSucceeds(settingsRef.set(validAiCompanySettingsPayload(ALICE_UID, "primary_config")));
  await assertSucceeds(
    settingsRef.update({ operatingMode: "AUTONOMOUS", emergencyStopped: true, updatedAt: new Date(Date.now() - 200) })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/company_settings/primary_config`).get());
});

test("Phase 33 AI CEO Security Guardrails: blocks privilege escalation, immutable task_logs mutation, approval tampering, and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // 1. Block department permissionBoundary escalation
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/departments/dept_escalate`).set(
      validAiDepartmentPayload(ALICE_UID, "dept_escalate", { permissionBoundary: "ADMIN_FULL_ACCESS" })
    )
  );

  // 2. Block agent self-escalation flag
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/agents/agent_escalate`).set(
      validAiAgentPayload(ALICE_UID, "agent_escalate", { canSelfEscalate: true })
    )
  );

  // 3. Immutable task_logs: create allowed, update & delete strictly denied
  const logRef = aliceDb.doc(`users/${ALICE_UID}/task_logs/log_immut_1`);
  await assertSucceeds(logRef.set(validAiTaskLogPayload(ALICE_UID, "log_immut_1")));
  await assertFails(logRef.update({ summary: "Rewritten history" }));
  await assertFails(logRef.delete());

  // 4. Approvals: must start PENDING, can transition once to APPROVED/REJECTED, cannot be mutated again or deleted
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/approvals/appr_preapproved`).set(
      validAiApprovalPayload(ALICE_UID, "appr_preapproved", { status: "APPROVED" })
    )
  );
  const apprRef = aliceDb.doc(`users/${ALICE_UID}/approvals/appr_valid_1`);
  await assertSucceeds(apprRef.set(validAiApprovalPayload(ALICE_UID, "appr_valid_1")));
  await assertSucceeds(
    apprRef.update({
      status: "APPROVED",
      ownerDecisionNote: "Approved by Bikash Kumar Naik",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  // Second mutation after terminal decision must fail
  await assertFails(
    apprRef.update({
      status: "REJECTED",
      ownerDecisionNote: "Tampered post-decision",
      updatedAt: new Date(Date.now() - 50),
    })
  );
  await assertFails(apprRef.delete());

  // 5. Ghost field rejection on tasks & settings
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_ghost`).set(
      validAiCeoTaskPayload(ALICE_UID, "task_ghost", { bypassApproval: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/company_settings/settings_ghost`).set(
      validAiCompanySettingsPayload(ALICE_UID, "settings_ghost", { hiddenOwner: "attacker" })
    )
  );
});

// ==================== PHASE 34 REAL-WORLD OPERATIONS SECURITY RULES TESTS ====================

function validSocialIntegrationPayload(uid, platformId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    platformId,
    displayName: "YouTube",
    connectionStatus: "NOT_CONNECTED",
    accountHandle: "Not connected (OAuth 2.0 required)",
    grantedScopesCsv: "",
    ownerApprovalRequiredBeforePublish: true,
    hasRawTokenOrSecret: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validPaymentGatewayPayload(uid, gatewayId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    gatewayId,
    displayName: "Razorpay",
    connectionStatus: "NOT_CONFIGURED",
    liveBillingEnabledByOwner: false,
    duplicatePaymentProtectionEnabled: true,
    hasRawTokenOrSecret: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validExecutionRunPayload(uid, runId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    runId,
    departmentId: "dept_ai_cto",
    actionTitle: "System Integration Health Audit",
    executionType: "REAL_LOCAL_ENGINE",
    status: "SUCCEEDED",
    retryCount: 0,
    resultSummary: "Verified local Room and Firestore schemas.",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validVisionModelPayload(uid, recordId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    recordId,
    category: "GPU_CLUSTER_MONITOR",
    title: "Dedicated Multi-GPU Training Cluster Monitor",
    readinessStatus: "REQUIRES_PAID_GPU",
    isProprietaryModelTrained: false,
    isProprietaryModelDeployed: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Phase 34 Operations: Unauthenticated user is blocked from all 4 Phase 34 collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["social_integrations", "youtube", validSocialIntegrationPayload(ALICE_UID, "youtube")],
    ["payment_gateways", "razorpay", validPaymentGatewayPayload(ALICE_UID, "razorpay")],
    ["execution_runs", "run_unauth_1", validExecutionRunPayload(ALICE_UID, "run_unauth_1")],
    ["vision_model_records", "vision_gpu_1", validVisionModelPayload(ALICE_UID, "vision_gpu_1")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 34 Operations: Owner CRUD works across all 4 collections and new approval categories; Bob is isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Social integration create & update
  const ytRef = aliceDb.doc(`users/${ALICE_UID}/social_integrations/youtube`);
  await assertSucceeds(ytRef.set(validSocialIntegrationPayload(ALICE_UID, "youtube")));
  await assertSucceeds(
    ytRef.update({
      connectionStatus: "OAUTH_INITIATED",
      accountHandle: "Awaiting OAuth callback",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/social_integrations/youtube`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/social_integrations/youtube`).delete());

  // Payment gateway create (liveBillingEnabledByOwner=false) & owner approval update
  const gwRef = aliceDb.doc(`users/${ALICE_UID}/payment_gateways/razorpay`);
  await assertSucceeds(gwRef.set(validPaymentGatewayPayload(ALICE_UID, "razorpay")));
  await assertSucceeds(
    gwRef.update({
      connectionStatus: "SANDBOX_CONFIGURED",
      liveBillingEnabledByOwner: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/payment_gateways/razorpay`).get());

  // Execution run create & retry update
  const runRef = aliceDb.doc(`users/${ALICE_UID}/execution_runs/run_cto_1`);
  await assertSucceeds(runRef.set(validExecutionRunPayload(ALICE_UID, "run_cto_1")));
  await assertSucceeds(
    runRef.update({
      status: "RETRYING",
      retryCount: 1,
      resultSummary: "Scheduled retry #1",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/execution_runs/run_cto_1`).get());

  // Vision model record create & update
  const visRef = aliceDb.doc(`users/${ALICE_UID}/vision_model_records/vision_gpu_cluster`);
  await assertSucceeds(visRef.set(validVisionModelPayload(ALICE_UID, "vision_gpu_cluster")));
  await assertSucceeds(
    visRef.update({
      readinessStatus: "ARCHITECTURE_READY",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/vision_model_records/vision_gpu_cluster`).get());

  // New Phase 34 Owner approval categories accepted
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/approvals/appr_pub_commit`).set(
      validAiApprovalPayload(ALICE_UID, "appr_pub_commit", { category: "PUBLIC_COMMITMENT_COMMUNICATION" })
    )
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/approvals/appr_destr_db`).set(
      validAiApprovalPayload(ALICE_UID, "appr_destr_db", { category: "DESTRUCTIVE_DATABASE_OPERATION" })
    )
  );
});

test("Phase 34 Security Guardrails: blocks raw tokens/secrets, unapproved live billing, execution_runs deletion, and false Bikash Vision trained claims", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // 1. Social OAuth blocks raw tokens and publish-approval bypass
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/social_integrations/instagram`).set(
      validSocialIntegrationPayload(ALICE_UID, "instagram", { hasRawTokenOrSecret: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/social_integrations/tiktok`).set(
      validSocialIntegrationPayload(ALICE_UID, "tiktok", { ownerApprovalRequiredBeforePublish: false })
    )
  );

  // 2. Payment gateway blocks liveBillingEnabledByOwner=true on create, secret storage, or disabled duplicate guard
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/payment_gateways/stripe`).set(
      validPaymentGatewayPayload(ALICE_UID, "stripe", { liveBillingEnabledByOwner: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/payment_gateways/stripe`).set(
      validPaymentGatewayPayload(ALICE_UID, "stripe", { hasRawTokenOrSecret: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/payment_gateways/google_play_billing`).set(
      validPaymentGatewayPayload(ALICE_UID, "google_play_billing", { duplicatePaymentProtectionEnabled: false })
    )
  );

  // 3. Execution runs cannot be deleted (audit preservation) and executionType is immutable
  const runRef = aliceDb.doc(`users/${ALICE_UID}/execution_runs/run_immut_1`);
  await assertSucceeds(runRef.set(validExecutionRunPayload(ALICE_UID, "run_immut_1")));
  await assertFails(runRef.delete());
  await assertFails(
    runRef.update({
      executionType: "REAL_BACKEND_VERIFIED",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // 4. Bikash Vision Video Model blocks false trained/deployed claims
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/vision_model_records/vision_fake_trained`).set(
      validVisionModelPayload(ALICE_UID, "vision_fake_trained", { isProprietaryModelTrained: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/vision_model_records/vision_fake_deployed`).set(
      validVisionModelPayload(ALICE_UID, "vision_fake_deployed", { isProprietaryModelDeployed: true })
    )
  );

  // 5. Ghost field rejection
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/payment_gateways/razorpay`).set(
      validPaymentGatewayPayload(ALICE_UID, "razorpay", { rawSecretKey: "rzp_live_blocked" })
    )
  );
});

// ==================== PHASE 35 MAYAVI & PHASE 36 SELF-EVOLVING SECURITY RULES TESTS ====================

function validMayaviProductionPayload(uid, sessionId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    sessionId,
    title: "MAYAAVI: ECHOES OF KONARK",
    productionType: "BOLLYWOOD_FILM",
    languageCode: "hi",
    operatingMode: "SUPERVISED",
    completedStagesCount: 1,
    qcScorePercent: 40,
    exportStatus: "PLAN_READY",
    isProprietaryModelClaimed: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validSelfEvolvingProposalPayload(uid, featureId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    featureId,
    title: "Multi-Angle Character Reference Verifier",
    permissionLevel: "LEVEL_2_SUPERVISED",
    pipelineStage: "CREATE_PROPOSAL",
    requiresOwnerApprovalForProd: true,
    silentProductionReplacement: false,
    dynamicCodeLoadingUsed: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Phase 35 & 36: Unauthenticated user is blocked from mayavi_productions and self_evolving_proposals", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["mayavi_productions", "mayavi_unauth_1", validMayaviProductionPayload(ALICE_UID, "mayavi_unauth_1")],
    ["self_evolving_proposals", "feat36_unauth_1", validSelfEvolvingProposalPayload(ALICE_UID, "feat36_unauth_1")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 35 & 36: Owner CRUD works on mayavi_productions and self_evolving_proposals; Bob is isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const prodRef = aliceDb.doc(`users/${ALICE_UID}/mayavi_productions/mayavi_film_1`);
  await assertSucceeds(prodRef.set(validMayaviProductionPayload(ALICE_UID, "mayavi_film_1")));
  await assertSucceeds(
    prodRef.update({
      completedStagesCount: 8,
      qcScorePercent: 60,
      exportStatus: "REQUIRES_GPU_RENDER",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/mayavi_productions/mayavi_film_1`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/mayavi_productions/mayavi_film_1`).delete());
  await assertSucceeds(prodRef.delete());

  const propRef = aliceDb.doc(`users/${ALICE_UID}/self_evolving_proposals/feat36_prop_1`);
  await assertSucceeds(propRef.set(validSelfEvolvingProposalPayload(ALICE_UID, "feat36_prop_1")));
  await assertSucceeds(
    propRef.update({
      pipelineStage: "OWNER_APPROVAL",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/self_evolving_proposals/feat36_prop_1`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/self_evolving_proposals/feat36_prop_1`).update({ pipelineStage: "STAGED_RELEASE" }));
});

test("Phase 35 & 36 Security Guardrails: blocks false BVM claims, stage overflow, DCL, silent replacement, pre-staged creation, and proposal deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi_productions/mayavi_fake_bvm`).set(
      validMayaviProductionPayload(ALICE_UID, "mayavi_fake_bvm", { isProprietaryModelClaimed: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi_productions/mayavi_stage_overflow`).set(
      validMayaviProductionPayload(ALICE_UID, "mayavi_stage_overflow", { completedStagesCount: 19 })
    )
  );

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/self_evolving_proposals/feat36_no_owner`).set(
      validSelfEvolvingProposalPayload(ALICE_UID, "feat36_no_owner", { requiresOwnerApprovalForProd: false })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/self_evolving_proposals/feat36_silent`).set(
      validSelfEvolvingProposalPayload(ALICE_UID, "feat36_silent", { silentProductionReplacement: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/self_evolving_proposals/feat36_dcl`).set(
      validSelfEvolvingProposalPayload(ALICE_UID, "feat36_dcl", { dynamicCodeLoadingUsed: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/self_evolving_proposals/feat36_skip_stage`).set(
      validSelfEvolvingProposalPayload(ALICE_UID, "feat36_skip_stage", { pipelineStage: "STAGED_RELEASE" })
    )
  );

  const validProp = aliceDb.doc(`users/${ALICE_UID}/self_evolving_proposals/feat36_immut_del`);
  await assertSucceeds(validProp.set(validSelfEvolvingProposalPayload(ALICE_UID, "feat36_immut_del")));
  await assertFails(validProp.delete());
});

// ==================== PHASE 38 MAYAVI DIGITAL INTELLIGENCE RULES TESTS ====================

function validMayaviResearchProjectPayload(uid, projectId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    projectId,
    capabilityDomainCode: "CINEMATIC_EDITING",
    title: "Independent Animatic Shot Composer",
    completedStepsCount: 2,
    status: "IN_PROGRESS",
    respectsPatentsAndLicenses: true,
    copiesProprietaryCode: false,
    bypassesSubscriptions: false,
    stealsCredentials: false,
    dynamicCodeLoadingUsed: false,
    requiresOwnerApprovalForProd: true,
    isProprietaryModelClaimed: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Phase 38 Digital Intel: Unauthenticated user is blocked from mayavi38_research_projects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const payload = validMayaviResearchProjectPayload(ALICE_UID, "cr38_unauth_1");
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/mayavi38_research_projects`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/cr38_unauth_1`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/cr38_unauth_1`).set(payload));
});

test("Phase 38 Digital Intel: Owner create & update work on mayavi38_research_projects; Bob is isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const ref = aliceDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/cr38_valid_1`);
  await assertSucceeds(ref.set(validMayaviResearchProjectPayload(ALICE_UID, "cr38_valid_1")));
  await assertSucceeds(
    ref.update({
      completedStepsCount: 8,
      status: "AWAITING_OWNER_APPROVAL",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/cr38_valid_1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/cr38_valid_1`).update({ status: "APPROVED_FOR_RELEASE" })
  );
});

test("Phase 38 Digital Intel Security Guardrails: blocks proprietary copying, key theft, subscription bypass, DCL, false BVM claim, and audit deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/cr38_copy`).set(
      validMayaviResearchProjectPayload(ALICE_UID, "cr38_copy", { copiesProprietaryCode: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/cr38_keys`).set(
      validMayaviResearchProjectPayload(ALICE_UID, "cr38_keys", { stealsCredentials: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/cr38_bypass`).set(
      validMayaviResearchProjectPayload(ALICE_UID, "cr38_bypass", { bypassesSubscriptions: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/cr38_dcl`).set(
      validMayaviResearchProjectPayload(ALICE_UID, "cr38_dcl", { dynamicCodeLoadingUsed: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/cr38_fake_model`).set(
      validMayaviResearchProjectPayload(ALICE_UID, "cr38_fake_model", { isProprietaryModelClaimed: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/cr38_preapproved`).set(
      validMayaviResearchProjectPayload(ALICE_UID, "cr38_preapproved", { status: "APPROVED_FOR_RELEASE" })
    )
  );

  const immutRef = aliceDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/cr38_immut_del`);
  await assertSucceeds(immutRef.set(validMayaviResearchProjectPayload(ALICE_UID, "cr38_immut_del")));
  await assertFails(immutRef.delete());
});

// ==================== PHASE 39 SUPREME AUTONOMOUS MOVIE PRODUCTION RULES TESTS ====================

function validPhase39MovieProductionPayload(uid, productionId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    productionId,
    movieTitle: "Surya Putra: Dawn of Tomorrow",
    genre: "Sci-Fi Action Musical Thriller",
    language: "Hindi",
    studioStyle: "BOLLYWOOD_HOLLYWOOD_HYBRID",
    operatingMode: "SUPERVISED",
    currentStageIndex: 6,
    totalStagesCount: 15,
    status: "PRE_PRODUCTION_READY",
    requiresOwnerApprovalForSpend: true,
    fakeVideoGenerated: false,
    proprietaryModelClaimed: false,
    dynamicCodeLoadingUsed: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Phase 39 Supreme Studio: Unauthenticated user is blocked from phase39_movie_productions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const payload = validPhase39MovieProductionPayload(ALICE_UID, "mov39_unauth_1");
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/phase39_movie_productions`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/phase39_movie_productions/mov39_unauth_1`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/phase39_movie_productions/mov39_unauth_1`).set(payload));
});

test("Phase 39 Supreme Studio: Owner create & stage/mode update work on phase39_movie_productions; Bob is isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const ref = aliceDb.doc(`users/${ALICE_UID}/phase39_movie_productions/mov39_valid_1`);
  await assertSucceeds(ref.set(validPhase39MovieProductionPayload(ALICE_UID, "mov39_valid_1")));
  await assertSucceeds(
    ref.update({
      operatingMode: "AUTONOMOUS",
      currentStageIndex: 7,
      status: "AWAITING_EXTERNAL_GPU_OR_API",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/phase39_movie_productions/mov39_valid_1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/phase39_movie_productions/mov39_valid_1`).update({ operatingMode: "MANUAL" })
  );
});

test("Phase 39 Supreme Studio Security Guardrails: blocks spend-approval bypass, fake video, false model claim, DCL, stage overflow, and deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/phase39_movie_productions/mov39_no_owner`).set(
      validPhase39MovieProductionPayload(ALICE_UID, "mov39_no_owner", { requiresOwnerApprovalForSpend: false })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/phase39_movie_productions/mov39_fake_vid`).set(
      validPhase39MovieProductionPayload(ALICE_UID, "mov39_fake_vid", { fakeVideoGenerated: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/phase39_movie_productions/mov39_fake_bvm`).set(
      validPhase39MovieProductionPayload(ALICE_UID, "mov39_fake_bvm", { proprietaryModelClaimed: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/phase39_movie_productions/mov39_dcl`).set(
      validPhase39MovieProductionPayload(ALICE_UID, "mov39_dcl", { dynamicCodeLoadingUsed: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/phase39_movie_productions/mov39_overflow`).set(
      validPhase39MovieProductionPayload(ALICE_UID, "mov39_overflow", { currentStageIndex: 16 })
    )
  );

  const immutRef = aliceDb.doc(`users/${ALICE_UID}/phase39_movie_productions/mov39_immut_del`);
  await assertSucceeds(immutRef.set(validPhase39MovieProductionPayload(ALICE_UID, "mov39_immut_del")));
  await assertFails(immutRef.delete());
});

// ==================== PHASE 40 PAABXSTREEM OTT STREAMING NETWORK RULES TESTS ====================

function validOttMoviePayload(uid, movieId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    movieId,
    title: "Agni Chakra: Rise of Konark",
    formatType: "FEATURE_FILM",
    styleCategory: "BOLLYWOOD",
    genre: "Mythological Sci-Fi Action",
    primaryLanguageCode: "hi",
    ageRating: "UA_13",
    premiereStageIndex: 1,
    productionStatus: "PLANNED",
    monetizationModel: "SVOD_PREMIUM",
    rightsVerified: false,
    liveStreamAvailable: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOttSeriesPayload(uid, seriesId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    seriesId,
    title: "Midnight Express 10",
    seriesFormat: "MICRO_DRAMA",
    genre: "Thriller",
    primaryLanguageCode: "hi",
    defaultEpisodeMinutes: 10,
    plannedEpisodesCount: 10,
    releaseTimezone: "Asia/Kolkata",
    dailyReleaseTimeLocal: "20:00",
    productionStatus: "IN_PRODUCTION",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOttCalendarPayload(uid, calendarId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    calendarId,
    calendarType: "FILM_PREMIERE_CALENDAR",
    contentId: "ott_mov_1",
    contentTitle: "Agni Chakra: Rise of Konark",
    timezoneId: "Asia/Kolkata",
    status: "SCHEDULED",
    releaseMode: "SUPERVISED_AI",
    ownerApproved: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOttContentRightsPayload(uid, rightsId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    rightsId,
    contentId: "ott_mov_1",
    rightsHolderName: "Bikash AI Studio (Bikash Kumar Naik)",
    originalContentDeclared: true,
    copyrightVerified: false,
    ageRating: "UA_13",
    allowedRegionsCsv: "GLOBAL",
    ownerSignedOff: false,
    status: "PENDING_VERIFICATION",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOttWatchlistPayload(uid, watchlistId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    watchlistId,
    contentId: "ott_mov_1",
    contentType: "MOVIE",
    contentTitle: "Agni Chakra: Rise of Konark",
    notifyNewEpisodes: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOttAuditLogPayload(uid, auditId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    auditId,
    actor: "PAABXSTREEM_OTT_CEO",
    actionCategory: "GOVERNANCE",
    summary: "Initialized PAABXSTREEM OTT AI CEO in SUPERVISED_AI mode.",
    severity: "INFO",
    createdAt: ts,
    ...overrides,
  };
}

test("Phase 40 PaAbXstreem OTT: Unauthenticated user is blocked from all 6 OTT collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["ott_movies", "ott_mov_unauth", validOttMoviePayload(ALICE_UID, "ott_mov_unauth")],
    ["ott_series", "ott_ser_unauth", validOttSeriesPayload(ALICE_UID, "ott_ser_unauth")],
    ["ott_release_calendar", "cal_unauth", validOttCalendarPayload(ALICE_UID, "cal_unauth")],
    ["ott_content_rights", "rgt_unauth", validOttContentRightsPayload(ALICE_UID, "rgt_unauth")],
    ["ott_watchlists", "wl_unauth", validOttWatchlistPayload(ALICE_UID, "wl_unauth")],
    ["ott_audit_logs", "aud_unauth", validOttAuditLogPayload(ALICE_UID, "aud_unauth")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 40 PaAbXstreem OTT: Owner CRUD works across all 6 OTT collections; Bob is strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const movieRef = aliceDb.doc(`users/${ALICE_UID}/ott_movies/ott_mov_1`);
  await assertSucceeds(movieRef.set(validOttMoviePayload(ALICE_UID, "ott_mov_1")));
  await assertSucceeds(
    movieRef.update({
      premiereStageIndex: 4,
      productionStatus: "IN_PRODUCTION",
      rightsVerified: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/ott_movies/ott_mov_1`).get());

  const seriesRef = aliceDb.doc(`users/${ALICE_UID}/ott_series/ott_ser_1`);
  await assertSucceeds(seriesRef.set(validOttSeriesPayload(ALICE_UID, "ott_ser_1")));
  await assertSucceeds(
    seriesRef.update({
      releaseTimezone: "UTC",
      dailyReleaseTimeLocal: "21:30",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/ott_series/ott_ser_1`).get());

  const calRef = aliceDb.doc(`users/${ALICE_UID}/ott_release_calendar/cal_1`);
  await assertSucceeds(calRef.set(validOttCalendarPayload(ALICE_UID, "cal_1")));
  await assertSucceeds(
    calRef.update({
      status: "DELAYED",
      ownerApproved: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/ott_release_calendar/cal_1`).get());

  const rightsRef = aliceDb.doc(`users/${ALICE_UID}/ott_content_rights/rgt_1`);
  await assertSucceeds(rightsRef.set(validOttContentRightsPayload(ALICE_UID, "rgt_1")));
  await assertSucceeds(
    rightsRef.update({
      copyrightVerified: true,
      ownerSignedOff: true,
      status: "VERIFIED_ORIGINAL",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/ott_content_rights/rgt_1`).get());

  const wlRef = aliceDb.doc(`users/${ALICE_UID}/ott_watchlists/wl_1`);
  await assertSucceeds(wlRef.set(validOttWatchlistPayload(ALICE_UID, "wl_1")));
  await assertSucceeds(wlRef.update({ notifyNewEpisodes: false, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/ott_watchlists/wl_1`).delete());
  await assertSucceeds(wlRef.delete());

  const auditRef = aliceDb.doc(`users/${ALICE_UID}/ott_audit_logs/aud_1`);
  await assertSucceeds(auditRef.set(validOttAuditLogPayload(ALICE_UID, "aud_1")));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/ott_audit_logs/aud_1`).get());
});

test("Phase 40 PaAbXstreem Security Guardrails: blocks false liveStreamAvailable, premiere stage overflow, ghost fields, rights/movie deletion, and audit log tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/ott_movies/ott_mov_fake_live`).set(
      validOttMoviePayload(ALICE_UID, "ott_mov_fake_live", { liveStreamAvailable: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/ott_movies/ott_mov_stage_11`).set(
      validOttMoviePayload(ALICE_UID, "ott_mov_stage_11", { premiereStageIndex: 11 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/ott_series/ott_ser_ghost`).set(
      validOttSeriesPayload(ALICE_UID, "ott_ser_ghost", { rawPaymentSecret: "blocked" })
    )
  );

  const movieRef = aliceDb.doc(`users/${ALICE_UID}/ott_movies/ott_mov_no_del`);
  await assertSucceeds(movieRef.set(validOttMoviePayload(ALICE_UID, "ott_mov_no_del")));
  await assertFails(movieRef.delete());

  const rightsRef = aliceDb.doc(`users/${ALICE_UID}/ott_content_rights/rgt_no_del`);
  await assertSucceeds(rightsRef.set(validOttContentRightsPayload(ALICE_UID, "rgt_no_del")));
  await assertFails(rightsRef.delete());

  const auditRef = aliceDb.doc(`users/${ALICE_UID}/ott_audit_logs/aud_immut`);
  await assertSucceeds(auditRef.set(validOttAuditLogPayload(ALICE_UID, "aud_immut")));
  await assertFails(auditRef.update({ summary: "tampered" }));
  await assertFails(auditRef.delete());
});

// ==================== PHASE 41 EMPIRE OS RULES TESTS ====================

function validEmpireSubCeoPayload(uid, subCeoCode, overrides = {}) {
  return {
    userId: uid,
    subCeoCode,
    displayTitle: "Production CEO",
    operationalStatus: "ACTIVE_SUPERVISED",
    delegatedTasksCount: 1,
    lastDirectiveSummary: "Develop original sci-fi micro drama slate.",
    requiresExternalBackendForLive: true,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validEmpireDailyCyclePayload(uid, cycleId, overrides = {}) {
  const ts = validTimestamp();
  return {
    userId: uid,
    cycleId,
    cycleTitle: "Surya Nagari: Rise of the AI Age",
    contentFormatCode: "MICRO_DRAMA",
    primaryLanguageCode: "hi",
    stepsCompletedLocal: 6,
    stepsBlockedOwnerOrExternal: 4,
    overallStatus: "COMPLETED_LOCAL_WITH_GATES",
    executiveSummary: "6 local steps completed, 4 honestly gated by Quality/Owner/External Infra.",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validEmpireOwnerGatePayload(uid, gateId, overrides = {}) {
  return {
    userId: uid,
    gateId,
    authorityDomain: "LARGE_SPENDING",
    requestedBySubCeoCode: "TECHNOLOGY_CEO",
    title: "Provision GPU Render Farm",
    justification: "Requires Bikash Kumar Naik spending authorization.",
    estimatedFinancialImpactUsd: 500.0,
    status: "PENDING_OWNER_APPROVAL",
    createdAt: validTimestamp(),
    ...overrides,
  };
}

function validEmpireGovernancePayload(uid, configId, overrides = {}) {
  return {
    userId: uid,
    configId,
    ownerName: "Bikash Kumar Naik",
    empireMode: "SUPERVISED_EMPIRE",
    empireEmergencyStop: false,
    autonomousLoopPaused: false,
    externalActionsLocked: true,
    financialSpendingLocked: true,
    dailyAutoBudgetCapUsd: 0.0,
    totalCyclesExecuted: 1,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

test("Phase 41 Empire OS: Unauthenticated user is blocked from all 4 Empire OS collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["empire_sub_ceos", "PRODUCTION_CEO", validEmpireSubCeoPayload(ALICE_UID, "PRODUCTION_CEO")],
    ["empire_daily_cycles", "cyc41_unauth", validEmpireDailyCyclePayload(ALICE_UID, "cyc41_unauth")],
    ["empire_owner_gates", "gate41_unauth", validEmpireOwnerGatePayload(ALICE_UID, "gate41_unauth")],
    ["empire_governance", "empire41_primary_governance", validEmpireGovernancePayload(ALICE_UID, "empire41_primary_governance")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 41 Empire OS: Owner CRUD works across all 4 Empire OS collections; Bob is strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const ceoRef = aliceDb.doc(`users/${ALICE_UID}/empire_sub_ceos/PRODUCTION_CEO`);
  await assertSucceeds(ceoRef.set(validEmpireSubCeoPayload(ALICE_UID, "PRODUCTION_CEO")));
  await assertSucceeds(ceoRef.update({ delegatedTasksCount: 2, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/empire_sub_ceos/PRODUCTION_CEO`).get());

  const cycRef = aliceDb.doc(`users/${ALICE_UID}/empire_daily_cycles/cyc41_1`);
  await assertSucceeds(cycRef.set(validEmpireDailyCyclePayload(ALICE_UID, "cyc41_1")));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/empire_daily_cycles/cyc41_1`).get());

  const gateRef = aliceDb.doc(`users/${ALICE_UID}/empire_owner_gates/gate41_1`);
  await assertSucceeds(gateRef.set(validEmpireOwnerGatePayload(ALICE_UID, "gate41_1")));
  await assertSucceeds(gateRef.update({ status: "APPROVED_BY_OWNER" }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/empire_owner_gates/gate41_1`).get());

  const govRef = aliceDb.doc(`users/${ALICE_UID}/empire_governance/empire41_primary_governance`);
  await assertSucceeds(govRef.set(validEmpireGovernancePayload(ALICE_UID, "empire41_primary_governance")));
  await assertSucceeds(govRef.update({ empireEmergencyStop: true, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/empire_governance/empire41_primary_governance`).get());
});

test("Phase 41 Empire OS Security Guardrails: blocks pre-approved Owner gate bypass, step overflow >10, ghost fields, and audit/governance deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Pre-approved Owner gate on create MUST fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/empire_owner_gates/gate41_preapproved`).set(
      validEmpireOwnerGatePayload(ALICE_UID, "gate41_preapproved", { status: "APPROVED_BY_OWNER" })
    )
  );
  // Daily cycle step sum > 10 MUST fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/empire_daily_cycles/cyc41_overflow`).set(
      validEmpireDailyCyclePayload(ALICE_UID, "cyc41_overflow", { stepsCompletedLocal: 8, stepsBlockedOwnerOrExternal: 5 })
    )
  );
  // Ghost field injection MUST fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/empire_governance/empire41_ghost`).set(
      validEmpireGovernancePayload(ALICE_UID, "empire41_ghost", { rawStripeSecretKey: "blocked" })
    )
  );

  // Deletions of audit/governance records MUST fail
  const gateRef = aliceDb.doc(`users/${ALICE_UID}/empire_owner_gates/gate41_immut`);
  await assertSucceeds(gateRef.set(validEmpireOwnerGatePayload(ALICE_UID, "gate41_immut")));
  await assertFails(gateRef.delete());

  const cycRef = aliceDb.doc(`users/${ALICE_UID}/empire_daily_cycles/cyc41_immut`);
  await assertSucceeds(cycRef.set(validEmpireDailyCyclePayload(ALICE_UID, "cyc41_immut")));
  await assertFails(cycRef.delete());
});

// ==================== PHASE 42 SUPREME AUTONOMOUS AI CEO RULES TESTS ====================

function validSupremeCeoStatePayload(uid, configId, overrides = {}) {
  return {
    userId: uid,
    configId,
    ownerName: "Bikash Kumar Naik",
    level1RoutineAutonomyEnabled: true,
    level2LimitedBusinessEnabled: false,
    monthlySpendingLimitInr: 0.0,
    verifiedActualExpensesInr: 0.0,
    verifiedActualRevenueInr: 0.0,
    operationsPaused: false,
    emergencyStopAllActive: false,
    currentStableVersionTag: "v42.0-stable-baseline",
    totalAutonomousCyclesRun: 1,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validSupremeCeoApprovalPayload(uid, approvalId, overrides = {}) {
  return {
    userId: uid,
    approvalId,
    triggerType: "UNBUDGETED_SPENDING",
    title: "Request Paid GPU Cluster",
    hindiSimpleExplanation: "तय बजट सीमा से बाहर खर्च मालिक की मंजूरी के बिना नहीं होगा।",
    riskLevel: "CRITICAL",
    estimatedCostInr: 25000.0,
    status: "PENDING_OWNER_APPROVAL",
    createdAt: validTimestamp(),
    ...overrides,
  };
}

function validSupremeCeoAuditLogPayload(uid, auditId, overrides = {}) {
  return {
    userId: uid,
    auditId,
    actor: "SUPREME_AI_CEO",
    category: "AUTONOMY",
    summaryEnglish: "Completed autonomous self-managing cycle #1.",
    summaryHindi: "स्वचालित AI CEO चक्र #1 पूरा हुआ।",
    severity: "INFO",
    createdAt: validTimestamp(),
    ...overrides,
  };
}

test("Phase 42 Supreme AI CEO: Unauthenticated user is blocked from all 3 Phase 42 collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["supreme_ceo_state", "supreme_ceo_42_primary", validSupremeCeoStatePayload(ALICE_UID, "supreme_ceo_42_primary")],
    ["supreme_ceo_approvals", "l3_unauth", validSupremeCeoApprovalPayload(ALICE_UID, "l3_unauth")],
    ["supreme_ceo_audit_logs", "aud42_unauth", validSupremeCeoAuditLogPayload(ALICE_UID, "aud42_unauth")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 42 Supreme AI CEO: Owner CRUD works across all 3 collections; Bob is strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const stateRef = aliceDb.doc(`users/${ALICE_UID}/supreme_ceo_state/supreme_ceo_42_primary`);
  await assertSucceeds(stateRef.set(validSupremeCeoStatePayload(ALICE_UID, "supreme_ceo_42_primary")));
  await assertSucceeds(stateRef.update({ monthlySpendingLimitInr: 5000.0, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/supreme_ceo_state/supreme_ceo_42_primary`).get());

  const apprRef = aliceDb.doc(`users/${ALICE_UID}/supreme_ceo_approvals/l3_valid_1`);
  await assertSucceeds(apprRef.set(validSupremeCeoApprovalPayload(ALICE_UID, "l3_valid_1")));
  await assertSucceeds(apprRef.update({ status: "APPROVED_BY_OWNER" }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/supreme_ceo_approvals/l3_valid_1`).get());

  const auditRef = aliceDb.doc(`users/${ALICE_UID}/supreme_ceo_audit_logs/aud42_1`);
  await assertSucceeds(auditRef.set(validSupremeCeoAuditLogPayload(ALICE_UID, "aud42_1")));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/supreme_ceo_audit_logs/aud42_1`).get());
});

test("Phase 42 Supreme AI CEO Security Guardrails: blocks pre-approved Level 3 bypass, negative spend, ghost fields, and audit/state mutation or deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/supreme_ceo_approvals/l3_preapproved`).set(
      validSupremeCeoApprovalPayload(ALICE_UID, "l3_preapproved", { status: "APPROVED_BY_OWNER" })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/supreme_ceo_state/state_neg`).set(
      validSupremeCeoStatePayload(ALICE_UID, "state_neg", { monthlySpendingLimitInr: -100 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/supreme_ceo_state/state_ghost`).set(
      validSupremeCeoStatePayload(ALICE_UID, "state_ghost", { rawBankPassword: "blocked" })
    )
  );
  const auditRef = aliceDb.doc(`users/${ALICE_UID}/supreme_ceo_audit_logs/aud42_immut`);
  await assertSucceeds(auditRef.set(validSupremeCeoAuditLogPayload(ALICE_UID, "aud42_immut")));
  await assertFails(auditRef.update({ summaryEnglish: "Tampered" }));
  await assertFails(auditRef.delete());

  const apprRef = aliceDb.doc(`users/${ALICE_UID}/supreme_ceo_approvals/l3_immut`);
  await assertSucceeds(apprRef.set(validSupremeCeoApprovalPayload(ALICE_UID, "l3_immut")));
  await assertFails(apprRef.delete());
});

// ==================== PHASE 43 PAABXSTREEM SERIAL TV NETWORK RULES TESTS ====================

function validSerialNetworkShowPayload(uid, serialId, overrides = {}) {
  return {
    userId: uid,
    serialId,
    title: "Surya Gharana",
    genre: "Family Drama",
    primaryLanguageCode: "hi",
    targetEpisodeCount: 1000,
    episodesCreatedCount: 5,
    verifiedBufferCount: 3,
    isOriginalOrLicensed: true,
    isOwnerApprovedBackup: false,
    operationalStatus: "ACTIVE_PRODUCTION",
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validSerialNetworkSchedulePayload(uid, slotId, overrides = {}) {
  return {
    userId: uid,
    slotId,
    broadcastDateIst: "2026-12-06",
    slotIndex: 0,
    timezoneId: "Asia/Kolkata",
    startTimeIst: "06:00",
    endTimeIst: "06:10",
    serialId: "ser43_family_01",
    episodeNumber: 1,
    slotStatus: "LIVE_NOW",
    isBackupSubstituted: false,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validSerialNetworkControlPayload(uid, configId, overrides = {}) {
  return {
    userId: uid,
    configId,
    ownerName: "Bikash Kumar Naik",
    defaultTimezone: "Asia/Kolkata",
    fullAutonomousModeEnabled: true,
    publishingPaused: false,
    emergencyStopActive: false,
    monthlyExpenseLimitInr: 0.0,
    verifiedRevenueInr: 0.0,
    currentLiveSlotIndex: 0,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

test("Phase 43 Serial TV Network: Unauthenticated user is blocked from all 3 Phase 43 collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["serial_network_shows", "ser43_unauth", validSerialNetworkShowPayload(ALICE_UID, "ser43_unauth")],
    ["serial_network_schedule", "slot43_unauth", validSerialNetworkSchedulePayload(ALICE_UID, "slot43_unauth")],
    ["serial_network_control", "serial_tv_43_primary", validSerialNetworkControlPayload(ALICE_UID, "serial_tv_43_primary")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 43 Serial TV Network: Owner CRUD works across all 3 collections; Bob is strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const showRef = aliceDb.doc(`users/${ALICE_UID}/serial_network_shows/ser43_family_01`);
  await assertSucceeds(showRef.set(validSerialNetworkShowPayload(ALICE_UID, "ser43_family_01")));
  await assertSucceeds(showRef.update({ episodesCreatedCount: 1000, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/serial_network_shows/ser43_family_01`).get());

  const slotRef = aliceDb.doc(`users/${ALICE_UID}/serial_network_schedule/slot_20261206_000`);
  await assertSucceeds(slotRef.set(validSerialNetworkSchedulePayload(ALICE_UID, "slot_20261206_000")));
  await assertSucceeds(slotRef.update({ slotStatus: "AIRED", updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/serial_network_schedule/slot_20261206_000`).get());

  const ctrlRef = aliceDb.doc(`users/${ALICE_UID}/serial_network_control/serial_tv_43_primary`);
  await assertSucceeds(ctrlRef.set(validSerialNetworkControlPayload(ALICE_UID, "serial_tv_43_primary")));
  await assertSucceeds(ctrlRef.update({ monthlyExpenseLimitInr: 10000.0, currentLiveSlotIndex: 1, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/serial_network_control/serial_tv_43_primary`).get());
});

test("Phase 43 Serial TV Network Security Guardrails: blocks unlicensed serials, >1000 episodes, invalid IST slotIndex >143, negative budget, ghost fields, and deletions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Block unlicensed/pirated serial
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/serial_network_shows/ser43_pirated`).set(
      validSerialNetworkShowPayload(ALICE_UID, "ser43_pirated", { isOriginalOrLicensed: false })
    )
  );
  // Block > 1000 episodes
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/serial_network_shows/ser43_overflow`).set(
      validSerialNetworkShowPayload(ALICE_UID, "ser43_overflow", { targetEpisodeCount: 1001 })
    )
  );
  // Block IST slotIndex > 143
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/serial_network_schedule/slot_overflow`).set(
      validSerialNetworkSchedulePayload(ALICE_UID, "slot_overflow", { slotIndex: 144 })
    )
  );
  // Block negative monthly expense cap
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/serial_network_control/ctrl_neg`).set(
      validSerialNetworkControlPayload(ALICE_UID, "ctrl_neg", { monthlyExpenseLimitInr: -50 })
    )
  );
  // Block ghost field injection
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/serial_network_control/ctrl_ghost`).set(
      validSerialNetworkControlPayload(ALICE_UID, "ctrl_ghost", { rawCdnSecretKey: "blocked" })
    )
  );
  // Block deletion of shows, schedule, and control
  const showRef = aliceDb.doc(`users/${ALICE_UID}/serial_network_shows/ser43_immut`);
  await assertSucceeds(showRef.set(validSerialNetworkShowPayload(ALICE_UID, "ser43_immut")));
  await assertFails(showRef.delete());

  const slotRef = aliceDb.doc(`users/${ALICE_UID}/serial_network_schedule/slot_immut`);
  await assertSucceeds(slotRef.set(validSerialNetworkSchedulePayload(ALICE_UID, "slot_immut")));
  await assertFails(slotRef.delete());

  const ctrlRef = aliceDb.doc(`users/${ALICE_UID}/serial_network_control/ctrl_immut`);
  await assertSucceeds(ctrlRef.set(validSerialNetworkControlPayload(ALICE_UID, "ctrl_immut")));
  await assertFails(ctrlRef.delete());
});

// ==================== PHASE 45 FREE GPU & GRANTS SECURITY RULES TESTS ====================

function validGpuGrantOpportunityPayload(uid, opportunityId, overrides = {}) {
  return {
    userId: uid,
    opportunityId,
    programCode: "GOOGLE_COLAB_FREE",
    providerName: "Google Colab",
    zeroCostTier: 1,
    honestStatus: "FOUND",
    isEligibilityVerified: false,
    verifiedApprovedCreditUsd: 0.0,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validGpuCostControlPayload(uid, configId, overrides = {}) {
  return {
    userId: uid,
    configId,
    ownerName: "Bikash Kumar Naik",
    officialContactEmail: "partnership.bikashaistudio@gmail.com",
    zeroCostFirstEnforced: true,
    paidGpuActivationLocked: true,
    emergencyStopActive: false,
    verifiedApprovedCreditsUsd: 0.0,
    verifiedMonthlyInfraCostInr: 0.0,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

test("Phase 45 GPU & Grants: Unauthenticated user is blocked from gpu_grant_opportunities and gpu_cost_control", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["gpu_grant_opportunities", "gpu45_unauth", validGpuGrantOpportunityPayload(ALICE_UID, "gpu45_unauth")],
    ["gpu_cost_control", "gpu_cost_45_primary", validGpuCostControlPayload(ALICE_UID, "gpu_cost_45_primary")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 45 GPU & Grants: Owner CRUD works; Bob is isolated; negative credits, invalid tier, ghost fields, and deletions are blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const opRef = aliceDb.doc(`users/${ALICE_UID}/gpu_grant_opportunities/gpu45_colab`);
  await assertSucceeds(opRef.set(validGpuGrantOpportunityPayload(ALICE_UID, "gpu45_colab")));
  await assertSucceeds(opRef.update({ honestStatus: "ELIGIBLE", isEligibilityVerified: true, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/gpu_grant_opportunities/gpu45_colab`).get());
  await assertFails(opRef.delete());

  const ctrlRef = aliceDb.doc(`users/${ALICE_UID}/gpu_cost_control/gpu_cost_45_primary`);
  await assertSucceeds(ctrlRef.set(validGpuCostControlPayload(ALICE_UID, "gpu_cost_45_primary")));
  await assertSucceeds(ctrlRef.update({ emergencyStopActive: true, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/gpu_cost_control/gpu_cost_45_primary`).get());
  await assertFails(ctrlRef.delete());

  // Security guardrails
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/gpu_grant_opportunities/gpu45_bad_tier`).set(
      validGpuGrantOpportunityPayload(ALICE_UID, "gpu45_bad_tier", { zeroCostTier: 9 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/gpu_grant_opportunities/gpu45_neg_credit`).set(
      validGpuGrantOpportunityPayload(ALICE_UID, "gpu45_neg_credit", { verifiedApprovedCreditUsd: -50 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/gpu_cost_control/gpu45_ghost`).set(
      validGpuCostControlPayload(ALICE_UID, "gpu45_ghost", { rawCloudApiKey: "blocked" })
    )
  );
});

// ==================== PHASES 46-47 FINANCE CEO & ACCOUNTING SECURITY RULES TESTS ====================

function validFinanceGatewayPayload(uid, gatewayId, overrides = {}) {
  return {
    userId: uid,
    gatewayId,
    providerName: "Razorpay",
    mode: "SANDBOX",
    honestStatus: "PAYMENT_GATEWAY_NOT_CONNECTED",
    merchantKycStatus: "NOT_STARTED",
    productionApprovedByOwner: false,
    hasBankingCredentialsStored: false,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validFinanceLedgerPayload(uid, entryId, overrides = {}) {
  return {
    userId: uid,
    entryId,
    idempotencyKey: `idem_${entryId}`,
    ledgerType: "INCOME",
    revenueOrExpenseChannel: "MONTHLY_SUBSCRIPTION",
    gatewayId: "razorpay",
    grossAmountInr: 199.0,
    netAmountInr: 194.3,
    settlementStatus: "PENDING_SETTLEMENT",
    isSandboxOrSimulated: true,
    isVerifiedActual: false,
    createdAt: validTimestamp(),
    ...overrides,
  };
}

function validFinanceControlPayload(uid, configId, overrides = {}) {
  return {
    userId: uid,
    configId,
    ownerName: "Bikash Kumar Naik",
    monthlyBudgetLimitInr: 0.0,
    emergencyPaymentStopActive: false,
    nonEssentialSpendingPaused: true,
    verifiedActualRevenueInr: 0.0,
    verifiedActualExpensesInr: 0.0,
    projectedMonthlyRevenueInr: 0.0,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validFinanceAuditLogPayload(uid, auditId, overrides = {}) {
  return {
    userId: uid,
    auditId,
    actor: "AI_FINANCE_CEO",
    category: "PAYMENT_SANDBOX",
    summary: "Verified sandbox Razorpay HMAC-SHA256 webhook signature.",
    severity: "INFO",
    createdAt: validTimestamp(),
    ...overrides,
  };
}

test("Phases 46-47 Finance CEO: Unauthenticated user is blocked from all 4 Finance collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["finance_gateways", "razorpay", validFinanceGatewayPayload(ALICE_UID, "razorpay")],
    ["finance_ledger", "led47_unauth", validFinanceLedgerPayload(ALICE_UID, "led47_unauth")],
    ["finance_control", "finance_ceo_47_primary", validFinanceControlPayload(ALICE_UID, "finance_ceo_47_primary")],
    ["finance_audit_logs", "aud47_unauth", validFinanceAuditLogPayload(ALICE_UID, "aud47_unauth")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phases 46-47 Finance CEO: Owner CRUD works across all 4 collections; Bob is strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const gwRef = aliceDb.doc(`users/${ALICE_UID}/finance_gateways/razorpay`);
  await assertSucceeds(gwRef.set(validFinanceGatewayPayload(ALICE_UID, "razorpay")));
  await assertSucceeds(gwRef.update({ honestStatus: "SANDBOX_VERIFIED", updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/finance_gateways/razorpay`).get());

  const ledRef = aliceDb.doc(`users/${ALICE_UID}/finance_ledger/led47_sandbox_1`);
  await assertSucceeds(ledRef.set(validFinanceLedgerPayload(ALICE_UID, "led47_sandbox_1")));
  await assertSucceeds(ledRef.update({ settlementStatus: "SETTLED_SANDBOX" }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/finance_ledger/led47_sandbox_1`).get());

  const ctrlRef = aliceDb.doc(`users/${ALICE_UID}/finance_control/finance_ceo_47_primary`);
  await assertSucceeds(ctrlRef.set(validFinanceControlPayload(ALICE_UID, "finance_ceo_47_primary")));
  await assertSucceeds(ctrlRef.update({ monthlyBudgetLimitInr: 2500.0, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/finance_control/finance_ceo_47_primary`).get());

  const auditRef = aliceDb.doc(`users/${ALICE_UID}/finance_audit_logs/aud47_1`);
  await assertSucceeds(auditRef.set(validFinanceAuditLogPayload(ALICE_UID, "aud47_1")));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/finance_audit_logs/aud47_1`).get());
});

test("Phases 46-47 Finance Security Guardrails: blocks banking creds, pre-approved live gateway, sandbox-as-verified fraud, negative amounts, audit tampering, and deletions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Block banking credential storage
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/finance_gateways/gw_creds`).set(
      validFinanceGatewayPayload(ALICE_UID, "gw_creds", { hasBankingCredentialsStored: true })
    )
  );
  // Block pre-approved production gateway on create
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/finance_gateways/gw_preprod`).set(
      validFinanceGatewayPayload(ALICE_UID, "gw_preprod", { productionApprovedByOwner: true })
    )
  );
  // Block marking a sandbox transaction as verified actual revenue
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/finance_ledger/led_fake_actual`).set(
      validFinanceLedgerPayload(ALICE_UID, "led_fake_actual", { isSandboxOrSimulated: true, isVerifiedActual: true })
    )
  );
  // Block negative ledger amount
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/finance_ledger/led_neg`).set(
      validFinanceLedgerPayload(ALICE_UID, "led_neg", { grossAmountInr: -100 })
    )
  );
  // Block ghost field (e.g. bank password or UPI PIN)
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/finance_control/ctrl_pin`).set(
      validFinanceControlPayload(ALICE_UID, "ctrl_pin", { upiPin: "123456" })
    )
  );
  // Immutable audit log
  const auditRef = aliceDb.doc(`users/${ALICE_UID}/finance_audit_logs/aud47_immut`);
  await assertSucceeds(auditRef.set(validFinanceAuditLogPayload(ALICE_UID, "aud47_immut")));
  await assertFails(auditRef.update({ summary: "tampered" }));
  await assertFails(auditRef.delete());

  // Ledger deletion blocked
  const ledRef = aliceDb.doc(`users/${ALICE_UID}/finance_ledger/led47_immut`);
  await assertSucceeds(ledRef.set(validFinanceLedgerPayload(ALICE_UID, "led47_immut")));
  await assertFails(ledRef.delete());
});

// ==================== PHASE 48 ONE-CLICK AI COMPANY BRAIN SECURITY RULES TESTS ====================

function validBrainDepartmentPayload(uid, deptCode, overrides = {}) {
  return {
    userId: uid,
    deptCode,
    displayName: "AI CEO Command Department",
    permissionLevel: "LEVEL_2_CONTROLLED_EXECUTION",
    monthlyBudgetLimitInr: 0.0,
    honestStatus: "IMPLEMENTED",
    healthPercent: 95,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validBrainUpgradePayload(uid, upgradeId, overrides = {}) {
  return {
    userId: uid,
    upgradeId,
    title: "Automated Scene Continuity Validator Proposal",
    permissionLevel: "LEVEL_2_CONTROLLED_EXECUTION",
    stageCode: "ROLLBACK_READY",
    securityAuditPassed: true,
    dynamicCodeLoadingUsed: false,
    requiresOwnerApprovalForProd: true,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validBrainControlPayload(uid, configId, overrides = {}) {
  return {
    userId: uid,
    configId,
    ownerName: "Bikash Kumar Naik",
    level1AutonomousEnabled: true,
    level2ControlledExecutionEnabled: true,
    level3OwnerApprovalEnforced: true,
    emergencyStopActive: false,
    companyHealthScorePercent: 92,
    totalOneClickRuns: 1,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

test("Phase 48 AI Company Brain: Unauthenticated user is blocked from all 3 Brain collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["brain_departments", "AI_CEO", validBrainDepartmentPayload(ALICE_UID, "AI_CEO")],
    ["brain_upgrades", "upg48_unauth", validBrainUpgradePayload(ALICE_UID, "upg48_unauth")],
    ["brain_control", "company_brain_48_primary", validBrainControlPayload(ALICE_UID, "company_brain_48_primary")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 48 AI Company Brain: Owner CRUD works; Bob is isolated; DCL, Owner-Approval bypass, pre-approved CI/CD, and deletions are blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const deptRef = aliceDb.doc(`users/${ALICE_UID}/brain_departments/AI_CEO`);
  await assertSucceeds(deptRef.set(validBrainDepartmentPayload(ALICE_UID, "AI_CEO")));
  await assertSucceeds(deptRef.update({ honestStatus: "TESTED", healthPercent: 98, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/brain_departments/AI_CEO`).get());
  await assertFails(deptRef.delete());

  const upgRef = aliceDb.doc(`users/${ALICE_UID}/brain_upgrades/upg48_1`);
  await assertSucceeds(upgRef.set(validBrainUpgradePayload(ALICE_UID, "upg48_1")));
  await assertSucceeds(upgRef.update({ stageCode: "APPROVED_FOR_CI_CD", updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/brain_upgrades/upg48_1`).get());
  await assertFails(upgRef.delete());

  const ctrlRef = aliceDb.doc(`users/${ALICE_UID}/brain_control/company_brain_48_primary`);
  await assertSucceeds(ctrlRef.set(validBrainControlPayload(ALICE_UID, "company_brain_48_primary")));
  await assertSucceeds(ctrlRef.update({ emergencyStopActive: true, totalOneClickRuns: 2, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/brain_control/company_brain_48_primary`).get());
  await assertFails(ctrlRef.delete());

  // Security guardrails
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/brain_upgrades/upg_dcl`).set(
      validBrainUpgradePayload(ALICE_UID, "upg_dcl", { dynamicCodeLoadingUsed: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/brain_upgrades/upg_no_owner`).set(
      validBrainUpgradePayload(ALICE_UID, "upg_no_owner", { requiresOwnerApprovalForProd: false })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/brain_upgrades/upg_preapproved`).set(
      validBrainUpgradePayload(ALICE_UID, "upg_preapproved", { stageCode: "APPROVED_FOR_CI_CD" })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/brain_control/ctrl_no_l3`).set(
      validBrainControlPayload(ALICE_UID, "ctrl_no_l3", { level3OwnerApprovalEnforced: false })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/brain_control/ctrl_ghost`).set(
      validBrainControlPayload(ALICE_UID, "ctrl_ghost", { silentProdOverwrite: true })
    )
  );
});

// ==================== PHASE 49 GLOBAL PREMIERE & BIG-SCREEN SECURITY RULES TESTS ====================

function validGlobalPremierePlanPayload(uid, premiereId, overrides = {}) {
  return {
    userId: uid,
    premiereId,
    contentId: "ott_surya_putra",
    movieTitle: "Surya Putra: Dawn of Bharat",
    currentPipelineStageIndex: 7,
    rightsVerified: false,
    manifestAndPlaybackVerified: false,
    liveVerified: false,
    honestStatus: "CONFIGURATION_REQUIRED",
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validGlobalTerritoryPayload(uid, territoryId, overrides = {}) {
  return {
    userId: uid,
    territoryId,
    territoryCode: "IN",
    timezoneId: "Asia/Kolkata",
    regionalAgeRating: "U/A 13+",
    rightsVerified: false,
    distributionAllowed: false,
    honestStatus: "OWNER_APPROVAL_REQUIRED",
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validGlobalPremiereControlPayload(uid, configId, overrides = {}) {
  return {
    userId: uid,
    configId,
    ownerName: "Bikash Kumar Naik",
    defaultTimezone: "Asia/Kolkata",
    emergencyReleaseSuspensionActive: false,
    verifiedActualPremiereRevenueInr: 0.0,
    projectedPremiereRevenueInr: 125000.0,
    totalOneClickPremiereRuns: 1,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validGlobalPremiereAuditPayload(uid, auditId, overrides = {}) {
  return {
    userId: uid,
    auditId,
    actor: "GLOBAL_PREMIERE_CEO",
    category: "RIGHTS_GUARD",
    summary: "Blocked unlicensed distribution in US territory until Owner rights sign-off.",
    severity: "WARNING",
    createdAt: validTimestamp(),
    ...overrides,
  };
}

test("Phase 49 Global Premiere: Unauthenticated user is blocked from all 4 Global Premiere collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["global_premiere_plans", "prem49_unauth", validGlobalPremierePlanPayload(ALICE_UID, "prem49_unauth")],
    ["global_territory_releases", "terr_in", validGlobalTerritoryPayload(ALICE_UID, "terr_in")],
    ["global_premiere_control", "global_premiere_49_primary", validGlobalPremiereControlPayload(ALICE_UID, "global_premiere_49_primary")],
    ["global_premiere_audit_logs", "aud49_unauth", validGlobalPremiereAuditPayload(ALICE_UID, "aud49_unauth")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 49 Global Premiere: Owner CRUD works; Bob is strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const planRef = aliceDb.doc(`users/${ALICE_UID}/global_premiere_plans/prem49_1`);
  await assertSucceeds(planRef.set(validGlobalPremierePlanPayload(ALICE_UID, "prem49_1")));
  await assertSucceeds(
    planRef.update({
      currentPipelineStageIndex: 11,
      rightsVerified: true,
      manifestAndPlaybackVerified: true,
      liveVerified: true,
      honestStatus: "LIVE_AND_VERIFIED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/global_premiere_plans/prem49_1`).get());
  await assertFails(planRef.delete());

  const terrRef = aliceDb.doc(`users/${ALICE_UID}/global_territory_releases/terr_in`);
  await assertSucceeds(terrRef.set(validGlobalTerritoryPayload(ALICE_UID, "terr_in")));
  await assertSucceeds(
    terrRef.update({
      rightsVerified: true,
      distributionAllowed: true,
      honestStatus: "IMPLEMENTED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/global_territory_releases/terr_in`).get());
  await assertFails(terrRef.delete());

  const ctrlRef = aliceDb.doc(`users/${ALICE_UID}/global_premiere_control/global_premiere_49_primary`);
  await assertSucceeds(ctrlRef.set(validGlobalPremiereControlPayload(ALICE_UID, "global_premiere_49_primary")));
  await assertSucceeds(
    ctrlRef.update({
      emergencyReleaseSuspensionActive: true,
      totalOneClickPremiereRuns: 2,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/global_premiere_control/global_premiere_49_primary`).get());
  await assertFails(ctrlRef.delete());

  const auditRef = aliceDb.doc(`users/${ALICE_UID}/global_premiere_audit_logs/aud49_1`);
  await assertSucceeds(auditRef.set(validGlobalPremiereAuditPayload(ALICE_UID, "aud49_1")));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/global_premiere_audit_logs/aud49_1`).get());
});

test("Phase 49 Security Guardrails: blocks false liveVerified without manifest/rights, unlicensed territory distribution, negative revenue, ghost fields, and audit tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // 1. Block marking liveVerified=true when manifestAndPlaybackVerified is false
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/global_premiere_plans/prem_fake_live`).set(
      validGlobalPremierePlanPayload(ALICE_UID, "prem_fake_live", {
        rightsVerified: true,
        manifestAndPlaybackVerified: false,
        liveVerified: true,
        honestStatus: "LIVE_AND_VERIFIED",
      })
    )
  );
  // 2. Block honestStatus=LIVE_AND_VERIFIED when liveVerified is false
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/global_premiere_plans/prem_fake_status`).set(
      validGlobalPremierePlanPayload(ALICE_UID, "prem_fake_status", {
        liveVerified: false,
        honestStatus: "LIVE_AND_VERIFIED",
      })
    )
  );
  // 3. Block distributionAllowed=true when rightsVerified is false
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/global_territory_releases/terr_unlicensed`).set(
      validGlobalTerritoryPayload(ALICE_UID, "terr_unlicensed", {
        territoryCode: "US",
        rightsVerified: false,
        distributionAllowed: true,
      })
    )
  );
  // 4. Block negative revenue or ghost field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/global_premiere_control/ctrl_neg`).set(
      validGlobalPremiereControlPayload(ALICE_UID, "ctrl_neg", { verifiedActualPremiereRevenueInr: -50 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/global_premiere_control/ctrl_ghost`).set(
      validGlobalPremiereControlPayload(ALICE_UID, "ctrl_ghost", { rawCdnPrivateKey: "secret_blocked" })
    )
  );
  // 5. Block audit tampering or deletion
  const auditRef = aliceDb.doc(`users/${ALICE_UID}/global_premiere_audit_logs/aud49_immut`);
  await assertSucceeds(auditRef.set(validGlobalPremiereAuditPayload(ALICE_UID, "aud49_immut")));
  await assertFails(auditRef.update({ summary: "tampered" }));
  await assertFails(auditRef.delete());
});

// ==================== PHASE 50 GLOBAL INFRASTRUCTURE SECURITY RULES TESTS ====================

function validGlobalInfraResourcePayload(uid, resourceId, overrides = {}) {
  return {
    userId: uid,
    resourceId,
    providerCode: "CLOUDFLARE_R2_FREE",
    categoryCode: "OBJECT_STORAGE",
    providerName: "Cloudflare R2",
    isLimitedTrial: false,
    claimedPermanentFree: false,
    accountConnectionStatus: "NOT_CONNECTED",
    honestStatus: "FREE_TIER_AVAILABLE",
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validGlobalInfraTechModulePayload(uid, moduleId, overrides = {}) {
  return {
    userId: uid,
    moduleId,
    moduleCode: "BIKASH_CLOUD_MANAGER",
    displayName: "BIKASH CLOUD MANAGER",
    cleanRoomOriginal: true,
    unitTested: true,
    honestStatus: "IMPLEMENTED_AND_TESTED",
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validGlobalInfraControlPayload(uid, configId, overrides = {}) {
  return {
    userId: uid,
    configId,
    ownerName: "Bikash Kumar Naik",
    zeroCostFirstEnforced: true,
    globalMonthlyInfraLimitInr: 0,
    verifiedActualInfraSpendInr: 0,
    emergencyShutdownActive: false,
    hasBankingSecretsStored: false,
    totalOneClickInfraRuns: 1,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validGlobalInfraAuditPayload(uid, auditId, overrides = {}) {
  return {
    userId: uid,
    auditId,
    actor: "GLOBAL_INFRA_CEO_PHASE50",
    category: "DISCOVERY",
    summary: "14-Step Global OTT Infrastructure command verified under Zero-Cost-First policy.",
    severity: "INFO",
    createdAt: validTimestamp(),
    ...overrides,
  };
}

test("Phase 50 Global Infra: Unauthenticated user is blocked from all 4 Phase 50 collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["global_infra_resources", "res50_unauth", validGlobalInfraResourcePayload(ALICE_UID, "res50_unauth")],
    ["global_infra_tech_modules", "mod50_unauth", validGlobalInfraTechModulePayload(ALICE_UID, "mod50_unauth")],
    ["global_infra_control", "global_infra_50_primary", validGlobalInfraControlPayload(ALICE_UID, "global_infra_50_primary")],
    ["global_infra_audit_logs", "aud50_unauth", validGlobalInfraAuditPayload(ALICE_UID, "aud50_unauth")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 50 Global Infra: Owner CRUD works across all 4 collections; Bob is strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const resRef = aliceDb.doc(`users/${ALICE_UID}/global_infra_resources/res50_1`);
  await assertSucceeds(resRef.set(validGlobalInfraResourcePayload(ALICE_UID, "res50_1")));
  await assertSucceeds(
    resRef.update({
      honestStatus: "GRANT_APPLICATION_PREPARED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/global_infra_resources/res50_1`).get());
  await assertFails(resRef.delete());

  const modRef = aliceDb.doc(`users/${ALICE_UID}/global_infra_tech_modules/mod50_1`);
  await assertSucceeds(modRef.set(validGlobalInfraTechModulePayload(ALICE_UID, "mod50_1")));
  await assertSucceeds(
    modRef.update({
      unitTested: true,
      honestStatus: "IMPLEMENTED_AND_TESTED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/global_infra_tech_modules/mod50_1`).get());
  await assertFails(modRef.delete());

  const ctrlRef = aliceDb.doc(`users/${ALICE_UID}/global_infra_control/global_infra_50_primary`);
  await assertSucceeds(ctrlRef.set(validGlobalInfraControlPayload(ALICE_UID, "global_infra_50_primary")));
  await assertSucceeds(
    ctrlRef.update({
      emergencyShutdownActive: true,
      totalOneClickInfraRuns: 2,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/global_infra_control/global_infra_50_primary`).get());
  await assertFails(ctrlRef.delete());

  const auditRef = aliceDb.doc(`users/${ALICE_UID}/global_infra_audit_logs/aud50_1`);
  await assertSucceeds(auditRef.set(validGlobalInfraAuditPayload(ALICE_UID, "aud50_1")));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/global_infra_audit_logs/aud50_1`).get());
});

test("Phase 50 Security Guardrails: blocks claiming permanent free on trials, non-clean-room code, banking secrets, negative spend, ghost fields, and audit tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // 1. Block claiming permanent free infrastructure
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/global_infra_resources/res_fake_free`).set(
      validGlobalInfraResourcePayload(ALICE_UID, "res_fake_free", {
        isLimitedTrial: true,
        claimedPermanentFree: true,
      })
    )
  );
  // 2. Block non-clean-room tech module
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/global_infra_tech_modules/mod_stolen`).set(
      validGlobalInfraTechModulePayload(ALICE_UID, "mod_stolen", { cleanRoomOriginal: false })
    )
  );
  // 3. Block storing banking secrets
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/global_infra_control/ctrl_secrets`).set(
      validGlobalInfraControlPayload(ALICE_UID, "ctrl_secrets", { hasBankingSecretsStored: true })
    )
  );
  // 4. Block negative spend and ghost fields
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/global_infra_control/ctrl_neg`).set(
      validGlobalInfraControlPayload(ALICE_UID, "ctrl_neg", { verifiedActualInfraSpendInr: -10 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/global_infra_control/ctrl_ghost`).set(
      validGlobalInfraControlPayload(ALICE_UID, "ctrl_ghost", { rawAwsSecretKey: "AKIA_BLOCKED" })
    )
  );
  // 5. Block audit tampering or deletion
  const auditRef = aliceDb.doc(`users/${ALICE_UID}/global_infra_audit_logs/aud50_immut`);
  await assertSucceeds(auditRef.set(validGlobalInfraAuditPayload(ALICE_UID, "aud50_immut")));
  await assertFails(auditRef.update({ summary: "tampered" }));
  await assertFails(auditRef.delete());
});

// ==================== PHASE 51 LEGAL INTELLIGENCE & MAYAVI STUDIO SECURITY RULES TESTS ====================

function validMayavi51LegalPayload(uid, legalId, overrides = {}) {
  return {
    userId: uid,
    legalId,
    topicCode: "COPYRIGHT_IP_INDIA",
    domainCategory: "COPYRIGHT_IP",
    assignedAgentName: "BIKASH AI COPYRIGHT INTELLIGENCE",
    professionalLegalReviewRequired: true,
    impersonatesLicensedLawyerOrCourt: false,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validMayavi51CharacterPayload(uid, characterId, overrides = {}) {
  return {
    userId: uid,
    characterId,
    characterCode: "CHAR_VEER_ORIGINAL_AI",
    displayName: "Veer (Original AI Hero)",
    sourceType: "AI_GENERATED",
    isRealPersonLikeness: false,
    likenessConsentVerified: true,
    sensitiveAttributesInferred: false,
    revokedOrDeleted: false,
    honestStatus: "IMPLEMENTED_AND_TESTED",
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validMayavi51ControlPayload(uid, configId, overrides = {}) {
  return {
    userId: uid,
    configId,
    ownerName: "Bikash Kumar Naik",
    aiDisclosureEnforced: true,
    likenessConsentEnforced: true,
    copyrightRightsEnforced: true,
    emergencyShutdownActive: false,
    claimsExistingGoogle10PercentDeal: false,
    totalMasterTransformRuns: 1,
    totalAbuseReportsLogged: 0,
    totalDataDeletionsCompleted: 0,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validMayavi51AuditPayload(uid, auditId, overrides = {}) {
  return {
    userId: uid,
    auditId,
    actor: "MAYAVI_MASTER_51",
    category: "CHARACTER_REPLACE",
    summary: "Completed 14-Step Mayavi transformation on 30s Original Pilot with AI disclosure applied.",
    severity: "INFO",
    createdAt: validTimestamp(),
    ...overrides,
  };
}

test("Phase 51 Legal & Mayavi: Unauthenticated user is blocked from all 4 Phase 51 collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["mayavi51_legal_compliance", "leg51_unauth", validMayavi51LegalPayload(ALICE_UID, "leg51_unauth")],
    ["mayavi51_character_dna", "char51_unauth", validMayavi51CharacterPayload(ALICE_UID, "char51_unauth")],
    ["mayavi51_control", "legal_mayavi_51_primary", validMayavi51ControlPayload(ALICE_UID, "legal_mayavi_51_primary")],
    ["mayavi51_audit_logs", "aud51_unauth", validMayavi51AuditPayload(ALICE_UID, "aud51_unauth")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 51 Legal & Mayavi: Owner CRUD works across all 4 collections; Bob is strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const legRef = aliceDb.doc(`users/${ALICE_UID}/mayavi51_legal_compliance/leg51_1`);
  await assertSucceeds(legRef.set(validMayavi51LegalPayload(ALICE_UID, "leg51_1")));
  await assertSucceeds(legRef.update({ professionalLegalReviewRequired: true, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/mayavi51_legal_compliance/leg51_1`).get());
  await assertFails(legRef.delete());

  const charRef = aliceDb.doc(`users/${ALICE_UID}/mayavi51_character_dna/char51_1`);
  await assertSucceeds(charRef.set(validMayavi51CharacterPayload(ALICE_UID, "char51_1")));
  await assertSucceeds(charRef.update({ revokedOrDeleted: true, likenessConsentVerified: false, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/mayavi51_character_dna/char51_1`).get());
  await assertFails(charRef.delete());

  const ctrlRef = aliceDb.doc(`users/${ALICE_UID}/mayavi51_control/legal_mayavi_51_primary`);
  await assertSucceeds(ctrlRef.set(validMayavi51ControlPayload(ALICE_UID, "legal_mayavi_51_primary")));
  await assertSucceeds(ctrlRef.update({ emergencyShutdownActive: true, totalAbuseReportsLogged: 1, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/mayavi51_control/legal_mayavi_51_primary`).get());
  await assertFails(ctrlRef.delete());

  const auditRef = aliceDb.doc(`users/${ALICE_UID}/mayavi51_audit_logs/aud51_1`);
  await assertSucceeds(auditRef.set(validMayavi51AuditPayload(ALICE_UID, "aud51_1")));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/mayavi51_audit_logs/aud51_1`).get());
});

test("Phase 51 Security Guardrails: blocks lawyer impersonation, sensitive attribute inference, fake Google 10% deal, negative counters, ghost fields, and audit tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // 1. Block impersonating licensed advocate/court/judge
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi51_legal_compliance/leg_fake_judge`).set(
      validMayavi51LegalPayload(ALICE_UID, "leg_fake_judge", { impersonatesLicensedLawyerOrCourt: true })
    )
  );
  // 2. Block inferring sensitive personal attributes from photos
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi51_character_dna/char_sensitive`).set(
      validMayavi51CharacterPayload(ALICE_UID, "char_sensitive", { sensitiveAttributesInferred: true })
    )
  );
  // 3. Block falsely claiming existing Google 10% revenue-share agreement
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi51_control/ctrl_fake_google`).set(
      validMayavi51ControlPayload(ALICE_UID, "ctrl_fake_google", { claimsExistingGoogle10PercentDeal: true })
    )
  );
  // 4. Block negative counters and ghost fields
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi51_control/ctrl_neg`).set(
      validMayavi51ControlPayload(ALICE_UID, "ctrl_neg", { totalMasterTransformRuns: -1 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi51_control/ctrl_ghost`).set(
      validMayavi51ControlPayload(ALICE_UID, "ctrl_ghost", { rawBiometricTemplate: "FORBIDDEN" })
    )
  );
  // 5. Block audit tampering or deletion
  const auditRef = aliceDb.doc(`users/${ALICE_UID}/mayavi51_audit_logs/aud51_immut`);
  await assertSucceeds(auditRef.set(validMayavi51AuditPayload(ALICE_UID, "aud51_immut")));
  await assertFails(auditRef.update({ summary: "tampered" }));
  await assertFails(auditRef.delete());
});

// ======================== PHASE 52 ZERO-COST SUPREME GENIUS RULES TESTS ========================

function validZeroCost52ControlPayload(uid, configId, overrides = {}) {
  return {
    userId: uid,
    configId,
    ownerName: "Bikash Kumar Naik",
    officialBusinessEmail: "partnership.bikashaistudio@gmail.com",
    zeroCostFirstEnforced: true,
    paidSubscriptionLocked: true,
    gpuRentalLocked: true,
    paymentBypassBlocked: true,
    unauthorizedAccountUseBlocked: true,
    autoPauseOnQuotaLimitEnabled: true,
    emergencyShutdownActive: false,
    actualVerifiedCostInr: 0,
    estimatedMonthlyCostInr: 0,
    totalOneClickRuns: 1,
    totalProblemsSolved: 2,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validZeroCost52ProblemPayload(uid, problemId, overrides = {}) {
  return {
    userId: uid,
    problemId,
    problemCode: "PROB_VIDEO_GPU_COST",
    title: "High Cloud GPU Cost for 4K AI Video Generation",
    departmentCode: "DEPT_03_VIDEO_GEN",
    currentStepIndex: 12,
    failureRootCauseInvestigated: true,
    deploymentPolicyApproved: false,
    honestStatus: "GRANT_APPLICATION_PREPARED",
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validZeroCost52PartnerPayload(uid, partnerId, overrides = {}) {
  return {
    userId: uid,
    partnerId,
    partnerCode: "PART_01_GOOGLE",
    category: "GOOGLE",
    organizationName: "Google Cloud & Google for Startups",
    senderEmail: "partnership.bikashaistudio@gmail.com",
    fabricatedAgreement: false,
    unauthorizedContractOrEquityPromised: false,
    requiresOwnerApprovalToSign: true,
    honestStatus: "GRANT_APPLICATION_PREPARED",
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validZeroCost52AuditPayload(uid, auditId, overrides = {}) {
  return {
    userId: uid,
    auditId,
    actor: "ZERO_COST_GENIUS_PHASE52",
    category: "ONE_CLICK_MODE",
    summary: "Completed 13-Step One-Click Zero-Cost Autonomous Company Mode with INR 0.00 verified spend.",
    severity: "INFO",
    createdAt: validTimestamp(),
    ...overrides,
  };
}

test("Phase 52 Zero-Cost Genius: Unauthenticated user is blocked from all 4 Phase 52 collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["zerocost52_control", "zerocost_genius_52_primary", validZeroCost52ControlPayload(ALICE_UID, "zerocost_genius_52_primary")],
    ["zerocost52_problem_cases", "prob52_1", validZeroCost52ProblemPayload(ALICE_UID, "prob52_1")],
    ["zerocost52_partnerships", "part52_1", validZeroCost52PartnerPayload(ALICE_UID, "part52_1")],
    ["zerocost52_audit_logs", "aud52_1", validZeroCost52AuditPayload(ALICE_UID, "aud52_1")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("Phase 52 Zero-Cost Genius: Owner CRUD works across all 4 collections; Bob is strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const ctrlRef = aliceDb.doc(`users/${ALICE_UID}/zerocost52_control/zerocost_genius_52_primary`);
  await assertSucceeds(ctrlRef.set(validZeroCost52ControlPayload(ALICE_UID, "zerocost_genius_52_primary")));
  await assertSucceeds(ctrlRef.update({ totalOneClickRuns: 2, emergencyShutdownActive: true, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/zerocost52_control/zerocost_genius_52_primary`).get());
  await assertFails(ctrlRef.delete());

  const probRef = aliceDb.doc(`users/${ALICE_UID}/zerocost52_problem_cases/prob52_1`);
  await assertSucceeds(probRef.set(validZeroCost52ProblemPayload(ALICE_UID, "prob52_1")));
  await assertSucceeds(probRef.update({ honestStatus: "FREE_AND_VERIFIED", updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/zerocost52_problem_cases/prob52_1`).get());
  await assertFails(probRef.delete());

  const partRef = aliceDb.doc(`users/${ALICE_UID}/zerocost52_partnerships/part52_1`);
  await assertSucceeds(partRef.set(validZeroCost52PartnerPayload(ALICE_UID, "part52_1")));
  await assertSucceeds(partRef.update({ honestStatus: "WAITING_FOR_APPROVAL", updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/zerocost52_partnerships/part52_1`).get());
  await assertFails(partRef.delete());

  const auditRef = aliceDb.doc(`users/${ALICE_UID}/zerocost52_audit_logs/aud52_1`);
  await assertSucceeds(auditRef.set(validZeroCost52AuditPayload(ALICE_UID, "aud52_1")));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/zerocost52_audit_logs/aud52_1`).get());
});

test("Phase 52 Security Guardrails: blocks payment bypass, unauthorized accounts, fabricated deals, unauthorized equity, negative costs, ghost fields, and audit tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/zerocost52_control/ctrl_bypass`).set(
      validZeroCost52ControlPayload(ALICE_UID, "ctrl_bypass", { paymentBypassBlocked: false })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/zerocost52_control/ctrl_stolen`).set(
      validZeroCost52ControlPayload(ALICE_UID, "ctrl_stolen", { unauthorizedAccountUseBlocked: false })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/zerocost52_control/ctrl_neg`).set(
      validZeroCost52ControlPayload(ALICE_UID, "ctrl_neg", { actualVerifiedCostInr: -5 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/zerocost52_control/ctrl_ghost`).set(
      validZeroCost52ControlPayload(ALICE_UID, "ctrl_ghost", { leakedApiKey: "FORBIDDEN" })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/zerocost52_partnerships/part_fake`).set(
      validZeroCost52PartnerPayload(ALICE_UID, "part_fake", { fabricatedAgreement: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/zerocost52_partnerships/part_equity`).set(
      validZeroCost52PartnerPayload(ALICE_UID, "part_equity", { unauthorizedContractOrEquityPromised: true })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/zerocost52_partnerships/part_no_owner`).set(
      validZeroCost52PartnerPayload(ALICE_UID, "part_no_owner", { requiresOwnerApprovalToSign: false })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/zerocost52_problem_cases/prob_bad_step`).set(
      validZeroCost52ProblemPayload(ALICE_UID, "prob_bad_step", { currentStepIndex: 99 })
    )
  );
  const auditRef = aliceDb.doc(`users/${ALICE_UID}/zerocost52_audit_logs/aud52_immut`);
  await assertSucceeds(auditRef.set(validZeroCost52AuditPayload(ALICE_UID, "aud52_immut")));
  await assertFails(auditRef.update({ summary: "tampered" }));
  await assertFails(auditRef.delete());
});

// ==================== MAYAVI SUPREME INTELLIGENCE SECURITY RULES TESTS ====================

function validMayaviSupremeControlPayload(uid, configId, overrides = {}) {
  return {
    userId: uid,
    configId,
    ownerName: "Bikash Kumar Naik",
    officialPartnershipEmail: "partnership.bikashaistudio@gmail.com",
    autonomyMode: "SUPERVISED_AI",
    defaultMonthlyBudgetCapInr: 0.0,
    paidGpuHardLocked: true,
    autoEquityTransferBlocked: true,
    emergencyStopActive: false,
    totalUnifiedCommandsRun: 1,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validMayaviSharedMemoryPayload(uid, memoryId, overrides = {}) {
  return {
    userId: uid,
    memoryId,
    scopeType: "MOVIE_PRODUCTION",
    memoryKey: "movie_pilot_script",
    authorDepartmentCode: "DEPT_SC_03_STORY",
    title: "Original 3-Act Blueprint",
    contentSummary: "Stored in shared memory; real MP4 awaits external GPU adapter.",
    honestStatus: "IMPLEMENTED_AND_VERIFIED",
    version: 1,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validMayaviGpuJobPayload(uid, jobId, overrides = {}) {
  return {
    userId: uid,
    jobId,
    jobCode: "GPUQ_PILOT_01",
    workloadType: "SCENE_VIDEO_GEN",
    providerAdapterCode: "GOOGLE_COLAB_FREE",
    queueStatus: "PENDING",
    retryCount: 0,
    isPaidProvider: false,
    estimatedCostInr: 0.0,
    ownerPaidApprovalGranted: false,
    outputArtifactVerified: false,
    honestStatus: "PENDING_EXTERNAL_GPU_ADAPTER",
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validMayaviDigitalAgreementPayload(uid, agreementId, overrides = {}) {
  return {
    userId: uid,
    agreementId,
    agreementCode: "AGR_01_NDA",
    partnerName: "Global AI Partner",
    agreementType: "NDA",
    officialSenderEmail: "partnership.bikashaistudio@gmail.com",
    gmailOAuthStatus: "PENDING_OAUTH_CONNECTION",
    emailDeliveryStatus: "DRAFT_NOT_SENT",
    eSignatureProviderStatus: "PENDING_ESIGNATURE_PROVIDER",
    eSignatureWorkflowStatus: "DRAFT",
    includesEquityProposal: false,
    proposedEquityPercent: 0.0,
    legalAndCaReviewCompleted: false,
    ownerWrittenApprovalGranted: false,
    claimsUnlimitedFreeAccess: false,
    honestStatus: "DRAFT_PENDING_OWNER_AND_LEGAL_REVIEW",
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

test("MAYAVI Supreme Intelligence: Unauthenticated user is blocked from all 4 MAYAVI collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cases = [
    ["mayavi_supreme_control", "mayavi_supreme_primary", validMayaviSupremeControlPayload(ALICE_UID, "mayavi_supreme_primary")],
    ["mayavi_supercrew_memory", "mem_1", validMayaviSharedMemoryPayload(ALICE_UID, "mem_1")],
    ["mayavi_gpu_jobs", "gpuq_1", validMayaviGpuJobPayload(ALICE_UID, "gpuq_1")],
    ["mayavi_digital_agreements", "agr_1", validMayaviDigitalAgreementPayload(ALICE_UID, "agr_1")],
  ];
  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
  }
});

test("MAYAVI Supreme Intelligence: Owner CRUD works across all 4 collections; Bob is strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const ctrlRef = aliceDb.doc(`users/${ALICE_UID}/mayavi_supreme_control/mayavi_supreme_primary`);
  await assertSucceeds(ctrlRef.set(validMayaviSupremeControlPayload(ALICE_UID, "mayavi_supreme_primary")));
  await assertSucceeds(ctrlRef.update({ autonomyMode: "OWNER_APPROVED_AUTONOMOUS", updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/mayavi_supreme_control/mayavi_supreme_primary`).get());
  await assertFails(ctrlRef.delete());

  const memRef = aliceDb.doc(`users/${ALICE_UID}/mayavi_supercrew_memory/mem_1`);
  await assertSucceeds(memRef.set(validMayaviSharedMemoryPayload(ALICE_UID, "mem_1")));
  await assertSucceeds(memRef.update({ version: 2, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/mayavi_supercrew_memory/mem_1`).get());
  await assertFails(memRef.delete());

  const gpuRef = aliceDb.doc(`users/${ALICE_UID}/mayavi_gpu_jobs/gpuq_1`);
  await assertSucceeds(gpuRef.set(validMayaviGpuJobPayload(ALICE_UID, "gpuq_1")));
  await assertSucceeds(gpuRef.update({ queueStatus: "PAUSED", updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/mayavi_gpu_jobs/gpuq_1`).get());
  await assertFails(gpuRef.delete());

  const agrRef = aliceDb.doc(`users/${ALICE_UID}/mayavi_digital_agreements/agr_1`);
  await assertSucceeds(agrRef.set(validMayaviDigitalAgreementPayload(ALICE_UID, "agr_1")));
  await assertSucceeds(agrRef.update({ eSignatureWorkflowStatus: "READY_FOR_OWNER_REVIEW", updatedAt: new Date(Date.now() - 200) }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/mayavi_digital_agreements/agr_1`).get());
  await assertFails(agrRef.delete());
});

test("MAYAVI Supreme Security Guardrails: blocks unauthorized paid GPU run, >5% equity, fake Gmail sent, fake e-Sign execution, unlimited free access, and auto equity transfer", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Block enabling automatic equity transfer
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi_supreme_control/ctrl_auto_eq`).set(
      validMayaviSupremeControlPayload(ALICE_UID, "ctrl_auto_eq", { autoEquityTransferBlocked: false })
    )
  );
  // Block running unapproved paid GPU job
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi_gpu_jobs/gpuq_paid_bypass`).set(
      validMayaviGpuJobPayload(ALICE_UID, "gpuq_paid_bypass", {
        isPaidProvider: true,
        estimatedCostInr: 1500.0,
        ownerPaidApprovalGranted: false,
        queueStatus: "RUNNING",
      })
    )
  );
  // Block >5% equity proposal
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi_digital_agreements/agr_eq_over`).set(
      validMayaviDigitalAgreementPayload(ALICE_UID, "agr_eq_over", {
        agreementType: "STRATEGIC_BUSINESS",
        includesEquityProposal: true,
        proposedEquityPercent: 10.0,
      })
    )
  );
  // Block fake Gmail SENT without OAuth connected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi_digital_agreements/agr_fake_gmail`).set(
      validMayaviDigitalAgreementPayload(ALICE_UID, "agr_fake_gmail", {
        gmailOAuthStatus: "PENDING_OAUTH_CONNECTION",
        emailDeliveryStatus: "VERIFIED_SENT_VIA_GMAIL_API",
      })
    )
  );
  // Block fake e-Signature EXECUTED without provider connected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi_digital_agreements/agr_fake_esign`).set(
      validMayaviDigitalAgreementPayload(ALICE_UID, "agr_fake_esign", {
        eSignatureProviderStatus: "PENDING_ESIGNATURE_PROVIDER",
        eSignatureWorkflowStatus: "EXECUTED_VERIFIED",
      })
    )
  );
  // Block equity execution without Legal/CA review + Owner written approval
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi_digital_agreements/agr_eq_unapproved`).set(
      validMayaviDigitalAgreementPayload(ALICE_UID, "agr_eq_unapproved", {
        agreementType: "STRATEGIC_BUSINESS",
        includesEquityProposal: true,
        proposedEquityPercent: 5.0,
        eSignatureProviderStatus: "PROVIDER_CONNECTED",
        eSignatureWorkflowStatus: "EXECUTED_VERIFIED",
        legalAndCaReviewCompleted: false,
        ownerWrittenApprovalGranted: false,
      })
    )
  );
  // Block claimsUnlimitedFreeAccess == true
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mayavi_digital_agreements/agr_unlimited`).set(
      validMayaviDigitalAgreementPayload(ALICE_UID, "agr_unlimited", {
        claimsUnlimitedFreeAccess: true,
      })
    )
  );
});

// =========================================================================
// PHASE 23 / TIER 2: GENERATION JOBS QUEUE SECURITY RULES TESTS
// =========================================================================
function validTier2GenerationJobPayload(uid, projectId, jobId, overrides = {}) {
  return {
    jobId,
    userId: uid,
    projectId,
    tier: "TIER_2_CLOUD_GPU",
    taskType: "IMAGE",
    modelId: "flux_1_schnell",
    promptSummary: "Konark temple sunrise golden cinematic wide shot",
    status: "QUEUED",
    providerId: "hf_spaces_zerogpu",
    attempts: 0,
    outputSizeBytes: 0,
    estimatedCostInr: 0,
    actualCostInr: 0,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

test("Tier 2 generation_jobs: owner can create/update/read/delete valid job; cross-user and unauthenticated blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();

  const docPath = `users/${ALICE_UID}/projects/proj_adya_23/generation_jobs/job_flux_01`;
  const payload = validTier2GenerationJobPayload(ALICE_UID, "proj_adya_23", "job_flux_01");

  await assertSucceeds(aliceDb.doc(docPath).set(payload));
  await assertSucceeds(aliceDb.doc(docPath).get());
  await assertSucceeds(
    aliceDb.doc(docPath).update({
      status: "COMPLETED",
      attempts: 1,
      outputMimeType: "image/png",
      outputSizeBytes: 51200,
      outputSha256: "a".repeat(64),
      updatedAt: validTimestamp(),
    })
  );

  // Cross-user and unauthenticated reads/writes must be denied
  await assertFails(bobDb.doc(docPath).get());
  await assertFails(bobDb.doc(docPath).update({ status: "PAUSED", updatedAt: validTimestamp() }));
  await assertFails(anonDb.doc(docPath).get());
  await assertFails(anonDb.doc(docPath).set(payload));

  await assertSucceeds(aliceDb.doc(docPath).delete());
});

test("Tier 2 generation_jobs: rejects negative cost, invalid status/taskType, unknown keys, and mismatched IDs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const basePath = `users/${ALICE_UID}/projects/proj_adya_23/generation_jobs`;

  // Negative cost rejected
  await assertFails(
    aliceDb.doc(`${basePath}/job_neg_cost`).set(
      validTier2GenerationJobPayload(ALICE_UID, "proj_adya_23", "job_neg_cost", {
        actualCostInr: -5,
      })
    )
  );
  // Invalid status rejected
  await assertFails(
    aliceDb.doc(`${basePath}/job_bad_status`).set(
      validTier2GenerationJobPayload(ALICE_UID, "proj_adya_23", "job_bad_status", {
        status: "FAKE_LIVE_VERIFIED",
      })
    )
  );
  // Unknown extra field rejected
  await assertFails(
    aliceDb.doc(`${basePath}/job_extra_key`).set(
      validTier2GenerationJobPayload(ALICE_UID, "proj_adya_23", "job_extra_key", {
        rawBearerSecret: "must_never_be_stored",
      })
    )
  );
  // Mismatched projectId rejected
  await assertFails(
    aliceDb.doc(`${basePath}/job_wrong_proj`).set(
      validTier2GenerationJobPayload(ALICE_UID, "different_project", "job_wrong_proj")
    )
  );
  // Immutable userId / jobId cannot be mutated on update
  await assertSucceeds(
    aliceDb.doc(`${basePath}/job_immut_01`).set(
      validTier2GenerationJobPayload(ALICE_UID, "proj_adya_23", "job_immut_01")
    )
  );
  await assertFails(
    aliceDb.doc(`${basePath}/job_immut_01`).update({
      jobId: "job_hijacked_99",
      updatedAt: validTimestamp(),
    })
  );
});

// =========================================================================
// TIER 3.1: CENTRAL AI COMPANY BRAIN SECURITY RULES TESTS
// =========================================================================
function validTier31MemoryPayload(uid, projectId, memoryId, overrides = {}) {
  return {
    memoryId,
    userId: uid,
    projectId,
    memoryCategory: "STORY_SCREENPLAY",
    memoryKey: "approved_story_blueprint",
    ownerDepartment: "STORY_SCREENPLAY",
    allowedDepartmentsCsv: "*",
    title: "Approved Story Blueprint",
    contentJson: '{"acts":3,"hero":"Adya"}',
    version: 1,
    contentSha256: "b".repeat(64),
    approvedByOwner: false,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validTier31TaskPayload(uid, projectId, taskId, overrides = {}) {
  return {
    taskId,
    userId: uid,
    projectId,
    dedupKey: `dedup_${taskId}`,
    title: "Develop Approved 3-Act Screenplay",
    responsibleDepartment: "STORY_SCREENPLAY",
    assignedAgent: "Story & Screenplay Architect Agent",
    priority: 1,
    status: "PENDING",
    retryCount: 0,
    maxRetries: 2,
    requiresOwnerApproval: false,
    ownerApprovalStatus: "NOT_REQUIRED",
    estimatedCostInr: 0,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validTier31MessagePayload(uid, projectId, messageId, overrides = {}) {
  return {
    messageId,
    userId: uid,
    projectId,
    fromDepartment: "STORY_SCREENPLAY",
    toDepartment: "FILM_PRODUCTION",
    messageType: "HANDOFF",
    approvedInputRefsJson: '["mem:project_brief"]',
    structuredOutputPayloadJson: '{"deliverable":"3-Act Screenplay"}',
    acknowledged: true,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validTier31GraphNodePayload(uid, projectId, nodeId, overrides = {}) {
  return {
    nodeId,
    userId: uid,
    projectId,
    nodeType: "STORY",
    refId: `${projectId}_story`,
    label: "Story: Adya Dawn",
    ownerDepartment: "STORY_SCREENPLAY",
    status: "COMPLETED",
    lockedFromDeletion: true,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

test("Tier 3.1 AI Company Brain: Unauthenticated and cross-user access denied across all 4 subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();
  const pid = "proj_brain31_sec";

  const cases = [
    ["company_brain_memory", "mem31_01", validTier31MemoryPayload(ALICE_UID, pid, "mem31_01")],
    ["company_brain_tasks", "task31_01", validTier31TaskPayload(ALICE_UID, pid, "task31_01")],
    ["company_brain_messages", "msg31_01", validTier31MessagePayload(ALICE_UID, pid, "msg31_01")],
    ["company_brain_graph", "node31_01", validTier31GraphNodePayload(ALICE_UID, pid, "node31_01")],
  ];

  for (const [col, id, payload] of cases) {
    const path = `users/${ALICE_UID}/projects/${pid}/${col}/${id}`;
    await assertFails(anonDb.doc(path).set(payload));
    await assertSucceeds(aliceDb.doc(path).set(payload));
    await assertSucceeds(aliceDb.doc(path).get());
    await assertFails(anonDb.doc(path).get());
    await assertFails(bobDb.doc(path).get());
    await assertFails(bobDb.doc(path).set(payload));
  }
});

test("Tier 3.1 Shared Memory: enforces monotonic version, valid SHA-256, and blocks deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const path = `users/${ALICE_UID}/projects/proj_brain31_mem/company_brain_memory/mem31_ver`;

  await assertSucceeds(aliceDb.doc(path).set(validTier31MemoryPayload(ALICE_UID, "proj_brain31_mem", "mem31_ver", { version: 2 })));
  await assertSucceeds(aliceDb.doc(path).update({ version: 3, updatedAt: validTimestamp() }));
  // Version downgrade MUST fail
  await assertFails(aliceDb.doc(path).update({ version: 1, updatedAt: validTimestamp() }));
  // Deletion of shared memory MUST fail
  await assertFails(aliceDb.doc(path).delete());
  // Short/invalid SHA-256 MUST fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_brain31_mem/company_brain_memory/mem31_badsha`).set(
      validTier31MemoryPayload(ALICE_UID, "proj_brain31_mem", "mem31_badsha", { contentSha256: "short" })
    )
  );
});

test("Tier 3.1 Task Orchestrator: blocks pre-approved bypass, retryCount > maxRetries, paid task without approval, and deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const base = `users/${ALICE_UID}/projects/proj_brain31_task/company_brain_tasks`;

  // Paid task without requiresOwnerApproval=true MUST fail
  await assertFails(
    aliceDb.doc(`${base}/task31_paid_unapproved`).set(
      validTier31TaskPayload(ALICE_UID, "proj_brain31_task", "task31_paid_unapproved", {
        estimatedCostInr: 1500,
        requiresOwnerApproval: false,
      })
    )
  );
  // Pre-approved gated task on create MUST fail
  await assertFails(
    aliceDb.doc(`${base}/task31_preapproved`).set(
      validTier31TaskPayload(ALICE_UID, "proj_brain31_task", "task31_preapproved", {
        requiresOwnerApproval: true,
        ownerApprovalStatus: "APPROVED",
      })
    )
  );
  // retryCount > maxRetries MUST fail
  await assertFails(
    aliceDb.doc(`${base}/task31_retry_overflow`).set(
      validTier31TaskPayload(ALICE_UID, "proj_brain31_task", "task31_retry_overflow", {
        retryCount: 4,
        maxRetries: 2,
      })
    )
  );

  // Valid Owner-gated task cannot jump to COMPLETED while ownerApprovalStatus == PENDING
  const gatedPath = `${base}/task31_gated_01`;
  await assertSucceeds(
    aliceDb.doc(gatedPath).set(
      validTier31TaskPayload(ALICE_UID, "proj_brain31_task", "task31_gated_01", {
        status: "NEEDS_OWNER_APPROVAL",
        requiresOwnerApproval: true,
        ownerApprovalStatus: "PENDING",
      })
    )
  );
  await assertFails(
    aliceDb.doc(gatedPath).update({ status: "COMPLETED", updatedAt: validTimestamp() })
  );
  // Once Owner approves, COMPLETED succeeds
  await assertSucceeds(
    aliceDb.doc(gatedPath).update({
      ownerApprovalStatus: "APPROVED",
      status: "COMPLETED",
      updatedAt: validTimestamp(),
    })
  );
  // Task deletion blocked
  await assertFails(aliceDb.doc(gatedPath).delete());
});

test("Tier 3.1 Knowledge Graph & Messages: blocks deletion of locked graph nodes and allows unlocked cleanup", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const baseGraph = `users/${ALICE_UID}/projects/proj_brain31_graph/company_brain_graph`;
  const lockedPath = `${baseGraph}/node31_locked`;
  const unlockedPath = `${baseGraph}/node31_unlocked`;

  await assertSucceeds(
    aliceDb.doc(lockedPath).set(
      validTier31GraphNodePayload(ALICE_UID, "proj_brain31_graph", "node31_locked", { lockedFromDeletion: true })
    )
  );
  await assertFails(aliceDb.doc(lockedPath).delete());

  await assertSucceeds(
    aliceDb.doc(unlockedPath).set(
      validTier31GraphNodePayload(ALICE_UID, "proj_brain31_graph", "node31_unlocked", { lockedFromDeletion: false })
    )
  );
  await assertSucceeds(aliceDb.doc(unlockedPath).delete());

  // Department message deletion blocked
  const msgPath = `users/${ALICE_UID}/projects/proj_brain31_graph/company_brain_messages/msg31_immut`;
  await assertSucceeds(aliceDb.doc(msgPath).set(validTier31MessagePayload(ALICE_UID, "proj_brain31_graph", "msg31_immut")));
  await assertFails(aliceDb.doc(msgPath).delete());
});

// ==================== PERMISSION DENIED AUDIT REPAIR VERIFICATION ====================

test("Permission Denied Repair: Merge upsert omitting createdAt succeeds on update while overwriting createdAt stays strictly denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const initialCreatedAt = new Date(Date.now() - 5000);

  const researchRef = aliceDb.doc(`users/${ALICE_UID}/mayavi38_research_projects/proj38_perm_audit`);
  await assertSucceeds(
    researchRef.set({
      userId: ALICE_UID,
      projectId: "proj38_perm_audit",
      capabilityDomainCode: "VIDEO_GENERATION",
      title: "Clean-Room Video Pipeline Study",
      completedStepsCount: 1,
      status: "IN_PROGRESS",
      respectsPatentsAndLicenses: true,
      copiesProprietaryCode: false,
      bypassesSubscriptions: false,
      stealsCredentials: false,
      dynamicCodeLoadingUsed: false,
      requiresOwnerApprovalForProd: true,
      isProprietaryModelClaimed: false,
      createdAt: initialCreatedAt,
      updatedAt: initialCreatedAt,
    })
  );

  // Overwriting createdAt on update MUST still be denied
  await assertFails(
    researchRef.set(
      {
        userId: ALICE_UID,
        projectId: "proj38_perm_audit",
        capabilityDomainCode: "VIDEO_GENERATION",
        title: "Clean-Room Video Pipeline Study",
        completedStepsCount: 2,
        status: "IN_PROGRESS",
        respectsPatentsAndLicenses: true,
        copiesProprietaryCode: false,
        bypassesSubscriptions: false,
        stealsCredentials: false,
        dynamicCodeLoadingUsed: false,
        requiresOwnerApprovalForProd: true,
        isProprietaryModelClaimed: false,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      },
      { merge: true }
    )
  );

  // Repaired merge upsert omitting createdAt MUST succeed
  await assertSucceeds(
    researchRef.set(
      {
        userId: ALICE_UID,
        projectId: "proj38_perm_audit",
        capabilityDomainCode: "VIDEO_GENERATION",
        title: "Clean-Room Video Pipeline Study",
        completedStepsCount: 2,
        status: "AWAITING_OWNER_APPROVAL",
        respectsPatentsAndLicenses: true,
        copiesProprietaryCode: false,
        bypassesSubscriptions: false,
        stealsCredentials: false,
        dynamicCodeLoadingUsed: false,
        requiresOwnerApprovalForProd: true,
        isProprietaryModelClaimed: false,
        updatedAt: new Date(Date.now() - 500),
      },
      { merge: true }
    )
  );

  // Verify createdAt-only collection (supreme_ceo_approvals)
  const approvalRef = aliceDb.doc(`users/${ALICE_UID}/supreme_ceo_approvals/apr42_perm_audit`);
  await assertSucceeds(
    approvalRef.set({
      userId: ALICE_UID,
      approvalId: "apr42_perm_audit",
      triggerType: "LEGAL_AGREEMENT",
      title: "Approve Policy Update",
      hindiSimpleExplanation: "Policy update ke liye owner approval chahiye.",
      riskLevel: "HIGH",
      estimatedCostInr: 0,
      status: "PENDING_OWNER_APPROVAL",
      createdAt: initialCreatedAt,
    })
  );
  await assertFails(
    approvalRef.set(
      {
        userId: ALICE_UID,
        approvalId: "apr42_perm_audit",
        triggerType: "LEGAL_AGREEMENT",
        title: "Approve Policy Update",
        hindiSimpleExplanation: "Policy update ke liye owner approval chahiye.",
        riskLevel: "HIGH",
        estimatedCostInr: 0,
        status: "APPROVED_BY_OWNER",
        createdAt: new Date(Date.now() - 1000),
      },
      { merge: true }
    )
  );
  await assertSucceeds(
    approvalRef.set(
      {
        userId: ALICE_UID,
        approvalId: "apr42_perm_audit",
        triggerType: "LEGAL_AGREEMENT",
        title: "Approve Policy Update",
        hindiSimpleExplanation: "Policy update ke liye owner approval chahiye.",
        riskLevel: "HIGH",
        estimatedCostInr: 0,
        status: "APPROVED_BY_OWNER",
      },
      { merge: true }
    )
  );
});

test("Permission Denied Repair: Tier 3.2 canonical HANDOFF messageType succeeds while non-allowlisted STAGE_HANDOFF stays denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const baseMsg = `users/${ALICE_UID}/projects/proj_t32_audit/company_brain_messages`;

  await assertFails(
    aliceDb.doc(`${baseMsg}/msg32_invalid`).set(
      validTier31MessagePayload(ALICE_UID, "proj_t32_audit", "msg32_invalid", {
        messageType: "STAGE_HANDOFF",
      })
    )
  );

  await assertSucceeds(
    aliceDb.doc(`${baseMsg}/msg32_valid`).set(
      validTier31MessagePayload(ALICE_UID, "proj_t32_audit", "msg32_valid", {
        messageType: "HANDOFF",
      })
    )
  );
});

// ==================== MODULE 68 SUPREME AI TREASURY SECURITY RULES TESTS ====================

function validTreasuryMandatePayload(uid, mandateId, overrides = {}) {
  return {
    userId: uid,
    mandateId,
    budgetMode: "ZERO_COST_CAP",
    mandateActive: false,
    emergencySpendingSuspended: false,
    ownerVerifiedPaymentAccountConfigured: false,
    paymentProviderAutoAuthSupported: false,
    maxSingleTransactionInr: 0,
    dailySpendingLimitInr: 0,
    monthlySpendingLimitInr: 0,
    hasBankingCredentialsStored: false,
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validTreasuryProcurementPayload(uid, procurementId, overrides = {}) {
  return {
    userId: uid,
    procurementId,
    idempotencyKey: `idem_${procurementId}`,
    title: "HuggingFace ZeroGPU Pro Slot",
    categoryCode: "GPU_COMPUTING",
    selectedVendorId: "huggingface_pro",
    selectedVendorName: "Hugging Face Pro",
    totalAmountInr: 799,
    executionStatus: "OWNER_APPROVAL_REQUIRED",
    refundStatus: "NONE",
    suspiciousFlagged: false,
    createdAt: validTimestamp(),
    ...overrides,
  };
}

function validTreasuryExpansionPayload(uid, proposalId, overrides = {}) {
  return {
    userId: uid,
    proposalId,
    areaCode: "AI_MOVIE_PRODUCTION",
    title: "AI Movie Production",
    proposedInvestmentInr: 2500,
    necessityScore: 95,
    affordabilityPassed: false,
    lawfulness18PlusVerified: true,
    decisionStatus: "DEFERRED_INSUFFICIENT_FUNDS",
    updatedAt: validTimestamp(),
    ...overrides,
  };
}

function validTreasuryAuditPayload(uid, auditId, overrides = {}) {
  return {
    userId: uid,
    auditId,
    actor: "SUPREME_AI_TREASURY",
    eventCategory: "MANDATE_CHANGE",
    amountInr: 0,
    summary: "Initialized Module 68 Autonomous Treasury in ZERO_COST_CAP mode.",
    severity: "INFO",
    createdAt: validTimestamp(),
    ...overrides,
  };
}

test("Module 68 Treasury: Unauthenticated access blocked and cross-user isolation enforced across all 4 collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const cases = [
    ["treasury_mandate", "m68_mandate_primary", validTreasuryMandatePayload(ALICE_UID, "m68_mandate_primary")],
    ["treasury_procurements", "proc68_1", validTreasuryProcurementPayload(ALICE_UID, "proc68_1")],
    ["treasury_expansions", "exp68_movie", validTreasuryExpansionPayload(ALICE_UID, "exp68_movie")],
    ["treasury_audit_logs", "taud68_1", validTreasuryAuditPayload(ALICE_UID, "taud68_1")],
  ];

  for (const [col, id, payload] of cases) {
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(unauthDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
    await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/${col}/${id}`).set(payload));
    await assertFails(bobDb.doc(`users/${ALICE_UID}/${col}/${id}`).get());
    await assertFails(aliceDb.doc(`users/${ALICE_UID}/${col}/${id}`).delete());
  }
});

test("Module 68 Treasury Security Guardrails: blocks active revenue budget without verified payment account, banking creds, unlawful 18+ approval, and audit tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Block REVENUE_BASED_ACTIVE without verified payment account
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/treasury_mandate/m68_bad_mode`).set(
      validTreasuryMandatePayload(ALICE_UID, "m68_bad_mode", {
        budgetMode: "REVENUE_BASED_ACTIVE",
        ownerVerifiedPaymentAccountConfigured: false,
      })
    )
  );
  // Block storing banking credentials
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/treasury_mandate/m68_bad_creds`).set(
      validTreasuryMandatePayload(ALICE_UID, "m68_bad_creds", {
        hasBankingCredentialsStored: true,
      })
    )
  );
  // Block approving unverified 18+ proposal
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/treasury_expansions/exp68_unlawful`).set(
      validTreasuryExpansionPayload(ALICE_UID, "exp68_unlawful", {
        areaCode: "MISS_U_TOO_X_18_PLUS",
        lawfulness18PlusVerified: false,
        decisionStatus: "RECOMMENDED_WITHIN_SURPLUS",
      })
    )
  );
  // Immutable treasury audit log
  const auditRef = aliceDb.doc(`users/${ALICE_UID}/treasury_audit_logs/taud68_immut`);
  await assertSucceeds(auditRef.set(validTreasuryAuditPayload(ALICE_UID, "taud68_immut")));
  await assertFails(auditRef.update({ summary: "altered" }));
  await assertFails(auditRef.delete());
});












