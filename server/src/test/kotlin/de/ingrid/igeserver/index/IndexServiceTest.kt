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
package de.ingrid.igeserver.index

import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Document
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.DocumentWrapper
import de.ingrid.igeserver.services.DocumentService
import de.ingrid.igeserver.services.FIELD_PARENT
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.AnnotationSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.springframework.dao.EmptyResultDataAccessException
import tools.jackson.module.kotlin.jacksonObjectMapper

class IndexServiceTest : AnnotationSpec() {
    @Test
    fun `page hydration batches published documents and retains folder and parent metadata`() {
        val documents = mockk<DocumentService>()
        val service = IndexService(mockk(), mockk(), documents, mockk(), mockk(), mockk(), mockk())
        val mapper = jacksonObjectMapper()
        val first = Document().apply { data = mapper.createObjectNode() }
        val second = Document().apply { data = mapper.createObjectNode() }
        val folder = Document().apply { data = mapper.createObjectNode() }
        val rows = listOf(
            IndexDocumentResult("one", 1, "DATA", 4, arrayOf("intranet")),
            IndexDocumentResult("folder", 2, "FOLDER", null, emptyArray()),
            IndexDocumentResult("two", 3, "DATA", null, emptyArray()),
        )
        every { documents.getLastPublishedDocuments("catalog", listOf("one", "two")) } returns mapOf(
            "two" to second,
            "one" to first,
        )
        every { documents.getDocumentByWrapperId("catalog", 2) } returns folder
        every { documents.getWrapperById(4) } returns DocumentWrapper().apply { uuid = "parent" }

        val result = service.hydrateIndexDocuments("catalog", rows)
        result.map { it.document } shouldBe listOf(first, folder, second)
        result.map { it.document.wrapperId } shouldBe listOf(1, 2, 3)
        result[0].tags shouldBe listOf("intranet")
        first.data.get(FIELD_PARENT).asString() shouldBe "parent"
        verify(exactly = 1) { documents.getLastPublishedDocuments("catalog", listOf("one", "two")) }
        verify(exactly = 0) { documents.getLastPublishedDocument(any<String>(), any<String>(), any()) }
    }

    @Test
    fun `missing published document still fails`() {
        val documents = mockk<DocumentService>()
        val service = IndexService(mockk(), mockk(), documents, mockk(), mockk(), mockk(), mockk())
        every { documents.getLastPublishedDocuments("catalog", listOf("missing")) } returns emptyMap()
        shouldThrow<EmptyResultDataAccessException> {
            service.hydrateIndexDocuments(
                "catalog",
                listOf(IndexDocumentResult("missing", 1, "DATA", null, emptyArray())),
            )
        }
    }
}
