package nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1

import jakarta.validation.Valid
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlAgendaItemDto
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlListDto
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlPaginationRequestDto
import nrw.openbert.backend.parldata.adapter.inbound.api.error.BadRequestProblem
import nrw.openbert.backend.parldata.adapter.inbound.api.error.NotFoundProblem
import nrw.openbert.backend.parldata.adapter.inbound.api.mapper.OparlAgendaItemMapper
import nrw.openbert.backend.parldata.adapter.inbound.api.mapper.OparlListLinksMapper
import nrw.openbert.backend.parldata.adapter.inbound.api.mapper.OparlListPaginationMapper
import nrw.openbert.backend.parldata.adapter.inbound.api.specification.toListSpecification
import nrw.openbert.backend.parldata.adapter.inbound.api.urlGenerator.OparlUrlGenerator
import nrw.openbert.backend.parldata.application.port.outbound.repository.ResolvedAgendaItemRepository
import nrw.openbert.backend.parldata.application.port.outbound.repository.ResolvedBodyRepository
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@OparlTag
@RestController
class OparlAgendaItemController(
    private val urlGenerator: OparlUrlGenerator,
    private val agendaItemMapper: OparlAgendaItemMapper,
    private val listPaginationMapper: OparlListPaginationMapper,
    private val listLinksMapper: OparlListLinksMapper,
    private val resolvedBodyRepository: ResolvedBodyRepository,
    private val resolvedAgendaItemRepository: ResolvedAgendaItemRepository,
) {
    @BadRequestProblem
    @NotFoundProblem
    @GetMapping("oparl/v1.1/body/{bodyId}/agendaitem")
    fun list(
        @PathVariable bodyId: UUID,
        @ParameterObject @Valid pagination: OparlPaginationRequestDto,
    ): OparlListDto<OparlAgendaItemDto> {
        if (!resolvedBodyRepository.existsById(bodyId)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Body $bodyId does not exist.")
        }

        val agendaItems =
            resolvedAgendaItemRepository
                .findAll(pagination.toListSpecification(bodyId = bodyId), pagination.toSpringPageRequest())
                .map(agendaItemMapper::toDto)

        return OparlListDto(
            id = urlGenerator.agendaItem.list(bodyId, pagination),
            data = agendaItems.toList(),
            pagination = listPaginationMapper.toDto(agendaItems),
            links =
                listLinksMapper.toDto(
                    agendaItems,
                    { page -> urlGenerator.agendaItem.list(bodyId, pagination.copy(page = page)) },
                ),
        )
    }

    @NotFoundProblem
    @GetMapping("oparl/v1.1/body/{bodyId}/agendaitem/{agendaItemId}")
    fun get(
        @PathVariable bodyId: UUID,
        @PathVariable agendaItemId: UUID,
    ): OparlAgendaItemDto {
        val agendaItem =
            resolvedAgendaItemRepository
                .findByIdAndBodyId(agendaItemId, bodyId)
                .orElseThrow {
                    ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Agenda item $agendaItemId does not exist in body $bodyId.",
                    )
                }

        return agendaItemMapper.toDto(agendaItem)
    }
}
