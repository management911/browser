package com.example.ui.browser

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.security.InspectedCertificate
import com.example.data.security.RsaCertificateInspector
import com.example.data.security.SiteTlsRsaReport
import com.example.ui.theme.BinaryCyan
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.FlameOrangeBright
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PrivacyEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun RsaInspectorScreen(
    state: RsaInspectorState,
    onClose: () -> Unit,
    onTargetUrlChange: (String) -> Unit,
    onInspectUrl: (String) -> Unit,
    onEditFieldsChange: (String, String, String, String, Int) -> Unit,
    onApplyLocalEdits: () -> Unit,
    onGenerateSandboxKey: (Int) -> Unit,
    onSignatureMessageChange: (String) -> Unit,
    onSignTestMessage: () -> Unit,
    onOpenInBinaryStudio: () -> Unit,
    onImportCertificateUri: (Uri) -> Unit = {},
    onImportCertificatePemText: (String, String) -> Unit = { _, _ -> },
    onSelectCertificate: (InspectedCertificate) -> Unit = {},
    onRemoveImportedCertificate: (String) -> Unit = {},
    onExportCertificateToUri: (Uri, InspectedCertificate, CertificateExportFormat) -> Unit = { _, _, _ -> },
    onExportChainToUri: (Uri, List<InspectedCertificate>) -> Unit = { _, _ -> },
    onOpenCertificateInBinaryStudio: (InspectedCertificate) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingExportCert by remember { mutableStateOf<InspectedCertificate?>(null) }
    var pendingExportChain by remember { mutableStateOf<List<InspectedCertificate>?>(null) }

    val importCertLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportCertificateUri(uri)
            selectedTab = 1
        }
    }

    val exportPemLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-pem-file")
    ) { uri ->
        val chain = pendingExportChain
        val cert = pendingExportCert
        pendingExportChain = null
        pendingExportCert = null
        if (uri != null) {
            when {
                !chain.isNullOrEmpty() -> onExportChainToUri(uri, chain)
                cert != null -> onExportCertificateToUri(uri, cert, CertificateExportFormat.PEM)
            }
        }
    }

    val exportDerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-x509-ca-cert")
    ) { uri ->
        val cert = pendingExportCert
        pendingExportCert = null
        if (uri != null && cert != null) {
            onExportCertificateToUri(uri, cert, CertificateExportFormat.DER)
        }
    }

    val launchSingleExport: (InspectedCertificate, CertificateExportFormat) -> Unit = { cert, format ->
        val fileName = RsaCertificateInspector.buildSuggestedExportFileName(cert.label, format.extension)
        pendingExportChain = null
        pendingExportCert = cert
        when (format) {
            CertificateExportFormat.PEM -> exportPemLauncher.launch(fileName)
            CertificateExportFormat.DER -> exportDerLauncher.launch(fileName)
        }
    }

    val launchChainExport: (List<InspectedCertificate>) -> Unit = { chain ->
        if (chain.isNotEmpty()) {
            val fileName = RsaCertificateInspector.buildSuggestedExportFileName(
                "${chain.first().label}_chain",
                "pem"
            )
            pendingExportCert = null
            pendingExportChain = chain
            exportPemLauncher.launch(fileName)
        }
    }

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
                                    .testTag("close_rsa_inspector_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "إغلاق فاحص RSA")
                            }
                            Column {
                                Text(
                                    text = "فاحص ومحرر حماية RSA",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (state.hasLocalEditsApplied) "معدّل محلياً" else "شهادة TLS / X.509 الحية",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (state.hasLocalEditsApplied) BinaryCyan else PrivacyEmerald
                                )
                            }
                        }

                        if (state.liveReport != null || state.selectedCertificate != null) {
                            OutlinedButton(
                                onClick = onOpenInBinaryStudio,
                                modifier = Modifier.testTag("rsa_open_binary_button")
                            ) {
                                Icon(
                                    Icons.Rounded.DataObject,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("بالبيناري 01", maxLines = 1)
                            }
                        }
                    }

                    // Target URL Input to inspect any HTTPS site
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.targetUrl,
                                onValueChange = onTargetUrlChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rsa_target_url_input"),
                                singleLine = true,
                                textStyle = MonoCodeStyle.copy(fontSize = 12.sp),
                                placeholder = { Text("https://example.com") },
                                shape = RoundedCornerShape(12.dp)
                            )
                            Button(
                                onClick = { onInspectUrl(state.targetUrl) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("rsa_inspect_go_button")
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = "فحص", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (!state.statusBanner.isNullOrBlank()) {
                        Text(
                            text = state.statusBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("قراءة RSA", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("rsa_tab_read")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("الشهادات", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("rsa_tab_certificates")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("المختبر", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("rsa_tab_edit")
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                when {
                    state.isLoading -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = PrivacyEmerald)
                            Text("جاري قراءة شهادة RSA ومفتاح الخادم...")
                        }
                    }
                    state.errorMessage != null && selectedTab == 0 -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "يمكنك استيراد شهادة من تبويب «الشهادات» أو استخدام «المختبر» لتوليد مفاتيح RSA محلياً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { selectedTab = 1 },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("الانتقال إلى استيراد وعرض الشهادات")
                            }
                        }
                    }
                    selectedTab == 0 && state.liveReport != null -> {
                        val leafCert = state.liveReport.certificateChain.firstOrNull()
                        RsaReportReadPane(
                            report = state.liveReport,
                            onExportPem = leafCert?.let { { launchSingleExport(it, CertificateExportFormat.PEM) } },
                            onExportDer = leafCert?.let { { launchSingleExport(it, CertificateExportFormat.DER) } },
                            onViewChain = { selectedTab = 1 }
                        )
                    }
                    selectedTab == 1 -> {
                        CertificatesManagerPane(
                            state = state,
                            onImportFromFileClick = {
                                importCertLauncher.launch(
                                    arrayOf(
                                        "application/x-x509-ca-cert",
                                        "application/x-pem-file",
                                        "application/pkix-cert",
                                        "text/plain",
                                        "application/octet-stream",
                                        "*/*"
                                    )
                                )
                            },
                            onImportFromPemText = onImportCertificatePemText,
                            onSelectCertificate = onSelectCertificate,
                            onRemoveImportedCertificate = onRemoveImportedCertificate,
                            onExportCertificate = launchSingleExport,
                            onExportChain = launchChainExport,
                            onOpenCertificateInBinaryStudio = onOpenCertificateInBinaryStudio,
                            onShowMessage = onShowMessage
                        )
                    }
                    selectedTab == 2 -> {
                        RsaEditorAndSandboxPane(
                            state = state,
                            onEditFieldsChange = onEditFieldsChange,
                            onApplyLocalEdits = onApplyLocalEdits,
                            onGenerateSandboxKey = onGenerateSandboxKey,
                            onSignatureMessageChange = onSignatureMessageChange,
                            onSignTestMessage = onSignTestMessage
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RsaReportReadPane(
    report: SiteTlsRsaReport,
    onExportPem: (() -> Unit)? = null,
    onExportDer: (() -> Unit)? = null,
    onViewChain: () -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val badgeColor = if (report.isStrongRsa) PrivacyEmerald else DangerCrimson

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Strength Summary Banner
        Surface(
            color = badgeColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (report.isStrongRsa) Icons.Outlined.VerifiedUser else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${report.publicKeyAlgorithm} • ${report.keyBitSize}-bit",
                        style = MaterialTheme.typography.titleMedium,
                        color = badgeColor
                    )
                    Text(
                        text = report.assessmentAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Quick Certificate Export & Chain Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onExportPem != null) {
                OutlinedButton(
                    onClick = onExportPem,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("rsa_quick_export_pem_button")
                ) {
                    Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تصدير PEM", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (onExportDer != null) {
                OutlinedButton(
                    onClick = onExportDer,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("rsa_quick_export_der_button")
                ) {
                    Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تصدير DER", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            OutlinedButton(
                onClick = onViewChain,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("rsa_view_chain_button")
            ) {
                Text("الشهادات (${report.certificateChain.size.coerceAtLeast(1)})", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Key Crypto Details Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                label = "الخوارزمية والبتات",
                value = "${report.publicKeyAlgorithm} ${report.keyBitSize}",
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "الأس العام (e)",
                value = report.publicExponent,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                label = "بروتوكول TLS",
                value = report.tlsProtocol,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "خوارزمية التوقيع",
                value = report.signatureAlgorithm,
                modifier = Modifier.weight(1f)
            )
        }

        DetailBlock(title = "الجهة المالكة (Subject)", value = report.subject)
        DetailBlock(title = "الجهة المُصدرة (Issuer)", value = report.issuer)
        DetailBlock(title = "الصلاحية", value = "${report.validFrom}  →  ${report.validUntil}")
        DetailBlock(title = "حزمة التشفير (Cipher Suite)", value = report.cipherSuite)
        DetailBlock(title = "الرقم التسلسلي (Serial Hex)", value = report.serialHex)

        // SHA-256 Fingerprint
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("بصمة الشهادة SHA-256", style = MaterialTheme.typography.labelLarge)
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(report.sha256Fingerprint)) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ البصمة", modifier = Modifier.size(16.dp))
                    }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = report.sha256Fingerprint,
                        style = MonoCodeStyle.copy(fontSize = 11.sp),
                        color = PrivacyEmerald
                    )
                }
            }
        }

        // Modulus Hex & Binary Preview
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("معامل RSA العام (Modulus Hex)", style = MaterialTheme.typography.labelLarge)
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(report.modulusHex)) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ المعامل", modifier = Modifier.size(16.dp))
                    }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = report.modulusHex.take(420) + if (report.modulusHex.length > 420) " ..." else "",
                        style = MonoCodeStyle.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "معاينة البيناري (أول 128 بت):",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = report.modulusBinaryPreview,
                        style = MonoCodeStyle.copy(fontSize = 11.sp),
                        color = FlameOrangeBright
                    )
                }
            }
        }
    }
}

