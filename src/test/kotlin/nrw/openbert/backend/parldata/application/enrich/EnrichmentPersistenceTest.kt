package nrw.openbert.backend.parldata.application.enrich

import jakarta.persistence.EntityManager
import nrw.openbert.backend.TestcontainersConfiguration
import nrw.openbert.backend.parldata.adapter.inbound.crawler.processor.BodyProcessor
import nrw.openbert.backend.parldata.adapter.inbound.crawler.processor.LocationProcessor
import nrw.openbert.backend.parldata.adapter.inbound.crawler.processor.SystemProcessor
import nrw.openbert.backend.parldata.adapter.inbound.scheduler.EnrichFailureRecorder
import nrw.openbert.backend.parldata.adapter.inbound.scheduler.ScheduleDueEnriches
import nrw.openbert.backend.parldata.adapter.outbound.client.oparl.dto.OparlBodyDto
import nrw.openbert.backend.parldata.adapter.outbound.client.oparl.dto.OparlLocationDto
import nrw.openbert.backend.parldata.adapter.outbound.client.oparl.dto.OparlSystemDto
import nrw.openbert.backend.parldata.application.port.outbound.repository.CrawlTargetRepository
import nrw.openbert.backend.parldata.application.port.outbound.repository.EnrichTargetRepository
import nrw.openbert.backend.parldata.application.port.outbound.repository.EnrichedLocationInterface
import nrw.openbert.backend.parldata.application.port.outbound.repository.RawLegislativeTermRepository
import nrw.openbert.backend.parldata.application.port.outbound.repository.RawLocationRepository
import nrw.openbert.backend.parldata.application.port.outbound.repository.ResolveTargetRepository
import nrw.openbert.backend.parldata.application.port.outbound.repository.ResolvedBodyRepository
import nrw.openbert.backend.parldata.application.port.outbound.repository.ResolvedLocationRepository
import nrw.openbert.backend.parldata.application.port.outbound.repository.ResolvedSystemRepository
import nrw.openbert.backend.parldata.application.resolve.Resolver
import nrw.openbert.backend.parldata.domain.entity.EnrichTarget
import nrw.openbert.backend.parldata.domain.entity.OparlSystem
import nrw.openbert.backend.parldata.domain.entity.embeddable.OparlResource
import nrw.openbert.backend.parldata.domain.entity.enriched.EnrichedBody
import nrw.openbert.backend.parldata.domain.entity.resolved.ResolvedBody
import nrw.openbert.backend.parldata.domain.enums.OparlType
import nrw.openbert.backend.parldata.domain.valueObject.OparlUrl
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@Import(TestcontainersConfiguration::class)
@SpringBootTest
@Transactional
class EnrichmentPersistenceTest(
    @Autowired private val enricher: Enricher,
    @Autowired private val enqueuer: EnrichTargetEnqueuer,
    @Autowired private val resolver: Resolver,
    @Autowired private val bodyProcessor: BodyProcessor,
    @Autowired private val locationProcessor: LocationProcessor,
    @Autowired private val systemProcessor: SystemProcessor,
    @Autowired private val targetRepository: EnrichTargetRepository,
    @Autowired private val resolveTargetRepository: ResolveTargetRepository,
    @Autowired private val crawlTargetRepository: CrawlTargetRepository,
    @Autowired private val rawLocationRepository: RawLocationRepository,
    @Autowired private val rawLegislativeTermRepository: RawLegislativeTermRepository,
    @Autowired private val enrichedLocationRepository: EnrichedLocationInterface,
    @Autowired private val resolvedBodyRepository: ResolvedBodyRepository,
    @Autowired private val resolvedLocationRepository: ResolvedLocationRepository,
    @Autowired private val resolvedSystemRepository: ResolvedSystemRepository,
    @Autowired private val failureRecorder: EnrichFailureRecorder,
    @Autowired private val entityManager: EntityManager,
) {
    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = [
            "f8573c97-eac8-443f-bc5d-e61f73185777 | Nevigeser Straße 307 | 42553 | Velbert |",
            "5f37b17f-74de-4940-b1ab-9f2dd7ab521a | | | |",
            "028a0258-262f-47cc-8e7f-95c97c4863da | | | 1, Am Lindenkamp 33 | Sitzungssaal",
            "b64c7df8-c0be-421b-8779-84fdcf93e080 | Donnerstraße 13 | 42555 | Velbert | Raum 41",
            "3c04fe2e-d8bc-4bf9-a9fc-caacbfa8b154 | | | " +
                "Den Sitzungsort entnehmen Sie bitte der Einladung bzw. dem Newseintrag |",
        ],
    )
    fun `issue 84 examples are persisted and resolved without changing the source`(
        id: UUID,
        streetAddress: String?,
        postalCode: String?,
        locality: String?,
        room: String?,
    ) {
        val raw = rawLocationRepository.findById(id).orElseThrow()
        val originalValues = listOf(raw.streetAddress, raw.postalCode, raw.locality, raw.room, raw.description)
        enqueuer.enqueue(raw)
        val target = targetRepository.findByRawEntityIdAndEntityType(id, OparlType.LOCATION)!!

        enricher.run(target.id)
        entityManager.flush()
        entityManager.clear()
        val enriched = enrichedLocationRepository.findById(id).orElseThrow()
        assertEquals(id, enriched.id)
        val storedOverrides = enriched.toLocationOverrides()
        // Reprocessing the same source produces the same overrides.
        enqueuer.enqueue(rawLocationRepository.findById(id).orElseThrow())
        enricher.run(target.id)
        entityManager.flush()
        entityManager.clear()
        assertEquals(storedOverrides, enrichedLocationRepository.findById(id).orElseThrow().toLocationOverrides())

        val resolveTarget = resolveTargetRepository.findByRawEntityIdAndEntityType(id, OparlType.LOCATION)!!
        resolver.run(resolveTarget.id)
        entityManager.flush()
        entityManager.clear()

        val unchangedRaw = rawLocationRepository.findById(id).orElseThrow()
        assertEquals(
            originalValues,
            listOf(
                unchangedRaw.streetAddress,
                unchangedRaw.postalCode,
                unchangedRaw.locality,
                unchangedRaw.room,
                unchangedRaw.description,
            ),
        )
        val resolved = resolvedLocationRepository.findByResource(unchangedRaw.resource)!!
        assertEquals(streetAddress, resolved.streetAddress)
        assertEquals(postalCode, resolved.postalCode)
        assertEquals(locality, resolved.locality)
        assertEquals(room, resolved.room)
        assertEquals(raw.description, resolved.description)
    }

    @Test
    fun `a corrected source clears obsolete null overrides on re-enrichment`() {
        val id = UUID.fromString("5f37b17f-74de-4940-b1ab-9f2dd7ab521a")
        val raw = rawLocationRepository.findById(id).orElseThrow()
        enqueuer.enqueue(raw)
        val target = targetRepository.findByRawEntityIdAndEntityType(id, OparlType.LOCATION)!!
        enricher.run(target.id)
        val resolveTarget = resolveTargetRepository.findByRawEntityIdAndEntityType(id, OparlType.LOCATION)!!
        resolver.run(resolveTarget.id)
        assertNull(resolvedLocationRepository.findByResource(raw.resource)!!.locality)

        raw.postalCode = "42553"
        raw.locality = "Velbert"
        enqueuer.enqueue(raw)
        enricher.run(target.id)
        resolver.run(resolveTarget.id)
        entityManager.flush()
        entityManager.clear()

        val enriched = enrichedLocationRepository.findById(id).orElseThrow()
        assertFalse(enriched.overridePostalCode)
        assertFalse(enriched.overrideLocality)
        val resolved = resolvedLocationRepository.findByResource(raw.resource)!!
        assertEquals("42553", resolved.postalCode)
        assertEquals("Velbert", resolved.locality)
    }

    @Test
    fun `crawling a location queues enrichment before resolution`() {
        val raw =
            locationProcessor.process(
                resource("location/enrichment"),
                OparlLocationDto(
                    streetAddress = "  Rathausplatz 1  ",
                    postalCode = "  12345  ",
                    bodies = listOf("https://oparl-demo.example.org/oparl/v1.1/body/123"),
                ),
            )
        entityManager.flush()
        val target = targetRepository.findByRawEntityIdAndEntityType(raw.id, OparlType.LOCATION)
        assertNotNull(target)
        assertEquals(1, target.referenceCount)
        assertNull(resolveTargetRepository.findByRawEntityIdAndEntityType(raw.id, OparlType.LOCATION))
        assertNotNull(crawlTargetRepository.findByResource(raw.resource)?.lastCrawledAt)

        enricher.run(target.id)
        entityManager.flush()
        entityManager.clear()

        val enriched = enrichedLocationRepository.findById(raw.id).orElseThrow()
        assertEquals(raw.id, enriched.id)
        assertTrue(enriched.overrideStreetAddress)
        assertEquals("Rathausplatz 1", enriched.streetAddress)
        assertTrue(enriched.overridePostalCode)
        assertEquals("12345", enriched.postalCode)
        assertEquals("  Rathausplatz 1  ", rawLocationRepository.findById(raw.id).orElseThrow().streetAddress)
        assertCompleted(target.id)
        val resolveTarget = resolveTargetRepository.findByRawEntityIdAndEntityType(raw.id, OparlType.LOCATION)
        assertNotNull(resolveTarget)
        assertEquals(1, resolveTarget.referenceCount)

        resolver.run(resolveTarget.id)
        entityManager.flush()
        entityManager.clear()
        val resolved = resolvedLocationRepository.findByResource(raw.resource)
        assertNotNull(resolved)
        assertEquals("Rathausplatz 1", resolved.streetAddress)
        assertEquals("12345", resolved.postalCode)
    }

    @Test
    fun `a body keeps its UUID until the full crawl supplies a name and keeps its slug after a rename`() {
        val source = resource("body/123")
        val existing = assertNotNull(resolvedBodyRepository.findByResource(source))

        val raw = bodyProcessor.processEmbedded(source, OparlBodyDto())
        val enrichTarget = assertNotNull(targetRepository.findByRawEntityIdAndEntityType(raw.id, OparlType.BODY))
        enricher.run(enrichTarget.id)
        val resolveTarget =
            assertNotNull(resolveTargetRepository.findByRawEntityIdAndEntityType(raw.id, OparlType.BODY))
        resolver.run(resolveTarget.id)
        entityManager.flush()
        entityManager.clear()

        assertNull(entityManager.find(EnrichedBody::class.java, raw.id)?.slug)
        assertEquals(existing.id.toString(), resolvedBodyRepository.findById(existing.id).orElseThrow().slug)

        bodyProcessor.process(resource("body/123"), OparlBodyDto(name = "Stadt Köln"))
        enricher.run(enrichTarget.id)
        entityManager.flush()
        entityManager.clear()

        assertEquals("stadt-koeln", entityManager.find(EnrichedBody::class.java, raw.id).slug)
        resolver.run(resolveTarget.id)
        entityManager.flush()
        entityManager.clear()

        assertEquals("stadt-koeln", resolvedBodyRepository.findById(existing.id).orElseThrow().slug)

        bodyProcessor.process(resource("body/123"), OparlBodyDto(name = "Stadtverwaltung Köln"))
        enricher.run(enrichTarget.id)
        resolver.run(resolveTarget.id)
        entityManager.flush()
        entityManager.clear()

        val renamed = resolvedBodyRepository.findById(existing.id).orElseThrow()
        assertEquals("Stadtverwaltung Köln", renamed.name)
        assertEquals("stadt-koeln", renamed.slug)
    }

    @Test
    fun `resolved body slugs are unique across systems`() {
        val source = resource("body/slug-collision")
        val otherSystem = OparlSystem(OparlUrl("https://another-oparl.example.org"))
        entityManager.persist(otherSystem)
        val slug = "anderstadt-stadtparlament"

        val duplicateBody = ResolvedBody(source.copy(system = otherSystem)).apply { this.slug = slug }
        val error =
            assertFailsWith<DataIntegrityViolationException> {
                resolvedBodyRepository.saveAndFlush(duplicateBody)
            }
        assertContains(error.mostSpecificCause.message.orEmpty(), "uq_oparl_resolved_body_slug")
    }

    @Test
    fun `a type without an enricher passes from crawling through enrichment to resolution`() {
        val raw =
            systemProcessor.process(
                resource("system/enrichment"),
                OparlSystemDto(name = "Source system", oparlVersion = "https://schema.oparl.org/1.1/"),
            )
        val target = targetRepository.findByRawEntityIdAndEntityType(raw.id, OparlType.SYSTEM)
        assertNotNull(target)
        assertNull(resolveTargetRepository.findByRawEntityIdAndEntityType(raw.id, OparlType.SYSTEM))

        enricher.run(target.id)

        val resolveTarget = resolveTargetRepository.findByRawEntityIdAndEntityType(raw.id, OparlType.SYSTEM)
        assertNotNull(resolveTarget)
        resolver.run(resolveTarget.id)
        entityManager.flush()
        assertEquals("Source system", resolvedSystemRepository.findByResource(raw.resource)?.name)
        assertCompleted(target.id)
    }

    @Test
    fun `re-enrichment updates an existing location and requeues resolution`() {
        val rawId = UUID.fromString("10000000-0000-4000-8000-000000000005")
        val raw = rawLocationRepository.findById(rawId).orElseThrow()
        val originalCreated = enrichedLocationRepository.findById(rawId).orElseThrow().created
        enqueuer.enqueue(raw)
        val target = targetRepository.findByRawEntityIdAndEntityType(rawId, OparlType.LOCATION)!!
        enricher.run(target.id)

        val resolveTarget = resolveTargetRepository.findByRawEntityIdAndEntityType(rawId, OparlType.LOCATION)!!
        resolver.run(resolveTarget.id)
        raw.postalCode = "  54321  "
        enqueuer.enqueue(raw)
        enricher.run(target.id)
        entityManager.flush()
        entityManager.clear()

        val enriched = enrichedLocationRepository.findById(rawId).orElseThrow()
        assertEquals(originalCreated, enriched.created)
        assertEquals("54321", enriched.postalCode)
        assertEquals(target.id, targetRepository.findByRawEntityIdAndEntityType(rawId, OparlType.LOCATION)?.id)
        assertEquals(1, resolveTargetRepository.findById(resolveTarget.id).orElseThrow().referenceCount)
        assertCompleted(target.id)

        resolver.run(resolveTarget.id)
        entityManager.flush()
        entityManager.clear()
        assertEquals("54321", resolvedLocationRepository.findByResource(raw.resource)?.postalCode)
    }

    @Test
    fun `another crawl requeues a completed enrichment target`() {
        val raw =
            rawLegislativeTermRepository
                .findById(UUID.fromString("10000000-0000-4000-8000-000000000001"))
                .orElseThrow()

        enqueuer.enqueue(raw)
        entityManager.flush()
        entityManager.clear()

        val target = targetRepository.findByRawEntityIdAndEntityType(raw.id, OparlType.LEGISLATIVE_TERM)!!
        assertEquals(UUID.fromString("40000000-0000-4000-8000-000000000001"), target.id)
        assertEquals(1, target.referenceCount)
        assertTrue(dueTargets().any { it.id == target.id })
    }

    @Test
    fun `scheduler enriches due targets inline and excludes inactive and future-scheduled targets`() {
        val due = targetRepository.save(target().enqueue())
        targetRepository.save(target())
        val future = targetRepository.save(target().enqueue().apply { scheduledAt = Instant.now().plusSeconds(3600) })
        val scheduler = ScheduleDueEnriches(targetRepository, enricher, failureRecorder)

        assertEquals(listOf(due.id), dueTargets().map { it.id })
        scheduler.run()
        entityManager.flush()
        entityManager.clear()

        assertCompleted(due.id)
        assertTrue(dueTargets().isEmpty())
        assertNull(targetRepository.findById(future.id).orElseThrow().lastEnrichedAt)
    }

    private fun dueTargets() = targetRepository.findDue(Instant.now(), PageRequest.of(0, 100))

    private fun target() = EnrichTarget(rawEntityId = UUID.randomUUID(), entityType = OparlType.PERSON)

    private fun assertCompleted(targetId: UUID) {
        val target = targetRepository.findById(targetId).orElseThrow()
        assertNotNull(target.lastEnrichedAt)
        assertEquals(0, target.referenceCount)
        assertNull(target.scheduledAt)
    }

    private fun resource(path: String): OparlResource {
        val system =
            entityManager.find(
                OparlSystem::class.java,
                UUID.fromString("9352fa21-68c6-4f4e-8832-08a0454ff179"),
            )
        return OparlResource(system, OparlUrl("https://oparl-demo.example.org/oparl/v1.1/$path"))
    }
}
