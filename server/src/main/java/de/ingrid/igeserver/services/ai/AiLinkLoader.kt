/*
 * ==================================================
 * Copyright (C) 2026 wemove digital solutions GmbH
 * ==================================================
 * Licensed under the EUPL, Version 1.2 or – as soon they will be
 * approved by the European Commission - subsequent versions of the
 * EUPL (the "Licence");
 *
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy of the Licence at:
 *
 * https://joinup.ec.europa.eu/software/page/eupl
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the Licence is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the Licence for the specific language governing permissions and
 * limitations under the Licence.
 */
package de.ingrid.igeserver.services.ai

import de.ingrid.igeserver.ClientException
import de.ingrid.igeserver.services.ai.model.AiSource
import org.apache.hc.client5.http.classic.methods.HttpGet
import org.apache.hc.client5.http.config.ConnectionConfig
import org.apache.hc.client5.http.config.RequestConfig
import org.apache.hc.client5.http.impl.DefaultSchemePortResolver
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient
import org.apache.hc.client5.http.impl.classic.HttpClients
import org.apache.hc.client5.http.impl.io.ManagedHttpClientConnectionFactory
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder
import org.apache.hc.client5.http.impl.routing.DefaultRoutePlanner
import org.apache.hc.client5.http.routing.RoutingSupport
import org.apache.hc.core5.http.ClassicHttpResponse
import org.apache.hc.core5.http.HttpHeaders
import org.apache.hc.core5.http.config.Http1Config
import org.apache.hc.core5.util.Timeout
import org.apache.logging.log4j.kotlin.logger
import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.net.URLEncoder
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

/**
 * Loads the content of links entered by users. Links within the content are not loaded.
 *
 * Only links to files are supported.
 *
 * Forbidden sources:
 * 1. Websites are rejected, since they mostly contain layout and navigation,
 * and their content is often loaded by JavaScript.
 * 2. Redirects are not followed, so that users see which address is used as the source.
 * 3. Only public addresses can be accessed, see [PublicAddressResolver]. Neither cookies nor
 * credentials are sent.
 */
object AiLinkLoader {
    private const val MAX_LINKS = 10

    // The maximum duration for loading a link.
    private val LINK_TIMEOUT = Duration.ofSeconds(15)

    // These characters are not encoded by browsers in every part of a URL, but not supported by URI.
    private val unsupportedCharacters = Regex("[\"<>\\\\^`{|}]")

    private val log = logger()

    private class WebsiteException : IOException("Website")

    /**
     * Only the first [MAX_LINKS] links are loaded. The other ones are ignored.
     *
     * @param links must be normalized, so that special characters in domains are already converted
     * @param maxTotalSize the maximum size of the uncompressed content of all links in bytes
     */
    fun load(links: List<String>, maxTotalSize: Long): List<AiSource> {
        if (links.size > MAX_LINKS) {
            log.info("Only the first $MAX_LINKS of ${links.size} links are loaded for the AI")
        }
        if (links.isEmpty()) return emptyList()

        var remainingSize = maxTotalSize
        val failed = mutableListOf<String>()
        val websites = mutableListOf<String>()
        val sources = createClient().use { client ->
            links.take(MAX_LINKS).mapNotNull { link ->
                try {
                    val content = load(client, link, remainingSize)
                    remainingSize -= content.size
                    AiSource.fromLink(link, content)
                } catch (ex: ClientException) {
                    throw ex
                } catch (_: WebsiteException) {
                    websites.add(link)
                    null
                } catch (ex: Exception) {
                    // The reason is not returned, since it could reveal details about the internal network.
                    // The link is not logged, since it could contain secrets.
                    log.info("Link could not be loaded for the AI: ${ex.javaClass.simpleName}")
                    failed.add(link)
                    null
                }
            }
        }

        // Any errors stop the request, so the AI is never called.
        // That lets users fix everything in one go before any AI cost is spent.
        val errors = listOfNotNull(
            failed.takeIf { it.isNotEmpty() }?.let { "The following links could not be loaded: ${it.joinToString()}." },
            websites.takeIf { it.isNotEmpty() }?.let { "The following links point to websites, which are not supported: ${it.joinToString()}." },
        )
        if (errors.isNotEmpty()) throw ClientException.withReason(errors.joinToString(" "))

        return sources
    }

