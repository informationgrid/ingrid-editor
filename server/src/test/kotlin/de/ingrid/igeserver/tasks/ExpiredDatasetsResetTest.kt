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

import IntegrationTest
import de.ingrid.igeserver.persistence.postgresql.jpa.model.ige.Catalog
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import jakarta.persistence.EntityManager
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional
import java.time.OffsetDateTime

@Transactional
class ExpiredDatasetsResetTest : IntegrationTest() {

    @Autowired
    private lateinit var entityManager: EntityManager

    @Autowired
    private lateinit var task: ExpiredDatasetsTask

    private val now: OffsetDateTime = OffsetDateTime.now()

    @Test
    fun `published version modified after last notification is reset`() {
        addWrapper(30100, ExpiryState.EXPIRED, lastExpiry = now.minusDays(10))
        addDocument(30100, "PUBLISHED", contentModified = now.minusDays(1))

        runReset()

        stateOf(30100) shouldBe ExpiryState.INITIAL.value
        lastExpiryOf(30100).shouldBeNull()
    }

    @Test
    fun `republished dataset is reset although the published version is a different row`() {
        addWrapper(30200, ExpiryState.EXPIRED, lastExpiry = now.minusDays(10))
        addDocument(30200, "ARCHIVED", contentModified = now.minusDays(300), isLatest = false)
        addDocument(30201, "PUBLISHED", contentModified = now.minusDays(1), uuidOf = 30200)

        runReset()

        stateOf(30200) shouldBe ExpiryState.INITIAL.value
    }

    @Test
    fun `warned dataset modified after the warning is reset`() {
        addWrapper(30300, ExpiryState.TO_BE_EXPIRED, lastExpiry = now.minusDays(10))
        addDocument(30300, "PUBLISHED", contentModified = now.minusDays(1))

        runReset()

        stateOf(30300) shouldBe ExpiryState.INITIAL.value
    }

    @Test
    fun `newer draft on top of an outdated published version does not reset`() {
        addWrapper(30400, ExpiryState.EXPIRED, lastExpiry = now.minusDays(10))
        addDocument(30400, "PUBLISHED", contentModified = now.minusDays(300), isLatest = false)
        addDocument(30401, "DRAFT_AND_PUBLISHED", contentModified = now.minusDays(1), uuidOf = 30400)

        runReset()

        stateOf(30400) shouldBe ExpiryState.EXPIRED.value
        lastExpiryOf(30400).shouldNotBeNull()
    }

    @Test
    fun `pending version on top of an outdated published version does not reset`() {
        addWrapper(30500, ExpiryState.EXPIRED, lastExpiry = now.minusDays(10))
        addDocument(30500, "PUBLISHED", contentModified = now.minusDays(300), isLatest = false)
        addDocument(30501, "PENDING", contentModified = now.minusDays(1), uuidOf = 30500)

        runReset()

        stateOf(30500) shouldBe ExpiryState.EXPIRED.value
    }

    @Test
    fun `unchanged expired dataset keeps its state`() {
        addWrapper(30600, ExpiryState.EXPIRED, lastExpiry = now.minusDays(10))
        addDocument(30600, "PUBLISHED", contentModified = now.minusDays(300))

        runReset()

        stateOf(30600) shouldBe ExpiryState.EXPIRED.value
        lastExpiryOf(30600).shouldNotBeNull()
    }

    @Test
    fun `legacy expired dataset without last expiry time is left untouched`() {
        addWrapper(30700, ExpiryState.EXPIRED, lastExpiry = null)
        addDocument(30700, "PUBLISHED", contentModified = now.minusDays(1))

        runReset()

        stateOf(30700) shouldBe ExpiryState.EXPIRED.value
    }

    @Test
    fun `datasets of other catalogs are not reset`() {
        addWrapper(30800, ExpiryState.EXPIRED, lastExpiry = now.minusDays(10), catalogId = 101)
        addDocument(30800, "PUBLISHED", contentModified = now.minusDays(1), catalogId = 101)

        runReset()

        stateOf(30800) shouldBe ExpiryState.EXPIRED.value
    }

    private fun runReset() {
        task.resetExpiryStateOfModifiedDatasets(entityManager.find(Catalog::class.java, 100))
        entityManager.clear()
    }

    private fun addWrapper(id: Int, state: ExpiryState, lastExpiry: OffsetDateTime?, catalogId: Int = 100) {
        entityManager.createNativeQuery(
            """INSERT INTO document_wrapper (id, catalog_id, uuid, type, category, deleted, path, expiry_state, last_expiry_time)
               VALUES (:id, :catalogId, :uuid, 'UvpApprovalProcedureDoc', 'data', 0, CAST('{}' AS text[]), :state,
                       CAST(:lastExpiry AS timestamptz))""",
        ).setParameter("id", id).setParameter("catalogId", catalogId).setParameter("uuid", "uuid-$id")
            .setParameter("state", state.value).setParameter("lastExpiry", lastExpiry)
            .executeUpdate()
    }

    private fun addDocument(
        id: Int,
        state: String,
        contentModified: OffsetDateTime,
        isLatest: Boolean = true,
        uuidOf: Int = id,
        catalogId: Int = 100,
    ) {
        entityManager.createNativeQuery(
            """INSERT INTO document (id, catalog_id, uuid, type, title, data, version, is_latest, state, contentmodified)
               VALUES (:id, :catalogId, :uuid, 'UvpApprovalProcedureDoc', :title, CAST('{}' AS jsonb), 0, :isLatest,
                       :state, :contentModified)""",
        ).setParameter("id", id).setParameter("catalogId", catalogId).setParameter("uuid", "uuid-$uuidOf")
            .setParameter("title", "Dataset $id").setParameter("isLatest", isLatest)
            .setParameter("state", state).setParameter("contentModified", contentModified)
            .executeUpdate()
    }

    private fun stateOf(id: Int): Int = (
        entityManager.createNativeQuery("SELECT expiry_state FROM document_wrapper WHERE id = :id")
            .setParameter("id", id).singleResult as Number
        ).toInt()

    private fun lastExpiryOf(id: Int): Any? = entityManager.createNativeQuery("SELECT last_expiry_time FROM document_wrapper WHERE id = :id")
        .setParameter("id", id).singleResult
}
