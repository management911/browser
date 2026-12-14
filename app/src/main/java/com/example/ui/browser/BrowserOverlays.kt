package com.example.ui.browser

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.binary.BinaryCodec
import com.example.data.local.BinarySnapshotEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.DohProvider
import com.example.data.local.PrivacySettings
import com.example.data.local.SearchEngine
import com.example.data.local.UserAgentMode
import com.example.data.privacy.PrivacyGrade
import com.example.ui.theme.BinaryCyan
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.FlameOrangeBright
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PrivacyEmerald
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyDashboardSheet(
    tab: BrowserTab,
    settings: PrivacySettings,
    dohState: DohState,
    onDismiss: () -> Unit,
    onToggleTrackerBlocking: (Boolean) -> Unit,
    onToggleAdBlocking: (Boolean) -> Unit,
    onToggleStealthMode: (Boolean) -> Unit,
    onToggleHttpsUpgrade: (Boolean) -> Unit,
    onOpenRsaInspector: () -> Unit,
    onOpenDohSettings: () -> Unit
) {
    BackHandler { onDismiss() }

    val gradeColor = when (tab.privacyGrade) {
        PrivacyGrade.A -> PrivacyEmerald
        PrivacyGrade.B -> BinaryCyan
        PrivacyGrade.C -> WarningAmber
        PrivacyGrade.D -> DangerCrimson
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(gradeColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.privacyGrade.letter,
                        style = MaterialTheme.typography.headlineSmall,
                        color = gradeColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "درع الخصوصية • ${tab.privacyGrade.labelAr}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (tab.isHome) "صفحة البداية الخاصة" else tab.url,
                        style = MonoCodeStyle.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isHttps = tab.isHome || tab.url.startsWith("https://", ignoreCase = true)
                        Icon(
                            imageVector = if (isHttps) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = null,
                            tint = if (isHttps) PrivacyEmerald else WarningAmber
                        )
                        Text(
                            text = if (isHttps) "اتصال مشفر (HTTPS)" else "تحذير: اتصال غير مشفر (HTTP)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("حظر المتعقبات والإعلانات", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.trackerBlockingEnabled,
                            onCheckedChange = onToggleTrackerBlocking,
                            modifier = Modifier.testTag("dashboard_tracker_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("حظر الإعلانات والنوافذ المنبثقة", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.adBlockingEnabled,
                            onCheckedChange = onToggleAdBlocking,
                            modifier = Modifier.testTag("dashboard_adblock_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("وضع التخفي ومنع البصمة (Stealth)", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.stealthModeEnabled,
                            onCheckedChange = onToggleStealthMode,
                            modifier = Modifier.testTag("dashboard_stealth_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("ترقية الروابط تلقائياً إلى HTTPS", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.httpsUpgradeEnabled,
                            onCheckedChange = onToggleHttpsUpgrade
                        )
                    }

                    if (settings.stealthModeEnabled) {
                        Text(
                            text = "حماية الشبكة: منع تسرب IP المحلي عبر WebRTC، وعنوان MAC معزول بنظام أندرويد (إخفاء IP الخارجي يتطلب VPN أو Tor).",
                            style = MaterialTheme.typography.bodySmall,
                            color = BinaryCyan
                        )
                    }
                }
            }

            // DoH Status + Quick Entry
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenDohSettings)
                    .testTag("dashboard_open_doh_button"),
                color = BinaryCyan.copy(alpha = 0.11f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BinaryCyan.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.Dns, contentDescription = null, tint = BinaryCyan)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DNS الآمن: ${settings.dohProvider.displayNameAr}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        val probe = dohState.lastActiveSiteProbe ?: dohState.resultsByProvider[settings.dohProvider]
                        val sub = if (probe != null && probe.isSuccess && probe.latencyMs != null) {
                            "${probe.testDomain} • ${probe.latencyMs} ms • ${probe.resolvedIps.firstOrNull() ?: ""}"
                        } else {
                            "اضغط لفحص زمن الاستجابة الحي (Cloudflare / Google / Quad9)"
                        }
                        Text(
                            text = sub,
                            style = MonoCodeStyle.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Outlined.Speed, contentDescription = "فحص السرعة", tint = BinaryCyan)
                }
            }

            Button(
                onClick = onOpenRsaInspector,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("dashboard_open_rsa_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrivacyEmerald.copy(alpha = 0.16f),
                    contentColor = PrivacyEmerald
                )
            ) {
                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("تفقد حماية RSA / الشهادة والتعديل عليها")
            }

            Text(
                text = "المتعقبات المحظورة في هذه الصفحة (${tab.blockedTrackers.size}):",
                style = MaterialTheme.typography.titleSmall
            )

            if (tab.blockedTrackers.isEmpty()) {
                Text(
                    text = "لم يتم رصد محاولات تتبع خارجية حتى الآن.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(tab.blockedTrackers) { tracker ->
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tracker.host,
                                    style = MonoCodeStyle.copy(fontSize = 12.sp),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tracker.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FlameOrangeBright
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabSwitcherOverlay(
    tabs: List<BrowserTab>,
    activeTabId: String,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onBurnAll: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                    Text(
                        text = "التبويبات المفتوحة (${tabs.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(
                        onClick = onBurnAll,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tabs_burn_all_button")
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = "حرق الكل",
                            tint = FlameOrangeBright
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val isSelected = tab.id == activeTabId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTab(tab.id) }
                            .testTag("tab_item_${tab.id}"),
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (tab.isBinaryModified) Icons.Outlined.Code else Icons.Outlined.Public,
                                contentDescription = null,
                                tint = if (tab.isBinaryModified) BinaryCyan else MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (tab.isHome) "صفحة البداية الخاصة" else tab.url,
                                    style = MonoCodeStyle.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onCloseTab(tab.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "إغلاق التبويب")
                            }
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(14.dp)
                ) {
                    Button(
                        onClick = onNewTab,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("new_tab_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تبويب خاص جديد")
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarksAndSnapshotsOverlay(
    bookmarks: List<BookmarkEntity>,
    snapshots: List<BinarySnapshotEntity>,
    onOpenUrl: (String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onOpenSnapshot: (BinarySnapshotEntity) -> Unit,
    onDeleteSnapshot: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    var selectedTab by remember { mutableIntStateOf(0) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                        }
                        Text(
                            text = "المفضلة ونسخ البيناري",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("المفضلة (${bookmarks.size})") }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("نسخ البيناري (${snapshots.size})") }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    if (bookmarks.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "لا توجد مواقع مفضلة بعد",
                                subtitle = "أضف أي موقع من قائمة الخيارات أثناء التصفح."
                            )
                        }
                    } else {
                        items(bookmarks, key = { it.id }) { bm ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenUrl(bm.url) },
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Bookmarks, contentDescription = null, tint = FlameOrangeBright)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bm.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(bm.url, style = MonoCodeStyle.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (snapshots.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "لا توجد نسخ بيناري محفوظة",
                                subtitle = "افتح مختبر البيناري وعدّل أي موقع ثم اضغط حفظ لتشغيله في أي وقت."
                            )
                        }
                    } else {
                        items(snapshots, key = { it.id }) { snap ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenSnapshot(snap) },
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Code, contentDescription = null, tint = BinaryCyan)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(snap.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${BinaryCodec.formatByteSize(snap.byteCount)} • ${snap.url}",
                                            style = MonoCodeStyle.copy(fontSize = 11.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSnapshot(snap.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacySettingsOverlay(
    settings: PrivacySettings,
    dohState: DohState,
    onToggleTrackerBlocking: (Boolean) -> Unit,
    onToggleAdBlocking: (Boolean) -> Unit,
    onToggleStealthMode: (Boolean) -> Unit,
    onToggleHttpsUpgrade: (Boolean) -> Unit,
    onToggleBlockThirdPartyCookies: (Boolean) -> Unit,
    onToggleGpc: (Boolean) -> Unit,
    onToggleJavascript: (Boolean) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleWebmasterMode: (Boolean) -> Unit,
    onSelectUserAgentMode: (UserAgentMode) -> Unit,
    onSelectDohProvider: (DohProvider) -> Unit,
    onOpenDohSettings: () -> Unit,
    onOpenSystemWebViewOptions: () -> Unit = {},
    onOpenAbout: () -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                    Text(
                        text = "إعدادات الخصوصية والمحرك",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingToggleRow(
                    title = "حظر المتعقبات والإعلانات",
                    subtitle = "يمنع سكريبتات التتبع الخارجية أثناء التحميل",
                    checked = settings.trackerBlockingEnabled,
                    onCheckedChange = onToggleTrackerBlocking
                )
                SettingToggleRow(
                    title = "حاجب الإعلانات المتقدم وإخفاء البانرات",
                    subtitle = "يحظر شبكات الإعلانات والنوافذ المنبثقة ويخفي مساحات الإعلان داخل الصفحات",
                    checked = settings.adBlockingEnabled,
                    onCheckedChange = onToggleAdBlocking
                )
                SettingToggleRow(
                    title = "وضع التخفي ومنع البصمة الرقمية",
                    subtitle = "تصفح بدون تخزين مؤقت أو بيانات نماذج مع حماية Canvas وBeacon وWebDriver",
                    checked = settings.stealthModeEnabled,
                    onCheckedChange = onToggleStealthMode
                )
                SettingToggleRow(
                    title = "الترقية التلقائية إلى HTTPS",
                    subtitle = "يحول الروابط غير المشفرة إلى HTTPS تلقائياً",
                    checked = settings.httpsUpgradeEnabled,
                    onCheckedChange = onToggleHttpsUpgrade
                )
                SettingToggleRow(
                    title = "حظر ملفات الطرف الثالث (Cookies)",
                    subtitle = "يمنع تتبعك بين المواقع المختلفة",
                    checked = settings.blockThirdPartyCookies,
                    onCheckedChange = onToggleBlockThirdPartyCookies
                )
                SettingToggleRow(
                    title = "إرسال إشارة Global Privacy Control",
                    subtitle = "يرسل ترويسة Sec-GPC: 1 لرفض بيع بياناتك",
                    checked = settings.gpcEnabled,
                    onCheckedChange = onToggleGpc
                )
                SettingToggleRow(
                    title = "تفعيل JavaScript",
                    subtitle = "ضروري لتشغيل معظم المواقع والتقاط العناصر",
                    checked = settings.javascriptEnabled,
                    onCheckedChange = onToggleJavascript
                )
                SettingToggleRow(
                    title = "الوضع الداكن (Obsidian)",
                    subtitle = "واجهة مريحة للعين ومناسبة لقراءة الشيفرات",
                    checked = settings.darkModeEnabled,
                    onCheckedChange = onToggleDarkMode
                )
                SettingToggleRow(
                    title = "وضع الويب ماستر (صلاحيات كاملة)",
                    subtitle = "يفتح وحدة JS، مراقب الشبكة، الكوكيز، فحص SEO، و WebView DevTools",
                    checked = settings.webmasterModeEnabled,
                    onCheckedChange = onToggleWebmasterMode
                )

                if (settings.webmasterModeEnabled) {
                    Text(
                        text = "هوية المتصفح (User-Agent)",
                        style = MaterialTheme.typography.titleSmall,
                        color = BinaryCyan
                    )
                    UserAgentMode.entries.forEach { mode ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectUserAgentMode(mode) },
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (settings.userAgentMode == mode) BinaryCyan
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.userAgentMode == mode,
                                    onClick = { onSelectUserAgentMode(mode) }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(mode.displayNameAr, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "DNS الآمن عبر HTTPS (DoH)",
                        style = MaterialTheme.typography.titleSmall,
                        color = BinaryCyan
                    )
                    TextButton(
                        onClick = onOpenDohSettings,
                        modifier = Modifier.testTag("settings_open_doh_benchmark_button")
                    ) {
                        Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(16.dp), tint = BinaryCyan)
                        Spacer(Modifier.width(4.dp))
                        Text("قياس السرعة الحي", color = BinaryCyan)
                    }
                }

                DohProvider.entries.forEach { provider ->
                    val probe = dohState.resultsByProvider[provider]
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectDohProvider(provider) },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (settings.dohProvider == provider) BinaryCyan
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.dohProvider == provider,
                                onClick = { onSelectDohProvider(provider) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.displayNameAr, style = MaterialTheme.typography.bodyMedium)
                                if (provider.endpointUrl.isNotBlank()) {
                                    Text(
                                        text = provider.endpointUrl,
                                        style = MonoCodeStyle.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (probe?.isSuccess == true && probe.latencyMs != null) {
                                Text(
                                    text = "${probe.latencyMs} ms",
                                    style = MonoCodeStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = if (probe.latencyMs < 100) PrivacyEmerald else BinaryCyan
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = "محرك البحث الافتراضي",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                SearchEngine.entries.forEach { engine ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectSearchEngine(engine) },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (settings.searchEngine == engine) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.searchEngine == engine,
                                onClick = { onSelectSearchEngine(engine) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(engine.displayName, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenSystemWebViewOptions)
                        .testTag("settings_open_system_webview_card"),
                    color = PrivacyEmerald.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PrivacyEmerald.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Android, contentDescription = null, tint = PrivacyEmerald)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("خيارات Android System WebView", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "إعدادات المحرك، حجم النص، الكاش، Safe Browsing وأدوات النظام",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenAbout)
                        .testTag("settings_open_about_card"),
                    color = FlameOrangeBright.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, FlameOrangeBright.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = FlameOrangeBright)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("حول التطبيق ومشاركته (APK)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "تم التطوير بواسطة مستور الحربي",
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

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun FireConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = FlameOrangeBright,
                modifier = Modifier.size(36.dp)
            )
        },
        title = { Text("حرق جميع بيانات التصفح؟") },
        text = {
            Text(
                "سيتم إغلاق كافة التبويبات ومسح ملفات تعريف الارتباط، السجل المؤقت، والتخزين المحلي للمواقع فوراً.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = FlameOrangeBright,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("fire_confirm_button")
            ) {
                Text("حرق الكل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
