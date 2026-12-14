package com.example.data.security

import com.example.data.binary.BinaryCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.net.URI
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

enum class CertificateSourceType(val labelAr: String) {
    LIVE_SITE("شهادة موقع حي"),
    IMPORTED_FILE("ملف مستورد"),
    PASTED_PEM("نص PEM")
}

data class InspectedCertificate(
    val id: String,
    val label: String,
    val sourceType: CertificateSourceType,
    val chainIndex: Int = 0,
    val subject: String,
    val issuer: String,
    val serialHex: String,
    val version: Int = 3,
    val validFrom: String,
    val validUntil: String,
    val isValidNow: Boolean,
    val signatureAlgorithm: String,
    val publicKeyAlgorithm: String,
    val keyBitSize: Int,
    val publicExponent: String,
    val modulusHex: String,
    val modulusBinaryPreview: String,
    val sha256Fingerprint: String,
    val sha1Fingerprint: String,
    val subjectAltNames: List<String> = emptyList(),
    val isCaCert: Boolean = false,
    val pemText: String,
    val rawEncodedBytes: ByteArray,
    val assessmentAr: String,
    val isStrongRsa: Boolean
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is InspectedCertificate) return false
        return id == other.id &&
            label == other.label &&
            sourceType == other.sourceType &&
            chainIndex == other.chainIndex &&
            sha256Fingerprint == other.sha256Fingerprint &&
            subject == other.subject &&
            issuer == other.issuer &&
            keyBitSize == other.keyBitSize &&
            rawEncodedBytes.contentEquals(other.rawEncodedBytes)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + sha256Fingerprint.hashCode()
        result = 31 * result + chainIndex
        result = 31 * result + rawEncodedBytes.contentHashCode()
        return result
    }
}

data class SiteTlsRsaReport(
    val host: String,
    val url: String,
    val tlsProtocol: String,
    val cipherSuite: String,
    val subject: String,
    val issuer: String,
    val serialHex: String,
    val validFrom: String,
    val validUntil: String,
    val isValidNow: Boolean,
    val signatureAlgorithm: String,
    val publicKeyAlgorithm: String,
    val keyBitSize: Int,
    val publicExponent: String,
    val modulusHex: String,
    val modulusBinaryPreview: String,
    val sha256Fingerprint: String,
    val rawEncodedBytes: ByteArray,
    val assessmentAr: String,
    val isStrongRsa: Boolean,
    val sha1Fingerprint: String = "",
    val subjectAltNames: List<String> = emptyList(),
    val pemText: String = "",
    val version: Int = 3,
    val isCaCert: Boolean = false,
    val certificateChain: List<InspectedCertificate> = emptyList()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SiteTlsRsaReport) return false
        return host == other.host &&
            sha256Fingerprint == other.sha256Fingerprint &&
            subject == other.subject &&
            issuer == other.issuer &&
            keyBitSize == other.keyBitSize &&
            modulusHex == other.modulusHex &&
            publicExponent == other.publicExponent &&
            certificateChain == other.certificateChain
    }

    override fun hashCode(): Int {
        var result = host.hashCode()
        result = 31 * result + sha256Fingerprint.hashCode()
        result = 31 * result + keyBitSize
        return result
    }
}

data class LocalRsaSandboxKey(
    val bitSize: Int,
    val publicExponent: String,
    val modulusHex: String,
    val publicKeySha256: String
)

object RsaCertificateInspector {

    private const val PEM_BEGIN = "-----BEGIN CERTIFICATE-----"
    private const val PEM_END = "-----END CERTIFICATE-----"
    private val PEM_BLOCK_REGEX = Regex(
        "-----BEGIN CERTIFICATE-----([\\s\\S]*?)-----END CERTIFICATE-----",
        setOf(RegexOption.MULTILINE)
    )

