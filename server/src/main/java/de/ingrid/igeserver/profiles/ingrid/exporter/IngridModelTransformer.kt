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
package de.ingrid.igeserver.profiles.ingrid.exporter

import de.ingrid.igeserver.ServerException
import de.ingrid.igeserver.exporter.AddressExport
import de.ingrid.igeserver.exporter.AddressModelTransformer
import de.ingrid.igeserver.exporter.CodelistTransformer
import de.ingrid.igeserver.exporter.GeneralTransformerConfig
import de.ingrid.igeserver.exporter.model.AddressRefModel
import de.ingrid.igeserver.exporter.model.CharacterStringModel
import de.ingrid.igeserver.exporter.model.GeoElementType
import de.ingrid.igeserver.exporter.model.GeographicElement
import de.ingrid.igeserver.exporter.model.SpatialModel
import de.ingrid.igeserver.model.KeyValue
import de.ingrid.igeserver.persistence.model.document.DocStateFilter
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Catalog
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Document
import de.ingrid.igeserver.profiles.ingrid.exporter.model.AttachedField
import de.ingrid.igeserver.profiles.ingrid.exporter.model.ConformanceResult
import de.ingrid.igeserver.profiles.ingrid.exporter.model.CoupledResource
import de.ingrid.igeserver.profiles.ingrid.exporter.model.FileName
import de.ingrid.igeserver.profiles.ingrid.exporter.model.FileReferenceTransferOption
import de.ingrid.igeserver.profiles.ingrid.exporter.model.GraphicOverview
import de.ingrid.igeserver.profiles.ingrid.exporter.model.IngridModel
import de.ingrid.igeserver.profiles.ingrid.exporter.model.Keyword
import de.ingrid.igeserver.profiles.ingrid.exporter.model.KeywordIso
import de.ingrid.igeserver.profiles.ingrid.exporter.model.Operation
import de.ingrid.igeserver.profiles.ingrid.exporter.model.Reference
import de.ingrid.igeserver.profiles.ingrid.exporter.model.ServiceUrl
import de.ingrid.igeserver.profiles.ingrid.exporter.model.Thesaurus
import de.ingrid.igeserver.profiles.ingrid.exporter.model.TypedDateEvent
import de.ingrid.igeserver.profiles.ingrid.exporter.model.isAllFieldsNullOrEmpty
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneAdministrative
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneCommunication
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneConformanceResult
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneContact
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneCrossReference
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDataTemporal
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDatasource
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDateRange
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDigitalTransferOption
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDistribution
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDistributionFormat
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDocumentInGrid
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneIngrid
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneIngridSpatial
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneKeyword
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneLicense
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneLicenseItem
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneMetadata
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneReference
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneSpatial
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneTemporal
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneTemporalData
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneTransferSize
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneVerticalExtent
import de.ingrid.igeserver.profiles.ingrid.getLanguageISO639v2Value
import de.ingrid.igeserver.profiles.ingrid.importer.iso19139.DigitalTransferOption
import de.ingrid.igeserver.profiles.ingrid.importer.iso19139.UnitField
import de.ingrid.igeserver.profiles.ingrid.inVeKoSKeywordMapping
import de.ingrid.igeserver.profiles.ingrid.types.InGridDocType
import de.ingrid.igeserver.profiles.ingrid.types.IngridIncomingReferenceOptions
import de.ingrid.igeserver.profiles.ingrid.utils.FieldToCodelist
import de.ingrid.igeserver.services.BehaviourService
import de.ingrid.igeserver.services.CatalogService
import de.ingrid.igeserver.services.DocumentService
import de.ingrid.igeserver.utils.SpringContext
import de.ingrid.igeserver.utils.convertBoundingBoxToGeoJson
import de.ingrid.igeserver.utils.convertWktToGeoJson
import de.ingrid.igeserver.utils.getBoolean
import de.ingrid.igeserver.utils.getDouble
import de.ingrid.igeserver.utils.getString
import de.ingrid.igeserver.utils.getStringOrEmpty
import de.ingrid.igeserver.utils.suffixIfNot
import de.ingrid.mdek.upload.UploadConfig
import org.apache.commons.codec.digest.DigestUtils
import org.apache.commons.text.StringEscapeUtils.escapeJson
import tools.jackson.databind.JsonNode
import tools.jackson.module.kotlin.jacksonObjectMapper
import java.text.SimpleDateFormat
import java.time.OffsetDateTime
import java.util.*

class TransformerCache {
    val documents = mutableMapOf<String, Document>()
}

data class TransformerConfig(
    val model: IngridModel,
    override val catalogIdentifier: String,
    override val codelists: CodelistTransformer,
    override val uploadConfig: UploadConfig,
    override val catalogService: CatalogService,
    override val cache: TransformerCache,
    override val doc: Document,
    override val documentService: DocumentService,
    override val tags: List<String>,
) : GeneralTransformerConfig

