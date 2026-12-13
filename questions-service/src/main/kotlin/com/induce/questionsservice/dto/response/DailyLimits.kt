package com.induce.questionsservice.dto.response

import java.time.Instant

data class DailyLimits(val dailyLimit: Int, val used: Int, val remaining: Int, val resetsAt: Instant)
