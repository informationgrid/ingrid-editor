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

import de.ingrid.igeserver.mail.EmailServiceImpl
import de.ingrid.igeserver.model.User
import de.ingrid.igeserver.services.UserManagementService
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.persistence.EntityManager
import jakarta.persistence.Query
import org.springframework.transaction.PlatformTransactionManager
import java.time.OffsetDateTime

class ExpiredDatasetsTaskTest :
    FunSpec({
        val entityManager = mockk<EntityManager>()
        val emailService = mockk<EmailServiceImpl>(relaxed = true)
        val keycloakService = mockk<UserManagementService>()
        val updatedUuids = mutableListOf<String>()

        val task = ExpiredDatasetsTask(
            entityManager,
            mockk<PlatformTransactionManager>(relaxed = true),
            mockk(relaxed = true),
            emailService,
            mockk(relaxed = true),
            mockk(relaxed = true),
            keycloakService,
            mockk(relaxed = true),
            mockk(relaxed = true),
        )

        fun dataset(uuid: String, login: String?) = ExpiredDataset(
            uuid = uuid,
            responsibleUserLogin = login,
            title = uuid,
            contentmodified = OffsetDateTime.now().minusDays(200),
        )

        fun userWithEmail(login: String, email: String) = User(login = login, email = email)

        beforeTest {
            clearAllMocks()
            updatedUuids.clear()
            val query = mockk<Query>(relaxed = true)
            every { query.setParameter(any<String>(), any()) } answers {
                if (firstArg<String>() == "uuid") updatedUuids.add(secondArg())
                query
            }
            every { entityManager.createNativeQuery(any<String>()) } returns query
            every { keycloakService.getUser("ok") } returns userWithEmail("ok", "ok@example.com")
            every { keycloakService.getUser("noMail") } returns userWithEmail("noMail", "")
            every { keycloakService.getUser("broken") } returns userWithEmail("broken", "broken@example.com")
        }

        test("user without email is skipped and does not block other recipients") {
            task.sendExpiryNotificationMails(
                listOf(dataset("a", "noMail"), dataset("b", "ok")),
                ExpiryState.EXPIRED,
                "http://localhost/cat",
                "test",
            )

            verify(exactly = 1) { emailService.sendEmail("ok@example.com", any(), any(), any()) }
            verify(exactly = 0) { emailService.sendEmail("", any(), any(), any()) }
            updatedUuids shouldContainExactlyInAnyOrder listOf("b")
        }

        test("failing mail only leaves the state of that recipient's datasets untouched") {
            every { emailService.sendEmail("broken@example.com", any(), any(), any()) } throws
                RuntimeException("SMTP rejected")

            task.sendExpiryNotificationMails(
                listOf(dataset("a", "broken"), dataset("b", "ok"), dataset("c", "ok")),
                ExpiryState.EXPIRED,
                "http://localhost/cat",
                "test",
            )

            verify(exactly = 1) { emailService.sendEmail("ok@example.com", any(), any(), any()) }
            updatedUuids shouldContainExactlyInAnyOrder listOf("b", "c")
        }

        test("unknown user does not block other recipients") {
            every { keycloakService.getUser("gone") } throws RuntimeException("User not found")

            task.sendExpiryNotificationMails(
                listOf(dataset("a", "gone"), dataset("b", "ok")),
                ExpiryState.TO_BE_EXPIRED,
                "http://localhost/cat",
                "test",
            )

            updatedUuids shouldContainExactlyInAnyOrder listOf("b")
        }

        test("datasets without responsible user are marked without sending a mail") {
            task.sendExpiryNotificationMails(
                listOf(dataset("a", null)),
                ExpiryState.EXPIRED,
                "http://localhost/cat",
                "test",
            )

            verify(exactly = 0) { emailService.sendEmail(any(), any(), any(), any()) }
            updatedUuids shouldContainExactlyInAnyOrder listOf("a")
        }
    })
