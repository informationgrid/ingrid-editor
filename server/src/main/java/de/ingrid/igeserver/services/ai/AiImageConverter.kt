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

import dev.langchain4j.data.message.ImageContent
import org.apache.logging.log4j.kotlin.logger
import org.apache.tika.mime.MediaType
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import javax.imageio.ImageIO
import javax.imageio.ImageReader
import javax.imageio.stream.MemoryCacheImageInputStream
import kotlin.math.ceil
import kotlin.math.max

/**
 * Converts images to contents for the AI.
 *
 * The formats supported by AI models are sent unchanged. Other formats, e.g. TIFF, are converted to PNG.
 * Their size is reduced while reading, so that large images cannot exhaust the memory.
 */
object AiImageConverter {
    // The longest edge of converted images. Larger images are scaled down by AI models anyway.
    const val MAX_EDGE = 2048

    // Images with more pixels are rejected, since some formats are decoded in parts of the full width.
    const val MAX_PIXELS = 40_000_000L

    // Accepted by AI models, e.g. of OpenAI and Anthropic.
    private val directTypes = setOf("image/png", "image/jpeg", "image/gif", "image/webp")

    // Readable by Java, but not accepted by AI models.
    private val convertedTypes = setOf("image/tiff", "image/bmp", "image/x-ms-bmp")

    private val log = logger()

    fun isImage(type: String): Boolean = baseType(type).let { it in directTypes || it in convertedTypes }

    // Return null if the image cannot be read.
    fun convert(bytes: ByteArray, type: String): ImageContent? {
        val baseType = baseType(type)
        if (baseType in directTypes) return toContent(bytes, baseType)

        val image = read(bytes) ?: return null
        return toContent(toPng(image), "image/png")
    }

    // Only the first image is read, e.g. of TIFF files with several pages.
    private fun read(bytes: ByteArray): BufferedImage? {
        // A stream in memory, since the default stream of ImageIO creates temporary files.
        val stream = MemoryCacheImageInputStream(ByteArrayInputStream(bytes))
        val reader = ImageIO.getImageReaders(stream).asSequence().firstOrNull() ?: return null

        return try {
            reader.setInput(stream, true, true)
            read(reader)
        } catch (ex: Exception) {
            // E.g. images with data, which cannot be shown, like several bands of measured values.
            log.info("Image could not be read for the AI: ${ex.javaClass.simpleName}")
            null
        } finally {
            reader.dispose()
            stream.close()
        }
    }

    private fun read(reader: ImageReader): BufferedImage? {
        // The size is read from the header, so that the image is not decoded yet.
        val width = reader.getWidth(0)
        val height = reader.getHeight(0)
        if (width <= 0 || height <= 0 || width.toLong() * height > MAX_PIXELS) {
            log.info("Image for the AI is too large: ${width}x$height")
            return null
        }

        // Only every nth pixel is read, so that the full image is never kept in memory.
        val step = max(1, ceil(max(width, height).toDouble() / MAX_EDGE).toInt())
        val param = reader.defaultReadParam.apply { setSourceSubsampling(step, step, 0, 0) }
        return reader.read(0, param)
    }

    private fun toPng(image: BufferedImage): ByteArray {
        // Convert e.g. CMYK or 16 bit images, which are not supported by every viewer, to RGB.
        // Transparent areas are shown white instead of black.
        val rgb = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB)
        val graphics = rgb.createGraphics()
        try {
            graphics.drawImage(image, 0, 0, Color.WHITE, null)
        } finally {
            graphics.dispose()
        }

        val output = ByteArrayOutputStream()
        ImageIO.write(rgb, "png", output)
        return output.toByteArray()
    }

    // A high level of detail, since images could contain text, e.g. of scanned documents or maps.
    private fun toContent(bytes: ByteArray, type: String): ImageContent = ImageContent.from(Base64.getEncoder().encodeToString(bytes), type, ImageContent.DetailLevel.HIGH)

    private fun baseType(type: String): String = MediaType.parse(type)?.baseType?.toString() ?: type
}
