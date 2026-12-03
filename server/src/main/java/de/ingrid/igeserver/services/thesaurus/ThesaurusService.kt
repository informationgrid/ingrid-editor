/*
 * ==================================================
 * Copyright (C) 2023-2026 wemove digital solutions GmbH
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
package de.ingrid.igeserver.services.thesaurus

import de.ingrid.igeserver.ServerException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

abstract class ThesaurusService {

    companion object {
        private const val REQUEST_TIMEOUT_SECONDS = 10L

        internal val sharedHttpClient: HttpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(REQUEST_TIMEOUT_SECONDS))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build()
    }

    internal val httpClient: HttpClient
        get() = sharedHttpClient

    abstract val id: String

    abstract fun search(term: String, options: ThesaurusSearchOptions): List<Keyword>

    fun sendRequest(method: String, url: String): String {
        val request = httpRequest(method, url)
        val resonse = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        if (resonse.statusCode() >= 400) {
            throw ServerException.withReason("Thesaurus request '${request.uri()}' failed with status code ${resonse.statusCode()}")
        }
        return resonse.body()
    }

    internal fun httpRequest(method: String, url: String) = HttpRequest.newBuilder()
        .method(method, HttpRequest.BodyPublishers.noBody())
        .uri(URI.create(url))
        .timeout(Duration.ofSeconds(REQUEST_TIMEOUT_SECONDS))
        .build()
}
