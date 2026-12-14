package com.example.ui.browser

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.webmaster.WebmasterDataParser
import com.example.ui.theme.BinaryCyan
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.FlameOrangeBright
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PrivacyEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun WebmasterStorageTabContent(
    state: WebmasterState,
    hasActivePage: Boolean,
    onRefreshStorage: () -> Unit,
    onSetCookie: (String) -> Unit,
    onClearCookies: () -> Unit,
    onSetStorageItem: (Boolean, String, String) -> Unit,
    onRemoveStorageItem: (Boolean, String) -> Unit
) {
    var cookieDraft by remember { mutableStateOf("") }
    var storageKeyDraft by remember { mutableStateOf("") }
    var storageValDraft by remember { mutableStateOf("") }
    var targetIsLocal by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الكوكيز والتخزين المحلي للموقع",
                    style = MaterialTheme.typography.titleSmall
                )
                OutlinedButton(
                    onClick = onRefreshStorage,
                    enabled = hasActivePage,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تحديث")
                }
            }
        }

        if (!hasActivePage) {
            item {
                WebmasterInfoPlaceholder("افتح أي موقع ويب أولاً لقراءة وتعديل ملفات Cookies و localStorage و sessionStorage.")
            }
            return@LazyColumn
        }

        // Cookies Section
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.Cookie, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                            Text("Cookies الحالية", style = MaterialTheme.typography.titleSmall)
                        }
                        IconButton(
                            onClick = onClearCookies,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "مسح الكوكيز", tint = DangerCrimson)
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = state.cookiesString.ifBlank { "(لا توجد كوكيز لهذا الموقع)" },
                            style = MonoCodeStyle.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = cookieDraft,
                            onValueChange = { cookieDraft = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("webmaster_cookie_input"),
                            singleLine = true,
                            placeholder = { Text("key=value; path=/", style = MonoCodeStyle) },
                            textStyle = MonoCodeStyle
                        )
                    }

                    Button(
                        onClick = {
                            if (cookieDraft.isNotBlank()) {
                                onSetCookie(cookieDraft)
                                cookieDraft = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("webmaster_set_cookie_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة / تعديل Cookie")
                    }
                }
            }
        }

        // Add / Edit localStorage or sessionStorage item
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BinaryCyan.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.Storage, contentDescription = null, tint = BinaryCyan, modifier = Modifier.size(18.dp))
                        Text("تعديل localStorage / sessionStorage", style = MaterialTheme.typography.titleSmall)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { targetIsLocal = true },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, if (targetIsLocal) BinaryCyan else MaterialTheme.colorScheme.outline)
                        ) {
                            Text("localStorage", color = if (targetIsLocal) BinaryCyan else MaterialTheme.colorScheme.onSurface)
                        }
                        OutlinedButton(
                            onClick = { targetIsLocal = false },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, if (!targetIsLocal) BinaryCyan else MaterialTheme.colorScheme.outline)
                        ) {
                            Text("sessionStorage", color = if (!targetIsLocal) BinaryCyan else MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = storageKeyDraft,
                            onValueChange = { storageKeyDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("Key", style = MonoCodeStyle) },
                            textStyle = MonoCodeStyle
                        )
                        OutlinedTextField(
                            value = storageValDraft,
                            onValueChange = { storageValDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("Value", style = MonoCodeStyle) },
                            textStyle = MonoCodeStyle
                        )
                    }

                    Button(
                        onClick = {
                            if (storageKeyDraft.isNotBlank()) {
                                onSetStorageItem(targetIsLocal, storageKeyDraft, storageValDraft)
                                storageKeyDraft = ""
                                storageValDraft = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("webmaster_save_storage_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BinaryCyan.copy(alpha = 0.2f),
                            contentColor = BinaryCyan
                        )
                    ) {
                        Text("حفظ في ${if (targetIsLocal) "localStorage" else "sessionStorage"}")
                    }
                }
            }
        }

        // localStorage list
        item {
            Text(
                text = "localStorage (${state.localStorageItems.size})",
                style = MaterialTheme.typography.titleSmall,
                color = BinaryCyan
            )
        }
        if (state.localStorageItems.isEmpty()) {
            item {
                Text("فارغ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(state.localStorageItems, key = { "l_${it.key}" }) { item ->
                StorageKeyValueCard(
                    item = item,
                    onDelete = { onRemoveStorageItem(true, item.key) }
                )
            }
        }

        // sessionStorage list
        item {
            Text(
                text = "sessionStorage (${state.sessionStorageItems.size})",
                style = MaterialTheme.typography.titleSmall,
                color = PrivacyEmerald
            )
        }
        if (state.sessionStorageItems.isEmpty()) {
            item {
                Text("فارغ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(state.sessionStorageItems, key = { "s_${it.key}" }) { item ->
                StorageKeyValueCard(
                    item = item,
                    onDelete = { onRemoveStorageItem(false, item.key) }
                )
            }
        }
    }
}

