package com.induce.questionsservice.dto.request

import com.induce.questionsservice.model.enums.FeedSort
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.PositiveOrZero

data class FeedFilter(
    @field:Positive val universityId: Long? = null,
    @field:Positive val facultyId: Long? = null,
    @field:Positive val categoryId: Long? = null,
    val sort: FeedSort = FeedSort.NEWEST,
    @field:PositiveOrZero val page: Int = 0,
    @field:Min(1) @field:Max(50) val size: Int = 10
)
