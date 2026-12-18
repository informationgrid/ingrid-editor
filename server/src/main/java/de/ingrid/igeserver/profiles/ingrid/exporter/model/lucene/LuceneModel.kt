/*
 * ==================================================
 * Copyright (C) 2024-2026 wemove digital solutions GmbH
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
package de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonRawValue
import de.ingrid.igeserver.profiles.opendata.exporter.Distribution

@JsonInclude(JsonInclude.Include.NON_EMPTY)
open class LuceneDocument(
    open val id: String?,
    @JsonProperty("\$schema")
    open val schema: String = "https://schema.ingrid-oss.eu/index/draft/index-ingrid.html",
    open val metadata: LuceneMetadata,
    open val title: String?,
    open val description: String?,
    open val spatials: List<LuceneSpatial> = emptyList(),
    open val temporal: LuceneTemporal,
    open val keywords: List<LuceneKeyword> = emptyList(),
    open val references: List<LuceneReference> = emptyList(),
    @JsonProperty("sort_uuid")
    open val sortUuid: String = "",
    open val contacts: List<LuceneContact> = emptyList(),
    open val exports: Map<String, Any?> = emptyMap(),
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDocumentInGrid(
    override val id: String?,
    @JsonProperty("\$schema")
    override val schema: String = "https://schema.ingrid-oss.eu/index/draft/index-ingrid.html",
    override val metadata: LuceneMetadata,
    override val title: String?,
    override val description: String?,
    override val spatials: List<LuceneSpatial> = emptyList(),
    override val temporal: LuceneTemporal,
    override val keywords: List<LuceneKeyword> = emptyList(),
    override val references: List<LuceneReference> = emptyList(),
    @JsonProperty("sort_uuid")
    override val sortUuid: String = "",
    val tags: List<String> = emptyList(),
    override val contacts: List<LuceneContact> = emptyList(),
    override val exports: Map<String, Any?> = emptyMap(),
    val ingrid: LuceneIngrid,
) : LuceneDocument(
    id = id,
    schema = schema,
    metadata = metadata,
    title = title,
    description = description,
    spatials = spatials,
    temporal = temporal,
    keywords = keywords,
    references = references,
    sortUuid = sortUuid,
    contacts = contacts,
    exports = exports,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDocumentOpenData(
    override val id: String?,
    @JsonProperty("\$schema")
    override val schema: String = "https://schema.ingrid-oss.eu/index/draft/schema/index-opendata.json",
    override val metadata: LuceneMetadata,
    override val title: String?,
    override val description: String?,
    override val spatials: List<LuceneSpatial> = emptyList(),
    override val temporal: LuceneTemporal,
    override val keywords: List<LuceneKeyword> = emptyList(),
    override val references: List<LuceneReference> = emptyList(),
    @JsonProperty("sort_uuid")
    override val sortUuid: String = "",
    override val contacts: List<LuceneContact> = emptyList(),
    override val exports: MutableMap<String, Any?> = mutableMapOf(),
    val fulltext: List<String> = emptyList(),
    val opendata: LuceneOpenData? = null,
) : LuceneDocument(
    id = id,
    schema = schema,
    metadata = metadata,
    title = title,
    description = description,
    spatials = spatials,
    temporal = temporal,
    keywords = keywords,
    references = references,
    sortUuid = sortUuid,
    contacts = contacts,
    exports = exports,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDocumentAddress(
    val id: String?,
    @JsonProperty("\$schema")
    val schema: String = "https://schema.ingrid-oss.eu/index/draft/schema/index-ingrid-address.json",
    val metadata: LuceneMetadata,
    val title: String?,
    @JsonProperty("sort_uuid")
    val sortUuid: String = "",
    val contacts: List<LuceneAddressContact>,
    val address: LuceneAddress,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneAddressContact(
    val role: String = "self",
    val communications: List<LuceneCommunication> = emptyList(),
    val street: String? = null,
    val code: String? = null,
    val pocode: String? = null,
    val pobox: String? = null,
    val locality: String? = null,
    val country: String? = null,
    @JsonProperty("administrative_area")
    @JsonInclude(JsonInclude.Include.ALWAYS)
    val administrativeArea: String = "",
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneAddress(
    @JsonProperty("document_type")
    val documentType: String,
    @JsonProperty("position_name")
    val positionName: String? = null,
    @JsonProperty("hours_of_service")
    val hoursOfService: String? = null,
    @JsonProperty("cross_references")
    val crossReferences: List<LuceneCrossReference> = emptyList(),
    val salutation: String? = null,
    @JsonProperty("salutation_ref_uri")
    val salutationRefUri: String? = null,
    @JsonProperty("academic_title")
    val academicTitle: String? = null,
    @JsonProperty("academic_title_ref_uri")
    val academicTitleRefUri: String? = null,
    @JsonProperty("first_name")
    val firstName: String? = null,
    @JsonProperty("last_name")
    val lastName: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneOpenData(
    val distributions: List<Distribution> = emptyList(),
    @JsonProperty("landing_page")
    val landingPage: String? = null,
    @JsonProperty("parent_identifier")
    val parentIdentifier: String? = null,
    @JsonProperty("legal_basis")
    val legalBasis: String? = null,
    @JsonProperty("quality_process_uri")
    val qualityProcessURI: String? = null,
    @JsonProperty("political_geocoding_level_uri")
    val politicalGeocodingLevelURI: String? = null,
    val content: List<String> = emptyList(),
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneMetadata(
    @JsonProperty("data_type")
    val dataType: String = "INGRID",
    val created: String?,
    val modified: String?,
    val issued: String? = null,
    val partner: String?,
    val provider: String?,
    val language: Any?,
    val datasource: LuceneDatasource?,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDatasource(
    val id: String?,
    val name: String?,
    val type: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneSpatial(
    val name: String? = null,
    val bbox: List<Double>? = null,
    val wkt: String? = null,
    val toponym: List<String>? = null,
    val administrative: LuceneAdministrative? = null,
    /**
     * Supports raw GeoJSON string without re-escaping or double serialization.
     */
    @JsonRawValue
    val geometry: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneAdministrative(
    @JsonProperty("regional_key")
    val regionalKey: String?,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneTemporal(
    @JsonProperty("data_temporal")
    val dataTemporal: List<LuceneDataTemporal> = emptyList(),
    val data: LuceneTemporalData? = null,
    @JsonProperty("accrual_periodicity")
    val accrualPeriodicity: String? = null,
    @JsonProperty("accrual_periodicity_ref_uri")
    val accrualPeriodicityRefUri: String? = null,
    val status: String? = null,
    @JsonProperty("status_ref_uri")
    val statusRefUri: String? = null,
    @JsonProperty("maintenance_frequency")
    val maintenanceFrequency: String? = null,
    @JsonProperty("maintenance_frequency_ref_uri")
    val maintenanceFrequencyRefUri: String? = null,
    @JsonProperty("user_defined_maintenance_frequency_in_sec")
    val userDefinedMaintenanceFrequencyInSec: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDataTemporal(
    @JsonProperty("date_type")
    val dateType: String? = null,
    val date: String? = null,
    @JsonProperty("date_text")
    val dateText: String? = null,
    @JsonProperty("date_range")
    val dateRange: LuceneDateRange? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDateRange(
    val gte: String? = null,
    val lte: String? = null,
    val start: String? = null,
    val end: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneTemporalData(
    val type: String? = null,
    val date: String? = null,
    @JsonProperty("date_range")
    val dateRange: LuceneDateRange? = null,
    @JsonProperty("interval_from")
    val intervalFrom: String? = null,
    @JsonProperty("interval_to")
    val intervalTo: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneKeyword(
    val term: String?,
    val id: String?,
    val source: String?,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneContact(
    val id: String? = null,
    val role: String? = null,
    val name: String? = null,
    val communications: List<LuceneCommunication> = emptyList(),
    val street: String? = null,
    val code: String? = null,
    val pocode: String? = null,
    val locality: String? = null,
    val country: String? = null,
    @JsonProperty("administrative_area")
    val administrativeArea: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneCommunication(
    val type: String?,
    val value: String?,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneKeyValue(
    val key: String?,
    val value: String?,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDistribution(
    val format: List<LuceneDistributionFormat>,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDistributionFormat(
    val name: String?,
    @JsonProperty("name_ref_uri")
    val nameRefUri: String?,
    val version: String?,
    val compression: String?,
    val specification: String?,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDigitalTransferOption(
    val name: String?,
    val transferSize: LuceneTransferSize?,
    val mediumNote: String?,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneTransferSize(
    val value: Number?,
    val unit: String?,
    @JsonProperty("unit_ref_uri")
    val unitRefUri: String?,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneIngrid(
    @JsonProperty("document_type")
    val documentType: String,
    @JsonProperty("alternate_title")
    val alternateTitle: String? = null,
    val licenses: List<LuceneLicense> = emptyList(),
    @JsonProperty("parent_identifier")
    val parentIdentifier: String? = null,
    @JsonProperty("datasource_identifier")
    val datasourceIdentifier: String? = null,
    @JsonProperty("spatial_representation")
    val spatialRepresentation: SpatialRepresentation? = null,
    @JsonProperty("specific_usage")
    val specificUsage: String? = null,
    val purpose: String? = null,
    @JsonProperty("conformance_result")
    val conformanceResult: List<LuceneConformanceResult> = emptyList(),
    @JsonProperty("order_info")
    val orderInfo: String? = null,
    val distribution: LuceneDistribution? = null,
    val digitalTransferOptions: List<LuceneDigitalTransferOption> = emptyList(),
    @JsonProperty("data_quality")
    val dataQuality: LuceneDataQuality? = null,
    @JsonProperty("spatial_resolution_scale")
    val spatialResolutionScale: LuceneSpatialResolutionScale? = null,
    @JsonProperty("cross_references")
    val crossReferences: List<LuceneCrossReference> = emptyList(),
    val lineage: LuceneLineage? = null,
    @JsonProperty("process_step_description")
    val processStepDescription: List<String> = emptyList(),
    @JsonProperty("symbol_catalogue")
    val symbolCatalogue: List<LuceneCatalogueReference> = emptyList(),
    @JsonProperty("codelist_reference")
    val codelistReference: List<LuceneCatalogueReference> = emptyList(),
    @JsonProperty("attribute_description")
    val attributeDescription: List<String> = emptyList(),
    val spatial: LuceneIngridSpatial? = null,
    @JsonProperty("character_set")
    val characterSet: String? = null,
    @JsonProperty("character_set_ref_uri")
    val characterSetRefUri: String? = null,
    val service: LuceneService? = null,
    val publication: LucenePublication? = null,
    val project: LuceneProject? = null,
    @JsonProperty("database_collection")
    val databaseCollection: LuceneDatabaseCollection? = null,
    @JsonProperty("information_system")
    val informationSystem: LuceneInformationSystem? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneSpatialResolutionScale(
    val scale: Int? = null,
    @JsonProperty("resolution_ground")
    val resolutionGround: Double? = null,
    @JsonProperty("resolution_scan")
    val resolutionScan: Double? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneCrossReference(
    val uuid: String? = null,
    val name: String? = null,
    @JsonProperty("document_type")
    val documentType: String? = null,
    val description: String? = null,
    @JsonProperty("reference_type")
    val referenceType: String? = null,
    val direction: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneLineage(
    val statement: String? = null,
    val source: String? = null,
    @JsonProperty("process_step")
    val processStep: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneCatalogueReference(
    val title: String? = null,
    val date: String? = null,
    val version: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneIngridSpatial(
    val description: String? = null,
    @JsonProperty("vertical_extent")
    val verticalExtent: LuceneVerticalExtent? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneVerticalExtent(
    val minimum: Double? = null,
    val maximum: Double? = null,
    val unit: String? = null,
    @JsonProperty("unit_ref_uri")
    val unitRefUri: String? = null,
    val vdatum: String? = null,
    @JsonProperty("vdatum_ref_uri")
    val vdatumRefUri: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDataQuality(
    @JsonProperty("completeness_omission")
    val completenessOmission: Double? = null,
    @JsonProperty("positional_accuracy")
    val positionalAccuracy: LucenePositionalAccuracy? = null,
    val qualities: List<LuceneQuality> = emptyList(),
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LucenePositionalAccuracy(
    val horizontal: Double? = null,
    val vertical: Double? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneQuality(
    val type: String? = null,
    @JsonProperty("measure_type")
    val measureType: String? = null,
    @JsonProperty("measure_type_ref_uri")
    val measureTypeRefUri: String? = null,
    val value: Double? = null,
    val parameter: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneService(
    val type: String? = null,
    val classifications: List<String> = emptyList(),
    val versions: List<String> = emptyList(),
    val operations: List<LuceneServiceOperation> = emptyList(),
    @JsonProperty("environment_description")
    val environmentDescription: String? = null,
    @JsonProperty("service_history")
    val serviceHistory: String? = null,
    @JsonProperty("additional_information")
    val additionalInformation: String? = null,
    @JsonProperty("has_access_constraints")
    val hasAccessConstraints: Boolean? = null,
    val doi: LuceneDoi? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneServiceOperation(
    val name: String? = null,
    val description: String? = null,
    @JsonProperty("access_url")
    val accessUrl: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDoi(
    val identifier: String? = null,
    @JsonProperty("general_resource_type")
    val generalResourceType: String? = null,
    @JsonProperty("resource_type")
    val resourceType: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class SpatialRepresentation(
    val types: List<SpatialRepresentationType>,
    val vector: List<SpatialRepresentationVector> = emptyList(),
    val grid: SpatialRepresentationGrid? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class SpatialRepresentationGrid(
    val axes: List<SpatialRepresentationAxis> = emptyList(),
    @JsonProperty("available_parameters")
    val availableParameters: Boolean = false,
    @JsonProperty("number_dimensions")
    val numberDimensions: Int? = null,
    @JsonProperty("cell_geometry")
    val cellGeometry: String? = null,
    val rectified: SpatialRepresentationGridRectified? = null,
    val referenced: SpatialRepresentationGridReferenced? = null,
    @JsonProperty("cell_geometry_ref_uri")
    val cellGeometryRefUri: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class SpatialRepresentationGridRectified(
    @JsonProperty("checkpoint_availability")
    val checkPointAvailability: Boolean,
    @JsonProperty("checkpoint_description")
    val checkPointDescription: String?,
    @JsonProperty("corner_points")
    val cornerPoints: String?,
    @JsonProperty("point_in_pixel")
    val pointInPixel: String?,
    @JsonProperty("point_in_pixel_ref_uri")
    val pointInPixelRefUri: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class SpatialRepresentationGridReferenced(
    @JsonProperty("orientation_parameter_availability")
    val orientationParameterAvailability: Boolean,
    @JsonProperty("control_point_availability")
    val controlPointAvaliability: Boolean,
    val parameters: String?,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class SpatialRepresentationAxis(
    val label: String? = null,
    val number: Int? = null,
    val resolution: Double? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class SpatialRepresentationVector(
    val topology: String? = null,
    @JsonProperty("geometry_type")
    val geometryType: String? = null,
    val number: Int? = null,
)

enum class SpatialRepresentationType {
    @JsonProperty("text")
    TEXT,

    @JsonProperty("vector")
    VECTOR,

    @JsonProperty("tin")
    TIN,

    @JsonProperty("video")
    VIDEO,

    @JsonProperty("stereomodel")
    STEREOMODEL,

    @JsonProperty("grid")
    GRID,
}

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneReference(
    val url: String? = null,
    val type: String? = null,
    @JsonProperty("type_ref_uri")
    val typeRefUri: String? = null,
    @JsonProperty("content_type")
    val contentType: String? = null,
    val title: String? = null,
    val explanation: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneLicense(
    val type: String?,
    val items: List<LuceneLicenseItem> = emptyList(),
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneLicenseItem(
    val name: String?,
    @JsonProperty("name_ref_uri")
    val nameRefUri: String?,
    val source: String?,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneConformanceResult(
    val pass: String?,
    val specification: String?,
    @JsonProperty("specification_ref_uri")
    val specificationRefUri: String?,
    @JsonProperty("publication_date")
    val publicationDate: String?,
    val explanation: String?,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LucenePublication(
    val author: String? = null,
    val publisher: String? = null,
    @JsonProperty("published_in")
    val publishedIn: String? = null,
    @JsonProperty("place_of_publication")
    val placeOfPublication: String? = null,
    val volume: String? = null,
    val pages: String? = null,
    @JsonProperty("publication_date")
    val publicationDate: String? = null,
    val location: String? = null,
    val isbn: String? = null,
    @JsonProperty("publishing_house")
    val publishingHouse: String? = null,
    @JsonProperty("document_type")
    val documentType: String? = null,
    @JsonProperty("document_type_ref_uri")
    val documentTypeRefUri: String? = null,
    @JsonProperty("base_data_text")
    val baseDataText: String? = null,
    @JsonProperty("bibliographic_data")
    val bibliographicData: String? = null,
    val explanation: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneProject(
    val participants: String? = null,
    val manager: String? = null,
    val explanation: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDatabaseCollection(
    @JsonProperty("catalog_categories")
    val catalogCategories: List<LuceneCatalogCategory> = emptyList(),
    @JsonProperty("database_content")
    val databaseContent: List<LuceneDatabaseContent> = emptyList(),
    val method: String? = null,
    val explanation: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneCatalogCategory(
    val title: String? = null,
    val date: String? = null,
    val edition: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneDatabaseContent(
    val parameter: String? = null,
    @JsonProperty("more_info")
    val moreInfo: String? = null,
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneInformationSystem(
    @JsonProperty("service_type")
    val serviceType: String? = null,
    val version: List<String> = emptyList(),
    @JsonProperty("information_system")
    val informationSystem: String? = null,
    @JsonProperty("system_environment")
    val systemEnvironment: String? = null,
    val history: String? = null,
    @JsonProperty("basis_data")
    val basisData: String? = null,
    val explanation: String? = null,
    @JsonProperty("service_urls")
    val serviceUrls: List<LuceneServiceUrl> = emptyList(),
)

@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class LuceneServiceUrl(
    val name: String? = null,
    val url: String? = null,
    val explanation: String? = null,
)
