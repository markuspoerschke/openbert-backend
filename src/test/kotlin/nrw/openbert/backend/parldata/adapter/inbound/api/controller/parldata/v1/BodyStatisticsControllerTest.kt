package nrw.openbert.backend.parldata.adapter.inbound.api.controller.parldata.v1

import nrw.openbert.backend.TestcontainersConfiguration
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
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
    fun `looks up body statistics by slug`() {
        mockMvc.get("/parldata/v1/body/anderstadt-stadtparlament/statistics").andExpect {
            status { isOk() }
            jsonPath("$.files") { value(2) }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["00000000-0000-4000-8000-000000000000", "unknown-body"])
    fun `returns not found for statistics of an unknown body`(identifier: String) {
        mockMvc.get("/parldata/v1/body/$identifier/statistics").andExpect {
            status { isNotFound() }
            content { contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.detail") { value("Body $identifier does not exist.") }
        }
    }

    @Test
    fun `documents body statistics in OpenAPI`() {
        val operation = "$.paths['/parldata/v1/body/{body}/statistics'].get"
        val responses = "$operation.responses"
        mockMvc.get("/docs/openapi.json").andExpect {
            status { isOk() }
            jsonPath("$operation.parameters.length()") { value(1) }
            jsonPath("$operation.parameters[0].name") { value("body") }
            jsonPath("$operation.parameters[0].description") { value("OpenBERT OParl body UUID or slug") }
            jsonPath("$operation.parameters[0].in") { value("path") }
            jsonPath("$operation.parameters[0].required") { value(true) }
            jsonPath("$operation.parameters[0].schema.type") { value("string") }
            jsonPath("$responses['200'].content['application/json'].schema['\$ref']") {
                value("#/components/schemas/BodyStatisticsDto")
            }
            jsonPath("$responses['404'].content['application/problem+json']") { exists() }
        }
    }
}