@Composable
private fun RsaEditorAndSandboxPane(
    state: RsaInspectorState,
    onEditFieldsChange: (String, String, String, String, Int) -> Unit,
    onApplyLocalEdits: () -> Unit,
    onGenerateSandboxKey: (Int) -> Unit,
    onSignatureMessageChange: (String) -> Unit,
    onSignTestMessage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "تعديل بيانات الشهادة ومفتاح RSA محلياً",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.tertiary
        )

        // Generate real RSA keypairs locally
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(1024, 2048, 4096).forEach { bits ->
                FilterChip(
                    selected = state.editedKeyBits == bits,
                    onClick = { onGenerateSandboxKey(bits) },
                    label = { Text("توليد $bits-bit") },
                    leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    modifier = Modifier.testTag("rsa_gen_$bits")
                )
            }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
                value = state.editedSubject,
                onValueChange = {
                    onEditFieldsChange(it, state.editedIssuer, state.editedExponent, state.editedModulusHex, state.editedKeyBits)
                },
                label = { Text("Subject (CN / Organization)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rsa_edit_subject_input"),
                textStyle = MonoCodeStyle.copy(fontSize = 12.sp),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = state.editedIssuer,
                onValueChange = {
                    onEditFieldsChange(state.editedSubject, it, state.editedExponent, state.editedModulusHex, state.editedKeyBits)
                },
                label = { Text("Issuer (CA)") },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MonoCodeStyle.copy(fontSize = 12.sp),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = state.editedExponent,
                onValueChange = {
                    onEditFieldsChange(state.editedSubject, state.editedIssuer, it, state.editedModulusHex, state.editedKeyBits)
                },
                label = { Text("Public Exponent (e)") },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MonoCodeStyle.copy(fontSize = 12.sp),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = state.editedModulusHex,
                onValueChange = {
                    onEditFieldsChange(state.editedSubject, state.editedIssuer, state.editedExponent, it, state.editedKeyBits)
                },
                label = { Text("RSA Modulus (Hex) — ${state.editedKeyBits}-bit") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rsa_edit_modulus_input"),
                textStyle = MonoCodeStyle.copy(fontSize = 11.sp, color = MaterialTheme.colorScheme.tertiary),
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(12.dp)
            )
        }

        Button(
            onClick = onApplyLocalEdits,
            enabled = state.liveReport != null,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("rsa_apply_local_edits_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = FlameOrangeBright,
                contentColor = Color.White
            )
        ) {
            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("تطبيق تعديلات RSA على التقرير المحلي")
        }

        // RSA Digital Signature Tester
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = PrivacyEmerald)
                    Text("اختبار التوقيع الرقمي (SHA256withRSA)", style = MaterialTheme.typography.titleSmall)
                }

                OutlinedTextField(
                    value = state.signatureTestMessage,
                    onValueChange = onSignatureMessageChange,
                    label = { Text("نص الرسالة للتوقيع") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedButton(
                    onClick = onSignTestMessage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rsa_sign_test_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("توقيع بـ RSA وعرض النتيجة بالبيناري")
                }

                if (state.signatureHexResult != null) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text("Signature Hex (first 32B):", style = MaterialTheme.typography.labelSmall, color = PrivacyEmerald)
                        Text(state.signatureHexResult, style = MonoCodeStyle.copy(fontSize = 11.sp))
                        Spacer(Modifier.height(4.dp))
                        Text("Signature Binary (01):", style = MaterialTheme.typography.labelSmall, color = BinaryCyan)
                        Text(state.signatureBinaryResult ?: "", style = MonoCodeStyle.copy(fontSize = 11.sp), color = BinaryCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DetailBlock(title: String, value: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    style = MonoCodeStyle.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
