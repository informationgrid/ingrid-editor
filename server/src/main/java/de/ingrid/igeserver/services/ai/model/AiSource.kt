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
package de.ingrid.igeserver.services.ai.model

import org.springframework.web.multipart.MultipartFile

/**
 * A file or the content of a link, which is used by the AI as a source.
 */
class AiSource(
    // Used by the AI to specify the source.
    val label: String,
    // The file name or link.
    val name: String,
    val content: ByteArray,
    // Helps to detect the type. This is not given for links, since their path says nothing about the type.
    val fileName: String? = null,
    // The type specified by the server of a link, which is only used for websites, see AiSourceTypes.isHtml().
    val declaredType: String? = null,
) {
    companion object {
        private val controlCharacters = Regex("\\p{Cntrl}")

        fun fromFile(file: MultipartFile): AiSource {
            val name = sanitize(file.originalFilename) ?: "unbenannt"
            return AiSource(label = "Datei", name = name, content = file.bytes, fileName = name)
        }

        fun fromLink(link: String, content: ByteArray, declaredType: String? = null) = AiSource(label = "Link", name = link, content = content, declaredType = declaredType)

        /**
         * A file within an archive, which is named by the archive and its path within it, e.g. "data.zip > dir/file.csv".
         * The archive could be a file or link.
         */
        fun fromArchiveEntry(archive: AiSource, path: String, content: ByteArray): AiSource {
            val entryPath = sanitize(path) ?: "unbenannt"
            return AiSource(
                label = archive.label,
                name = "${archive.name} > $entryPath",
                content = content,
                fileName = entryPath.substringAfterLast('/'),
            )
        }

        private fun sanitize(name: String?): String? = name?.replace(controlCharacters, " ")?.takeIf { it.isNotBlank() }
    }
}
