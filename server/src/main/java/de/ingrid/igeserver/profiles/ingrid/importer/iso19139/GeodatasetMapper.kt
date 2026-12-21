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
package de.ingrid.igeserver.profiles.ingrid.importer.iso19139

import de.ingrid.igeserver.ServerException
import de.ingrid.igeserver.exports.iso.AxisDimensionProperty
import de.ingrid.igeserver.exports.iso.CellGeometry
import de.ingrid.igeserver.exports.iso.DQReport
import de.ingrid.igeserver.exports.iso.DQReportElement
import de.ingrid.igeserver.exports.iso.FeatureAttribute
import de.ingrid.igeserver.exports.iso.GeometricFeature
import de.ingrid.igeserver.exports.iso.MDGeorectified
import de.ingrid.igeserver.exports.iso.MDGeoreferenceable
import de.ingrid.igeserver.exports.iso.MDGridSpatialRepresentation
import de.ingrid.igeserver.exports.iso.MDVectorSpatialRepresentation
import de.ingrid.igeserver.model.BoolFilter
import de.ingrid.igeserver.model.KeyValue
import de.ingrid.igeserver.model.ResearchQuery
import de.ingrid.igeserver.profiles.ingrid.iso639LanguageMapping
import de.ingrid.igeserver.utils.DateHelper
import org.apache.logging.log4j.kotlin.logger

open class GeodatasetMapper(isoData: IsoImportData) : GeneralMapper(isoData) {

    val log = logger()
    val identificationInfo = metadata.identificationInfo[0].dataIdentificationInfo

    fun getTopicCategories(): List<KeyValue> = identificationInfo?.topicCategory
        ?.mapNotNull { it.value }
        ?.mapNotNull { value ->
            val key = codeListService.getCodeListEntryId("527", value, "iso")
            key?.let { KeyValue(key, codeListService.getCodelistValue("527", key, catalogLanguage), "527") }
        } ?: emptyList()

    fun getCharacterSet(): KeyValue? {
        val value = identificationInfo?.characterSet?.get(0)?.code?.codeListValue
        val entryId = codeListService.getCodeListEntryId("510", value, "iso")
        if (entryId == null) {
            log.warn("Could not map CharacterSet: $value")
            return null
        }

        return KeyValue(entryId, codeListService.getCodelistValue("510", entryId, catalogLanguage), "510")
    }

    fun getLanguages(): List<String> = identificationInfo?.language
        ?.mapNotNull { it.code?.codeListValue }
        ?.map {
            iso639LanguageMapping[it]
                ?: throw ServerException.withReason("Could not map document language key: $it")
        }
        ?: emptyList()

    fun getFeatureTypes(): List<KeyValue> = metadata.contentInfo
        ?.flatMap {
            it.mdFeatureCatalogueDescription?.featureTypes
                ?.mapNotNull { it.value } ?: emptyList()
        }
        ?.map { KeyValue(null, it) } ?: emptyList()

