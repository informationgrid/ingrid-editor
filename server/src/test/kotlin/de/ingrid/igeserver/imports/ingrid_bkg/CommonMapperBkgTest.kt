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
package de.ingrid.igeserver.imports.ingrid_bkg

import de.ingrid.codelists.model.CodeList
import de.ingrid.codelists.model.CodeListEntry
import de.ingrid.igeserver.model.KeyValue
import de.ingrid.igeserver.profiles.ingrid.importer.iso19139.IsoImportData
import de.ingrid.igeserver.profiles.ingrid.importer.iso19139.UseConstraint
import de.ingrid.igeserver.profiles.ingrid_bkg.importer.CommonMapperBkg
import de.ingrid.igeserver.services.CodelistHandler
import io.kotest.core.spec.style.AnnotationSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class CommonMapperBkgTest : AnnotationSpec() {

    private val codelistHandler = mockk<CodelistHandler>()

    private fun mapper(catalogLanguage: String): CommonMapperBkg {
        val codelist = CodeList().apply {
            id = "10003"
            entries = listOf(
                CodeListEntry().apply {
                    id = "3"
                    setField("de", "(03) Datenlizenz Deutschland Namensnennung 2.0")
                    setField("en", "(03) Data licence Germany attribution 2.0")
                    data = """{"name": "Datenlizenz Deutschland Namensnennung 2.0"}"""
                },
            )
        }
        every { codelistHandler.getCodelists(listOf("10003")) } returns listOf(codelist)

        val isoData = mockk<IsoImportData>()
        every { isoData.codelistService } returns codelistHandler
        every { isoData.catalogLanguage } returns catalogLanguage
        return CommonMapperBkg(isoData)
    }

    @Test
    fun `matched use constraint gets label and codelist id`() {
        val result = mapper("de").useConstraintBkg(
            listOf(UseConstraint(KeyValue(null, "Datenlizenz Deutschland Namensnennung 2.0"), "Quelle")),
        )

        result!!.title shouldBe KeyValue("3", "(03) Datenlizenz Deutschland Namensnennung 2.0", "10003")
    }

    @Test
    fun `label follows catalog language`() {
        val result = mapper("en").useConstraintBkg(
            listOf(UseConstraint(KeyValue(null, "Datenlizenz Deutschland Namensnennung 2.0"), null)),
        )

        result!!.title shouldBe KeyValue("3", "(03) Data licence Germany attribution 2.0", "10003")
    }

    @Test
    fun `unmatched use constraint becomes free entry with codelist id`() {
        val result = mapper("de").useConstraintBkg(
            listOf(UseConstraint(KeyValue(null, "Eigene Lizenz"), null)),
        )

        result!!.title shouldBe KeyValue(null, "Eigene Lizenz", "10003")
    }
}
