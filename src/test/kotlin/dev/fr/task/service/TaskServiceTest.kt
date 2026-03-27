package dev.fr.task.service

import dev.fr.task.dto.CreateTaskRequest
import dev.fr.task.model.Task
import dev.fr.task.model.TaskStatus
import dev.fr.task.repository.TaskRepository
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.any
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import reactor.test.StepVerifier
import java.time.LocalDateTime

@ExtendWith(MockitoExtension::class)
@DisplayName("Юнит-тесты TaskService (создание задачи)")
class TaskServiceTest {

    @Mock
    private lateinit var taskRepository: TaskRepository

    @InjectMocks
    private lateinit var taskService: TaskService

    @Test
    @DisplayName("createTask: ответ содержит NEW и данные, возвращённые репозиторием после save")
    fun `should create task with default NEW status and return response`() {
        val request = CreateTaskRequest("Prepare report", "Monthly financial report")
        val now = LocalDateTime.of(2026, 3, 26, 12, 0, 0)
        whenever(taskRepository.save(any())).thenReturn(
            Task(
                id = 1L,
                title = request.title,
                description = request.description,
                status = TaskStatus.NEW,
                createdAt = now,
                updatedAt = now
            )
        )

        StepVerifier.create(taskService.createTask(request))
            .assertNext { result ->
                Assertions.assertEquals(1L, result.id)
                Assertions.assertEquals("Prepare report", result.title)
                Assertions.assertEquals("Monthly financial report", result.description)
                Assertions.assertEquals(TaskStatus.NEW, result.status)
                Assertions.assertEquals(now, result.createdAt)
                Assertions.assertEquals(now, result.updatedAt)
            }
            .verifyComplete()
    }

    @Test
    @DisplayName("createTask: в репозиторий уходит задача со статусом NEW и updatedAt = null (колонка необязательна)")
    fun `should set NEW status and null updatedAt before repository save when updated_at is optional`() {
        val request = CreateTaskRequest("Prepare report", "Monthly financial report")
        val saved = Task(
            id = 1L,
            title = request.title,
            description = request.description,
            status = TaskStatus.NEW,
            createdAt = LocalDateTime.now(),
            updatedAt = null
        )
        whenever(taskRepository.save(any())).thenReturn(saved)

        StepVerifier.create(taskService.createTask(request))
            .expectNextCount(1)
            .verifyComplete()

        val taskCaptor = argumentCaptor<Task>()
        verify(taskRepository).save(taskCaptor.capture())
        val captured = taskCaptor.firstValue
        Assertions.assertEquals(TaskStatus.NEW, captured.status)
        Assertions.assertNull(captured.updatedAt)
        Assertions.assertNotNull(captured.createdAt)
    }
}
