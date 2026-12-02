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
package de.ingrid.igeserver.services.ai.model

import de.ingrid.igeserver.model.McpServer
import de.ingrid.igeserver.services.ai.ChatAssistant
import dev.langchain4j.http.client.jdk.JdkHttpClient
import dev.langchain4j.mcp.McpToolProvider
import dev.langchain4j.mcp.client.DefaultMcpClient
import dev.langchain4j.mcp.client.McpClient
import dev.langchain4j.mcp.client.transport.http.StreamableHttpMcpTransport
import dev.langchain4j.model.openai.OpenAiChatModel
import dev.langchain4j.service.AiServices
import java.net.http.HttpClient
import java.time.Duration

data class AssistantOptions(
    val clientUrl: String,
    val modelId: String,
    val apiKey: String,
    val reasoningEffort: String?,
    val maxOutputTokens: Int?,
    val mcpServer: McpServer,
    // Only these tools of the mcp server can be used.
    val toolNames: List<String>,
    // Used as the system message if given.
    val instruction: String? = null,
    // Not needed if the user message is only passed to the method of the assistant.
    val input: String? = null,
    // Use the default timeout of the chat client if not given.
    val timeout: Duration? = null,
)

fun AssistantOptions.buildAssistant(mcpClient: McpClient): ChatAssistant {
    val httpClientBuilder = JdkHttpClient.builder()
        .httpClientBuilder(HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1))

    // Create the chat client.
    val modelBuilder = OpenAiChatModel.builder()
        .httpClientBuilder(httpClientBuilder)
        .baseUrl(clientUrl)
        .apiKey(apiKey)
        .modelName(modelId)

    // Use "none" as default reasoning effort if not configured.
    modelBuilder.reasoningEffort(reasoningEffort ?: "none")

    // Sent as "max_tokens", which is the most widely supported parameter.
    maxOutputTokens?.let { modelBuilder.maxTokens(it) }

    timeout?.let { modelBuilder.timeout(it) }

    val model = modelBuilder.build()

    // Create the chat assistant.
    val assistant = AiServices.builder(ChatAssistant::class.java)
        .chatModel(model)

    // Add user message if available.
    if (input != null) {
        assistant.userMessage(input)
    }

    // Add system message if available.
    if (instruction != null) {
        assistant.systemMessage(instruction)
    }

    // Add the tools from the mcp server.
    val toolProvider = McpToolProvider.builder()
        .mcpClients(mcpClient)
        .filterToolNames(toolNames)
        .build()
    assistant.toolProvider(toolProvider)

    return assistant.build()
}

// The client must be closed by the caller.
fun AssistantOptions.buildMcpClient(): McpClient {
    val transport = StreamableHttpMcpTransport.builder()
        .url(mcpServer.url)
        .customHeaders(
            buildMap {
                putAll(mcpServer.customHeaders.orEmpty())
                mcpServer.apiKey?.let {
                    put("Authorization", "Bearer $it")
                }
            },
        )
        .timeout(Duration.ofSeconds(8))
        .build()

    return DefaultMcpClient.builder()
        .transport(transport)
        .build()
}
