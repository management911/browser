package com.example.data.binary

import com.example.data.local.DohProvider
import com.example.data.network.DohResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

data class RawFetchResult(
    val url: String,
    val statusCode: Int,
    val contentType: String,
    val bytes: ByteArray,
    val decodedText: String
)

class RawPageFetcher(
    private val dohProviderSupplier: () -> DohProvider = { DohProvider.CLOUDFLARE }
) {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(DohResolver.createOkHttpDns(dohProviderSupplier))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun fetchRaw(url: String): Result<RawFetchResult> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(url)
                .header("Sec-GPC", "1")
                .header("DNT", "1")
                .header("User-Agent", "BitShieldPrivacyBrowser/1.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                val maxBytes = 2 * 1024 * 1024
                val rawBytes = response.body?.source()?.use { source ->
                    val buffer = okio.Buffer()
                    var totalRead = 0L
                    while (totalRead < maxBytes) {
                        val read = source.read(buffer, minOf(16_384L, maxBytes - totalRead))
                        if (read == -1L) break
                        totalRead += read
                    }
                    buffer.readByteArray()
                } ?: ByteArray(0)
                val contentType = response.header("Content-Type") ?: "text/html; charset=utf-8"
                val decoded = String(rawBytes, StandardCharsets.UTF_8)
                RawFetchResult(
                    url = response.request.url.toString(),
                    statusCode = response.code,
                    contentType = contentType,
                    bytes = rawBytes,
                    decodedText = decoded
                )
            }
        }
    }
}
