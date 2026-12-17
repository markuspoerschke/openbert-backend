package nrw.openbert.backend.parldata.application.enrich

import nrw.openbert.backend.parldata.application.port.outbound.repository.EnrichBodyRepository
import nrw.openbert.backend.parldata.application.port.outbound.repository.RawBodyRepository
import nrw.openbert.backend.parldata.domain.entity.AbstractOparlEntity
import nrw.openbert.backend.parldata.domain.entity.enriched.EnrichedBody
import nrw.openbert.backend.parldata.domain.entity.raw.RawBody
import nrw.openbert.backend.parldata.domain.enums.OparlType
import nrw.openbert.backend.shared.application.port.outbound.Slugger
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class BodyEnricher(
    private val rawBodyRepository: RawBodyRepository,
    private val enrichBodyRepository: EnrichBodyRepository,
    private val slugger: Slugger,
) : EntityEnricher {
    override val entityType: OparlType
        get() = OparlType.BODY

    override fun enrich(rawEntityId: UUID) {
        val rawBody =
            rawBodyRepository.findById(rawEntityId).orElseThrow {
                IllegalArgumentException("Raw body with id $rawEntityId not found")
            }

        if (rawBody.name == AbstractOparlEntity.UNKNOWN) return

        val enrichedBody = findOrCreateEnrichedBody(rawBody)

        if (enrichedBody.slug == null) {
            // shortcut: A duplicate slug causes a database exception and stalls resolution.
            // Generate a unique alternative when collision handling is added.
            enrichedBody.assignSlug(slugger.slug(rawBody.name))
            enrichBodyRepository.save(enrichedBody)
        }
    }

    private fun findOrCreateEnrichedBody(rawBody: RawBody): EnrichedBody =
        enrichBodyRepository.findById(rawBody.id).orElseGet {
            EnrichedBody.fromRaw(rawBody)
        }
}
