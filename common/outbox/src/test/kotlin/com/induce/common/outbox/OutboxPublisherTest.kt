package com.induce.common.outbox

import com.induce.common.outbox.config.OutboxProperties
import com.induce.common.outbox.model.OutboxEvent
import com.induce.common.outbox.repository.OutboxEventRepository
import com.induce.common.outbox.service.OutboxPublisher
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.support.SendResult
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.SimpleTransactionStatus
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeoutException
import kotlin.test.assertFailsWith

class OutboxPublisherTest {
    private val repository = mock(OutboxEventRepository::class.java)
    private val kafka = mock<KafkaTemplate<String, ByteArray>>()
    private val tx = mock(PlatformTransactionManager::class.java)
    private val properties = OutboxProperties(batchSize = 2, maxAttempts = 3, sendTimeoutMs = 20)
    private val publisher = OutboxPublisher(repository, kafka, tx, properties)

    private fun event() = OutboxEvent(
        UUID.randomUUID(), "questions-service:QUESTION", UUID.randomUUID(),
        "ModerationRequested", "moderation.requested", byteArrayOf(1, 2)
    )

    private fun next(vararg events: OutboxEvent) {
        `when`(repository.nextIds(2)).thenReturn(events.map { it.id })
        for (event in events) {
            `when`(repository.lockIfNew(event.id)).thenReturn(event)
        }
        `when`(tx.getTransaction(any())).thenAnswer { SimpleTransactionStatus() }
    }

    private fun acknowledge(event: OutboxEvent) {
        `when`(kafka.send(event.topic, event.messageKey, event.payload))
            .thenReturn(CompletableFuture.completedFuture(mock<SendResult<String, ByteArray>>()))
    }

    @Test
    fun publishesUsingTheOriginalKeyAndBytes() {
        val event = event()
        next(event)
        acknowledge(event)

        publisher.publishBatch()

        val order = inOrder(repository, kafka, tx)
        order.verify(repository).lockIfNew(event.id)
        order.verify(kafka).send(event.topic, "questions-service:QUESTION:${event.aggregateId}", event.payload)
        order.verify(repository).markPublished(event.id)
        order.verify(tx).commit(any())
    }

    @Test
    fun skipsRowsAlreadyHandledByAnotherWorker() {
        val event = event()
        next(event)
        `when`(repository.lockIfNew(event.id)).thenReturn(null)

        publisher.publishBatch()

        verifyNoInteractions(kafka)
        verify(repository, never()).markPublished(event.id)
    }

    @Test
    fun failureRecordsOnlyTheExceptionTypeAndDoesNotBlockTheNextEvent() {
        val first = event()
        val second = event()
        next(first, second)
        `when`(kafka.send(first.topic, first.messageKey, first.payload))
            .thenReturn(CompletableFuture.failedFuture(IllegalStateException("private text")))
        acknowledge(second)

        publisher.publishBatch()

        verify(repository).recordFailure(first.id, IllegalStateException::class.java.name, 3)
        verify(repository, never()).markPublished(first.id)
        verify(repository).markPublished(second.id)
        verify(tx, times(2)).commit(any())
    }

    @Test
    fun timeoutDoesNotCountAsAcknowledgement() {
        val event = event()
        next(event)
        `when`(kafka.send(event.topic, event.messageKey, event.payload)).thenReturn(CompletableFuture())

        publisher.publishBatch()

        verify(repository).recordFailure(event.id, TimeoutException::class.java.name, 3)
        verify(repository, never()).markPublished(event.id)
    }

    @Test
    fun databaseFailureAfterAcknowledgementRollsBack() {
        val event = event()
        next(event)
        acknowledge(event)
        doThrow(IllegalStateException("write failed")).`when`(repository).markPublished(event.id)

        assertFailsWith<IllegalStateException> { publisher.publishBatch() }

        verify(tx).rollback(any())
        verify(tx, never()).commit(any())
    }
}
