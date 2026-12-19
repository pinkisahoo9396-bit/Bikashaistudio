package com.example.mayavisupreme

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.data.local.MayaviDigitalAgreementEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Generates real local PDF drafts (draft-only, non-binding until Owner Bikash Kumar Naik written approval + legal/CA review)
 * inside the app's private filesDir/mayavi_agreements directory (zero broad storage permissions required).
 * Uses Android PdfDocument on device with a spec-compliant PDF 1.4 fallback when native PdfDocument is stubbed on JVM.
 */
object MayaviAgreementPdfExporter {

    fun exportDraftPdf(context: Context?, agreement: MayaviDigitalAgreementEntity): Result<String> {
        if (context == null) {
            return Result.failure(IllegalStateException("Android Context required to write local PDF draft."))
        }
        return runCatching {
            val dir = File(context.filesDir, "mayavi_agreements").apply { mkdirs() }
            val safeCode = agreement.agreementCode.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val outFile = File(dir, "${safeCode}_draft.pdf")

            val lines = listOf(
                "BIKASH AI STUDIO - DIGITAL AGREEMENT DRAFT (NON-BINDING)",
                "Agreement Code: ${agreement.agreementCode}",
                "Agreement Type: ${agreement.agreementType}",
                "Owner / Company: Bikash Kumar Naik - BIKASH AI STUDIO / PaAbXstreem",
                "Official Partnership Email: ${agreement.officialSenderEmail}",
                "Counterparty: ${agreement.partnerName}",
                "Counterparty Email: ${agreement.partnerEmail.ifBlank { "Pending verified official partner email" }}",
                "Gmail OAuth Status: ${agreement.gmailOAuthStatus} (Delivery: ${agreement.emailDeliveryStatus})",
                "E-Signature Provider Status: ${agreement.eSignatureProviderStatus} (Workflow: ${agreement.eSignatureWorkflowStatus})",
                "Includes Equity Proposal: ${agreement.includesEquityProposal} (${agreement.proposedEquityPercent}% - Max 5.0%)",
                "Legal & CA Review Completed: ${agreement.legalAndCaReviewCompleted}",
                "Owner Written Approval Granted: ${agreement.ownerWrittenApprovalGranted}",
                "Claims Unlimited Free Access: false (Strictly prohibited)",
                "Honest Status: ${agreement.honestStatus}",
                "Summary: ${agreement.termsSummary.take(140)}",
                "LEGAL NOTICE: DRAFT ONLY. Sending an email is NOT a legally executed e-signature.",
                "Requires qualified Corporate Lawyer / CA review & written signature by Bikash Kumar Naik."
            )

            val nativeOk = runCatching {
                val pdf = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas
                val paint = Paint().apply {
                    color = Color.BLACK
                    textSize = 11f
                }
                var y = 52f
                for (line in lines) {
                    canvas.drawText(line, 40f, y, paint)
                    y += 22f
                }
                pdf.finishPage(page)
                FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
                pdf.close()
                outFile.exists() && outFile.length() > 32L
            }.getOrDefault(false)

            if (!nativeOk) {
                writeSpecCompliantPdf14(outFile, lines)
            }
            outFile.absolutePath
        }
    }

    private fun writeSpecCompliantPdf14(outFile: File, lines: List<String>) {
        val streamContent = buildString {
            append("BT\n/F1 11 Tf\n40 790 Td\n18 TL\n")
            for (line in lines) {
                val escaped = line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
                append("($escaped) Tj T*\n")
            }
            append("ET\n")
        }.toByteArray(Charsets.ISO_8859_1)

        val baos = ByteArrayOutputStream()
        val offsets = mutableListOf<Int>()
        fun writeStr(s: String) = baos.write(s.toByteArray(Charsets.ISO_8859_1))

        writeStr("%PDF-1.4\n")
        offsets += baos.size(); writeStr("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        offsets += baos.size(); writeStr("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n")
        offsets += baos.size(); writeStr("3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n")
        offsets += baos.size(); writeStr("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n")
        offsets += baos.size(); writeStr("5 0 obj\n<< /Length ${streamContent.size} >>\nstream\n")
        baos.write(streamContent)
        writeStr("endstream\nendobj\n")

        val xrefStart = baos.size()
        writeStr("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
        for (offset in offsets) {
            writeStr(String.format("%010d 00000 n \n", offset))
        }
        writeStr("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
        outFile.writeBytes(baos.toByteArray())
    }
}
