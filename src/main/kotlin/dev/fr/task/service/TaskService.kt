package dev.fr.task.service

import dev.fr.task.dto.CreateTaskRequest
import dev.fr.task.dto.PageResponse
import dev.fr.task.dto.TaskResponse
import dev.fr.task.dto.UpdateTaskStatusRequest
import dev.fr.task.exception.TaskNotFoundException
import dev.fr.task.model.Task
import dev.fr.task.model.TaskStatus
import dev.fr.task.repository.TaskRepository
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.TransactionStatus
import org.springframework.transaction.support.SimpleTransactionStatus
import org.springframework.transaction.support.TransactionTemplate
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import java.time.LocalDateTime

@Service
class TaskService(
    private val taskRepository: TaskRepository
) {
    @Autowired(required = false)
    private var transactionManager: PlatformTransactionManager? = null

    private val fallbackTransactionManager = NoOpTransactionManager()

    fun createTask(request: CreateTaskRequest): Mono<TaskResponse> {
        return Mono.fromCallable {
            executeWrite {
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
        }
            .subscribeOn(Schedulers.boundedElastic())
            .map { it.toResponse() }
    }

    fun getTaskById(id: Long): Mono<TaskResponse> {
        return Mono.fromCallable {
            executeReadOnly {
                val task = taskRepository.findById(id) ?: throw TaskNotFoundException(id)
                task.toResponse()
            }
        }
            .subscribeOn(Schedulers.boundedElastic())
    }

    fun updateTaskStatus(id: Long, request: UpdateTaskStatusRequest): Mono<TaskResponse> {
        return Mono.fromCallable {
            executeWrite {
                val now = LocalDateTime.now()
                val task = taskRepository.updateStatus(id, request.status, now)
                    ?: throw TaskNotFoundException(id)
                task.toResponse()
            }
        }
            .subscribeOn(Schedulers.boundedElastic())
    }

    fun listTasks(page: Int, size: Int, status: TaskStatus?): Mono<PageResponse<TaskResponse>> {
        return Mono.fromCallable {
            executeReadOnly {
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
            .subscribeOn(Schedulers.boundedElastic())
    }

    fun deleteTask(id: Long): Mono<Unit> {
        return Mono.fromCallable {
            executeWrite {
                taskRepository.deleteById(id)
            }
        }
            .subscribeOn(Schedulers.boundedElastic())
            .thenReturn(Unit)
    }

    private fun <T> executeWrite(action: () -> T): T {
        return requireNotNull(currentWriteTemplate().execute<T> { action() }) {
            "Write transaction returned null result"
        }
    }

    private fun <T> executeReadOnly(action: () -> T): T {
        return requireNotNull(currentReadOnlyTemplate().execute<T> { action() }) {
            "Read-only transaction returned null result"
        }
    }

    private fun currentWriteTemplate(): TransactionTemplate {
        return TransactionTemplate(transactionManager ?: fallbackTransactionManager)
    }

    private fun currentReadOnlyTemplate(): TransactionTemplate {
        return TransactionTemplate(transactionManager ?: fallbackTransactionManager).apply {
            isReadOnly = true
        }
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

    private class NoOpTransactionManager : PlatformTransactionManager {
        override fun getTransaction(definition: TransactionDefinition?): TransactionStatus {
            return SimpleTransactionStatus()
        }

        override fun commit(status: TransactionStatus) {}

        override fun rollback(status: TransactionStatus) {}
    }
}
