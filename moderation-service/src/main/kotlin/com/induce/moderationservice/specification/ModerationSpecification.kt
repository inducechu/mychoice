package com.induce.moderationservice.specification

import com.induce.moderationservice.model.ModerationRequest
import com.induce.moderationservice.model.enums.ContentType
import com.induce.moderationservice.model.enums.RequestStatus
import com.induce.moderationservice.model.enums.TaskKind
import org.springframework.data.jpa.domain.Specification

object ModerationSpecification {
    fun filter(status: RequestStatus, type: ContentType?, kind: TaskKind?) =
        Specification<ModerationRequest> { root, _, cb ->
            val predicates = mutableListOf(cb.equal(root.get<RequestStatus>("status"), status))
            if (type != null) predicates += cb.equal(root.get<ContentType>("contentType"), type)
            if (kind != null) predicates += cb.equal(root.get<TaskKind>("taskKind"), kind)
            cb.and(*predicates.toTypedArray())
        }
}