open class IngridModelTransformer(
    val transformerConfig: TransformerConfig,
) {
    val model = transformerConfig.model
    val catalogIdentifier = transformerConfig.catalogIdentifier
    val codelists = transformerConfig.codelists
    val config = transformerConfig.uploadConfig
    val catalogService = transformerConfig.catalogService
    val cache = transformerConfig.cache
    val doc = transformerConfig.doc
    val documentService = transformerConfig.documentService
    val tags = transformerConfig.tags
    val addressExporter = AddressExport(transformerConfig, true)

    val fieldToCodelist = FieldToCodelist()

    var incomingReferencesCache: List<CrossReference>? = null
    var superiorReferenceCache: SuperiorReference? = null

    var citationURL: String? = null
    var resourceIdentifier: String? = null
    val data = model.data
    val purpose = data.resource?.purpose
    val status = codelists.getValue("523", data.temporal.status, "iso", true)
    val distributionFormats = data.distribution?.format ?: emptyList()
    val isAtomDownload = data.service.isAtomDownload == true
    val atomDownloadURL: String?
    open val digitalTransferOptions: List<DigitalTransferOption> =
        doc.data.get("digitalTransferOptions")?.values()?.map {
            DigitalTransferOption(
                createSimpleKeyValueFromJsonNode(it.get("name")),
                UnitField(
                    it.getString("transferSize.value"),
                    createSimpleKeyValueFromJsonNode(it.get("transferSize")?.get("unit")),
                ),
                it.getString("mediumNote"),
            )
        } ?: emptyList()

    fun getTemporal(): List<TemporalItem> {
        val event = data.temporal.event
        val result = mutableListOf<TemporalItem>()
        if (event?.created != null) {
            result.add(
                TemporalItem(
                    TemporalItemType.CREATED,
                    event.created,
                ),
            )
        }
        if (event?.firstPublished != null) {
            result.add(
                TemporalItem(
                    TemporalItemType.FIRST_PUBLISHED,
                    event.firstPublished,
                ),
            )
        }
        if (event?.lastModified != null) {
            result.add(
                TemporalItem(
                    TemporalItemType.LAST_UPDATED,
                    event.lastModified,
                ),
            )
        }
        return result
    }

    val temporalData = data.temporal.data
    val isResourceRangeDefined =
        temporalData?.resourceRange?.start != null && temporalData.resourceRange.end != null && temporalData.intervalFrom == "date" && temporalData.intervalTo == "date"
    val resourceDateType = temporalData?.type

    val resourceBeginDate = if (isResourceRangeDefined) {
        temporalData?.resourceRange?.start
    } else if (temporalData?.intervalFrom == "date") {
        temporalData.resourceDate
    } else {
        null
    }
    val resourceEndDate = if (isResourceRangeDefined) {
        temporalData?.resourceRange?.end
    } else if (temporalData?.intervalTo == "date") {
        temporalData.resourceDate
    } else {
        null
    }
    val hasAnyResourceDate = listOfNotNull(temporalData?.resourceDate, resourceBeginDate, resourceEndDate).size > 0
    val resourceBeginIndeterminatePosition =
        if (temporalData?.intervalFrom?.equals("not-available") == true) "indeterminatePosition=\"unknown\"" else ""
    val resourceEndIndeterminatePosition =
        when (temporalData?.intervalTo) {
            "date" -> ""
            "not-available" -> "indeterminatePosition=\"unknown\""
            "continuously" -> "indeterminatePosition=\"now\""
            else -> ""
        }

    val luceneResourceTimeType = when (resourceDateType) {
        "range" -> when {
            isResourceRangeDefined -> "von"
            resourceBeginDate != null -> if (temporalData?.intervalTo == "continuously") "seitX" else "seit"
            resourceEndDate != null -> "bis"
            else -> ""
        }

        "at" -> "am"

        else -> ""
    }

    val luceneResourceAtDate = if (resourceDateType == "at") temporalData?.resourceDate else null

    val luceneResourceTypeFrom = if (resourceDateType == "at") luceneResourceAtDate else resourceBeginDate

    val maintenanceAndUpdateFrequency =
        codelists.getValue("518", data.maintenanceInformation?.maintenanceAndUpdateFrequency, "iso", true)

    fun getUserDefinedMaintenanceFrequency(): String? {
        val number = data.maintenanceInformation?.userDefinedMaintenanceFrequency?.number
        val unit = codelists.getValue("1230", data.maintenanceInformation?.userDefinedMaintenanceFrequency?.unit, "de")
        return if (number != null && unit != null) getISORepresentation(unit, number) else null
    }

    fun getUserDefinedMaintenanceFrequencyInSec(): String? {
        val frequency = data.maintenanceInformation?.userDefinedMaintenanceFrequency ?: return null
        val number = frequency.number?.toLong() ?: return null
        val unit = codelists.getValue("1230", frequency.unit, "de") ?: return null
        val secondsPerUnit = when (unit) {
            "Sekunden" -> 1L
            "Minuten" -> 60L
            "Stunden" -> 60L * 60L
            "Tage" -> 24L * 60L * 60L
            "Monate" -> 30L * 24L * 60L * 60L
            "Jahre" -> 365L * 24L * 60L * 60L
            else -> return null
        }
        return (number * secondsPerUnit).toString()
    }

    private fun getISORepresentation(unit: String, number: Int): String = when (unit) {
        "Tage" -> "P${number}D"
        "Jahre" -> "P${number}Y"
        "Monate" -> "P${number}M"
        "Stunden" -> "PT${number}H"
        "Minuten" -> "PT${number}M"
        "Sekunden" -> "PT${number}S"
        else -> throw ServerException.withReason("Unknown unit: $unit")
    }

    val maintenanceNote = data.maintenanceInformation?.description

    val graphicOverviews = data.graphicOverviews ?: emptyList()

    val browseGraphics = generateBrowseGraphics(graphicOverviews, model.uuid)

    private fun getDownloadLink(datasetUuid: String, fileName: String): String = "${config.uploadExternalUrl}$catalogIdentifier/$datasetUuid/$fileName"

    private fun generateBrowseGraphics(
        graphicOverviews: List<GraphicOverview>?,
        datasetUuid: String,
    ): List<BrowseGraphic> = graphicOverviews?.mapNotNull {
        BrowseGraphic(
            if (it.fileName.asLink) {
                transformUrl(it.fileName.uri) ?: return@mapNotNull null
            } else {
                getDownloadLink(datasetUuid, it.fileName.uri)
            },
            it.fileDescription,
        )
    } ?: emptyList()

    data class UseConstraintTemplate(
        val title: CharacterStringModel,
        val source: String?,
        val json: String?,
        val titleKey: String?,
        var note: String? = null,
    )

    open val useConstraints = data.resource?.useConstraints?.mapNotNull { constraint ->
        if (constraint.title == null) {
            log.warn("Use constraint title is null $constraint")
            return@mapNotNull null
        }

        // special case for "Es gelten keine Bedingungen"
        val link =
            if (constraint.title?.key == "26") "http://inspire.ec.europa.eu/metadata-codelist/ConditionsApplyingToAccessAndUse/noConditionsApply" else null

        val baseJson = codelists.getData("6500", constraint.title?.key)

        val json = getUseConstraintJson(baseJson, constraint.source)

        UseConstraintTemplate(
            CharacterStringModel(
                codelists.getValue("6500", constraint.title)
                    ?: constraint.title?.value ?: throw ServerException.withReason("Unknown use constraints key: ${constraint.title}"),
                link,
            ),
            constraint.source,
            json,
            constraint.title?.key,
        )
    } ?: emptyList()

    private fun getUseConstraintJson(baseJson: String?, source: String?): String? {
        val sourceString = ",\"quelle\":\"${source.orEmpty().replace("\"", "\\\\\"")}\""

        return baseJson?.let {
            if (it.contains(",\"quelle\":\"\"".toRegex())) {
                // replace existing source string
                it.replace(",\"quelle\":\"\"".toRegex(), sourceString)
            } else {
                // add source string
                it.replace("}$".toRegex(), "$sourceString}")
            }
        }
    }

    fun containsSpatialRepresentation(): Boolean = gridSpatialRepresentation != null && !gridSpatialRepresentation.isAllFieldsNullOrEmpty()

    open val useAndAccessConstraintsCodelistValues: List<String> = listOf("otherRestrictions")

    val gridSpatialRepresentation = data.gridSpatialRepresentation
    val georectified = gridSpatialRepresentation?.georectified
    val georefenceable = gridSpatialRepresentation?.georeferenceable
    val cellGeometry = codelists.getValue("509", gridSpatialRepresentation?.cellGeometry, "iso", true)

    val gridType = when (gridSpatialRepresentation?.type?.key) {
        "basis" -> "GridSpatialRepresentation"
        "rectified" -> "Georectified"
        "referenced" -> "Georeferenceable"
        else -> "GridSpatialRepresentation"
    }

    fun wktAsGeoJson() = data.spatial.references?.firstOrNull { it.wkt != null }
        ?.let { convertWktToGeoJson(it.wkt!!) }

    val spatialReferences = data.spatial.references ?: emptyList()
    private val arsSpatial = spatialReferences.find { !it.ars.isNullOrEmpty() }
    val regionKey = if (arsSpatial == null) {
        null
    } else {
        KeyValue(
            arsSpatial.ars,
            padARS(arsSpatial.ars!!),
        )
    }

    open fun getGeographicElements(): List<GeographicElement> = spatialReferences.flatMap { ref ->
        val geoElements = mutableListOf<GeographicElement>()

        when (ref.type) {
            "free", "wfsgnde" -> {
                if (!ref.title.isNullOrEmpty()) {
                    geoElements.add(
                        GeographicElement(
                            type = GeoElementType.DESCRIPTION,
                            geographicIdentifier = ref.getTitleWithArs()?.let { CharacterStringModel(it, null) },
                        ),
                    )
                }

                if (ref.value != null) {
                    geoElements.add(
                        GeographicElement(
                            type = GeoElementType.BOUNDINGBOX,
                            boundingBox = ref.value,
                        ),
                    )
                }
            }

            "wkt" -> {
                if (ref.polygon != null) {
                    geoElements.add(
                        GeographicElement(
                            type = GeoElementType.BOUNDINGPOLYGON,
                            polygon = ref.getWktCoordinatesISO(),
                        ),
                    )
                }
            }
        }

        if (!ref.ars.isNullOrEmpty()) {
            geoElements.add(
                GeographicElement(
                    type = GeoElementType.DESCRIPTION,
                    geographicIdentifier = CharacterStringModel(
                        padARS(ref.ars),
                        "https://registry.gdi-de.org/id/de.bund.bkg.regschluessel/${ref.ars}",
                    ),
                ),
            )
        }

        geoElements
    }

    fun padARS(ars: String): String = ars.padEnd(12, '0')

    fun getSpatialReferenceComponents(type: CoordinateType): String = spatialReferences
        .filter { it.value != null }
        .map {
            // null check is done above
            when (type) {
                CoordinateType.Lat1 -> it.value!!.lat1
                CoordinateType.Lat2 -> it.value!!.lat2
                CoordinateType.Lon1 -> it.value!!.lon1
                CoordinateType.Lon2 -> it.value!!.lon2
            }.toFloat()
        }
        .joinToString(",", "[", "]")

    fun getSpatialReferenceLocationNames(): String = spatialReferences.filter {
        it.value != null
    }.joinToString("\",\"", "[\"", "\"]") {
        // must be escaped first, because we don't want to escape the whole array-string
        escapeJson(it.title ?: "")
    }

    fun getSpatialReferenceArs(): List<String> = spatialReferences.mapNotNull { it.ars }

    fun getGeometries(): List<String> = spatialReferences.mapNotNull { spatial ->
        when {
            spatial.value != null -> convertBoundingBoxToGeoJson(spatial.value)
            spatial.wkt != null -> convertWktToGeoJson(spatial.wkt)
            else -> null
        }
    }

    fun getSpatials(): List<Spatial> = spatialReferences.map { spatial ->
        val geoJson = when {
            spatial.value != null -> convertBoundingBoxToGeoJson(spatial.value)
            spatial.wkt != null -> convertWktToGeoJson(spatial.wkt)
            else -> null
        }
        val isToponym = spatial.value == null && spatial.wkt == null
        Spatial(
            title = if (isToponym) "" else spatial.title ?: "",
            geoJson = geoJson,
            bbox = spatial.value,
            wkt = spatial.wkt,
            toponym = if (isToponym && spatial.title?.isNotEmpty() ?: false) spatial.title else null,
            administrativeArea = spatial.ars?.ifEmpty { null },
        )
    }

    var catalog: Catalog
    var namespace: String

    val formatterISO = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX")
    val formatterNoSeparator = SimpleDateFormat("yyyyMMddHHmmssSSS")
    val formatterUTC = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:SS'Z'").apply { timeZone = TimeZone.getTimeZone("UTC") }
    var documentTypeId = mapDocumentType(model.type)

    open val hierarchyLevel = "nonGeographicDataset"
    open val hierarchyLevelName: String? = "job"
    open val mdStandardName = "ISO19115"
    open val mdStandardVersion = "2003/Cor.1:2006"
    open val datasetUri: String? = null
    open val identificationType = "gmd:MD_DataIdentification"
    open val extentType = "gmd:extent"
    open val uomMeter = "meter"
    fun hasEnglishKeywords() = gemetKeywords.keywords.any { it.alternateValue != null } // see issue #363
    val metadataLanguage =
        if (data.metadata != null) getLanguageISO639v2Value(data.metadata.language) else null
    val dataLanguages =
        data.dataset?.languages?.map { getLanguageISO639v2Value(KeyValue(it, null)) }
            ?: emptyList()

    val datasetCharacterSet = codelists.getValue("510", data.metadata?.characterSet, "iso", true)
    val topicCategories = data.topicCategories?.map { codelists.getValue("527", it) } ?: emptyList()
    val topicCategoriesISO = data.topicCategories?.map { codelists.getValue("527", it, "iso", true) } ?: emptyList()

    val spatialRepresentationTypes = data.spatialRepresentationType?.map { codelists.getValue("526", it, "iso", true) }
        ?: emptyList()
    val spatialResolution = data.resolution ?: emptyList()

    // Always use UTF-8 (see INGRID-2340)
    val metadataCharacterSet = "utf8"
    val vectorSpatialRepresentation = data.vectorSpatialRepresentation ?: emptyList()

    fun getGeometryContexts(): List<GeometryContext> = doc.data.get("geometryContext")
        ?.values()?.map { convertToGeometryContext(it) } ?: emptyList()

    open val spatialSystems = data.spatial.spatialSystems?.map { mapToCharacterStringModel("100", it) } ?: emptyList()

    protected fun mapToCharacterStringModel(
        codelistKey: String,
        referenceSystemEntry: KeyValue?,
    ): CharacterStringModel {
        val referenceSystem =
            codelists.getValue(codelistKey, referenceSystemEntry) ?: codelists.getCatalogCodelistValue(
                codelistKey,
                referenceSystemEntry,
            )
                ?: throw ServerException.withReason("Unknown reference system: $referenceSystemEntry for codelist $codelistKey")
        val url = when {
            // like EPSG:1234 Bla
            referenceSystem.startsWith("EPSG:") ->
                "http://www.opengis.net/def/crs/EPSG/0/${
                    referenceSystem.substring(5).substringBefore(" ")
                }"

            // like EPSG 12345: Bla
            referenceSystem.startsWith("EPSG") -> {
                val endIndex = referenceSystem.indexOf(":")
                if (endIndex > 0) {
                    "http://www.opengis.net/def/crs/EPSG/0/${referenceSystem.substring(5, endIndex)}"
                } else {
                    null
                }
            }

            // like CRS 84: Bla
            referenceSystem.startsWith("CRS") -> {
                val endIndex = referenceSystem.indexOf(":")
                if (endIndex > 0) {
                    "http://www.opengis.net/def/crs/OGC/1.3/CRS${referenceSystem.substring(4, endIndex)}"
                } else {
                    null
                }
            }

            else -> null
        }
        return CharacterStringModel(referenceSystem, url)
    }

    open val description = data.description
    val advProductGroups = data.advProductGroups?.mapNotNull { codelists.getValue("8010", it) } ?: emptyList()
    val alternateTitle = data.alternateTitle
    val dateEvents = listOf(
        TypedDateEvent("creation", data.temporal.event?.created),
        TypedDateEvent("publication", data.temporal.event?.firstPublished),
        TypedDateEvent("revision", data.temporal.event?.lastModified),
    ).filter { it.date != null }

    val inspireKeywords = Thesaurus(
        keywords = data.themes?.map {
            KeywordIso(
                name = codelists.getValue("6100", it),
                link = mapToInspireLink(it.key),
            )
        } ?: emptyList(),
        date = "2008-06-01",
        name = "GEMET - INSPIRE themes, version 1.0",
    )

    protected open fun mapToInspireLink(key: String?): String? = when (key) {
        // land use
        "304" -> "http://inspire.ec.europa.eu/theme/lu"

        // land cover
        "202" -> "http://inspire.ec.europa.eu/theme/lc"

        else -> null
    }

    val mobilithekKeywords = Thesaurus(
        keywords =
        listOfNotNull(
            // only single category allowed, so we can use firstOrNull() here
            data.keywords?.mobilithek?.firstOrNull()?.let {
                val categoryIso = codelists.getValue("mobilithek", it, "iso_category")
                KeywordIso(
                    name = "mobilithek_category_$categoryIso",
                    link = transformToMobilithekLink(categoryIso!!),
                )
            },
        ) + (
            data.keywords?.mobilithek?.mapNotNull {
                val iso = codelists.getValue("mobilithek", it, "iso")!!
                val categoryIso = codelists.getValue("mobilithek", it, "iso_category")
                // is not a subcategory so it already gets added above
                if (iso == categoryIso) return@mapNotNull null

                KeywordIso(
                    name = "mobilithek_subcategory_$iso",
                    link = transformToMobilithekLink(iso),
                )
            } ?: emptyList()
            ),
    )

    private fun transformToMobilithekLink(value: String): String {
        val extractedCategory = value.replace("_", "-").lowercase()
        return "https://w3id.org/mobilitydcat-ap/mobility-theme/$extractedCategory"
    }

    open fun getFreeKeywords(): Thesaurus {
        // if openData checkbox is checked, and keyword not already added, add "opendata"
        if (data.properties?.isOpenData == true && freeKeywordsThesaurus.keywords.none { it.name == "opendata" }) {
            freeKeywordsThesaurus.keywords += listOf(KeywordIso("opendata"))
        }
        return freeKeywordsThesaurus
    }

    private val freeKeywordsThesaurus = Thesaurus(
        keywords = data.keywords?.free?.map { KeywordIso(name = it.label, link = null) } ?: emptyList(),
        date = null,
        name = null,
    )
    val furtherLegalBasisKeywords = Thesaurus(
        keywords = data.extraInfo?.legalBasicsDescriptions?.map {
            KeywordIso(
                name = codelists.getCatalogCodelistValue("1350", it),
                link = null,
            )
        } ?: emptyList(),
        date = "2020-05-05",
        name = "Further legal basis",
        showType = false,
    )

    val umthesKeywords = Thesaurus(
        keywords = data.keywords?.umthes?.map { KeywordIso(name = it.label, link = it.id) } ?: emptyList(),
        date = "2009-01-15",
        name = "UMTHES Thesaurus",
    )

    val gemetKeywords = Thesaurus(
        keywords = data.keywords?.gemet?.map {
            val label = if (codelists.catalogLanguage == "en") it.alternativeLabel else it.label
            val alternativeLabel = if (codelists.catalogLanguage == "en") null else it.alternativeLabel
            KeywordIso(label, adaptGemetLinks(it.id), alternativeLabel)
        }
            ?: emptyList(),
        date = "2012-07-20",
        name = "GEMET - Concepts, version 3.1",
    )

    fun getAllKeywords(): List<TypedKeywordWrapper> {
        val freeKeywords = data.keywords?.free.orEmpty() + listOfNotNull(
            data.properties?.isAdVCompatible?.takeIf { it }?.let { Keyword(null, "AdVMIS", null) },
            data.properties?.isInspireIdentified?.let { Keyword(null, "inspireidentifiziert", null) },
            data.properties?.isIzg?.takeIf { it }?.let { Keyword(null, "izg-relevant", null) },
            data.properties?.isOpenData?.takeIf {
                it && data.keywords?.free.orEmpty().none { keyword -> keyword.label == "opendata" }
            }?.let { Keyword(null, "opendata", null) },
        )

        return listOfNotNull(
            convertKeyValueToKeyword("invekos", data.invekosKeywords),
            convertKeyValueToKeyword("adv", data.advProductGroups, "8010"),
            convertKeyValueToKeyword("inspire_themes", data.themes, "6100"),
            convertKeyValueToKeyword("inspire_priority_data_set", data.priorityDatasets, "6350"),
            convertKeyValueToKeyword("inspire_spatial_scope", data.spatialScope?.let { listOf(data.spatialScope) }, "6360"),
            convertKeyValueToKeyword("iso_topics", data.topicCategories, "527"),
            convertKeyValueToKeyword("opendata_categories", data.openDataCategories, "6400"),
            data.keywords?.gemet?.takeIf { it.isNotEmpty() }?.let { TypedKeywordWrapper("gemet", data.keywords.gemet) },
            data.keywords?.umthes?.takeIf { it.isNotEmpty() }?.let { TypedKeywordWrapper("umthes", data.keywords.umthes) },
            freeKeywords.takeIf { it.isNotEmpty() }?.let { TypedKeywordWrapper("free", it) },
        )
    }

    private fun convertKeyValueToKeyword(
        type: String,
        values: List<KeyValue>?,
        codelistId: String? = null,
    ): TypedKeywordWrapper? {
        if ((values?.size ?: 0) == 0) return null

        return TypedKeywordWrapper(
            type,
            values!!.map {
                val label = if (codelistId != null) codelists.getValue(codelistId, it) else it.value
                Keyword(it.key, label ?: "???", null)
            },
        )
    }

    private fun adaptGemetLinks(url: String?): String? = url?.replace("http:", "https:")?.replace("gemet/concept", "gemet/en/concept")

    val serviceTypeKeywords = Thesaurus(
        keywords = data.service.classification?.map {
            KeywordIso(
                name = codelists.getValue("5200", it, "iso", true),
                link = null,
            )
        }
            ?: emptyList(),
        date = "2008-06-01",
        name = "Service Classification, version 1.0",
    )
    val inspirePriorityKeywords = Thesaurus(
        keywords = data.priorityDatasets?.map {
            KeywordIso(
                name = codelists.getValue("6350", it),
                link = codelists.getDataField("6350", it.key, "url"),
            )
        }
            ?: emptyList(),
        date = "2018-04-04",
        name = "INSPIRE priority data set",
        link = "http://inspire.ec.europa.eu/metadata-codelist/PriorityDataset",
        showType = false,
    )
    val spatialScopeKeyword = data.spatialScope?.let {
        Thesaurus(
            keywords =
            listOf(
                KeywordIso(
                    name = codelists.getValue("6360", it),
                    link = codelists.getDataField("6360", it.key, "url"),
                ),
            ),
            date = "2019-05-22",
            name = "Spatial scope",
            link = "http://inspire.ec.europa.eu/metadata-codelist/SpatialScope",
            showType = false,
        )
    }

    val opendataCategoryKeywords = Thesaurus(
        name = "",
        keywords = data.openDataCategories?.map {
            KeywordIso(
                codelists.getData(
                    "6400",
                    it.key,
                ),
            )
        } ?: emptyList(),
    )

    val invekosKeywords = Thesaurus(
        keywords = data.invekosKeywords?.map {
            KeywordIso(
                name = mapInVeKoSKeyword(
                    it.key ?: throw ServerException.withReason("Unknown InVeKoS-key: $it"),
                ),
                link = it.key,
            )
        }
            ?: emptyList(),
        date = "2021-06-08",
        name = "IACS data",
        link = "http://inspire.ec.europa.eu/metadata-codelist/IACSData",
        showType = false,
    )

    val hvdCategories = Thesaurus(
        keywords = data.hvdCategories?.map {
            KeywordIso(
                name = codelists.getValue("hvdCategories", it),
                link = "http://data.europa.eu/bna/${it.key}",
            )
        }
            ?: emptyList(),
        date = "2023-09-27",
        name = "High-value dataset categories",
        link = "http://data.europa.eu/bna/asd487ae75",
        showType = true,
    )

    private fun mapInVeKoSKeyword(key: String): String = inVeKoSKeywordMapping[key] ?: key

    val advCompatibleKeyword =
        if (data.properties?.isAdVCompatible == true) Thesaurus(keywords = listOf(KeywordIso("AdVMIS"))) else Thesaurus()
    val inspireRelevantKeyword =
        if (data.properties?.isInspireIdentified != null) Thesaurus(keywords = listOf(KeywordIso("inspireidentifiziert"))) else Thesaurus()
    val izgKeyword =
        if (data.properties?.isIzg == true) {
            Thesaurus(keywords = listOf(KeywordIso("izg-relevant")))
        } else {
            Thesaurus()
        }

    open fun getKeywordsAsList(): List<String> {
        val allKeywords = listOfNotNull(
            inspireRelevantKeyword,
            advCompatibleKeyword,
            izgKeyword,
            opendataCategoryKeywords,
            getFreeKeywords(),
            invekosKeywords,
            spatialScopeKeyword,
            inspirePriorityKeywords,
            gemetKeywords,
            umthesKeywords,
            inspireKeywords,
            hvdCategories,
            mobilithekKeywords,
        )

        return allKeywords.flatMap { thesaurus -> thesaurus.keywords.mapNotNull { it.name } } + advProductGroups
    }

    open fun getDescriptiveKeywords(): List<Thesaurus> = listOfNotNull(
        inspireKeywords,
        serviceTypeKeywords,
        getFreeKeywords(),
        inspirePriorityKeywords,
        spatialScopeKeyword,
        opendataCategoryKeywords,
        advCompatibleKeyword,
        inspireRelevantKeyword,
        izgKeyword,
        furtherLegalBasisKeywords,
        umthesKeywords,
        gemetKeywords,
        invekosKeywords,
        hvdCategories,
        mobilithekKeywords,
    )

    val specificUsage = data.resource?.specificUsage
    val useLimitation = data.resource?.useLimitation

    open fun getAccessConstraints(): List<AccessConstraint> = if (availabilityAccessConstraints.isEmpty()) {
        emptyList()
    } else {
        listOf(
            AccessConstraint(
                useAndAccessConstraintsCodelistValues,
                availabilityAccessConstraints,
            ),
        )
    }

    private val availabilityAccessConstraints = data.resource?.accessConstraints?.map {
        @Suppress("RegExpRedundantEscape")
        CharacterStringModel(
            getValueFromCodelistData("6010", it.key, codelists.catalogLanguage)
                ?: codelists.getValue("6010", it) ?: "",
            getValueFromCodelistData("6010", it.key, "url"),
        )
    } ?: emptyList()

    protected open fun mapDocumentType(type: String): String = when (type) {
        "InGridSpecialisedTask" -> InGridDocType.InGridSpecialisedTask.typeId
        "InGridGeoDataset" -> InGridDocType.InGridGeoDataset.typeId
        "InGridPublication" -> InGridDocType.InGridPublication.typeId
        "InGridGeoService" -> InGridDocType.InGridGeoService.typeId
        "InGridProject" -> InGridDocType.InGridProject.typeId
        "InGridDataCollection" -> InGridDocType.InGridDataCollection.typeId
        "InGridInformationSystem" -> InGridDocType.InGridInformationSystem.typeId
        "InGridAlgorithm" -> InGridDocType.InGridAlgorithm.typeId
        "OpenDataDoc" -> "OpenDataDoc"
        else -> throw ServerException.withReason("Could not map document type: $type")
    }

    // geodataservice
    fun getServiceType(type: KeyValue? = null) = codelists.getValue(
        if (model.type == "InGridInformationSystem") "5300" else "5100",
        type ?: data.service.type,
        "iso",
        true,
    )

    val serviceTypeVersions = data.service.version?.map { getVersion(it, data.service.type?.key) } ?: emptyList()
    val couplingType = data.service.couplingType?.key ?: "loose"

    val operations: List<DisplayOperation>

    private fun getOperationName(name: KeyValue?): String? {
        if (name == null) return null

        val serviceType = data.service.type
        val codelistId = when (serviceType?.key) {
            "1" -> "5105"
            "2" -> "5110"
            "3" -> "5120"
            "4" -> "5130"
            else -> "5110"
        }
        return codelists.getValue(codelistId, name, "de") ?: name.value
    }

    private fun getVersion(name: KeyValue?, serviceTypeKey: String?): String? {
        if (name == null) return null

        val codelistId = when (serviceTypeKey) {
            "1" -> "5151"
            "2" -> "5152"
            "3" -> "5153"
            "4" -> "5154"
            else -> null
        }
        return (if (codelistId == null) null else codelists.getValue(codelistId, name, "iso")) ?: name.value
    }

    fun getOperatesOn() = data.service.coupledResources?.flatMap {
        val finalIdentifier = getCoupledResourceIdentifier(it)

        // for each layername create an operatesOn-element
        if (it.layerNames.isNullOrEmpty()) {
            listOf(OperatesOn(it.uuid, finalIdentifier, null))
        } else {
            it.layerNames.map { layername: String -> OperatesOn(it.uuid, finalIdentifier, layername) }
        }
    } ?: emptyList()

    private fun getCoupledResourceIdentifier(
        it: CoupledResource,
    ) = if (it.isExternalRef) {
        it.identifier
    } else {
        // TODO: when document not yet published (ISO-view of draft) then do not generate operatesOn-element (#6241)
        val identifier = addressExporter.getLastPublishedDocument(it.uuid!!)?.data?.getString("identifier") ?: it.uuid
        addNamespaceIfNeeded(identifier)
    }

    // type is "Darstellungsdienste" and operation is "GetCapabilities"
    val capabilitiesUrl = data.service.takeIf { it.type?.key == "2" }
        ?.operations?.find { isCapabilitiesEntry(it) }?.methodCall.orEmpty()

    // type is "Download-Dienste" and operation is "GetCapabilities"
    val capabilitiesDownloadUrl = data.service.takeIf { it.type?.key == "3" }
        ?.operations?.find { isCapabilitiesEntry(it) }?.methodCall.orEmpty()

    fun getCapabilitiesUrlsFromService(serviceTypeKey: String): List<String> = if (model.type == "InGridGeoDataset") {
        val doc = addressExporter.getLastPublishedDocument(model.uuid)
        documentService.getIncomingReferenceUUIDs(
            doc,
            catalogIdentifier,
            IngridIncomingReferenceOptions(docStateFilter = DocStateFilter.ONLY_PUBLISHED),
        )
            .map { documentService.getLastPublishedDocument(catalogIdentifier, it) }
            .filter {
                it.type == "InGridGeoService" &&
                    it.data.getString("service.type.key") == serviceTypeKey
            }
            .mapNotNull { ref ->
                ref.data.get("service").get("operations")
                    .firstOrNull { isCapabilitiesEntry(it) }?.getString("methodCall")
            }
    } else {
        emptyList()
    }

    fun getCapabilitiesUrlsFromService(): List<String> = getCapabilitiesUrlsFromService("2")

    fun getCapabilitiesDownloadUrlsFromService(): List<String> = getCapabilitiesUrlsFromService("3")

    fun getReferingServiceUuid(service: CrossReference): String = "${service.uuid}@@${service.objectName}@@${service.serviceUrl.orEmpty()}@@${this.citationURL}"

    // TODO: move to specific doc types
    // information system or publication
    open val supplementalInformation = data.explanation ?: data.publication?.explanation

    // TODO: move to specific doc type
    // literature
    val resourceFormat =
        if (!isDoiActive()) data.publication?.documentType?.let { codelists.getValue("3385", it, "en") } else null

    private fun isDoiActive(): Boolean {
        val doiBehaviour =
            SpringContext.getBean(BehaviourService::class.java)?.get(catalogIdentifier, "plugin.ingrid.doi")
        return doiBehaviour?.active == true
    }

    val doi = if (isDoiActive()) data.publication?.doi else null
    val generalResourceType =
        if (isDoiActive()) data.publication?.generalResourceType?.let { codelists.getValue("3390", it, "en") } else null
    val resourceType =
        if (isDoiActive()) data.publication?.resourceType?.let { codelists.getValue("3386", it, "en") } else null

    val references = data.references ?: emptyList()
    private val externalReferences: List<ServiceUrl> by lazy {
        references.filter { it.uuidRef.isNullOrEmpty() }.mapNotNull {
            // if type not in codelist, use "information" #6017
            val functionValue = codelists.getValue("2000", KeyValue(it.type.key), "iso", true) ?: "information"
            val applicationProfile = codelists.getValue(fieldToCodelist.referenceFileFormat, it.urlDataType, "de")
            val attachedField = if (it.type.key == null) {
                null
            } else {
                val attachedToFieldText = codelists.getValue("2000", it.type) ?: ""
                AttachedField(
                    "2000",
                    it.type.key ?: throw ServerException.withReason("Unknown reference type-key: ${it.type}"),
                    attachedToFieldText,
                )
            }
            ServiceUrl(
                it.title,
                it.url?.let { url -> transformUrl(url) ?: return@mapNotNull null } ?: "",
                it.explanation,
                attachedField,
                applicationProfile,
                functionValue,
            )
        }
    }
    val referencesWithUuidRefs: List<Reference> by lazy {
        references
            .filter { !it.uuidRef.isNullOrEmpty() }
            .map { applyRefInfos(it) }
    }

    fun getAllReferences(): List<Reference> = references + mapTopReferences(graphicOverviews)

    private fun mapTopReferences(list: List<GraphicOverview>): List<Reference> = generateBrowseGraphics(list, doc.uuid)
        .map {
            Reference(
                it.description ?: "",
                KeyValue(null, "graphicOverview"),
                null,
                it.uri,
                null,
                null,
                referenceType = "url",
            )
        }

    val fileReferenceTransferOptions: List<FileReferenceTransferOption> by lazy {
        val fileReferences = data.fileReferences ?: emptyList()
        fileReferences.map {
            FileReferenceTransferOption(
                link = it.link,
                title = it.title,
                description = it.description,
                applicationProfile = codelists.getValue(fieldToCodelist.referenceFileFormat, it.format, "de"),
                format = it.format,
                url = getDownloadLink(model.uuid, it.link.uri),
            )
        }
    }

    val ogcLandingPage: String by lazy {
        val operationWithLandingPage = data.service.operations?.firstOrNull({ it.name?.value == "LandingPage" })
        operationWithLandingPage?.methodCall
            ?: throw ServerException.withReason("Operations do not contain OGC API-Feature LandingPage URL.")
    }

    fun hasOgcServiceVersion(): Boolean {
        val ogcApiFeatureCodelistId = "4"
        return (data.service.version ?: emptyList()).any({ it.key == ogcApiFeatureCodelistId })
    }

    private fun applyRefInfos(it: Reference): Reference {
        val refClass =
            addressExporter.getLastPublishedDocument(
                it.uuidRef ?: throw ServerException.withReason("UUID of a reference is NULL"),
            )
                ?: return it
        it.uuidRefClass = mapDocumentType(refClass.type)
        val service = refClass.data.get("service")
        it.uuidRefVersion = getVersion(
            createKeyValueFromJsonNode(service?.get("version")?.firstOrNull()),
            service?.getString("type.key"),
        ) ?: ""
        it.uuidRefServiceType = createKeyValueFromJsonNode(service?.get("type"))
        return it
    }

    val getCoupledServicesForGeodataset = getIncomingReferencesProxy(true).filter { it.refType.key == "3600" }
    val referencesWithCoupledServicesAndFileReferences: List<Reference> by lazy {
        references.mapNotNull {
            it.urlDataType =
                KeyValue(codelists.getValue(fieldToCodelist.referenceFileFormat, it.urlDataType, "de"), null)
            it.url = it.url?.let { url -> transformUrl(url) ?: return@mapNotNull null }
            it
        } +
            getCoupledServiceCapabilitiesUrls().mapNotNull {
                Reference(
                    it.name,
                    KeyValue(null, null),
                    it.description,
                    transformUrl(it.url) ?: return@mapNotNull null,
                    null,
                    null,
                )
            } +
            fileReferenceTransferOptions.mapNotNull {
                val url = transformUrl(it.url) ?: return@mapNotNull null
                Reference(
                    it.title ?: url,
                    KeyValue("9990", null),
                    it.description,
                    url,
                    null,
                    KeyValue(it.applicationProfile, null),
                )
            }
    }

    // information system
    val serviceUrls = data.serviceUrls?.map {
        it.attachedToField = AttachedField("2000", "5066", "Link to Service")
        it.functionValue = "information"
        it
    } ?: emptyList()

    // systemEnvironment for GeoService does not exist and will be added to description! (#3462)
    open val systemEnvironment = data.systemEnvironment

    open fun getServiceUrlsAndCoupledServiceAndAtomAndExternalRefs(): List<ServiceUrl> = externalReferences + serviceUrls + getCoupledServiceUrlsOrGetCapabilitiesUrl() + getAtomAsServiceUrl()

    private fun getAtomAsServiceUrl(): List<ServiceUrl> = if (isAtomDownload) {
        listOf(
            ServiceUrl(
                "Get Download Service Metadata",
                atomDownloadURL ?: throw ServerException.withReason("Atom Download URL is NULL"),
                null,
                isIdfResource = false,
                functionValue = "information",
            ),
        )
    } else {
        emptyList()
    }

    @Suppress("DEPRECATION") // use of parentIdentifier only allowed here
    open fun getParentIdentifier(): String? = data.parentIdentifier
    val hierarchyParent: String? = data._parent

    var pointOfContact: List<AddressModelTransformer> = emptyList()
    var orderInfoContact: List<AddressModelTransformer>
    fun getPointOfContactWithEmail() = pointOfContact.filter { addressHasEmail(it) }
    fun getPointOfContactWithoutEmail() = pointOfContact.filter { addressHasEmail(it).not() }
    fun getAddressesToUuids() = getAllAddresses().flatMap { model ->
        model.getSubordinatedParties().map { it.uuid }
    }

    fun getAllAddresses(): List<AddressModelTransformer> = contacts + pointOfContact

    var contact: AddressModelTransformer?
    var contacts: List<AddressModelTransformer>

    fun formatDate(formatter: SimpleDateFormat, date: OffsetDateTime?): String = if (date == null) "" else formatter.format(Date.from(date.toInstant()))

    init {
        this.catalog = catalogService.getCatalogById(catalogIdentifier)
        this.namespace =
            if (catalog.settings.config.namespace.isNullOrEmpty()) "https://registry.gdi-de.org/id/$catalogIdentifier/" else catalog.settings.config.namespace!!
        this.citationURL = addNamespaceIfNeeded((model.data.identifier ?: "").ifEmpty { model.uuid })
        // only put/generate a resource identifier for class Geoinformation/Karte (Class 1) (INGRID32-184)
        this.resourceIdentifier =
            if (this.documentTypeId == InGridDocType.InGridGeoDataset.typeId) this.citationURL else null

        pointOfContact =
            data.pointOfContact?.filter { addressIsPointContactMD(it).not() && hasKnownAddressType(it) }
                ?.filter { it.type?.key != "5" } // Distributor has its own place in ISO
                ?.mapNotNull { addressExporter.toAddressModelTransformer(it) } ?: emptyList()
        contacts = data.pointOfContact?.filter { addressIsPointContactMD(it) && hasKnownAddressType(it) }
            ?.mapNotNull { addressExporter.toAddressModelTransformer(it) } ?: emptyList()
        // TODO: gmd:contact [1..*] is not supported everywhere yet only [1..1]
        contact = contacts.firstOrNull()

        orderInfoContact =
            data.pointOfContact?.filter { addressIsDistributor(it) }
                ?.mapNotNull { addressExporter.toAddressModelTransformer(it) }
                ?: emptyList()

        atomDownloadURL = (catalog.settings.config.atomDownloadUrl ?: "") + model.uuid

        operations = data.service.operations?.map {
            DisplayOperation(
                getOperationName(it.name),
                it.description,
                it.methodCall,
            )
        } ?: emptyList()
    }

    open fun addNamespaceIfNeeded(identifier: String): String = // if identifier is a URI, don't add namespace
        if (identifier.contains("://")) {
            identifier
        } else {
            namespace.suffixIfNot("/") + identifier
        }

    private fun getCoupledCrossReferences() = model.data.service.coupledResources?.filter { !it.isExternalRef }
        ?.mapNotNull {
            getCrossReference(
                it.uuid ?: throw ServerException.withReason("Coupled resource UUID is NULL"),
                KeyValue("3600", null),
            )
        } ?: emptyList()

    private fun getReferencedCrossReferences() = model.data.references?.filter { !it.uuidRef.isNullOrEmpty() }
        ?.mapNotNull {
            getCrossReference(
                it.uuidRef ?: throw ServerException.withReason("UUID of reference is NULL"),
                it.type,
            )
        }
        ?: emptyList()

    open fun getCrossReferences() = getCoupledCrossReferences() + getReferencedCrossReferences() + getIncomingReferencesProxy(true)

    private fun getCoupledServiceUrlsOrGetCapabilitiesUrl() = getCoupledServiceCapabilitiesUrls() + getGetCapabilitiesUrl() + getExternalCoupledResources()

    fun getSubordinateReferences() = getIncomingReferencesProxy().filter { it.isSubordinate }

    private fun getCoupledServiceCapabilitiesUrls(): List<ServiceUrl> {
        if (model.type != "InGridGeoDataset") return emptyList()

        return getIncomingReferencesProxy(true)
            .filter { it.objectType == "3" && it.serviceOperation == "GetCapabilities" }
            .map {
                ServiceUrl(
                    "Dienst \"${it.objectName}\" (GetCapabilities)",
                    it.serviceUrl ?: throw ServerException.withReason("Service URL is NULL"),
                    null,
                    serviceType = it.serviceType,
                    serviceversion = it.serviceVersion,
                )
            }
    }

    private fun getGetCapabilitiesUrl(): List<ServiceUrl> = model.data.service.operations
        ?.filter { isCapabilitiesEntry(it) }
        ?.map {
            ServiceUrl(
                "Dienst \"${model.title}\" (GetCapabilities)",
                it.methodCall ?: throw ServerException.withReason("Operation URL is NULL"),
                it.description,
                serviceType = getServiceType(data.service.type),
                serviceversion = getVersion(
                    data.service.version?.firstOrNull(),
                    data.service.type?.key,
                ),
                functionValue = "information",
            )
        }
        ?: emptyList()

    private fun getExternalCoupledResources(): List<ServiceUrl> = model.data.service.coupledResources
        ?.filter { it.isExternalRef }
        ?.map {
            ServiceUrl(
                it.title ?: "",
                it.url ?: throw ServerException.withReason("External coupled resource URL is NULL"),
                null,
                applicationProfile = "coupled",
                // = "Gekoppelte Daten"/"Coupled Data"
                attachedToField = AttachedField("2000", "3600", codelists.getValue("2000", KeyValue("3600", null))!!),
            )
        } ?: emptyList()

    private fun getIncomingReferencesProxy(excludeSubordinate: Boolean = false): List<CrossReference> {
        if (incomingReferencesCache == null) {
            incomingReferencesCache = getIncomingReferences()
        }

        return if (excludeSubordinate) {
            incomingReferencesCache!!.filter { !it.isSubordinate }
        } else {
            incomingReferencesCache ?: emptyList()
        }
    }

    private fun getSuperiorReferenceProxy(): SuperiorReference? {
        if (superiorReferenceCache == null) {
            superiorReferenceCache = getSuperiorReference()
        }

        return superiorReferenceCache
    }

    private fun getSuperiorReference(): SuperiorReference? {
        val uuid = getParentIdentifier()
        if (uuid.isNullOrEmpty()) return null

        val doc = addressExporter.getLastPublishedDocument(uuid) ?: return null

        val firstGraphicJson = doc.data.get("graphicOverviews")?.get(0)
        val graphicOverviews = listOfNotNull(convertToGraphicOverview(firstGraphicJson))
        val graphicUri = generateBrowseGraphics(graphicOverviews, uuid).firstOrNull()?.uri

        return SuperiorReference(
            uuid = uuid,
            objectName = doc.title ?: "???",
            objectType = mapDocumentType(doc.type),
            description = doc.data.getString("description"),
            graphicOverviewUri = graphicUri,
        )
    }

    fun getParentIdentifierReference(): SuperiorReference? = getSuperiorReferenceProxy()

    open fun getCrossReference(
        uuid: String,
        type: KeyValue?,
        direction: String = "OUT",
        ignoreNotFound: Boolean = true,
    ): CrossReference? {
        val refTrans = addressExporter.getLastPublishedDocument(uuid)
            ?: if (ignoreNotFound) {
                return null
            } else {
                throw ServerException.withReason("Could not find published reference of coupled resource '$uuid'.")
            }
        val service: JsonNode? = refTrans.data.get("service")

        val refType = type // type is null only for incoming references and parents
            ?: getRefTypeFromIncomingReference(refTrans.data)
            ?: KeyValue(null, null)
        // if no RefType is set or found assume Reference is a subordinate (child) dataset
        val isSubordinate = refType == KeyValue(null, null)

        val firstOperation =
            service?.get("operations")?.find { it.getString("name.key") == "1" } ?: service?.get("operations")?.get(0)
        return CrossReference(
            direction = direction,
            uuid = uuid,
            objectName = refTrans.title ?: throw ServerException.withReason("Title of referenced dataset is NULL"),
            objectType = mapDocumentType(refTrans.type),
            refType = refType,
            description = refTrans.data.getString("description"),
            graphicOverview = generateBrowseGraphics(
                listOfNotNull(convertToGraphicOverview(refTrans.data.get("graphicOverviews")?.get(0))),
                uuid,
            ).firstOrNull()?.uri,
            serviceType = getServiceType(createKeyValueFromJsonNode(service?.get("type"))),
            serviceOperation =
            getOperationName(createKeyValueFromJsonNode(firstOperation?.get("name"))),
            serviceUrl = service?.get("operations")?.find { isCapabilitiesEntry(it) }?.getString("methodCall"),
            serviceVersion = getVersion(
                createKeyValueFromJsonNode(service?.get("version")?.firstOrNull()),
                service?.getString("type.key"),
            ),
            hasAccessConstraints = service?.getBoolean("hasAccessConstraints") ?: false,
            isSubordinate = isSubordinate,
        )
    }

    private fun getRefTypeFromIncomingReference(data: JsonNode): KeyValue? {
        val asCoupledResource = data.get("service")?.get("coupledResources")
            ?.filter { !it.get("isExternalRef").asBoolean() }
            ?.find { it.get("uuid").asString() == this.model.uuid }

        if (asCoupledResource != null) return KeyValue("3600", null)

        val asReference = data.get("references")
            ?.find { it.getString("uuidRef") == this.model.uuid }

        return if (asReference != null) {
            createKeyValueFromJsonNode(asReference.get("type"))
        } else {
            null
        }
    }

    private fun createKeyValueFromJsonNode(json: JsonNode?): KeyValue? {
        if (json?.get("key")?.isNull == true && json.get("value")?.isNull!!) return null

        return KeyValue(json?.getString("key"), json?.getString("value"))
    }

    private fun createSimpleKeyValueFromJsonNode(json: JsonNode?): KeyValue? {
        if (json?.get("key")?.isNull == true && json.get("value")?.isNull!!) return null

        return KeyValue(json?.getString("key"), json?.getString("value"))
    }

    private fun convertToGraphicOverview(json: JsonNode?): GraphicOverview? {
        if (json == null || json.isNull) return null

        return GraphicOverview(
            FileName(
                json.getBoolean("fileName.asLink")
                    ?: throw ServerException.withReason("Preview image 'asLink'-property is NULL"),
                json.getString("fileName.value")
                    ?: throw ServerException.withReason("Preview image 'value'-property is NULL"),
                json.getString("fileName.uri")?.let { transformUrl(it) ?: return null }
                    ?: throw ServerException.withReason("Preview image 'uri'-property is NULL"),
                json.getDouble("fileName.sizeInBytes"),
            ),
            json.getString("fieldDescription"),
        )
    }

    private fun getIncomingReferences(): List<CrossReference> {
        val doc = addressExporter.getLastPublishedDocument(model.uuid)
        return documentService.getIncomingReferenceUUIDs(
            doc,
            catalogIdentifier,
            IngridIncomingReferenceOptions(docStateFilter = DocStateFilter.ONLY_PUBLISHED),
        ).mapNotNull {
            getCrossReference(it, null, "IN")
        }
    }

    fun getLastPublishedDocument(uuid: String): Document? {
        if (cache.documents.containsKey(uuid)) return cache.documents[uuid]
        return try {
            documentService.getLastPublishedDocument(catalogIdentifier, uuid, forExport = true)
                .also { cache.documents[uuid] = it }
        } catch (_: Exception) {
            log.warn("Could not get last published document: $uuid")
            null
        }
    }

    private fun addressIsPointContactMD(it: AddressRefModel) = codelists.getValue("505", it.type, "iso", true).equals("pointOfContactMd")

    private fun addressHasEmail(it: AddressModelTransformer) = it.emails.isNotEmpty()

    private fun addressIsDistributor(it: AddressRefModel) = codelists.getValue("505", it.type, "iso", true).equals("distributor")

    private fun hasKnownAddressType(it: AddressRefModel): Boolean = codelists.getValue("505", it.type, "iso", true) != null

    fun hasDistributionInfo(): Boolean = digitalTransferOptions.isNotEmpty() ||
        distributionFormats.isNotEmpty() ||
        hasDistributorInfo() ||
        orderInfoContact.isNotEmpty() ||
        !data.references.isNullOrEmpty() ||
        !data.fileReferences.isNullOrEmpty() ||
        isAtomDownload ||
        hasOgcServiceVersion() ||
        // TODO Refactor after usage clarification #6322
        // || serviceUrls.isNotEmpty()
        // || getCoupledServiceUrls().isNotEmpty()
        getServiceUrlsAndCoupledServiceAndAtomAndExternalRefs().isNotEmpty()

    fun hasDistributorInfo(): Boolean = data.orderInfo?.isNotEmpty() == true || data.fees?.isNotEmpty() == true

    open val linkToVerticalCRS = false
    fun hasCompleteVerticalExtent(): Boolean = data.spatial.verticalExtent?.let {
        it.spatialSystem != null && it.minimumValue != null && it.maximumValue != null && (it.unitOfMeasure != null || linkToVerticalCRS)
    } ?: false

    private fun isCapabilitiesEntry(entry: JsonNode): Boolean = entry.getString("name.key") == "1" || entry.getString("name.value") == "GetCapabilities"

    private fun isCapabilitiesEntry(op: Operation): Boolean = op.name?.key == "1" || op.name?.value == "GetCapabilities"

    open val mapLinkUrl: String? = null

    fun getSortHash(): String = DigestUtils.sha1Hex(model.title)

    fun isHvd(): Boolean = data.properties?.isHvd ?: false

    open fun hasAccessConstraints(): Boolean = data.service.hasAccessConstraintsOrFalse()

    fun mapConformanceResultTitle(result: ConformanceResult): String? = when (result.isInspire) {
        true -> if (codelists.catalogLanguage == "en") {
            codelists.getValue("6005", result.specification, "en")
        } else {
            codelists.getValue("6005", result.specification, "iso", true) ?: codelists.getValue(
                "6005",
                result.specification,
                "de",
            )
        }

        else -> codelists.getCatalogCodelistValue("6006", result.specification)
    }

    open val extraContent: String = ""

    open fun transformUrl(url: String?): String? = url

    private fun convertToGeometryContext(item: JsonNode): GeometryContext {
        val featureType = mapGeometryContextFeatureType(item.getStringOrEmpty("featureType.key"))
        return GeometryContext(
            item.getStringOrEmpty("geometryType"),
            item.getStringOrEmpty("name"),
            featureType,
            if (featureType == "OtherFeature") "OtherFeatureAttribute" else "RegularFeatureAttribute",
            if (featureType == "OtherFeature") "attributeContent" else "attributeCode",
            item.getStringOrEmpty("dataType"),
            item.getStringOrEmpty("description"),
            item.get("attributes")?.values()?.map {
                GeometryContextAttribute(it.getStringOrEmpty("key"), it.getStringOrEmpty("value"))
            } ?: emptyList(),
            item.getDouble("min"),
            item.getDouble("max"),
            item.getString("unit"),
        )
    }

    private fun mapGeometryContextFeatureType(type: String): String = when (type) {
        "nominal" -> "NominalFeature"
        "ordinal" -> "OrdinalFeature"
        "scalar" -> "ScalarFeature"
        "other" -> "OtherFeature"
        else -> "OtherFeature"
    }

    fun getValueFromCodelistData(codelistId: String, key: String?, field: String): String? {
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

    fun renderKeyValue(keyValue: KeyValue?): String {
        if (keyValue == null) return "null"

        return """{
            "key": "${keyValue.key}",
            "value": "${keyValue.value}"
        }
        """.trimMargin()
    }

    fun getConformancePass(conf: ConformanceResult): String = when (conf.pass.key) {
        "1" -> "conformant"
        "2" -> "not-conformant"
        "3" -> "not-evaluated"
        else -> "unknown"
    }

    fun getAllLicenses(): List<License> {
        val accessConstraintItems =
            data.resource?.accessConstraints?.map { LicenseItem(it.key, it.value) }?.ifEmpty { null }
        val useConstraintItems =
            data.resource?.useConstraints?.map { LicenseItem(it.title?.key, it.title?.value, it.source) }
                ?.ifEmpty { null }
        val useLimitationItem = data.resource?.useLimitation?.let { LicenseItem(null, it) }
        return listOfNotNull(
            accessConstraintItems?.let { License("accessConstraints", accessConstraintItems) },
            useConstraintItems?.let { License("useConstraints", useConstraintItems) },
            useLimitationItem?.let { License("useLimitations", listOf(useLimitationItem)) },
        )
    }

    fun getPropertyTags(): List<String> {
        val properties = doc.data.get("properties")?.takeIf { it.isObject } ?: return emptyList()
        return properties.properties().mapNotNull { (key, value) ->
            when {
                value.isBoolean -> if (value.booleanValue()) key else null

                value.isString -> value.asString().takeIf { it.isNotBlank() }?.let { "$key:$it" }

                value.isObject -> {
                    val propertyValue = value.getString("key")?.takeIf { it.isNotBlank() }
                        ?: value.getString("value")?.takeIf { it.isNotBlank() }
                    propertyValue?.let { "$key:$it" }
                }

                else -> null
            }
        }.flatMap { tag ->
            if (tag.contains(":")) listOf(tag, tag.substringBefore(":")) else listOf(tag)
        }.distinct()
    }

    protected fun codelistRef(id: String?, key: String?): String? = if (id.isNullOrEmpty() || key.isNullOrEmpty()) null else "/codelist/$id/$key"

    private fun metadataLanguageIso6391(): String? {
        val language = metadataLanguage ?: return null
        val code = mapOf("ger" to "deu", "fre" to "fra", "cze" to "ces", "gre" to "ell", "dut" to "nld", "rum" to "ron", "slo" to "slk")[language] ?: language
        return Locale.getISOLanguages().firstOrNull { Locale.of(it).isO3Language == code } ?: language
    }

    open fun toLuceneDocument(
        catalog: Catalog,
        partner: String,
        provider: String,
    ): LuceneDocumentInGrid = LuceneDocumentInGrid(
        id = model.uuid,
        schema = "https://schema.ingrid-oss.eu/index/draft/index-ingrid.html",
        metadata = LuceneMetadata(
            dataType = "INGRID",
            created = formatDate(formatterISO, model._created),
            modified = formatDate(formatterISO, model._contentModified),
            issued = null,
            partner = partner,
            provider = provider,
            language = metadataLanguageIso6391(),
            datasource = LuceneDatasource(
                id = catalog.identifier,
                name = catalog.name,
            ),
        ),
        title = model.title,
        description = data.description,
        spatials = getSpatials().map { entry ->
            LuceneSpatial(
                name = entry.title,
                bbox = entry.bbox?.let { listOf(it.lon1, it.lat1, it.lon2, it.lat2) },
                wkt = entry.wkt,
                toponym = entry.toponym?.let { listOf(it) },
                administrative = entry.administrativeArea?.let { LuceneAdministrative(it) },
                geometry = entry.geoJson,
            )
        },
        temporal = LuceneTemporal(
            dataTemporal = getTemporal().map { entry ->
                LuceneDataTemporal(
                    dateType = entry.type.type,
                    date = entry.date?.let { formatDate(formatterUTC, it) },
                    dateText = entry.dateText,
                    dateRange = entry.dateRange?.let { range ->
                        LuceneDateRange(
                            start = range.start?.let { formatDate(formatterUTC, it) },
                            end = range.end?.let { formatDate(formatterUTC, it) },
                        )
                    },
                )
            },
            data = data.temporal.data?.let { temporalData ->
                LuceneTemporalData(
                    type = temporalData.type,
                    date = temporalData.resourceDate?.let { formatDate(formatterUTC, it) },
                    dateRange = temporalData.resourceRange?.let { range ->
                        LuceneDateRange(
                            start = range.start?.let { formatDate(formatterUTC, it) },
                            end = range.end?.let { formatDate(formatterUTC, it) },
                        )
                    },
                    intervalFrom = temporalData.intervalFrom,
                    intervalTo = temporalData.intervalTo,
                )
            },
            status = codelists.getValue("523", data.temporal.status),
            statusRefUri = codelistRef("523", data.temporal.status?.key),
            maintenanceFrequency = codelists.getValue("518", data.maintenanceInformation?.maintenanceAndUpdateFrequency),
            maintenanceFrequencyRefUri = codelistRef("518", data.maintenanceInformation?.maintenanceAndUpdateFrequency?.key),
            maintenanceNote = maintenanceNote,
            userDefinedMaintenanceFrequencyInSec = getUserDefinedMaintenanceFrequencyInSec(),
        ),
        keywords = getAllKeywords().flatMap { category ->
            category.keywords.map { keyword ->
                LuceneKeyword(
                    term = keyword.label,
                    id = keyword.id,
                    source = category.type,
                )
            }
        },
        references = getAllReferences().map { ref ->
            LuceneReference(
                url = ref.url,
                type = codelists.getValue("2000", ref.type) ?: ref.type.value,
                typeRefUri = codelistRef("2000", ref.type.key),
                contentType = codelists.getValue(fieldToCodelist.referenceFileFormat, ref.urlDataType),
                title = ref.title,
                explanation = ref.explanation,
            )
        },
        sortUuid = "",
        tags = getPropertyTags(),
        contacts = getAllAddresses().map { contact ->
            LuceneContact(
                id = contact.uuid,
                role = codelists.getValue("505", contact.relationType),
                name = contact.title,
                communications = contact.allCommunications.map {
                    LuceneCommunication(type = contact.mapCommunicationType(it.key), value = it.value)
                },
                street = contact.street,
                code = contact.zipCode,
                pocode = contact.zipPoBox,
                locality = contact.city,
                country = contact.countryIso3166,
                administrativeArea = contact.administrativeArea,
            )
        },
        exports = emptyMap(),
        ingrid = LuceneIngrid(
            documentType = model.type,
            alternateTitle = alternateTitle,
            licenses = getAllLicenses().map { lic ->
                LuceneLicense(
                    type = lic.type,
                    items = lic.items.map { item ->
                        LuceneLicenseItem(
                            name = when (lic.type) {
                                "accessConstraints" -> codelists.getValue("6010", KeyValue(item.key, item.value))
                                "useConstraints" -> codelists.getValue("6500", KeyValue(item.key, item.value))
                                else -> item.value
                            } ?: item.value ?: item.key,
                            nameRefUri = codelistRef(
                                when (lic.type) {
                                    "accessConstraints" -> "6010"
                                    "useConstraints" -> "6500"
                                    else -> null
                                },
                                item.key,
                            ),
                            source = item.source,
                        )
                    },
                )
            },
            parentIdentifier = getParentIdentifier(),
            specificUsage = specificUsage,
            purpose = purpose,
            conformanceResult = data.conformanceResult?.map { conf ->
                LuceneConformanceResult(
                    pass = getConformancePass(conf),
                    specification = mapConformanceResultTitle(conf),
                    specificationRefUri = codelistRef(if (conf.isInspire == true) "6005" else "6006", conf.specification?.key),
                    publicationDate = conf.publicationDate,
                    explanation = conf.explanation,
                )
            } ?: emptyList(),
            orderInfo = data.orderInfo,
            distribution = distributionFormats.takeIf { it.isNotEmpty() }?.let { formats ->
                LuceneDistribution(
                    formats.map { format ->
                        LuceneDistributionFormat(
                            name = format.name?.let { codelists.getValue("1320", it) ?: it.value },
                            nameRefUri = codelistRef("1320", format.name?.key),
                            version = format.version,
                            compression = format.compression,
                            specification = format.specification,
                        )
                    },
                )
            },
            digitalTransferOptions = digitalTransferOptions.map { option ->
                val transferSize = option.transferSize?.value?.takeIf { it.isNotBlank() }?.let { value ->
                    (value.toLongOrNull() ?: value.toDoubleOrNull())?.let { parsedValue ->
                        LuceneTransferSize(
                            value = parsedValue,
                            unit = option.transferSize.unit?.let { it.value ?: it.key },
                            unitRefUri = null,
                        )
                    }
                }

                LuceneDigitalTransferOption(
                    name = codelists.getValue("520", option.name),
                    transferSize = transferSize,
                    mediumNote = option.mediumNote,
                )
            },
            crossReferences = getCrossReferences().map {
                LuceneCrossReference(
                    uuid = it.uuid,
                    name = it.objectName,
                    documentType = it.objectType,
                    description = it.description,
                    referenceType = it.refType.value,
                    direction = it.direction,
                )
            },
            spatial = LuceneIngridSpatial(
                description = data.spatial.description,
                verticalExtent = data.spatial.verticalExtent?.let {
                    LuceneVerticalExtent(
                        minimum = it.minimumValue?.toDouble(),
                        maximum = it.maximumValue?.toDouble(),
                        unit = codelists.getValue("102", it.unitOfMeasure),
                        unitRefUri = codelistRef("102", it.unitOfMeasure?.key),
                        vdatum = codelists.getValue("101", it.spatialSystem),
                        vdatumRefUri = codelistRef("101", it.spatialSystem?.key),
                    )
                },
            ),
            characterSet = codelists.getValue("510", data.metadata?.characterSet),
            characterSetRefUri = codelistRef("510", data.metadata?.characterSet?.key),
        ),
    )
}

