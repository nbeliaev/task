package dev.fr.task.controller

import com.fasterxml.jackson.databind.ObjectMapper
import dev.fr.task.dto.CreateTaskRequest
import dev.fr.task.dto.UpdateTaskStatusRequest
import dev.fr.task.integration.IntegrationTestBase
import dev.fr.task.model.TaskStatus
import org.hamcrest.Matchers.greaterThan
import org.hamcrest.Matchers.notNullValue
import org.hamcrest.Matchers.nullValue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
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
    @DisplayName("Успешное создание задачи")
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

    @Test
    @DisplayName("GET /api/tasks/{id}: 200 и тело задачи")
    fun `should return task by id`() {
        val request = CreateTaskRequest(title = "Read-only task", description = null)
        val createResult = mockMvc.perform(
            post("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(request().asyncStarted())
            .andReturn()
        val createdJson = mockMvc.perform(asyncDispatch(createResult))
            .andExpect(status().isCreated)
            .andReturn().response.contentAsString
        val id = objectMapper.readTree(createdJson).get("id").asLong()

        val mvcResult = mockMvc.perform(get("/api/tasks/$id"))
            .andExpect(request().asyncStarted())
            .andReturn()

        mockMvc.perform(asyncDispatch(mvcResult))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.title").value("Read-only task"))
            .andExpect(jsonPath("$.status").value("NEW"))
    }

    @Test
    @DisplayName("GET /api/tasks/{id}: 404 если задачи нет")
    fun `should return 404 when task not found`() {
        val mvcResult = mockMvc.perform(get("/api/tasks/2147483647"))
            .andExpect(request().asyncStarted())
            .andReturn()

        mockMvc.perform(asyncDispatch(mvcResult))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.message").value("Task not found: 2147483647"))
    }

    @Test
    @DisplayName("PATCH /api/tasks/{id}/status")
    fun `should patch task status`() {
        val body = objectMapper.writeValueAsString(UpdateTaskStatusRequest(TaskStatus.DONE))
        val mvcResult = mockMvc.perform(
            patch("/api/tasks/1/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        )
            .andExpect(request().asyncStarted())
            .andReturn()

        mockMvc.perform(asyncDispatch(mvcResult))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.title").value("older"))
            .andExpect(jsonPath("$.status").value("DONE"))
            .andExpect(jsonPath("$.updatedAt").exists())
            .andExpect(jsonPath("$.updatedAt").value(notNullValue()))
    }

    @Test
    @DisplayName("DELETE /api/tasks/{id}: 204 No Content")
    fun `should delete task and return 204`() {
        val mvcResult = mockMvc.perform(delete("/api/tasks/1"))
            .andExpect(request().asyncStarted())
            .andReturn()

        mockMvc.perform(asyncDispatch(mvcResult))
            .andExpect(status().isNoContent)
    }
}
