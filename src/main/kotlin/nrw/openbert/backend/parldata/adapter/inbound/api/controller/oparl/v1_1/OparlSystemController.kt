package nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1

import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlSystemDto
import nrw.openbert.backend.parldata.adapter.inbound.api.urlGenerator.OparlUrlGenerator
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.support.ServletUriComponentsBuilder

@OparlTag
@RestController
class OparlSystemController(
    private val urlGenerator: OparlUrlGenerator,
) {
    @GetMapping("oparl/v1.1/system")
    fun get(): OparlSystemDto {
        val baseUrl =
            ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .build()
                .toUriString()

        return OparlSystemDto(
            "$baseUrl/oparl/v1.1/system",
            "https://schema.oparl.org/1.1/System",
            "https://schema.oparl.org/1.1/",
            urlGenerator.bodyList(),
            name = "Openbert",
        )
    }
}
