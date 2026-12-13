package com.induce.common.outbox.repository

import com.induce.common.outbox.model.OutboxEvent
import org.springframework.jdbc.core.JdbcTemplate
import java.util.UUID

internal class OutboxEventRepository(private val jdbc: JdbcTemplate) {

    fun insert(event: OutboxEvent) {
        jdbc.update(
            """
            INSERT INTO outbox_events (id, aggregate_type, aggregate_id, event_type, topic, payload)
            VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            event.id, event.aggregateType, event.aggregateId, event.eventType, event.topic, event.payload
        )
    }

    // Список кандидатов не удерживает блокировки во время публикации предыдущих событий.
    fun nextIds(limit: Int): List<UUID> =
        jdbc.queryForList(
            """
                SELECT id FROM outbox_events
                WHERE status = 'NEW'
                ORDER BY created_at, id
                LIMIT ?
                """.trimIndent(),
            UUID::class.java, limit
        ) as List<UUID>

    fun lockIfNew(id: UUID): OutboxEvent? =
        jdbc.query(
            """
            SELECT id, aggregate_type, aggregate_id, event_type, topic, payload
            FROM outbox_events
            WHERE id = ? AND status = 'NEW'
            FOR UPDATE SKIP LOCKED
            """.trimIndent(),
            { row, _ ->
                OutboxEvent(
                    id = row.getObject("id", UUID::class.java),
                    aggregateType = row.getString("aggregate_type"),
                    aggregateId = row.getObject("aggregate_id", UUID::class.java),
                    eventType = row.getString("event_type"),
                    topic = row.getString("topic"),
                    payload = row.getBytes("payload")
                )
            },
            id
        ).singleOrNull()

    fun markPublished(id: UUID) {
        check(
            jdbc.update(
                """
                UPDATE outbox_events
                SET status = 'PUBLISHED', published_at = clock_timestamp(), last_error = NULL
                WHERE id = ? AND status = 'NEW'
                """.trimIndent(),
                id
            ) == 1
        ) { "Outbox event $id was not updated" }
    }

    fun recordFailure(id: UUID, errorType: String, maxAttempts: Int): String =
        checkNotNull(jdbc.queryForObject(
            """
            UPDATE outbox_events
            SET attempts = attempts + 1,
                last_error = ?,
                status = CASE WHEN attempts + 1 >= ? THEN 'FAILED' ELSE 'NEW' END
            WHERE id = ? AND status = 'NEW'
            RETURNING status
            """.trimIndent(),
            String::class.java, errorType, maxAttempts, id
        ))
}
