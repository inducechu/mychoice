package com.induce.questionsservice.controller

import com.induce.common.model.Role
import com.induce.questionsservice.config.openapi.ApiErrors
import com.induce.questionsservice.config.openapi.QuestionExamples
import com.induce.questionsservice.dto.request.CreateAnswerRequest
import com.induce.questionsservice.dto.response.MyAnswer
import com.induce.questionsservice.exception.ApiFailure.*
import com.induce.questionsservice.interceptor.AllowedRoles
import com.induce.questionsservice.service.AnswerService
import com.induce.questionsservice.util.requestId
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.links.Link
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.parameters.RequestBody as ApiBody
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import java.util.UUID
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@Tag(name = "Ответы", description = "Отправка ответа на проверку и чтение одобренных ответов автором вопроса.")
@RestController
@RequestMapping("/api/questions/v1/{id}/answers")
class AnswerController(private val service: AnswerService) {
    @Operation(
        operationId = "createAnswer",
        summary = "Ответить на вопрос своего факультета",
        description = "Требуются открытый вопрос и действующая привязка к его вузу и факультету. " +
            "Доступна одна попытка на человека, даже если ответ отклонили. Редактирование недоступно. " +
            "Если вопрос закрылся во время отправки, возможен 409. Уже закрытый вопрос скрыт за 404.",
        responses = [ApiResponse(
            responseCode = "201",
            description = "Ответ ожидает проверки. Абитуриент его пока не видит.",
            content = [Content(
                schema = Schema(implementation = MyAnswer::class),
                examples = [ExampleObject(name = "На проверке", value = QuestionExamples.PENDING_ANSWER)]
            )],
            links = [Link(name = "MyAnswers", operationId = "listMyAnswers", description = "Проверить статус в истории.")]
        )]
    )
    @ApiErrors(INVALID_REQUEST, QUESTION_NOT_FOUND, ALREADY_ANSWERED, QUESTION_NOT_OPEN, AFFILIATIONS_UNAVAILABLE)
    @AllowedRoles(Role.STUDENT, Role.TEACHER)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @RequestAttribute("actorId") userId: UUID,
        @RequestAttribute("actorRole") role: Role,
        @Parameter(
            description = "UUID открытого вопроса из ленты.",
            schema = Schema(format = "uuid"), example = QuestionExamples.QUESTION_ID
        )
        @PathVariable id: String,
        @ApiBody(
            description = "Достаточно текста. Курс и направление студента определяются на момент отправки.",
            required = true,
            content = [Content(
                schema = Schema(implementation = CreateAnswerRequest::class),
                examples = [ExampleObject(name = "Опыт студента", value = QuestionExamples.ANSWER_BODY)]
            )]
        )
        @Valid @RequestBody input: CreateAnswerRequest
    ) = service.create(userId, role, requestId(id), input)

    @Operation(
        operationId = "listApprovedAnswers",
        summary = "Прочитать одобренные ответы на свой вопрос",
        description = "Сначала идут ранние ответы по времени отправки. Доступ сохраняется после закрытия. " +
            "Пустая страница не раскрывает количество ожидающих или отклонённых ответов. " +
            "Подпись преподавателя содержит только роль. Курс и направление студента могут быть неизвестны."
    )
    @ApiResponse(
        responseCode = "200",
        description = "Страница анонимных ответов, видимых автору.",
        useReturnTypeSchema = true,
        content = [Content(examples = [
            ExampleObject(name = "Ответ студента", value = QuestionExamples.STUDENT_ANSWERS),
            ExampleObject(name = "Ответ преподавателя", value = QuestionExamples.TEACHER_ANSWERS),
            ExampleObject(name = "Нет одобренных ответов", value = QuestionExamples.EMPTY_PAGE)
        ])]
    )
    @ApiErrors(INVALID_REQUEST, QUESTION_NOT_FOUND)
    @AllowedRoles(Role.ABITURIENT)
    @GetMapping
    fun approved(
        @RequestAttribute("actorId") author: UUID,
        @Parameter(
            description = "UUID собственного вопроса.",
            schema = Schema(format = "uuid"), example = QuestionExamples.QUESTION_ID
        )
        @PathVariable id: String,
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
    ) = service.approved(author, requestId(id), page, size)
}
