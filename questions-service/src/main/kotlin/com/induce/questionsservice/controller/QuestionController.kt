package com.induce.questionsservice.controller

import com.induce.common.model.Role
import com.induce.questionsservice.config.openapi.ApiErrors
import com.induce.questionsservice.config.openapi.QuestionExamples
import com.induce.questionsservice.dto.request.CreateQuestionRequest
import com.induce.questionsservice.dto.request.FeedFilter
import com.induce.questionsservice.dto.response.FacultyQuestion
import com.induce.questionsservice.dto.response.MyQuestion
import com.induce.questionsservice.dto.response.QuestionCard
import com.induce.questionsservice.exception.ApiFailure.*
import com.induce.questionsservice.interceptor.AllRoles
import com.induce.questionsservice.interceptor.AllowedRoles
import com.induce.questionsservice.service.FacultyQuestionService
import com.induce.questionsservice.service.QuestionService
import com.induce.questionsservice.util.requestId
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.links.Link
import io.swagger.v3.oas.annotations.links.LinkParameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.parameters.RequestBody as ApiBody
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import java.util.UUID
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@Tag(name = "Вопросы", description = "Категории, лимит абитуриента, создание, лента факультета и закрытие.")
@RestController
@RequestMapping("/api/questions/v1")
class QuestionController(private val service: QuestionService, private val faculty: FacultyQuestionService) {
    @Operation(
        operationId = "listQuestionCategories",
        summary = "Получить активные категории",
        description = "Используйте id для фильтра categoryId в ленте или решения модератора. " +
            "При создании вопроса категорию передавать нельзя. Состав справочника может меняться."
    )
    @ApiResponse(responseCode = "200", description = "Категории в порядке отображения.", useReturnTypeSchema = true)
    @AllRoles
    @GetMapping("/categories")
    fun categories() = service.categories()

    @Operation(
        operationId = "getMyQuestionLimits",
        summary = "Проверить остаток попыток на сегодня",
        description = "За сутки можно создать пять вопросов на все факультеты вместе. " +
            "Сброс в полночь по Москве. Отказ модератора и закрытие вопроса не возвращают попытку."
    )
    @ApiResponse(responseCode = "200", description = "Лимит, расход, остаток и время сброса.", useReturnTypeSchema = true)
    @AllowedRoles(Role.ABITURIENT)
    @GetMapping("/my/limits")
    fun limits(@RequestAttribute("actorId") author: UUID) = service.limits(author)

