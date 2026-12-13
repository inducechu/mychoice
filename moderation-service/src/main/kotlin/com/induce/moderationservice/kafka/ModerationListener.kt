package com.induce.moderationservice.kafka

import com.induce.events.ModerationRequested
import com.induce.moderationservice.service.ModerationService
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

@Component
@ConditionalOnProperty(name = ["moderation.kafka-enabled"], matchIfMissing = true)
class ModerationListener(private val service: ModerationService) {
    @KafkaListener(topics = [REQUESTED])
    fun receive(record: ConsumerRecord<String, ByteArray>) {
        val bytes = requireNotNull(record.value()) { "Missing moderation event" }
        service.accept(ModerationRequested.parseFrom(bytes), record.key())
    }
}
