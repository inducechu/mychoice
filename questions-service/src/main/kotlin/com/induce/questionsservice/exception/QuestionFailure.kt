package com.induce.questionsservice.exception

class QuestionFailure(val error: ApiFailure, val retryAfter: Long?) : RuntimeException(error.message)
