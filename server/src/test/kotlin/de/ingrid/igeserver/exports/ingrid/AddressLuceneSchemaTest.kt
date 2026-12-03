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
package de.ingrid.igeserver.exports.ingrid

import de.ingrid.igeserver.api.ValidationException
import de.ingrid.igeserver.exports.ExportOptions
import de.ingrid.igeserver.exports.convertToDocument
import de.ingrid.igeserver.profiles.ingrid.exporter.IngridLuceneExporter
import de.ingrid.igeserver.schema.SchemaUtils
import io.mockk.every

/**
 * Validates exported addresses of the [IngridLuceneExporter] with the same validator
 * that is used during the export ([de.ingrid.igeserver.exports.IgeExporter.validateSchema]).
 */
class AddressLuceneSchemaTest : GeodatasetBase() {

    private lateinit var luceneExporter: IngridLuceneExporter
    private val addressSchema = "/templates/export/ingrid/schemes/index-ingrid-address.json"

    override suspend fun beforeSpec(spec: io.kotest.core.spec.Spec) {
        super.beforeSpec(spec)
        this.luceneExporter = IngridLuceneExporter(
            this.codelistHandler,
            this.uploadConfig,
            this.catalogService,
            this.documentService,
        )
    }

    private fun exportAndValidate(file: String): String {
        val doc = convertToDocument(SchemaUtils.getJsonFileContent(file))
        val result = luceneExporter.run(doc, "test-catalog", ExportOptions(includeDraft = false)).toPrettyString()
        try {
            indexExporter.validateSchema(result, addressSchema)
        } catch (e: ValidationException) {
            throw AssertionError("Schema validation failed: ${e.data?.get("error")}\n$result", e)
        }
        return result
    }

    init {
        listOf(
            "/export/ingrid/address.person.sample.json",
            "/export/ingrid/address.person2.sample.json",
            "/export/ingrid/address.organisation.sample.json",
        ).forEach { file ->
            should("validate exported address $file") {
                every { documentService.getIncomingReferenceUUIDs(any(), any(), any()) } answers { emptySet() }
                exportAndValidate(file)
            }

            should("validate exported address $file with incoming references") {
                every { documentService.getIncomingReferenceUUIDs(any(), any(), any()) } answers {
                    setOf("a910fde0-3910-413e-9c14-4fa86f3d12c2")
                }
                exportAndValidate(file)
            }
        }
    }
}
