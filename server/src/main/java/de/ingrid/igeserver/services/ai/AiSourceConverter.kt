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
import dev.langchain4j.data.message.Content
import dev.langchain4j.data.message.PdfFileContent
import dev.langchain4j.data.message.TextContent
import org.springframework.web.multipart.MultipartFile
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.util.Base64

/**
 * Converts files and the content of links to contents for the AI. The sources are not stored.
 *
 * The sources are loaded by [AiFileLoader] and [AiLinkLoader], which also extract zip archives.
 * Only the main content of websites is sent, see [AiHtmlExtractor]. Images are converted by [AiImageConverter].
 */
object AiSourceConverter {

    /**
     * @param links must be normalized, see [AiLinkLoader.load]
     * @param maxTotalSize the maximum size of the uncompressed content of all sources in bytes
     */
    fun convert(files: List<MultipartFile>, links: List<String>, maxTotalSize: Long): List<Content> {
        if (files.isEmpty() && links.isEmpty()) {
            throw AiSourceException.missing()
        }

        // Files are loaded first, since they are already available.
        val budget = AiSourceBudget(maxTotalSize)
        val sources = AiFileLoader.load(files, budget) + AiLinkLoader.load(links.distinct(), budget)

        return convert(sources)
    }

    private fun convert(sources: List<AiSource>): List<Content> {
        val converted = sources.map { source -> source to convert(source) }

        // All unsupported sources are reported together, so that users can fix them in one go.
        val unsupported = converted.filter { (_, content) -> content == null }.map { (source, _) -> source.name }
        if (unsupported.isNotEmpty()) {
            throw AiSourceException.unsupported(unsupported)
        }

        // The name is sent separately, because the AI needs it to specify the sources.
        return converted.flatMap { (source, content) ->
            listOf(TextContent.from("${source.label}: ${source.name}"), content!!)
        }
    }

    // Return null if the type is not supported, the content is empty or a blank text, a website without main content,
    // or an image which cannot be read.
    private fun convert(source: AiSource): Content? {
        val bytes = source.content
        if (bytes.isEmpty()) return null

        val type = AiSourceTypes.detect(source)
        return when {
            type == AiSourceTypes.PDF_TYPE -> PdfFileContent.from(encode(bytes), type)

            AiImageConverter.isImage(type) -> AiImageConverter.convert(bytes, type)

            // Must be checked before other texts, since HTML is a text as well.
            AiSourceTypes.isHtml(source, type) -> AiHtmlExtractor.extract(bytes, source.declaredType, baseUri(source))?.let { TextContent.from(it) }

            AiSourceTypes.isText(type) -> decode(bytes).takeIf { it.isNotBlank() }?.let { TextContent.from(it) }

            else -> null
        }
    }

    // Files which are not encoded in Unicode are usually exported by Windows applications, e.g. as CSV.
    private fun decode(bytes: ByteArray): String {
        val isUtf16 = bytes.size >= 2 &&
            ((bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) || (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()))
        if (isUtf16) return bytes.toString(Charsets.UTF_16)

        return try {
            // Unlike String(), the decoder fails for invalid characters instead of replacing them.
            Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString().removePrefix("")
        } catch (_: CharacterCodingException) {
            bytes.toString(Charset.forName("windows-1252"))
        }
    }

    // Relative links of websites are resolved by their address, which is only known for links, i.e. sources without a file name.
    private fun baseUri(source: AiSource): String = if (source.fileName == null) source.name else ""

    private fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)
}
