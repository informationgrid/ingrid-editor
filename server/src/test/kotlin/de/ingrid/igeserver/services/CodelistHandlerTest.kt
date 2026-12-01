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
package de.ingrid.igeserver.services

import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Codelist
import de.ingrid.igeserver.repository.CodelistRepository
import io.kotest.core.spec.style.AnnotationSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import tools.jackson.module.kotlin.jacksonObjectMapper

class CodelistHandlerTest : AnnotationSpec() {
    @Test
    fun `catalog lookups load only the requested list`() {
        val repo = mockk<CodelistRepository>()
        val handler = CodelistHandler(repo, mockk(), mockk(relaxed = true))
        val list = Codelist().apply {
            identifier = "list"
            defaultEntry = "1"
            data =
                jacksonObjectMapper().readTree("""[{"id":"1","localisations":{"de":"Deutsch","en":"English"},"data":"extra","description":"description"}]""")
        }
        every { repo.findAllByCatalog_IdentifierAndIdentifier("catalog", "list") } returns listOf(list)
        every { repo.findAllByCatalog_IdentifierAndIdentifier("catalog", "missing") } returns emptyList()

        handler.getCatalogCodelistValue("catalog", "list", "1", "en") shouldBe "English"
        handler.getCatalogCodelistKey("catalog", "list", "Deutsch") shouldBe "1"
        handler.getDefaultCatalogCodelistEntry("catalog", "list")?.data shouldBe "extra"
        handler.getCatalogCodelistValue("catalog", "missing", "1") shouldBe null
        handler.getCatalogCodelistValue("catalog", "list", "missing") shouldBe null
        verify(exactly = 0) { repo.findAllByCatalog_Identifier(any()) }
    }
}
