package dev.fr.task.repository

import dev.fr.task.integration.IntegrationTestBase
import dev.fr.task.model.Task
import dev.fr.task.model.TaskStatus
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.context.jdbc.Sql
import java.time.LocalDateTime

@Sql(scripts = ["/fixture/task.sql"])
@Sql(scripts = ["/fixture/clean.sql"], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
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

    @Test
    @DisplayName("findAll: сортировка по created_at DESC")
    fun `should order by created_at descending`() {
        val page = taskRepository.findAll(0, 20, null)

        assertEquals(
            listOf("B", "t2", "t1", "d", "newer", "A", "t0", "n", "older"),
            page.map { it.title }
        )
    }

    @Test
    @DisplayName("findAll + countAll: фильтр по статусу")
    fun `should filter by status`() {
        assertEquals(7L, taskRepository.countAll(TaskStatus.NEW))
        assertEquals(9L, taskRepository.countAll(null))
        val newOnly = taskRepository.findAll(0, 20, TaskStatus.NEW)
        assertEquals(
            listOf("B", "t2", "t1", "A", "t0", "n", "older"),
            newOnly.map { it.title }
        )
    }

    @Test
    @DisplayName("findById: возвращает задачу по id")
    fun `should find task by id`() {
        val now = LocalDateTime.of(2026, 3, 26, 12, 0, 0)
        val saved = taskRepository.save(
            Task(
                id = null,
                title = "Single",
                description = "d",
                status = TaskStatus.DONE,
                createdAt = now,
                updatedAt = now
            )
        )

        val found = taskRepository.findById(saved.id!!)

        assertEquals(saved, found)
    }

    @Test
    @DisplayName("findById: несуществующий id — null")
    fun `should return null when id missing`() {
        assertEquals(null, taskRepository.findById(2_147_483_647L))
    }

    @Test
    @DisplayName("updateStatus: меняет status и updated_at, title/description не трогает")
    fun `should update only status and updated_at`() {
        val before = taskRepository.findById(1L)!!
        val newUpdatedAt = LocalDateTime.of(2026, 4, 1, 10, 0, 0)

        val after = taskRepository.updateStatus(1L, TaskStatus.CANCELLED, newUpdatedAt)

        assertEquals(before.id, after!!.id)
        assertEquals(before.title, after.title)
        assertEquals(before.description, after.description)
        assertEquals(before.createdAt, after.createdAt)
        assertEquals(TaskStatus.CANCELLED, after.status)
        assertEquals(newUpdatedAt, after.updatedAt)
    }

    @Test
    @DisplayName("updateStatus: несуществующий id — null")
    fun `should return null on update when id missing`() {
        val result = taskRepository.updateStatus(
            2_147_483_647L,
            TaskStatus.DONE,
            LocalDateTime.now()
        )
        assertEquals(null, result)
    }

    @Test
    @DisplayName("findAll: LIMIT и OFFSET")
    fun `should paginate with limit and offset`() {
        val firstPage = taskRepository.findAll(0, 2, null)
        assertEquals(listOf("B", "t2"), firstPage.map { it.title })
        val secondPage = taskRepository.findAll(1, 2, null)
        assertEquals(listOf("t1", "d"), secondPage.map { it.title })
    }

    @Test
    @DisplayName("findAll: слишком большой page приводит к IllegalArgumentException")
    fun `should throw when pagination offset overflows int range`() {
        val exception = assertThrows(IllegalArgumentException::class.java) {
            taskRepository.findAll(42_949_673, 50, null)
        }
        assertEquals("Pagination parameters are out of allowed range", exception.message)
    }

    @Test
    @DisplayName("findAll: отрицательный page приводит к IllegalArgumentException")
    fun `should throw when page is negative`() {
        val exception = assertThrows(IllegalArgumentException::class.java) {
            taskRepository.findAll(-1, 10, null)
        }
        assertEquals("Invalid pagination parameters", exception.message)
    }

    @Test
    @DisplayName("findAll: size меньше 1 приводит к IllegalArgumentException")
    fun `should throw when size is less than one`() {
        val exception = assertThrows(IllegalArgumentException::class.java) {
            taskRepository.findAll(0, 0, null)
        }
        assertEquals("Invalid pagination parameters", exception.message)
    }

    @Test
    @DisplayName("deleteById: удаляет строку и возвращает true")
    fun `should delete existing task`() {
        assertNotNull(taskRepository.findById(1L))
        assertEquals(true, taskRepository.deleteById(1L))
        assertEquals(null, taskRepository.findById(1L))
    }

    @Test
    @DisplayName("deleteById: несуществующий id — false")
    fun `should return false when delete id missing`() {
        assertEquals(false, taskRepository.deleteById(2_147_483_647L))
    }
}
