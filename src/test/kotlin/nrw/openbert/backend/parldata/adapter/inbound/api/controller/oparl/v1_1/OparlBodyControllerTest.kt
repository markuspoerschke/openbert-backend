package nrw.openbert.backend.parldata.adapter.inbound.api.controller.oparl.v1_1

import nrw.openbert.backend.TestcontainersConfiguration
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@Import(TestcontainersConfiguration::class)
@SpringBootTest
@AutoConfigureMockMvc
class OparlBodyControllerTest(
    @Autowired private val mockMvc: MockMvc,
) {
    private val bodyUrl = "https://example.org:8443/oparl/v1.1/body/903c26aa-dc8f-4d34-afd6-afdc5040dbd3"

    @Test
    fun `lists only resolved bodies`() {
        mockMvc
            .get("https://example.org:8443/oparl/v1.1/body?sort=id,asc")
            .andExpect {
                status { isOk() }
                jsonPath("$.id") { value("https://example.org:8443/oparl/v1.1/body?sort=id,asc") }
                jsonPath("$.type") { value("https://schema.oparl.org/1.1/List") }
                jsonPath("$.data.length()") { value(2) }
                jsonPath("$.data[0].id") { value(bodyUrl) }
                jsonPath("$.data[0].type") { value("https://schema.oparl.org/1.1/Body") }
                jsonPath("$.data[0].name") { value("Neu Offenstadt – Stadtparlament") }
                jsonPath("$.data[0].organization") { value("$bodyUrl/organization") }
                jsonPath("$.data[0].person") { value("$bodyUrl/person") }
                jsonPath("$.data[0].meeting") { value("$bodyUrl/meeting") }
                jsonPath("$.data[0].paper") { value("$bodyUrl/paper") }
                jsonPath("$.data[0].legislativeTerm.length()") { value(1) }
                jsonPath("$.data[0].legislativeTerm[0].id") {
                    value(
                        "$bodyUrl/legislativeterm/20ae1f2f-991a-4ea1-a546-27869c8c542a",
                    )
                }
                jsonPath("$.data[0].legislativeTerm[0].type") { value("https://schema.oparl.org/1.1/LegislativeTerm") }
                jsonPath("$.data[0].legislativeTerm[0].name") { value("21. Wahlperiode") }
                jsonPath("$.data[0].legislativeTerm[0].startDate") { value("2025-11-01") }
                jsonPath("$.data[0].legislativeTerm[0].endDate") { value("2030-10-31") }
                jsonPath("$.data[0].agendaItem") { value("$bodyUrl/agendaitem") }
                jsonPath("$.data[0].consultation") { value("$bodyUrl/consultation") }
                jsonPath("$.data[0].file") { value("$bodyUrl/file") }
                jsonPath("$.data[0].locationList") { value("$bodyUrl/location") }
                jsonPath("$.data[0].legislativeTermList") { value("$bodyUrl/legislativeterm") }
                jsonPath("$.data[0].membership") { value("$bodyUrl/membership") }
                jsonPath("$.pagination.currentPage") { value(1) }
                jsonPath("$.pagination.elementsPerPage") { value(25) }
                jsonPath("$.pagination.totalElements") { value(2) }
                jsonPath("$.pagination.totalPages") { value(1) }
                jsonPath("$.links.first") { value("https://example.org:8443/oparl/v1.1/body?sort=id,asc") }
                jsonPath("$.links.self") { value("https://example.org:8443/oparl/v1.1/body?sort=id,asc") }
                jsonPath("$.links.last") { value("https://example.org:8443/oparl/v1.1/body?sort=id,asc") }
                jsonPath("$.links.prev") { doesNotExist() }
                jsonPath("$.links.next") { doesNotExist() }
            }
    }

    @Test
    fun `sorts by id descending by default and allows overriding the sort order`() {
        mockMvc
            .get("https://example.org:8443/oparl/v1.1/body")
            .andExpect {
                status { isOk() }
                jsonPath("$.data.length()") { value(2) }
                jsonPath("$.data[0].id") {
                    value("https://example.org:8443/oparl/v1.1/body/ffffffff-ffff-4fff-afff-ffffffffffff")
                }
                jsonPath("$.data[1].id") { value(bodyUrl) }
                jsonPath("$.links.self") { value("https://example.org:8443/oparl/v1.1/body") }
            }

        mockMvc
            .get("https://example.org:8443/oparl/v1.1/body?sort=created,desc")
            .andExpect {
                status { isOk() }
                jsonPath("$.data.length()") { value(2) }
                jsonPath("$.links.self") {
                    value("https://example.org:8443/oparl/v1.1/body?sort=created,desc")
                }
            }

        mockMvc
            .get("https://example.org:8443/oparl/v1.1/body?sort=name")
            .andExpect {
                status { isBadRequest() }
            }
    }

    @Test
    fun `paginates bodies and returns empty page when out of range`() {
        mockMvc
            .get("https://example.org:8443/oparl/v1.1/body?page=2")
            .andExpect {
                status { isOk() }
                jsonPath("$.id") { value("https://example.org:8443/oparl/v1.1/body?page=2") }
                jsonPath("$.data.length()") { value(0) }
                jsonPath("$.pagination.currentPage") { value(2) }
                jsonPath("$.pagination.elementsPerPage") { value(25) }
                jsonPath("$.pagination.totalElements") { value(2) }
                jsonPath("$.pagination.totalPages") { value(1) }
                jsonPath("$.links.first") { value("https://example.org:8443/oparl/v1.1/body") }
                jsonPath("$.links.self") { value("https://example.org:8443/oparl/v1.1/body?page=2") }
                jsonPath("$.links.prev") { value("https://example.org:8443/oparl/v1.1/body") }
                jsonPath("$.links.last") { value("https://example.org:8443/oparl/v1.1/body") }
                jsonPath("$.links.next") { doesNotExist() }
            }
    }

    @Test
    fun `returns bad request when page number is less than 1`() {
        mockMvc
            .get("https://example.org:8443/oparl/v1.1/body?page=0")
            .andExpect {
                status { isBadRequest() }
            }

        mockMvc
            .get("https://example.org:8443/oparl/v1.1/body?page=-1")
            .andExpect {
                status { isBadRequest() }
            }
    }

    @Test
    fun `filters the body list by created_until and preserves the filter in the links`() {
        mockMvc
            .get("https://example.org:8443/oparl/v1.1/body?created_until=2026-07-22T00:00:00Z")
            .andExpect {
                status { isOk() }
                jsonPath("$.data.length()") { value(0) }
                jsonPath("$.pagination.totalElements") { value(0) }
                jsonPath("$.links.self") {
                    value("https://example.org:8443/oparl/v1.1/body?created_until=2026-07-22T00:00:00Z")
                }
            }

        mockMvc
            .get("https://example.org:8443/oparl/v1.1/body?created_until=2026-07-23T00:00:00Z")
            .andExpect {
                status { isOk() }
                jsonPath("$.data.length()") { value(2) }
            }
    }

    @Test
    fun `documents the public HTTPS server URL behind a reverse proxy`() {
        mockMvc
            .get("http://backend:8080/docs/openapi.json") {
                header("X-Forwarded-Host", "api.example.org")
                header("X-Forwarded-Proto", "https")
                header("X-Forwarded-Port", "443")
            }.andExpect {
                status { isOk() }
                jsonPath("$.servers[0].url") { value("https://api.example.org") }
            }
    }
}
