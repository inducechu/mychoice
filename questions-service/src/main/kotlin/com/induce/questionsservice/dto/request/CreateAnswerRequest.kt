package com.induce.questionsservice.dto.request

import jakarta.validation.constraints.Pattern
import org.hibernate.validator.constraints.CodePointLength

class CreateAnswerRequest(
    text: String
) {
    @field:CodePointLength(min = 10, max = 3000)
    @field:Pattern(regexp = "[^\\x00\\p{Cs}]*")
    val text: String = text.trim()
}
