package dev.fr.task.integration

import org.junit.jupiter.api.BeforeAll
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.ContextConfiguration

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ContextConfiguration(initializers = [Postgres.Initializer::class])
@ActiveProfiles("test")
abstract class IntegrationTestBase {

    companion object {
        @JvmStatic
        @BeforeAll
        fun beforeAll() {
            Postgres.container.start()
        }
    }
}