    @Operation(
        operationId = "createQuestion",
        summary = "Задать анонимный вопрос факультету",
        description = "Выберите вуз и принадлежащий ему факультет в каталоге. Личная привязка не требуется. " +
            "До одобрения вопрос виден автору и модераторам. Повторный POST создаст ещё один вопрос " +
            "и израсходует попытку. При обрыве связи сначала проверьте GET /my.",
        responses = [ApiResponse(
            responseCode = "201",
            description = "Вопрос сохранён и ожидает модерации. Сохраните id для чтения карточки.",
            content = [Content(
                schema = Schema(implementation = MyQuestion::class),
                examples = [ExampleObject(name = "На проверке", value = QuestionExamples.PENDING)]
            )],
            links = [Link(
                name = "QuestionById", operationId = "getQuestion",
                description = "Проверить состояние созданного вопроса.",
                parameters = [LinkParameter(name = "id", expression = "\$response.body#/id")]
            )]
        )]
    )
    @ApiErrors(INVALID_REQUEST, INVALID_FACULTY, DAILY_QUESTION_LIMIT_EXCEEDED, CATALOG_UNAVAILABLE)
    @AllowedRoles(Role.ABITURIENT)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @RequestAttribute("actorId") author: UUID,
        @ApiBody(
            description = "Выберите вуз через GET /api/university/v1/universities, " +
                "затем факультет через GET /api/university/v1/universities/{id}/faculties.",
            required = true,
            content = [Content(
                schema = Schema(implementation = CreateQuestionRequest::class),
                examples = [ExampleObject(name = "Учебный процесс", value = QuestionExamples.QUESTION_BODY)]
            )]
        )
        @Valid @RequestBody input: CreateQuestionRequest
    ) = service.create(author, input)

    @Operation(
        operationId = "closeQuestion",
        summary = "Закрыть свой открытый вопрос",
        description = "Новые ответы больше не принимаются. Ранее отправленный ответ может пройти проверку " +
            "уже после закрытия. Повторное закрытие сохраняет closedAt. Для PENDING и REJECTED вернётся 409.",
        responses = [ApiResponse(
            responseCode = "200",
            description = "Закрытый вопрос. Одобренные ответы по-прежнему доступны автору.",
            content = [Content(
                schema = Schema(implementation = MyQuestion::class),
                examples = [ExampleObject(name = "Закрыт автором", value = QuestionExamples.CLOSED)]
            )],
            links = [Link(
                name = "ApprovedAnswers", operationId = "listApprovedAnswers",
                parameters = [LinkParameter(name = "id", expression = "\$response.body#/id")]
            )]
        )]
    )
    @ApiErrors(INVALID_REQUEST, QUESTION_NOT_FOUND, QUESTION_NOT_OPEN)
    @AllowedRoles(Role.ABITURIENT)
    @PostMapping("/{id}/close")
    fun close(
        @RequestAttribute("actorId") author: UUID,
        @Parameter(
            description = "UUID собственного вопроса.",
            schema = Schema(format = "uuid"), example = QuestionExamples.QUESTION_ID
        )
        @PathVariable id: String
    ) = service.close(author, requestId(id))

    @Operation(
        operationId = "getQuestionFeed",
        summary = "Найти открытые вопросы своих факультетов",
        description = "Вуз и факультет должны совпадать в одной привязке профиля. " +
            "Фильтры сужают доступный список. Вопрос исчезает из вашей ленты сразу после отправки ответа " +
            "и не возвращается при отказе. Пока вопрос открыт, его можно прочитать по ID."
    )
    @ApiResponse(
        responseCode = "200",
        description = "Страница вопросов. Если подходящих привязок или вопросов нет, content пуст.",
        useReturnTypeSchema = true,
        content = [Content(examples = [
            ExampleObject(name = "Есть вопросы", value = QuestionExamples.FEED),
            ExampleObject(name = "Пустая лента", value = QuestionExamples.EMPTY_PAGE)
        ])]
    )
    @ApiErrors(INVALID_REQUEST, AFFILIATIONS_UNAVAILABLE)
    @AllowedRoles(Role.STUDENT, Role.TEACHER)
    @GetMapping("/feed")
    fun feed(
        @RequestAttribute("actorId") userId: UUID,
        @Valid @ParameterObject @ModelAttribute filter: FeedFilter
    ) = faculty.feed(userId, filter)

    @Operation(
        operationId = "getQuestion",
        summary = "Открыть карточку вопроса с учётом роли",
        description = "**Автор** видит свой вопрос в любом состоянии, статус и число одобренных ответов. " +
            "Сами ответы запрашиваются отдельно через GET /{id}/answers.\n\n" +
            "**Студент или преподаватель** видит только открытый вопрос своего факультета и свой ответ. " +
            "Вне своего факультета или после закрытия отвечающий получает 404."
    )
    @ApiResponse(
        responseCode = "200",
        description = "MyQuestion для автора, FacultyQuestion для отвечающего. Выберите пример по роли.",
        content = [Content(
            schema = Schema(oneOf = [MyQuestion::class, FacultyQuestion::class]),
            examples = [
                ExampleObject(name = "Автор · открыт", value = QuestionExamples.OPEN),
                ExampleObject(name = "Автор · отказ", value = QuestionExamples.REJECTED),
                ExampleObject(name = "Факультет · до ответа", value = QuestionExamples.FACULTY),
                ExampleObject(name = "Факультет · свой ответ", value = QuestionExamples.WITH_MY_ANSWER)
            ]
        )]
    )
    @ApiErrors(INVALID_REQUEST, QUESTION_NOT_FOUND, AFFILIATIONS_UNAVAILABLE)
    @AllowedRoles(Role.ABITURIENT, Role.STUDENT, Role.TEACHER)
    @GetMapping("/{id}")
    fun detail(
        @RequestAttribute("actorId") userId: UUID,
        @RequestAttribute("actorRole") role: Role,
        @Parameter(
            description = "UUID вопроса из истории или ленты.",
            schema = Schema(format = "uuid"), example = QuestionExamples.QUESTION_ID
        )
        @PathVariable id: String
    ): QuestionCard {
        val questionId = requestId(id)
        return if (role == Role.ABITURIENT) service.detail(userId, questionId) else faculty.detail(userId, questionId)
    }
}
