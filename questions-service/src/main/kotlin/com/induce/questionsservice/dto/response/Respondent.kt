package com.induce.questionsservice.dto.response

import com.induce.common.model.Role

data class Respondent(val role: Role, val course: Int?, val directionName: String?)
