/*
 * ==================================================
 * Copyright (C) 2024-2026 wemove digital solutions GmbH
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
package de.ingrid.igeserver.exports.ingrid

import de.ingrid.igeserver.exports.ExportOptions
import de.ingrid.igeserver.exports.GENERATED_UUID_REGEX
import de.ingrid.igeserver.exports.convertToDocument
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.DocumentWrapper
import de.ingrid.igeserver.profiles.ingrid.exporter.IngridLuceneExporter
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneCommunication
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneContact
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDataTemporal
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDatasource
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDocumentInGrid
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDocumentOpenData
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneIngrid
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneKeyValue
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneKeyword
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneMetadata
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneOpenData
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneSpatial
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneTemporal
import de.ingrid.igeserver.schema.SchemaUtils
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.mockk.every
import tools.jackson.module.kotlin.jacksonObjectMapper

class LuceneModelTest : GeodatasetBase() {

    private lateinit var luceneExporter: IngridLuceneExporter

    override suspend fun beforeSpec(spec: io.kotest.core.spec.Spec) {
        super.beforeSpec(spec)
        this.luceneExporter = IngridLuceneExporter(
            this.codelistHandler,
            this.uploadConfig,
            this.catalogService,
            this.documentService,
        )
    }

    init {
        should("serialize LuceneDocumentInGrid to valid JSON with Jackson") {
            val doc = LuceneDocumentInGrid(
                id = "test-uuid-1234",
                metadata = LuceneMetadata(
                    dataType = "INGRID",
                    created = "2026-09-15T12:00:00.000Z",
                    modified = "2026-09-15T12:00:00.000Z",
                    partner = "bb",
                    provider = "test_provider",
                    language = "ger",
                    datasource = LuceneDatasource(
                        id = "test-catalog",
                        name = "Test Catalog",
                    ),
                ),
                title = "Test Dataset Title",
                description = "Test dataset description",
                spatials = listOf(
                    LuceneSpatial(
                        name = "Test Polygon",
                        bbox = listOf(10.0, 50.0, 11.0, 51.0),
                        geometry = """{"type":"Polygon","coordinates":[[[10,50],[10,51],[11,51],[11,50],[10,50]]]}""",
                    ),
                ),
                temporal = LuceneTemporal(
                    dataTemporal = listOf(
                        LuceneDataTemporal(
                            dateType = "created",
                            date = "2026-09-15T12:00:00Z",
                        ),
                    ),
                    status = "abgeschlossen",
                ),
                keywords = listOf(
                    LuceneKeyword(
                        term = "Umwelt",
                        id = "123",
                        source = "gemet",
                    ),
                ),
                contacts = listOf(
                    LuceneContact(
                        role = "pointOfContact",
                        name = "Test Contact",
                        communications = listOf(
                            LuceneCommunication(type = "email", value = "test@example.com"),
                        ),
                        locality = "Berlin",
                        country = "DEU",
                        administrativeArea = "Berlin",
                    ),
                ),
                ingrid = LuceneIngrid(
                    documentType = "InGridDataset",
                    alternateTitle = "Alt Title",
                    licenses = emptyList(),
                    parentIdentifier = null,
                    datasourceIdentifier = "https://example.com/dataset/123",
                    specificUsage = "Testing",
                    purpose = "Unit Testing",
                    orderInfo = null,
                ),
            )

            val mapper = jacksonObjectMapper()
            val json = mapper.writeValueAsString(doc)

            json shouldContain "\"${'$'}schema\":\"https://schema.ingrid-oss.eu/index/draft/index-ingrid.html\""
            json shouldContain """"data_type":"INGRID""""
            json shouldContain """"type":"Polygon""""
            json shouldContain """"term":"Umwelt""""
            json shouldContain """"ingrid""""
            json shouldContain """"ingrid":{"document_type":"InGridDataset""""
        }

        should("serialize LuceneDocumentOpenData to valid JSON with Jackson") {
            val doc = LuceneDocumentOpenData(
                id = "opendata-uuid-5678",
                metadata = LuceneMetadata(
                    dataType = "OPENDATA",
                    created = "2026-09-15T12:00:00.000Z",
                    modified = "2026-09-15T12:00:00.000Z",
                    partner = "hh",
                    provider = "opendata_provider",
                    language = LuceneKeyValue("de", "Deutsch"),
                    datasource = LuceneDatasource(
                        id = "opendata-catalog",
                        name = "OpenData Catalog",
                    ),
                ),
                title = "Open Data Dataset Title",
                description = "Open Data dataset description",
                temporal = LuceneTemporal(),
                fulltext = listOf("opendata-uuid-5678"),
                opendata = LuceneOpenData(
                    landingPage = "https://example.com/opendata",
                    legalBasis = "Open Data Law",
                ),
            )

            val mapper = jacksonObjectMapper()
            val json = mapper.writeValueAsString(doc)

            json shouldContain "\"${'$'}schema\":\"https://schema.ingrid-oss.eu/index/draft/schema/index-opendata.json\""
            json shouldContain """"data_type":"OPENDATA""""
            json shouldContain """"opendata""""
            json shouldContain """"landing_page":"https://example.com/opendata""""
            json shouldContain """"legal_basis":"Open Data Law""""
        }

        should("export geo-dataset using Jackson-based IngridLuceneExporter") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/geo-dataset.minimal.sample.json")
            val doc = convertToDocument(input)
            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false)).toString()
                .replace(GENERATED_UUID_REGEX, "ID_00000000-0000-0000-0000-000000000000")

            result shouldNotBe null
            result shouldContain "\"${'$'}schema\":\"https://schema.ingrid-oss.eu/index/draft/index-ingrid.html\""
            result shouldContain """"data_type":"INGRID""""
            result shouldContain """"title":"Test-Datensatz Minimal""""
            result shouldContain """"language":"de""""
            result shouldContain """"name_ref_uri":"/codelist/6500/20""""
            SchemaUtils.validate(result, SchemaUtils.getJsonFileContent("/templates/export/ingrid/schemes/index-ingrid.json"))
        }

        should("export properties as tags in Lucene document") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/geo-dataset.minimal.sample.json")
            val doc = convertToDocument(input)
            doc.data.putObject("properties").apply {
                put("isOpenData", true)
                put("isHvd", false)
                put("isInspireIdentified", "conform")
                putObject("invekos").put("key", "gsaa")
                putObject("subType").put("key", "5")
            }

            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false))

            result.get("tags").values().map { it.asString() } shouldBe listOf(
                "isOpenData",
                "isInspireIdentified:conform",
                "isInspireIdentified",
                "invekos:gsaa",
                "invekos",
                "subType:5",
                "subType",
            )
            SchemaUtils.validate(
                result.toString(),
                SchemaUtils.getJsonFileContent("/templates/export/ingrid/schemes/index-ingrid.json"),
            )
        }

        should("export property keywords in Lucene document without duplicating opendata") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/geo-dataset.minimal.sample.json")
            val doc = convertToDocument(input)
            doc.data.putObject("properties").apply {
                put("isOpenData", true)
                put("isAdVCompatible", true)
                put("isInspireIdentified", "conform")
                put("isIzg", true)
            }
            doc.data.putObject("keywords").putArray("free").addObject().put("label", "opendata")

            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false))

            result.get("keywords").values()
                .filter { it.get("source").asString() == "free" }
                .map { it.get("term").asString() } shouldBe listOf(
                "opendata",
                "AdVMIS",
                "inspireidentifiziert",
                "izg-relevant",
            )
        }

        should("export distribution formats and digital transfer options in Lucene document") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/geo-dataset.minimal.sample.json")
            val doc = convertToDocument(input)
            val distributionFormats = doc.data.putObject("distribution").putArray("format")
            distributionFormats.addObject().apply {
                putObject("name").put("key", "21").put("value", "PDF")
                put("version", "1.0")
                put("compression", "ZIP")
                put("specification", "PDF/A")
            }
            distributionFormats.addObject().putObject("name").put("value", "GeoJSON")
            doc.data.putArray("digitalTransferOptions").addObject().apply {
                putObject("name").put("value", "Direct download")
                putObject("transferSize").apply {
                    put("value", "12")
                    putObject("unit").put("key", "MB")
                }
                put("mediumNote", "Available online")
            }

            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false))

            val ingrid = result.get("ingrid")
            val format = ingrid.get("distribution").get("format").get(0)
            format.get("name").asString() shouldBe "PDF"
            format.get("name_ref_uri").asString() shouldBe "/codelist/1320/21"
            format.get("version").asString() shouldBe "1.0"
            format.get("compression").asString() shouldBe "ZIP"
            format.get("specification").asString() shouldBe "PDF/A"
            ingrid.get("distribution").get("format").get(1).get("name").asString() shouldBe "GeoJSON"
            ingrid.get("distribution").get("format").get(1).has("name_ref_uri") shouldBe false

            val transferOption = ingrid.get("digitalTransferOptions").get(0)
            transferOption.get("name").asString() shouldBe "Direct download"
            transferOption.get("transferSize").get("value").asInt() shouldBe 12
            transferOption.get("transferSize").get("unit").asString() shouldBe "MB"
            transferOption.get("mediumNote").asString() shouldBe "Available online"
            SchemaUtils.validate(
                result.toString(),
                SchemaUtils.getJsonFileContent("/templates/export/ingrid/schemes/index-ingrid.json"),
            )
        }

        should("preserve decimal transfer sizes and omit blank or missing sizes") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/geo-dataset.minimal.sample.json")
            val doc = convertToDocument(input)
            doc.data.putArray("digitalTransferOptions").apply {
                addObject().apply {
                    putObject("name").put("value", "Decimal size")
                    putObject("transferSize").apply {
                        put("value", "1.5")
                        putObject("unit").put("key", "GB")
                    }
                }
                addObject().apply {
                    putObject("name").put("value", "Blank size")
                    putObject("transferSize").apply {
                        put("value", " ")
                        putObject("unit").put("key", "MB")
                    }
                }
                addObject().putObject("name").put("value", "Missing size")
            }

            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false))
            val transferOptions = result.get("ingrid").get("digitalTransferOptions")

            transferOptions.get(0).get("transferSize").get("value").asDouble() shouldBe 1.5
            transferOptions.get(0).get("transferSize").get("unit").asString() shouldBe "GB"
            transferOptions.get(1).has("transferSize") shouldBe false
            transferOptions.get(2).has("transferSize") shouldBe false
        }

        should("convert user-defined maintenance frequency to seconds in Lucene export") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/geo-dataset.minimal.sample.json")
            val doc = convertToDocument(input)
            val maintenanceInformation = doc.data.putObject("maintenanceInformation")
            maintenanceInformation.put("description", "Maintained every two hours")
            val userDefinedMaintenanceFrequency = maintenanceInformation.putObject("userDefinedMaintenanceFrequency")
            userDefinedMaintenanceFrequency.put("number", 2)
            userDefinedMaintenanceFrequency.putObject("unit").put("key", "3")

            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false))

            result.get("temporal").get("user_defined_maintenance_frequency_in_sec").asString() shouldBe "7200"
            result.get("temporal").get("maintenance_note").asString() shouldBe "Maintained every two hours"
        }

        should("export time-reference range data in Lucene temporal") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/geo-dataset.minimal.sample.json")
            val doc = convertToDocument(input)
            val temporalData = doc.data.putObject("temporal").putObject("data")
            temporalData.put("type", "range")
            temporalData.put("intervalFrom", "date")
            temporalData.put("intervalTo", "date")
            temporalData.putObject("resourceRange").apply {
                put("start", "2022-01-01T00:00:00Z")
                put("end", "2022-02-01T00:00:00Z")
            }

            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false))

            result.get("temporal").get("data").get("type").asString() shouldBe "range"
            result.get("temporal").get("data").get("interval_from").asString() shouldBe "date"
            result.get("temporal").get("data").get("interval_to").asString() shouldBe "date"
            result.get("temporal").get("data").get("date_range").get("start").asString() shouldBe "2022-01-01T00:00:00Z"
            result.get("temporal").get("data").get("date_range").get("end").asString() shouldBe "2022-02-01T00:00:00Z"
            SchemaUtils.validate(
                result.toString(),
                SchemaUtils.getJsonFileContent("/templates/export/ingrid/schemes/index-ingrid.json"),
            )
        }

        should("export time-reference at date in Lucene temporal") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/geo-dataset.minimal.sample.json")
            val doc = convertToDocument(input)
            val temporalData = doc.data.putObject("temporal").putObject("data")
            temporalData.put("type", "at")
            temporalData.put("resourceDate", "2022-03-04T00:00:00Z")

            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false))

            result.get("temporal").get("data").get("type").asString() shouldBe "at"
            result.get("temporal").get("data").get("date").asString() shouldBe "2022-03-04T00:00:00Z"
            SchemaUtils.validate(
                result.toString(),
                SchemaUtils.getJsonFileContent("/templates/export/ingrid/schemes/index-ingrid.json"),
            )
        }

        should("export folder using Jackson-based IngridLuceneExporter") {
            val doc = convertToDocument(
                """
                {
                    "_uuid": "folder-uuid",
                    "_type": "FOLDER",
                    "_id": 321,
                    "_state": "P",
                    "_created": "2026-03-01T10:20:30.000Z",
                    "_contentModified": "2026-03-02T11:21:31.000Z",
                    "title": "Data folder",
                    "data": { "_parent": "parent-folder-uuid" }
                }
                """.trimIndent(),
            ).apply {
                wrapperId = 321
            }
            every { documentService.docWrapperRepo } returns documentWrapperRepository
            every { documentWrapperRepository.findByParentIdAndPublished(321) } returns listOf(322)
            every { documentService.getWrapperById(321) } returns DocumentWrapper().apply { category = "data" }
            every { documentService.getParentWrapper(321) } returns DocumentWrapper().apply {
                uuid = "parent-folder-uuid"
            }

            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false))

            result.get("id").asString() shouldBe "folder-uuid"
            result.get("ingrid").get("document_type").asString() shouldBe "Folder"
            result.get("ingrid").get("parent_identifier").asString() shouldBe "parent-folder-uuid"
            result.get("metadata").get("data_type").asString() shouldBe "INGRID"
            result.get("metadata").get("created").asString() shouldBe "2026-03-01T10:20:30.000Z"
            result.get("metadata").get("modified").asString() shouldBe "2026-03-02T11:21:31.000Z"
            SchemaUtils.validate(
                result.toString(),
                SchemaUtils.getJsonFileContent("/templates/export/ingrid/schemes/index-ingrid.json"),
            )
        }

        should("export publication using Jackson-based IngridLuceneExporter") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/publication.sample.maximal.json")
            val doc = convertToDocument(input)
            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false)).toString()
                .replace(GENERATED_UUID_REGEX, "ID_00000000-0000-0000-0000-000000000000")

            result shouldNotBe null
            result shouldContain "\"${'$'}schema\":\"https://schema.ingrid-oss.eu/index/draft/index-ingrid.html\""
            result shouldContain """"publication""""
            result shouldContain """"author":"Autor/Verfasser""""
            result shouldContain """"publisher":"Herausgeber""""
            result shouldContain """"published_in":"Erscheinung""""
            result shouldContain """"place_of_publication":"Erscheinungsort""""
            result shouldContain """"volume":"1""""
            result shouldContain """"pages":"1""""
            result shouldContain """"publication_date":"2023""""
            result shouldContain """"location":"Standort""""
            result shouldContain """"isbn":"3-456-7889-X""""
            result shouldContain """"publishing_house":"Verlag""""
            result shouldContain """"document_type_ref_uri":"/codelist/3385/1""""
            result shouldContain """"base_data_text":"Basisdaten""""
            result shouldContain """"bibliographic_data":"Weitere bibliographische Angaben""""
            result shouldContain """"explanation":"Erläuterungen""""
        }

        should("export project using Jackson-based IngridLuceneExporter") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/project.sample.maximal.json")
            val doc = convertToDocument(input)
            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false)).toString()
                .replace(GENERATED_UUID_REGEX, "ID_00000000-0000-0000-0000-000000000000")

            result shouldNotBe null
            result shouldContain "\"${'$'}schema\":\"https://schema.ingrid-oss.eu/index/draft/index-ingrid.html\""
            result shouldContain """"project""""
            result shouldContain """"participants":"BfN, BMU""""
            result shouldContain """"manager":"Dr. Antje Robbe""""
            result shouldContain """"explanation":"Das Objekt, auf das verwiesen wird, enthält weiterführende Literaturhinweise zum aktuellen Objekt.""""
        }

        should("export data-collection using Jackson-based IngridLuceneExporter") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/data-collection.sample.maximal.json")
            val doc = convertToDocument(input)
            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false)).toString()
                .replace(GENERATED_UUID_REGEX, "ID_00000000-0000-0000-0000-000000000000")

            result shouldNotBe null
            result shouldContain "\"${'$'}schema\":\"https://schema.ingrid-oss.eu/index/draft/index-ingrid.html\""
            result shouldContain """"database_collection""""
            result shouldContain """"catalog_categories""""
            result shouldContain """"title":"Biotoptypenschlüssel, Datum 01.01.1998, Version 1.1""""
            result shouldContain """"edition":"1""""
            result shouldContain """"database_content""""
            result shouldContain """"parameter":"10 ppb Cadmium""""
            result shouldContain """"more_info":"Blei / in Trinkwasser, Nachweisgrenze""""
            result shouldContain """"method":"Ionenchromatographie nach DIN 38405-D20 (Sept. 91)""""
            result shouldContain """"explanation":"Das Objekt, auf das verwiesen wird, enthält weiterführende Literaturhinweise zum aktuellen Objekt.""""
        }

        should("export person address using Jackson-based IngridLuceneExporter") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/address.person.sample.json")
            val doc = convertToDocument(input)
            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false)).toString()

            result shouldContain "\"${'$'}schema\":\"https://schema.ingrid-oss.eu/index/draft/schema/index-ingrid-address.json\""
            result shouldContain "\"data_type\":\"ADDRESS\""
            result shouldContain "\"address\":{\"document_type\":\"InGridPersonDoc\""
            result shouldContain "\"document_type\":\"InGridPersonDoc\""
            result shouldContain "\"last_name\":\"Mustermann\""
            result shouldContain "\"role\":\"self\""
            result shouldContain "\"direction\":\"OUT\""
            result shouldContain "\"uuid\":\"25d56d6c-ed8d-4589-8c14-f8cfcb669115\""
            SchemaUtils.validate(result, SchemaUtils.getJsonFileContent("/templates/export/ingrid/schemes/index-ingrid-address.json"))
        }

        should("export organisation address using Jackson-based IngridLuceneExporter") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/address.organisation.sample.json")
            val doc = convertToDocument(input)
            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false)).toString()

            result shouldContain "\"document_type\":\"InGridOrganisationDoc\""
            result shouldContain "\"role\":\"self\""
            result shouldNotContain "\"salutation\""
            result shouldNotContain "\"last_name\""
            SchemaUtils.validate(result, SchemaUtils.getJsonFileContent("/templates/export/ingrid/schemes/index-ingrid-address.json"))
        }

        should("export information-system using Jackson-based IngridLuceneExporter") {
            val input = SchemaUtils.getJsonFileContent("/export/ingrid/information-system.maximal.sample.json")
            val doc = convertToDocument(input)
            val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false)).toString()
                .replace(GENERATED_UUID_REGEX, "ID_00000000-0000-0000-0000-000000000000")

            result shouldNotBe null
            result shouldContain "\"${'$'}schema\":\"https://schema.ingrid-oss.eu/index/draft/index-ingrid.html\""
            result shouldContain """"information_system""""
            result shouldContain """"service_type":"Informationssystem""""
            result shouldContain """"version":["1"]"""
            result shouldContain """"system_environment":"Systemumgebung""""
            result shouldContain """"history":"Historie""""
            result shouldContain """"basis_data":"Basisdaten""""
            result shouldContain """"explanation":"Erläuterungen""""
            result shouldContain """"service_urls""""
            result shouldContain """"name":"Service-URLs""""
            result shouldContain """"url":"https://urls.com""""
        }
    }
}
