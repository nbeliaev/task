package dev.fr.task.service

import dev.fr.task.dto.CreateTaskRequest
import dev.fr.task.dto.UpdateTaskStatusRequest
import dev.fr.task.exception.TaskNotFoundException
import dev.fr.task.model.Task
import dev.fr.task.model.TaskStatus
import dev.fr.task.repository.TaskRepository
import dev.fr.task.service.executor.ReactiveExecutor
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoSettings
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.mockito.quality.Strictness
import reactor.core.publisher.Mono
import reactor.test.StepVerifier
import java.time.LocalDateTime

@ExtendWith(MockitoExtension::class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Юнит-тесты TaskService")
class TaskServiceTest {

    @Mock
    private lateinit var taskRepository: TaskRepository

    @Mock
    private lateinit var reactiveExecutor: ReactiveExecutor

    @InjectMocks
    private lateinit var taskService: TaskService

    @BeforeEach
    fun setUp() {
        whenever(reactiveExecutor.read<Any>(any())).thenAnswer { invocation ->
            val action = invocation.getArgument<() -> Any>(0)
            Mono.fromCallable(action)
        }
        whenever(reactiveExecutor.write<Any>(any())).thenAnswer { invocation ->
            val action = invocation.getArgument<() -> Any>(0)
            Mono.fromCallable(action)
        }
    }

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

    @Test
    @DisplayName("listTasks: count и findAll без фильтра, totalPages при totalElements > size")
    fun `should list tasks without filter and compute totalPages`() {
        val t1 = task(1L, TaskStatus.NEW, LocalDateTime.of(2026, 3, 26, 12, 0, 0))
        val t2 = task(2L, TaskStatus.DONE, LocalDateTime.of(2026, 3, 25, 12, 0, 0))
        whenever(taskRepository.countAll(isNull())).thenReturn(11L)
        whenever(taskRepository.findAll(eq(0), eq(10), isNull())).thenReturn(listOf(t1, t2))

        StepVerifier.create(taskService.listTasks(0, 10, null))
            .assertNext { page ->
                Assertions.assertEquals(0, page.page)
                Assertions.assertEquals(10, page.size)
                Assertions.assertEquals(11L, page.totalElements)
                Assertions.assertEquals(2, page.totalPages)
                Assertions.assertEquals(2, page.content.size)
                Assertions.assertEquals(1L, page.content[0].id)
            }
            .verifyComplete()

        verify(taskRepository).countAll(isNull())
        verify(taskRepository).findAll(eq(0), eq(10), isNull())
    }

    @Test
    @DisplayName("listTasks: фильтр по статусу пробрасывается в репозиторий")
    fun `should pass status filter to repository`() {
        whenever(taskRepository.countAll(eq(TaskStatus.NEW))).thenReturn(1L)
        whenever(taskRepository.findAll(eq(1), eq(5), eq(TaskStatus.NEW)))
            .thenReturn(listOf(task(3L, TaskStatus.NEW, LocalDateTime.of(2026, 1, 1, 0, 0, 0))))

        StepVerifier.create(taskService.listTasks(1, 5, TaskStatus.NEW))
            .assertNext { page ->
                Assertions.assertEquals(1, page.page)
                Assertions.assertEquals(5, page.size)
                Assertions.assertEquals(1L, page.totalElements)
                Assertions.assertEquals(1, page.totalPages)
                Assertions.assertEquals(TaskStatus.NEW, page.content.single().status)
            }
            .verifyComplete()

        verify(taskRepository).countAll(TaskStatus.NEW)
        verify(taskRepository).findAll(1, 5, TaskStatus.NEW)
    }

    @Test
    @DisplayName("getTaskById: возвращает TaskResponse при наличии записи")
    fun `should return task by id`() {
        val now = LocalDateTime.of(2026, 3, 26, 12, 0, 0)
        val entity = Task(
            id = 5L,
            title = "Report",
            description = "Q1",
            status = TaskStatus.NEW,
            createdAt = now,
            updatedAt = null
        )
        whenever(taskRepository.findById(5L)).thenReturn(entity)

        StepVerifier.create(taskService.getTaskById(5L))
            .assertNext { r ->
                Assertions.assertEquals(5L, r.id)
                Assertions.assertEquals("Report", r.title)
                Assertions.assertEquals("Q1", r.description)
                Assertions.assertEquals(TaskStatus.NEW, r.status)
                Assertions.assertEquals(now, r.createdAt)
                Assertions.assertNull(r.updatedAt)
            }
            .verifyComplete()

        verify(taskRepository).findById(5L)
    }

    @Test
    @DisplayName("getTaskById: при отсутствии задачи — TaskNotFoundException")
    fun `should error when task not found`() {
        whenever(taskRepository.findById(99L)).thenReturn(null)

        StepVerifier.create(taskService.getTaskById(99L))
            .expectError(TaskNotFoundException::class.java)
            .verify()

        verify(taskRepository).findById(99L)
    }

    @Test
    @DisplayName("updateTaskStatus: возвращает обновлённую задачу")
    fun `should update status and return response`() {
        val created = LocalDateTime.of(2026, 1, 1, 12, 0, 0)
        val updatedAt = LocalDateTime.of(2026, 3, 27, 15, 30, 0)
        val updatedEntity = Task(
            id = 7L,
            title = "t1",
            description = null,
            status = TaskStatus.DONE,
            createdAt = created,
            updatedAt = updatedAt
        )
        whenever(taskRepository.updateStatus(eq(7L), eq(TaskStatus.DONE), any()))
            .thenReturn(updatedEntity)

        StepVerifier.create(
            taskService.updateTaskStatus(7L, UpdateTaskStatusRequest(TaskStatus.DONE))
        )
            .assertNext { r ->
                Assertions.assertEquals(7L, r.id)
                Assertions.assertEquals("t1", r.title)
                Assertions.assertEquals(TaskStatus.DONE, r.status)
                Assertions.assertEquals(updatedAt, r.updatedAt)
            }
            .verifyComplete()

        verify(taskRepository).updateStatus(eq(7L), eq(TaskStatus.DONE), any())
    }

    @Test
    @DisplayName("updateTaskStatus: при отсутствии задачи — TaskNotFoundException")
    fun `should error on update when task not found`() {
        whenever(taskRepository.updateStatus(eq(42L), eq(TaskStatus.CANCELLED), any()))
            .thenReturn(null)

        StepVerifier.create(
            taskService.updateTaskStatus(42L, UpdateTaskStatusRequest(TaskStatus.CANCELLED))
        )
            .expectError(TaskNotFoundException::class.java)
            .verify()

        verify(taskRepository).updateStatus(eq(42L), eq(TaskStatus.CANCELLED), any())
    }

    @Test
    @DisplayName("listTasks: при нуле элементов totalPages = 0")
    fun `should return zero totalPages when empty`() {
        whenever(taskRepository.countAll(isNull())).thenReturn(0L)
        whenever(taskRepository.findAll(eq(0), eq(10), isNull())).thenReturn(emptyList())

        StepVerifier.create(taskService.listTasks(0, 10, null))
            .assertNext { page ->
                Assertions.assertTrue(page.content.isEmpty())
                Assertions.assertEquals(0L, page.totalElements)
                Assertions.assertEquals(0, page.totalPages)
            }
            .verifyComplete()
    }

    @Test
    @DisplayName("deleteTask: успешное удаление — пустой поток")
    fun `should complete when delete succeeds`() {
        whenever(taskRepository.deleteById(5L)).thenReturn(true)

        StepVerifier.create(taskService.deleteTask(5L))
            .expectNext(Unit)
            .verifyComplete()

        verify(taskRepository).deleteById(5L)
    }

    @Test
    @DisplayName("deleteTask: при отсутствии записи — успех (идемпотентность)")
    fun `should complete when delete is no-op for missing id`() {
        whenever(taskRepository.deleteById(88L)).thenReturn(false)

        StepVerifier.create(taskService.deleteTask(88L))
            .expectNext(Unit)
            .verifyComplete()

        verify(taskRepository).deleteById(88L)
    }

    private fun task(id: Long, status: TaskStatus, createdAt: LocalDateTime) = Task(
        id = id,
        title = "t",
        description = null,
        status = status,
        createdAt = createdAt,
        updatedAt = null
    )
}