    suspend fun inspectSite(urlString: String): Result<SiteTlsRsaReport> = withContext(Dispatchers.IO) {
        runCatching {
            val uri = URI(urlString)
            require(uri.scheme.equals("https", ignoreCase = true)) {
                "الموقع لا يستخدم HTTPS — لا توجد شهادة RSA/TLS لفحصها"
            }
            val host = uri.host ?: error("رابط غير صالح")
            val conn = (uri.toURL().openConnection() as HttpsURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 12_000
                requestMethod = "HEAD"
            }

            try {
                conn.connect()
                val cipherSuite = conn.cipherSuite ?: "Unknown"
                val x509Chain = conn.serverCertificates.mapNotNull { it as? X509Certificate }
                val leaf = x509Chain.firstOrNull()
                    ?: error("تعذر قراءة شهادة X.509 من الخادم")

                val chainModels = x509Chain.mapIndexed { idx, cert ->
                    fromX509Certificate(
                        cert = cert,
                        sourceType = CertificateSourceType.LIVE_SITE,
                        chainIndex = idx,
                        fallbackLabel = if (idx == 0) host else "سلسلة الثقة #$idx"
                    )
                }
                val leafModel = chainModels.first()

                SiteTlsRsaReport(
                    host = host,
                    url = urlString,
                    tlsProtocol = extractTlsLabel(cipherSuite),
                    cipherSuite = cipherSuite,
                    subject = leafModel.subject,
                    issuer = leafModel.issuer,
                    serialHex = leafModel.serialHex,
                    validFrom = leafModel.validFrom,
                    validUntil = leafModel.validUntil,
                    isValidNow = leafModel.isValidNow,
                    signatureAlgorithm = leafModel.signatureAlgorithm,
                    publicKeyAlgorithm = leafModel.publicKeyAlgorithm,
                    keyBitSize = leafModel.keyBitSize,
                    publicExponent = leafModel.publicExponent,
                    modulusHex = leafModel.modulusHex,
                    modulusBinaryPreview = leafModel.modulusBinaryPreview,
                    sha256Fingerprint = leafModel.sha256Fingerprint,
                    rawEncodedBytes = leafModel.rawEncodedBytes,
                    assessmentAr = leafModel.assessmentAr,
                    isStrongRsa = leafModel.isStrongRsa,
                    sha1Fingerprint = leafModel.sha1Fingerprint,
                    subjectAltNames = leafModel.subjectAltNames,
                    pemText = leafModel.pemText,
                    version = leafModel.version,
                    isCaCert = leafModel.isCaCert,
                    certificateChain = chainModels
                )
            } finally {
                conn.disconnect()
            }
        }
    }

