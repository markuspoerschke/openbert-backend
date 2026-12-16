package nrw.openbert.backend.parldata.adapter.inbound.api.controller.parldata.v1

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.parldata.v1.BodyStatisticsDto
import nrw.openbert.backend.parldata.adapter.inbound.api.error.NotFoundProblem
import nrw.openbert.backend.parldata.application.port.outbound.repository.ResolvedBodyRepository
import nrw.openbert.backend.parldata.domain.entity.resolved.ResolvedBody
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@Tag(name = "Parldata")
@RestController
class BodyStatisticsController(
    private val resolvedBodyRepository: ResolvedBodyRepository,
) {
    @Operation(
        summary = "Resource statistics for the body",
        description = "Counts resolved, non-deleted records in the body's default OParl resource lists.",
    )
    @ApiResponse(responseCode = "200", description = "Record counts by OParl resource type", useReturnTypeSchema = true)
    @NotFoundProblem
    @GetMapping("parldata/v1/body/{body}/statistics")
    fun getStatistics(
        @BodyPathVariable body: ResolvedBody,
    ): BodyStatisticsDto {
        val counts =
            resolvedBodyRepository.findResourceCounts(body.id)
                ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Body ${body.id} does not exist.")

        return BodyStatisticsDto(
            persons = counts.persons,
            organizations = counts.organizations,
            paper = counts.papers,
            files = counts.files,
            meetings = counts.meetings,
            agendaItems = counts.agendaItems,
            locations = counts.locations,
            consultations = counts.consultations,
            legislativeTerms = counts.legislativeTerms,
            memberships = counts.memberships,
        )
    }
}
