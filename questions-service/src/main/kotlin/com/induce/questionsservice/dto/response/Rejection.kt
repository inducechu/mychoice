package com.induce.questionsservice.dto.response

import com.induce.questionsservice.model.enums.ReasonCode

data class Rejection(val reasonCode: ReasonCode, val comment: String?)