    fun fromX509Certificate(
        cert: X509Certificate,
        sourceType: CertificateSourceType,
        chainIndex: Int = 0,
        fallbackLabel: String = "شهادة X.509",
        customId: String? = null
    ): InspectedCertificate {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val now = Date()
        val isValidNow = now.after(cert.notBefore) && now.before(cert.notAfter)

        val pubKey = cert.publicKey
        val algo = pubKey.algorithm ?: "Unknown"
        var bitSize = 0
        var exponentStr = "—"
        var modulusHex = "—"
        var modulusBinPreview = "—"

        when (pubKey) {
            is RSAPublicKey -> {
                bitSize = pubKey.modulus.bitLength()
                exponentStr = pubKey.publicExponent.toString()
                val modBytes = pubKey.modulus.toByteArray().let { arr ->
                    if (arr.size > 1 && arr[0].toInt() == 0) arr.copyOfRange(1, arr.size) else arr
                }
                modulusHex = BinaryCodec.bytesToHexString(modBytes, ":")
                modulusBinPreview = BinaryCodec.bytesToBinaryString(modBytes.take(16).toByteArray())
            }
            is ECPublicKey -> {
                bitSize = pubKey.params?.curve?.field?.fieldSize ?: 256
                val enc = pubKey.encoded ?: ByteArray(0)
                modulusHex = BinaryCodec.bytesToHexString(enc, ":")
                modulusBinPreview = BinaryCodec.bytesToBinaryString(enc.take(16).toByteArray())
            }
            else -> {
                val enc = pubKey.encoded ?: ByteArray(0)
                bitSize = enc.size * 8
                modulusHex = BinaryCodec.bytesToHexString(enc, ":")
                modulusBinPreview = BinaryCodec.bytesToBinaryString(enc.take(16).toByteArray())
            }
        }

        val encodedCert = cert.encoded
        val sha256 = digestColonHex(encodedCert, "SHA-256")
        val sha1 = digestColonHex(encodedCert, "SHA-1")
        val subject = cert.subjectX500Principal.name
        val issuer = cert.issuerX500Principal.name
        val sanList = extractSubjectAltNames(cert)
        val isCa = cert.basicConstraints >= 0

        val isStrong = isValidNow && (
            (algo.equals("RSA", ignoreCase = true) && bitSize >= 2048) ||
                (!algo.equals("RSA", ignoreCase = true) && bitSize >= 256)
            )

        val assessment = when {
            !isValidNow -> "تحذير: الشهادة منتهية الصلاحية أو غير صالحة زمنياً"
            algo.equals("RSA", ignoreCase = true) && bitSize >= 2048 ->
                "حماية قوية: مفتاح RSA بحجم $bitSize بت ساري المفعول"
            algo.equals("RSA", ignoreCase = true) ->
                "تحذير: مفتاح RSA بحجم $bitSize بت أضعف من المعيار (2048+)"
            else -> "شهادة $algo بحجم $bitSize بت سارية المفعول"
        }

        val cn = extractCommonName(subject) ?: fallbackLabel
        val stableId = customId ?: "${sourceType.name}_${chainIndex}_${sha256.replace(":", "").take(12)}"

        return InspectedCertificate(
            id = stableId,
            label = cn,
            sourceType = sourceType,
            chainIndex = chainIndex,
            subject = subject,
            issuer = issuer,
            serialHex = cert.serialNumber.toString(16).uppercase(Locale.US),
            version = cert.version,
            validFrom = dateFmt.format(cert.notBefore),
            validUntil = dateFmt.format(cert.notAfter),
            isValidNow = isValidNow,
            signatureAlgorithm = cert.sigAlgName ?: "Unknown",
            publicKeyAlgorithm = algo,
            keyBitSize = bitSize,
            publicExponent = exponentStr,
            modulusHex = modulusHex,
            modulusBinaryPreview = modulusBinPreview,
            sha256Fingerprint = sha256,
            sha1Fingerprint = sha1,
            subjectAltNames = sanList,
            isCaCert = isCa,
            pemText = encodeCertificateToPem(encodedCert),
            rawEncodedBytes = encodedCert,
            assessmentAr = assessment,
            isStrongRsa = isStrong
        )
    }

    fun parseCertificatesFromBytes(
        bytes: ByteArray,
        sourceLabel: String = "شهادة مستوردة",
        sourceType: CertificateSourceType = CertificateSourceType.IMPORTED_FILE
    ): Result<List<InspectedCertificate>> = runCatching {
        require(bytes.isNotEmpty()) { "الملف فارغ ولا يحتوي على بيانات شهادة" }
        val asText = runCatching { bytes.toString(Charsets.UTF_8) }.getOrNull().orEmpty()
        if (asText.contains("-----BEGIN ")) {
            return@runCatching parseCertificatesFromPemText(asText, sourceLabel, sourceType).getOrThrow()
        }

        val factory = CertificateFactory.getInstance("X.509")
        val derCerts = runCatching {
            factory.generateCertificates(ByteArrayInputStream(bytes))
                .mapNotNull { it as? X509Certificate }
        }.getOrDefault(emptyList())

        val parsed = if (derCerts.isNotEmpty()) {
            derCerts
        } else {
            // Try headerless Base64 DER text
            val cleaned = asText.filterNot { it.isWhitespace() }
            if (cleaned.isNotEmpty() && cleaned.length % 4 == 0 && cleaned.all { it in BASE64_CHAR_SET }) {
                val decoded = decodeBase64(cleaned)
                factory.generateCertificates(ByteArrayInputStream(decoded))
                    .mapNotNull { it as? X509Certificate }
            } else {
                emptyList()
            }
        }

        require(parsed.isNotEmpty()) {
            "تعذر التعرف على شهادة X.509 صالحة بصيغة PEM أو DER/CER"
        }

        parsed.mapIndexed { idx, cert ->
            fromX509Certificate(
                cert = cert,
                sourceType = sourceType,
                chainIndex = idx,
                fallbackLabel = if (parsed.size == 1) sourceLabel else "$sourceLabel #${idx + 1}"
            )
        }
    }

