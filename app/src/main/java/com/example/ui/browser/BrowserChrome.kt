package com.example.ui.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.privacy.PrivacyGrade
import com.example.ui.theme.BinaryCyan
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.FlameOrangeBright
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PrivacyEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun BrowserTopBar(
    tab: BrowserTab,
    isBookmarked: Boolean,
    webmasterModeEnabled: Boolean,
    stealthModeEnabled: Boolean,
    isElementPickerActive: Boolean,
    isImagePickerActive: Boolean,
    onNavigate: (String) -> Unit,
    onReloadOrStop: () -> Unit,
    onOpenPrivacyDashboard: () -> Unit,
    onOpenBinaryStudio: () -> Unit,
    onOpenWebmasterSuite: () -> Unit,
    onCancelElementPicker: () -> Unit,
    onCancelImagePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    var addressDraft by remember(tab.id, tab.url) { mutableStateOf(tab.url) }
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(tab.url) {
        if (!isFocused) {
            addressDraft = tab.url
        }
    }

    val shieldTint = when (tab.privacyGrade) {
        PrivacyGrade.A -> PrivacyEmerald
        PrivacyGrade.B -> BinaryCyan
        PrivacyGrade.C -> WarningAmber
        PrivacyGrade.D -> DangerCrimson
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Privacy Shield Grade Badge
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenPrivacyDashboard)
                        .testTag("privacy_shield_button"),
                    color = shieldTint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, shieldTint.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "درع الخصوصية",
                            tint = shieldTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tab.privacyGrade.letter,
                            style = MaterialTheme.typography.labelLarge,
                            color = shieldTint
                        )
                        if (stealthModeEnabled) {
                            Icon(
                                imageVector = Icons.Outlined.VisibilityOff,
                                contentDescription = "وضع التخفي نشط",
                                tint = BinaryCyan,
                                modifier = Modifier
                                    .size(14.dp)
                                    .testTag("stealth_mode_indicator")
                            )
                        }
                        if (tab.blockedTrackers.isNotEmpty()) {
                            Text(
                                text = "${tab.blockedTrackers.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Address / Omnibox Pill (LTR input for URLs)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isFocused) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!tab.isHome) {
                            Icon(
                                imageVector = if (tab.url.startsWith("https://", ignoreCase = true)) {
                                    Icons.Outlined.Lock
                                } else {
                                    Icons.Outlined.LockOpen
                                },
                                contentDescription = null,
                                tint = if (tab.url.startsWith("https://", ignoreCase = true)) {
                                    PrivacyEmerald
                                } else WarningAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (addressDraft.isEmpty()) {
                                    Text(
                                        text = "ابحث أو أدخل رابطاً...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = addressDraft,
                                    onValueChange = { addressDraft = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isFocused = it.isFocused }
                                        .testTag("omnibox_url_input"),
                                    singleLine = true,
                                    textStyle = MonoCodeStyle.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = MaterialTheme.typography.bodyMedium.fontSize
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Uri,
                                        imeAction = ImeAction.Go
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onGo = {
                                            focusManager.clearFocus()
                                            onNavigate(addressDraft)
                                        }
                                    )
                                )
                            }
                        }

                        if (!tab.isHome) {
                            IconButton(
                                onClick = {
                                    if (isFocused) {
                                        addressDraft = ""
                                    } else {
                                        onReloadOrStop()
                                    }
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("omnibox_reload_button")
                            ) {
                                Icon(
                                    imageVector = when {
                                        isFocused -> Icons.Rounded.Close
                                        tab.isLoading -> Icons.Rounded.Close
                                        else -> Icons.Outlined.Refresh
                                    },
                                    contentDescription = if (tab.isLoading) "إيقاف" else "تحديث",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Prominent "01" Binary Studio Button
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenBinaryStudio)
                        .testTag("open_binary_studio_button"),
                    color = if (tab.isBinaryModified) {
                        BinaryCyan.copy(alpha = 0.25f)
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "01",
                            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = "قراءة وتعديل البيناري",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (webmasterModeEnabled) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenWebmasterSuite)
                            .testTag("webmaster_badge_button"),
                        color = PrivacyEmerald.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, PrivacyEmerald.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = "أدوات الويب ماستر",
                                tint = PrivacyEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "WM",
                                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                color = PrivacyEmerald
                            )
                        }
                    }
                }
            }

            // Element Picker active banner
            AnimatedVisibility(visible = isElementPickerActive, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "انقر على أي نص أو عنصر في الموقع لتعديله بالبيناري",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        TextButton(
                            onClick = onCancelElementPicker,
                            modifier = Modifier.testTag("cancel_element_picker_button")
                        ) {
                            Text("إلغاء")
                        }
                    }
                }
            }

            // Image Picker active banner
            AnimatedVisibility(visible = isImagePickerActive, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "انقر على أي صورة في الموقع لاستبدالها بصورة أخرى",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        TextButton(
                            onClick = onCancelImagePicker,
                            modifier = Modifier.testTag("cancel_image_picker_button")
                        ) {
                            Text("إلغاء")
                        }
                    }
                }
            }

            // Progress Bar
            if (!tab.isHome && tab.isLoading) {
                LinearProgressIndicator(
                    progress = { (tab.progress.coerceIn(5, 100)) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent
                )
            }
        }
    }
}

