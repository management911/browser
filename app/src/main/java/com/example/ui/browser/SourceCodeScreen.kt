package com.example.ui.browser

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.WrapText
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.binary.BinaryCodec
import com.example.ui.theme.BinaryCyan
import com.example.ui.theme.FlameOrangeBright
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PrivacyEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun SourceCodeScreen(
    state: SourceViewerState,
    onClose: () -> Unit,
    onSwitchSourceKind: (SourceKind) -> Unit,
    onWorkingSourceChange: (String) -> Unit,
    onToggleEditMode: (Boolean) -> Unit,
    onToggleWordWrap: () -> Unit,
    onToggleFindReplaceBar: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onReplaceQueryChange: (String) -> Unit,
    onReplaceAll: () -> Unit,
    onFormatHtml: () -> Unit,
    onPasteText: (String, Boolean) -> Unit,
    onCopiedNotify: () -> Unit,
    onResetOriginal: () -> Unit,
    onSaveSnapshot: () -> Unit,
    onExportToUri: (Uri) -> Unit,
    onApplyToLivePage: () -> Unit,
    onOpenInBinaryStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val clipboard = LocalClipboardManager.current
    var showPasteMenu by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            onExportToUri(uri)
        }
    }

    val lines = remember(state.workingSource) {
        if (state.workingSource.isEmpty()) emptyList() else state.workingSource.lines()
    }
    val sourceByteCount = remember(state.workingSource) {
        state.workingSource.toByteArray(Charsets.UTF_8).size
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("close_source_viewer_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "إغلاق السورس كود")
                            }
                            Column {
                                Text(
                                    text = "عارض ومحرر السورس كود",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${lines.size} سطر • ${BinaryCodec.formatByteSize(sourceByteCount)}",
                                    style = MonoCodeStyle.copy(fontSize = 11.sp),
                                    color = PrivacyEmerald
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenInBinaryStudio,
                            modifier = Modifier.testTag("source_to_binary_button")
                        ) {
                            Icon(Icons.Rounded.DataObject, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("بيناري 01", maxLines = 1)
                        }
                    }

                    // Source Kind + Read/Edit Mode Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = state.sourceKind == SourceKind.LIVE_DOM,
                            onClick = { onSwitchSourceKind(SourceKind.LIVE_DOM) },
                            label = { Text("DOM الحي") },
                            leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("source_viewer_live_dom_chip")
                        )
                        FilterChip(
                            selected = state.sourceKind == SourceKind.RAW_HTTP,
                            onClick = { onSwitchSourceKind(SourceKind.RAW_HTTP) },
                            label = { Text("السورس الخام") },
                            leadingIcon = { Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("source_viewer_raw_http_chip")
                        )
                        FilterChip(
                            selected = state.isEditMode,
                            onClick = { onToggleEditMode(!state.isEditMode) },
                            label = { Text(if (state.isEditMode) "وضع القراءة المرقّم" else "وضع التعديل") },
                            leadingIcon = {
                                Icon(
                                    if (state.isEditMode) Icons.Rounded.Visibility else Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("source_toggle_edit_chip")
                        )
                    }

                    // Copy / Paste / Format / Find-Replace / Export Toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = {
                                clipboard.setText(AnnotatedString(state.workingSource))
                                onCopiedNotify()
                            },
                            label = { Text("نسخ الكل") },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("source_copy_all_button")
                        )

                        Box {
                            AssistChip(
                                onClick = { showPasteMenu = true },
                                label = { Text("لصق") },
                                leadingIcon = { Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("source_paste_button")
                            )
                            DropdownMenu(
                                expanded = showPasteMenu,
                                onDismissRequest = { showPasteMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("لصق واستبدال الكل") },
                                    onClick = {
                                        showPasteMenu = false
                                        val txt = clipboard.getText()?.text ?: ""
                                        onPasteText(txt, true)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("لصق وإضافة في النهاية") },
                                    onClick = {
                                        showPasteMenu = false
                                        val txt = clipboard.getText()?.text ?: ""
                                        onPasteText(txt, false)
                                    }
                                )
                            }
                        }

                        AssistChip(
                            onClick = onFormatHtml,
                            label = { Text("تنسيق") },
                            leadingIcon = { Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("source_format_button")
                        )

                        AssistChip(
                            onClick = onToggleFindReplaceBar,
                            label = { Text("بحث واستبدال") },
                            leadingIcon = { Icon(Icons.Outlined.FindReplace, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("source_find_replace_button")
                        )

                        AssistChip(
                            onClick = {
                                val safeName = state.currentTitle
                                    .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                    .take(24)
                                    .ifBlank { "webpage" }
                                exportLauncher.launch("${safeName}_source.html")
                            },
                            label = { Text("حفظ ملف HTML") },
                            leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("source_export_html_button")
                        )

                        if (!state.isEditMode) {
                            AssistChip(
                                onClick = onToggleWordWrap,
                                label = { Text(if (state.wordWrap) "إلغاء الالتفاف" else "التفاف الأسطر") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.WrapText, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }

                    // Find & Replace Bar
                    AnimatedVisibility(visible = state.showFindReplaceBar) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = state.searchQuery,
                                        onValueChange = onSearchQueryChange,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("source_search_input"),
                                        singleLine = true,
                                        textStyle = MonoCodeStyle.copy(fontSize = 12.sp),
                                        placeholder = { Text("بحث في الكود...") },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    OutlinedTextField(
                                        value = state.replaceQuery,
                                        onValueChange = onReplaceQueryChange,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("source_replace_input"),
                                        singleLine = true,
                                        textStyle = MonoCodeStyle.copy(fontSize = 12.sp),
                                        placeholder = { Text("استبدال بـ...") },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    Button(
                                        onClick = onReplaceAll,
                                        enabled = state.searchQuery.isNotEmpty(),
                                        modifier = Modifier.testTag("source_replace_all_button")
                                    ) {
                                        Text("استبدال")
                                    }
                                }
                            }
                        }
                    }

                    if (!state.statusBanner.isNullOrBlank()) {
                        Text(
                            text = state.statusBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Main Source Viewer / Editor Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    state.isLoading -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.tertiary)
                            Text("جاري استخراج السورس كود للصفحة...")
                        }
                    }
                    state.isEditMode -> {
                        if (state.workingSource.length > 50_000) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "حجم السورس كبير (${BinaryCodec.formatByteSize(sourceByteCount)}) — تم تعطيل حقل التحرير النصي الكامل لتفادي تعليق التطبيق.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "يمكنك استخدام «بحث واستبدال» بالأعلى لتعديل أي نص أو وسم فوراً، أو العودة لوضع القراءة المرقّم، أو استخدام مختبر البيناري.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!state.showFindReplaceBar) {
                                            Button(onClick = onToggleFindReplaceBar) {
                                                Icon(Icons.Outlined.FindReplace, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("فتح البحث والاستبدال")
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = state.workingSource,
                                    onValueChange = onWorkingSourceChange,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp)
                                        .testTag("source_code_editor_input"),
                                    textStyle = MonoCodeStyle.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 12.sp,
                                        lineHeight = 19.sp
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                        }
                    }
                    else -> {
                        val hScrollState = rememberScrollState()
                        val filteredIndexed = remember(lines, state.searchQuery) {
                            if (state.searchQuery.isBlank()) {
                                lines.mapIndexed { idx, line -> (idx + 1) to line }
                            } else {
                                lines.mapIndexedNotNull { idx, line ->
                                    if (line.contains(state.searchQuery, ignoreCase = true)) {
                                        (idx + 1) to line
                                    } else null
                                }
                            }
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .let { mod ->
                                        if (state.wordWrap) mod else mod.horizontalScroll(hScrollState)
                                    },
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                itemsIndexed(
                                    items = filteredIndexed,
                                    key = { _, item -> item.first }
                                ) { _, (lineNum, lineText) ->
                                    val displayLine = remember(lineText) {
                                        if (lineText.length > MAX_SOURCE_LINE_DISPLAY_CHARS) {
                                            lineText.take(MAX_SOURCE_LINE_DISPLAY_CHARS) +
                                                " ... (+${lineText.length - MAX_SOURCE_LINE_DISPLAY_CHARS} حرف)"
                                        } else {
                                            lineText
                                        }
                                    }
                                    val highlighted = remember(displayLine, state.searchQuery) {
                                        highlightHtmlLine(
                                            line = displayLine,
                                            searchQuery = state.searchQuery,
                                            tagColor = BinaryCyan,
                                            stringColor = PrivacyEmerald,
                                            attrColor = WarningAmber,
                                            commentColor = Color(0xFF7D8590),
                                            matchHighlightBg = FlameOrangeBright.copy(alpha = 0.35f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .let { mod ->
                                                if (state.wordWrap) mod.fillMaxWidth() else mod.widthIn(min = 320.dp)
                                            }
                                            .clickable {
                                                clipboard.setText(AnnotatedString(lineText))
                                                onCopiedNotify()
                                            }
                                            .padding(vertical = 2.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = lineNum.toString().padStart(4, ' '),
                                            style = MonoCodeStyle.copy(fontSize = 11.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                            modifier = Modifier.width(42.dp)
                                        )
                                        Text(
                                            text = highlighted,
                                            style = MonoCodeStyle.copy(fontSize = 12.sp, lineHeight = 18.sp),
                                            softWrap = state.wordWrap
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sticky Bottom Actions
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onResetOriginal,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("source_reset_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("الأصل", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onSaveSnapshot,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("source_save_snapshot_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حفظ", maxLines = 1)
                    }

                    Button(
                        onClick = onApplyToLivePage,
                        enabled = state.workingSource.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("source_apply_to_page_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FlameOrangeBright,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تطبيق على الموقع", maxLines = 1)
                    }
                }
            }
        }
    }
}

private const val MAX_SOURCE_LINE_DISPLAY_CHARS = 1_200
private val HTML_TAG_REGEX = Regex("</?[a-zA-Z0-9:-]+|/?>")
private val HTML_ATTR_REGEX = Regex("\\s([a-zA-Z0-9:-]+)=")
private val HTML_STRING_REGEX = Regex("\"[^\"]*\"|'[^']*'")

private fun highlightHtmlLine(
    line: String,
    searchQuery: String,
    tagColor: Color,
    stringColor: Color,
    attrColor: Color,
    commentColor: Color,
    matchHighlightBg: Color
): AnnotatedString = buildAnnotatedString {
    append(line)

    if (line.length <= MAX_SOURCE_LINE_DISPLAY_CHARS) {
        // Comments
        if (line.contains("<!--") || line.contains("-->")) {
            addStyle(SpanStyle(color = commentColor), 0, line.length)
        } else {
            // Tags: <tagName and </tagName> and >
            HTML_TAG_REGEX.findAll(line).forEach { m ->
                addStyle(SpanStyle(color = tagColor, fontWeight = FontWeight.Medium), m.range.first, m.range.last + 1)
            }
            // Attributes inside tags
            HTML_ATTR_REGEX.findAll(line).forEach { m ->
                val g = m.groups[1]
                if (g != null) {
                    addStyle(SpanStyle(color = attrColor), g.range.first, g.range.last + 1)
                }
            }
            // Quoted strings
            HTML_STRING_REGEX.findAll(line).forEach { m ->
                addStyle(SpanStyle(color = stringColor), m.range.first, m.range.last + 1)
            }
        }
    }

    // Search highlight
    if (searchQuery.isNotBlank()) {
        var idx = line.indexOf(searchQuery, ignoreCase = true)
        while (idx >= 0) {
            addStyle(
                SpanStyle(background = matchHighlightBg, fontWeight = FontWeight.Bold),
                idx,
                idx + searchQuery.length
            )
            idx = line.indexOf(searchQuery, startIndex = idx + searchQuery.length, ignoreCase = true)
        }
    }
}
