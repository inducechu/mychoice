package com.induce.common.outbox

import com.induce.common.outbox.config.OutboxProperties
import com.induce.common.outbox.model.OutboxEvent
import com.induce.common.outbox.repository.OutboxEventRepository
import com.induce.common.outbox.service.OutboxWriter
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.transaction.support.TransactionSynchronizationManager
import java.util.UUID
import kotlin.test.assertFailsWith

class OutboxWriterTest {
    private val repository = mock(OutboxEventRepository::class.java)
    private val writer = OutboxWriter(repository)
    private val event = OutboxEvent(
        UUID.randomUUID(), "questions-service:ANSWER", UUID.randomUUID(),
        "ModerationRequested", "moderation.requested", byteArrayOf(1)
    )

    @Test
    fun refusesToWriteWithoutATransaction() {
        assertFailsWith<IllegalStateException> { writer.write(event) }
        verifyNoInteractions(repository)
    }

    @Test
    fun refusesReadOnlyTransactions() {
        TransactionSynchronizationManager.setActualTransactionActive(true)
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(true)
        try {
            assertFailsWith<IllegalStateException> { writer.write(event) }
            verifyNoInteractions(repository)
        } finally {
            TransactionSynchronizationManager.clear()
        }
    }

    @Test
    fun insertsWithinTheCallersTransaction() {
        TransactionSynchronizationManager.setActualTransactionActive(true)
        try {
            writer.write(event)
            verify(repository).insert(event)
        } finally {
            TransactionSynchronizationManager.clear()
        }
    }

    @Test
    fun rejectsInvalidConfiguration() {
        assertFailsWith<IllegalArgumentException> { OutboxProperties(batchSize = 0) }
        assertFailsWith<IllegalArgumentException> { OutboxProperties(maxAttempts = -1) }
        assertFailsWith<IllegalArgumentException> { OutboxProperties(fixedDelayMs = 0) }
        assertFailsWith<IllegalArgumentException> { OutboxProperties(sendTimeoutMs = 0) }
    }
}
