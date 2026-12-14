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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DohProvider
import com.example.data.network.DohProbeResult
import com.example.ui.theme.BinaryCyan
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PrivacyEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun DohSettingsScreen(
    selectedProvider: DohProvider,
    state: DohState,
    onSelectProvider: (DohProvider) -> Unit,
    onTestDomainChange: (String) -> Unit,
    onRunBenchmark: () -> Unit,
    onProbeSingle: (DohProvider) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val orderedProviders = listOf(
        DohProvider.CLOUDFLARE,
        DohProvider.GOOGLE,
        DohProvider.QUAD9,
        DohProvider.SYSTEM
    )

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
                            .testTag("doh_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                    Icon(
                        imageVector = Icons.Outlined.Dns,
                        contentDescription = null,
                        tint = BinaryCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DNS الآمن عبر HTTPS (DoH)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "المزود النشط: ${selectedProvider.displayNameAr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrivacyEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Benchmark & Test Domain Card
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, BinaryCyan.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Speed,
                                    contentDescription = null,
                                    tint = BinaryCyan
                                )
                                Text(
                                    text = "اختبار زمن الاستجابة الحي (Live Latency)",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = state.testDomain,
                                    onValueChange = onTestDomainChange,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("doh_test_domain_input"),
                                    singleLine = true,
                                    label = { Text("نطاق الاختبار (Domain)") },
                                    placeholder = { Text("example.com") },
                                    textStyle = MonoCodeStyle.copy(fontSize = 13.sp),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Uri,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { onRunBenchmark() })
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onRunBenchmark,
                                    enabled = !state.isCheckingAll,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("doh_run_benchmark_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BinaryCyan,
                                        contentColor = Color.Black
                                    )
                                ) {
                                    if (state.isCheckingAll) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.Black
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("جاري الفحص...")
                                    } else {
                                        Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("فحص الكل الآن")
                                    }
                                }

                                val fastest = state.fastestProvider
                                if (fastest != null && fastest != selectedProvider) {
                                    OutlinedButton(
                                        onClick = { onSelectProvider(fastest) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("doh_select_fastest_button")
                                    ) {
                                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrivacyEmerald)
                                        Spacer(Modifier.width(4.dp))
                                        Text("تعيين الأسرع")
                                    }
                                }
                            }

                            if (!state.statusBanner.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = state.statusBanner,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        state.lastCheckedTime?.let { ts ->
                                            Text(
                                                text = ts,
                                                style = MonoCodeStyle.copy(fontSize = 11.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "مزودو خدمة DNS المشفرة (RFC 8484)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                items(orderedProviders, key = { it.name }) { provider ->
                    val probe = state.resultsByProvider[provider]
                    val isSelected = selectedProvider == provider
                    val isFastest = state.fastestProvider == provider
                    val isProbingThis = state.checkingProvider == provider ||
                        (state.isCheckingAll && provider != DohProvider.SYSTEM)

                    DohProviderCard(
                        provider = provider,
                        isSelected = isSelected,
                        isFastest = isFastest,
                        isProbing = isProbingThis,
                        probe = probe,
                        onSelect = { onSelectProvider(provider) },
                        onProbe = { onProbeSingle(provider) }
                    )
                }

                // Transparent RFC 8484 Technical Info Card
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = PrivacyEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "تعمل استعلامات DoH بتنسيق application/dns-message المشفر عبر HTTPS مع IPs تمهيدية (Bootstrap) لفحص النطاقات وجلب الصفحات الخام، بينما يعتمد محرك WebView في العرض على DNS النظام أو إعداد Private DNS في أندرويد.",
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
private fun DohProviderCard(
    provider: DohProvider,
    isSelected: Boolean,
    isFastest: Boolean,
    isProbing: Boolean,
    probe: DohProbeResult?,
    onSelect: () -> Unit,
    onProbe: () -> Unit
) {
    val borderColor = when {
        isSelected -> PrivacyEmerald
        isFastest -> BinaryCyan.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .testTag("doh_provider_card_${provider.name.lowercase()}"),
        color = if (isSelected) PrivacyEmerald.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = onSelect
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = provider.displayNameAr,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isFastest) {
                            Surface(
                                color = PrivacyEmerald.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "الأسرع",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrivacyEmerald,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = provider.descriptionAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Live Latency Badge / Refresh Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DohLatencyPill(isProbing = isProbing, probe = probe)
                    IconButton(
                        onClick = onProbe,
                        enabled = !isProbing,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("doh_probe_button_${provider.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "قياس سرعة ${provider.shortName}",
                            tint = BinaryCyan
                        )
                    }
                }
            }

            if (provider != DohProvider.SYSTEM) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = provider.endpointUrl,
                            style = MonoCodeStyle.copy(fontSize = 11.sp),
                            color = BinaryCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Bootstrap: ${provider.bootstrapIps.joinToString(", ")}",
                            style = MonoCodeStyle.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (probe != null) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val detailText = if (probe.isSuccess) {
                            val ips = probe.resolvedIps.take(2).joinToString(", ").ifBlank { "No A record" }
                            val ttlPart = probe.ttlSeconds?.let { " • TTL ${it}s" }.orEmpty()
                            val protoPart = probe.protocolLabel.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                            "${probe.testDomain} -> $ips$ttlPart$protoPart"
                        } else {
                            "${probe.testDomain}: ${probe.errorMessage ?: "Unavailable"}"
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (probe.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (probe.isSuccess) PrivacyEmerald else DangerCrimson,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = detailText,
                                style = MonoCodeStyle.copy(fontSize = 11.sp),
                                color = if (probe.isSuccess) MaterialTheme.colorScheme.onSurface else DangerCrimson,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DohLatencyPill(
    isProbing: Boolean,
    probe: DohProbeResult?
) {
    if (isProbing) {
        Surface(
            color = BinaryCyan.copy(alpha = 0.14f),
            shape = RoundedCornerShape(50)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 2.dp,
                    color = BinaryCyan
                )
                Text(
                    text = "...",
                    style = MonoCodeStyle.copy(fontSize = 11.sp),
                    color = BinaryCyan
                )
            }
        }
        return
    }

    if (probe == null) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(50)
        ) {
            Text(
                text = "غير مفحوص",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        return
    }

    val ms = probe.latencyMs
    val (bg, fg, label) = when {
        !probe.isSuccess || ms == null -> Triple(DangerCrimson.copy(alpha = 0.16f), DangerCrimson, "خطأ")
        ms < 80 -> Triple(PrivacyEmerald.copy(alpha = 0.18f), PrivacyEmerald, "$ms ms")
        ms < 180 -> Triple(BinaryCyan.copy(alpha = 0.18f), BinaryCyan, "$ms ms")
        else -> Triple(WarningAmber.copy(alpha = 0.18f), WarningAmber, "$ms ms")
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = label,
                style = MonoCodeStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                color = fg
            )
        }
    }
}
