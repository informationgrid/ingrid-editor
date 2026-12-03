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

import com.sun.net.httpserver.HttpServer
import de.ingrid.igeserver.ServerException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.shouldBe
import java.net.InetSocketAddress
import java.time.Duration

class ThesaurusServiceResourceTest :
    ShouldSpec({
        should("reuse a configured client and preserve request behavior") {
            val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
            server.createContext("/ok") { exchange ->
                val body = "success".toByteArray()
                exchange.sendResponseHeaders(200, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            }
            server.createContext("/redirect") { exchange ->
                exchange.responseHeaders.add("Location", "/ok")
                exchange.sendResponseHeaders(302, -1)
                exchange.close()
            }
            server.createContext("/error") { exchange ->
                exchange.sendResponseHeaders(503, -1)
                exchange.close()
            }
            server.start()

            try {
                val service = TestThesaurusService()
                val secondService = TestThesaurusService()
                val baseUrl = "http://127.0.0.1:${server.address.port}"

                (service.httpClient === secondService.httpClient) shouldBe true
                service.request("$baseUrl/ok") shouldBe "success"
                secondService.request("$baseUrl/redirect") shouldBe "success"
                shouldThrow<ServerException> {
                    service.request("$baseUrl/error")
                }

                service.httpClient.connectTimeout().orElseThrow() shouldBe Duration.ofSeconds(10)
                service.httpClient.followRedirects() shouldBe java.net.http.HttpClient.Redirect.NORMAL
                service.httpRequest("GET", "$baseUrl/ok").timeout().orElseThrow() shouldBe Duration.ofSeconds(10)
            } finally {
                server.stop(0)
            }
        }
    })

private class TestThesaurusService : ThesaurusService() {
    override val id = "test"

    override fun search(term: String, options: ThesaurusSearchOptions): List<Keyword> = emptyList()

    fun request(url: String): String = sendRequest("GET", url)
}
