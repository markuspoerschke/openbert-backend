package nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1

import jakarta.validation.Valid
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlListDto
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlPaginationRequestDto
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlPersonDto
import nrw.openbert.backend.parldata.adapter.inbound.api.error.BadRequestProblem
import nrw.openbert.backend.parldata.adapter.inbound.api.error.NotFoundProblem
import nrw.openbert.backend.parldata.adapter.inbound.api.mapper.OparlListLinksMapper
import nrw.openbert.backend.parldata.adapter.inbound.api.mapper.OparlListPaginationMapper
import nrw.openbert.backend.parldata.adapter.inbound.api.mapper.OparlPersonMapper
import nrw.openbert.backend.parldata.adapter.inbound.api.specification.toListSpecification
import nrw.openbert.backend.parldata.adapter.inbound.api.urlGenerator.OparlUrlGenerator
import nrw.openbert.backend.parldata.application.port.outbound.repository.ResolvedBodyRepository
import nrw.openbert.backend.parldata.application.port.outbound.repository.ResolvedPersonRepository
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@OparlTag
@RestController
class OparlPersonController(
    private val urlGenerator: OparlUrlGenerator,
    private val personMapper: OparlPersonMapper,
    private val listPaginationMapper: OparlListPaginationMapper,
    private val listLinksMapper: OparlListLinksMapper,
    private val resolvedBodyRepository: ResolvedBodyRepository,
    private val resolvedPersonRepository: ResolvedPersonRepository,
) {
    @BadRequestProblem
    @NotFoundProblem
    @GetMapping("oparl/v1.1/body/{bodyId}/person")
    fun list(
        @PathVariable bodyId: UUID,
        @ParameterObject @Valid pagination: OparlPaginationRequestDto,
    ): OparlListDto<OparlPersonDto> {
        if (!resolvedBodyRepository.existsById(bodyId)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Body $bodyId does not exist.")
        }

        val persons =
            resolvedPersonRepository
                .findAll(pagination.toListSpecification(bodyId = bodyId), pagination.toSpringPageRequest())
                .map(personMapper::toDto)

        return OparlListDto(
            id = urlGenerator.person.list(bodyId, pagination),
            data = persons.toList(),
            pagination = listPaginationMapper.toDto(persons),
            links =
                listLinksMapper.toDto(
                    persons,
                    { page -> urlGenerator.person.list(bodyId, pagination.copy(page = page)) },
                ),
        )
    }

    @NotFoundProblem
    @GetMapping("oparl/v1.1/body/{bodyId}/person/{personId}")
    fun get(
        @PathVariable bodyId: UUID,
        @PathVariable personId: UUID,
    ): OparlPersonDto {
        val person =
            resolvedPersonRepository
                .findByIdAndBodyId(personId, bodyId)
                .orElseThrow {
                    ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Person $personId does not exist in body $bodyId.",
                    )
                }

        return personMapper.toDto(person)
    }
}