    fun parseCertificatesFromPemText(
        pemText: String,
        sourceLabel: String = "شهادة PEM",
        sourceType: CertificateSourceType = CertificateSourceType.PASTED_PEM
    ): Result<List<InspectedCertificate>> = runCatching {
        val trimmed = pemText.trim()
        require(trimmed.isNotEmpty()) { "نص الشهادة فارغ" }

        val blocks = PEM_BLOCK_REGEX.findAll(trimmed).map { it.groupValues[1] }.toList()
        if (blocks.isEmpty()) {
            if (trimmed.contains("PRIVATE KEY", ignoreCase = true)) {
                error("النص يحتوي على مفتاح خاص (Private Key) وليس شهادة X.509 عامة")
            }
            // Fallback: try headerless Base64
            val cleaned = trimmed.filterNot { it.isWhitespace() }
            val decoded = decodeBase64(cleaned)
            val factory = CertificateFactory.getInstance("X.509")
            val single = factory.generateCertificates(ByteArrayInputStream(decoded))
                .mapNotNull { it as? X509Certificate }
            require(single.isNotEmpty()) {
                "لم يتم العثور على ترويسة -----BEGIN CERTIFICATE----- أو شهادة صالحة"
            }
            return@runCatching single.mapIndexed { idx, cert ->
                fromX509Certificate(cert, sourceType, idx, sourceLabel)
            }
        }

        val factory = CertificateFactory.getInstance("X.509")
        blocks.mapIndexed { idx, b64Body ->
            val der = decodeBase64(b64Body)
            val cert = factory.generateCertificate(ByteArrayInputStream(der)) as? X509Certificate
                ?: error("تعذر قراءة الشهادة رقم ${idx + 1} داخل نص PEM")
            fromX509Certificate(
                cert = cert,
                sourceType = sourceType,
                chainIndex = idx,
                fallbackLabel = if (blocks.size == 1) sourceLabel else "$sourceLabel #${idx + 1}"
            )
        }
    }

    fun encodeCertificateToPem(rawEncodedBytes: ByteArray): String {
        val b64 = encodeBase64(rawEncodedBytes)
        return buildString {
            appendLine(PEM_BEGIN)
            var i = 0
            while (i < b64.length) {
                val end = minOf(i + 64, b64.length)
                appendLine(b64.substring(i, end))
                i = end
            }
            append(PEM_END)
        }
    }

    fun encodeChainToPem(certs: List<InspectedCertificate>): String {
        return certs.joinToString(separator = "\n") { cert ->
            cert.pemText.ifBlank { encodeCertificateToPem(cert.rawEncodedBytes) }
        }
    }

