package com.induce.common.outbox.model

import java.util.UUID

/**
 * id совпадает с event_id внутри сообщения. aggregateType включает имя источника,
 * например questions-service:QUESTION. Повторная отправка сохраняет ключ и байты.
 */
class OutboxEvent(
    val id: UUID,
    val aggregateType: String,
    val aggregateId: UUID,
    val eventType: String,
    val topic: String,
    val payload: ByteArray
) {
    val messageKey: String
        get() = "$aggregateType:$aggregateId"

    init {
        require(aggregateType.isNotBlank() && aggregateType.length <= 64)
        require(eventType.isNotBlank() && eventType.length <= 128)
        require(topic.length in 1..249 && topic != "." && topic != ".." && TOPIC.matches(topic)) {
            "Invalid Kafka topic"
        }
        require(payload.isNotEmpty()) { "Empty outbox payload" }
    }

    private companion object {
        val TOPIC = Regex("[a-zA-Z0-9._-]+")
    }
}
