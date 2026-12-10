package nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1

import io.swagger.v3.oas.annotations.ExternalDocumentation
import io.swagger.v3.oas.annotations.tags.Tag

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@Tag(
    name = "Oparl",
    externalDocs =
        ExternalDocumentation(
            description = "Oparl Specs",
            url = "https://oparl.org/spezifikation/online-ansicht/",
        ),
)
annotation class OparlTag
