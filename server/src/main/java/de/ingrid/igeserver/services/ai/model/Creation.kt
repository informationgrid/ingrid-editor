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

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import dev.langchain4j.model.output.structured.Description

@JsonIgnoreProperties(ignoreUnknown = true)
data class MissingAttribute(
    @Description("Der exakte Feldname aus den Definitionen")
    val key: String = "",

    @Description("Die Begründung, warum das Feld nicht ausgefüllt werden kann")
    val reason: String = "",
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class CreationResult(
    @Description("JSON-Objekt mit den exakten Feldnamen als Schlüssel und den Werten gemäß `option_format`")
    val attributes: Map<String, Any?> = emptyMap(),

    @Description("JSON-Objekt mit denselben Schlüsseln wie `attributes` und jeweils einem Array von Quellen als Strings")
    val sources: Map<String, List<String>> = emptyMap(),

    @Description("Alle Felder, die nicht ausgefüllt werden können")
    val missing: List<MissingAttribute> = emptyList(),
)
