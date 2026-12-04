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
package de.ingrid.igeserver.tasks

import de.ingrid.codelists.CodeListService
import de.ingrid.elasticsearch.IndexInfo
import de.ingrid.igeserver.ServerException
import de.ingrid.igeserver.api.messaging.IndexMessage
import de.ingrid.igeserver.api.messaging.IndexingNotifier
import de.ingrid.igeserver.configuration.ConfigurationException
import de.ingrid.igeserver.configuration.GeneralProperties
import de.ingrid.igeserver.exceptions.NoElasticsearchConnectionException
import de.ingrid.igeserver.exports.ExportOptions
import de.ingrid.igeserver.exports.IgeExporter
import de.ingrid.igeserver.index.IIndexManager
import de.ingrid.igeserver.index.IndexService
import de.ingrid.igeserver.index.QueryInfo
import de.ingrid.igeserver.persistence.filter.PostIndexPipe
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.CSWConfig
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Catalog
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.DirectusConfig
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.ElasticConfig
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.ExportConfig
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.IBusConfig
import de.ingrid.igeserver.repository.CatalogRepository
import de.ingrid.igeserver.services.CatalogProfile
import de.ingrid.igeserver.services.CatalogService
import de.ingrid.igeserver.services.ConnectionService
import de.ingrid.igeserver.services.DocumentCategory
import de.ingrid.igeserver.services.SettingsService
import de.ingrid.igeserver.tasks.quartz.IgeJob
import de.ingrid.igeserver.utils.runAsAdmin
import io.micrometer.observation.Observation
import io.micrometer.observation.ObservationRegistry
import org.apache.logging.log4j.kotlin.logger
import org.quartz.JobExecutionContext
import org.quartz.PersistJobDataAfterExecution
import org.springframework.stereotype.Component
import java.util.*
import java.util.concurrent.ScheduledFuture

data class ExtendedExporterConfig(
    val target: IIndexManager,
    val exporter: IgeExporter,
    val tags: List<String>,
    val category: DocumentCategory,
    val indexFieldId: String,
    val additionalCategories: List<DocumentCategory> = emptyList(),
) {
    val categories: List<DocumentCategory>
        get() = listOf(category) + additionalCategories
}

