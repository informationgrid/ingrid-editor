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
package de.ingrid.igeserver.exporter

import de.ingrid.igeserver.exporter.model.FolderModel
import de.ingrid.igeserver.model.KeyValue
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Catalog
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Document
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDatasource
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDocumentInGrid
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneIngrid
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneMetadata
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneTemporal
import de.ingrid.igeserver.services.DocumentService
import de.ingrid.igeserver.utils.SpringContext
import org.apache.commons.codec.digest.DigestUtils
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

class FolderModelTransformer(
    val model: FolderModel,
    val catalogIdentifier: String,
    val codelist: CodelistTransformer,
    val type: KeyValue? = null,
) {
    private val formatterISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSXXX")

    companion object {
        val documentService: DocumentService? by lazy { SpringContext.getBean(DocumentService::class.java) }
    }

    val id = model.id
    val uuid = model.uuid
    val hierarchyParent = model.data._parent

    val category = documentService?.getWrapperById(model.id)?.category

    val nextParent = documentService!!.getParentWrapper(model.id)?.uuid

    fun getSortHash(): String = DigestUtils.sha1Hex(model.title)

    fun toLuceneDocument(
        catalog: Catalog,
        partner: String,
        provider: String,
        doc: Document,
    ): LuceneDocumentInGrid = LuceneDocumentInGrid(
        id = uuid,
        metadata = LuceneMetadata(
            dataType = if (category == "data") "INGRID" else "ADDRESS",
            created = formatDate(doc.created),
            modified = formatDate(doc.modified ?: doc.contentmodified),
            partner = partner,
            provider = provider,
            language = null,
            datasource = LuceneDatasource(
                id = catalog.identifier,
                name = catalog.name,
            ),
        ),
        title = model.title,
        description = null,
        temporal = LuceneTemporal(),
        ingrid = LuceneIngrid(
            documentType = "Folder",
            parentIdentifier = nextParent,
        ),
    )

    private fun formatDate(date: OffsetDateTime?): String? = date?.format(formatterISO)
}
