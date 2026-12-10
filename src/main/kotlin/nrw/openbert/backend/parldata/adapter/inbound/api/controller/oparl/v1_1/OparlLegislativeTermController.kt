package nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1

import jakarta.validation.Valid
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlLegislativeTermDto
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlListDto
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlPaginationRequestDto
import nrw.openbert.backend.parldata.adapter.inbound.api.error.BadRequestProblem
import nrw.openbert.backend.parldata.adapter.inbound.api.error.NotFoundProblem
import nrw.openbert.backend.parldata.adapter.inbound.api.mapper.OparlLegislativeTermMapper
import nrw.openbert.backend.parldata.adapter.inbound.api.mapper.OparlListLinksMapper
import nrw.openbert.backend.parldata.adapter.inbound.api.mapper.OparlListPaginationMapper
import nrw.openbert.backend.parldata.adapter.inbound.api.specification.toListSpecification
import nrw.openbert.backend.parldata.adapter.inbound.api.urlGenerator.OparlUrlGenerator
import nrw.openbert.backend.parldata.application.port.outbound.repository.ResolvedBodyRepository
import nrw.openbert.backend.parldata.application.port.outbound.repository.ResolvedLegislativeTermRepository
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@OparlTag
@RestController
class OparlLegislativeTermController(
    private val urlGenerator: OparlUrlGenerator,
    private val legislativeTermMapper: OparlLegislativeTermMapper,
    private val listPaginationMapper: OparlListPaginationMapper,
    private val listLinksMapper: OparlListLinksMapper,
    private val resolvedBodyRepository: ResolvedBodyRepository,
    private val resolvedLegislativeTermRepository: ResolvedLegislativeTermRepository,
) {
    @BadRequestProblem
    @NotFoundProblem
    @GetMapping("oparl/v1.1/body/{bodyId}/legislativeterm")
    fun list(
        @PathVariable bodyId: UUID,
        @ParameterObject @Valid pagination: OparlPaginationRequestDto,
    ): OparlListDto<OparlLegislativeTermDto> {
        if (!resolvedBodyRepository.existsById(bodyId)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Body $bodyId does not exist.")
        }

        val legislativeTerms =
            resolvedLegislativeTermRepository
                .findAll(pagination.toListSpecification(bodyId = bodyId), pagination.toSpringPageRequest())
                .map(legislativeTermMapper::toDto)

        return OparlListDto(
            id = urlGenerator.legislativeTerm.list(bodyId, pagination),
            data = legislativeTerms.toList(),
            pagination = listPaginationMapper.toDto(legislativeTerms),
            links =
                listLinksMapper.toDto(
                    legislativeTerms,
                    { page -> urlGenerator.legislativeTerm.list(bodyId, pagination.copy(page = page)) },
                ),
        )
    }

    @NotFoundProblem
    @GetMapping("oparl/v1.1/body/{bodyId}/legislativeterm/{legislativeTermId}")
    fun get(
        @PathVariable bodyId: UUID,
        @PathVariable legislativeTermId: UUID,
    ): OparlLegislativeTermDto {
        val legislativeTerm =
            resolvedLegislativeTermRepository
                .findByIdAndBodyId(legislativeTermId, bodyId)
                .orElseThrow {
                    ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Legislative term $legislativeTermId does not exist in body $bodyId.",
                    )
                }

        return legislativeTermMapper.toDto(legislativeTerm)
    }
}
