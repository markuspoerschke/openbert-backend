package nrw.openbert.backend.parldata.adapter.inbound.api.urlGenerator

import nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1.OparlAgendaItemController
import nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1.OparlBodyController
import nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1.OparlConsultationController
import nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1.OparlFileController
import nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1.OparlLegislativeTermController
import nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1.OparlLocationController
import nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1.OparlMeetingController
import nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1.OparlMembershipController
import nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1.OparlOrganizationController
import nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1.OparlPaperController
import nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1.OparlPersonController
import nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1.OparlPaginationRequestDto
import org.springframework.stereotype.Component
import org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder
import java.util.UUID
import kotlin.jvm.java

@Component
class OparlUrlGenerator {
    val organization = OparlEntityUrlGenerator(OparlOrganizationController::class.java)
    val person = OparlEntityUrlGenerator(OparlPersonController::class.java)
    val meeting = OparlEntityUrlGenerator(OparlMeetingController::class.java)
    val paper = OparlEntityUrlGenerator(OparlPaperController::class.java)
    val agendaItem = OparlEntityUrlGenerator(OparlAgendaItemController::class.java)
    val consultation = OparlEntityUrlGenerator(OparlConsultationController::class.java)
    val file = OparlEntityUrlGenerator(OparlFileController::class.java)
    val legislativeTerm = OparlEntityUrlGenerator(OparlLegislativeTermController::class.java)
    val membership = OparlEntityUrlGenerator(OparlMembershipController::class.java)
    val location = OparlEntityUrlGenerator(OparlLocationController::class.java)

    fun bodyList(request: OparlPaginationRequestDto = OparlPaginationRequestDto()): String =
        paginatedList(OparlBodyController::class.java, "list", request)

    fun body(bodyId: UUID): String =
        MvcUriComponentsBuilder
            .fromMethodName(OparlBodyController::class.java, "get", bodyId)
            .build()
            .toString()

    fun organizationMeetingList(
        bodyId: UUID,
        organizationId: UUID,
        request: OparlPaginationRequestDto = OparlPaginationRequestDto(),
    ): String =
        paginatedList(
            OparlOrganizationController::class.java,
            "listMeetings",
            request,
            bodyId,
            organizationId,
        )

    fun organizationConsultationList(
        bodyId: UUID,
        organizationId: UUID,
        request: OparlPaginationRequestDto = OparlPaginationRequestDto(),
    ): String =
        paginatedList(
            OparlOrganizationController::class.java,
            "listConsultations",
            request,
            bodyId,
            organizationId,
        )

    fun fileAccess(
        bodyId: UUID,
        fileId: UUID,
    ): String {
        // The servlet response argument is ignored when contributing URI components.
        return MvcUriComponentsBuilder
            .fromMethodName(OparlFileController::class.java, "access", bodyId, fileId, Unit)
            .build()
            .toString()
    }

    fun fileDownload(
        bodyId: UUID,
        fileId: UUID,
    ): String =
        MvcUriComponentsBuilder
            .fromMethodName(OparlFileController::class.java, "download", bodyId, fileId, Unit)
            .build()
            .toString()
}
