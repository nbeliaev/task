package dev.fr.task.service.executor

import org.springframework.beans.factory.ObjectProvider
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

interface TransactionExecutor {
    fun <T> execWrite(action: () -> T): T
    fun <T> execReadOnly(action: () -> T): T
}

object NoOpTransactionExecutor : TransactionExecutor {
    override fun <T> execWrite(action: () -> T): T = action()

    override fun <T> execReadOnly(action: () -> T): T = action()
}

@Component
internal class SpringTransactionExecutor(
    transactionManager: PlatformTransactionManager
) : TransactionExecutor {
    private val writeTransactionTemplate = TransactionTemplate(transactionManager)
    private val readOnlyTransactionTemplate = TransactionTemplate(transactionManager).apply {
        isReadOnly = true
    }

    override fun <T> execWrite(action: () -> T): T {
        return requireNotNull(writeTransactionTemplate.execute<T> { action() }) {
            "Write transaction returned null result"
        }
    }

    override fun <T> execReadOnly(action: () -> T): T {
        return requireNotNull(readOnlyTransactionTemplate.execute<T> { action() }) {
            "Read-only transaction returned null result"
        }
    }
}

@Primary
@Component
class DefaultTransactionExecutor private constructor(
    private val springExecutorProvider: ObjectProvider<SpringTransactionExecutor>
) : TransactionExecutor {
    private fun delegate(): TransactionExecutor = springExecutorProvider.ifAvailable ?: NoOpTransactionExecutor

    override fun <T> execWrite(action: () -> T): T = delegate().execWrite(action)

    override fun <T> execReadOnly(action: () -> T): T = delegate().execReadOnly(action)
}