data class License(val type: String, val items: List<LicenseItem>)

data class LicenseItem(val key: String?, val value: String?, val source: String? = null)

data class AccessConstraint(val codelistValues: List<String>, val otherConstraints: List<CharacterStringModel>)

enum class CoordinateType { Lat1, Lat2, Lon1, Lon2 }

/**
 * convert to values that used for displaying preview on portal
 * @param uri is either an external or internal url.
 */
data class BrowseGraphic(val uri: String, val description: String?)

data class DisplayOperation(
    val name: String?,
    val description: String?,
    val methodCall: String?,
)

data class OperatesOn(val uuidref: String?, val href: String?, val title: String?)

data class CrossReference(
    val direction: String,
    val uuid: String,
    val objectName: String,
    val objectType: String,
    val refType: KeyValue,
    val description: String?,
    val graphicOverview: String?,
    val serviceType: String? = null,
    val serviceOperation: String? = null,
    val serviceUrl: String? = null,
    val serviceVersion: String? = null,
    val hasAccessConstraints: Boolean = false,
    var mapUrl: String? = null,
    var isSubordinate: Boolean = false,
)

data class SuperiorReference(
    val uuid: String,
    val objectName: String,
    val objectType: String,
    val description: String?,
    val graphicOverviewUri: String?,
)

