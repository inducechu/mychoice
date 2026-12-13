package com.induce.common.outbox.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("outbox.publisher")
data class OutboxProperties(
    val batchSize: Int = 50,
    val maxAttempts: Int = 10,
    val fixedDelayMs: Long = 1_000,
    val sendTimeoutMs: Long = 10_000,
    val enabled: Boolean = true
) {
    init {
        require(batchSize > 0) { "outbox.publisher.batch-size must be positive" }
        require(maxAttempts > 0) { "outbox.publisher.max-attempts must be positive" }
        require(fixedDelayMs > 0) { "outbox.publisher.fixed-delay-ms must be positive" }
        require(sendTimeoutMs > 0) { "outbox.publisher.send-timeout-ms must be positive" }
    }
}
