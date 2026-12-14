package com.example.ui.browser

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.binary.BinaryCodec
import com.example.data.binary.BinaryDecodeResult
import com.example.ui.theme.BinaryCyan
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.FlameOrangeBright
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PrivacyEmerald

@Composable
fun BinaryStudioScreen(
    state: BinaryStudioState,
    onClose: () -> Unit,
    onSwitchSource: (BinarySourceKind) -> Unit,
    onSelectTab: (BinaryStudioTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchJump: () -> Unit,
    onNextPage: () -> Unit,
    onPrevPage: () -> Unit,
    onSelectByte: (Int) -> Unit,
    onFlipBit: (Int, Int) -> Unit,
    onToggleBinaryEditMode: (Boolean) -> Unit,
    onBinaryDraftChange: (String) -> Unit,
    onHtmlSourceChange: (String) -> Unit,
    onApplyToPage: () -> Unit,
    onResetOriginal: () -> Unit,
    onSaveSnapshot: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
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
                                    .testTag("close_binary_studio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "إغلاق مختبر البيناري"
                                )
                            }
                            Column {
                                Text(
                                    text = "مختبر البيناري والمحرر",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${BinaryCodec.formatByteSize(state.workingBytes.size)} • ${state.workingBytes.size * 8L} bits",
                                    style = MonoCodeStyle.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "UTF-8",
                                style = MonoCodeStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Source Selection Row (Live DOM / Raw HTTP / Element Picker)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.sourceKind == BinarySourceKind.LIVE_DOM,
                            onClick = { onSwitchSource(BinarySourceKind.LIVE_DOM) },
                            label = { Text("DOM الحي") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("source_live_dom_chip")
                        )
                        FilterChip(
                            selected = state.sourceKind == BinarySourceKind.RAW_HTTP,
                            onClick = { onSwitchSource(BinarySourceKind.RAW_HTTP) },
                            label = { Text("بايتات HTTP الخام") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("source_raw_http_chip")
                        )
                        FilterChip(
                            selected = state.sourceKind == BinarySourceKind.SELECTED_ELEMENT,
                            onClick = { onSwitchSource(BinarySourceKind.SELECTED_ELEMENT) },
                            label = { Text("تحديد عنصر من الصفحة") },
                            leadingIcon = {
                                Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer
                            ),
                            modifier = Modifier.testTag("source_pick_element_chip")
                        )
                    }

                    if (!state.statusBanner.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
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

            // Studio Sub-Tabs
            val tabItems = listOf(
                BinaryStudioTab.BINARY_STREAM to "01 البيناري",
                BinaryStudioTab.HEX_INSPECTOR to "Hex وبتات",
                BinaryStudioTab.HTML_SOURCE to "HTML",
                BinaryStudioTab.BINARY_LAB to "محوّل"
            )
            TabRow(
                selectedTabIndex = tabItems.indexOfFirst { it.first == state.activeTab }.coerceAtLeast(0),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabItems.forEach { (tab, title) ->
                    Tab(
                        selected = state.activeTab == tab,
                        onClick = { onSelectTab(tab) },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("binary_tab_${tab.name.lowercase()}")
                    )
                }
            }

            // Content Body
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (state.isLoading) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.tertiary)
                        Text(
                            text = "جاري تحويل الصفحة إلى بايتات بيناري...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    when (state.activeTab) {
                        BinaryStudioTab.BINARY_STREAM -> BinaryStreamPane(
                            state = state,
                            onSearchQueryChange = onSearchQueryChange,
                            onSearchJump = onSearchJump,
                            onNextPage = onNextPage,
                            onPrevPage = onPrevPage,
                            onToggleBinaryEditMode = onToggleBinaryEditMode,
                            onBinaryDraftChange = onBinaryDraftChange
                        )
                        BinaryStudioTab.HEX_INSPECTOR -> HexBitInspectorPane(
                            state = state,
                            onNextPage = onNextPage,
                            onPrevPage = onPrevPage,
                            onSelectByte = onSelectByte,
                            onFlipBit = onFlipBit
                        )
                        BinaryStudioTab.HTML_SOURCE -> HtmlSourceEditorPane(
                            htmlText = state.workingText,
                            onHtmlChange = onHtmlSourceChange
                        )
                        BinaryStudioTab.BINARY_LAB -> BinaryConverterLabPane(
                            onInjectTextIntoEditor = { newText ->
                                onHtmlSourceChange(newText)
                                onSelectTab(BinaryStudioTab.BINARY_STREAM)
                            }
                        )
                    }
                }
            }

            // Bottom Action Bar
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
                            .testTag("binary_reset_button"),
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
                            .testTag("binary_save_snapshot_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حفظ", maxLines = 1)
                    }

                    Button(
                        onClick = onApplyToPage,
                        enabled = state.binaryEditError == null && state.workingBytes.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("binary_apply_to_page_button"),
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

@Composable
private fun BinaryStreamPane(
    state: BinaryStudioState,
    onSearchQueryChange: (String) -> Unit,
    onSearchJump: () -> Unit,
    onNextPage: () -> Unit,
    onPrevPage: () -> Unit,
    onToggleBinaryEditMode: (Boolean) -> Unit,
    onBinaryDraftChange: (String) -> Unit
) {
    val rows = remember(state.workingBytes, state.pageOffsetBytes, state.pageSizeBytes) {
        BinaryCodec.buildRows(state.workingBytes, state.pageOffsetBytes, state.pageSizeBytes, bytesPerRow = 4)
    }
    var quickTextToBinary by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        // Controls + Search
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("binary_search_input"),
                    singleLine = true,
                    placeholder = { Text("ابحث بنص أو بيناري (0100...)", style = MaterialTheme.typography.bodySmall) },
                    trailingIcon = {
                        IconButton(onClick = onSearchJump) {
                            Icon(Icons.Outlined.Search, contentDescription = "بحث")
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                )

                FilterChip(
                    selected = state.isBinaryEditMode,
                    onClick = { onToggleBinaryEditMode(!state.isBinaryEditMode) },
                    label = { Text(if (state.isBinaryEditMode) "وضع القراءة" else "تعديل 01") },
                    leadingIcon = {
                        Icon(
                            if (state.isBinaryEditMode) Icons.Rounded.DataObject else Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("toggle_binary_edit_mode_chip")
                )
            }

            // Pagination Bar
            PaginationHeader(
                offset = state.pageOffsetBytes,
                pageSize = state.pageSizeBytes,
                total = state.workingBytes.size,
                onPrev = onPrevPage,
                onNext = onNextPage
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (state.isBinaryEditMode) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick Helper: Encode Arabic/English text straight into Binary bits to paste/replace
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "محوّل سريع للإدخال بالبيناري (اكتب نصاً ليُضاف أو يُستبدل كـ 01):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = quickTextToBinary,
                                onValueChange = { quickTextToBinary = it },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                placeholder = { Text("مثلاً: تم التعديل بواسطة BitShield", style = MaterialTheme.typography.bodySmall) }
                            )
                            Button(
                                onClick = {
                                    if (quickTextToBinary.isNotEmpty()) {
                                        val encoded = BinaryCodec.bytesToBinaryString(
                                            BinaryCodec.textToUtf8Bytes(quickTextToBinary)
                                        )
                                        val updated = if (state.binaryEditDraft.isBlank()) encoded
                                        else "${state.binaryEditDraft.trim()} $encoded"
                                        onBinaryDraftChange(updated)
                                        quickTextToBinary = ""
                                    }
                                }
                            ) {
                                Text("أضف 01")
                            }
                        }
                    }
                }

                if (state.binaryEditError != null) {
                    Surface(
                        color = DangerCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = state.binaryEditError,
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerCrimson,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    // Live decoded preview of the binary draft!
                    Surface(
                        color = PrivacyEmerald.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PrivacyEmerald.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Text(
                                text = "المعاينة الحية للنص المفكوك (UTF-8):",
                                style = MaterialTheme.typography.labelSmall,
                                color = PrivacyEmerald
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = state.binaryEditPreviewText.ifBlank { "(فارغ)" },
                                style = MonoCodeStyle.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Text(
                    text = "محرر البيناري المباشر (عدّل الأصفار والآحاد ثم اضغط تطبيق على الموقع):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = state.binaryEditDraft,
                        onValueChange = onBinaryDraftChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .testTag("binary_stream_editor_input"),
                        textStyle = MonoCodeStyle.copy(
                            color = MaterialTheme.colorScheme.tertiary,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        } else {
            // Paginated Binary + UTF-8 Preview Table
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(rows, key = { it.offset }) { row ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = BinaryCodec.formatOffset(row.offset),
                                        style = MonoCodeStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = row.decodedPreview,
                                        style = MonoCodeStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                                        color = PrivacyEmerald,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = row.binaryChunks.joinToString(" "),
                                    style = MonoCodeStyle.copy(fontSize = 12.sp, letterSpacing = 0.4.sp),
                                    color = MaterialTheme.colorScheme.tertiary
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
private fun HexBitInspectorPane(
    state: BinaryStudioState,
    onNextPage: () -> Unit,
    onPrevPage: () -> Unit,
    onSelectByte: (Int) -> Unit,
    onFlipBit: (Int, Int) -> Unit
) {
    val rows = remember(state.workingBytes, state.pageOffsetBytes, state.pageSizeBytes) {
        BinaryCodec.buildRows(state.workingBytes, state.pageOffsetBytes, state.pageSizeBytes, bytesPerRow = 4)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            PaginationHeader(
                offset = state.pageOffsetBytes,
                pageSize = state.pageSizeBytes,
                total = state.workingBytes.size,
                onPrev = onPrevPage,
                onNext = onNextPage
            )
        }

        // Selected Byte Interactive Bit Flipper Card
        val selIdx = state.selectedByteIndex
        if (selIdx != null && selIdx in state.workingBytes.indices) {
            val b = state.workingBytes[selIdx]
            val bin = BinaryCodec.byteToBinary(b)
            val hex = BinaryCodec.byteToHex(b)
            val unsigned = b.toInt() and 0xFF
            val charLabel = if (unsigned in 32..126) "'${unsigned.toChar()}'" else "0x$hex"

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "محرر البتات • ${BinaryCodec.formatOffset(selIdx)}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "HEX: $hex • DEC: $unsigned • $charLabel",
                            style = MonoCodeStyle.copy(fontSize = 12.sp),
                            color = PrivacyEmerald
                        )
                    }

                    Text(
                        text = "انقر على أي بت (0 أو 1) لعكسه مباشرة:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (bitIdx in 0..7) {
                                val bitChar = bin[bitIdx]
                                val isOne = bitChar == '1'
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onFlipBit(selIdx, bitIdx) }
                                        .testTag("flip_bit_$bitIdx"),
                                    color = if (isOne) FlameOrangeBright else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "$bitChar",
                                            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                            color = if (isOne) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "b${7 - bitIdx}",
                                            style = MonoCodeStyle.copy(fontSize = 9.sp),
                                            color = if (isOne) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(rows, key = { it.offset }) { row ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = BinaryCodec.formatOffset(row.offset),
                                style = MonoCodeStyle.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                row.hexChunks.forEachIndexed { localIdx, hexStr ->
                                    val globalIdx = row.offset + localIdx
                                    val isSelected = state.selectedByteIndex == globalIdx
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onSelectByte(globalIdx) },
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = hexStr,
                                            style = MonoCodeStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                            color = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = row.decodedPreview,
                                style = MonoCodeStyle.copy(fontSize = 12.sp),
                                color = PrivacyEmerald,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HtmlSourceEditorPane(
    htmlText: String,
    onHtmlChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "محرر شيفرة HTML (أي تعديل هنا يحدّث البيناري تلقائياً):",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (htmlText.length > 50_000) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "حجم شيفرة HTML كبير (${BinaryCodec.formatByteSize(htmlText.length)}) — التحرير النصي المباشر معطل لحماية التطبيق من التجمّد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "استخدم تبويب 01 البيناري المقسّم إلى صفحات أو خيار «تحديد عنصر من الصفحة» بالأعلى لتعديل جزء محدد بأمان وسرعة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    Text(
                        text = htmlText.take(6_000) + "\n\n... (تم إخفاء بقية الكود مؤقتاً لتسريع العرض)",
                        style = MonoCodeStyle.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 19.sp
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            }
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = htmlText,
                    onValueChange = onHtmlChange,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("html_source_editor_input"),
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
}

@Composable
private fun BinaryConverterLabPane(
    onInjectTextIntoEditor: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var plainText by remember { mutableStateOf("مرحباً من BitShield!") }
    var binaryText by remember {
        mutableStateOf(BinaryCodec.bytesToBinaryString(BinaryCodec.textToUtf8Bytes("مرحباً من BitShield!")))
    }
    var hexText by remember {
        mutableStateOf(BinaryCodec.bytesToHexString(BinaryCodec.textToUtf8Bytes("مرحباً من BitShield!")))
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "محوّل UTF-8 ⇄ Binary ⇄ Hex الفوري",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.tertiary
        )

        OutlinedTextField(
            value = plainText,
            onValueChange = { input ->
                plainText = input
                val bytes = BinaryCodec.textToUtf8Bytes(input)
                binaryText = BinaryCodec.bytesToBinaryString(bytes)
                hexText = BinaryCodec.bytesToHexString(bytes)
                errorMsg = null
            },
            label = { Text("النص (عربي / إنجليزي / HTML)") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lab_plain_input"),
            minLines = 2,
            maxLines = 5,
            shape = RoundedCornerShape(14.dp)
        )

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
                value = binaryText,
                onValueChange = { input ->
                    binaryText = input
                    when (val res = BinaryCodec.decodeBinaryString(input)) {
                        is BinaryDecodeResult.Success -> {
                            plainText = res.text
                            hexText = BinaryCodec.bytesToHexString(res.bytes)
                            errorMsg = null
                        }
                        is BinaryDecodeResult.Error -> {
                            errorMsg = res.messageAr
                        }
                    }
                },
                label = { Text("Binary (01010101)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lab_binary_input"),
                textStyle = MonoCodeStyle.copy(color = MaterialTheme.colorScheme.tertiary, fontSize = 12.sp),
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp)
            )
        }

        if (errorMsg != null) {
            Text(
                text = errorMsg ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = DangerCrimson
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
                value = hexText,
                onValueChange = { input ->
                    hexText = input
                    when (val res = BinaryCodec.decodeHexString(input)) {
                        is BinaryDecodeResult.Success -> {
                            plainText = res.text
                            binaryText = BinaryCodec.bytesToBinaryString(res.bytes)
                            errorMsg = null
                        }
                        is BinaryDecodeResult.Error -> {
                            errorMsg = res.messageAr
                        }
                    }
                },
                label = { Text("Hexadecimal") },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MonoCodeStyle.copy(color = PrivacyEmerald, fontSize = 12.sp),
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { clipboard.setText(AnnotatedString(binaryText)) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("نسخ 01")
            }
            Button(
                onClick = {
                    val htmlWrapped = if (plainText.contains("<")) plainText
                    else "<!DOCTYPE html><html dir=\"auto\"><head><meta charset=\"UTF-8\"></head><body style=\"background:#0d1117;color:#f0f6fc;font-family:sans-serif;padding:24px;\"><h2>$plainText</h2></body></html>"
                    onInjectTextIntoEditor(htmlWrapped)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("تحميل في المحرر")
            }
        }
    }
}

@Composable
private fun PaginationHeader(
    offset: Int,
    pageSize: Int,
    total: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val end = minOf(total, offset + pageSize)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(
            onClick = onPrev,
            enabled = offset > 0,
            modifier = Modifier.testTag("binary_prev_page_button")
        ) {
            Text("السابق")
        }
        Text(
            text = "${BinaryCodec.formatOffset(offset)} – ${BinaryCodec.formatOffset(end)} / ${BinaryCodec.formatByteSize(total)}",
            style = MonoCodeStyle.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(
            onClick = onNext,
            enabled = end < total,
            modifier = Modifier.testTag("binary_next_page_button")
        ) {
            Text("التالي")
        }
    }
}
