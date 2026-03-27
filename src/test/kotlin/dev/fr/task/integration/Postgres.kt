package dev.fr.task.integration

import org.springframework.boot.test.util.TestPropertyValues
import org.springframework.context.ApplicationContextInitializer
import org.springframework.context.ConfigurableApplicationContext
import org.testcontainers.containers.PostgreSQLContainer

object Postgres {

    @JvmField
    val container: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16-alpine")
        .withDatabaseName("task_catalog")
        .withUsername("task_user")
        .withPassword("task_password")

    class Initializer : ApplicationContextInitializer<ConfigurableApplicationContext> {
        override fun initialize(applicationContext: ConfigurableApplicationContext) {
            if (!container.isRunning) {
                container.start()
            }
            val jdbcUrl = container.jdbcUrl
            TestPropertyValues.of(
                "spring.datasource.url=$jdbcUrl",
                "spring.datasource.username=${container.username}",
                "spring.datasource.password=${container.password}",
                "spring.datasource.driver-class-name=org.postgresql.Driver",
                "spring.flyway.url=$jdbcUrl",
                "spring.flyway.user=${container.username}",
                "spring.flyway.password=${container.password}"
            ).applyTo(applicationContext.environment)
        }
    }
}