@Composable
fun BrowserBottomBar(
    tab: BrowserTab,
    tabCount: Int,
    isBookmarked: Boolean,
    webmasterModeEnabled: Boolean,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onGoHome: () -> Unit,
    onFireClick: () -> Unit,
    onOpenTabs: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenBookmarksAndSnapshots: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickElementFromPage: () -> Unit,
    onOpenRsaInspector: () -> Unit,
    onOpenImageReplacer: () -> Unit,
    onOpenSourceViewer: () -> Unit,
    onOpenWebmasterSuite: () -> Unit,
    onToggleDesignMode: () -> Unit,
    onOpenDohSettings: () -> Unit,
    onOpenSystemWebViewOptions: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onGoBack,
                enabled = tab.canGoBack || !tab.isHome,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("nav_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "رجوع"
                )
            }

            IconButton(
                onClick = onGoForward,
                enabled = tab.canGoForward,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("nav_forward_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "للأمام"
                )
            }

            // Iconic Fire Button (DuckDuckGo-style instant data wipe)
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onFireClick)
                    .testTag("fire_burn_button"),
                color = FlameOrangeBright,
                shape = CircleShape,
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = "حرق التبويبات والبيانات",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Tab Switcher Counter Button
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenTabs)
                    .testTag("tabs_switcher_button"),
                color = Color.Transparent,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.8.dp, MaterialTheme.colorScheme.onSurfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$tabCount",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Overflow Menu
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("browser_more_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "المزيد"
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("الصفحة الرئيسية") },
                        leadingIcon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onGoHome()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("مشاهدة وتعديل السورس كود") },
                        leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
                        onClick = {
                            menuExpanded = false
                            onOpenSourceViewer()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("تفقد وتعديل حماية RSA") },
                        leadingIcon = { Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = PrivacyEmerald) },
                        onClick = {
                            menuExpanded = false
                            onOpenRsaInspector()
                        }
                    )
                    if (!tab.isHome) {
                        DropdownMenuItem(
                            text = { Text("تغيير صور الموقع") },
                            leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null, tint = FlameOrangeBright) },
                            onClick = {
                                menuExpanded = false
                                onOpenImageReplacer()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("تحديد عنصر للتعديل بالبيناري") },
                            leadingIcon = { Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
                            onClick = {
                                menuExpanded = false
                                onPickElementFromPage()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isBookmarked) "إزالة من المفضلة" else "إضافة للمفضلة") },
                            leadingIcon = { Icon(Icons.Outlined.BookmarkAdd, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onToggleBookmark()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (webmasterModeEnabled) "لوحة الويب ماستر (مفعّل)" else "وضع الويب ماستر (Webmaster)"
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.AdminPanelSettings,
                                contentDescription = null,
                                tint = if (webmasterModeEnabled) PrivacyEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenWebmasterSuite()
                        }
                    )
                    if (webmasterModeEnabled && !tab.isHome) {
                        DropdownMenuItem(
                            text = { Text("تحرير النصوص الحر (DesignMode)") },
                            leadingIcon = {
                                Icon(Icons.Outlined.EditNote, contentDescription = null, tint = PrivacyEmerald)
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleDesignMode()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("المفضلة ونسخ البيناري") },
                        leadingIcon = { Icon(Icons.Outlined.Bookmarks, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onOpenBookmarksAndSnapshots()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("DNS الآمن (DoH) وقياس السرعة") },
                        leadingIcon = { Icon(Icons.Outlined.Dns, contentDescription = null, tint = BinaryCyan) },
                        onClick = {
                            menuExpanded = false
                            onOpenDohSettings()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("خيارات Android System WebView") },
                        leadingIcon = { Icon(Icons.Outlined.Android, contentDescription = null, tint = PrivacyEmerald) },
                        onClick = {
                            menuExpanded = false
                            onOpenSystemWebViewOptions()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("إعدادات الخصوصية") },
                        leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onOpenSettings()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("حول التطبيق ومشاركته") },
                        leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null, tint = FlameOrangeBright) },
                        onClick = {
                            menuExpanded = false
                            onOpenAbout()
                        }
                    )
                }
            }
        }
    }
}