@Component
@PersistJobDataAfterExecution
class IndexingTask(
    private val indexService: IndexService,
    private val settingsService: SettingsService,
    private val catalogService: CatalogService,
    private val notify: IndexingNotifier,
    private val catalogRepo: CatalogRepository,
    private val codelistService: CodeListService,
    private val postIndexPipe: PostIndexPipe,
    private val generalProperties: GeneralProperties,
    private val connectionService: ConnectionService,
    private val observationRegistry: ObservationRegistry,
) : IgeJob() {

    override val log = logger()

    // This is only needed for iBus connection to make them stop on request
    // The interrupt exception is ignored in the depth of the ingrid communication unfortunately
    private val cancellations = HashMap<Long, Boolean>()

    override fun run(context: JobExecutionContext) {
        val catalogId = context.mergedJobDataMap.getString("catalogId")

        runAsAdmin("Indexing", "Task") { _ ->
            startIndexing(context, catalogId)
        }
    }

    /** Indexing of all published documents into an Elasticsearch index. */
    private fun startIndexing(context: JobExecutionContext, catalogId: String) {
        log.info("Starting Task: Indexing for $catalogId")

        val message = IndexMessage(catalogId, 0)
        notify.sendMessage(
            message.apply { this.message = "Start Indexing for catalog: $catalogId" },
        )

        val catalog = catalogRepo.findByIdentifier(catalogId)
        val catalogProfile = catalogService.getCatalogProfile(catalog.type)

        if (catalog.settings.noIndexing) {
            log.info("Indexing is disabled for catalog: $catalogId")
            notify.sendMessage(
                message.apply {
                    this.endTime = Date()
                    this.infos += "Indizierung ist deaktiviert"
                },
            )
            finishJob(context, message)
            return
        }

        try {
            Observation.createNotStarted("indexing", observationRegistry)
                .contextualName("index-target-$catalogId")
//                .lowCardinalityKeyValue("type", target.category.value)
                .observe {
                    // get all targets we want to export to
                    val targets = getExporterConfigForCatalog(catalog, catalogProfile)

                    // make sure the ingrid_meta index is there and remove targets not reachable
                    val validTargets = handleInformationIndex(targets, message)

                    setTotalDatasetsToMessage(message, validTargets)

                    run indexingLoop@{
                        validTargets
                            .forEach { target ->
                                val plugInfo = createIPlugInfo(catalog, target)
                                log.debug("Running export on thread: ${Thread.currentThread()}")

                                // 2. Everything inside this block is "observed"
                                IndexTargetWorker(
                                    target,
                                    message,
                                    catalogProfile,
                                    notify,
                                    indexService,
                                    catalogId,
                                    generalProperties,
                                    plugInfo,
                                    postIndexPipe,
                                    settingsService,
                                    cancellations,
                                    (currentThread ?: Thread.currentThread()).threadId(),
                                ).indexAll()

                                // make sure to write everything to elasticsearch
                                // if another indexing starts right afterward, then the previous index could still be there
                                try {
                                    target.target.flush()
                                } catch (ex: ServerException) {
                                    notify.addAndSendMessageError(message, ex, "Error during flush: ")
                                }
                            }
                    }
                }
        } catch (_: InterruptedException) {
            notify.addAndSendMessageError(message, null, "Indexing was cancelled")
        } catch (ex: Exception) {
            notify.addAndSendMessageError(message, ex, "Error during indexing: ")
        } catch (_: NotImplementedError) {
            notify.addAndSendMessageError(message, ServerException.withReason("Not Implemented"))
        }

        log.info("Indexing finished")
        notify.sendMessage(
            message.apply {
                this.endTime = Date()
                this.message = "Indexing finished"
            },
        )

        // save last indexing information to database for this catalog to get this in frontend
        message.report = message.targets
        finishJob(context, message)
    }

    private fun setTotalDatasetsToMessage(message: IndexMessage, targets: List<ExtendedExporterConfig>) {
        val catalogId = message.catalogId
        val counts = targets.flatMap { config ->
            config.categories.map { category ->
                val queryInfo = QueryInfo(catalogId, category.value, config.tags, config.exporter.exportSql(catalogId))
                indexService.getNumberOfPublishableDocuments(queryInfo)
            }
        }
        message.totalDatasets = counts.sum()
    }

    private fun createIPlugInfo(catalog: Catalog, exporterConfig: ExtendedExporterConfig): IPlugInfo {
        val partner =
            codelistService.getCodeListValue("110", catalog.settings.config.partner, "ident")
        val provider =
            codelistService.getCodeListValue("111", catalog.settings.config.provider, "ident")

        return IPlugInfo(
            getElasticsearchAliasFromCatalog(catalog, exporterConfig.category, exporterConfig.target.name),
            null,
            "???",
            exporterConfig.category.value,
            partner,
            provider,
            catalog,
        )
    }

    private fun handleInformationIndex(
        configs: List<ExtendedExporterConfig>,
        message: IndexMessage,
    ): List<ExtendedExporterConfig> {
        val targets = configs.map { it.target }.toSet()
        val failedTargets = mutableSetOf<IIndexManager>()
        for (target in targets) {
            try {
                target.checkAndCreateInformationIndex()
            } catch (e: Exception) {
                val msg = "Failed to check/create information index for target ${target.name}"
                observationRegistry.currentObservation?.error(e)
                log.error(msg, e)
                notify.addAndSendMessageError(message, e, "$msg: ")
                failedTargets.add(target)
            }
        }
        return if (failedTargets.isEmpty()) {
            configs
        } else {
            configs.filter { it.target !in failedTargets }
        }
    }

    fun getExporterConfigForCatalog(
        catalog: Catalog,
        catalogProfile: CatalogProfile,
    ): List<ExtendedExporterConfig> {
        if (catalog.settings.noIndexing) return emptyList()

        val ibusConfigs = settingsService.getIBusConfig()
        val elasticConfig = settingsService.getElasticConfig()
        val cswtConfig = settingsService.getCSWTConfig()
        val directusConfig = settingsService.getDirectusConfig()

        var exportConfigs = catalog.settings.exports
        if (exportConfigs.isEmpty()) {
            val defaultExportFormatId = catalogProfile.indexExportFormatID
            exportConfigs =
                getDefaultExporterConfiguration(defaultExportFormatId, ibusConfigs, elasticConfig, cswtConfig, directusConfig)
        }

        return exportConfigs.flatMap { config ->
            val connection = settingsService.getConnectionConfig(config.target)
            if (connection == null) {
                val msg = "An exporter configuration contains invalid target: ${config.target}"
                log.error(msg)
                notify.addAndSendMessageError(
                    IndexMessage(catalog.identifier, 0),
                    ServerException.withReason(msg),
                )
                return@flatMap emptyList()
            }

            val target = connectionService.getIndexerForConnection(config.target)

            val exportersByCategory = (target.getCategories()).mapNotNull { category ->
                // skip configs where no exporter is defined
                val exporter = getExporterOrNull(category, config.exporterId) ?: return@mapNotNull null
                category to exporter
            }

            exportersByCategory.groupBy({ it.second }, { it.first }).map { (exporter, categories) ->
                val category = categories.first()
                ExtendedExporterConfig(
                    target,
                    exporter,
                    config.tags,
                    category,
                    if (category == DocumentCategory.ADDRESS) {
                        catalogProfile.indexIdField.address
                    } else {
                        catalogProfile.indexIdField.document
                    },
                    categories.drop(1),
                )
            }.also {
                if (it.isEmpty()) log.warn("No exporter found for any category with ID: ${config.exporterId}")
            }
        }
    }

    /**
     * The default configuration is to use all configured connections and export with "internet" tag
     * and first defined exporter for the profile.
     */
    private fun getDefaultExporterConfiguration(
        exportFormatId: String,
        ibusConfigs: List<IBusConfig>,
        elasticConfig: List<ElasticConfig>,
        cswConfig: List<CSWConfig>,
        directusConfig: List<DirectusConfig>,
    ): List<ExportConfig> {
        val iBusDefinitions = ibusConfigs.map {
            ExportConfig(it.id!!, exportFormatId, listOf("internet"))
        }
        val elasticDefinitions = elasticConfig.map {
            ExportConfig(it.id!!, exportFormatId, listOf("internet"))
        }
        val cswtDefinitions = cswConfig.map {
            ExportConfig(it.id!!, exportFormatId, listOf("internet"))
        }
        val directusDefinitions = directusConfig.map {
            ExportConfig(it.id!!, exportFormatId, listOf("internet"))
        }
        return buildList {
            addAll(iBusDefinitions)
            addAll(elasticDefinitions)
            addAll(cswtDefinitions)
            addAll(directusDefinitions)
        }
    }

    private fun getExporterOrNull(category: DocumentCategory, exporterId: String): IgeExporter? = try {
        indexService.getExporter(category, exporterId)
    } catch (_: ConfigurationException) {
        null
    }

    private fun getElasticsearchAliasFromCatalog(catalog: Catalog, category: DocumentCategory, exportTarget: String): String {
        val alias = "${catalog.settings.config.elasticsearchAlias ?: catalog.identifier}_${category.value}_${
            exportTarget.lowercase().replace(" ", "")
        }"
        return indexService.getPrefixedIndexName(alias)
    }

    /** Indexing of a single document into an Elasticsearch index. */
    fun updateDocument(
        catalogId: String,
        category: DocumentCategory,
        docUuid: String,
        skipValidation: Boolean = true,
    ) {
        runAsAdmin("Indexing", "Task") { _ ->
            val catalog = catalogRepo.findByIdentifier(catalogId)
            val catalogProfile = catalogService.getCatalogProfile(catalog.type)
            val configs = getExporterConfigForCatalog(catalog, catalogProfile)

            if (configs.isNotEmpty()) log.info("Export dataset from catalog '$catalogId': $docUuid")

            try {
                configs
                    .filter { category in it.categories }
                    .forEach {
                        // TODO: add alias to exporter config
                        val elasticsearchAlias = getElasticsearchAliasFromCatalog(catalog, it.category, it.target.name)
                        val queryInfo = QueryInfo(catalogId, category.value, it.tags, it.exporter.exportSql(catalogId))
                        val doc = indexService.getSinglePublishedDocument(queryInfo, docUuid)
                        val indexInfo = getOrPrepareIndex(it, catalogProfile, category, elasticsearchAlias)
                        val plugInfo = createIPlugInfo(catalog, it)
                        IndexTargetWorker(
                            it,
                            IndexMessage(catalogId, 1),
                            catalogProfile,
                            notify,
                            indexService,
                            catalogId,
                            generalProperties,
                            plugInfo,
                            postIndexPipe,
                            settingsService,
                            cancellations,
                            (currentThread ?: Thread.currentThread()).threadId(),
                        )
                            .exportAndIndexSingleDocument(
                                doc.document,
                                indexInfo,
                                ExportOptions(false, null, doc.tags, skipValidation),
                                category,
                            )

                        it.target.flush()
                    }
            } catch (_: NoSuchElementException) {
                log.info(
                    "Document not indexed, probably because of profile specific condition: $catalogId -> $docUuid",
                )
            }
        }
    }

    private fun getOrPrepareIndex(
        exporter: ExtendedExporterConfig,
        catalogProfile: CatalogProfile,
        category: DocumentCategory,
        elasticsearchAlias: String,
    ): IndexInfo {
        var currentIndex =
            exporter.target.getIndexNameFromAliasName(elasticsearchAlias)
        if (currentIndex == null) {
            currentIndex = indexService.getNextIndexName(elasticsearchAlias)
            exporter.target.createIndex(
                currentIndex,
                if (category == DocumentCategory.ADDRESS) "address" else "base",
                catalogProfile.getElasticsearchMapping(""),
                catalogProfile.getElasticsearchSetting(""),
            )
            exporter.target.switchAlias(elasticsearchAlias, null, currentIndex)
        }

        return IndexInfo(
            currentIndex,
            elasticsearchAlias,
            if (category == DocumentCategory.ADDRESS) {
                catalogProfile.indexIdField.address
            } else {
                catalogProfile.indexIdField.document
            },
        )
    }

    fun removeFromIndex(catalogId: String, uuid: String, category: String) {
        val catalog = catalogRepo.findByIdentifier(catalogId)
        val catalogProfile = catalogService.getCatalogProfile(catalog.type)
        val configs = getExporterConfigForCatalog(catalog, catalogProfile)
        val enumCategory = DocumentCategory.entries.first { it.value == category }

        configs
            .filter { enumCategory in it.categories }
            .forEach {
                try {
                    val elasticsearchAlias = getElasticsearchAliasFromCatalog(catalog, it.category, it.target.name)
                    val oldIndex = it.target.getIndexNameFromAliasName(elasticsearchAlias)

                    if (oldIndex != null && it.target.indexExists(oldIndex)) {
                        val info = IndexInfo(oldIndex, elasticsearchAlias, null)
                        it.target.delete(info, uuid, true)
                    }
                    it.target.flush()
                } catch (ex: Exception) {
                    if (ex.message?.contains("with status 404") == true) {
                        log.debug("Document not found in index and cannot be removed: $uuid")
                    } else {
                        throw NoElasticsearchConnectionException.withReason(
                            ex.message ?: "No connection to Elasticsearch",
                        )
                    }
                }
            }
    }

    override fun interrupt() {
        super.interrupt()
        this.cancellations[currentThread!!.threadId()] = true
    }
}

data class IndexConfig(
    val catalogId: String,
    val exportFormat: String,
    val cron: String,
    var future: ScheduledFuture<*>? = null,
    val onStartup: Boolean = false,
)

data class IPlugInfo(
    val alias: String,
    var oldIndex: String?,
    var newIndex: String,
    val category: String,
    val partner: String?,
    val provider: String?,
    val catalog: Catalog,
)
