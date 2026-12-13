package com.induce.questionsservice.controller

import com.induce.common.model.Role
import com.induce.questionsservice.dto.request.CreateAnswerRequest
import com.induce.questionsservice.interceptor.AllowedRoles
import com.induce.questionsservice.service.AnswerService
import com.induce.questionsservice.util.requestId
import jakarta.validation.Valid
import java.util.UUID
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/questions/v1/{id}/answers")
class AnswerController(private val service: AnswerService) {
    @AllowedRoles(Role.STUDENT, Role.TEACHER)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @RequestAttribute("actorId") userId: UUID,
        @RequestAttribute("actorRole") role: Role,
        @PathVariable id: String,
        @Valid @RequestBody input: CreateAnswerRequest
    ) = service.create(userId, role, requestId(id), input)

    @AllowedRoles(Role.ABITURIENT)
    @GetMapping
    fun approved(
        @RequestAttribute("actorId") author: UUID,
        @PathVariable id: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int
    ) = service.approved(author, requestId(id), page, size)
}
