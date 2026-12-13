# MyChoice · common:outbox

Библиотека для записи события в PostgreSQL вместе с изменением бизнес-данных и последующей отправки в Kafka. Первый выпуск этапа 7.1. Потребители — будущие `questions-service` и `moderation-service`. Переход существующего `auth-service` на эту библиотеку отложен.

[План](../../PLAN.md) · [Контракты](../../QUESTIONS-CONTRACTS.md) · [Схема PostgreSQL](schema/outbox_events.sql) · [Тесты](src/test/kotlin/com/induce/common/outbox/)

## Установка из архива

1. Распакуйте архив в корень MyChoice рядом с `settings.gradle.kts`. В нём должны появиться `common/outbox/build.gradle.kts`, `common/outbox/src` и `common/outbox/schema`.
2. В архиве есть корневой `settings.gradle.kts` на основе переданной версии с учётом уже выполненного исключения review-service. Если ваша версия с тех пор менялась, сохраните её и добавьте только строку `include(":common:outbox")`. Оставьте существующее подключение common.
3. Корневые Markdown-файлы содержат актуальные договорённости по проекту. Если у вас есть собственные изменения в этих документах, объедините их перед заменой.
4. Из корня выполните `./gradlew :common:outbox:clean :common:outbox:build`. В Windows используйте `gradlew.bat`. Без Wrapper можно использовать установленный Gradle 9.4.0 с JDK 21. Для модульных тестов PostgreSQL и Kafka не нужны.

Библиотека собирается как обычный JAR. Для этого этапа достаточно регистрации в Gradle. Запускать контейнеры, применять SQL в существующих базах или править зависимости корневого common не нужно.

## Как подключить в новом сервисе

Зависимость в build.gradle.kts приложения и включение в основной конфигурации Spring Boot.

```kotlin
implementation(project(":common:outbox"))
```

```kotlin
import com.induce.common.outbox.config.EnableMyChoiceOutbox

@SpringBootApplication
@EnableMyChoiceOutbox
class QuestionsServiceApplication
```

Сервису нужны драйвер PostgreSQL, один общий DataSource, JdbcTemplate, менеджер транзакций Spring для этой базы и KafkaTemplate<String, ByteArray>. Spring Boot с JPA и обычным JpaTransactionManager поддерживает участие JDBC в этой же транзакции. При нескольких источниках данных конфигурацию нужно адаптировать. Для подключения операторов JPA в самом сервисе сохраняются его обычные зависимости.

Включите SQL из [шаблона](schema/outbox_events.sql) в начальную миграцию Flyway каждой новой базы до запуска планировщика. Файл лежит вне ресурсов JAR, поэтому он не запускается автоматически и не конфликтует с номерами миграций другого сервиса. Схема соответствует V3 из auth-service. В существующей базе auth повторно выполнять её нельзя.

### Запись

Внутри метода сервиса с `@Transactional` подготовьте UUID один раз. В сериализованном сообщении это значение должно быть в `event_id`. Пример ниже использует уже собранное Protobuf-событие `message`. Саму схему события добавим в common-proto на следующем шаге.

```kotlin
import com.induce.common.outbox.model.OutboxEvent
import com.induce.common.outbox.service.OutboxWriter
import java.util.UUID

// outboxWriter внедрён через конструктор сервиса.
outboxWriter.write(
    OutboxEvent(
        id = UUID.fromString(message.eventId),
        aggregateType = "questions-service:QUESTION",
        aggregateId = UUID.fromString(message.contentId),
        eventType = "ModerationRequested",
        topic = "moderation.requested",
        payload = message.toByteArray()
    )
)
```

Вызов [OutboxWriter.write](src/main/kotlin/com/induce/common/outbox/service/OutboxWriter.kt) требует активной транзакции записи. Вне неё Spring выбросит IllegalTransactionStateException. Транзакция только для чтения также отклоняется. При откате изменения предметной области запись в outbox_events отменяется. Повторный INSERT с тем же id завершится ошибкой уникальности.

Ключ Kafka составляется как `aggregateType:aggregateId`. Для сообщений модерации aggregateType равен `source_service:content_type`, например `questions-service:ANSWER`. Для результата модерации источник материала тот же. aggregateId равен content_id. Повторная отправка сохраняет id, ключ и полезную нагрузку. Библиотека принимает готовый массив байтов и не меняет его.

### Настройки приложения

```yaml
outbox:
  publisher:
    enabled: true
    batch-size: 50
    max-attempts: 10
    fixed-delay-ms: 1000
    send-timeout-ms: 10000

spring:
  kafka:
    bootstrap-servers: kafka:9092
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.apache.kafka.common.serialization.ByteArraySerializer
      acks: all
      properties:
        enable.idempotence: true
        max.block.ms: 5000
        request.timeout.ms: 5000
        delivery.timeout.ms: 10000
```

Значения outbox показаны по умолчанию. При `enabled: false` можно писать новые события, отправитель не создаётся. Явно создайте рабочие топики средствами приложения. В проектном Compose автоматическое создание отключено.

### Доставка и сбои

- [Отправитель](src/main/kotlin/com/induce/common/outbox/service/OutboxPublisher.kt) выбирает до batch-size идентификаторов NEW. Каждый обрабатывается в своей транзакции. [Репозиторий](src/main/kotlin/com/induce/common/outbox/repository/OutboxEventRepository.kt) повторно проверяет статус и блокирует строку через FOR UPDATE SKIP LOCKED. Занятые или уже опубликованные записи пропускаются.
- После подтверждения Kafka статус меняется на PUBLISHED и заполняется published_at. При ошибке отправки растёт attempts. До max-attempts строка остаётся NEW, затем становится FAILED. В last_error сохраняется имя типа исключения. Сам отправитель не пишет полезную нагрузку в лог.
- Отправка последовательная. Блокировка одной записи и соединение с БД удерживаются до результата отправки. send-timeout-ms ограничивает ожидание подтверждения после возврата KafkaTemplate.send. Получение метаданных брокера может отдельно занять до max.block.ms. Новый цикл начинается через fixed-delay-ms после завершения предыдущего.
- Между подтверждением Kafka и фиксацией БД возможен сбой. Доставка может повториться. Потребитель должен распознавать дубли по event_id, request_id и текущему состоянию материала. Глобальный порядок отправки при нескольких обработчиках не гарантирован.
- FAILED требует разбора. После устранения причины проверьте, не было ли сообщение уже обработано. При необходимости в транзакции верните конкретную запись FAILED в NEW, обнулите attempts и last_error, сохранив id и payload. Автоматического удаления и повторного запуска FAILED в этом выпуске нет. Ограничьте доступ к payload и определите срок хранения до работы с реальными данными.

## Проверки выпуска

- Gradle 9.4.0, JDK 21, Kotlin 2.2.21 и Spring Boot 4.0.4. Девять модульных тестов проверяют условия записи, параметры, ключ и байты, пропуск занятой строки, таймаут, ошибку и откат.
- Проверка на временном стенде с PostgreSQL 15.18, JpaTransactionManager и Kafka 4.1.0 подтвердила откат общей транзакции, доставку с исходным ключом и байтами, PUBLISHED, пропуск занятой строки и FAILED после двух ошибок при тестовом лимите 2. Отдельно проверено отключение публикации с сохранением OutboxWriter.
- Проверка зависимостей показала, что runtimeClasspath модуля common остаётся без Kafka и JDBC. Полный запуск MyChoice и интеграционные тесты будущих сервисов в этап 7.1 не входят.