    fun getSourceDescriptions(): List<LineageSourceDescription> = metadata.dataQualityInfo
        ?.flatMap { dqi ->
            dqi.dqDataQuality?.lineage?.liLinage?.source
                ?.map {
                    val identifier = it.liSource?.sourceCitation?.citation?.identifier?.getOrNull(0)?.mdIdentifier?.code?.value

                    fun getGeoDatasetUuid(): String? {
                        val idOfIdentifier = identifier?.substringAfterLast("/")
                        val response = isoData.researchService.query(
                            catalogId,
                            ResearchQuery(
                                null,
                                BoolFilter(
                                    "AND",
                                    listOf(
                                        "document_wrapper.type = 'InGridGeoDataset'",
                                        "deleted = 0",
                                        "state = 'PUBLISHED'",
                                        "data ->> 'identifier' IN ('$identifier', '$idOfIdentifier')",
                                    ),
                                    null,
                                    null,
                                    false,
                                ),
                            ),
                        )
                        return if (response.totalHits == 1) response.hits[0].uuid else null
                    }
                    val internalGeoDatasetUuid = getGeoDatasetUuid()

                    val dateType = it.liSource?.sourceCitation?.citation?.date?.getOrNull(0)?.date?.dateType?.code?.codeListValue?.let { value ->
                        val key = codeListService.getCodeListEntryId("502", value, "iso")
                        KeyValue(key, key?.let { codeListService.getCodelistValue("502", key, catalogLanguage) } ?: value, "502")
                    }
                    LineageSourceDescription(
                        value = it.liSource?.description?.value,
                        _date = it.liSource?.sourceCitation?.citation?.date?.getOrNull(0)?.date?.date?.getBestDate(),
                        dateType = dateType,
                        title = if (internalGeoDatasetUuid == null) it.liSource?.sourceCitation?.citation?.title?.value else null,
                        identifier = if (internalGeoDatasetUuid == null) identifier else null,
                        uuidRef = internalGeoDatasetUuid,
                        _type = if (internalGeoDatasetUuid == null) "freeDescription" else "internalDataOrigin",
                    )
                } ?: emptyList()
        }
        ?.map { it } ?: emptyList()

    fun getProcessStep(): List<KeyValue> = metadata.dataQualityInfo
        ?.flatMap { dqi ->
            dqi.dqDataQuality?.lineage?.liLinage?.processStep
                ?.mapNotNull { it.liProcessStep.description.value } ?: emptyList()
        }
        ?.map { KeyValue(null, it) } ?: emptyList()

    fun getCompletenessOmissionValue(): Number? = metadata.dataQualityInfo
        ?.flatMap {
            it.dqDataQuality?.report
                ?.mapNotNull { it.dqCompletenessOmission?.result?.dqQuantitativeResult?.value?.get(0)?.value }
                ?: emptyList()
        }
        ?.getOrNull(0)
        ?.value?.toDouble()

    fun getQualities(): List<Quality> = metadata.dataQualityInfo
        ?.flatMap { it.dqDataQuality?.report ?: emptyList() }
        ?.mapNotNull { mapQuality(it) } ?: emptyList()

    fun getVectorSpatialRepresentation(): List<VectorSpatialRepresentation> = metadata.spatialRepresentationInfo
        ?.mapNotNull { it.mdVectorSpatialRepresentation }
        ?.map { mapVectorSpatialRepreseantation(it) } ?: emptyList()

    private fun mapVectorSpatialRepreseantation(vector: MDVectorSpatialRepresentation): VectorSpatialRepresentation {
        val topologyLevelValue = vector.topologyLevel?.value?.codeListValue
        val entryIdTopologyLevel = codeListService.getCodeListEntryId("528", topologyLevelValue, "iso")
        val topologyLevelLangValue = entryIdTopologyLevel?.let { codeListService.getCodelistValue("528", entryIdTopologyLevel, catalogLanguage) } ?: topologyLevelValue
        val objectTypeValue = vector.geometricObjects?.get(0)?.value?.geometricObjectType?.value?.codeListValue
        val entryIdObjectType = codeListService.getCodeListEntryId("515", objectTypeValue, "iso")
        val objectTypeLangValue = entryIdObjectType?.let { codeListService.getCodelistValue("515", entryIdObjectType, catalogLanguage) } ?: objectTypeValue
        val objectCount = vector.geometricObjects?.get(0)?.value?.geometricObjectCount?.value

        return VectorSpatialRepresentation(KeyValue(entryIdTopologyLevel, objectTypeLangValue, "528"), KeyValue(entryIdObjectType, topologyLevelLangValue, "515"), objectCount)
    }

