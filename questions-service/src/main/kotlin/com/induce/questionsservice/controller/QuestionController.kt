package com.induce.questionsservice.controller

import com.induce.questionsservice.dto.request.CreateQuestionRequest
import com.induce.questionsservice.exception.ApiFailure
import com.induce.questionsservice.interceptor.AllRoles
import com.induce.questionsservice.service.QuestionService
import com.induce.questionsservice.util.uuid
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/questions/v1")
class QuestionController(private val service: QuestionService) {
    @AllRoles
    @GetMapping("/categories")
    fun categories() = service.categories()

    @GetMapping("/my/limits")
    fun limits(@RequestAttribute("actorId") author: UUID) = service.limits(author)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@RequestAttribute("actorId") author: UUID, @Valid @RequestBody input: CreateQuestionRequest) =
        service.create(author, input)

    @GetMapping("/{id}")
    fun detail(@RequestAttribute("actorId") author: UUID, @PathVariable id: String) =
        service.detail(author, try {
            uuid(id)
        } catch (_: IllegalArgumentException) {
            throw ApiFailure.INVALID_REQUEST.exception()
        })
}
