package dev.fr.task.dto

import dev.fr.task.model.TaskStatus
import jakarta.validation.constraints.NotNull

data class UpdateTaskStatusRequest(
    @field:NotNull(message = "status is required")
    val status: TaskStatus
)
