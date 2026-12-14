/*
 * ==================================================
 * Copyright (C) 2025-2026 wemove digital solutions GmbH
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
package de.ingrid.igeserver.profiles.ingrid_bkg.exporter

import de.ingrid.igeserver.exporter.CodelistTransformer
import de.ingrid.igeserver.exporter.model.CharacterStringModel
import de.ingrid.igeserver.model.KeyValue
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Document
import de.ingrid.igeserver.profiles.ingrid.exporter.AccessConstraint
import de.ingrid.igeserver.profiles.ingrid.exporter.IngridModelTransformer.UseConstraintTemplate
import de.ingrid.igeserver.utils.getBoolean
import de.ingrid.igeserver.utils.getString
import de.ingrid.igeserver.utils.getStringOrEmpty
import tools.jackson.databind.JsonNode
import tools.jackson.databind.node.ObjectNode
import tools.jackson.module.kotlin.jacksonObjectMapper

class BkgCommonTransformer(private val codelists: CodelistTransformer, private val doc: Document) {

    private val bkgUseConstraintsTitleKey = doc.data.getStringOrEmpty("resource.useConstraintsBkg.key")
    private val bkgAccessConstraintsTitleKey =
        doc.data.getStringOrEmpty("resource.accessConstraintsBkg.key")
    private val objectMapper = jacksonObjectMapper()

    fun getUseConstraints(): List<UseConstraintTemplate> {
        val title = getValueFromCodelistData("10003", bkgUseConstraintsTitleKey, codelists.catalogLanguage)
            ?: codelists.getValue("10003", KeyValue(bkgUseConstraintsTitleKey))
            ?: ""
        val json = if (doc.data.getBoolean("properties.isOpenData") == true) {
            getUseConstraintJson(
                codelists.getData("10003", bkgUseConstraintsTitleKey),
                doc.data.getString("resource.useConstraintsBkgSource"),
            )
        } else {
            null
        }
        return listOf(
            UseConstraintTemplate(
                CharacterStringModel(
                    title,
                    if (bkgUseConstraintsTitleKey == "99") {
                        "http://inspire.ec.europa.eu/metadata-codelist/LimitationsOnPublicAccess/noLimitations"
                    } else {
                        getValueFromCodelistData(
                            "10003",
                            bkgUseConstraintsTitleKey,
                            "url",
                        )
                    },
                ),
                doc.data.getStringOrEmpty("resource.useConstraintsBkgSource"),
                json,
                null, // TODO: bkgUseConstraintsTitleKey should be used but then it cannot be correctly transformed in portal since codelist is not clear
                doc.data.getStringOrEmpty("resource.useConstraintsBkgComment"),
            ),
        )
    }

    private fun getUseConstraintJson(baseJson: String?, source: String?): String? {
        if (baseJson.isNullOrBlank()) return null

        val jsonNode = objectMapper.readTree(baseJson)

        // If the JSON is not an object, handle this case
        if (jsonNode !is ObjectNode) return baseJson

        // remove long text info
        jsonNode.remove("de")
        jsonNode.remove("en")

        if (jsonNode.isEmpty) return null

        // Add or replace the "quelle" field
        if (!source.isNullOrEmpty()) {
            jsonNode.put("quelle", source)
        }

        return objectMapper.writeValueAsString(jsonNode)
    }

    fun getAccessConstraints(defaultAccessConstraintsCodelistValues: List<String>): List<AccessConstraint> {
        if (bkgAccessConstraintsTitleKey.isEmpty()) return emptyList()

        val title = getValueFromCodelistData("10001", bkgAccessConstraintsTitleKey, codelists.catalogLanguage)
        val comment = doc.data.getString("resource.accessConstraintsBkgComment")

        return listOf(
            AccessConstraint(
                accessConstraintsCodelistValues ?: defaultAccessConstraintsCodelistValues,
                listOfNotNull(
                    title?.let {
                        CharacterStringModel(
                            it,
                            if (bkgAccessConstraintsTitleKey == "99") {
                                "http://inspire.ec.europa.eu/metadata-codelist/LimitationsOnPublicAccess/noLimitations"
                            } else {
                                getValueFromCodelistData(
                                    "10001",
                                    bkgAccessConstraintsTitleKey,
                                    "url",
                                )
                            },
                        )
                    },
                    if (!comment.isNullOrEmpty()) CharacterStringModel(comment, null) else null,
                ),
            ),
        )
    }

    private fun getValueFromCodelistData(codelistId: String, key: String, field: String): String? {
        val jsonData = codelists.getData(
            codelistId,
            key,
        )

        if (jsonData.isNullOrEmpty()) return null

        return jacksonObjectMapper().readValue(
            jsonData,
            JsonNode::class.java,
        ).getString(field)
    }

    private val accessConstraintsCodelistValues: List<String>?
        get() {
            return when (bkgAccessConstraintsTitleKey) {
                "5" -> listOf("copyright", "otherRestrictions")
                "6" -> listOf("license", "otherRestrictions")
                "7" -> listOf("copyright", "license", "otherRestrictions")
                "8" -> listOf("intellectualPropertyRights", "otherRestrictions")
                "9" -> listOf("restricted", "otherRestrictions")
                else -> null
            }
        }

    val useConstraintsCodelistValue =
        when (bkgUseConstraintsTitleKey) {
            "10" -> listOf("copyright", "otherRestrictions")
            "11" -> listOf("license", "otherRestrictions")
            "12" -> listOf("copyright", "license", "otherRestrictions")
            "13" -> listOf("intellectualPropertyRights", "otherRestrictions")
            "14" -> listOf("restricted", "otherRestrictions")
            else -> null
        }
}
