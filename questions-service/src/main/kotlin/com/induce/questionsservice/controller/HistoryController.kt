package com.induce.questionsservice.controller

import com.induce.common.model.Role
import com.induce.questionsservice.config.openapi.ApiErrors
import com.induce.questionsservice.config.openapi.QuestionExamples
import com.induce.questionsservice.exception.ApiFailure.INVALID_REQUEST
import com.induce.questionsservice.interceptor.AllowedRoles
import com.induce.questionsservice.model.enums.AnswerStatus
import com.induce.questionsservice.model.enums.QuestionStatus
import com.induce.questionsservice.service.HistoryService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import java.util.UUID
import org.springframework.web.bind.annotation.*

@Tag(name = "Моя история", description = "Личные вопросы и ответы. Сначала показываются новые записи.")
@RestController
@RequestMapping("/api/questions/v1")
class HistoryController(private val history: HistoryService) {
    @Operation(
        operationId = "listMyQuestions",
        summary = "Получить историю своих вопросов",
        description = "Без фильтра возвращаются вопросы во всех состояниях. Счётчик учитывает только одобренные " +
            "ответы. Причина отказа относится к вопросу абитуриента."
    )
    @ApiResponse(
        responseCode = "200",
        description = "Страница вопросов абитуриента.",
        useReturnTypeSchema = true,
        content = [Content(examples = [ExampleObject(name = "Закрытый вопрос", value = QuestionExamples.MY_QUESTIONS)])]
    )
    @ApiErrors(INVALID_REQUEST)
    @AllowedRoles(Role.ABITURIENT)
    @GetMapping("/my")
    fun myQuestions(
        @RequestAttribute("actorId") author: UUID,
        @Parameter(description = "Состояние вопроса. OPEN — можно отвечать, CLOSED — закрыт автором.")
        @RequestParam(required = false) status: QuestionStatus?,
        @Parameter(
            description = "Номер страницы с нуля.",
            schema = Schema(type = "integer", format = "int32", defaultValue = "0", minimum = "0")
        )
        @RequestParam(defaultValue = "0") page: Int,
        @Parameter(
            description = "Вопросов на странице.",
            schema = Schema(type = "integer", format = "int32", defaultValue = "10", minimum = "1", maximum = "50")
        )
        @RequestParam(defaultValue = "10") size: Int
    ) = history.myQuestions(author, status, page, size)

    @Operation(
        operationId = "listMyAnswers",
        summary = "Проверить статусы своих ответов",
        description = "В каждой записи есть исходный вопрос и его текущий статус. История сохраняется после " +
            "закрытия вопроса и смены факультета. Для отклонённого ответа доступна причина отказа."
    )
    @ApiResponse(
        responseCode = "200",
        description = "Страница ответов текущего пользователя.",
        useReturnTypeSchema = true,
        content = [Content(examples = [ExampleObject(name = "Одобренный ответ", value = QuestionExamples.MY_ANSWERS)])]
    )
    @ApiErrors(INVALID_REQUEST)
    @AllowedRoles(Role.STUDENT, Role.TEACHER)
    @GetMapping("/answers/my")
    fun myAnswers(
        @RequestAttribute("actorId") author: UUID,
        @Parameter(description = "Статус проверки ответа. Без фильтра возвращаются все ваши ответы.")
        @RequestParam(required = false) status: AnswerStatus?,
        @Parameter(
            description = "Номер страницы с нуля.",
            schema = Schema(type = "integer", format = "int32", defaultValue = "0", minimum = "0")
        )
        @RequestParam(defaultValue = "0") page: Int,
        @Parameter(
            description = "Ответов на странице.",
            schema = Schema(type = "integer", format = "int32", defaultValue = "10", minimum = "1", maximum = "50")
        )
        @RequestParam(defaultValue = "10") size: Int
    ) = history.myAnswers(author, status, page, size)
}