    fun buildSuggestedExportFileName(subjectOrLabel: String, extension: String): String {
        val cn = extractCommonName(subjectOrLabel) ?: subjectOrLabel
        val clean = cn
            .replace("*.", "wildcard_")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "certificate" }
        val ext = extension.trimStart('.')
        return "$clean.$ext"
    }

    fun extractCommonName(dn: String): String? {
        val match = Regex("(?:^|,\\s*)CN=([^,]+)", RegexOption.IGNORE_CASE).find(dn)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun generateLocalRsaKey(bitSize: Int = 2048): LocalRsaSandboxKey {
        val safeBits = if (bitSize in listOf(1024, 2048, 4096)) bitSize else 2048
        val gen = KeyPairGenerator.getInstance("RSA")
        gen.initialize(safeBits)
        val pair = gen.generateKeyPair()
        val pub = pair.public as RSAPublicKey
        val modBytes = pub.modulus.toByteArray().let { arr ->
            if (arr.size > 1 && arr[0].toInt() == 0) arr.copyOfRange(1, arr.size) else arr
        }
        return LocalRsaSandboxKey(
            bitSize = pub.modulus.bitLength(),
            publicExponent = pub.publicExponent.toString(),
            modulusHex = BinaryCodec.bytesToHexString(modBytes, ":"),
            publicKeySha256 = digestColonHex(pub.encoded, "SHA-256")
        )
    }

    fun signSampleMessageWithLocalRsa(message: String, bitSize: Int = 2048): Pair<String, String> {
        val gen = KeyPairGenerator.getInstance("RSA")
        gen.initialize(if (bitSize in listOf(1024, 2048)) bitSize else 2048)
        val pair = gen.generateKeyPair()
        val sig = Signature.getInstance("SHA256withRSA")
        sig.initSign(pair.private)
        sig.update(message.toByteArray(Charsets.UTF_8))
        val sigBytes = sig.sign()
        val sigHex = BinaryCodec.bytesToHexString(sigBytes.take(32).toByteArray(), " ")
        val sigBinary = BinaryCodec.bytesToBinaryString(sigBytes.take(12).toByteArray())
        return sigHex to sigBinary
    }

    fun buildEditableReportSummary(report: SiteTlsRsaReport): String {
        return buildString {
            appendLine("=== BitShield RSA / TLS Certificate Data ===")
            appendLine("Host: ${report.host}")
            appendLine("Subject: ${report.subject}")
            appendLine("Issuer: ${report.issuer}")
            appendLine("Version: v${report.version}")
            appendLine("Serial: ${report.serialHex}")
            appendLine("Algorithm: ${report.publicKeyAlgorithm} (${report.keyBitSize}-bit)")
            appendLine("Exponent: ${report.publicExponent}")
            appendLine("Signature: ${report.signatureAlgorithm}")
            appendLine("Cipher: ${report.cipherSuite}")
            appendLine("Valid: ${report.validFrom} -> ${report.validUntil}")
            if (report.subjectAltNames.isNotEmpty()) {
                appendLine("SANs: ${report.subjectAltNames.joinToString(", ")}")
            }
            appendLine("SHA-256: ${report.sha256Fingerprint}")
            if (report.sha1Fingerprint.isNotBlank()) {
                appendLine("SHA-1: ${report.sha1Fingerprint}")
            }
            appendLine("Modulus (Hex): ${report.modulusHex}")
            if (report.pemText.isNotBlank()) {
                appendLine()
                appendLine(report.pemText)
            }
        }
    }

    fun buildCertificateSummary(cert: InspectedCertificate): String {
        return buildString {
            appendLine("=== BitShield X.509 Certificate ===")
            appendLine("Label: ${cert.label} (${cert.sourceType.labelAr})")
            appendLine("Subject: ${cert.subject}")
            appendLine("Issuer: ${cert.issuer}")
            appendLine("Version: v${cert.version} | CA: ${cert.isCaCert}")
            appendLine("Serial: ${cert.serialHex}")
            appendLine("Algorithm: ${cert.publicKeyAlgorithm} (${cert.keyBitSize}-bit)")
            appendLine("Exponent: ${cert.publicExponent}")
            appendLine("Signature: ${cert.signatureAlgorithm}")
            appendLine("Valid: ${cert.validFrom} -> ${cert.validUntil}")
            if (cert.subjectAltNames.isNotEmpty()) {
                appendLine("SANs: ${cert.subjectAltNames.joinToString(", ")}")
            }
            appendLine("SHA-256: ${cert.sha256Fingerprint}")
            appendLine("SHA-1: ${cert.sha1Fingerprint}")
            appendLine("Modulus/Key (Hex): ${cert.modulusHex}")
            appendLine()
            appendLine(cert.pemText)
        }
    }

    fun parseModulusBitLength(modulusHexInput: String): Int? {
        val clean = modulusHexInput.filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        if (clean.isEmpty()) return null
        return runCatching { BigInteger(clean, 16).bitLength() }.getOrNull()
    }

    private fun extractSubjectAltNames(cert: X509Certificate): List<String> {
        return runCatching {
            cert.subjectAlternativeNames.orEmpty().mapNotNull { entry ->
                val type = entry.getOrNull(0) as? Int ?: return@mapNotNull null
                val rawValue = entry.getOrNull(1) ?: return@mapNotNull null
                val valueStr = rawValue as? String ?: return@mapNotNull null
                val prefix = when (type) {
                    1 -> "Email"
                    2 -> "DNS"
                    6 -> "URI"
                    7 -> "IP"
                    else -> "SAN($type)"
                }
                "$prefix: $valueStr"
            }
        }.getOrDefault(emptyList())
    }

    private fun digestColonHex(bytes: ByteArray, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(bytes)
        return BinaryCodec.bytesToHexString(digest, ":")
    }

    private fun extractTlsLabel(cipherSuite: String): String = when {
        cipherSuite.startsWith("TLS_AES_") || cipherSuite.startsWith("TLS_CHACHA20_") -> "TLS 1.3"
        cipherSuite.contains("TLS") -> "TLS 1.2 / 1.3"
        else -> "TLS"
    }

    // Pure-Kotlin RFC 4648 Base64 codec (safe across API 24+ and local JVM tests)
    private const val BASE64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private val BASE64_CHAR_SET = (BASE64_ALPHABET + "=").toSet()
    private val BASE64_DECODE_TABLE = IntArray(128) { -1 }.apply {
        for (i in BASE64_ALPHABET.indices) {
            this[BASE64_ALPHABET[i].code] = i
        }
    }

    fun encodeBase64(input: ByteArray): String {
        if (input.isEmpty()) return ""
        val out = StringBuilder(((input.size + 2) / 3) * 4)
        var i = 0
        while (i < input.size) {
            val b0 = input[i].toInt() and 0xFF
            val hasB1 = i + 1 < input.size
            val hasB2 = i + 2 < input.size
            val b1 = if (hasB1) input[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) input[i + 2].toInt() and 0xFF else 0

            out.append(BASE64_ALPHABET[b0 ushr 2])
            out.append(BASE64_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            out.append(if (hasB1) BASE64_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)] else '=')
            out.append(if (hasB2) BASE64_ALPHABET[b2 and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    fun decodeBase64(input: String): ByteArray {
        val clean = input.filterNot { it.isWhitespace() }
        require(clean.isNotEmpty() && clean.length % 4 == 0) { "بيانات Base64 غير صالحة" }
        val out = ByteArrayOutputStream((clean.length / 4) * 3)
        var i = 0
        while (i < clean.length) {
            val c0 = clean[i]
            val c1 = clean[i + 1]
            val c2 = clean[i + 2]
            val c3 = clean[i + 3]

            val v0 = if (c0.code < 128) BASE64_DECODE_TABLE[c0.code] else -1
            val v1 = if (c1.code < 128) BASE64_DECODE_TABLE[c1.code] else -1
            val v2 = if (c2 == '=') 0 else if (c2.code < 128) BASE64_DECODE_TABLE[c2.code] else -1
            val v3 = if (c3 == '=') 0 else if (c3.code < 128) BASE64_DECODE_TABLE[c3.code] else -1

            require(v0 >= 0 && v1 >= 0 && v2 >= 0 && v3 >= 0) { "محارف Base64 غير صالحة داخل الشهادة" }

            out.write((v0 shl 2) or (v1 ushr 4))
            if (c2 != '=') out.write(((v1 and 0x0F) shl 4) or (v2 ushr 2))
            if (c3 != '=') out.write(((v2 and 0x03) shl 6) or v3)
            i += 4
        }
        return out.toByteArray()
    }
}

