package com.induce.questionsservice.config.openapi

import com.induce.questionsservice.exception.ApiFailure
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.examples.Example
import io.swagger.v3.oas.models.headers.Header
import io.swagger.v3.oas.models.media.Content
import io.swagger.v3.oas.models.media.DateTimeSchema
import io.swagger.v3.oas.models.media.IntegerSchema
import io.swagger.v3.oas.models.media.JsonSchema
import io.swagger.v3.oas.models.media.MediaType
import io.swagger.v3.oas.models.media.ObjectSchema
import io.swagger.v3.oas.models.media.StringSchema
import io.swagger.v3.oas.models.responses.ApiResponse
import org.springframework.http.HttpStatus

/** Общие ответы шлюза и примеры ошибок сервиса на фактическом пути каждой операции. */
internal object QuestionResponses {
    private const val RATE_LIMIT = "Gateway ограничил частоту запросов. Повторите позже. Тело может отсутствовать."

    fun document(api: OpenAPI) {
        api.components
            .addSchemas("GatewayError", ObjectSchema()
                .description("Ответ Gateway при проверке токена или роли. Поле errorCode отсутствует.")
                .addProperty("timestamp", DateTimeSchema().description("Момент отказа на Gateway."))
                .addProperty("status", IntegerSchema().description("HTTP-статус."))
                .addProperty("error", StringSchema().description("Название HTTP-статуса."))
                .addProperty("message", StringSchema().description("Причина отказа в доступе."))
                .required(listOf("timestamp", "status", "error", "message")))
            .addResponses("Unauthorized", accessError(HttpStatus.UNAUTHORIZED, "Токен недействителен или истёк"))
            .addResponses("Forbidden", accessError(HttpStatus.FORBIDDEN, "Недостаточно прав"))
            .addResponses("RateLimited", ApiResponse().description(RATE_LIMIT))

        api.paths.forEach { (path, item) ->
            item.readOperations().filter { it.extensions?.containsKey("x-roles") == true }.forEach { operation ->
                val responses = operation.responses
                responses.addApiResponse("401", reference("Unauthorized"))
                responses.addApiResponse("403", reference("Forbidden"))
                val codes = operation.extensions["x-error-codes"] as? List<*>
                val failures = codes.orEmpty().filterIsInstance<String>().map(ApiFailure::valueOf)
                failures.groupBy { it.status }.forEach { (status, errors) ->
                    responses.addApiResponse(status.value().toString(), serviceError(path, errors))
                }
                responses.putIfAbsent("429", reference("RateLimited"))
            }
        }
    }

    private fun reference(name: String) = ApiResponse().`$ref`("#/components/responses/$name")

    private fun accessError(status: HttpStatus, message: String): ApiResponse {
        val json = MediaType().schema(JsonSchema().`$ref`("#/components/schemas/GatewayError"))
            .example(mapOf(
                "timestamp" to "2026-12-14T11:00:00Z", "status" to status.value(),
                "error" to status.reasonPhrase, "message" to message
            ))
        val description = if (status == HttpStatus.UNAUTHORIZED) {
            "JWT отсутствует, недействителен или истёк. Авторизуйтесь заново."
        } else {
            "Операция недоступна с текущей ролью. Проверьте токен в Authorize."
        }
        return ApiResponse().description(description).content(Content().addMediaType("application/json", json))
    }

    private fun serviceError(path: String, errors: List<ApiFailure>): ApiResponse {
        val json = MediaType().schema(JsonSchema().`$ref`("#/components/schemas/ErrorResponse"))
        errors.forEach { error ->
            val body = mapOf(
                "timestamp" to "2026-12-14T11:00:00Z",
                "status" to error.status.value(),
                "error" to error.status.reasonPhrase,
                "errorCode" to error.name,
                "message" to error.message,
                "path" to path.replace("{id}", QuestionExamples.QUESTION_ID)
            )
            json.addExamples(error.name, Example().summary(error.name).value(body))
        }
        val description = errors.joinToString("\n\n") { "`$it` — " + hint(it) }
        val response = ApiResponse().description(description).content(Content().addMediaType("application/json", json))
        if (ApiFailure.DAILY_QUESTION_LIMIT_EXCEEDED in errors) {
            response.description += "\n\nВозможна и другая причина. $RATE_LIMIT"
            response.addHeaderObject("Retry-After", Header()
                .description("Секунды до сброса суточного лимита. При ограничении Gateway может отсутствовать.")
                .schema(IntegerSchema().example(36000)))
        }
        return response
    }

    private fun hint(error: ApiFailure) = when (error) {
        ApiFailure.INVALID_REQUEST -> "Проверьте параметры, типы и ограничения полей."
        ApiFailure.INVALID_FACULTY -> "Проверьте вуз и принадлежность факультета этому вузу."
        ApiFailure.FORBIDDEN -> "Операция недоступна с текущей ролью."
        ApiFailure.QUESTION_NOT_FOUND -> "Вопрос не существует или недоступен этому пользователю."
        ApiFailure.ALREADY_ANSWERED -> "Вы уже отправили ответ. Проверьте историю, в том числе отклонённые ответы."
        ApiFailure.QUESTION_NOT_OPEN -> "Состояние вопроса не допускает операцию. Обновите карточку."
        ApiFailure.AFFILIATIONS_UNAVAILABLE -> "Не удалось получить привязки профиля. Повторите запрос позже."
        ApiFailure.CATALOG_UNAVAILABLE -> "Каталог недоступен. Попытка не израсходована."
        ApiFailure.DAILY_QUESTION_LIMIT_EXCEEDED -> "Попытки исчерпаны. Сверьте Retry-After и resetsAt в GET /my/limits."
    }
}
