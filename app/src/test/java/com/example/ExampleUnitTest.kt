package com.example

import com.example.data.binary.BinaryCodec
import com.example.data.binary.BinaryDecodeResult
import com.example.data.binary.HtmlSourceFormatter
import com.example.data.local.DohProvider
import com.example.data.local.UserAgentMode
import com.example.data.network.DohResolver
import com.example.data.privacy.StealthScripts
import com.example.data.privacy.TrackerBlocker
import com.example.data.security.RsaCertificateInspector
import com.example.data.share.AppShareHelper
import com.example.data.webmaster.WebmasterDataParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun binaryRoundTrip_arabicAndHtml_succeeds() {
        val sample = "<h1>هذا متصفح</h1>"
        val bytes = BinaryCodec.textToUtf8Bytes(sample)
        val binary = BinaryCodec.bytesToBinaryString(bytes)
        val decoded = BinaryCodec.decodeBinaryString(binary)
        assertTrue(decoded is BinaryDecodeResult.Success)
        assertEquals(sample, (decoded as BinaryDecodeResult.Success).text)
    }

    @Test
    fun binaryDecode_unalignedBits_returnsError() {
        val result = BinaryCodec.decodeBinaryString("11011001 100")
        assertTrue(result is BinaryDecodeResult.Error)
    }

    @Test
    fun flipBit_togglesSingleBitInByte() {
        val original = byteArrayOf(0b01000001) // 'A' (65)
        val flipped = BinaryCodec.flipBit(original, byteIndex = 0, bitIndexFromMsb = 2) // 'a' (97)
        assertEquals("a", String(flipped, Charsets.UTF_8))
    }

    @Test
    fun trackerBlocker_blocksThirdPartyTracker_andAllowsFirstParty() {
        val blocked = TrackerBlocker.matchTracker(
            requestUrl = "https://www.google-analytics.com/analytics.js",
            pageUrl = "https://example.com/article"
        )
        assertNotNull(blocked)

        val firstParty = TrackerBlocker.matchTracker(
            requestUrl = "https://example.com/assets/app.js",
            pageUrl = "https://example.com/article"
        )
        assertNull(firstParty)
    }

    @Test
    fun rsaInspector_generatesKeyAndSignsMessage() {
        val key = RsaCertificateInspector.generateLocalRsaKey(1024)
        assertEquals(1024, key.bitSize)
        assertEquals("65537", key.publicExponent)
        assertEquals(1024, RsaCertificateInspector.parseModulusBitLength(key.modulusHex))

        val (hexSig, binSig) = RsaCertificateInspector.signSampleMessageWithLocalRsa("BitShield", 1024)
        assertTrue(hexSig.isNotBlank())
        assertTrue(binSig.isNotBlank())
    }

    @Test
    fun htmlSourceFormatter_indentsNestedTags() {
        val formatted = HtmlSourceFormatter.formatReadableHtml("<html><body><h1>Hi</h1></body></html>")
        val lines = formatted.lines()
        assertEquals("<html>", lines[0])
        assertEquals("  <body>", lines[1])
        assertEquals("    <h1>Hi</h1>", lines[2])
        assertEquals("  </body>", lines[3])
        assertEquals("</html>", lines[4])
    }

    @Test
    fun webmasterSeoScore_andUserAgentModes_areValid() {
        val strongReport = com.example.ui.browser.SeoAuditReport(
            url = "https://example.com",
            title = "Example Site",
            description = "Clean privacy browser test page",
            canonical = "https://example.com",
            viewport = "width=device-width, initial-scale=1",
            h1Count = 1,
            imgCount = 2,
            imgsMissingAlt = 0
        )
        assertEquals(100, WebmasterDataParser.computeSeoScore(strongReport))

        val weakReport = com.example.ui.browser.SeoAuditReport(h1Count = 0, imgCount = 3, imgsMissingAlt = 2)
        assertEquals(0, WebmasterDataParser.computeSeoScore(weakReport))
        assertNotNull(UserAgentMode.DESKTOP.userAgentString)
        assertNotNull(UserAgentMode.WEBMASTER_INSPECTOR.userAgentString)
        assertNull(UserAgentMode.MOBILE.userAgentString)
    }

    @Test
    fun adBlocker_blocksAdAndPopupDomains_andRespectsToggles() {
        val popupAd = TrackerBlocker.matchRequest(
            requestUrl = "https://cdn.popads.net/pop.js",
            pageUrl = "https://news.example.org/post",
            blockTrackers = false,
            blockAds = true
        )
        assertNotNull(popupAd)

        val adPath = TrackerBlocker.matchRequest(
            requestUrl = "https://ads-host.thirdparty.net/pagead/show_ads.js",
            pageUrl = "https://news.example.org/post",
            blockTrackers = false,
            blockAds = true
        )
        assertNotNull(adPath)

        val disabled = TrackerBlocker.matchRequest(
            requestUrl = "https://cdn.popads.net/pop.js",
            pageUrl = "https://news.example.org/post",
            blockTrackers = false,
            blockAds = false
        )
        assertNull(disabled)

        assertTrue(StealthScripts.COSMETIC_AD_SHIELD_JS.contains("adsbygoogle"))
        assertTrue(StealthScripts.STEALTH_PRIVACY_JS.contains("globalPrivacyControl"))
        assertTrue(StealthScripts.STEALTH_PRIVACY_JS.contains("RTCPeerConnection"))
    }

    @Test
    fun dohResolver_buildsAndParsesRfc8484Packet_andValidatesProviders() {
        assertEquals("example.com", DohResolver.normalizeDomainInput("https://example.com/path?x=1"))
        assertEquals("https://cloudflare-dns.com/dns-query", DohProvider.CLOUDFLARE.endpointUrl)
        assertEquals("https://dns.google/dns-query", DohProvider.GOOGLE.endpointUrl)
        assertEquals("https://dns.quad9.net/dns-query", DohProvider.QUAD9.endpointUrl)

        val query = DohResolver.buildDnsQueryPacket("example.com", DohResolver.DNS_TYPE_A)
        assertTrue(query.size > 16)
        assertEquals(0x01, query[2].toInt() and 0xFF) // RD=1
        assertEquals(0x01, query[5].toInt() and 0xFF) // QDCOUNT=1

        // Synthetic DNS response echoing 1 question + 1 compressed-name A record (93.184.216.34, TTL 300)
        val response = byteArrayOf(
            0x00, 0x00,             // ID
            0x81.toByte(), 0x80.toByte(), // Flags: response, recursion desired/available, RCODE=0
            0x00, 0x01,             // QDCOUNT = 1
            0x00, 0x01,             // ANCOUNT = 1
            0x00, 0x00, 0x00, 0x00, // NSCOUNT=0, ARCOUNT=0
            // Question: example.com
            0x07, 'e'.code.toByte(), 'x'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte(), 'p'.code.toByte(), 'l'.code.toByte(), 'e'.code.toByte(),
            0x03, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0x00,
            0x00, 0x01,             // QTYPE A
            0x00, 0x01,             // QCLASS IN
            // Answer: pointer to offset 12 (0xC00C), TYPE A, CLASS IN, TTL 300, RDLENGTH 4, 93.184.216.34
            0xC0.toByte(), 0x0C,
            0x00, 0x01,
            0x00, 0x01,
            0x00, 0x00, 0x01, 0x2C,
            0x00, 0x04,
            93.toByte(), 184.toByte(), 216.toByte(), 34.toByte()
        )
        val parsed = DohResolver.parseDnsResponse(response)
        assertEquals(0, parsed.rcode)
        assertEquals(listOf("93.184.216.34"), parsed.ips)
        assertEquals(300, parsed.minTtlSeconds)
    }

    @Test
    fun appShareHelper_formatsSizeFilenameAndDeveloperCredit() {
        assertEquals("تم التطوير بواسطة مستور الحربي", AppShareHelper.DEVELOPER_CREDIT_AR)
        assertEquals("BitShield-v1.0.apk", AppShareHelper.buildSuggestedApkFileName("1.0"))
        assertEquals("2.00 MB", AppShareHelper.formatApkSize(2L * 1024L * 1024L))
        assertEquals("512 KB", AppShareHelper.formatApkSize(512L * 1024L))
    }

    @Test
    fun certificateInspector_parsesAndExportsDerAndPemChains() {
        val certBytes1 = buildMinimalSelfSignedX509Der("bitshield.test", 2048)
        val certBytes2 = buildMinimalSelfSignedX509Der("ca.bitshield.test", 2048)

        val parsedDer = RsaCertificateInspector.parseCertificatesFromBytes(certBytes1, "test.der")
        assertTrue(parsedDer.isSuccess)
        val cert1 = parsedDer.getOrThrow().single()
        assertEquals("bitshield.test", cert1.label)
        assertEquals("RSA", cert1.publicKeyAlgorithm)
        assertEquals(2048, cert1.keyBitSize)
        assertEquals("65537", cert1.publicExponent)
        assertTrue(cert1.pemText.startsWith("-----BEGIN CERTIFICATE-----"))
        assertTrue(cert1.pemText.endsWith("-----END CERTIFICATE-----"))
        assertEquals(certBytes1.toList(), cert1.rawEncodedBytes.toList())

        val cert2 = RsaCertificateInspector.parseCertificatesFromBytes(certBytes2, "ca.cer")
            .getOrThrow().single()
        val chainPem = RsaCertificateInspector.encodeChainToPem(listOf(cert1, cert2))
        val parsedChain = RsaCertificateInspector.parseCertificatesFromPemText(chainPem, "chain.pem")
            .getOrThrow()
        assertEquals(2, parsedChain.size)
        assertEquals("bitshield.test", parsedChain[0].label)
        assertEquals("ca.bitshield.test", parsedChain[1].label)

        assertEquals(
            "wildcard_example.com.pem",
            RsaCertificateInspector.buildSuggestedExportFileName("CN=*.example.com, O=Test", "pem")
        )

        val privateKeyRejected = RsaCertificateInspector.parseCertificatesFromPemText(
            "-----BEGIN PRIVATE KEY-----\nMIIBVQ==\n-----END PRIVATE KEY-----"
        )
        assertTrue(privateKeyRejected.isFailure)
    }

    @Test
    fun systemWebViewSettings_hasSecureDefaultsAndNormalizesBounds() {
        val defaults = com.example.data.local.SystemWebViewSettings()
        assertEquals(100, defaults.textZoomPercent)
        assertEquals(16, defaults.defaultFontSize)
        assertEquals(8, defaults.minimumFontSize)
        assertEquals(13, defaults.defaultFixedFontSize)
        assertTrue(defaults.safeBrowsingEnabled)
        assertTrue(defaults.domStorageEnabled)
        assertTrue(defaults.mediaPlaybackRequiresUserGesture)
        assertTrue(defaults.backForwardCacheEnabled)
        assertTrue(defaults.webAuthnEnabled)
        assertTrue(!defaults.paymentRequestEnabled)
        assertTrue(!defaults.audioMuted)
        assertTrue(!defaults.jsTimersPaused)
        assertTrue(!defaults.allowFileAccess)
        assertTrue(!defaults.allowContentAccess)
        assertTrue(!defaults.jsCanOpenWindowsAutomatically)
        assertEquals(
            com.example.data.local.WebViewMixedContentOption.COMPATIBILITY,
            defaults.mixedContentOption
        )
        assertEquals(
            com.example.data.local.WebViewCacheOption.DEFAULT,
            defaults.cacheOption
        )
        assertEquals(
            com.example.data.local.WebViewOverScrollOption.IF_CONTENT_SCROLLS,
            defaults.overScrollOption
        )
        assertEquals(
            com.example.data.local.WebViewRendererPriorityOption.BOUND,
            defaults.rendererPriorityOption
        )

        val clamped = defaults.copy(
            textZoomPercent = 400,
            defaultFontSize = 2,
            minimumFontSize = 99,
            defaultFixedFontSize = 60
        ).normalized()
        assertEquals(200, clamped.textZoomPercent)
        assertEquals(8, clamped.defaultFontSize)
        assertEquals(24, clamped.minimumFontSize)
        assertEquals(32, clamped.defaultFixedFontSize)
    }

    @Test
    fun systemWebViewDiagnostics_filtersFeaturesByQueryAndSupport() {
        val sample = listOf(
            com.example.data.local.SystemWebViewFeatureItem(
                apiName = "BACK_FORWARD_CACHE",
                titleAr = "كاش التنقل الفوري",
                descriptionAr = "تسريع التنقل",
                supported = true
            ),
            com.example.data.local.SystemWebViewFeatureItem(
                apiName = "MULTI_PROFILE",
                titleAr = "تعدد الملفات",
                descriptionAr = "عزل البيانات",
                supported = false
            )
        )
        assertEquals(
            2,
            com.example.data.local.SystemWebViewDiagnostics.filterFeatures(
                sample,
                "",
                com.example.data.local.SystemWebViewFeatureFilter.ALL
            ).size
        )
        assertEquals(
            1,
            com.example.data.local.SystemWebViewDiagnostics.filterFeatures(
                sample,
                "",
                com.example.data.local.SystemWebViewFeatureFilter.SUPPORTED
            ).size
        )
        assertEquals(
            "MULTI_PROFILE",
            com.example.data.local.SystemWebViewDiagnostics.filterFeatures(
                sample,
                "multi",
                com.example.data.local.SystemWebViewFeatureFilter.UNSUPPORTED
            ).single().apiName
        )
    }

    private fun buildMinimalSelfSignedX509Der(commonName: String, keyBits: Int): ByteArray {
        val keyGen = java.security.KeyPairGenerator.getInstance("RSA")
        keyGen.initialize(keyBits)
        val keyPair = keyGen.generateKeyPair()

        fun derLength(len: Int): ByteArray = when {
            len < 128 -> byteArrayOf(len.toByte())
            len < 256 -> byteArrayOf(0x81.toByte(), len.toByte())
            else -> byteArrayOf(0x82.toByte(), (len shr 8).toByte(), (len and 0xFF).toByte())
        }

        fun derTlv(tag: Int, content: ByteArray): ByteArray =
            byteArrayOf(tag.toByte()) + derLength(content.size) + content

        fun derSeq(vararg items: ByteArray): ByteArray {
            val total = items.fold(ByteArray(0)) { acc, b -> acc + b }
            return derTlv(0x30, total)
        }

        // sha256WithRSAEncryption OID: 1.2.840.113549.1.1.11 + NULL
        val sha256RsaOid = byteArrayOf(
            0x06, 0x09,
            0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(), 0x0D, 0x01, 0x01, 0x0B
        )
        val algId = derSeq(sha256RsaOid, byteArrayOf(0x05, 0x00))

        // CN=<commonName>: OID 2.5.4.3 (06 03 55 04 03) + UTF8String
        val cnAttr = derSeq(
            byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x03),
            derTlv(0x0C, commonName.toByteArray(Charsets.UTF_8))
        )
        val rdnSet = derTlv(0x31, cnAttr)
        val name = derSeq(rdnSet)

        // Validity: 2024-01-01 to 2035-01-01 UTCTime
        val validity = derSeq(
            derTlv(0x17, "240101000000Z".toByteArray(Charsets.US_ASCII)),
            derTlv(0x17, "350101000000Z".toByteArray(Charsets.US_ASCII))
        )

        val version = derTlv(0xA0, derTlv(0x02, byteArrayOf(0x02))) // v3
        val serial = derTlv(0x02, byteArrayOf(0x12, 0x34, 0x56))
        val spki = keyPair.public.encoded

        val tbs = derSeq(version, serial, algId, name, validity, name, spki)
        val sig = java.security.Signature.getInstance("SHA256withRSA").apply {
            initSign(keyPair.private)
            update(tbs)
        }.sign()
        val sigBitString = derTlv(0x03, byteArrayOf(0x00) + sig)
        return derSeq(tbs, algId, sigBitString)
    }
}
