package com.example.data.network

import com.example.data.local.DohProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

data class DnsParsedAnswer(
    val rcode: Int,
    val ips: List<String>,
    val minTtlSeconds: Int?
)

data class DohProbeResult(
    val provider: DohProvider,
    val testDomain: String,
    val latencyMs: Long? = null,
    val resolvedIps: List<String> = emptyList(),
    val ttlSeconds: Int? = null,
    val protocolLabel: String = "",
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
)

object DohResolver {

    const val DNS_TYPE_A = 1
    const val DNS_TYPE_AAAA = 28
    private val DNS_MESSAGE_MEDIA_TYPE = "application/dns-message".toMediaType()

    private val bootstrapDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            return try {
                Dns.SYSTEM.lookup(hostname)
            } catch (e: UnknownHostException) {
                val fallback = when (hostname.lowercase()) {
                    "cloudflare-dns.com" -> DohProvider.CLOUDFLARE.bootstrapIps
                    "dns.google" -> DohProvider.GOOGLE.bootstrapIps
                    "dns.quad9.net" -> DohProvider.QUAD9.bootstrapIps
                    else -> emptyList()
                }
                if (fallback.isEmpty()) throw e
                fallback.map { InetAddress.getByName(it) }
            }
        }
    }

    private val dohHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(bootstrapDns)
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .writeTimeout(6, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun normalizeDomainInput(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore("#")
            .substringBefore(":")
            .trim()
            .trimEnd('.')
        return trimmed.ifBlank { "example.com" }
    }

    fun buildDnsQueryPacket(hostname: String, recordType: Int = DNS_TYPE_A): ByteArray {
        val cleanHost = normalizeDomainInput(hostname)
        val out = ByteArrayOutputStream(64)

        // Header (RFC 1035 / RFC 8484 stateless ID 0x0000)
        out.write(0x00)
        out.write(0x00)
        // Flags: RD = 1 (0x0100)
        out.write(0x01)
        out.write(0x00)
        // QDCOUNT = 1
        out.write(0x00)
        out.write(0x01)
        // ANCOUNT = 0, NSCOUNT = 0, ARCOUNT = 0
        out.write(0x00); out.write(0x00)
        out.write(0x00); out.write(0x00)
        out.write(0x00); out.write(0x00)

        // QNAME labels
        cleanHost.split('.').filter { it.isNotEmpty() }.forEach { label ->
            val bytes = label.toByteArray(Charsets.UTF_8)
            val len = bytes.size.coerceAtMost(63)
            out.write(len)
            out.write(bytes, 0, len)
        }
        out.write(0x00) // Root label

        // QTYPE
        out.write((recordType ushr 8) and 0xFF)
        out.write(recordType and 0xFF)
        // QCLASS = IN (1)
        out.write(0x00)
        out.write(0x01)

        return out.toByteArray()
    }

    fun parseDnsResponse(packet: ByteArray): DnsParsedAnswer {
        if (packet.size < 12) {
            return DnsParsedAnswer(rcode = -1, ips = emptyList(), minTtlSeconds = null)
        }

        val rcode = packet[3].toInt() and 0x0F
        val qdCount = readUInt16(packet, 4)
        val anCount = readUInt16(packet, 6)

        var offset = 12
        repeat(qdCount) {
            offset = skipDnsName(packet, offset)
            offset += 4 // QTYPE + QCLASS
            if (offset > packet.size) {
                return DnsParsedAnswer(rcode = rcode, ips = emptyList(), minTtlSeconds = null)
            }
        }

        val ips = mutableListOf<String>()
        var minTtl: Int? = null

        repeat(anCount) {
            if (offset >= packet.size) return@repeat
            offset = skipDnsName(packet, offset)
            if (offset + 10 > packet.size) return@repeat

            val type = readUInt16(packet, offset)
            // skip class (2 bytes)
            val ttl = ((packet[offset + 4].toInt() and 0xFF) shl 24) or
                ((packet[offset + 5].toInt() and 0xFF) shl 16) or
                ((packet[offset + 6].toInt() and 0xFF) shl 8) or
                (packet[offset + 7].toInt() and 0xFF)
            val rdLength = readUInt16(packet, offset + 8)
            offset += 10

            if (offset + rdLength > packet.size) return@repeat

            if (type == DNS_TYPE_A && rdLength == 4) {
                val ip = "${packet[offset].toInt() and 0xFF}." +
                    "${packet[offset + 1].toInt() and 0xFF}." +
                    "${packet[offset + 2].toInt() and 0xFF}." +
                    "${packet[offset + 3].toInt() and 0xFF}"
                ips.add(ip)
                minTtl = if (minTtl == null) ttl else minOf(minTtl, ttl)
            } else if (type == DNS_TYPE_AAAA && rdLength == 16) {
                val parts = (0 until 8).map { idx ->
                    val v = readUInt16(packet, offset + idx * 2)
                    v.toString(16)
                }
                ips.add(parts.joinToString(":"))
                minTtl = if (minTtl == null) ttl else minOf(minTtl, ttl)
            }
            offset += rdLength
        }

        return DnsParsedAnswer(rcode = rcode, ips = ips.distinct(), minTtlSeconds = minTtl)
    }

    private fun readUInt16(buf: ByteArray, offset: Int): Int {
        if (offset + 1 >= buf.size) return 0
        return ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)
    }

    private fun skipDnsName(buf: ByteArray, startOffset: Int): Int {
        var offset = startOffset
        var safety = 0
        while (offset < buf.size && safety < 128) {
            safety++
            val len = buf[offset].toInt() and 0xFF
            if (len == 0) {
                return offset + 1
            }
            if ((len and 0xC0) == 0xC0) {
                return (offset + 2).coerceAtMost(buf.size)
            }
            offset += 1 + len
        }
        return buf.size
    }

    fun executeDohQuerySync(provider: DohProvider, hostname: String): DohProbeResult {
        val cleanHost = normalizeDomainInput(hostname)
        if (provider == DohProvider.SYSTEM) {
            val startNs = System.nanoTime()
            return try {
                val addrs = Dns.SYSTEM.lookup(cleanHost).mapNotNull { it.hostAddress }.distinct()
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                DohProbeResult(
                    provider = provider,
                    testDomain = cleanHost,
                    latencyMs = elapsedMs,
                    resolvedIps = addrs,
                    protocolLabel = "System DNS",
                    isSuccess = addrs.isNotEmpty()
                )
            } catch (e: Exception) {
                DohProbeResult(
                    provider = provider,
                    testDomain = cleanHost,
                    isSuccess = false,
                    errorMessage = e.localizedMessage ?: "فشل حل النطاق عبر النظام"
                )
            }
        }

        val queryPacket = buildDnsQueryPacket(cleanHost, DNS_TYPE_A)
        val request = Request.Builder()
            .url(provider.endpointUrl)
            .post(queryPacket.toRequestBody(DNS_MESSAGE_MEDIA_TYPE))
            .header("Accept", "application/dns-message")
            .header("Content-Type", "application/dns-message")
            .header("Cache-Control", "no-cache")
            .build()

        val startNs = System.nanoTime()
        return try {
            dohHttpClient.newCall(request).execute().use { response ->
                val bodyBytes = response.body?.bytes() ?: ByteArray(0)
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                if (!response.isSuccessful) {
                    return DohProbeResult(
                        provider = provider,
                        testDomain = cleanHost,
                        latencyMs = elapsedMs,
                        protocolLabel = response.protocol.toString(),
                        isSuccess = false,
                        errorMessage = "HTTP ${response.code}"
                    )
                }
                val parsed = parseDnsResponse(bodyBytes)
                if (parsed.rcode != 0) {
                    return DohProbeResult(
                        provider = provider,
                        testDomain = cleanHost,
                        latencyMs = elapsedMs,
                        protocolLabel = response.protocol.toString(),
                        isSuccess = false,
                        errorMessage = "DNS RCODE ${parsed.rcode}"
                    )
                }
                DohProbeResult(
                    provider = provider,
                    testDomain = cleanHost,
                    latencyMs = elapsedMs,
                    resolvedIps = parsed.ips,
                    ttlSeconds = parsed.minTtlSeconds,
                    protocolLabel = response.protocol.toString(),
                    isSuccess = true
                )
            }
        } catch (e: Exception) {
            DohProbeResult(
                provider = provider,
                testDomain = cleanHost,
                isSuccess = false,
                errorMessage = e.localizedMessage ?: "تعذر الوصول إلى خادم DoH"
            )
        }
    }

    suspend fun probeProvider(provider: DohProvider, domain: String = "example.com"): DohProbeResult =
        withContext(Dispatchers.IO) {
            executeDohQuerySync(provider, domain)
        }

    suspend fun benchmarkAllProviders(domain: String = "example.com"): List<DohProbeResult> =
        withContext(Dispatchers.IO) {
            val providers = listOf(DohProvider.CLOUDFLARE, DohProvider.GOOGLE, DohProvider.QUAD9)
            coroutineScope {
                providers.map { provider ->
                    async { executeDohQuerySync(provider, domain) }
                }.awaitAll()
            }
        }

    fun createOkHttpDns(providerSupplier: () -> DohProvider): Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val active = providerSupplier()
            if (active == DohProvider.SYSTEM) {
                return Dns.SYSTEM.lookup(hostname)
            }
            val res = executeDohQuerySync(active, hostname)
            if (res.isSuccess && res.resolvedIps.isNotEmpty()) {
                val mapped = res.resolvedIps.mapNotNull { ip ->
                    runCatching { InetAddress.getByName(ip) }.getOrNull()
                }
                if (mapped.isNotEmpty()) return mapped
            }
            return Dns.SYSTEM.lookup(hostname)
        }
    }
}