    fun getGridSpatialRepresentation(): GridSpatialRepresentation? {
        val isGeneral = metadata.spatialRepresentationInfo?.filter { it.mdGridSpatialRepresentation != null }
        val isGeoReferenced = metadata.spatialRepresentationInfo?.filter { it.mdGeoreferenceable != null }
        val isGeoRectified = metadata.spatialRepresentationInfo?.filter { it.mdGeorectified != null }

        return if (!isGeoReferenced.isNullOrEmpty()) {
            mapGeoReferencedRepresentation(isGeoReferenced[0].mdGeoreferenceable!!)
        } else if (!isGeoRectified.isNullOrEmpty()) {
            mapGeoRectifiedRepresentation(isGeoRectified[0].mdGeorectified!!)
        } else if (!isGeneral.isNullOrEmpty()) {
            mapGeneralRepresentation(isGeneral[0].mdGridSpatialRepresentation!!)
        } else {
            null
        }
    }

    private fun mapGeneralRepresentation(node: MDGridSpatialRepresentation): GridSpatialRepresentation = GridSpatialRepresentation(
        KeyValue("basis", "Geobasisraster"),
        getAxesDimProperties(node.axisDimensionProperties),
        node.transformationParameterAvailability.boolean?.value ?: false,
        node.numberOfDimensions?.value,
        getCellGeometryId(node.cellGeometry),
        null,
        null,
        null,
        null,
        null,
        null,
        null,
    )

    private fun mapGeoRectifiedRepresentation(node: MDGeorectified): GridSpatialRepresentation {
        val pointValue = node.pointInPixel.mdPixelOrientationCode
        val pointId = codeListService.getCodeListEntryId("2100", pointValue, "iso")
        return GridSpatialRepresentation(
            KeyValue("rectified", "Georektifiziertes Raster"),
            getAxesDimProperties(node.axisDimensionProperties),
            node.transformationParameterAvailability.boolean?.value ?: false,
            node.numberOfDimensions?.value,
            getCellGeometryId(node.cellGeometry),
            node.checkPointAvailability?.boolean?.value ?: false,
            node.checkPointDescription?.value,
            node.cornerPoints[0].point.coordinates ?: "",
            KeyValue(pointId, pointId?.let { codeListService.getCodelistValue("2100", pointId, catalogLanguage) } ?: pointValue, "2100"),
            null,
            null,
            null,
        )
    }

    private fun mapGeoReferencedRepresentation(node: MDGeoreferenceable): GridSpatialRepresentation = GridSpatialRepresentation(
        KeyValue("referenced", "Georeferenzierbares Raster"),
        getAxesDimProperties(node.axisDimensionProperties),
        node.transformationParameterAvailability.boolean?.value ?: false,
        node.numberOfDimensions?.value,
        getCellGeometryId(node.cellGeometry),
        null,
        null,
        null,
        null,
        node.controlPointAvailability.boolean?.value ?: false,
        node.orientationParameterAvailability.boolean?.value ?: false,
        node.georeferencedParameters.value?.value,
    )

    private fun getCellGeometryId(cellGeometry: CellGeometry): KeyValue {
        val value = cellGeometry.mdCellGeometryCode?.codeListValue
        val cellGeometryId = codeListService.getCodeListEntryId("509", value, "iso")
        return KeyValue(cellGeometryId, cellGeometryId?.let { codeListService.getCodelistValue("509", cellGeometryId, catalogLanguage) } ?: value, "509")
    }

    private fun getAxesDimProperties(properties: List<AxisDimensionProperty>?): List<AxesDimProperty> = properties?.map {
        val nameValue = it.mdDimension?.dimensionName?.mdDimensionNameTypeCode?.codeListValue
        val nameId = codeListService.getCodeListEntryId("514", nameValue, "iso")
        AxesDimProperty(
            KeyValue(nameId, nameId?.let { codeListService.getCodelistValue("514", nameId, catalogLanguage) } ?: nameValue, "514"),
            it.mdDimension?.dimensionSize?.value ?: 0,
            it.mdDimension?.resolution?.scale?.value ?: 0f,
        )
    } ?: emptyList()