    private fun load(client: CloseableHttpClient, link: String, maxSize: Long): ByteArray {
        val deadline = System.nanoTime() + LINK_TIMEOUT.toNanos()
        val request = HttpGet(parse(link))
        request.setHeader(HttpHeaders.ACCEPT_ENCODING, "gzip")

        // The other timeouts only limit the time between received data.
        // Therefore, a server could keep the connection open by sending small amounts of data.
        CompletableFuture.runAsync(
            { request.abort() },
            CompletableFuture.delayedExecutor(deadline - System.nanoTime(), TimeUnit.NANOSECONDS),
        )

        val response = client.executeOpen(RoutingSupport.determineHost(request), request, null)
        try {
            // Redirects are not followed and fail here as well.
            if (response.code != 200) throw IOException("Unexpected status: ${response.code}")

            // Do not load the content of websites.
            val declaredType = response.getFirstHeader(HttpHeaders.CONTENT_TYPE)?.value
            if (declaredType != null && AiSourceConverter.isWebsiteType(declaredType)) throw WebsiteException()

            // Limit the uncompressed size and do not rely on the size specified by the server.
            val content = getUncompressedStream(response)?.readNBytes(Math.toIntExact(maxSize + 1)) ?: ByteArray(0)

            // Check the validity of content.
            if (System.nanoTime() >= deadline) throw IOException("Timeout")
            if (content.size > maxSize) {
                throw ClientException.withReason("The total size of the files and links must not exceed 10 MB.")
            }
            if (content.isEmpty()) throw IOException("No content")
            if (AiSourceConverter.isWebsite(content, declaredType)) throw WebsiteException()

            return content
        } finally {
            // Abort the request first, since closing the response would read the remaining content.
            // This attempt fails for an aborted request, which must not replace the result.
            request.abort()
            runCatching { response.close() }
        }
    }

    // Only gzip is supported, since it is uncompressed while reading, so that its size can be limited.
    private fun getUncompressedStream(response: ClassicHttpResponse): InputStream? {
        val stream = response.entity?.content ?: return null
        val encodings = response.getHeaders(HttpHeaders.CONTENT_ENCODING).map { it.value.trim().lowercase() }

        return when (encodings) {
            emptyList<String>(), listOf("identity") -> stream
            listOf("gzip"), listOf("x-gzip") -> GZIPInputStream(stream)
            else -> throw IOException("Unsupported content encoding")
        }
    }

    private fun parse(link: String): URI {
        val uri = URI(encode(link))
        val isValid = uri.scheme?.lowercase() in setOf("http", "https") && uri.host != null && uri.rawUserInfo == null
        if (!isValid) throw IOException("Invalid link")

        // Encode special characters in the path and query.
        return URI(uri.toASCIIString())
    }

    private fun encode(link: String): String = link.trim().replace(unsupportedCharacters) { URLEncoder.encode(it.value, Charsets.UTF_8) }

    private fun createClient(): CloseableHttpClient {
        val connectionManager = PoolingHttpClientConnectionManagerBuilder.create()
            .setDnsResolver(PublicAddressResolver)
            .setDefaultConnectionConfig(
                ConnectionConfig.custom()
                    .setConnectTimeout(Timeout.ofSeconds(5))
                    .setSocketTimeout(Timeout.ofSeconds(10))
                    .build(),
            )
            .setConnectionFactory(
                // The size of the headers is not limited by default.
                ManagedHttpClientConnectionFactory.builder()
                    .http1Config(Http1Config.custom().setMaxLineLength(16 * 1024).setMaxHeaderCount(100).build())
                    .build(),
            )
            .build()

        return HttpClients.custom()
            .setConnectionManager(connectionManager)
            // Always connect directly, because a proxy would resolve the hosts without checking their addresses.
            .setRoutePlanner(DefaultRoutePlanner(DefaultSchemePortResolver.INSTANCE))
            .setDefaultRequestConfig(RequestConfig.custom().setProtocolUpgradeEnabled(false).build())
            // This would support many formats depending on the available libraries, see getUncompressedStream().
            .disableContentCompression()
            .disableRedirectHandling()
            .disableCookieManagement()
            .disableAuthCaching()
            .disableAutomaticRetries()
            .build()
    }
}
