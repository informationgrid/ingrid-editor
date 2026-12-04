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
package de.ingrid.igeserver.services.ai

import de.ingrid.igeserver.services.ai.model.AiSource
import org.apache.tika.Tika
import org.apache.tika.mime.MediaType
import org.apache.tika.mime.MediaTypeRegistry

/**
 * Detects the types of sources. The types are detected by the content and file name, since the type
 * sent by the client or server is not reliable.
 */
object AiSourceTypes {
    const val PDF_TYPE = "application/pdf"

    private val tika = Tika()
    private val typeRegistry = MediaTypeRegistry.getDefaultRegistry()
    private val htmlTypes = setOf(MediaType.text("html"), MediaType.application("xhtml+xml"))

    fun detect(source: AiSource): String = source.fileName?.let { tika.detect(source.content, it) } ?: tika.detect(source.content)

    fun isText(type: String): Boolean {
        val mediaType = MediaType.parse(type) ?: return false
        return mediaType == MediaType.TEXT_PLAIN || typeRegistry.isSpecializationOf(mediaType, MediaType.TEXT_PLAIN)
    }

    /**
     * Office documents, e.g. DOCX or ODT, are zip files as well. Without a file name, they are detected
     * as zip files, so that their entries must be checked, see [AiArchiveExtractor].
     */
    fun isZip(type: String): Boolean = MediaType.parse(type)?.baseType == MediaType.APPLICATION_ZIP

    /**
     * Websites are detected by the type specified by the server or by the content, since the server
     * could specify a wrong type or none at all. Uploaded HTML files are websites as well.
     */
    fun isHtml(source: AiSource, detectedType: String): Boolean {
        if (source.declaredType != null && isHtmlType(source.declaredType)) return true

        // Only check markup, since HTML is also detected within other formats, e.g. in a string of JSON.
        return startsWithTag(source.content) && isHtmlType(detectedType)
    }

    private fun isHtmlType(type: String): Boolean {
        val mediaType = MediaType.parse(type)?.baseType ?: return false
        return mediaType in htmlTypes || htmlTypes.any { typeRegistry.isSpecializationOf(mediaType, it) }
    }

    private fun startsWithTag(content: ByteArray): Boolean {
        val start = String(content, 0, minOf(content.size, 1024), Charsets.ISO_8859_1)
        // Ignore the byte order mark of UTF-8.
        return start.removePrefix("ï»¿").trimStart().startsWith("<")
    }
}
