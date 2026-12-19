package com.example.partnership26

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.local.PartnerCompanyEntity
import com.example.data.local.PartnershipAgreementEntity
import com.example.data.local.PartnershipEmailMessageEntity
import com.example.data.local.PartnershipProposalEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GeneratedPdfResult(
    val success: Boolean,
    val filePath: String? = null,
    val fileSizeBytes: Long = 0L,
    val pageCount: Int = 0,
    val errorMessage: String? = null
)

/**
 * Real Android PdfDocument generator (with spec-compliant PDF 1.4 fallback when native PdfDocument
 * is stubbed in JVM unit tests) for Phase 26–28 Partnership Proposals, Draft Digital Partnership
 * Agreements (Clauses A–K), Negotiation Summaries, and Signed Agreement Archives.
 *
 * SECURITY & INTEGRITY:
 * - Writes strictly inside `context.filesDir/partnership_docs` with canonical path confinement.
 * - Every unsigned agreement and proposal renders `DRAFT – NON-BINDING – SUBJECT TO MUTUAL APPROVAL`.
 * - Verifies `%PDF-` binary header and `%%EOF` footer on disk after writing.
 */
class PartnershipPdfGenerator(private val context: Context) {

    companion object {
        private const val PAGE_WIDTH = 595 // A4 pt
        private const val PAGE_HEIGHT = 842 // A4 pt
        private const val MARGIN_X = 42f
        private const val MARGIN_TOP = 54f
        private const val MARGIN_BOTTOM = 54f
        private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)
    }

    private val docsDir: File
        get() = File(context.filesDir, "partnership_docs").apply {
            if (!exists()) mkdirs()
        }

    fun generateProposalPdf(proposal: PartnershipProposalEntity): GeneratedPdfResult {
        val safeSlug = sanitizeFilename("${proposal.partnerId}_proposal_v${proposal.versionNumber}")
        val targetFile = resolveConfinedPdfFile("$safeSlug.pdf")
            ?: return GeneratedPdfResult(false, errorMessage = "Path confinement rejected unsafe file name.")

        val sections = listOf(
            "1. EXECUTIVE OVERVIEW" to proposal.introductionSection,
            "2. PROJECT VISION & AI MOVIE PLATFORM" to proposal.platformVisionSection,
            "3. PROPOSED 10% REVENUE SHARING (PROPOSAL ONLY)" to
                "Proposed Share: ${String.format(Locale.US, "%.1f", proposal.proposedRevenueSharePercent)}% of mutually agreed eligible net revenue.\n" +
                "Requested Support: ${proposal.requestedBenefitsCsv}.\n" +
                "IMPORTANT: This proposal is non-binding and does NOT imply partner acceptance until a separate written agreement is negotiated and signed by authorized signatories.",
            "4. TECHNICAL INTEGRATION REQUIREMENTS" to proposal.technicalIntegrationSection,
            "5. MUTUAL BUSINESS BENEFITS" to proposal.mutualBenefitsSection,
            "6. NEGOTIATION TERMS & CONTACT" to
                "${proposal.negotiationTermsSection}\n\nStudio Contact: ${proposal.ownerContactName.ifBlank { "BIKASH AI STUDIO Partnership Desk" }}\n" +
                "Business Email: ${proposal.ownerContactEmail.ifBlank { "(Pending owner authorization)" }}"
        )

        return writeStructuredPdf(
            targetFile = targetFile,
            documentTitle = "GLOBAL AI TECHNOLOGY PARTNERSHIP PROPOSAL",
            subtitle = "${proposal.companyName} • ${PartnerCategory.fromStored(proposal.category).displayName} • v${proposal.versionNumber}",
            watermarkBanner = DRAFT_NON_BINDING_WATERMARK,
            sections = sections
        )
    }

    fun generateAgreementPdf(
        agreement: PartnershipAgreementEntity,
        asSignedArchive: Boolean = false
    ): GeneratedPdfResult {
        val suffix = if (asSignedArchive && agreement.isLegallyBindingVerified) "signed_archive" else "draft_agreement"
        val safeSlug = sanitizeFilename("${agreement.partnerId}_${suffix}_v${agreement.versionNumber}")
        val targetFile = resolveConfinedPdfFile("$safeSlug.pdf")
            ?: return GeneratedPdfResult(false, errorMessage = "Path confinement rejected unsafe file name.")

        val banner = if (agreement.isLegallyBindingVerified && !agreement.eSignatureEnvelopeId.isNullOrBlank()) {
            "VERIFIED E-SIGNATURE ARCHIVE • ENVELOPE: ${agreement.eSignatureEnvelopeId}"
        } else {
            DRAFT_NON_BINDING_WATERMARK
        }

        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm z", Locale.US)
        val signatureBlock = buildString {
            appendLine("BIKASH AI STUDIO Authorized Signatory: ${agreement.studioSignatoryName.ifBlank { "[Pending]" }} (${agreement.studioSignatoryTitle.ifBlank { "Authorized Representative" }})")
            appendLine("Studio Timestamp: ${agreement.studioSignedAtMs?.let { dateFmt.format(Date(it)) } ?: "Not signed"}")
            appendLine("Partner Representative: ${agreement.partnerRepresentativeName.ifBlank { "[Pending]" }} (${agreement.partnerRepresentativeTitle.ifBlank { "Authorized Signatory" }})")
            appendLine("Partner Timestamp: ${agreement.partnerSignedAtMs?.let { dateFmt.format(Date(it)) } ?: "Not signed"}")
            appendLine("E-Signature Provider: ${agreement.eSignatureProviderName.ifBlank { "Not configured" }}")
            appendLine("Envelope ID: ${agreement.eSignatureEnvelopeId ?: "None (Not submitted)"}")
            appendLine("Legal Binding Status: ${if (agreement.isLegallyBindingVerified) "VERIFIED BY AUTHORIZED E-SIGNATURE PROVIDER" else "UNSIGNED / NON-BINDING – TYPED NAMES DO NOT CONSTITUTE LEGAL EXECUTION"}")
        }

        val sections = listOf(
            "A. PARTIES" to agreement.clauseAParties,
            "B. PARTNERSHIP PURPOSE" to agreement.clauseBPurpose,
            "C. PROPOSED REVENUE SHARING (${String.format(Locale.US, "%.1f", agreement.revenueSharePercent)}%)" to agreement.clauseCRevenueSharing,
            "D. API ACCESS & SPONSORSHIP REQUEST" to agreement.clauseDApiAccess,
            "E. API USAGE & POLICY COMPLIANCE" to agreement.clauseEApiUsage,
            "F. INTELLECTUAL PROPERTY" to agreement.clauseFIntellectualProperty,
            "G. DATA PROTECTION & CONFIDENTIALITY" to agreement.clauseGDataProtection,
            "H. SECURITY & CREDENTIAL BOUNDARIES" to agreement.clauseHSecurity,
            "I. PAYMENT, REPORTING & AUDIT RIGHTS" to agreement.clauseIPaymentReporting,
            "J. TERMINATION" to agreement.clauseJTermination,
            "K. LEGAL ACCEPTANCE" to agreement.clauseKLegalAcceptance,
            "SIGNATURE & VERIFICATION RECORD" to signatureBlock
        )

        return writeStructuredPdf(
            targetFile = targetFile,
            documentTitle = "DIGITAL AI TECHNOLOGY PARTNERSHIP AGREEMENT (v${agreement.versionNumber})",
            subtitle = "BIKASH AI STUDIO – ADYA SUPREME CINEMA ENGINE & ${agreement.companyName}",
            watermarkBanner = banner,
            sections = sections
        )
    }

    fun generateNegotiationSummaryPdf(
        partner: PartnerCompanyEntity,
        proposals: List<PartnershipProposalEntity>,
        agreements: List<PartnershipAgreementEntity>,
        messages: List<PartnershipEmailMessageEntity>
    ): GeneratedPdfResult {
        val safeSlug = sanitizeFilename("${partner.partnerId}_negotiation_summary")
        val targetFile = resolveConfinedPdfFile("$safeSlug.pdf")
            ?: return GeneratedPdfResult(false, errorMessage = "Path confinement rejected unsafe file name.")

        val sections = listOf(
            "PARTNER OVERVIEW" to
                "Company: ${partner.companyName}\nCategory: ${PartnerCategory.fromStored(partner.category).displayName}\n" +
                "Official Website: ${partner.officialWebsiteUrl}\nPartnership Portal: ${partner.officialPartnershipPageUrl}\n" +
                "Contact Status: ${PartnerContactStatus.fromStored(partner.contactStatus).displayLabel}\n" +
                "Integration Status: ${PartnerIntegrationStatus.fromStored(partner.integrationStatus).displayLabel}",
            "PROPOSALS (${proposals.size})" to if (proposals.isEmpty()) {
                "No proposals generated yet."
            } else {
                proposals.joinToString("\n") {
                    "• v${it.versionNumber} | ${it.proposalTitle} | ${it.proposedRevenueSharePercent}% proposed share | Status: ${it.status}"
                }
            },
            "AGREEMENT VERSIONS (${agreements.size})" to if (agreements.isEmpty()) {
                "No draft agreements created yet."
            } else {
                agreements.joinToString("\n") {
                    "• v${it.versionNumber} | Status: ${it.status} | Legally Verified: ${it.isLegallyBindingVerified} | Share: ${it.revenueSharePercent}%"
                }
            },
            "COMMUNICATION HISTORY (${messages.size})" to if (messages.isEmpty()) {
                "No sent or received communications recorded."
            } else {
                messages.take(15).joinToString("\n") {
                    "• [${it.direction}] ${it.subject} | Delivery: ${it.deliveryStatus} | Category: ${it.replyCategory ?: "N/A"}"
                }
            }
        )

        return writeStructuredPdf(
            targetFile = targetFile,
            documentTitle = "PARTNERSHIP NEGOTIATION SUMMARY",
            subtitle = "${partner.companyName} • BIKASH AI STUDIO Enterprise Ledger",
            watermarkBanner = DRAFT_NON_BINDING_WATERMARK,
            sections = sections
        )
    }

    fun verifyPdfFileIntegrity(filePath: String?): Boolean {
        if (filePath.isNullOrBlank()) return false
        val file = File(filePath)
        if (!file.exists() || !file.isFile || file.length() < 64L) return false
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return false
        val header = bytes.take(5).toByteArray().toString(Charsets.US_ASCII)
        val tail = bytes.takeLast(32).toByteArray().toString(Charsets.US_ASCII)
        return header == "%PDF-" && tail.contains("%%EOF")
    }

    private fun writeStructuredPdf(
        targetFile: File,
        documentTitle: String,
        subtitle: String,
        watermarkBanner: String,
        sections: List<Pair<String, String>>
    ): GeneratedPdfResult {
        return try {
            var pageNumber = 1
            var nativeWritten = false

            var pdfDocument: PdfDocument? = null
            try {
                pdfDocument = PdfDocument()
                val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(20, 24, 38)
                    textSize = 15f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(80, 90, 110)
                    textSize = 10f
                }
                val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(180, 35, 24)
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(18, 52, 96)
                    textSize = 11f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(33, 37, 45)
                    textSize = 9.5f
                }
                val linePaint = Paint().apply {
                    color = Color.rgb(200, 206, 218)
                    strokeWidth = 1f
                }

                var page = pdfDocument.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                var canvas = page.canvas
                var cursorY = drawPageChrome(
                    canvas,
                    documentTitle,
                    subtitle,
                    watermarkBanner,
                    pageNumber,
                    headerPaint,
                    subHeaderPaint,
                    watermarkPaint,
                    linePaint
                )

                fun ensureSpace(neededHeight: Float) {
                    if (cursorY + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                        pdfDocument.finishPage(page)
                        pageNumber += 1
                        page = pdfDocument.startPage(
                            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                        )
                        canvas = page.canvas
                        cursorY = drawPageChrome(
                            canvas,
                            documentTitle,
                            subtitle,
                            watermarkBanner,
                            pageNumber,
                            headerPaint,
                            subHeaderPaint,
                            watermarkPaint,
                            linePaint
                        )
                    }
                }

                for ((title, body) in sections) {
                    ensureSpace(34f)
                    canvas.drawText(title, MARGIN_X, cursorY, sectionTitlePaint)
                    cursorY += 15f

                    val wrappedLines = wrapParagraphs(body, bodyPaint, CONTENT_WIDTH)
                    for (line in wrappedLines) {
                        ensureSpace(14f)
                        canvas.drawText(line, MARGIN_X, cursorY, bodyPaint)
                        cursorY += 13f
                    }
                    cursorY += 10f
                }

                pdfDocument.finishPage(page)
                FileOutputStream(targetFile).use { fos ->
                    pdfDocument.writeTo(fos)
                    fos.flush()
                }
                nativeWritten = verifyPdfFileIntegrity(targetFile.absolutePath)
            } catch (_: Throwable) {
                // Native Android PdfDocument is unavailable or stubbed under JVM/Robolectric;
                // fall back below to our pure-Kotlin spec-compliant PDF 1.4 writer.
                nativeWritten = false
            } finally {
                runCatching { pdfDocument?.close() }
            }

            if (!nativeWritten) {
                pageNumber = writeSpecCompliantPdf14(
                    targetFile = targetFile,
                    documentTitle = documentTitle,
                    subtitle = subtitle,
                    watermarkBanner = watermarkBanner,
                    sections = sections
                )
            }

            val isValid = verifyPdfFileIntegrity(targetFile.absolutePath)
            if (isValid) {
                GeneratedPdfResult(
                    success = true,
                    filePath = targetFile.absolutePath,
                    fileSizeBytes = targetFile.length(),
                    pageCount = pageNumber
                )
            } else {
                GeneratedPdfResult(false, errorMessage = "Generated PDF failed binary integrity check.")
            }
        } catch (e: Exception) {
            GeneratedPdfResult(false, errorMessage = e.message ?: "PDF generation failed.")
        }
    }

    private fun writeSpecCompliantPdf14(
        targetFile: File,
        documentTitle: String,
        subtitle: String,
        watermarkBanner: String,
        sections: List<Pair<String, String>>
    ): Int {
        val allLines = mutableListOf<Pair<Boolean, String>>()
        for ((title, body) in sections) {
            allLines.add(true to title)
            for (paragraph in body.replace("\r\n", "\n").split("\n")) {
                val trimmed = paragraph.trim()
                if (trimmed.isEmpty()) {
                    allLines.add(false to "")
                } else {
                    trimmed.chunked(86).forEach { chunk -> allLines.add(false to chunk) }
                }
            }
            allLines.add(false to "")
        }

        val linesPerPage = 46
        val pagesContent = allLines.chunked(linesPerPage).ifEmpty { listOf(emptyList()) }
        val pageCount = pagesContent.size

        val objects = mutableListOf<String>()
        val pageObjNums = (0 until pageCount).map { 5 + (it * 2) }

        objects.add("<< /Type /Catalog /Pages 2 0 R >>")
        objects.add("<< /Type /Pages /Kids [${pageObjNums.joinToString(" ") { "$it 0 R" }}] /Count $pageCount >>")
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>")
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>")

        pagesContent.forEachIndexed { idx, lines ->
            val pageObjNum = pageObjNums[idx]
            val contentObjNum = pageObjNum + 1
            val stream = buildString {
                appendLine("BT")
                appendLine("/F1 9 Tf 42 812 Td (${escapePdfText("BIKASH AI STUDIO - ADYA SUPREME CINEMA ENGINE")}) Tj")
                appendLine("/F2 13 Tf 0 -18 Td (${escapePdfText(documentTitle)}) Tj")
                appendLine("/F1 9.5 Tf 0 -14 Td (${escapePdfText(subtitle)}) Tj")
                appendLine("/F2 9 Tf 0 -14 Td (${escapePdfText(watermarkBanner)}) Tj")
                appendLine("0 -22 Td")
                for ((isHeading, text) in lines) {
                    if (isHeading) {
                        appendLine("/F2 10.5 Tf (${escapePdfText(text)}) Tj 0 -14 Td")
                    } else {
                        appendLine("/F1 9.5 Tf (${escapePdfText(text)}) Tj 0 -13 Td")
                    }
                }
                appendLine("ET")
                appendLine("BT /F2 8.5 Tf 42 28 Td (${escapePdfText("$watermarkBanner  |  Page ${idx + 1} of $pageCount")}) Tj ET")
            }
            val streamBytes = stream.toByteArray(Charsets.ISO_8859_1)
            objects.add("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents $contentObjNum 0 R >>")
            objects.add("<< /Length ${streamBytes.size} >>\nstream\n${stream}endstream")
        }

        val out = ByteArrayOutputStream()
        fun writeAscii(s: String) = out.write(s.toByteArray(Charsets.ISO_8859_1))

        writeAscii("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        objects.forEachIndexed { index, objBody ->
            offsets.add(out.size())
            writeAscii("${index + 1} 0 obj\n$objBody\nendobj\n")
        }
        val xrefOffset = out.size()
        writeAscii("xref\n0 ${objects.size + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (offset in offsets) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", offset))
        }
        writeAscii("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")

        FileOutputStream(targetFile).use { fos ->
            fos.write(out.toByteArray())
            fos.flush()
        }
        return pageCount
    }

    private fun escapePdfText(raw: String): String =
        raw.replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .map { ch -> if (ch.code in 32..126) ch else ' ' }
            .joinToString("")

    private fun drawPageChrome(
        canvas: android.graphics.Canvas,
        title: String,
        subtitle: String,
        watermarkBanner: String,
        pageNumber: Int,
        headerPaint: Paint,
        subHeaderPaint: Paint,
        watermarkPaint: Paint,
        linePaint: Paint
    ): Float {
        canvas.drawColor(Color.WHITE)
        canvas.drawText("BIKASH AI STUDIO – ADYA SUPREME CINEMA ENGINE", MARGIN_X, 32f, subHeaderPaint)
        canvas.drawText(title, MARGIN_X, MARGIN_TOP, headerPaint)
        canvas.drawText(subtitle, MARGIN_X, MARGIN_TOP + 15f, subHeaderPaint)
        canvas.drawText(watermarkBanner, MARGIN_X, MARGIN_TOP + 30f, watermarkPaint)
        canvas.drawLine(MARGIN_X, MARGIN_TOP + 38f, PAGE_WIDTH - MARGIN_X, MARGIN_TOP + 38f, linePaint)

        canvas.drawLine(MARGIN_X, PAGE_HEIGHT - 38f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 38f, linePaint)
        canvas.drawText(watermarkBanner, MARGIN_X, PAGE_HEIGHT - 24f, watermarkPaint)
        canvas.drawText("Page $pageNumber", PAGE_WIDTH - MARGIN_X - 42f, PAGE_HEIGHT - 24f, subHeaderPaint)
        return MARGIN_TOP + 56f
    }

    private fun wrapParagraphs(text: String, paint: Paint, maxWidth: Float): List<String> {
        val output = mutableListOf<String>()
        for (rawParagraph in text.replace("\r\n", "\n").split("\n")) {
            val trimmed = rawParagraph.trim()
            if (trimmed.isEmpty()) {
                output.add("")
                continue
            }
            val words = trimmed.split(Regex("\\s+"))
            val line = StringBuilder()
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    line.clear()
                    line.append(candidate)
                } else {
                    if (line.isNotEmpty()) output.add(line.toString())
                    line.clear()
                    line.append(word)
                }
            }
            if (line.isNotEmpty()) output.add(line.toString())
        }
        return output
    }

    private fun sanitizeFilename(raw: String): String =
        raw.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .ifBlank { "partnership_doc" }
            .take(80)

    private fun resolveConfinedPdfFile(filename: String): File? {
        val base = docsDir.canonicalFile
        val target = File(base, filename).canonicalFile
        return if (target.path.startsWith(base.path + File.separator)) target else null
    }
}
