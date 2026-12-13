package com.induce.common.outbox.service

import com.induce.common.outbox.model.OutboxEvent
import com.induce.common.outbox.repository.OutboxEventRepository
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionSynchronizationManager

open class OutboxWriter internal constructor(private val repository: OutboxEventRepository) {

    /** Вызывается внутри той же транзакции, что и изменение предметной сущности. */
    @Transactional(propagation = Propagation.MANDATORY)
    open fun write(event: OutboxEvent) {
        check(TransactionSynchronizationManager.isActualTransactionActive() &&
            !TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            "Outbox requires an active read-write transaction"
        }
        repository.insert(event)
    }
}
