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
package de.ingrid.igeserver.profiles.uvp.tasks

import de.ingrid.igeserver.api.messaging.JobsNotifier
import de.ingrid.igeserver.api.messaging.Message
import de.ingrid.igeserver.api.messaging.MessageTarget
import de.ingrid.igeserver.api.messaging.NotificationType
import de.ingrid.igeserver.profiles.uvp.UvpReferenceHandler
import de.ingrid.igeserver.profiles.uvp.api.UploadCheckReport
import de.ingrid.igeserver.tasks.quartz.IgeJob
import de.ingrid.igeserver.utils.DocumentLinks
import de.ingrid.mdek.upload.storage.impl.FileSystemStorage
import org.apache.logging.log4j.kotlin.logger
import org.quartz.JobExecutionContext
import org.quartz.PersistJobDataAfterExecution
import org.springframework.stereotype.Component
import java.util.*

@Component
@PersistJobDataAfterExecution
class UploadCheckTask(
    private val notifier: JobsNotifier,
    private val referenceHandler: UvpReferenceHandler,
    private val fileStore: FileSystemStorage,
) : IgeJob() {

    companion object {
        const val JOB_KEY = "uvp-upload-check"
    }

    override val log = logger()

    override fun run(context: JobExecutionContext) {
        val catalogId = context.mergedJobDataMap.getString("catalogId")
        val notificationTarget = MessageTarget(NotificationType.UVP_UPLOAD_CHECK, catalogId)
        val message = Message()

        try {
            notifier.sendMessage(notificationTarget, message.apply { this.message = "Started upload check" })

            val uploads = getUploads(catalogId)
            val report = mutableListOf<UploadCheckReport>()
            uploads.forEachIndexed { index, upload ->
                val exists = fileStore.exists(upload.doc.catalogId, "", upload.doc.docUuid, upload.uri) ||
                    fileStore.isArchived(upload.doc.catalogId, upload.doc.docUuid, upload.uri)
                report.add(
                    UploadCheckReport(
                        upload.doc.catalogId,
                        upload.uri,
                        exists,
                        upload.doc.docUuid,
                        upload.state,
                    ),
                )

                message.progress = ((index + 1) / uploads.size.toDouble() * 100).toInt()
                notifier.sendMessage(notificationTarget, message)
            }

            message.apply {
                this.message = "Finished upload check"
                this.report = report
                this.progress = 100
                this.endTime = Date()
            }
            finishJob(context, message)
            notifier.sendMessage(notificationTarget, message)
        } catch (ex: Exception) {
            log.error("Error running UVP upload check for catalog '$catalogId'", ex)
            notifier.endMessage(
                notificationTarget,
                message.apply { this.errors.add("Exception occurred: ${ex.message}") },
            )
            finishJob(context, message)
            throw ex
        }
    }

    private fun getUploads(catalogId: String): List<UploadReference> {
        val uploads = mutableListOf<UploadReference>()
        referenceHandler.getPublishedDocumentsByCatalog(catalogId = catalogId).forEach { doc ->
            doc.docs.forEach { uploads.add(UploadReference(doc, it.uri, "published")) }
        }
        referenceHandler.getDraftAndPendingDocumentsByCatalog(catalogId = catalogId).forEach { doc ->
            doc.docs.forEach { uploads.add(UploadReference(doc, it.uri, "draft")) }
        }
        return uploads
    }

    private data class UploadReference(
        val doc: DocumentLinks,
        val uri: String,
        val state: String,
    )
}
