package com.example.data.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class AppPackageInfo(
    val appName: String = "BitShield",
    val versionName: String = BuildConfig.VERSION_NAME,
    val versionCode: Int = BuildConfig.VERSION_CODE,
    val packageName: String = BuildConfig.APPLICATION_ID,
    val apkSizeBytes: Long = 0L,
    val isSplitApk: Boolean = false
)

object AppShareHelper {

    const val DEVELOPER_CREDIT_AR = "تم التطوير بواسطة مستور الحربي"

    fun formatApkSize(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.2f MB", mb)
        } else {
            String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }

    fun buildSuggestedApkFileName(versionName: String): String {
        val cleanVersion = versionName.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "1.0" }
        return "BitShield-v$cleanVersion.apk"
    }

    fun getAppPackageInfo(context: Context): AppPackageInfo {
        val appInfo = context.applicationInfo
        val label = appInfo.loadLabel(context.packageManager).toString().takeIf { it.isNotBlank() } ?: "BitShield"
        val sourceFile = appInfo.publicSourceDir?.let { File(it) }
        val sizeBytes = if (sourceFile != null && sourceFile.exists()) sourceFile.length() else 0L
        val hasSplits = !appInfo.splitPublicSourceDirs.isNullOrEmpty()
        return AppPackageInfo(
            appName = label,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            packageName = context.packageName,
            apkSizeBytes = sizeBytes,
            isSplitApk = hasSplits
        )
    }

    suspend fun prepareShareableApkUri(context: Context): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val sourcePath = context.applicationInfo.publicSourceDir
                ?: error("تعذر تحديد مسار حزمة التطبيق")
            val sourceFile = File(sourcePath)
            require(sourceFile.exists() && sourceFile.canRead()) {
                "تعذر قراءة ملف APK الخاص بالتطبيق"
            }

            val shareDir = File(context.cacheDir, "shared_apk").apply { mkdirs() }
            // Clean older cached APKs before copying the fresh one
            shareDir.listFiles()?.forEach { old -> old.delete() }

            val targetFile = File(shareDir, buildSuggestedApkFileName(BuildConfig.VERSION_NAME))
            sourceFile.copyTo(targetFile, overwrite = true)

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile
            )
        }
    }

    suspend fun exportApkToUri(context: Context, destinationUri: Uri): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val sourcePath = context.applicationInfo.publicSourceDir
                ?: error("تعذر تحديد مسار حزمة التطبيق")
            val sourceFile = File(sourcePath)
            require(sourceFile.exists() && sourceFile.canRead()) {
                "تعذر قراءة ملف APK الخاص بالتطبيق"
            }
            var totalBytes = 0L
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    totalBytes = input.copyTo(out)
                }
            } ?: error("تعذر فتح وجهة الحفظ")
            totalBytes
        }
    }

    fun buildApkShareChooserIntent(apkUri: Uri, info: AppPackageInfo): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, apkUri)
            putExtra(Intent.EXTRA_SUBJECT, "${info.appName} v${info.versionName} (APK)")
            putExtra(
                Intent.EXTRA_TEXT,
                "تطبيق ${info.appName} - متصفح الخصوصية وأدوات المطورين\n$DEVELOPER_CREDIT_AR\nبعد استلام ملف APK على الجهاز الآخر، افتحه لإكمال التثبيت عبر مثبّت النظام."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "إرسال ملف التطبيق (APK) إلى جهاز آخر")
    }

    fun buildTextShareChooserIntent(info: AppPackageInfo): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${info.appName} v${info.versionName}")
            putExtra(
                Intent.EXTRA_TEXT,
                "${info.appName} (الإصدار ${info.versionName})\nمتصفح الخصوصية، حظر الإعلانات والمتعقبات، DNS الآمن (DoH)، ومختبر البيناري وأدوات الويب ماستر.\n$DEVELOPER_CREDIT_AR"
            )
        }
        return Intent.createChooser(sendIntent, "مشاركة معلومات التطبيق")
    }
}
