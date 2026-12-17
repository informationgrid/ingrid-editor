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
package de.ingrid.igeserver.exporter

import de.ingrid.igeserver.model.KeyValue
import de.ingrid.igeserver.persistence.model.document.DocStateFilter
import de.ingrid.igeserver.persistence.model.document.SimpleIncomingReferenceOptions
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Catalog
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Document
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.DocumentWrapper
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneAddress
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneAddressContact
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneCommunication
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneCrossReference
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDatasource
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneDocumentAddress
import de.ingrid.igeserver.profiles.ingrid.exporter.model.lucene.LuceneMetadata
import de.ingrid.igeserver.profiles.ingrid.getISO3166v1Alpha3FromNumericLanguageCode
import de.ingrid.igeserver.services.DocumentCategory
import de.ingrid.igeserver.services.DocumentData
import de.ingrid.igeserver.services.DocumentService
import de.ingrid.igeserver.utils.checkPublicationTags
import de.ingrid.igeserver.utils.getString
import de.ingrid.igeserver.utils.getStringOrEmpty
import de.ingrid.igeserver.utils.mapToKeyValue
import de.ingrid.mdek.upload.UploadConfig
import org.apache.commons.codec.digest.DigestUtils
import tools.jackson.databind.JsonNode
import tools.jackson.databind.node.ArrayNode
import java.text.SimpleDateFormat
import java.time.OffsetDateTime
import java.util.*

data class AddressTransformerConfig(
    val catalogIdentifier: String,
    val codelist: CodelistTransformer,
    val relationType: KeyValue?,
    val doc: Document,
    val documentService: DocumentService,
    val uploadConfig: UploadConfig?,
    val tags: List<String>,
)

