package com.example.ui.browser

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.security.InspectedCertificate
import com.example.ui.theme.BinaryCyan
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.FlameOrangeBright
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PrivacyEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CertificatesManagerPane(
    state: RsaInspectorState,
    onImportFromFileClick: () -> Unit,
    onImportFromPemText: (pemText: String, label: String) -> Unit,
    onSelectCertificate: (InspectedCertificate) -> Unit,
    onRemoveImportedCertificate: (String) -> Unit,
    onExportCertificate: (InspectedCertificate, CertificateExportFormat) -> Unit,
    onExportChain: (List<InspectedCertificate>) -> Unit,
    onOpenCertificateInBinaryStudio: (InspectedCertificate) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showPasteDialog by remember { mutableStateOf(false) }

    val liveChain = state.liveReport?.certificateChain.orEmpty()
    val viewedCert = state.selectedCertificate
        ?: state.importedCertificates.firstOrNull()
        ?: liveChain.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Import Actions Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BinaryCyan.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "استيراد الشهادات الرقمية (X.509)",
                    style = MaterialTheme.typography.titleSmall,
                    color = BinaryCyan
                )
                Text(
                    text = "استورد ملفات .pem أو .crt أو .cer أو .der من جهازك، أو الصق نص PEM مباشرة لفحص تفاصيلها وتصديرها.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onImportFromFileClick,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("cert_import_file_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrivacyEmerald,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("استيراد ملف", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { showPasteDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("cert_import_pem_button")
                    ) {
                        Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("لصق نص PEM", maxLines = 1)
                    }
                }
            }
        }

        // Live Site Certificate Chain List
        if (liveChain.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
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
                        Text(
                            text = "سلسلة شهادات الموقع الحي (${liveChain.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrivacyEmerald
                        )
                        TextButton(
                            onClick = { onExportChain(liveChain) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("cert_export_chain_button")
                        ) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تصدير السلسلة PEM")
                        }
                    }

                    liveChain.forEach { cert ->
                        CertificateListItemRow(
                            cert = cert,
                            isSelected = viewedCert?.id == cert.id,
                            subtitle = if (cert.chainIndex == 0) "الشهادة الأساسية (Leaf)" else if (cert.isCaCert) "مرجع تصديق CA #${cert.chainIndex}" else "شهادة وسيطة #${cert.chainIndex}",
                            onClick = { onSelectCertificate(cert) },
                            onRemove = null
                        )
                    }
                }
            }
        }

        // Imported Certificates List
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "الشهادات المستوردة (${state.importedCertificates.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
                if (state.importedCertificates.isEmpty()) {
                    Text(
                        text = "لم يتم استيراد أي شهادة بعد. اضغط على «استيراد ملف» أو «لصق نص PEM» أعلاه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.importedCertificates.forEach { cert ->
                        CertificateListItemRow(
                            cert = cert,
                            isSelected = viewedCert?.id == cert.id,
                            subtitle = "${cert.sourceType.labelAr} • ${cert.publicKeyAlgorithm} ${cert.keyBitSize}-bit",
                            onClick = { onSelectCertificate(cert) },
                            onRemove = { onRemoveImportedCertificate(cert.id) }
                        )
                    }
                }
            }
        }

        // Selected Certificate Full Viewer & Exporter
        if (viewedCert != null) {
            CertificateDetailAndExportCard(
                cert = viewedCert,
                onExportCertificate = onExportCertificate,
                onOpenInBinaryStudio = { onOpenCertificateInBinaryStudio(viewedCert) },
                onCopyPem = {
                    clipboard.setText(AnnotatedString(viewedCert.pemText))
                    onShowMessage("تم نسخ نص الشهادة PEM")
                },
                onSharePem = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "شهادة X.509: ${viewedCert.label}")
                        putExtra(Intent.EXTRA_TEXT, viewedCert.pemText)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "مشاركة الشهادة"))
                    }.onFailure {
                        onShowMessage("تعذر فتح نافذة المشاركة")
                    }
                }
            )
        }
    }

    if (showPasteDialog) {
        PastePemCertificateDialog(
            onDismiss = { showPasteDialog = false },
            onConfirm = { pemText, label ->
                showPasteDialog = false
                onImportFromPemText(pemText, label)
            }
        )
    }
}

