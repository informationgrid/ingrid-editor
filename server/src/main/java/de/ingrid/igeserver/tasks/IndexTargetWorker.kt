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
package de.ingrid.igeserver.tasks

import de.ingrid.elasticsearch.IndexInfo
import de.ingrid.igeserver.api.ValidationException
import de.ingrid.igeserver.api.messaging.IndexMessage
import de.ingrid.igeserver.api.messaging.IndexingNotifier
import de.ingrid.igeserver.api.messaging.TargetMessage
import de.ingrid.igeserver.configuration.GeneralProperties
import de.ingrid.igeserver.exceptions.IndexException
import de.ingrid.igeserver.exports.ExportOptions
import de.ingrid.igeserver.extension.pipe.impl.SimpleContext
import de.ingrid.igeserver.index.DocumentIndexInfo
import de.ingrid.igeserver.index.IndexService
import de.ingrid.igeserver.index.QueryInfo
import de.ingrid.igeserver.persistence.filter.PostIndexPayload
import de.ingrid.igeserver.persistence.filter.PostIndexPipe
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Document
import de.ingrid.igeserver.services.CatalogProfile
import de.ingrid.igeserver.services.DocumentCategory
import de.ingrid.igeserver.services.SettingsService
import org.apache.logging.log4j.kotlin.logger
import org.springframework.data.domain.Page
import tools.jackson.databind.JsonNode
import tools.jackson.module.kotlin.jacksonObjectMapper
import java.io.IOException
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

