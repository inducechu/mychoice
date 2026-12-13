package com.induce.common.outbox.service

import com.induce.common.outbox.config.OutboxProperties
import com.induce.common.outbox.model.OutboxEvent
import com.induce.common.outbox.repository.OutboxEventRepository
import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionTemplate
import java.util.concurrent.TimeUnit

internal class OutboxPublisher(
    private val repository: OutboxEventRepository,
    private val kafka: KafkaTemplate<String, ByteArray>,
    transactionManager: PlatformTransactionManager,
    private val properties: OutboxProperties
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val transaction = TransactionTemplate(transactionManager).apply {
        propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW
    }

    @Scheduled(fixedDelayString = "\${outbox.publisher.fixed-delay-ms:1000}")
    fun publishBatch() {
        for (id in repository.nextIds(properties.batchSize)) {
            if (Thread.currentThread().isInterrupted) return
            // Отдельная транзакция на строку. Чужую блокировку и уже отправленные записи пропускаем.
            transaction.executeWithoutResult {
                val event = repository.lockIfNew(id) ?: return@executeWithoutResult
                send(event)
            }
        }
    }

    private fun send(event: OutboxEvent) {
        try {
            kafka.send(event.topic, event.messageKey, event.payload)
                .get(properties.sendTimeoutMs, TimeUnit.MILLISECONDS)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            return
        } catch (e: Exception) {
            // Сообщение исключения Kafka может содержать персональные данные.
            val errorType = (e.cause ?: e).javaClass.name
            val status = repository.recordFailure(event.id, errorType, properties.maxAttempts)
            log.warn("Outbox event {} delivery failed, status={}, error={}", event.id, status, errorType)
            return
        }
        // Ошибка записи в БД должна откатить транзакцию, даже если Kafka уже подтвердила приём.
        repository.markPublished(event.id)
    }
}
