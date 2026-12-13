package com.induce.questionsservice.kafka

import com.induce.events.ModerationCompleted
import com.induce.questionsservice.service.QuestionModerationService
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

@Component
@ConditionalOnProperty(name = ["questions.kafka-enabled"], matchIfMissing = true)
class ModerationListener(private val service: QuestionModerationService) {
    @KafkaListener(topics = [COMPLETED])
    fun receive(record: ConsumerRecord<String, ByteArray>) {
        val bytes = requireNotNull(record.value()) { "Missing moderation result" }
        service.apply(ModerationCompleted.parseFrom(bytes), record.key())
    }
}
