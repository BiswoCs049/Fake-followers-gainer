package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.FollowerSnapshot
import com.example.model.InstagramAccount
import com.example.model.PostAnalytics
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportExporter {

    fun exportAnalyticsPdf(
        context: Context,
        account: InstagramAccount,
        snapshots: List<FollowerSnapshot>,
        posts: List<PostAnalytics>,
        growthSummary: String?
    ): Result<Uri> {
        return try {
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val safeHandle = account.username.replace(Regex("[^a-zA-Z0-9_]"), "_")
            val file = File(reportsDir, "GramPulse_${safeHandle}_$timestamp.pdf")

            val doc = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas

            val titlePaint = Paint().apply {
                color = Color.parseColor("#130F28")
                textSize = 22f
                isFakeBoldText = true
            }
            val subPaint = Paint().apply {
                color = Color.parseColor("#5D5773")
                textSize = 11f
            }
            val sectionPaint = Paint().apply {
                color = Color.parseColor("#D81B60")
                textSize = 14f
                isFakeBoldText = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#161329")
                textSize = 11.5f
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#E2DCEA")
                strokeWidth = 1f
            }

            var y = 48f
            canvas.drawText("GramPulse — Organic Instagram Analytics Report", 40f, y, titlePaint)
            y += 20f
            val dateFormatted = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.US).format(Date())
            canvas.drawText(
                "Account: @${account.username} (${account.connectionMode})  |  Generated: $dateFormatted",
                40f,
                y,
                subPaint
            )
            y += 14f
            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 26f

            canvas.drawText("1. Account Performance Summary", 40f, y, sectionPaint)
            y += 20f
            val kpiLines = listOf(
                "Followers: ${account.followersCount}   |   Following: ${account.followingCount}   |   Posts: ${account.mediaCount}",
                "30-Day Reach: ${account.reach30d}   |   Impressions: ${account.impressions30d}   |   Profile Visits: ${account.profileVisits30d}",
                "Average Engagement Rate: ${String.format(Locale.US, "%.2f%%", account.engagementRate)}"
            )
            kpiLines.forEach { line ->
                canvas.drawText(line, 40f, y, bodyPaint)
                y += 18f
            }

            y += 12f
            canvas.drawText("2. Recent Follower Growth Snapshots", 40f, y, sectionPaint)
            y += 20f
            snapshots.takeLast(8).forEach { snap ->
                val gainPrefix = if (snap.netGain >= 0) "+${snap.netGain}" else "${snap.netGain}"
                canvas.drawText(
                    "${snap.dateLabel}: ${snap.followers} followers ($gainPrefix)  •  Reach ${snap.reach}  •  ER ${String.format(Locale.US, "%.1f%%", snap.engagementRate)}",
                    40f,
                    y,
                    bodyPaint
                )
                y += 16f
            }

            y += 14f
            canvas.drawText("3. Top Content Performance", 40f, y, sectionPaint)
            y += 20f
            posts.sortedByDescending { it.engagementRate }.take(5).forEach { post ->
                val snippet = post.captionSnippet.take(46).replace("\n", " ")
                canvas.drawText(
                    "[${post.mediaType}] \"$snippet\" — ${post.likes} likes, ${post.comments} comments, ${post.saves} saves (${String.format(Locale.US, "%.1f%%", post.engagementRate)})",
                    40f,
                    y,
                    bodyPaint
                )
                y += 16f
            }

            if (!growthSummary.isNullOrBlank()) {
                y += 14f
                canvas.drawText("4. AI Organic Growth Insights", 40f, y, sectionPaint)
                y += 20f
                val wrapped = wrapText(growthSummary, 84)
                wrapped.take(12).forEach { line ->
                    if (y < 800f) {
                        canvas.drawText(line, 40f, y, bodyPaint)
                        y += 15f
                    }
                }
            }

                doc.finishPage(page)
                FileOutputStream(file).use { out ->
                    doc.writeTo(out)
                }
            } finally {
                runCatching { doc.close() }
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun sharePdfUri(context: Context, uri: Uri, username: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "GramPulse Analytics Report (@$username)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Instagram Analytics PDF")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    internal fun wrapText(text: String, maxChars: Int): List<String> {
        val lines = mutableListOf<String>()
        for (paragraph in text.split("\n")) {
            var remaining = paragraph.trim()
            while (remaining.length > maxChars) {
                val splitAt = remaining.lastIndexOf(' ', maxChars).let { if (it <= 0) maxChars else it }
                lines.add(remaining.substring(0, splitAt).trim())
                remaining = remaining.substring(splitAt).trim()
            }
            if (remaining.isNotEmpty()) lines.add(remaining)
        }
        return lines
    }
}
