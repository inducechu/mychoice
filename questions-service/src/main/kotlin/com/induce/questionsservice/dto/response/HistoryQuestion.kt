package com.induce.questionsservice.dto.response

import com.induce.questionsservice.model.enums.QuestionStatus
import java.util.UUID

data class HistoryQuestion(val id: UUID, val text: String, val status: QuestionStatus)