data class GeometryContext(
    val type: String,
    val name: String,
    val featureType: String,
    val featureTypeAttribute: String,
    val featureTypeAttributeContent: String,
    val dataType: String,
    val description: String,
    val attributes: List<GeometryContextAttribute>,
    val minValue: Number?,
    val maxValue: Number?,
    val unit: String?,
)

data class GeometryContextAttribute(
    val key: String,
    val value: String,
)

data class Spatial(
    val title: String?,
    val geoJson: String?,
    val bbox: SpatialModel.BoundingBoxModel?,
    val wkt: String?,
    val toponym: String?,
    val administrativeArea: String?,
) {
    fun getTitleWithArs(): String? {
        if (this.title != null && !this.administrativeArea.isNullOrEmpty()) {
            return "${this.title} (ARS: ${this.administrativeArea})"
        }
        return this.title
    }
}

data class TemporalItem(
    val type: TemporalItemType,
    val date: OffsetDateTime?,
    val dateRange: DateRange? = null,
    val dateText: String? = null,
)

data class DateRange(val start: OffsetDateTime?, val end: OffsetDateTime?)

enum class TemporalItemType(val type: String) {
    CREATED("created"),
    LAST_UPDATED("last_updated"),
    FIRST_PUBLISHED("first_published"),
}

data class TypedKeywordWrapper(
    val type: String,
    val keywords: List<Keyword>,
)