    data class GridSpatialRepresentation(
        val type: KeyValue?,
        val axesDimensionProperties: List<AxesDimProperty>,
        val transformationParameterAvailability: Boolean,
        val numberOfDimensions: Int?,
        val cellGeometry: KeyValue?,
        val checkPointAvailability: Boolean?,
        val checkPointDescription: String?,
        val cornerPoints: String?,
        val pointInPixel: KeyValue?,
        val controlPointAvailability: Boolean?,
        val orientationParameterAvailability: Boolean?,
        val geoRefParameters: String?,
    )

    data class AxesDimProperty(
        val name: KeyValue?,
        val size: Int?,
        val resolution: Float,
    )

    fun getSubtype(): KeyValue? {
        val value = metadata.hierarchyLevel?.get(0)?.scopeCode?.codeListValue ?: return null
        return codeListService.getCodeListEntryId("525", value, "iso")
            ?.let { KeyValue(it, codeListService.getCodelistValue("525", it, catalogLanguage), "525") }
    }

    private fun mapQuality(report: DQReport): Quality? {
        val info =
            // if (report.dqTemporalValidity != null) QualityInfo("temporalValidity", "", report.dqTemporalValidity)
            if (report.dqTemporalConsistency != null) {
                QualityInfo(
                    "temporalConsistency",
                    "7120",
                    report.dqTemporalConsistency,
                )
            } else if (report.dqQuantitativeAttributeAccuracy != null) {
                QualityInfo(
                    "quantitativeAttributeAccuracy",
                    "7127",
                    report.dqQuantitativeAttributeAccuracy,
                )
            } else if (report.dqNonQuantitativeAttributeAccuracy != null) {
                QualityInfo(
                    "nonQuantitativeAttributeAccuracy",
                    "7126",
                    report.dqNonQuantitativeAttributeAccuracy,
                )
            } else if (report.dqThematicClassificationCorrectness != null) {
                QualityInfo(
                    "thematicClassificationCorrectness",
                    "7125",
                    report.dqThematicClassificationCorrectness,
                )
            } else if (report.dqRelativeInternalPositionalAccuracy != null) {
                QualityInfo(
                    "relativeInternalPositionalAccuracy",
                    "7128",
                    report.dqRelativeInternalPositionalAccuracy,
                )
            } else if (report.dqTopologicalConsistency != null) {
                QualityInfo(
                    "topologicalConsistency",
                    "7115",
                    report.dqTopologicalConsistency,
                )
            } else if (report.dqFormatConsistency != null) {
                QualityInfo(
                    "formatConsistency",
                    "7114",
                    report.dqFormatConsistency,
                )
            } else if (report.dqDomainConsistency != null) {
                QualityInfo(
                    "domainConsistency",
                    "7113",
                    report.dqDomainConsistency,
                )
            } else if (report.dqConceptualConsistency != null) {
                QualityInfo(
                    "conceptualConsistency",
                    "7112",
                    report.dqConceptualConsistency,
                )
            } else if (report.dqCompletenessCommission != null) {
                QualityInfo(
                    "completenessCommission",
                    "7109",
                    report.dqCompletenessCommission,
                )
            } else {
                return null
            }

        if (info.element.nameOfMeasure == null) return null

        val name = info.element.nameOfMeasure.map { it.value }.joinToString(";")
        val nameId = codeListService.getCodeListEntryId(info.codelist, name, "de")
        val nameKeyValue = KeyValue(nameId, name, info.codelist)
        val parameter = info.element.measureDescription?.value
        val value = info.element.result?.dqQuantitativeResult?.value?.getOrNull(0)?.value?.value?.toDouble()
        return Quality(info.type, nameKeyValue, value, parameter)
    }

    fun getLineageStatement(): String = metadata.dataQualityInfo
        ?.map { it.dqDataQuality?.lineage?.liLinage?.statement?.value }
        ?.getOrNull(0) ?: ""

    fun getMDIdentifier(): String = identificationInfo?.citation?.citation?.identifier
        ?.map { it.mdIdentifier?.code?.value?.trim() }
        ?.getOrNull(0) ?: ""

