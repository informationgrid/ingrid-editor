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
package de.ingrid.igeserver.zabbix

import de.ingrid.igeserver.configuration.ZabbixProperties
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.ShouldSpec
import io.kotest.core.test.TestCase
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.module.kotlin.jacksonObjectMapper

class ZabbixServiceTest : ShouldSpec() {

    val props = ZabbixProperties("", "https://abc.de", "", emptyList(), "", 0, "", ZabbixProperties.Cleanup("", 20, 365))
    private lateinit var service: ZabbixService
    private lateinit var client: HttpClient
    private var requestCount: Int = 0

    override suspend fun beforeEach(testCase: TestCase) {
        super.beforeEach(testCase)
        requestCount = 0
    }

    init {

        should("do nothing when there are no uploads") {

            val engine = MockEngine { request ->
                requestCount++
                val bodyText = requestBodyAsText(request.body)
                val payload = when {
                    bodyText.contains("hostgroup.get") -> """{ "result": [{ "groupid": "1"}] }"""
                    bodyText.contains("host.create") -> """{ "result": { "hostids": [ "1" ] } }"""
                    bodyText.contains("user.create") -> """{ "result": { "userids": [ "1" ] } }"""
                    else -> """{ "result": [] }"""
                }
                respond(
                    content = payload,
                    status = HttpStatusCode.OK,
                    headers = headersOf("Content-Type", "application/json"),
                )
            }

            client = HttpClient(engine)
            service = ZabbixService(props, client)

            val data = prepareZabbixData(emptyList())
            service.addOrUpdateDocument(data)

            // requests for document, httptest, hostgroup and host
            requestCount shouldBe 7
        }

        should("remove trigger of a removed upload whose label contains quotes and backslashes") {
            val requests = mutableListOf<JsonNode>()
            val engine = zabbixEngine(requests) { method, params ->
                when {
                    method == "httptest.get" && (params.has("selectSteps") || params.has("httptestids")) ->
                        """{ "result": [$remoteScenarioWithQuotes] }"""

                    method == "trigger.get" &&
                        params["filter"]["description"][0].asString().startsWith("Dokument: Gutachten \"Lärm\" \\ Teil 1") ->
                        """{ "result": [{ "triggerid": "42" }] }"""

                    method == "hostgroup.get" -> """{ "result": [{ "groupid": "1"}] }"""

                    method == "host.create" -> """{ "result": { "hostids": [ "1" ] } }"""

                    else -> """{ "result": [] }"""
                }
            }
            service = ZabbixService(props, HttpClient(engine))

            service.addOrUpdateDocument(prepareZabbixData(emptyList()))

            val expireRequest = requests.single { it["method"].asString() == "httptest.update" }
            expireRequest["params"]["httptestid"].asString() shouldBe "7"
            expireRequest["params"]["tags"].any { it["tag"].asString() == "expired" } shouldBe true

            val deleteRequest = requests.single { it["method"].asString() == "trigger.delete" }
            deleteRequest["params"][0].asString() shouldBe "42"
        }

        should("report the Zabbix error instead of failing with a NullPointerException") {
            val engine = zabbixEngine(mutableListOf()) { method, _ ->
                when (method) {
                    "httptest.get" -> """{ "result": [$remoteScenarioWithQuotes] }"""
                    "trigger.get" -> """{ "jsonrpc": "2.0", "error": { "code": -32602, "message": "Invalid params.", "data": "Something went wrong." }, "id": 1 }"""
                    else -> """{ "result": [] }"""
                }
            }
            service = ZabbixService(props, HttpClient(engine))

            val exception = shouldThrow<ZabbixApiException> {
                service.addOrUpdateDocument(prepareZabbixData(emptyList()))
            }
            exception.message shouldBe "Zabbix API error: Invalid params.: Something went wrong."
        }

        should("get Problems for a catalog") {
            val engine = MockEngine { request ->
                requestCount++
                val bodyText = requestBodyAsText(request.body)
                val payload =
                    if (bodyText.contains("hostgroup.get")) {
                        """{ "result": [{ "groupid": "1"}] }"""
                    } else {
                        """
                        {
                          "jsonrpc": "2.0",
                          "result": [
                            {
                              "eventid": "eventid",
                              "objectid": "objectid",
                              "clock": "1701598217",
                              "name": "Dokument: Name",
                              "severity": "4",
                              "tags": [
                                {"tag": "document name","value": "doc_name"},
                                {"tag": "document url","value": "doc.url"},
                                {"tag": "id","value": "doc_uuid"},
                                {"tag": "name","value": "dataset_name"},
                                {"tag": "url","value": "dataset.url"}
                              ]
                            },
                            {
                              "eventid": "eventid2",
                              "objectid": "objectid2",
                              "clock": "1701598000",
                              "name": "Dokument: Name2",
                              "severity": "4",
                              "tags": [
                                {"tag": "document name","value": "doc_name2"},
                                {"tag": "document url","value": "doc.url2"},
                                {"tag": "id","value": "doc_uuid2"},
                                {"tag": "name","value": "dataset_name2"},
                                {"tag": "url","value": "dataset.url2"}
                              ]
                            }
                          ],
                          "id": 1
                        }
                        """.trimIndent()
                    }
                respond(
                    content = payload,
                    status = HttpStatusCode.OK,
                    headers = headersOf("Content-Type", "application/json"),
                )
            }

            client = HttpClient(engine)
            service = ZabbixService(props, client)

            val problems = service.getProblems("test_catalog")
            problems.size shouldBe 2
            problems[0].eventid shouldBe "eventid"
            problems[0].objectid shouldBe "objectid"
            problems[0].clock shouldBe "1701598217"
            problems[0].name shouldBe "dataset_name"
            problems[0].docName shouldBe "doc_name"
            problems[0].docUrl shouldBe "doc.url"
            problems[0].docUuid shouldBe "doc_uuid"
            problems[0].url shouldBe "dataset.url"
        }
    }

