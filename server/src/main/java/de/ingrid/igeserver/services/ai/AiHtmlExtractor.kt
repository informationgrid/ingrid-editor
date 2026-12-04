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

import org.apache.tika.mime.MediaType
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.parser.Parser
import org.jsoup.select.NodeTraversor
import org.jsoup.select.NodeVisitor
import java.io.ByteArrayInputStream
import java.nio.charset.Charset

/**
 * Extracts the main content of websites as text, so that layout, navigation, styles and scripts are not
 * sent to the AI. Headings, lists, tables and links are kept in Markdown, since they often contain metadata.
 *
 * Protection against malicious websites:
 * 1. The website is only parsed. Scripts are not executed, and neither images, styles nor frames are loaded.
 * 2. Hidden content is removed, since it could contain instructions for the AI that users do not see.
 * Content hidden by stylesheets cannot be detected without rendering the website.
 * 3. The depth of elements is limited, so that deeply nested elements cannot exhaust the stack.
 * 4. Only text is returned, so that no markup is passed on.
 */
object AiHtmlExtractor {
    // Websites with less text usually load their content by JavaScript.
    const val MIN_TEXT_LENGTH = 200

    private const val MAX_DEPTH = 256

    // Elements without content for the AI, e.g. code, embedded objects, controls and navigation.
    // Forms are kept, since some frameworks wrap the whole website in a form.
    private const val REMOVED_ELEMENTS =
        "script, style, noscript, template, link, meta, iframe, frame, frameset, object, embed, applet, " +
            "svg, math, canvas, img, picture, video, audio, map, button, input, select, textarea, option, " +
            "dialog, menu, nav, aside"

    private val removedRoles = setOf("navigation", "banner", "contentinfo", "complementary", "search", "dialog", "menu", "menubar", "toolbar")
    private val hiddenStyle = Regex("(?i)(display\\s*:\\s*none|visibility\\s*:\\s*hidden)")
    private val heading = Regex("h[1-6]")
    private val contentContainers = setOf("main", "article")
    private val blockElements = setOf(
        "p", "div", "section", "article", "main", "blockquote", "pre", "address", "dl", "dt", "dd",
        "ul", "ol", "table", "thead", "tbody", "tfoot", "figure", "figcaption", "details", "summary", "hr",
    )

    /**
     * @param declaredType the type specified by the server, which may contain the charset
     * @param baseUri the link of the website, so that relative links can be resolved
     * @return the text or null if the website does not contain enough text
     */
    fun extract(content: ByteArray, declaredType: String? = null, baseUri: String = ""): String? {
        val parser = Parser.htmlParser().setMaxDepth(MAX_DEPTH)
        // Without a valid charset, it is detected by the byte order mark or meta element of the website.
        val document = Jsoup.parse(ByteArrayInputStream(content), getCharset(declaredType), baseUri, parser)

        val title = document.title().trim()
        val description = document.selectFirst("meta[name=description]")?.attr("content")?.trim().orEmpty()

        removeUnnecessary(document)
        val text = toMarkdown(getMainElement(document))
        if (text.count { !it.isWhitespace() } < MIN_TEXT_LENGTH) return null

        return listOfNotNull(
            title.takeIf { it.isNotEmpty() }?.let { "Titel: $it" },
            description.takeIf { it.isNotEmpty() }?.let { "Beschreibung: $it" },
            text,
        ).joinToString("\n\n")
    }

    private fun getCharset(declaredType: String?): String? {
        val charset = declaredType?.let { MediaType.parse(it)?.parameters?.get("charset") } ?: return null
        return charset.takeIf { runCatching { Charset.isSupported(it) }.getOrDefault(false) }
    }

    private fun removeUnnecessary(document: Document) {
        document.select(REMOVED_ELEMENTS).remove()
        document.select("[hidden], [aria-hidden=true], [inert]").remove()
        document.select("[role]").filter { it.attr("role").trim().lowercase() in removedRoles }.forEach { it.remove() }
        document.select("[style]").filter { hiddenStyle.containsMatchIn(it.attr("style")) }.forEach { it.remove() }

        // The header and footer of the website, but not those of an article, which contain e.g. its title.
        document.select("header, footer")
            .filter { element -> element.parents().none { it.tagName() in contentContainers } }
            .forEach { it.remove() }
    }

    // The main element or the only article contains the content. Otherwise, the whole body is used.
    private fun getMainElement(document: Document): Element {
        document.selectFirst("main, [role=main]")?.let { return it }
        document.select("article").singleOrNull()?.let { return it }
        return document.body()
    }

    private fun toMarkdown(root: Element): String {
        val builder = MarkdownBuilder()
        NodeTraversor.traverse(builder, root)
        return builder.toString()
    }

    private class MarkdownBuilder : NodeVisitor {
        private val text = StringBuilder()

        override fun head(node: Node, depth: Int) {
            when {
                node is TextNode -> append(node.text())
                node !is Element -> return
                node.normalName().matches(heading) -> newBlock("#".repeat(node.normalName()[1].digitToInt()) + " ")
                node.normalName() == "li" -> newLine("- ")
                node.normalName() == "tr" -> newLine("|")
                node.normalName() in setOf("td", "th") -> text.append(' ')
                node.normalName() == "br" -> newLine()
                node.normalName() in blockElements -> newBlock()
            }
        }

        override fun tail(node: Node, depth: Int) {
            if (node !is Element) return
            when {
                node.normalName() in setOf("td", "th") -> text.append(" |")
                node.normalName() == "a" -> appendLink(node)
                node.normalName().matches(heading) || node.normalName() in blockElements -> newBlock()
            }
        }

        // Links are kept, since they could point to e.g. a license or the data.
        private fun appendLink(element: Element) {
            val url = element.absUrl("href")
            val isWeb = url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
            if (isWeb && element.text().isNotBlank() && url != element.text().trim()) text.append(" ($url)")
        }

        private fun append(value: String) {
            if (value.isBlank()) {
                if (text.isNotEmpty() && !text.last().isWhitespace()) text.append(' ')
                return
            }
            // Whitespace at the start of a line is not needed.
            text.append(if (text.isEmpty() || text.last().isWhitespace()) value.trimStart() else value)
        }

        private fun newLine(prefix: String = "") {
            trimEnd()
            if (text.isNotEmpty()) text.append('\n')
            text.append(prefix)
        }

        private fun newBlock(prefix: String = "") {
            trimEnd()
            if (text.isNotEmpty()) text.append("\n\n")
            text.append(prefix)
        }

        private fun trimEnd() {
            while (text.isNotEmpty() && text.last() == ' ') text.setLength(text.length - 1)
            while (text.endsWith("\n\n\n")) text.setLength(text.length - 1)
        }

        override fun toString(): String = text.toString()
            .lines()
            .joinToString("\n") { it.trimEnd() }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }
}
