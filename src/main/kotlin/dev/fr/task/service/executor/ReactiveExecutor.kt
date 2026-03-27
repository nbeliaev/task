package dev.fr.task.service.executor

import org.springframework.stereotype.Component
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers

interface ReactiveExecutor {
    fun <T> read(action: () -> T): Mono<T>
    fun <T> write(action: () -> T): Mono<T>
}

@Component
internal class DefaultReactiveExecutor(
    private val txExecutor: TransactionExecutor
) : ReactiveExecutor {
    override fun <T> read(action: () -> T): Mono<T> {
        return Mono.fromCallable {
            txExecutor.execReadOnly(action)
        }.subscribeOn(Schedulers.boundedElastic())
    }

    override fun <T> write(action: () -> T): Mono<T> {
        return Mono.fromCallable {
            txExecutor.execWrite(action)
        }.subscribeOn(Schedulers.boundedElastic())
    }
}
