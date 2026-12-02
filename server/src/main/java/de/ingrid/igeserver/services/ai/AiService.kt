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
package de.ingrid.igeserver.services.ai

import de.ingrid.igeserver.ClientException
import de.ingrid.igeserver.ServerException
import de.ingrid.igeserver.configuration.GeneralProperties
import de.ingrid.igeserver.model.AiSettings
import de.ingrid.igeserver.model.McpServer
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Settings
import de.ingrid.igeserver.repository.SettingsRepository
import de.ingrid.igeserver.services.DocumentService
import de.ingrid.igeserver.services.ai.model.AiSource
import de.ingrid.igeserver.services.ai.model.AssistantOptions
import de.ingrid.igeserver.services.ai.model.CreationResult
import de.ingrid.igeserver.services.ai.model.EvaluationResult
import de.ingrid.igeserver.services.ai.model.buildAssistant
import de.ingrid.igeserver.services.ai.model.buildMcpClient
import dev.langchain4j.data.message.Content
import dev.langchain4j.data.message.TextContent
import dev.langchain4j.mcp.client.McpClient
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import tools.jackson.core.type.TypeReference
import tools.jackson.module.kotlin.jacksonObjectMapper
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

@Service
class AiService(
    private val settingsRepo: SettingsRepository,
    private val documentService: DocumentService,
    private val generalProperties: GeneralProperties,
) {
    // TODO: this is just a temporary way to store the evaluation results.
    var evaluateResults: String? = null

    private val cachedEvaluations = ConcurrentHashMap<String, EvaluationResult>()

    fun updateSettings(newSettings: AiSettings): AiSettings {
        val currentSettings = getSettings()

        // Update the current settings.
        currentSettings.apply {
            if (newSettings.hostUrl.isNullOrEmpty()) {
                // Reset api token if the host url is not given.
                apiKey = null
            } else if (!newSettings.apiKey.isNullOrEmpty()) {
                // Only set api token if it is given.
                apiKey = newSettings.apiKey
            }
            hostUrl = newSettings.hostUrl?.takeIf { it.isNotEmpty() }
            modelId = newSettings.modelId?.takeIf { it.isNotEmpty() }
            reasoningEffort = newSettings.reasoningEffort?.trim()?.takeIf { it.isNotEmpty() }
            maxOutputTokens = newSettings.maxOutputTokens?.takeIf { it > 0 }
            roleDefinition = newSettings.roleDefinition?.takeIf { it.isNotEmpty() }
            instruction = newSettings.instruction?.takeIf { it.isNotEmpty() }
        }

        // Store the modified settings.
        val toStored = settingsRepo.findByKey("aiSettings") ?: Settings().apply { this.key = "aiSettings" }
        toStored.value = currentSettings
        settingsRepo.save(toStored)

        return currentSettings
    }

    fun getSettingsWithoutSecrets(): AiSettings = getSettings().copy(apiKey = null)

    // Evaluate the dataset by the given uuid.
    suspend fun evaluate(uuid: String): EvaluationResult? {
        val options = getAssistantOptions(EVALUATE_TOOLS)?.copy(input = uuid) ?: return null
        val settings = getSettings()

        val result = options.buildMcpClient().use { mcpClient ->
            checkTools(mcpClient, options.toolNames)

            val instruction = AiPrompts.getEvaluateInstruction(mcpClient, settings.roleDefinition, settings.instruction)
            options.copy(instruction = instruction).buildAssistant(mcpClient).evaluate(uuid)
        }

        // Store evaluations to the temporary cache.
        cachedEvaluations[uuid] = result

        return result
    }

    // Create the attributes of a new dataset from the given files and links.
    fun create(files: List<MultipartFile>, links: List<String>): CreationResult? {
        val options = getAssistantOptions(CREATE_TOOLS)?.copy(timeout = CREATE_TIMEOUT) ?: return null

        // LangChain4j appends the output format to the last text.
        // This must not be a source, since its content should only be treated as data.
        val contents = getSourceContents(files, links) +
            TextContent.from("Erstelle die Attribute für den neuen Geodatensatz aus den angegebenen Dateien und Links.")

        return options.buildMcpClient().use { mcpClient ->
            checkTools(mcpClient, options.toolNames)

            val instruction = AiPrompts.getCreateInstruction(mcpClient)
            val result = options.copy(instruction = instruction).buildAssistant(mcpClient).create(contents)

            // Every field must be either in the attributes or missing.
            if (result.attributes.isEmpty() && result.missing.isEmpty()) {
                throw ServerException.withReason("The response of the AI does not contain any fields.")
            }
            result
        }
    }

    suspend fun evaluateAll(catalogId: String, limit: Int = 10): String? {
        // Get published documents and convert into JSON string.
        val documents = documentService.getPublishedInGridGeoDatasets(catalogId).shuffled().take(limit)
        val documentsInJson = documents.map { document ->
            val data = document.data.deepCopy()
            data.put("uuid", document.uuid)
            data.put("title", document.title)
            jacksonObjectMapper().writeValueAsString(data)
        }.toString()

        return ""
    }

    suspend fun getCachedEvaluations(): List<EvaluationResult> = cachedEvaluations.values.toList()

    // Get current settings.
    private fun getSettings(): AiSettings {
        val jsonValue = settingsRepo.findByKey("aiSettings")?.value ?: return AiSettings()
        return jacksonObjectMapper().convertValue(jsonValue, object : TypeReference<AiSettings>() {})
    }

    // Get AssistantOptions by the current settings.
    // Mcp server setting in environment variables is required.
    // Return null if any necessary values are not present.
    private fun getAssistantOptions(toolNames: List<String>): AssistantOptions? {
        val settings = getSettings()

        val clientUrl = settings.hostUrl?.takeIf { it.isNotEmpty() } ?: return null
        val modelId = settings.modelId?.takeIf { it.isNotEmpty() } ?: return null
        val apiKey = settings.apiKey?.takeIf { it.isNotEmpty() } ?: return null
        val mcpServer = getEditorMcpServer() ?: return null

        return AssistantOptions(
            clientUrl = clientUrl,
            modelId = modelId,
            apiKey = apiKey,
            reasoningEffort = settings.reasoningEffort?.takeIf { it.isNotEmpty() },
            maxOutputTokens = settings.maxOutputTokens?.takeIf { it > 0 },
            mcpServer = mcpServer,
            toolNames = toolNames,
        )
    }

    private fun getSourceContents(files: List<MultipartFile>, links: List<String>): List<Content> {
        if (files.isEmpty() && links.isEmpty()) {
            throw ClientException.withReason("At least one file or link is required.")
        }

        // Content of files must not be empty, such as empty PDF.
        if (files.any { it.isEmpty }) {
            throw ClientException.withReason("Files must not be empty.")
        }

        val remainingSize = MAX_TOTAL_SOURCE_SIZE - files.sumOf { it.size }
        if (remainingSize < 0) {
            throw ClientException.withReason("The total size of the files and links must not exceed 10 MB.")
        }

        // Convert the files and links subsequently
        // Files or links not supported are filtered.
        return AiSourceConverter.convert(files.map { AiSource.fromFile(it) }) +
            AiSourceConverter.convert(AiLinkLoader.load(links.distinct(), remainingSize))
    }

    // Without the required tools, the AI would have to make up the data.
    private fun checkTools(mcpClient: McpClient, toolNames: List<String>) {
        val missingTools = toolNames - mcpClient.listTools().map { it.name() }.toSet()
        if (missingTools.isNotEmpty()) {
            throw ServerException.withReason("The MCP server does not provide the required tools: ${missingTools.joinToString()}")
        }
    }

    // Get the mcp server data from the application configuration.
    private fun getEditorMcpServer(): McpServer? {
        val url = generalProperties.editorMcpUrl?.trimEnd('/')?.takeIf { it.isNotEmpty() } ?: return null

        return McpServer(
            url = url,
            apiKey = generalProperties.editorMcpApiToken?.takeIf { it.isNotEmpty() },
            customHeaders = null,
        )
    }

    companion object {

        // Tools allowed for evaluation.
        private val EVALUATE_TOOLS = listOf("get_dataset", "get_definition", "get_codelists")

        // The limit includes the content of the links.
        private const val MAX_TOTAL_SOURCE_SIZE = 10L * 1024 * 1024

        // Processing files takes longer than the default timeout of 60 seconds for each request to the AI.
        private val CREATE_TIMEOUT: Duration = Duration.ofMinutes(3)

        // Tools allowed for creating datasets.
        private val CREATE_TOOLS = listOf("get_definition_for_new_dataset", "get_codelists")
    }
}