class IndexTargetWorker(
    val config: ExtendedExporterConfig,
    val message: IndexMessage,
    private val catalogProfile: CatalogProfile,
    private val notify: IndexingNotifier,
    private val indexService: IndexService,
    val catalogId: String,
    val generalProperties: GeneralProperties,
    private val plugInfo: IPlugInfo,
    private val postIndexPipe: PostIndexPipe,
    private val settingsService: SettingsService,
    private val cancellations: HashMap<Long, Boolean>,
    private val threadId: Long,
) {

    val log = logger()
    private val categoryAlias = plugInfo.alias

    fun indexAll() {
        log.info("Indexing to target '${config.target}' in category: " + config.category.value)

        config.target.setCatalogId(catalogId)

        // pre phase
        val (oldIndex, newIndex) = indexPrePhase() ?: return

        val targetMessage = message.getTargetByName(config.target.name)

        try {
            config.categories.forEach { category ->
                val indexInfo =
                    IndexInfo(
                        newIndex,
                        categoryAlias,
                        if (category == DocumentCategory.ADDRESS) catalogProfile.indexIdField.address else catalogProfile.indexIdField.document,
                    )
                val queryInfo = QueryInfo(catalogId, category.value, config.tags, config.exporter.exportSql(catalogId))
                val totalHits: Long = indexService.getNumberOfPublishableDocuments(queryInfo)
                updateMessageWithDocumentInfo(targetMessage, totalHits, category)

                var page = -1
                do {
                    page++
                    val docsToPublish = indexService.getPublishedDocuments(queryInfo, page)

                    exportDocuments(docsToPublish, indexInfo, category)
                } while (!checkIfAllIndexed(page, docsToPublish, totalHits))
            }

            notify.sendMessage(message.apply { this.message = "Post Phase" })

            plugInfo.apply {
                this.oldIndex = oldIndex
                this.newIndex = newIndex
            }
            // post phase
            indexPostPhase(plugInfo)

            config.target.onFinishIndexAll()

            log.debug("Task finished: Indexing for $catalogId")
        } catch (ex: InterruptedException) {
            log.info("Indexing was cancelled")
            removeOldIndices(oldIndex)
            throw ex
        } catch (ex: Exception) {
            notify.addAndSendMessageError(message, ex, "Error during indexing: ")
        }
    }

    private fun checkIfAllIndexed(
        page: Int,
        docsToPublish: Page<DocumentIndexInfo>,
        totalHits: Long,
    ): Boolean {
        val numExported = page * generalProperties.indexPageSize + docsToPublish.numberOfElements
        if (numExported.toLong() > totalHits) log.warn("Here seems to be a calculation error, since exported documents are higher than totalHits: $numExported > $totalHits")
        val isLast = numExported.toLong() >= totalHits
        return isLast
    }

    private fun indexPrePhase(): Pair<String?, String>? = try {
        val newIndex = indexService.getNextIndexName(categoryAlias)

        val oldIndex = config.target.getIndexNameFromAliasName(categoryAlias)
        config.target.createIndex(
            newIndex,
            if (config.category == DocumentCategory.ADDRESS) "address" else "base",
            catalogProfile.getElasticsearchMapping(""),
            catalogProfile.getElasticsearchSetting(""),
        )
        Pair(oldIndex, newIndex)
    } catch (ex: Exception) {
        notify.addAndSendMessageError(message, ex, "Error during Index Pre-Phase: ")
        null
    }

    private fun updateMessageWithDocumentInfo(message: TargetMessage, totalHits: Long, category: DocumentCategory) {
        if (category == DocumentCategory.DATA) {
            message.numDocuments = totalHits.toInt()
        } else {
            message.numAddresses = totalHits.toInt()
        }
    }

    private fun exportDocuments(
        docsToPublish: Page<DocumentIndexInfo>,
        indexInfo: IndexInfo,
        category: DocumentCategory,
    ) {
        val targetMessage = message.getTargetByName(config.target.name)

        docsToPublish.content.forEach { doc ->
            handleExplicitCancellation()
            increaseProgressInTargetMessage(targetMessage, category)
            notify.sendMessage(message)

            try {
                exportAndIndexSingleDocument(
                    doc.document,
                    indexInfo,
                    ExportOptions(false, catalogProfile.identifier, doc.tags),
                    category,
                )
            } catch (ex: InterruptedException) {
                throw ex
            } catch (ex: Exception) {
                handleExportException(ex, doc, targetMessage)
            } ?: return@forEach
        }
    }

    private fun handleExplicitCancellation() {
        if (this.cancellations[threadId] == true) {
            this.cancellations.remove(threadId)
            throw InterruptedException()
        }
    }

    fun exportAndIndexSingleDocument(
        doc: Document,
        indexInfo: IndexInfo,
        exportOptions: ExportOptions,
        category: DocumentCategory = config.category,
    ) {
        log.debug("export '${doc.uuid}' with exporter '${config.exporter.typeInfo.type}' to target '${config.target.name}'")
        val (exportedDoc, exporterType) =
            Pair(config.exporter.run(doc, catalogId, exportOptions), config.exporter.typeInfo.type)

        config.target.setCatalogId(catalogId)
        config.target.update(indexInfo, exportedDoc)
        val simpleContext = SimpleContext(catalogId, catalogProfile.identifier, doc.uuid)

        postIndexPipe.runFilters(
            PostIndexPayload(exportedDoc, category.name, exporterType),
            simpleContext,
        )
    }

    private fun handleExportException(
        ex: Exception,
        doc: DocumentIndexInfo,
        targetMessage: TargetMessage,
    ): Nothing? {
        if (ex is IndexException && ex.errorCode == "FOLDER_WITH_NO_CHILDREN") {
            log.debug("Ignore folder with no published datasets: ${ex.message}")
        } else if (ex is IndexException && ex.errorCode == "EXPLICIT_SKIP_FOLDERS") {
            log.debug("Skip folder explicitly: ${ex.message}")
            targetMessage.numSkipped++
        } else if (ex is ValidationException) {
            val exceptionMessage = ex.data?.get("error")
            val errorMessage =
                "Error exporting document '${doc.document.uuid}' in catalog '$catalogId': $exceptionMessage"
            log.error(errorMessage, ex)
            message.errors.add(errorMessage)
        } else {
            val exceptionMessage = "${ex.cause?.message ?: ex.message}"
            val errorMessage =
                "Error exporting document '${doc.document.uuid}' in catalog '$catalogId': $exceptionMessage"
            log.error(errorMessage, ex)
            message.errors.add(errorMessage)
        }
        return null
    }

    private fun indexPostPhase(info: IPlugInfo) {
        // update central index with iPlug information
        updateIBusInformation(info)

        // switch alias and delete old index
        config.target.switchAlias(info.alias, info.oldIndex, info.newIndex)
        removeOldIndices(info.newIndex)
    }

    private fun updateIBusInformation(info: IPlugInfo) {
        val plugIdInfo = "ige-ng:${info.alias}:${info.category}"
        config.target.updateIPlugInformation(
            plugIdInfo,
            getIPlugInfo(plugIdInfo, info, info.category == "address"),
        )
    }

    @Throws(IOException::class)
    private fun getIPlugInfo(infoId: String, info: IPlugInfo, forAddress: Boolean): String {
        val plugId = "ige-ng_${plugInfo.catalog.identifier}"
        val currentDate = OffsetDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSXXX"))

        return jacksonObjectMapper()
            .createObjectNode()
            .apply {
                put("plugId", plugId)
                put("indexId", infoId)
                put("iPlugName", prepareIPlugName(infoId))
                put("linkedIndex", info.newIndex)
                put("linkedType", if (forAddress) "address" else "base")
                put("adminUrl", generalProperties.appUrl)
                put("lastHeartbeat", currentDate)
                put("lastIndexed", currentDate)
                set(
                    "plugdescription",
                    jacksonObjectMapper()
                        .convertValue(
                            settingsService.getPlugDescription(
                                info.partner,
                                info.provider,
                                plugId,
                                forAddress,
                                plugInfo.catalog.name,
                            ),
                            JsonNode::class.java,
                        ),
                )
                set(
                    "indexingState",
                    jacksonObjectMapper().createObjectNode().apply {
                        put("numProcessed", 0)
                        put("totalDocs", 0)
                        put("running", false)
                    },
                )
            }
            .toString()
    }

    private fun prepareIPlugName(infoId: String): String {
        val splitted = infoId.split(":")
        return "IGE-NG (${splitted[1]}:${splitted[2]})"
    }

    private fun removeOldIndices(index: String?) {
        if (index == null) return

        val delimiterPos = index.lastIndexOf("_")
        val indexGroup = index.substring(0, delimiterPos + 1)

        val indices = config.target.getIndices(indexGroup)
        for (indexToDelete in indices) {
            if (indexToDelete != index) {
                config.target.deleteIndex(indexToDelete)
            }
        }
    }

//    private fun handleCancelation() {
//
//        if (this.cancellations[catalogId] == true) {
//            this.cancellations[catalogId] = false
//            notify.sendMessage(
//                message.apply {
//                    this.endTime = Date()
//                    this.errors.add("Indexing cancelled")
//                }
//            )
//            throw IndexException.wasCancelled()
//        }
//    }

    private fun increaseProgressInTargetMessage(message: TargetMessage, category: DocumentCategory) {
        message.apply {
            if (category == DocumentCategory.DATA) {
                this.progressDocuments += 1
            } else {
                this.progressAddresses += 1
            }
        }
        this.message.increaseProgress()
    }
}