    fun getSpatialRepresentationTypes(): List<KeyValue> = identificationInfo?.spatialRepresentationType
        ?.map { it.code?.codeListValue }
        ?.mapNotNull { value ->
            val key = codeListService.getCodeListEntryId("526", value, "iso")
            key?.let { KeyValue(key, codeListService.getCodelistValue("526", key, catalogLanguage), "526") }
        } ?: emptyList()

    fun getResolutions(): List<Resolution> {
        val scales = identificationInfo?.spatialResolution
            ?.mapNotNull { it.mdResolution?.equivalentScale?.mdRepresentativeFraction?.denominator?.value }
        val groundResolutions = identificationInfo?.spatialResolution
            ?.filter { listOf("meter", "m").contains(it.mdResolution?.distance?.mdDistance?.uom) }
            ?.map { it.mdResolution?.distance?.mdDistance?.value }
        val scanResolutions = identificationInfo?.spatialResolution
            ?.filter { it.mdResolution?.distance?.mdDistance?.uom == "dpi" }
            ?.map { it.mdResolution?.distance?.mdDistance?.value }

        val maxItems = listOf(scales, groundResolutions, scanResolutions).maxOfOrNull { it?.size ?: 0 } ?: 0
        return (0 until maxItems).map {
            Resolution(
                scales?.getOrNull(it),
                groundResolutions?.getOrNull(it),
                scanResolutions?.getOrNull(it),
            )
        }
    }

    fun getPortrayalCatalogueInfo(): List<CatalogInfo> = metadata.portrayalCatalogueInfo
        ?.flatMap {
            it.mdPortrayalCatalogueInfo?.portrayalCatalogueCitation
                ?.map {
                    val titleValue = it.citation?.title?.value
                    val titleKey = codeListService.getCatalogCodelistKey(catalogId, "3555", titleValue!!)
                    val title = KeyValue(titleKey, titleValue, "3555")
                    CatalogInfo(
                        title,
                        it.citation.date?.getOrNull(0)?.date?.date?.dateTime,
                        it.citation.edition?.value,
                    )
                } ?: emptyList()
        } ?: emptyList()

    fun getFeatureCatalogueDescription(): List<CatalogInfo> = metadata.contentInfo
        ?.flatMap {
            it.mdFeatureCatalogueDescription?.featureCatalogueCitation
                ?.map {
                    val titleValue = it.citation?.title?.value
                    val titleKey = codeListService.getCatalogCodelistKey(catalogId, "3535", titleValue!!)
                    val title = KeyValue(titleKey, titleValue, "3535")
                    CatalogInfo(
                        title,
                        it.citation.date?.getOrNull(0)?.date?.date?.dateTime ?: it.citation.date?.getOrNull(0)?.date?.date?.date,
                        it.citation.edition?.value,
                    )
                } ?: emptyList()
        } ?: emptyList()

    fun getPositionalAccuracy(): PositionalAccuracy = PositionalAccuracy(
        getVerticalAbsoluteExternalPositionalAccuracy(),
        getHorizontalAbsoluteExternalPositionalAccuracy(),
        getGriddedDataPositionalAccuracy(),
    )

    fun getGeometryContexts(): List<GeometryContextInternal> = metadata.spatialRepresentationInfo
        ?.mapNotNull { it.mdGeometryContext }
        ?.map {
            val feature = it.geometricFeature?.nominalFeature ?: it.geometricFeature?.ordinalFeature ?: it.geometricFeature?.scalarFeature ?: it.geometricFeature?.otherFeature
            GeometryContextInternal(
                feature?.featureName?.value,
                it.geometryType?.value,
                feature?.featureDataType?.value,
                feature?.featureDescription?.value,
                mapGeometryContextFeatureType(it.geometricFeature),
                feature?.minValue?.value?.toDouble(),
                feature?.maxValue?.value?.toDouble(),
                feature?.units?.value,
                mapGeometryContextAttributes(feature?.featureAttributes?.featureAttributes?.attribute),
            )
        } ?: emptyList()

    fun getDatasetURI(): String? = metadata.dataSetURI?.value

