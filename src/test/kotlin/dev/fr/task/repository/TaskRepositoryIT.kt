package dev.fr.task.repository

import dev.fr.task.integration.IntegrationTestBase
import dev.fr.task.model.Task
import dev.fr.task.model.TaskStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.simple.JdbcClient
import java.time.LocalDateTime

@DisplayName("Интеграционные тесты TaskRepository (БД PostgreSQL)")
class TaskRepositoryIT : IntegrationTestBase() {

    @Autowired
    private lateinit var taskRepository: TaskRepository

    @Autowired
    private lateinit var jdbcClient: JdbcClient

    @Test
    @DisplayName("save: запись в БД и возврат сущности с id и всеми переданными полями")
    fun `should save task and return populated task`() {
        val now = LocalDateTime.of(2026, 3, 26, 12, 0, 0)
        val input = Task(
            id = null,
            title = "Prepare report",
            description = "Monthly financial report",
            status = TaskStatus.NEW,
            createdAt = now,
            updatedAt = now
        )

        val saved = taskRepository.save(input)

        assertNotNull(saved.id)
        assertEquals("Prepare report", saved.title)
        assertEquals("Monthly financial report", saved.description)
        assertEquals(TaskStatus.NEW, saved.status)
        assertEquals(now, saved.createdAt)
        assertEquals(now, saved.updatedAt)
    }

    @Test
    @DisplayName("save: null description сохраняется в колонке как SQL NULL")
    fun `should save null description as null`() {
        val now = LocalDateTime.of(2026, 3, 26, 12, 0, 0)
        val input = Task(
            id = null,
            title = "Prepare report",
            description = null,
            status = TaskStatus.NEW,
            createdAt = now,
            updatedAt = now
        )

        val saved = taskRepository.save(input)

        val nullDescriptionCount = jdbcClient.sql("SELECT COUNT(*) FROM task WHERE id = :id AND description IS NULL")
            .param("id", saved.id)
            .query(Int::class.java)
            .single()

        assertEquals(1, nullDescriptionCount)
    }
}
