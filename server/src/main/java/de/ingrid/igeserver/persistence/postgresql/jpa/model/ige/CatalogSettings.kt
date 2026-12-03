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
package de.ingrid.igeserver.persistence.postgresql.jpa.model.ige

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonSetter
import com.fasterxml.jackson.annotation.Nulls
import de.ingrid.igeserver.api.messaging.IndexMessage

data class CatalogSettings(
    var indexCronPattern: String? = null,
    var noIndexing: Boolean = false,
    // TODO: store summary in Quartz Job
    var lastLogSummary: IndexMessage? = null,
    @JsonSetter(nulls = Nulls.SKIP)
    var config: CatalogConfig = CatalogConfig(),
    var exports: List<ExportConfig> = emptyList(),
)

data class ExportConfig(
    val target: String,
    val exporterId: String,
    val tags: List<String>,
)

// TODO refactor for profile specific settings
@JsonIgnoreProperties(ignoreUnknown = true)
data class CatalogConfig(
    val partner: String? = null,
    val provider: String? = null,
    val elasticsearchAlias: String? = null,
    var namespace: String? = null,
    var atomDownloadUrl: String? = null,
    var spatialReference: Any? = null,
    val expiredDatasetConfig: ExpiredDatasetConfig? = null,
    var codelistFavorites: MutableMap<String, List<String>>? = null,
    val language: String? = null,
    /** key of a color preset (see [CATALOG_THEMES]) to visually distinguish catalogs, null = default look */
    val theme: String? = null,
)

val CATALOG_THEMES = setOf("teal", "blue", "petrol", "navy", "green", "violet")

data class ExpiredDatasetConfig(
    val emailEnabled: Boolean = false,
    val expiryDuration: Int? = null,
    val notifyDaysBeforeExpiry: Int? = null,
    val repeatExpiry: Boolean = false,
)

data class ConnectionConfig(
    val ibus: List<IBusConfig>? = null,
    val elasticsearch: List<ElasticConfig>? = null,
    val cswt: List<CSWConfig>? = null,
    val directus: List<DirectusConfig>? = null,
)

interface WithId {
    var id: String?
}

@JsonIgnoreProperties(ignoreUnknown = true)
data class IBusConfig(
    override var id: String? = null,
    val name: String,
    val ip: String = "127.0.0.1",
    val port: Int = 9900,
) : WithId

@JsonIgnoreProperties(ignoreUnknown = true)
data class ElasticConfig(
    override var id: String? = null,
    val name: String,
    val hosts: List<String>,
    val username: String? = null,
    val password: String? = null,
    val https: Boolean? = null,
) : WithId

@JsonIgnoreProperties(ignoreUnknown = true)
data class CSWConfig(
    override var id: String? = null,
    val name: String,
    val url: String,
    val username: String? = null,
    val password: String? = null,
    val useCapabilities: Boolean = true,
) : WithId

@JsonIgnoreProperties(ignoreUnknown = true)
data class DirectusConfig(
    override var id: String? = null,
    val name: String,
    val url: String,
    val catalogId: String,
    val apiKey: String? = null,
) : WithId
