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
package de.ingrid.igeserver.services

import de.ingrid.igeserver.services.thesaurus.Keyword
import de.ingrid.igeserver.services.thesaurus.SNSGemetThesaurus
import de.ingrid.igeserver.services.thesaurus.ThesaurusSearchOptions
import de.ingrid.igeserver.services.thesaurus.ThesaurusSearchType
import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.collections.shouldHaveAtLeastSize
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.spyk

class GemetThesaurusTest :
    ShouldSpec({
        val searchOptions = ThesaurusSearchOptions(ThesaurusSearchType.CONTAINS)
        val searchOptionsExact = ThesaurusSearchOptions(ThesaurusSearchType.EXACT)
        val thesaurus = spyk(SNSGemetThesaurus())

        every {
            thesaurus.sendRequest(any(), any())
        } answers {
            throw IllegalStateException("Unexpected GEMET request: ${secondArg<String>()}")
        }

        every {
            thesaurus.sendRequest(any(), match { it.contains("search_mode=0") })
        } returns """[{"uri":"http://www.eionet.europa.eu/gemet/concept/9349","preferredLabel":{"string":"Wald"}}]"""

        every {
            thesaurus.sendRequest(any(), match { it.contains("search_mode=3") })
        } returns """[
            {"uri":"http://www.eionet.europa.eu/gemet/concept/9349","preferredLabel":{"string":"Wald"}},
            {"uri":"http://www.eionet.europa.eu/gemet/concept/9350","preferredLabel":{"string":"Waldgebiet"}},
            {"uri":"http://www.eionet.europa.eu/gemet/concept/9351","preferredLabel":{"string":"Waldfläche"}},
            {"uri":"http://www.eionet.europa.eu/gemet/concept/9352","preferredLabel":{"string":"Waldökosystem"}},
            {"uri":"http://www.eionet.europa.eu/gemet/concept/9353","preferredLabel":{"string":"Waldschutz"}},
            {"uri":"http://www.eionet.europa.eu/gemet/concept/9354","preferredLabel":{"string":"Waldbrand"}},
            {"uri":"http://www.eionet.europa.eu/gemet/concept/9355","preferredLabel":{"string":"Waldweg"}},
            {"uri":"http://www.eionet.europa.eu/gemet/concept/9356","preferredLabel":{"string":"Waldtier"}},
            {"uri":"http://www.eionet.europa.eu/gemet/concept/9357","preferredLabel":{"string":"Waldpflanze"}},
            {"uri":"http://www.eionet.europa.eu/gemet/concept/9358","preferredLabel":{"string":"Waldwirtschaft"}}
        ]"""

        val englishLabels = mapOf(
            "http://www.eionet.europa.eu/gemet/concept/9349" to "wood",
            "http://www.eionet.europa.eu/gemet/concept/9350" to "forest area",
            "http://www.eionet.europa.eu/gemet/concept/9351" to "forest surface",
            "http://www.eionet.europa.eu/gemet/concept/9352" to "forest ecosystem",
            "http://www.eionet.europa.eu/gemet/concept/9353" to "forest protection",
            "http://www.eionet.europa.eu/gemet/concept/9354" to "forest fire",
            "http://www.eionet.europa.eu/gemet/concept/9355" to "forest path",
            "http://www.eionet.europa.eu/gemet/concept/9356" to "forest animal",
            "http://www.eionet.europa.eu/gemet/concept/9357" to "forest plant",
            "http://www.eionet.europa.eu/gemet/concept/9358" to "forest management",
        )
        every {
            thesaurus.sendRequest(any(), match { it.contains("/getConcept?") && it.contains("language=en") })
        } answers {
            val uri = secondArg<String>().substringAfter("concept_uri=").substringBefore("&")
            val label = englishLabels[uri] ?: error("Unexpected GEMET concept URI: $uri")
            """{"preferredLabel":{"string":"$label"}}"""
        }

        should("return an empty list when search with empty string") {
            thesaurus.search("", searchOptions) shouldBe emptyList()
        }
        should("return a single match to a given string with exact search") {
            thesaurus.search("Wald", searchOptionsExact) shouldBe listOf(Keyword("http://www.eionet.europa.eu/gemet/concept/9349", "Wald", "wood"))
        }
        should("return a list of matches to a given string with contains search") {
            val results = thesaurus.search("Wald", searchOptions)
            results shouldHaveAtLeastSize 10
        }
    })
