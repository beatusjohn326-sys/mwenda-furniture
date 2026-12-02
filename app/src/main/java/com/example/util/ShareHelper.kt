package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.storage.ImageStorageManager
import com.example.model.Furniture
import java.io.File

object ShareHelper {

    // Official Mwenda Furniture Works app URL
    const val DEFAULT_DOWNLOAD_URL = "https://mwenda-furniture-works.pages.dev"
    const val DEFAULT_APK_FILENAME = "MwendaFurniture.apk"

    const val BUSINESS_NAME = "Mwenda Furniture Works"
    const val BUSINESS_PHONE = "+255 746 916 874"
    const val BUSINESS_LOCATION = "Ikuti, mkabala na kanisa la FCPT, Mbeya, Tanzania"

    private val DRIVE_FILE_REGEX = Regex("""drive\.google\.com/file/d/([a-zA-Z0-9_-]+)""")
    private val DRIVE_ID_QUERY_REGEX = Regex("""drive\.google\.com/(?:open|uc)\?.*[?&]?id=([a-zA-Z0-9_-]+)""")

    fun normalizeUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().removeSuffix("/")
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun getDownloadPageUrl(baseUrl: String = DEFAULT_DOWNLOAD_URL): String {
        return normalizeUrl(baseUrl).ifBlank { DEFAULT_DOWNLOAD_URL }
    }

    fun getApkDirectUrl(baseUrl: String = DEFAULT_DOWNLOAD_URL): String {
        val clean = normalizeUrl(baseUrl).ifBlank { DEFAULT_DOWNLOAD_URL }

        DRIVE_FILE_REGEX.find(clean)?.groupValues?.getOrNull(1)?.let { fileId ->
            return "https://drive.google.com/uc?export=download&id=$fileId"
        }
        DRIVE_ID_QUERY_REGEX.find(clean)?.groupValues?.getOrNull(1)?.let { fileId ->
            return "https://drive.google.com/uc?export=download&id=$fileId"
        }

        val lower = clean.lowercase()
        val pathBeforeQuery = lower.substringBefore('?').substringBefore('#')
        if (pathBeforeQuery.endsWith(".apk") ||
            pathBeforeQuery.endsWith(".html") ||
            lower.contains("?") ||
            lower.contains("play.google.com") ||
            lower.contains("drive.google.com") ||
            lower.contains("firebasestorage.googleapis.com") ||
            lower.contains("dropbox.com") ||
            lower.contains("github.com")
        ) {
            return clean
        }

        val withoutDownload = clean.removeSuffix("/download").removeSuffix("/download.html")
        return "$withoutDownload/$DEFAULT_APK_FILENAME"
    }

    /**
     * Build separate sharing text for an individual furniture item.
     * CRITICAL: Must NEVER contain an app download link, APK instructions, or preview links.
     */
    fun buildProductShareMessage(product: Furniture): String {
        val description = product.description.trim().ifBlank {
            "Samani bora na imara ya mbao halisi iliyotengenezwa kwa ustadi na ubora wa kudumu."
        }

        val builder = StringBuilder()
        builder.append("MWENDA FURNITURE WORKS\n\n")
        builder.append("🪑 Samani: ${product.name}\n\n")
        builder.append("💰 Bei: ${product.formattedPriceTzs()}\n\n")
        builder.append("📝 Maelezo: $description\n\n")

        if (product.dimensions.isNotBlank()) {
            builder.append("📏 Vipimo: ${product.dimensions}\n\n")
        }

        if (product.woodType.isNotBlank()) {
            builder.append("🪵 Material: ${product.woodType}\n\n")
        }

        builder.append("📦 Upatikanaji: Inapatikanana (Oda maalum na za haraka zinapokelewa)\n\n".replace("Inapatikanana", "Inapatikana"))
        builder.append("📞 Kwa maelezo zaidi au kuagiza, wasiliana na Mwenda Furniture Works.\n\n")
        builder.append("Simu: $BUSINESS_PHONE\n")
        builder.append("Mahali: $BUSINESS_LOCATION")

        return builder.toString()
    }

