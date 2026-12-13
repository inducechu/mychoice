package com.induce.questionsservice.controller

import com.induce.common.model.Role
import com.induce.questionsservice.dto.request.CreateQuestionRequest
import com.induce.questionsservice.dto.request.FeedFilter
import com.induce.questionsservice.dto.response.FacultyQuestion
import com.induce.questionsservice.dto.response.MyQuestion
import com.induce.questionsservice.dto.response.QuestionCard
import com.induce.questionsservice.interceptor.AllRoles
import com.induce.questionsservice.interceptor.AllowedRoles
import com.induce.questionsservice.service.FacultyQuestionService
import com.induce.questionsservice.service.QuestionService
import com.induce.questionsservice.util.requestId
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import jakarta.validation.Valid
import java.util.UUID
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/questions/v1")
class QuestionController(private val service: QuestionService, private val faculty: FacultyQuestionService) {
    @AllRoles
    @GetMapping("/categories")
    fun categories() = service.categories()

    @AllowedRoles(Role.ABITURIENT)
    @GetMapping("/my/limits")
    fun limits(@RequestAttribute("actorId") author: UUID) = service.limits(author)

    @AllowedRoles(Role.ABITURIENT)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@RequestAttribute("actorId") author: UUID, @Valid @RequestBody input: CreateQuestionRequest) =
        service.create(author, input)

    @AllowedRoles(Role.ABITURIENT)
    @PostMapping("/{id}/close")
    fun close(@RequestAttribute("actorId") author: UUID, @PathVariable id: String) =
        service.close(author, requestId(id))

    @AllowedRoles(Role.STUDENT, Role.TEACHER)
    @GetMapping("/feed")
    fun feed(@RequestAttribute("actorId") userId: UUID, @Valid @ParameterObject @ModelAttribute filter: FeedFilter) =
        faculty.feed(userId, filter)

    @AllowedRoles(Role.ABITURIENT, Role.STUDENT, Role.TEACHER)
    @GetMapping("/{id}")
    @ApiResponse(responseCode = "200", content = [
        Content(schema = Schema(oneOf = [MyQuestion::class, FacultyQuestion::class]))
    ])
    fun detail(
        @RequestAttribute("actorId") userId: UUID,
        @RequestAttribute("actorRole") role: Role,
        @PathVariable id: String
    ): QuestionCard {
        val questionId = requestId(id)
        return if (role == Role.ABITURIENT) service.detail(userId, questionId) else faculty.detail(userId, questionId)
    }
}
