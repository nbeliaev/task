package dev.fr.task.controller

import dev.fr.task.dto.CreateTaskRequest
import dev.fr.task.dto.PageResponse
import dev.fr.task.dto.TaskResponse
import dev.fr.task.dto.UpdateTaskStatusRequest
import dev.fr.task.model.TaskStatus
import dev.fr.task.service.TaskService
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono

@RestController
@RequestMapping("/api/tasks")
@Validated
class TaskController(
    private val taskService: TaskService
) {
    companion object {
        private const val MAX_PAGE = 42_949_672L
    }

    @GetMapping
    fun listTasks(
        @RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) page: Int,
        @RequestParam(defaultValue = "10") @Min(1) @Max(50) size: Int,
        @RequestParam(required = false) status: TaskStatus?
    ): Mono<PageResponse<TaskResponse>> {
        return taskService.listTasks(page, size, status)
    }

    @GetMapping("/{id}")
    fun getTaskById(@PathVariable id: Long): Mono<TaskResponse> {
        return taskService.getTaskById(id)
    }

    @PatchMapping("/{id}/status")
    fun updateTaskStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateTaskStatusRequest
    ): Mono<TaskResponse> {
        return taskService.updateTaskStatus(id, request)
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createTask(@Valid @RequestBody request: CreateTaskRequest): Mono<TaskResponse> {
        return taskService.createTask(request)
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteTask(@PathVariable id: Long): Mono<Unit> {
        return taskService.deleteTask(id)
    }
}
