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

/**
 * An invalid source for creating a dataset. The error code allows clients to show a suitable message.
 *
 * The affected files or links are only passed in the data, since variables in the error text would be replaced.
 */
class AiSourceException private constructor(
    errorCode: String,
    errorText: String,
    data: Map<String, Any?>? = null,
) : ClientException(STATUS_CODE, errorCode, errorText, data) {

    companion object {
        fun missing() = AiSourceException("AI_SOURCES_MISSING", "At least one file or link is required.")

        fun emptyFiles() = AiSourceException("AI_FILES_EMPTY", "Files must not be empty.")

        fun tooLarge() = AiSourceException("AI_SOURCES_TOO_LARGE", "The total size of the files and links must not exceed 10 MB.")

        fun unsupported(sources: List<String>) = AiSourceException(
            "AI_SOURCES_UNSUPPORTED",
            "Some files or links are not supported or contain no text.",
            mapOf("sources" to sources),
        )

        fun invalidLinks(notLoaded: List<String>, websites: List<String>) = AiSourceException(
            "AI_LINKS_INVALID",
            "Some links could not be loaded or point to websites.",
            mapOf("notLoaded" to notLoaded, "websites" to websites),
        )
    }
}
