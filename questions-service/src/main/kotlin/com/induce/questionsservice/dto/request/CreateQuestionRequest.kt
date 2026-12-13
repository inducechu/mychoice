package com.induce.questionsservice.dto.request

import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Positive
import org.hibernate.validator.constraints.CodePointLength

class CreateQuestionRequest(
    @field:Positive val universityId: Long,
    @field:Positive val facultyId: Long,
    text: String
) {
    @field:CodePointLength(min = 10, max = 1000)
    @field:Pattern(regexp = "[^\\x00\\p{Cs}]*")
    val text: String = text.trim()
}
