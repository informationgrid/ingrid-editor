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

import de.ingrid.igeserver.model.KeyValue
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Codelist
import de.ingrid.igeserver.repository.CodelistRepository
import de.ingrid.igeserver.services.CodelistHandler
import io.kotest.core.spec.style.AnnotationSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import tools.jackson.module.kotlin.jacksonObjectMapper

class CodelistTransformerTest : AnnotationSpec() {
    @Test
    fun `catalog lists are loaded once per transformer including missing lists`() {
        val repo = mockk<CodelistRepository>()
        val handler = CodelistHandler(repo, mockk(), mockk(relaxed = true))
        val list = Codelist().apply {
            identifier = "list"
            data =
                jacksonObjectMapper().readTree("""[{"id":"1","localisations":{"de":"Deutsch","en":"English"}},{"id":"2","localisations":{"de":"Zwei"}}]""")
        }
        every { repo.findAllByCatalog_IdentifierAndIdentifier("catalog", "list") } returns listOf(list)
        every { repo.findAllByCatalog_IdentifierAndIdentifier("catalog", "missing") } returns emptyList()
        val transformer = CodelistTransformer(handler, "catalog", "en")
        val first = mockk<KeyValue> { every { key } returns "1" }
        val second = mockk<KeyValue> { every { key } returns "2" }

        transformer.getCatalogCodelistValue("list", first) shouldBe "English"
        transformer.getCatalogCodelistValue("list", second) shouldBe "Zwei"
        transformer.getCatalogCodelistValue("missing", first) shouldBe null
        transformer.getCatalogCodelistValue("missing", first) shouldBe null
        verify(exactly = 1) { repo.findAllByCatalog_IdentifierAndIdentifier("catalog", "list") }
        verify(exactly = 1) { repo.findAllByCatalog_IdentifierAndIdentifier("catalog", "missing") }

        CodelistTransformer(handler, "catalog", "en").getCatalogCodelistValue("list", first) shouldBe "English"
        verify(exactly = 2) { repo.findAllByCatalog_IdentifierAndIdentifier("catalog", "list") }
    }
}
