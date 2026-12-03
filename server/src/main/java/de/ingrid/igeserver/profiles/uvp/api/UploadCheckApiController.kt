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
package de.ingrid.igeserver.profiles.uvp.api

import de.ingrid.igeserver.model.JobCommand
import de.ingrid.igeserver.profiles.uvp.tasks.UploadCheckTask
import de.ingrid.igeserver.services.CatalogService
import de.ingrid.igeserver.services.SchedulerService
import org.quartz.JobDataMap
import org.quartz.JobKey
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

@RestController
@RequestMapping(path = ["/api/uvp/upload-check"])
class UploadCheckApiController(
    val catalogService: CatalogService,
    val scheduler: SchedulerService,
) : UploadCheckApi {

    override fun checkUploads(principal: Principal, command: JobCommand): ResponseEntity<Unit> {
        val catalogId = catalogService.getCurrentCatalogForPrincipal(principal)
        val jobDataMap = JobDataMap().apply {
            put("catalogId", catalogId)
        }
        val jobKey = JobKey.jobKey(UploadCheckTask.JOB_KEY, catalogId)
        scheduler.handleJobWithCommand(command, UploadCheckTask::class.java, jobKey, jobDataMap)

        return ResponseEntity.ok().build()
    }
}
