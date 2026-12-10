package nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1

import jakarta.validation.Valid
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlBodyDto
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlListDto
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlPaginationRequestDto
import nrw.openbert.backend.parldata.adapter.inbound.api.error.BadRequestProblem
import nrw.openbert.backend.parldata.adapter.inbound.api.error.NotFoundProblem
import nrw.openbert.backend.parldata.adapter.inbound.api.mapper.OparlBodyMapper
import nrw.openbert.backend.parldata.adapter.inbound.api.mapper.OparlListLinksMapper
import nrw.openbert.backend.parldata.adapter.inbound.api.mapper.OparlListPaginationMapper
import nrw.openbert.backend.parldata.adapter.inbound.api.specification.toListSpecification
import nrw.openbert.backend.parldata.adapter.inbound.api.urlGenerator.OparlUrlGenerator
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
class OparlBodyController(
    private val urlGenerator: OparlUrlGenerator,
    private val bodyMapper: OparlBodyMapper,
    private val listPaginationMapper: OparlListPaginationMapper,
    private val listLinksMapper: OparlListLinksMapper,
    private val resolvedBodyRepository: ResolvedBodyRepository,
) {
    @BadRequestProblem
    @GetMapping("oparl/v1.1/body")
    fun list(
        @ParameterObject @Valid pagination: OparlPaginationRequestDto,
    ): OparlListDto<OparlBodyDto> {
        val bodies =
            resolvedBodyRepository
                .findAll(pagination.toListSpecification(), pagination.toSpringPageRequest())
                .map(bodyMapper::toDto)

        return OparlListDto(
            id = urlGenerator.bodyList(pagination),
            data = bodies.toList(),
            pagination = listPaginationMapper.toDto(bodies),
            links =
                listLinksMapper.toDto(
                    bodies,
                    { page -> urlGenerator.bodyList(pagination.copy(page = page)) },
                ),
        )
    }

    @NotFoundProblem
    @GetMapping("oparl/v1.1/body/{id}")
    fun get(
        @PathVariable id: UUID,
    ): OparlBodyDto {
        val resolvedBody =
            resolvedBodyRepository
                .findById(id)
                .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Body xxx with id '$id' not found") }

        return bodyMapper.toDto(resolvedBody)
    }
}
