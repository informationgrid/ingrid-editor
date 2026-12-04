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

/**
 * The remaining size of all sources in bytes, which is shared by the loaders of files and links.
 * Only the content sent to the AI is counted, i.e. the files within archives instead of the archives.
 */
class AiSourceBudget(maxTotalSize: Long) {
    var remaining: Long = maxTotalSize
        private set

    fun consume(size: Long) {
        if (size > remaining) throw AiSourceException.tooLarge()
        remaining -= size
    }
}