@Composable
private fun CertificateListItemRow(
    cert: InspectedCertificate,
    isSelected: Boolean,
    subtitle: String,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?
) {
    val borderColor = if (isSelected) BinaryCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val bgColor = if (isSelected) BinaryCyan.copy(alpha = 0.12f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f)
    val statusColor = if (cert.isValidNow) PrivacyEmerald else DangerCrimson

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("cert_item_${cert.id}"),
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (cert.isValidNow) Icons.Outlined.VerifiedUser else Icons.Rounded.Warning,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = cert.label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "${cert.publicKeyAlgorithm} ${cert.keyBitSize}-bit • ${cert.validUntil}",
                        style = MonoCodeStyle.copy(fontSize = 10.sp),
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onRemove != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cert_remove_button_${cert.id}")
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "حذف الشهادة المستوردة",
                        tint = DangerCrimson
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CertificateDetailAndExportCard(
    cert: InspectedCertificate,
    onExportCertificate: (InspectedCertificate, CertificateExportFormat) -> Unit,
    onOpenInBinaryStudio: () -> Unit,
    onCopyPem: () -> Unit,
    onSharePem: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val statusColor = if (cert.isStrongRsa) PrivacyEmerald else if (cert.isValidNow) BinaryCyan else DangerCrimson

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "عرض وتصدير الشهادة",
                        style = MaterialTheme.typography.labelMedium,
                        color = BinaryCyan
                    )
                    Text(
                        text = cert.label,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (cert.isValidNow) "سارية • v${cert.version}" else "منتهية • v${cert.version}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = cert.assessmentAr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Export & Share Action Buttons
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onExportCertificate(cert, CertificateExportFormat.PEM) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cert_export_pem_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FlameOrangeBright,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تصدير PEM")
                }

                OutlinedButton(
                    onClick = { onExportCertificate(cert, CertificateExportFormat.DER) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cert_export_der_button")
                ) {
                    Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تصدير DER")
                }

                OutlinedButton(
                    onClick = onCopyPem,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cert_copy_pem_button")
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("نسخ PEM")
                }

                OutlinedButton(
                    onClick = onSharePem,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cert_share_pem_button")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("مشاركة")
                }

                OutlinedButton(
                    onClick = onOpenInBinaryStudio,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cert_open_binary_button")
                ) {
                    Icon(Icons.Rounded.DataObject, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("بالبيناري 01")
                }
            }

            // Key Metadata Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CertMetaTile(
                    label = "المفتاح",
                    value = "${cert.publicKeyAlgorithm} ${cert.keyBitSize}-bit",
                    modifier = Modifier.weight(1f)
                )
                CertMetaTile(
                    label = "النوع",
                    value = if (cert.isCaCert) "CA مرجعية" else "Leaf طرفية",
                    modifier = Modifier.weight(1f)
                )
            }

            CertFieldBlock("الجهة المالكة (Subject)", cert.subject)
            CertFieldBlock("الجهة المُصدرة (Issuer)", cert.issuer)
            CertFieldBlock("فترة الصلاحية", "${cert.validFrom}  →  ${cert.validUntil}")
            CertFieldBlock("خوارزمية التوقيع", cert.signatureAlgorithm)
            CertFieldBlock("الرقم التسلسلي (Serial Hex)", cert.serialHex)
            if (cert.publicExponent != "—") {
                CertFieldBlock("الأس العام (Public Exponent)", cert.publicExponent)
            }

            if (cert.subjectAltNames.isNotEmpty()) {
                CertFieldBlock(
                    title = "الأسماء البديلة (SANs • ${cert.subjectAltNames.size})",
                    value = cert.subjectAltNames.joinToString("\n")
                )
            }

            CertCopyableMonoBlock(
                title = "بصمة SHA-256",
                value = cert.sha256Fingerprint,
                accent = PrivacyEmerald,
                onCopy = { clipboard.setText(AnnotatedString(cert.sha256Fingerprint)) }
            )

            CertCopyableMonoBlock(
                title = "بصمة SHA-1",
                value = cert.sha1Fingerprint,
                accent = MaterialTheme.colorScheme.onSurface,
                onCopy = { clipboard.setText(AnnotatedString(cert.sha1Fingerprint)) }
            )

            CertCopyableMonoBlock(
                title = "نص الشهادة الخام (PEM)",
                value = cert.pemText,
                accent = BinaryCyan,
                onCopy = onCopyPem
            )
        }
    }
}

@Composable
private fun CertMetaTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CertFieldBlock(title: String, value: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(value, style = MonoCodeStyle.copy(fontSize = 11.sp))
            }
        }
    }
}

@Composable
private fun CertCopyableMonoBlock(
    title: String,
    value: String,
    accent: Color,
    onCopy: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.labelSmall)
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ $title", modifier = Modifier.size(16.dp))
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    style = MonoCodeStyle.copy(fontSize = 10.sp),
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun PastePemCertificateDialog(
    onDismiss: () -> Unit,
    onConfirm: (pemText: String, label: String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var label by remember { mutableStateOf("شهادة PEM") }
    var pemText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("استيراد شهادة من نص PEM") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("اسم تعريفي للشهادة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = pemText,
                        onValueChange = { pemText = it },
                        label = { Text("-----BEGIN CERTIFICATE-----") },
                        minLines = 5,
                        maxLines = 8,
                        textStyle = MonoCodeStyle.copy(fontSize = 11.sp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cert_paste_pem_input")
                    )
                }
                TextButton(
                    onClick = {
                        val clip = clipboard.getText()?.text.orEmpty()
                        if (clip.isNotBlank()) pemText = clip
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("لصق من الحافظة")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pemText, label) },
                enabled = pemText.isNotBlank(),
                modifier = Modifier.testTag("cert_paste_pem_confirm")
            ) {
                Text("استيراد وعرض")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