    /**
     * Share an individual furniture item with its image attachment and full details.
     * Guaranteed NOT to include any app download links or APK instructions.
     */
    fun shareProduct(context: Context, product: Furniture, @Suppress("UNUSED_PARAMETER") downloadUrl: String = "") {
        try {
            val message = buildProductShareMessage(product)
            val imageStorageManager = ImageStorageManager(context)
            val imageUri = imageStorageManager.getImageUriForSharing(product)

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                if (imageUri != null) {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, imageUri)
                    putExtra(Intent.EXTRA_TEXT, message)
                    clipData = ClipData.newRawUri(product.name, imageUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                }
            }

            val chooser = Intent.createChooser(sendIntent, "Sambaza ${product.name} (Picha na Maelezo):")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

            if (imageUri != null) {
                grantUriReadPermissions(context, chooser, imageUri)
            }

            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Haikuweza kushiriki samani: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Build separate sharing text for downloading the entire app.
     * Guaranteed NOT to contain any specific product details.
     */
    fun buildAppShareMessage(downloadUrl: String): String {
        val cleanUrl = normalizeUrl(downloadUrl).ifBlank { getDownloadPageUrl(DEFAULT_DOWNLOAD_URL) }

        return """
            MWENDA FURNITURE APP

            Karibu Mwenda Furniture Works!

            Pakua Mwenda Furniture App ili kutazama katalogi yetu ya samani, kuona picha na bei, kuchunguza maelezo ya bidhaa, na kuwasiliana nasi kwa urahisi.

            Pakua app hapa:
            $cleanUrl
        """.trimIndent()
    }

    /**
     * Share the app download link.
     */
    fun shareApp(context: Context, downloadUrl: String = DEFAULT_DOWNLOAD_URL) {
        try {
            val message = buildAppShareMessage(downloadUrl)

            val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, message)
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, "Sambaza Mwenda Furniture App kupitia:")
            shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(shareIntent)
        } catch (e: Exception) {
            Toast.makeText(context, "Haikuweza kushiriki app: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Share the actual installed standalone APK file directly via FileProvider (WhatsApp, Google Drive, Bluetooth, Files).
     */
    fun shareApkFile(context: Context) {
        try {
            val sourcePath = context.applicationInfo?.sourceDir
            if (sourcePath.isNullOrBlank()) {
                Toast.makeText(context, "Faili ya APK haikupatikana kwenye kifaa hiki.", Toast.LENGTH_SHORT).show()
                return
            }
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists() || sourceFile.length() == 0L) {
                Toast.makeText(context, "Faili ya APK haipatikani.", Toast.LENGTH_SHORT).show()
                return
            }

            val sharedApkDir = File(context.cacheDir, "shared_apk").apply {
                if (!exists()) mkdirs()
            }
            val targetApk = File(sharedApkDir, DEFAULT_APK_FILENAME)
            if (!targetApk.exists() || targetApk.length() != sourceFile.length()) {
                sourceFile.copyTo(targetApk, overwrite = true)
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetApk
            )

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, apkUri)
                putExtra(Intent.EXTRA_SUBJECT, "$BUSINESS_NAME App ($DEFAULT_APK_FILENAME)")
                clipData = ClipData.newRawUri(DEFAULT_APK_FILENAME, apkUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(sendIntent, "Tuma Faili ya MwendaFurniture.apk kupitia:")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            grantUriReadPermissions(context, chooser, apkUri)

            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Haikuweza kutuma faili ya APK: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareViaWhatsApp(context: Context, downloadUrl: String = DEFAULT_DOWNLOAD_URL) {
        try {
            val message = buildAppShareMessage(downloadUrl)
            val encoded = java.net.URLEncoder.encode(message, "UTF-8")
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?text=$encoded")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            shareApp(context, downloadUrl)
        }
    }

    fun openDownloadPage(context: Context, downloadUrl: String = DEFAULT_DOWNLOAD_URL) {
        try {
            val targetUrl = normalizeUrl(downloadUrl)
            if (targetUrl.isBlank()) {
                Toast.makeText(context, "Tafadhali weka link rasmi ya kupakua app kwenye Mipangilio ya Admin.", Toast.LENGTH_LONG).show()
                return
            }
            Toast.makeText(context, "Inafungua ukurasa wa kupakua:\n$targetUrl", Toast.LENGTH_SHORT).show()
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Haikuweza kufungua kivinjari: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun openDirectApkDownload(context: Context, downloadUrl: String = DEFAULT_DOWNLOAD_URL) {
        try {
            val clean = normalizeUrl(downloadUrl)
            if (clean.isBlank()) {
                Toast.makeText(context, "Tafadhali weka link rasmi ya kupakua app kwenye Mipangilio ya Admin.", Toast.LENGTH_LONG).show()
                return
            }
            val targetUrl = getApkDirectUrl(clean).ifBlank { clean }
            Toast.makeText(context, "Inapakua APK rasmi:\n$targetUrl", Toast.LENGTH_SHORT).show()
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Haikuweza kuanza upakuaji: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun grantUriReadPermissions(context: Context, chooserIntent: Intent, uri: Uri) {
        val resInfoList = context.packageManager.queryIntentActivities(
            chooserIntent,
            PackageManager.MATCH_DEFAULT_ONLY
        )
        for (resolveInfo in resInfoList) {
            val packageName = resolveInfo.activityInfo.packageName
            context.grantUriPermission(packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
