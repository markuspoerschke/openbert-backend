package nrw.openbert.backend.parldata.adapter.inbound.api.dto.oparl.v1_1

data class OparlListPaginationDto(
    val totalElements: Int,
    val elementsPerPage: Int,
    val currentPage: Int,
    val totalPages: Int,
)
