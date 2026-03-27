package dev.fr.task.repository

import dev.fr.task.model.Task
import dev.fr.task.model.TaskStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.time.LocalDateTime

@Repository
class TaskRepository(
    private val jdbcClient: JdbcClient
) {
    companion object {
        private const val MAX_OFFSET = Int.MAX_VALUE.toLong()
    }

    fun save(task: Task): Task {
        return jdbcClient.sql(
            """
            INSERT INTO task (title, description, status, created_at, updated_at)
            VALUES (:title, :description, :status, :createdAt, :updatedAt)
            RETURNING id, title, description, status, created_at, updated_at
            """.trimIndent()
        )
            .param("title", task.title)
            .param("description", task.description)
            .param("status", task.status.name)
            .param("createdAt", task.createdAt)
            .param("updatedAt", task.updatedAt)
            .query(this::mapRow)
            .single()
    }

    fun countAll(status: TaskStatus?): Long {
        val whereClause = if (status != null) "WHERE status = :status" else ""
        val sql = "SELECT COUNT(*) FROM task $whereClause"
        val statement = jdbcClient.sql(sql)
        return (if (status != null) statement.param("status", status.name) else statement)
            .query(Long::class.java)
            .single()
    }

    fun findAll(page: Int, size: Int, status: TaskStatus?): List<Task> {
        val offset = calculateOffset(page, size)
        val whereClause = if (status != null) "WHERE status = :status" else ""
        val sql = """
            SELECT id, title, description, status, created_at, updated_at
            FROM task
            $whereClause
            ORDER BY created_at DESC
            LIMIT :limit OFFSET :offset
            """.trimIndent()
        val statement = jdbcClient.sql(sql)
            .param("limit", size)
            .param("offset", offset.toInt())
        return (if (status != null) statement.param("status", status.name) else statement)
            .query(this::mapRow)
            .list()
    }

    fun findById(id: Long): Task? {
        return jdbcClient.sql(
            """
            SELECT id, title, description, status, created_at, updated_at
            FROM task
            WHERE id = :id
            """.trimIndent()
        )
            .param("id", id)
            .query(this::mapRow)
            .optional()
            .orElse(null)
    }

    fun updateStatus(id: Long, status: TaskStatus, updatedAt: LocalDateTime): Task? {
        return jdbcClient.sql(
            """
            UPDATE task
            SET status = :status, updated_at = :updatedAt
            WHERE id = :id
            RETURNING id, title, description, status, created_at, updated_at
            """.trimIndent()
        )
            .param("id", id)
            .param("status", status.name)
            .param("updatedAt", updatedAt)
            .query(this::mapRow)
            .optional()
            .orElse(null)
    }

    fun deleteById(id: Long): Boolean {
        val rowsAffected = jdbcClient.sql("DELETE FROM task WHERE id = :id")
            .param("id", id)
            .update()
        return rowsAffected > 0
    }

    private fun calculateOffset(page: Int, size: Int): Long {
        if (page < 0 || size < 1) {
            throw IllegalArgumentException("Invalid pagination parameters")
        }

        val offset = page.toLong() * size.toLong()
        if (offset > MAX_OFFSET) {
            throw IllegalArgumentException("Pagination parameters are out of allowed range")
        }

        return offset
    }

    private fun mapRow(rs: ResultSet, rowNum: Int): Task {
        return Task(
            id = rs.getLong("id"),
            title = rs.getString("title"),
            description = rs.getString("description"),
            status = TaskStatus.valueOf(rs.getString("status")),
            createdAt = rs.getTimestamp("created_at").toLocalDateTime(),
            updatedAt = rs.getTimestamp("updated_at")?.toLocalDateTime()
        )
    }
}
