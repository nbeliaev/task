package dev.fr.task.service

import dev.fr.task.dto.CreateTaskRequest
import dev.fr.task.dto.PageResponse
import dev.fr.task.dto.TaskResponse
import dev.fr.task.dto.UpdateTaskStatusRequest
import dev.fr.task.exception.TaskNotFoundException
import dev.fr.task.model.Task
import dev.fr.task.model.TaskStatus
import dev.fr.task.repository.TaskRepository
import dev.fr.task.service.executor.ReactiveExecutor
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import java.time.LocalDateTime

@Service
class TaskService(
    private val taskRepository: TaskRepository,
    private val reactiveExecutor: ReactiveExecutor
) {
    fun createTask(request: CreateTaskRequest): Mono<TaskResponse> {
        return reactiveExecutor.write {
            val now = LocalDateTime.now()
            val taskToSave = Task(
                id = null,
                title = request.title,
                description = request.description,
                status = TaskStatus.NEW,
                createdAt = now,
                updatedAt = null
            )
            taskRepository.save(taskToSave)
        }
            .map { it.toResponse() }
    }

    fun getTaskById(id: Long): Mono<TaskResponse> {
        return reactiveExecutor.read {
            val task = taskRepository.findById(id) ?: throw TaskNotFoundException(id)
            task.toResponse()
        }
    }

    fun updateTaskStatus(id: Long, request: UpdateTaskStatusRequest): Mono<TaskResponse> {
        return reactiveExecutor.write {
            val now = LocalDateTime.now()
            val task = taskRepository.updateStatus(id, request.status, now)
                ?: throw TaskNotFoundException(id)
            task.toResponse()
        }
    }

    fun listTasks(page: Int, size: Int, status: TaskStatus?): Mono<PageResponse<TaskResponse>> {
        return reactiveExecutor.read {
            val totalElements = taskRepository.countAll(status)
            val tasks = taskRepository.findAll(page, size, status)
            val totalPages =
                if (totalElements == 0L) 0
                else ((totalElements + size - 1) / size).toInt()
            PageResponse(
                content = tasks.map { it.toResponse() },
                page = page,
                size = size,
                totalElements = totalElements,
                totalPages = totalPages
            )
        }
    }

    fun deleteTask(id: Long): Mono<Unit> {
        return reactiveExecutor.write {
            taskRepository.deleteById(id)
        }
            .thenReturn(Unit)
    }

    private fun Task.toResponse(): TaskResponse {
        return TaskResponse(
            id = id ?: throw IllegalStateException("Saved task id must not be null"),
            title = title,
            description = description,
            status = status,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

}
