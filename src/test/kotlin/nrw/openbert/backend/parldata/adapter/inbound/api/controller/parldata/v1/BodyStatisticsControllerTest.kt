package nrw.openbert.backend.parldata.adapter.inbound.api.controller.parldata.v1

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
class BodyStatisticsControllerTest(
    @Autowired private val mockMvc: MockMvc,
) {
    private val bodyUrl = "https://example.org:8443/parldata/v1/body/903c26aa-dc8f-4d34-afd6-afdc5040dbd3"

    @Test
    fun `counts only non-deleted resources belonging to the requested body`() {
        mockMvc.get("$bodyUrl/statistics").andExpect {
            status { isOk() }
            jsonPath("$.persons") { value(1) }
            jsonPath("$.organizations") { value(2) }
            jsonPath("$.paper") { value(1) }
            jsonPath("$.files") { value(1) }
            jsonPath("$.meetings") { value(1) }
            jsonPath("$.agendaItems") { value(2) }
            jsonPath("$.locations") { value(1) }
            jsonPath("$.consultations") { value(1) }
            jsonPath("$.legislativeTerms") { value(1) }
            jsonPath("$.memberships") { value(1) }
        }

        mockMvc.get("/parldata/v1/body/ffffffff-ffff-4fff-afff-ffffffffffff/statistics").andExpect {
            status { isOk() }
            jsonPath("$.persons") { value(0) }
            jsonPath("$.organizations") { value(0) }
            jsonPath("$.paper") { value(0) }
            jsonPath("$.files") { value(2) }
            jsonPath("$.meetings") { value(0) }
            jsonPath("$.agendaItems") { value(0) }
            jsonPath("$.locations") { value(0) }
            jsonPath("$.consultations") { value(0) }
            jsonPath("$.legislativeTerms") { value(0) }
            jsonPath("$.memberships") { value(0) }
        }
    }

    @Test
    fun `returns not found for statistics of an unknown body`() {
        mockMvc.get("/parldata/v1/body/00000000-0000-4000-8000-000000000000/statistics").andExpect {
            status { isNotFound() }
        }
    }

    @Test
    fun `documents body statistics in OpenAPI`() {
        val responses = "$.paths['/parldata/v1/body/{bodyId}/statistics'].get.responses"
        mockMvc.get("/docs/openapi.json").andExpect {
            status { isOk() }
            jsonPath("$responses['200'].content['application/json'].schema['\$ref']") {
                value("#/components/schemas/BodyStatisticsDto")
            }
            jsonPath("$responses['404'].content['application/problem+json']") { exists() }
        }
    }
}
