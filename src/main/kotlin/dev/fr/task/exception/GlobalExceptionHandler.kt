package dev.fr.task.exception

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.HandlerMethodValidationException

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(TaskNotFoundException::class)
    fun handleTaskNotFound(ex: TaskNotFoundException): ResponseEntity<Map<String, Any?>> {
        val body = mapOf(
            "status" to HttpStatus.NOT_FOUND.value(),
            "message" to (ex.message ?: "Task not found")
        )
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body)
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidationException(ex: MethodArgumentNotValidException): ResponseEntity<Map<String, Any?>> {
        val errors = ex.bindingResult.fieldErrors.associate { it.field to (it.defaultMessage ?: "Invalid value") }
        val body = mapOf(
            "status" to HttpStatus.BAD_REQUEST.value(),
            "message" to "Validation failed",
            "errors" to errors
        )
        return ResponseEntity.badRequest().body(body)
    }

    @ExceptionHandler(HandlerMethodValidationException::class)
    fun handleMethodValidationException(ex: HandlerMethodValidationException): ResponseEntity<Map<String, Any?>> {
        val errors = LinkedHashMap<String, String>()
        for (result in ex.parameterValidationResults) {
            val name = result.methodParameter.parameterName ?: "parameter"
            for (error in result.resolvableErrors) {
                errors[name] = error.defaultMessage ?: "Invalid value"
            }
        }
        val body = mapOf(
            "status" to HttpStatus.BAD_REQUEST.value(),
            "message" to "Validation failed",
            "errors" to errors
        )
        return ResponseEntity.badRequest().body(body)
    }
}
