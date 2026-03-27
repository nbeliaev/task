package dev.fr.task.controller

import com.fasterxml.jackson.databind.ObjectMapper
import dev.fr.task.dto.CreateTaskRequest
import dev.fr.task.integration.IntegrationTestBase
import org.hamcrest.Matchers.greaterThan
import org.hamcrest.Matchers.nullValue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

@Sql(scripts = ["/fixture/task.sql"])
@Sql(scripts = ["/fixture/clean.sql"], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
@DisplayName("Интеграционные тесты API задач")
class TaskControllerIT : IntegrationTestBase() {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Test
    @DisplayName("Успешное создание задачи: HTTP 201, тело с id, полями и статусом NEW")
    fun `should create task and return 201`() {
        val request = CreateTaskRequest(
            title = "Prepare report",
            description = "Monthly financial report"
        )

        val mvcResult = mockMvc.perform(
            post("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(request().asyncStarted())
            .andReturn()

        mockMvc.perform(asyncDispatch(mvcResult))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").value(greaterThan(0)))
            .andExpect(jsonPath("$.title").value("Prepare report"))
            .andExpect(jsonPath("$.description").value("Monthly financial report"))
            .andExpect(jsonPath("$.status").value("NEW"))
            .andExpect(jsonPath("$.createdAt").exists())
            .andExpect(jsonPath("$.updatedAt").value(nullValue()))
    }

    @Test
    @DisplayName("GET /api/tasks без query: дефолты page=0, size=10")
    fun `should list tasks with default pagination`() {
        val mvcResult = mockMvc.perform(get("/api/tasks"))
            .andExpect(request().asyncStarted())
            .andReturn()

        mockMvc.perform(asyncDispatch(mvcResult))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(10))
            .andExpect(jsonPath("$.totalElements").value(9))
            .andExpect(jsonPath("$.totalPages").value(1))
            .andExpect(jsonPath("$.content.length()").value(9))
            .andExpect(jsonPath("$.content[0].title").value("B"))
            .andExpect(jsonPath("$.content[1].title").value("t2"))
    }

    @Test
    @DisplayName("GET /api/tasks: порядок по createdAt DESC и фильтр status")
    fun `should return sorted page with optional status filter`() {
        val mvcResult = mockMvc.perform(
            get("/api/tasks")
                .param("page", "0")
                .param("size", "10")
                .param("status", "IN_PROGRESS")
        )
            .andExpect(request().asyncStarted())
            .andReturn()

        mockMvc.perform(asyncDispatch(mvcResult))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].title").value("newer"))
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.totalPages").value(1))
    }
}