open class AddressModelTransformer(
    val transformerConfig: AddressTransformerConfig,
    knownAncestors: List<DocumentData>? = null,
) {
    val catalogIdentifier = transformerConfig.catalogIdentifier
    val codelist = transformerConfig.codelist
    val relationType = transformerConfig.relationType
    val doc = transformerConfig.doc
    val documentService = transformerConfig.documentService
    val config = transformerConfig.uploadConfig
    val tags = transformerConfig.tags

    var displayAddress: Document

    // needs to be set in during init phase
    val ancestorAddressesIncludingSelf: MutableList<DocumentData>

    init {
        ancestorAddressesIncludingSelf = knownAncestors?.toMutableList()
            ?: if (doc.wrapperId == -1) mutableListOf() else getAncestorAddressesIncludingSelf(doc.wrapperId)
        displayAddress = determineDisplayAddress()
    }

    private fun getIndividualName(addressDoc: Document): String? {
        val address: JsonNode = addressDoc.data

        // format: "lastName, firstName, salutation academic-title"
        val salutation = codelist.getValue("4300", address.get("salutation")?.mapToKeyValue())
        val academicTitle = codelist.getValue("4305", address.get("academic-title")?.mapToKeyValue())
        val namePostFix = listOf(salutation, academicTitle).filter { !it.isNullOrBlank() }.joinToString(" ")
        val individualName = listOf(address.getString("lastName"), address.getString("firstName"), namePostFix)
            .filter { !it.isNullOrBlank() }.joinToString(", ")

        return individualName.ifBlank { null }
    }

    fun getIndividualName(): String? = getIndividualName(displayAddress)

    fun getRootOrganization(): String? = determineEldestAncestor()?.document?.data?.getString("organization")

    fun getOrganization(): String? = displayAddress.data.getString("organization")

    fun getPositionName(): String? = if (displayAddress.data.getString("positionName")
            .isNullOrEmpty()
    ) {
        determinePositionNameFromAncestors()
    } else {
        displayAddress.data.getString("positionName")
    }

    private fun determineDisplayAddress(): Document {
        val nonHiddenAddress = ancestorAddressesIncludingSelf

        return if (nonHiddenAddress.isNotEmpty()) {
            nonHiddenAddress.last().document
        } else {
            doc
        }
    }

    fun getHierarchy(): List<AddressModelTransformer> = ancestorAddressesIncludingSelf.mapIndexed { index, it ->
        AddressModelTransformer(
            AddressTransformerConfig(catalogIdentifier, codelist, null, it.document, documentService, config, transformerConfig.tags),
            ancestorAddressesIncludingSelf.subList(0, index + 1),
        )
    }

    private fun determineEldestAncestor(): DocumentData? = ancestorAddressesIncludingSelf.firstOrNull()

    private fun determinePositionNameFromAncestors(): String {
        if (!displayAddress.data.getString("positionName").isNullOrEmpty()) return displayAddress.data.getStringOrEmpty("positionName")

        // remove highest organisation which already is in organisation field
        val ancestorsWithoutEldest = ancestorAddressesIncludingSelf.drop(1)
        return ancestorsWithoutEldest
            .filter {
                it.document.data.getStringOrEmpty("organization").isNotEmpty()
            }.joinToString(", ") { it.document.data.get("organization").asString() }
    }

    val id = displayAddress.id
    val uuid = displayAddress.uuid
    val title = displayAddress.title

    //    val isFolder = doc.type == "FOLDER"
    val hoursOfService = displayAddress.data.getString("hoursOfService")
    val country = displayAddress.data.get("address")?.get("country")?.mapToKeyValue()
    val countryKey = country?.key ?: ""
    val countryIso3166 = displayAddress.data.get("address")?.get("country")
        ?.takeIf { !it.isNull }
        ?.mapToKeyValue()
        ?.let {
            getISO3166v1Alpha3FromNumericLanguageCode(it)
        }
    val zipCode = displayAddress.data.getString("address.zip-code")
    val zipPoBox = displayAddress.data.getString("address.zip-po-box")
    val poBox = displayAddress.data.getString("address.po-box")
    val street = displayAddress.data.getString("address.street")
    val city = displayAddress.data.getString("address.city")
    fun getFullAddress() = """$street, $zipCode $city"""
    fun hasAddress() = street != null || city != null || zipCode != null
    fun hasAnyAddress() = hasAddress() || poBox != null || country != null || administrativeArea != null
    val postBoxAddress =
        listOfNotNull(
            // "Postbox" is a fixed string needed for portal display
            valOrNull(this.poBox)?.let { "Postbox $it" },
            valOrNull(this.zipPoBox)?.let {
                it + (valOrNull(this.city)?.let { " $it" } ?: "")
            },
        ).joinToString(", ")

    private fun valOrNull(value: String?) = value?.takeIf { it.isNotEmpty() }

    val telephones = contactType("1")
    val faxes = contactType("2")
    val emails = contactType("3")

    // ISO only allows one homepage, so we take the first one
    val homepage = contactType("4").firstOrNull()

    fun hasPhoneData() = telephones.isNotEmpty() || faxes.isNotEmpty()

    val firstName = displayAddress.data.getString("firstName")
    val lastName = displayAddress.data.getString("lastName")
    val salutation = displayAddress.data.get("salutation")?.mapToKeyValue()
    val academicTitle = displayAddress.data.get("academic-title")?.mapToKeyValue()

    val administrativeArea =
        codelist.getCatalogCodelistValue("6250", displayAddress.data.get("address")?.get("administrativeArea")?.mapToKeyValue())
    val addressDocType = getAddressDocType(displayAddress.type)
    fun getAddressDocType(docType: String) = if (docType == "InGridPersonDoc") 2 else 0
    val isPerson = displayAddress.type == "InGridPersonDoc"

    // in ascending order
    val parentAddresses = ancestorAddressesIncludingSelf.dropLast(1).reversed()

    fun getNextParent() = documentService.getParentWrapper(doc.wrapperId!!)?.uuid

    private val formatterISO = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX")
    private fun formatDate(formatter: SimpleDateFormat, date: OffsetDateTime): String = formatter.format(Date.from(date.toInstant()))

    val lastModified = formatDate(formatterISO, displayAddress.modified!!)

    val allCommunications: List<KeyValue> = displayAddress.data.get("contact")?.values()?.map {
        KeyValue(
            it.getString("type.key"),
            it.getString("connection"),
        )
    } ?: emptyList()

    fun mapCommunicationType(type: String?): String = when (type) {
        "1" -> "phone"
        "2" -> "fax"
        "3" -> "email"
        "4" -> "website"
        else -> "other"
        //            "5" -> "social"
    }

    val contactsComTypeKeys = allCommunications.map { it.key }
    val contactsComTypeValues = allCommunications.map { KeyValue(it.key) }
    val contactsComConnections = allCommunications.map { it.value }

    /**
     * Get all published objects with references to this address.
     */
    fun getObjectReferences(): List<ObjectReference> {
        val addressDoc = getLastPublishedDocument(catalogIdentifier, doc.uuid)
        val uuids = documentService.getIncomingReferenceUUIDs(
            addressDoc,
            catalogIdentifier,
            SimpleIncomingReferenceOptions(docStateFilter = DocStateFilter.ONLY_PUBLISHED),
        )
        val documents = documentService.getLastPublishedDocuments(catalogIdentifier, uuids)
        return uuids.map { uuid ->
            val doc = documents[uuid] ?: return@map null
            val docTags = documentService.getWrapperById(doc.wrapperId ?: return@map null).tags
            kotlin.runCatching { checkPublicationTags(docTags, tags) }.onFailure { return@map null }

            ObjectReference(
                doc.uuid,
                doc.title ?: "",
                doc.type,
                doc.data.get("description")?.asString(),
                if (doc.data.has("graphicOverviews")) {
                    val fileName = doc.data.get("graphicOverviews").firstOrNull()?.get("fileName")
                    if (fileName?.get("asLink")?.asBoolean() == true) {
                        fileName.get("uri")?.asString()?.let { transformUrl(it) } // TODO encode uri
                    } else {
                        "${config?.uploadExternalUrl}$catalogIdentifier/${doc.uuid}/${fileName?.get("uri")?.asString()}"
                    }
                } else {
                    null
                },
            )
        }.filterNotNull()
    }

    /**
     *  Get all published children of address including.
     *  Addresses with the flag hideAddress are ignored.
     *  @return List of children
     */
    fun getSubordinatedParties(): MutableList<SubordinatedParty> = getPublishedChildren(doc.wrapperId)
        .filter { it.document.data.get("hideAddress")?.asBoolean() != true }
        .map {
            SubordinatedParty(
                it.wrapper.uuid,
                getAddressDocType(it.wrapper.type),
                getIndividualName(it.document),
                it.document.data.getString("organization"),
            )
        }.toMutableList()

    private fun getPublishedChildren(id: Int?): List<DocumentData> = documentService.findChildren(catalogIdentifier, id, DocumentCategory.ADDRESS, true)
        .hits
        .filter {
            kotlin.runCatching {
                checkPublicationTags(it.wrapper.tags, tags)
                true
            }.getOrElse { false }
        }

    fun getLastPublishedDocument(catalogIdentifier: String, uuid: String): Document? = try {
        documentService.getLastPublishedDocument(catalogIdentifier, uuid, forExport = true)
    } catch (_: Exception) {
        null
    }

    fun getAncestorAddressesIncludingSelf(id: Int?): MutableList<DocumentData> {
        if (id == null) return mutableListOf()

        val wrappers = mutableListOf<DocumentWrapper>()
        var currentId: Int? = id
        while (currentId != null) {
            val wrapper = documentService.getWrapperById(currentId)
            if (wrapper.type == "FOLDER") break
            wrappers.add(wrapper)
            currentId = wrapper.parent?.let { it.id!! }
        }
        val documents = documentService.getLastPublishedDocuments(catalogIdentifier, wrappers.map { it.uuid })
        val ancestors = mutableListOf<DocumentData>()
        for (wrapper in wrappers.asReversed()) {
            val document = documents[wrapper.uuid] ?: continue
            if (document.data.get("hideAddress")?.asBoolean() != true || ancestors.isEmpty()) {
                ancestors.add(DocumentData(wrapper, document))
            }
        }
        return ancestors
    }

    private fun contactType(type: String): List<String> = (displayAddress.data.get("contact") as? ArrayNode)
        ?.filter { it.get("type")?.getString("key") == type }
        ?.mapNotNull { it.getString("connection") }
        ?: emptyList()

    fun toLuceneDocument(
        catalog: Catalog,
        partner: String,
        provider: String,
    ): LuceneDocumentAddress {
        val crossReferences = buildList {
            parentAddresses.forEach { parent ->
                add(
                    LuceneCrossReference(
                        uuid = parent.document.uuid,
                        name = parent.document.title,
                        documentType = parent.document.type,
                        direction = "OUT",
                    ),
                )
            }
            getObjectReferences().forEach { reference ->
                add(
                    LuceneCrossReference(
                        uuid = reference.uuid,
                        name = reference.name,
                        documentType = reference.type,
                        description = reference.description,
                        referenceType = relationType?.value,
                        direction = "IN",
                    ),
                )
            }
        }

        return LuceneDocumentAddress(
            id = uuid,
            metadata = LuceneMetadata(
                dataType = "ADDRESS",
                created = displayAddress.created?.let { formatDate(formatterISO, it) } ?: lastModified,
                modified = lastModified,
                partner = partner,
                provider = provider,
                language = null,
                datasource = LuceneDatasource(catalog.identifier, catalog.name),
            ),
            title = title,
            contacts = listOf(
                LuceneAddressContact(
                    communications = allCommunications.map { LuceneCommunication(type = mapCommunicationType(it.key), value = it.value) },
                    street = street,
                    code = zipCode,
                    pocode = zipPoBox,
                    pobox = poBox,
                    locality = city,
                    country = country?.let { codelist.getValue("6200", it) ?: it.value },
                    administrativeArea = administrativeArea.orEmpty(),
                ),
            ),
            address = LuceneAddress(
                documentType = displayAddress.type,
                positionName = getPositionName(),
                hoursOfService = hoursOfService,
                crossReferences = crossReferences,
                salutation = if (isPerson) codelist.getValue("4300", salutation) else null,
                salutationRefUri = if (isPerson) codelistRef("4300", salutation?.key) else null,
                academicTitle = if (isPerson) codelist.getValue("4305", academicTitle) else null,
                academicTitleRefUri = if (isPerson) codelistRef("4305", academicTitle?.key) else null,
                firstName = if (isPerson) firstName else null,
                lastName = if (isPerson) lastName else null,
            ),
        )
    }

    // TODO: refactor into base class to be used by other transformers
    private fun codelistRef(id: String, key: String?): String? = key?.takeIf { it.isNotEmpty() }?.let { "/codelist/$id/$it" }

    fun getSortHash(): String = DigestUtils.sha1Hex(title)

    open fun transformUrl(url: String?): String? = url
}

data class ObjectReference(
    val uuid: String,
    val name: String,
    val type: String,
    val description: String?,
    val graphicOverview: String?,
)

data class SubordinatedParty(
    val uuid: String,
    val type: Int,
    val individualName: String?,
    val organisationName: String?,
)