@Composable
private fun StorageKeyValueCard(
    item: StorageItem,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.key,
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                        color = BinaryCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.value,
                        style = MonoCodeStyle.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = DangerCrimson)
            }
        }
    }
}

@Composable
fun WebmasterSeoTabContent(
    state: WebmasterState,
    hasActivePage: Boolean,
    onRunSeoAudit: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("فحص محركات البحث والبنية (SEO)", style = MaterialTheme.typography.titleSmall)
                Button(
                    onClick = onRunSeoAudit,
                    enabled = hasActivePage,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("webmaster_run_seo_button")
                ) {
                    Icon(Icons.Rounded.QueryStats, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("فحص الآن")
                }
            }
        }

        if (!hasActivePage) {
            item {
                WebmasterInfoPlaceholder("افتح أي موقع ويب لتشغيل فحص SEO وتحليل العناوين والوسوم والروابط.")
            }
            return@LazyColumn
        }

        if (state.isLoading && state.seoReport == null) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
            }
            return@LazyColumn
        }

        val report = state.seoReport
        if (report == null) {
            item {
                WebmasterInfoPlaceholder("اضغط «فحص الآن» لاستخراج تقرير SEO الكامل للصفحة.")
            }
            return@LazyColumn
        }

        val seoScore = WebmasterDataParser.computeSeoScore(report)
        item {
            SeoFieldCard("تقييم SEO العام للصفحة", "$seoScore / 100")
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SeoMetricChip("H1", "${report.h1Count}", Modifier.weight(1f), if (report.h1Count == 1) PrivacyEmerald else WarningAmber)
                SeoMetricChip("H2", "${report.h2Count}", Modifier.weight(1f), BinaryCyan)
                SeoMetricChip("روابط", "${report.linkCount}", Modifier.weight(1f), MaterialTheme.colorScheme.primary)
                SeoMetricChip("صور", "${report.imgCount}", Modifier.weight(1f), FlameOrangeBright)
            }
        }

        item {
            SeoFieldCard("العنوان (Title • ${report.title.length} حرف)", report.title.ifBlank { "(فارغ)" })
        }
        item {
            SeoFieldCard("الوصف (Meta Description)", report.description.ifBlank { "(غير موجود)" })
        }
        item {
            SeoFieldCard("الرابط الأساسي (Canonical)", report.canonical.ifBlank { "(غير محدد)" })
        }
        item {
            SeoFieldCard(
                "Viewport / Robots / Lang / Scripts",
                "viewport=${report.viewport.ifBlank { "-" }} | robots=${report.robots.ifBlank { "default" }} | lang=${report.lang.ifBlank { "-" }} | scripts=${report.scriptCount} | missingAlt=${report.imgsMissingAlt}"
            )
        }

        item {
            Text(
                text = "وسوم Meta المكتشفة (${report.metaTags.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        items(report.metaTags) { meta ->
            SeoFieldCard(meta.name, meta.content)
        }
    }
}

@Composable
private fun SeoMetricChip(
    label: String,
    value: String,
    modifier: Modifier,
    accent: androidx.compose.ui.graphics.Color
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SeoFieldCard(title: String, value: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = BinaryCyan)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(value, style = MonoCodeStyle.copy(fontSize = 11.sp))
            }
        }
    }
}

@Composable
fun WebmasterInfoPlaceholder(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp)
        )
    }
}
