package dev.fr.task.service

import dev.fr.task.dto.CreateTaskRequest
import dev.fr.task.dto.TaskResponse
import dev.fr.task.model.Task
import dev.fr.task.model.TaskStatus
import dev.fr.task.repository.TaskRepository
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import java.time.LocalDateTime

@Service
class TaskService(
    private val taskRepository: TaskRepository
) {
    fun createTask(request: CreateTaskRequest): Mono<TaskResponse> {
        return Mono.fromCallable {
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
            .subscribeOn(Schedulers.boundedElastic())
            .map { it.toResponse() }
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
