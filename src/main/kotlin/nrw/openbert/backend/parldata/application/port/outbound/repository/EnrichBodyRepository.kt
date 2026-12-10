package nrw.openbert.backend.parldata.application.port.outbound.repository

import nrw.openbert.backend.parldata.domain.entity.enriched.EnrichedBody
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface EnrichBodyRepository : JpaRepository<EnrichedBody, UUID>