    private fun mapGeometryContextAttributes(attributes: List<FeatureAttribute>?): List<KeyValue> = attributes?.map { attribute ->
        val item = attribute.RegularFeatureAttribute ?: attribute.OtherFeatureAttribute
        KeyValue(
            item?.attributeCode?.value ?: item?.attributeContent?.value,
            item?.attributeDescription?.value,
        )
    } ?: emptyList()

    private fun mapGeometryContextFeatureType(feature: GeometricFeature?): KeyValue? = when {
        feature?.nominalFeature != null -> KeyValue("nominal", "nominal")
        feature?.ordinalFeature != null -> KeyValue("ordinal", "ordinal")
        feature?.scalarFeature != null -> KeyValue("scalar", "skalar")
        feature?.otherFeature != null -> KeyValue("other", "sonstiges")
        else -> null
    }

    private fun getVerticalAbsoluteExternalPositionalAccuracy(): Double? = metadata.dataQualityInfo
        ?.flatMap {
            it.dqDataQuality?.report
                ?.filter { it.dqAbsoluteExternalPositionalAccuracy?.result?.dqQuantitativeResult?.valueUnit?.unitDefinition?.quantityType == "absolute external positional accuracy, vertical accuracy" }
                ?.map {
                    it.dqAbsoluteExternalPositionalAccuracy?.result?.dqQuantitativeResult?.value
                        ?.getOrNull(0)?.value
                } ?: emptyList()
        }
        ?.getOrNull(0)
        ?.value?.toDouble()
    private fun getHorizontalAbsoluteExternalPositionalAccuracy(): Double? = metadata.dataQualityInfo
        ?.flatMap {
            it.dqDataQuality?.report
                ?.filter { it.dqAbsoluteExternalPositionalAccuracy?.result?.dqQuantitativeResult?.valueUnit?.unitDefinition?.quantityType == "absolute external positional accuracy, geographic accuracy" }
                ?.map {
                    it.dqAbsoluteExternalPositionalAccuracy?.result?.dqQuantitativeResult?.value
                        ?.getOrNull(0)?.value
                } ?: emptyList()
        }
        ?.getOrNull(0)
        ?.value?.toDouble()
    private fun getGriddedDataPositionalAccuracy(): Double? = metadata.dataQualityInfo
        ?.flatMap {
            it.dqDataQuality?.report
                ?.mapNotNull {
                    it.dqGriddedDataPositionalAccuracy?.result?.dqQuantitativeResult?.value
                        ?.getOrNull(0)?.value
                } ?: emptyList()
        }
        ?.getOrNull(0)
        ?.value?.toDouble()
}

data class QualityInfo(
    val type: String,
    val codelist: String,
    val element: DQReportElement,
)

data class CatalogInfo(
    val title: KeyValue?,
    private val _date: String?,
    val edition: String?,
) {
    val date: String?
        get() = _date?.let { DateHelper.normalizeToUtc(it) }
}

data class Quality(
    val type: String,
    val measureType: KeyValue?,
    val value: Number?,
    val parameter: String?,
)

data class VectorSpatialRepresentation(
    val topologyLevel: KeyValue?,
    val objectType: KeyValue?,
    val objectCount: Number?,
)

data class PositionalAccuracy(
    val vertical: Double?,
    val horizontal: Double?,
    val griddedDataPositionalAccuracy: Double?,
)

data class GeometryContextInternal(
    val name: String?,
    val geometryType: String?,
    val dataType: String?,
    val description: String?,
    val featureType: KeyValue?,
    val min: Double?,
    val max: Double?,
    val unit: String?,
    val attributes: List<KeyValue>,
)

data class LineageSourceDescription(
    val _type: String,
    val value: String?,
    val title: String?,
    val identifier: String?,
    val _date: String?,
    val dateType: KeyValue?,
    val uuidRef: String?,
) {
    val date: String?
        get() = _date?.let { DateHelper.normalizeToUtc(it) }
}
