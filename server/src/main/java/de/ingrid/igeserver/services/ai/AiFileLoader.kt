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
import org.springframework.web.multipart.MultipartFile

/**
 * Loads the files uploaded by users. The files of zip archives are extracted, see [AiArchiveExtractor].
 */
object AiFileLoader {
    fun load(files: List<MultipartFile>, budget: AiSourceBudget): List<AiSource> {
        // Content of files must not be empty, such as empty PDF.
        if (files.any { it.isEmpty }) {
            throw AiSourceException.emptyFiles()
        }

        // Check the uploaded size first, so that no archive is extracted needlessly.
        if (files.sumOf { it.size } > budget.remaining) {
            throw AiSourceException.tooLarge()
        }

        return files.flatMap { AiArchiveExtractor.expand(AiSource.fromFile(it), budget) }
    }
}
