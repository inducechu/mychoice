package com.induce.questionsservice.repository

import java.util.UUID

interface ApprovedAnswerCount {
    val questionId: UUID
    val total: Long
}
