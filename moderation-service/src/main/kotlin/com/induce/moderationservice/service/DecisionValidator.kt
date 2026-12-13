package com.induce.moderationservice.service

import com.induce.moderationservice.dto.request.DecisionRequest
import com.induce.moderationservice.exception.ApiFailure
import com.induce.moderationservice.model.enums.ContentType
import com.induce.moderationservice.model.enums.Decision
import com.induce.moderationservice.model.enums.TaskKind
import com.induce.moderationservice.util.validText

internal object DecisionValidator {
    fun validate(input: DecisionRequest, type: ContentType, kind: TaskKind) {
        val valid = when (input.decision) {
            Decision.APPROVED -> {
                val categoryValid = when (type) {
                    ContentType.QUESTION -> input.categoryId != null && input.categoryId > 0
                    ContentType.ANSWER -> input.categoryId == null
                }
                categoryValid && input.reasonCode == null && input.comment == null
            }
            Decision.REJECTED -> kind == TaskKind.REVIEW && input.categoryId == null &&
                input.reasonCode != null && (input.comment == null || input.comment.validText(1, 1000))
        }
        if (!valid) throw ApiFailure.INVALID_DECISION.exception()
    }
}
