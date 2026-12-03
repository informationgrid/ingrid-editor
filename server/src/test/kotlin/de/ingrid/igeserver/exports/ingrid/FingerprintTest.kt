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

import de.ingrid.igeserver.profiles.ingrid.exporter.IngridIDFExporter
import io.kotest.core.spec.style.AnnotationSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.mockk
import java.time.OffsetDateTime

class FingerprintTest : AnnotationSpec() {
    @Test
    fun `fingerprint is unchanged by date stamp updates but detects content changes`() {
        val exporter = IngridIDFExporter(mockk(), mockk(), mockk(), mockk(), mockk())
        for (dateElement in listOf("Date", "DateTime")) {
            val idf = """
                <idf:html xmlns:idf="http://www.portalu.de/IDF/1.0" xmlns:gmd="http://www.isotc211.org/2005/gmd" xmlns:gco="http://www.isotc211.org/2005/gco">
                  <idf:body><idf:idfMdMetadata>
                    <gmd:dateStamp><gco:$dateElement>2020-01-01</gco:$dateElement></gmd:dateStamp>
                    <gmd:fileIdentifier><gco:CharacterString>original</gco:CharacterString></gmd:fileIdentifier>
                  </idf:idfMdMetadata></idf:body>
                </idf:html>
            """.trimIndent()
            val fingerprint = exporter.calculateFingerprint(idf)
            val updated = exporter.updateDateStamp(idf, OffsetDateTime.parse("2025-03-04T12:00:00Z"))
            exporter.calculateFingerprint(updated) shouldBe fingerprint
            exporter.calculateFingerprint(idf.replace("original", "changed")) shouldNotBe fingerprint
        }
    }
}
