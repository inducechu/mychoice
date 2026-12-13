package com.induce.common.outbox.config

import com.induce.common.outbox.repository.OutboxEventRepository
import com.induce.common.outbox.service.OutboxPublisher
import com.induce.common.outbox.service.OutboxWriter
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.EnableTransactionManagement

// Подключается явно через @EnableMyChoiceOutbox, без сканирования пакетов сервиса.
@EnableConfigurationProperties(OutboxProperties::class)
@EnableTransactionManagement
@EnableScheduling
internal class OutboxConfiguration {

    @Bean
    fun outboxEventRepository(jdbc: JdbcTemplate) = OutboxEventRepository(jdbc)

    @Bean
    fun outboxWriter(repository: OutboxEventRepository) = OutboxWriter(repository)

    @Bean
    @ConditionalOnProperty(
        prefix = "outbox.publisher",
        name = ["enabled"],
        havingValue = "true",
        matchIfMissing = true
    )
    fun outboxPublisher(
        repository: OutboxEventRepository,
        kafka: KafkaTemplate<String, ByteArray>,
        transactionManager: PlatformTransactionManager,
        properties: OutboxProperties
    ) = OutboxPublisher(repository, kafka, transactionManager, properties)
}
