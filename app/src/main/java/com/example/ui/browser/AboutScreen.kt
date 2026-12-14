package com.example.ui.browser

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.SendToMobile
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.share.AppShareHelper
import com.example.ui.theme.BinaryCyan
import com.example.ui.theme.FlameOrangeBright
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PrivacyEmerald
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch

@Composable
fun AboutScreen(
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pkgInfo = remember(context) { AppShareHelper.getAppPackageInfo(context) }
    var isWorking by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val exportApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isWorking = true
                val res = AppShareHelper.exportApkToUri(context, uri)
                isWorking = false
                res.onSuccess { bytes ->
                    val msg = "تم حفظ ملف التثبيت (${AppShareHelper.formatApkSize(bytes)}) بنجاح"
                    statusText = msg
                    onShowMessage(msg)
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "تعذر حفظ ملف APK"
                    statusText = msg
                    onShowMessage(msg)
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("about_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = FlameOrangeBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "حول التطبيق ومشاركته",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero App Identity + Developer Credit Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, FlameOrangeBright.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            FlameOrangeBright.copy(alpha = 0.14f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(FlameOrangeBright.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = FlameOrangeBright,
                                    modifier = Modifier.size(36.dp)
                                )
                            }

                            Text(
                                text = pkgInfo.appName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "الإصدار ${pkgInfo.versionName} • متصفح الخصوصية وأدوات المطورين",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Developer Credit Banner
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("about_developer_credit_card"),
                                color = PrivacyEmerald.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, PrivacyEmerald.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = PrivacyEmerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = AppShareHelper.DEVELOPER_CREDIT_AR,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PrivacyEmerald
                                    )
                                }
                            }
                        }
                    }
                }

                // Send & Share App APK to Another Device Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, BinaryCyan.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(BinaryCyan.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.SendToMobile,
                                        contentDescription = null,
                                        tint = BinaryCyan
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "إرسال ومشاركة التطبيق لجهاز آخر",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "صدّر حزمة التطبيق الرسمية بصيغة APK وأرسلها لتثبيتها على أي جهاز أندرويد آخر",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Package Metadata Box
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Android,
                                                contentDescription = null,
                                                tint = PrivacyEmerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = pkgInfo.packageName,
                                                style = MonoCodeStyle.copy(fontSize = 11.sp),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = AppShareHelper.formatApkSize(pkgInfo.apkSizeBytes),
                                            style = MonoCodeStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                            color = BinaryCyan
                                        )
                                    }
                                }
                            }

                            if (pkgInfo.isSplitApk) {
                                Surface(
                                    color = WarningAmber.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "ملاحظة: التطبيق مثبت كحزم مقسّمة (Split APK) على هذا الجهاز؛ قد يتطلب التثبيت على جهاز آخر حزمة APK الكاملة الموحدة.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarningAmber,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    scope.launch {
                                        isWorking = true
                                        val uriRes = AppShareHelper.prepareShareableApkUri(context)
                                        isWorking = false
                                        uriRes.onSuccess { uri ->
                                            val chooser = AppShareHelper.buildApkShareChooserIntent(uri, pkgInfo)
                                            runCatching {
                                                context.startActivity(chooser)
                                                statusText = "تم تجهيز ملف ${AppShareHelper.buildSuggestedApkFileName(pkgInfo.versionName)} للمشاركة"
                                            }.onFailure {
                                                onShowMessage("لا يوجد تطبيق مشاركة متاح على الجهاز")
                                            }
                                        }.onFailure { err ->
                                            val msg = err.localizedMessage ?: "تعذر تجهيز ملف APK للمشاركة"
                                            statusText = msg
                                            onShowMessage(msg)
                                        }
                                    }
                                },
                                enabled = !isWorking,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("about_share_apk_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BinaryCyan,
                                    contentColor = Color.Black
                                )
                            ) {
                                if (isWorking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.Black
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("جاري تجهيز حزمة APK...")
                                } else {
                                    Icon(Icons.AutoMirrored.Outlined.SendToMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("إرسال التطبيق (APK) لجهاز آخر")
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    exportApkLauncher.launch(
                                        AppShareHelper.buildSuggestedApkFileName(pkgInfo.versionName)
                                    )
                                },
                                enabled = !isWorking,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("about_export_apk_button")
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("حفظ نسخة APK على الجهاز للنقل والتثبيت")
                            }

                            TextButton(
                                onClick = {
                                    val chooser = AppShareHelper.buildTextShareChooserIntent(pkgInfo)
                                    runCatching {
                                        context.startActivity(chooser)
                                    }.onFailure {
                                        onShowMessage("تعذر فتح نافذة المشاركة")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("about_share_text_button")
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مشاركة وصف التطبيق نصياً")
                            }

                            if (!statusText.isNullOrBlank()) {
                                Text(
                                    text = statusText.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrivacyEmerald
                                )
                            }
                        }
                    }
                }

                // Installation Guide on Receiving Device
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.InstallMobile,
                                    contentDescription = null,
                                    tint = PrivacyEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "خطوات التثبيت على الجهاز الآخر",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(
                                text = "1. اضغط «إرسال التطبيق (APK) لجهاز آخر» واختر Quick Share أو البلوتوث أو أي تطبيق مراسلة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "2. على الجهاز المستقبِل، افتح ملف ${AppShareHelper.buildSuggestedApkFileName(pkgInfo.versionName)} لتشغيل مثبّت نظام أندرويد وإكمال التثبيت (قد يطلب النظام تفعيل خيار التثبيت من هذا المصدر).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Features Summary Card
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VerifiedUser,
                                    contentDescription = null,
                                    tint = BinaryCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "مزايا متصفح BitShield",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(
                                text = "• تصفح خفي وحظر الإعلانات والمتعقبات مع زر الحرق الفوري للبيانات.\n• DNS مشفر عبر HTTPS (Cloudflare / Google / Quad9) مع فحص سرعة الاستجابة الحي.\n• مختبر البيناري (01) وعارض ومحرر السورس كود وفاحص حماية RSA.\n• وضع الويب ماستر (JS Console، مراقب الشبكة، التخزين، وفحص SEO).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
