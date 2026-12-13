package com.induce.questionsservice.controller

import com.induce.common.model.Role
import com.induce.questionsservice.interceptor.AllowedRoles
import com.induce.questionsservice.model.enums.AnswerStatus
import com.induce.questionsservice.model.enums.QuestionStatus
import com.induce.questionsservice.service.HistoryService
import java.util.UUID
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/questions/v1")
class HistoryController(private val history: HistoryService) {
    @AllowedRoles(Role.ABITURIENT)
    @GetMapping("/my")
    fun myQuestions(
        @RequestAttribute("actorId") author: UUID,
        @RequestParam(required = false) status: QuestionStatus?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int
    ) = history.myQuestions(author, status, page, size)

    @AllowedRoles(Role.STUDENT, Role.TEACHER)
    @GetMapping("/answers/my")
    fun myAnswers(
        @RequestAttribute("actorId") author: UUID,
        @RequestParam(required = false) status: AnswerStatus?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int
    ) = history.myAnswers(author, status, page, size)
}
