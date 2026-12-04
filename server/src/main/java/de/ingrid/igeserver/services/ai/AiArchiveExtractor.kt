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

import de.ingrid.igeserver.services.ai.model.AiSource
import org.apache.logging.log4j.kotlin.logger
import java.io.ByteArrayInputStream
import java.io.IOException
import java.nio.charset.Charset
import java.util.zip.ZipInputStream

/**
 * Extracts the files of zip archives, so that they are used as separate sources.
 *
 * Archives within archives are not extracted, so they are rejected as unsupported files.
 * Invalid archives, e.g. damaged or encrypted ones, are kept as they are, so that they are rejected as well.
 */
object AiArchiveExtractor {
    // Limits the number of sources and the effort for archives with many small files.
    const val MAX_ENTRIES = 50

    // Names are encoded in CP437 unless the archive specifies UTF-8, see the specification of the zip format.
    private val defaultCharset = Charset.forName("IBM437")

    // Office documents, e.g. DOCX or ODT, are zip files with these entries and must not be extracted.
    private val documentMarkers = setOf("[Content_Types].xml", "mimetype")

    private val log = logger()

    /**
     * Returns the files of an archive or the source itself, if it is not an archive.
     * The size of the returned sources is consumed from the [budget].
     */
    fun expand(source: AiSource, budget: AiSourceBudget): List<AiSource> {
        val sources = if (AiSourceTypes.isZip(AiSourceTypes.detect(source))) {
            extract(source, budget.remaining) ?: listOf(source)
        } else {
            listOf(source)
        }

        budget.consume(sources.sumOf { it.content.size.toLong() })
        return sources
    }

    /**
     * Return null if the archive is invalid or a document.
     * Further directories and zips are ignored.
     */
    private fun extract(archive: AiSource, maxSize: Long): List<AiSource>? {
        val sources = mutableListOf<AiSource>()
        var remainingSize = maxSize

        try {
            ZipInputStream(ByteArrayInputStream(archive.content), defaultCharset).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.name in documentMarkers) return null
                    if (entry.isDirectory || isIgnored(entry.name)) continue

                    if (sources.size >= MAX_ENTRIES) {
                        log.info("Archive for the AI contains more than $MAX_ENTRIES files")
                        return null
                    }

                    // Limit the uncompressed size and do not rely on the size specified by the archive.
                    val content = zip.readNBytes(Math.toIntExact(remainingSize + 1))
                    if (content.size > remainingSize) throw AiSourceException.tooLarge()
                    remainingSize -= content.size

                    sources.add(AiSource.fromArchiveEntry(archive, entry.name, content))
                }
            }
        } catch (ex: IOException) {
            log.info("Archive for the AI could not be extracted: ${ex.javaClass.simpleName}")
            return null
        } catch (ex: IllegalArgumentException) {
            // Thrown for names, which are not encoded in UTF-8 as specified.
            log.info("Archive for the AI could not be extracted: ${ex.javaClass.simpleName}")
            return null
        }

        return sources.takeIf { it.isNotEmpty() }
    }

    // Metadata of operating systems, e.g. "__MACOSX/" or ".DS_Store", which is not part of the content.
    private fun isIgnored(name: String): Boolean = name.split('/').any { it == "__MACOSX" || it.startsWith(".") }
}
