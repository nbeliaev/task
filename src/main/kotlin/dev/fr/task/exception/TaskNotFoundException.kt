package dev.fr.task.exception

class TaskNotFoundException(val taskId: Long) :
    RuntimeException("Task not found: $taskId")
