package com.induce.questionsservice.config.openapi

import com.induce.common.model.Role
import com.induce.questionsservice.dto.request.CreateAnswerRequest
import com.induce.questionsservice.dto.request.CreateQuestionRequest
import com.induce.questionsservice.dto.response.ErrorResponse
import com.induce.questionsservice.interceptor.AllRoles
import com.induce.questionsservice.interceptor.AllowedRoles
import io.swagger.v3.core.converter.ModelConverters
import io.swagger.v3.oas.annotations.OpenAPIDefinition
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType
import io.swagger.v3.oas.annotations.info.Info
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.security.SecurityScheme
import io.swagger.v3.oas.models.media.JsonSchema
import org.springdoc.core.customizers.OpenApiCustomizer
import org.springdoc.core.customizers.OperationCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@OpenAPIDefinition(
    info = Info(
        title = "MyChoice · Анонимные вопросы",
        version = "v1",
        description = """Вопрос адресуется факультету или институту. Вопросы и ответы проходят премодерацию.

**Как начать**

1. Через `POST /api/auth/login` получите JWT. В **Authorize** вставьте значение `token` без префикса Bearer.
2. **Абитуриент** выбирает вуз и факультет из каталога, проверяет лимит и задаёт вопрос. Статус доступен в `GET /my`.
3. **Студент или преподаватель** с привязкой к этому факультету находит открытый вопрос в `GET /feed` и отвечает один раз.
4. После одобрения ответ доступен автору вопроса в `GET /{id}/answers`. При смене роли замените токен.

Все пути выше, кроме входа, указаны относительно `/api/questions/v1`. ID в примерах условные.
Даты передаются в UTC. Для страниц нумерация начинается с нуля, по умолчанию 10 записей, максимум 50.
Запросы POST через **Try it out** изменяют данные стенда."""
    ),
    security = [SecurityRequirement(name = "bearerAuth")]
)
@SecurityScheme(
    name = "bearerAuth",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT",
    description = "JWT из поля token ответа на POST /api/auth/login. Swagger UI добавит Bearer автоматически."
)
@Configuration(proxyBeanMethods = false)
class QuestionsOpenApiConfig {
    @Bean
    fun questionOperations() = OperationCustomizer { operation, handler ->
        val roles = when {
            handler.hasMethodAnnotation(AllRoles::class.java) -> Role.entries
            else -> handler.getMethodAnnotation(AllowedRoles::class.java)?.value?.toList()
        } ?: return@OperationCustomizer operation

        operation.addExtension("x-roles", roles.map { it.name })
        operation.description = "**Доступ** · " + roles.joinToString { "`$it`" } +
            "\n\n" + operation.description.orEmpty()
        handler.getMethodAnnotation(ApiErrors::class.java)?.let { errors ->
            operation.addExtension("x-error-codes", errors.value.map { it.name })
        }
        operation
    }

    @Bean
    fun questionContract() = OpenApiCustomizer { api ->
        val components = api.components
        ModelConverters.getInstance(true).read(ErrorResponse::class.java).forEach { (name, schema) ->
            components.addSchemas(name, schema)
        }
        // Клиентские валидаторы JSON Schema не всегда поддерживают Java-класс символов \p{Cs}.
        listOf(CreateQuestionRequest::class.java, CreateAnswerRequest::class.java).forEach { dto ->
            components.schemas[dto.simpleName]?.properties?.get("text")?.pattern = "^[^\\u0000\\uD800-\\uDFFF]*$"
        }
        // OpenAPI 3.1 игнорирует nullable у ссылок. В наших DTO необязательные ссылки допускают JSON null.
        components.schemas.values.forEach { model ->
            model.properties.orEmpty().forEach { (name, property) ->
                val ref = property.`$ref`
                if (ref != null && name !in model.required.orEmpty()) {
                    model.properties[name] = JsonSchema().description(property.description)
                        .addAnyOfItem(JsonSchema().`$ref`(ref))
                        .addAnyOfItem(JsonSchema().types(setOf("null")))
                }
            }
        }
        QuestionResponses.document(api)
    }
}
