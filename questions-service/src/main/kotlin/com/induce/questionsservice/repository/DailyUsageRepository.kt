package com.induce.questionsservice.repository

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.time.LocalDate
import java.util.UUID

@Repository
class DailyUsageRepository(private val jdbc: JdbcTemplate) {
    fun consume(author: UUID, day: LocalDate, limit: Int): Boolean =
        jdbc.update("""
            INSERT INTO question_daily_usage (author_id, local_day, used_count)
            VALUES (?, ?, 1)
            ON CONFLICT (author_id, local_day) DO UPDATE
            SET used_count = question_daily_usage.used_count + 1
            WHERE question_daily_usage.used_count < ?
        """, author, day, limit) == 1

    fun used(author: UUID, day: LocalDate): Int =
        jdbc.queryForObject("""
            SELECT COALESCE((SELECT used_count FROM question_daily_usage
                             WHERE author_id = ? AND local_day = ?), 0)
        """, Int::class.java, author, day)!!
}
