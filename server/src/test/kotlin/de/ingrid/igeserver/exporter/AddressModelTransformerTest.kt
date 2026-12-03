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
package de.ingrid.igeserver.exporter

import de.ingrid.igeserver.persistence.model.document.DocStateFilter
import de.ingrid.igeserver.persistence.model.document.SimpleIncomingReferenceOptions
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Document
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.DocumentWrapper
import de.ingrid.igeserver.services.DocumentService
import io.kotest.core.spec.style.AnnotationSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import tools.jackson.module.kotlin.jacksonObjectMapper
import java.time.OffsetDateTime

class AddressModelTransformerTest : AnnotationSpec() {
    private val catalog = "catalog"
    private val mapper = jacksonObjectMapper()

    private fun document(uuid: String, wrapperId: Int?, json: String = "{}"): Document = Document().apply {
        this.uuid = uuid
        this.wrapperId = wrapperId
        type = "InGridGeoDataset"
        modified = OffsetDateTime.parse("2026-01-01T00:00:00Z")
        data = mapper.readTree(json) as tools.jackson.databind.node.ObjectNode
    }

    private fun transformer(service: DocumentService, address: Document, tags: List<String> = emptyList()) = AddressModelTransformer(
        AddressTransformerConfig(catalog, mockk(relaxed = true), null, address, service, null, tags),
    )

    @Test
    fun `ancestor documents are batched and hierarchy reuses filtered prefixes`() {
        val service = mockk<DocumentService>()
        val folder = DocumentWrapper().apply {
            id = 1
            type = "FOLDER"
        }
        val root = DocumentWrapper().apply {
            id = 2
            uuid = "root"
            type = "ADDRESS"
            parent = folder
        }
        val missing = DocumentWrapper().apply {
            id = 3
            uuid = "missing"
            type = "ADDRESS"
            parent = root
        }
        val hidden = DocumentWrapper().apply {
            id = 4
            uuid = "hidden"
            type = "ADDRESS"
            parent = missing
        }
        val leaf = DocumentWrapper().apply {
            id = 5
            uuid = "leaf"
            type = "ADDRESS"
            parent = hidden
        }
        val rootDoc = document("root", 2, """{"hideAddress":true,"organization":"Root"}""")
        val hiddenDoc = document("hidden", 4, """{"hideAddress":true}""")
        val leafDoc = document("leaf", 5, """{"organization":"Leaf"}""")
        listOf(folder, root, missing, hidden, leaf).forEach { wrapper ->
            every { service.getWrapperById(wrapper.id!!) } returns wrapper
        }
        every { service.getLastPublishedDocuments(catalog, listOf("leaf", "hidden", "missing", "root")) } returns
            mapOf("root" to rootDoc, "hidden" to hiddenDoc, "leaf" to leafDoc)

        val model = transformer(service, leafDoc)
        model.ancestorAddressesIncludingSelf.map { it.document.uuid } shouldBe listOf("root", "leaf")
        val hierarchy = model.getHierarchy()
        hierarchy.map { it.uuid } shouldBe listOf("root", "leaf")
        hierarchy.map { it.ancestorAddressesIncludingSelf.map { data -> data.document.uuid } } shouldBe
            listOf(listOf("root"), listOf("root", "leaf"))
        verify(exactly = 1) { service.getLastPublishedDocuments(catalog, any()) }
        listOf(1, 2, 3, 4, 5).forEach { id -> verify(exactly = 1) { service.getWrapperById(id) } }
    }

    @Test
    fun `batch lookup preserves reference order and filters missing and restricted documents`() {
        val service = mockk<DocumentService>()
        val address = document("address", -1)
        val publishedAddress = document("address", 100)
        val first = document(
            "first",
            1,
            """{"description":"Details","graphicOverviews":[{"fileName":{"asLink":true,"uri":"https://example.org/image.png"}}]}""",
        ).apply { title = "First" }
        val second = document("second", 2)
        val restricted = document("restricted", 3)
        val noWrapper = document("no-wrapper", null)
        val uuids = linkedSetOf("first", "missing", "restricted", "no-wrapper", "second")
        every { service.getLastPublishedDocument(catalog, "address", true) } returns publishedAddress
        every {
            service.getIncomingReferenceUUIDs(
                publishedAddress,
                catalog,
                SimpleIncomingReferenceOptions(docStateFilter = DocStateFilter.ONLY_PUBLISHED),
            )
        } returns uuids
        every { service.getLastPublishedDocuments(catalog, uuids) } returns mapOf(
            "second" to second,
            "restricted" to restricted,
            "no-wrapper" to noWrapper,
            "first" to first,
        )
        every { service.getWrapperById(1) } returns DocumentWrapper()
        every { service.getWrapperById(2) } returns DocumentWrapper()
        every { service.getWrapperById(3) } returns DocumentWrapper().apply { tags = listOf("intranet") }

        transformer(service, address).getObjectReferences() shouldBe listOf(
            ObjectReference("first", "First", "InGridGeoDataset", "Details", "https://example.org/image.png"),
            ObjectReference("second", "", "InGridGeoDataset", null, null),
        )

        verify(exactly = 1) { service.getLastPublishedDocument(catalog, any<String>(), true) }
        verify(exactly = 1) { service.getLastPublishedDocuments(catalog, uuids) }
        verify(exactly = 1) { service.getWrapperById(1) }
        verify(exactly = 1) { service.getWrapperById(2) }
        verify(exactly = 1) { service.getWrapperById(3) }
    }

    @Test
    fun `empty incoming references produce an empty result`() {
        val service = mockk<DocumentService>()
        val address = document("address", -1)
        every { service.getLastPublishedDocument(catalog, "address", true) } returns address
        every {
            service.getIncomingReferenceUUIDs(
                address,
                catalog,
                SimpleIncomingReferenceOptions(docStateFilter = DocStateFilter.ONLY_PUBLISHED),
            )
        } returns emptySet()
        every { service.getLastPublishedDocuments(catalog, emptySet()) } returns emptyMap()

        transformer(service, address).getObjectReferences() shouldBe emptyList()

        verify(exactly = 1) { service.getLastPublishedDocument(catalog, any<String>(), true) }
        verify(exactly = 0) { service.getWrapperById(any()) }
    }
}
