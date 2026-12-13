package com.induce.moderationservice.config

import com.google.protobuf.InvalidProtocolBufferException
import com.induce.moderationservice.kafka.COMPLETED
import com.induce.moderationservice.kafka.REQUESTED
import org.apache.kafka.common.TopicPartition
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder
import org.springframework.kafka.core.KafkaAdmin
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer
import org.springframework.kafka.listener.DefaultErrorHandler
import org.springframework.util.backoff.FixedBackOff

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = ["moderation.kafka-enabled"], matchIfMissing = true)
class ModerationKafkaConfig {
    @Bean
    fun moderationTopics() = KafkaAdmin.NewTopics(
        TopicBuilder.name(REQUESTED).partitions(3).replicas(1).build(),
        TopicBuilder.name(COMPLETED).partitions(3).replicas(1).build(),
        TopicBuilder.name("$REQUESTED.DLT").partitions(1).replicas(1).build(),
        TopicBuilder.name("$COMPLETED.DLT").partitions(1).replicas(1).build()
    )

    @Bean
    fun moderationErrorHandler(template: KafkaTemplate<String, ByteArray>): DefaultErrorHandler {
        val recoverer = DeadLetterPublishingRecoverer(template) { _, _ -> TopicPartition("$REQUESTED.DLT", 0) }
        recoverer.setFailIfSendResultIsError(true)
        return DefaultErrorHandler(recoverer, FixedBackOff(1000L, 3L)).apply {
            addNotRetryableExceptions(InvalidProtocolBufferException::class.java, IllegalArgumentException::class.java)
        }
    }
}
