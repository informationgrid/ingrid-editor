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

import de.ingrid.igeserver.ServerException
import dev.langchain4j.mcp.client.McpClient
import dev.langchain4j.mcp.client.McpTextContent
import tools.jackson.module.kotlin.jacksonObjectMapper

/**
 * Provides the system messages for the AI. The prompts are defined by the mcp server.
 */
object AiPrompts {
    private const val EVALUATION_PROMPT = "get_dataset_evaluation_prompt"
    private const val CREATION_PROMPT = "get_dataset_creation_prompt"

    private data class Prompt(val role: String, val instruction: String)

    // Build the system message for the evaluation.
    // The given role and instruction replace the ones from the mcp server.
    fun getEvaluateInstruction(mcpClient: McpClient, roleDefinition: String?, instruction: String?): String {
        // Only request the prompt if it is needed.
        val prompt by lazy { getPrompt(mcpClient, EVALUATION_PROMPT) }
        val role = roleDefinition?.takeIf { it.isNotBlank() } ?: prompt.role
        val task = instruction?.takeIf { it.isNotBlank() } ?: prompt.instruction

        return "$role\n\n$task"
    }

    // Build the system message for the creation.
    fun getCreateInstruction(mcpClient: McpClient): String {
        val prompt = getPrompt(mcpClient, CREATION_PROMPT)

        return "${prompt.role}\n\n${prompt.instruction}"
    }

    // Get the prompt from the mcp server.
    // It consists of a single message containing the role and instruction as JSON.
    private fun getPrompt(mcpClient: McpClient, name: String): Prompt {
        val message = mcpClient.getPrompt(name, emptyMap()).messages().singleOrNull()
        val text = (message?.content() as? McpTextContent)?.text()
            ?: throw ServerException.withReason("The MCP prompt $name must consist of a single text.")
        val json = jacksonObjectMapper().readTree(text)

        fun getValue(key: String): String = json.path(key).asString("").takeIf { it.isNotBlank() }
            ?: throw ServerException.withReason("The MCP prompt $name does not contain: $key")

        return Prompt(role = getValue("role"), instruction = getValue("instruction"))
    }
}