    private fun prepareZabbixData(uploads: List<ZabbixModel.Upload>): ZabbixModel.ZabbixData = ZabbixModel.ZabbixData("", "", "", "", "", "", uploads)

    private val remoteScenarioWithQuotes = """
        {
          "httptestid": "7",
          "name": "Gutachten \"Lärm\" \\ Teil 1 abcd",
          "steps": [{ "name": "Gutachten \"Lärm\" \\ Teil 1 abcd", "url": "https://example.com/old-link" }],
          "tags": [
            { "tag": "id", "value": "doc-uuid" },
            { "tag": "document name", "value": "Gutachten \"Lärm\" \\ Teil 1" },
            { "tag": "document url", "value": "https://example.com/old-link" }
          ]
        }
    """.trimIndent()

    /**
     * Behaves like the Zabbix API: an invalid JSON body is answered with HTTP 200 and an "error" object.
     */
    private fun zabbixEngine(requests: MutableList<JsonNode>, respondTo: (method: String, params: JsonNode) -> String) = MockEngine { request ->
        val bodyText = requestBodyAsText(request.body)
        val payload = try {
            val json = jacksonObjectMapper().readTree(bodyText)
            requests.add(json)
            respondTo(json["method"].asString(), json["params"])
        } catch (_: JacksonException) {
            """{ "jsonrpc": "2.0", "error": { "code": -32700, "message": "Parse error.", "data": "Invalid JSON." }, "id": 1 }"""
        }
        respond(content = payload, status = HttpStatusCode.OK, headers = headersOf("Content-Type", "application/json"))
    }

    private fun requestBodyAsText(body: Any): String = when (body) {
        is TextContent -> body.text
        is ByteArrayContent -> body.bytes().decodeToString()
        is OutgoingContent.ReadChannelContent -> ""
        else -> ""
    }
}
