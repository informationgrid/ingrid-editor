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

import de.ingrid.igeserver.ClientException
import de.ingrid.igeserver.services.ai.model.AiSource
import dev.langchain4j.data.message.Content
import dev.langchain4j.data.message.PdfFileContent
import dev.langchain4j.data.message.TextContent
import org.apache.tika.Tika
import org.apache.tika.mime.MediaType
import org.apache.tika.mime.MediaTypeRegistry
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.util.Base64

/**
 * Converts files and the content of links to contents for the AI. The sources are not stored.
 */
object AiSourceConverter {
    private const val PDF_TYPE = "application/pdf"

    private val tika = Tika()
    private val typeRegistry = MediaTypeRegistry.getDefaultRegistry()
    private val websiteTypes = setOf(MediaType.text("html"), MediaType.application("xhtml+xml"))

    fun convert(sources: List<AiSource>): List<Content> {
        val converted = sources.map { source -> source to convert(source) }

        val unsupported = converted.filter { (_, content) -> content == null }.map { (source, _) -> source.name }
        if (unsupported.isNotEmpty()) {
            throw ClientException.withReason("The following files or links are not supported or contain no text: ${unsupported.joinToString()}")
        }

        // The name is sent separately, because the AI needs it to specify the sources.
        return converted.flatMap { (source, content) ->
            listOf(TextContent.from("${source.label}: ${source.name}"), content!!)
        }
    }

    // Return null if the type is not supported or a text is blank.
    private fun convert(source: AiSource): Content? {
        val bytes = source.content
        // Detect the type by the content and file name, since the type sent by the client or server is not reliable.
        val type = source.fileName?.let { tika.detect(bytes, it) } ?: tika.detect(bytes)

        return when {
            type == PDF_TYPE -> PdfFileContent.from(encode(bytes), type)
            isText(type) -> decode(bytes).takeIf { it.isNotBlank() }?.let { TextContent.from(it) }
            else -> null
        }
    }

    /**
     * Websites are detected by the type specified by the server or by the content, since the server
     * could specify a wrong type or none at all.
     */
    fun isWebsite(content: ByteArray, declaredType: String?): Boolean {
        if (declaredType != null && isWebsiteType(declaredType)) return true

        // Only check markup, since HTML is also detected within other formats, e.g. in a string of JSON.
        return startsWithTag(content) && isWebsiteType(tika.detect(content))
    }

    private fun startsWithTag(content: ByteArray): Boolean {
        val start = String(content, 0, minOf(content.size, 1024), Charsets.ISO_8859_1)
        // Ignore the byte order mark of UTF-8.
        return start.removePrefix("\u00EF\u00BB\u00BF").trimStart().startsWith("<")
    }

    fun isWebsiteType(type: String): Boolean {
        val mediaType = MediaType.parse(type)?.baseType ?: return false
        return mediaType in websiteTypes || websiteTypes.any { typeRegistry.isSpecializationOf(mediaType, it) }
    }

    private fun isText(type: String): Boolean {
        val mediaType = MediaType.parse(type) ?: return false
        return mediaType == MediaType.TEXT_PLAIN || typeRegistry.isSpecializationOf(mediaType, MediaType.TEXT_PLAIN)
    }

    // Files which are not encoded in Unicode are usually exported by Windows applications, e.g. as CSV.
    private fun decode(bytes: ByteArray): String {
        val isUtf16 = bytes.size >= 2 &&
            ((bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) || (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()))
        if (isUtf16) return bytes.toString(Charsets.UTF_16)

        return try {
            // Unlike String(), the decoder fails for invalid characters instead of replacing them.
            Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString().removePrefix("\uFEFF")
        } catch (_: CharacterCodingException) {
            bytes.toString(Charset.forName("windows-1252"))
        }
    }

    private fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)
}
