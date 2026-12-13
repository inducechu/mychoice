package com.induce.moderationservice.controller

import com.induce.moderationservice.dto.request.DecisionRequest
import com.induce.moderationservice.exception.ApiFailure
import com.induce.moderationservice.model.enums.ContentType
import com.induce.moderationservice.model.enums.RequestStatus
import com.induce.moderationservice.model.enums.TaskKind
import com.induce.moderationservice.service.ModerationService
import com.induce.moderationservice.util.uuid
import jakarta.validation.Valid
import java.util.UUID
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestAttribute
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/moderation/v1/requests")
class ModerationController(private val service: ModerationService) {
    @GetMapping
    fun list(
        @RequestParam(defaultValue = "PENDING") status: RequestStatus,
        @RequestParam(required = false) contentType: ContentType?,
        @RequestParam(required = false) taskKind: TaskKind?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int
    ) = service.list(status, contentType, taskKind, page, size)

    @GetMapping("/{id}")
    fun detail(@PathVariable id: String) = service.detail(requestId(id))

    @PostMapping("/{id}/decision")
    fun decide(
        @PathVariable id: String,
        @RequestAttribute("moderatorId") moderatorId: UUID,
        @Valid @RequestBody input: DecisionRequest
    ) = service.decide(requestId(id), moderatorId, input)

    private fun requestId(value: String): UUID = try {
        uuid(value)
    } catch (_: IllegalArgumentException) {
        throw ApiFailure.INVALID_REQUEST.exception()
    }
}
