package com.example.orchestrator25

import android.content.Context
import com.example.tier2.Tier2ControlCenterSnapshot
import com.example.tier2.Tier2HybridOrchestrationCoordinator

/**
 * Tier 2 Open-Source Cloud GPU Worker Readiness & Hybrid Bridge.
 * Upgraded in Tier 2 to connect directly to [Tier2HybridOrchestrationCoordinator] while preserving
 * full backward compatibility with all existing Phase 25 callers.
 *
 * Supported Free-First Open-Source Models:
 * - FLUX.1-schnell (Apache-2.0 Image)
 * - LTX-Video & Wan 2.1 1.3B (Apache-2.0 Video)
 * - Kokoro TTS (Apache-2.0 Voice — Hindi/English + Odia local Android TTS fallback)
 * - MuseTalk (MIT Lip-Sync with mandatory likeness & voice consent guard)
 */
enum class Tier2GpuWorkerState(val label: String) {
    STANDBY_NOT_CONFIGURED("STANDBY — Tier 2 Cloud GPU Worker Awaiting HTTPS Setup"),
    OWNER_SETUP_REQUIRED("OWNER_SETUP_REQUIRED — Deploy /tier2-cloud-worker on Free GPU"),
    CONFIGURED_AWAITING_PROBE("CONFIGURED — Awaiting Live GPU Health Probe"),
    GPU_UNAVAILABLE_FALLBACK("GPU_UNAVAILABLE — Queued Safely / Tier 1 Local Fallback Active"),
    ONLINE_FREE_GPU_READY("CONFIGURED — Free Cloud GPU Worker Reachable (₹0.00 Cap)")
}

data class Tier2GpuWorkerReadinessStatus(
    val state: Tier2GpuWorkerState = Tier2GpuWorkerState.OWNER_SETUP_REQUIRED,
    val supportedModels: List<String> = listOf(
        "FLUX.1-schnell (Apache-2.0 Image)",
        "LTX-Video (Apache-2.0 Video)",
        "Wan 2.1 1.3B (Apache-2.0 Video)",
        "Kokoro TTS 82M (Apache-2.0 Voice)",
        "MuseTalk (MIT Lip-Sync, Consent-Gated)"
    ),
    val supportedFreeProviders: List<String> = listOf(
        "Hugging Face Spaces / ZeroGPU",
        "Kaggle Notebooks (30h/wk Free GPU)",
        "Google Colab (Free T4)",
        "Authorized Self-Hosted GPU",
        "Free-Credit GPU Providers ($0 Hard Cap)"
    ),
    val endpointConfigured: Boolean = false,
    val budgetCapInr: Double = 0.0,
    val actualSpentInr: Double = 0.0,
    val detailMessage: String = "Tier 2 FastAPI Worker (/tier2-cloud-worker) & Android HTTPS client implemented and tested. " +
        "Configure an authorized free-tier HTTPS GPU Worker URL in Supreme AI CEO -> Tier 2 GPU tab to activate live cloud inference (₹0.00 cap)."
)

object Tier2GpuWorkerReadiness {
    fun currentStatus(): Tier2GpuWorkerReadinessStatus = Tier2GpuWorkerReadinessStatus()

    fun inspectStatus(context: Context): Tier2GpuWorkerReadinessStatus {
        val coordinator = Tier2HybridOrchestrationCoordinator(context)
        val snap: Tier2ControlCenterSnapshot = coordinator.buildControlCenterSnapshot()
        val state = when {
            !snap.workerConfig.isEndpointConfigured -> Tier2GpuWorkerState.OWNER_SETUP_REQUIRED
            snap.health.reachable && snap.health.gpuAvailable -> Tier2GpuWorkerState.ONLINE_FREE_GPU_READY
            snap.health.reachable && !snap.health.gpuAvailable -> Tier2GpuWorkerState.GPU_UNAVAILABLE_FALLBACK
            else -> Tier2GpuWorkerState.CONFIGURED_AWAITING_PROBE
        }
        return Tier2GpuWorkerReadinessStatus(
            state = state,
            endpointConfigured = snap.workerConfig.isEndpointConfigured,
            budgetCapInr = snap.budgetCapInr,
            actualSpentInr = snap.actualCostInr,
            detailMessage = snap.health.detailMessage
        )
    }
}
