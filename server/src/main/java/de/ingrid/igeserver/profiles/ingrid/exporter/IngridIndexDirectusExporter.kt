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
package de.ingrid.igeserver.profiles.ingrid.exporter

import de.ingrid.igeserver.exports.ExportTypeInfo
import de.ingrid.igeserver.services.DocumentCategory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Service

@Service
class IngridIndexDirectusExporter(
    @Qualifier("ingridISOExporter") override val isoExporter: IngridISOExporter,
    @Qualifier("ingridLuceneExporter") override val luceneExporter: IngridLuceneExporter,
) : IngridIndexExporter(isoExporter, luceneExporter) {

    override val typeInfo = ExportTypeInfo(
        DocumentCategory.DATA,
        "indexInGridDirectusBeta",
        "Beta: Export Portal Neues Indexformat für Directus (InGrid)",
        "Export von Ingrid Dokumenten ins InGrid-Index Format für die Anzeige im Portal und der Recherche für Schnittstellen im neuen Indexformat, welches ab Version 9.x.x standardmäßig verwendet werden soll (Einlieferung über die Push-Schnittstelle von Directus).  Liefert Datensätze und Adressen zusammen nach Directus aus.",
        "application/json",
        "json",
        listOf("ingrid"),
        isPublic = true,
        useForPublish = true,
        additionalCategories = listOf(DocumentCategory.ADDRESS),
    )
}
