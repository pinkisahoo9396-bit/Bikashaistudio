package com.example.supremeceo42

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

data class GitHubWorkflowRunSummary(
    val runId: Long,
    val name: String,
    val branch: String,
    val status: String,
    val conclusion: String,
    val htmlUrl: String,
    val updatedAt: String
)

data class GitHubCiSnapshot(
    val repository: String = AuthorizedGitHubCiMonitor.DEFAULT_REPO,
    val connectionStatus: String, // CONNECTED_PUBLIC, AUTH_REQUIRED, OFFLINE_OR_UNREACHABLE, ERROR
    val branchCount: Int = 0,
    val defaultBranch: String = "main",
    val failedRunsCount: Int = 0,
    val recentRuns: List<GitHubWorkflowRunSummary> = emptyList(),
    val latestFailureHint: String = "",
    val detailHindi: String = ""
)

/**
 * Read-only HTTPS monitor for the verified GitHub repository
 * (https://github.com/pinkisahoo9396-bit/Bikashaistudio).
 *
 * Security invariants:
 * - Strictly pinned to https://api.github.com (no redirects, no arbitrary hosts).
 * - Never embeds or logs GitHub tokens.
 * - Read-only inspection only; never modifies or overwrites repository code without owner authorization.
 */
object AuthorizedGitHubCiMonitor {
    const val GITHUB_OWNER = "pinkisahoo9396-bit"
    const val GITHUB_REPO = "Bikashaistudio"
    const val DEFAULT_REPO = "$GITHUB_OWNER/$GITHUB_REPO"
    const val DEFAULT_REPO_URL = "https://github.com/$DEFAULT_REPO"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    internal fun isAllowedGitHubApiUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            uri.host.equals("api.github.com", ignoreCase = true) &&
            uri.path.startsWith("/repos/$GITHUB_OWNER/$GITHUB_REPO")
    }

    suspend fun inspectRepository(
        client: OkHttpClient = httpClient,
        accessToken: String? = null
    ): GitHubCiSnapshot = withContext(Dispatchers.IO) {
        val runsUrl = "https://api.github.com/repos/$DEFAULT_REPO/actions/runs?per_page=10"
        val branchesUrl = "https://api.github.com/repos/$DEFAULT_REPO/branches?per_page=30"
        if (!isAllowedGitHubApiUrl(runsUrl) || !isAllowedGitHubApiUrl(branchesUrl)) {
            return@withContext GitHubCiSnapshot(
                connectionStatus = "ERROR",
                detailHindi = "अमान्य GitHub API URL अस्वीकृत किया गया।"
            )
        }
        val cleanToken = accessToken?.trim()?.takeIf { it.isNotEmpty() }

        runCatching {
            val runsReqBuilder = Request.Builder()
                .url(runsUrl)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "BikashAIStudio-Android-Monitor")
            if (cleanToken != null) {
                runsReqBuilder.header("Authorization", "Bearer $cleanToken")
            }
            val runsReq = runsReqBuilder.get().build()

            client.newCall(runsReq).execute().use { resp ->
                if (resp.code == 401 || resp.code == 403 || resp.code == 404) {
                    return@withContext GitHubCiSnapshot(
                        connectionStatus = "AUTH_REQUIRED",
                        detailHindi = "GitHub रिपो/Actions पढ़ने के लिए मालिक की आधिकारिक GitHub अनुमति आवश्यक है (HTTP ${resp.code})।"
                    )
                }
                if (!resp.isSuccessful) {
                    return@withContext GitHubCiSnapshot(
                        connectionStatus = "ERROR",
                        detailHindi = "GitHub Actions स्थिति जाँच में त्रुटि (HTTP ${resp.code})।"
                    )
                }

                val runsJson = resp.body?.string().orEmpty()
                val parsedRuns = parseWorkflowRunsJson(runsJson)

                val branchCount = runCatching {
                    val bReqBuilder = Request.Builder()
                        .url(branchesUrl)
                        .header("Accept", "application/vnd.github+json")
                        .header("X-GitHub-Api-Version", "2022-11-28")
                        .header("User-Agent", "BikashAIStudio-Android-Monitor")
                    if (cleanToken != null) {
                        bReqBuilder.header("Authorization", "Bearer $cleanToken")
                    }
                    val bReq = bReqBuilder.get().build()
                    client.newCall(bReq).execute().use { bResp ->
                        if (bResp.isSuccessful) {
                            val arr = org.json.JSONArray(bResp.body?.string().orEmpty())
                            arr.length()
                        } else 0
                    }
                }.getOrDefault(0)

                val failedRuns = parsedRuns.filter {
                    it.conclusion.equals("failure", ignoreCase = true) ||
                        it.conclusion.equals("timed_out", ignoreCase = true)
                }
                val latestFailure = failedRuns.firstOrNull()?.let {
                    "${it.name} (${it.branch}): ${it.conclusion}"
                }.orEmpty()
                val modeLabel = if (cleanToken != null) "CONNECTED_AUTHORIZED" else "CONNECTED_PUBLIC"
                val authTagHindi = if (cleanToken != null) " (अधिकृत OAuth)" else ""

                GitHubCiSnapshot(
                    connectionStatus = modeLabel,
                    branchCount = branchCount,
                    failedRunsCount = failedRuns.size,
                    recentRuns = parsedRuns,
                    latestFailureHint = latestFailure,
                    detailHindi = if (failedRuns.isEmpty()) {
                        "GitHub Actions जुड़ा है$authTagHindi: ${parsedRuns.size} हालिया रन, कोई विफलता नहीं।"
                    } else {
                        "GitHub Actions$authTagHindi में ${failedRuns.size} विफल वर्कफ़्लो मिले: $latestFailure"
                    }
                )
            }
        }.getOrElse { err ->
            GitHubCiSnapshot(
                connectionStatus = "OFFLINE_OR_UNREACHABLE",
                detailHindi = "GitHub API अभी उपलब्ध नहीं है (${err::class.java.simpleName})।"
            )
        }
    }

    internal fun parseWorkflowRunsJson(rawJson: String): List<GitHubWorkflowRunSummary> = runCatching {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("workflow_runs") ?: return emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    GitHubWorkflowRunSummary(
                        runId = obj.optLong("id", 0L),
                        name = obj.optString("name", "Workflow"),
                        branch = obj.optString("head_branch", "main"),
                        status = obj.optString("status", "unknown"),
                        conclusion = obj.optString("conclusion", "pending"),
                        htmlUrl = obj.optString("html_url", DEFAULT_REPO_URL),
                        updatedAt = obj.optString("updated_at", "")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
