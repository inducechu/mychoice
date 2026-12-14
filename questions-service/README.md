# questions-service · Анонимные вопросы факультету

Абитуриент задаёт вопрос факультету или институту. После проверки его видят студенты и преподаватели этого факультета. Каждый может ответить один раз. Автор вопроса получает только одобренные ответы. Сервис хранит исходные тексты, права владения, категории, состояния и суточный лимит. Решение о содержании принимает [moderation-service](../moderation-service/README.md).

| API через Gateway | Внутри Compose | PostgreSQL |
|---|---|---|
| `/api/questions/v1` · [OpenAPI](http://localhost:8080/api/questions/v3/api-docs) | HTTP `8084` | `mychoice_questions` |

**С чего начать** · [Контроллеры](src/main/kotlin/com/induce/questionsservice/controller) · [QuestionService](src/main/kotlin/com/induce/questionsservice/service/QuestionService.kt) · [Модели](src/main/kotlin/com/induce/questionsservice/model) · [Конфигурация](src/main/resources/application.yaml) · [Swagger UI](#swagger-ui) · [Запуск](#запуск) · [Технический долг](#технический-долг)

## Кто что видит

| Пользователь | Доступ |
|---|---|
| Автор вопроса | Все свои вопросы, включая ожидающие проверки и отклонённые. Видит причину отказа по своему вопросу, число одобренных ответов и сами одобренные ответы. |
| Другой абитуриент | Не видит вопрос и ответы. Чтение и закрытие по чужому UUID возвращают `404`. |
| Студент или преподаватель | Открытый вопрос при текущей привязке к нужной паре вуз/факультет. В карточке видит только собственный ответ и причину его отклонения. Не видит чужих ответов и их количества. |
| Автор ответа после закрытия или смены факультета | В личной истории сохраняются свой ответ, текст и статус исходного вопроса. Доступ к истории требует роли студента или преподавателя. |
| Модератор или администратор | В этом API доступен справочник категорий. Проверка текстов идёт через отдельную очередь модерации. |

Анонимность относится к данным, которые получают участники. UUID авторов хранятся в БД для проверки прав и лимитов. В пользовательских карточках нет идентификаторов профилей, ФИО и email. Сведения, написанные человеком в самом тексте, требуют проверки модератором. Вопросы не публикуются в общем поиске или FAQ.

## Состояния и правила

```text
Вопрос   PENDING ── одобрение и активная категория ──▶ OPEN ── автор закрыл ──▶ CLOSED
                 └─ отказ ───────────────────────────▶ REJECTED

Ответ    PENDING ── одобрение ──▶ APPROVED
                 └─ отказ ──────▶ REJECTED
```

1. **Создание.** [QuestionService](src/main/kotlin/com/induce/questionsservice/service/QuestionService.kt) проверяет вуз и факультет в [каталоге](../university-service/README.md). Абитуриенту не нужна собственная привязка. Разрешено 5 вопросов в сутки на аккаунт по `Europe/Moscow`. Отклонение не возвращает попытку. Ошибка проверки адресата не расходует её.
2. **Категория.** Модератор выбирает одну активную категорию. [Начальный справочник](src/main/resources/db/migration/V2__seed_question_categories.sql) содержит «Поступление», «Учебный процесс», «Общежитие» и «Другое». Если выбранная категория недоступна к моменту применения решения, вопрос остаётся `PENDING`. Создаётся новая заявка `CATEGORY_RESELECT` без списания попытки.
3. **Лента.** [FacultyQuestionService](src/main/kotlin/com/induce/questionsservice/service/FacultyQuestionService.kt) получает привязки через [GetUserAffiliations](../common-proto/src/main/proto/user_internal.proto). Вуз и факультет должны совпасть в одной записи. [Фильтр ленты](src/main/kotlin/com/induce/questionsservice/specification/QuestionSpecification.kt) исключает вопросы с любым собственным ответом, в том числе отклонённым. Карточка по ID остаётся доступной до закрытия при сохранении привязки.
4. **Одна попытка ответа.** [AnswerService](src/main/kotlin/com/induce/questionsservice/service/AnswerService.kt) повторно проверяет привязку. В транзакции блокирует вопрос и ещё раз проверяет `OPEN`. Уникальность пары `question_id, author_id` закреплена в БД. После отказа может ответить другой пользователь.
5. **Закрытие.** Автор закрывает только `OPEN`. Повторный вызов для `CLOSED` сохраняет `closedAt`. Новые ответы больше не принимаются. Модерация уже отправленного ответа продолжается. После одобрения ответ появляется у автора, а вопрос остаётся закрытым.

Редактирование, удаление, жалобы, лучший ответ, теги и адресация конкретной программе в этот сценарий не входят.

## Swagger UI

1. Откройте [Swagger UI на Gateway](http://localhost:8080/swagger-ui.html). В списке определений выберите **Сервис Авторизации** и выполните `POST /api/auth/login` для тестовой учётной записи.
2. Скопируйте значение `token` без кавычек. Выберите **Анонимные вопросы** и нажмите **Authorize**. Вставьте JWT без слова `Bearer`. Swagger UI сформирует заголовок сам. При переходе к другой роли замените токен.
3. Начните с чтения `GET /categories`. Для абитуриента проверьте `GET /my/limits`. Для студента или преподавателя откройте `GET /feed`. В **Try it out** используйте реальные ID своего стенда. Создание вопроса расходует попытку, а отправку ответа повторить нельзя.
4. Чтобы увидеть оба представления карточки без записи в БД, раскройте `GET /{id}` и переключайте примеры ответа `200`. После отправки настоящего вопроса дождитесь проверки через [модерацию](../moderation-service/README.md).

[Спецификация OpenAPI 3.1 в JSON](http://localhost:8080/api/questions/v3/api-docs) доступен через Gateway без JWT. Авторизация требуется для самих бизнес-операций. URL подходит для импорта методов в Postman. Для сквозного прогона используйте отдельную коллекцию с проверками.

| Элемент контракта | Применение в клиенте |
|---|---|
| `oneOf` в `getQuestion` | У автора есть `status` и `approvedAnswerCount`, у отвечающего — `myAnswer`, который до ответа равен `null`. Отдельного поля с типом карточки нет. |
| `x-roles` | Список ролей для показа доступных действий. Владелец, факультет и состояние вопроса проверяются на сервере. |
| `x-error-codes` | Коды бизнес-ошибок конкретной операции, если они есть. У `401` и `403` от Gateway может отсутствовать `errorCode`. При `429` без тела учитывайте ограничение частоты запросов шлюзом. |
| `links` | Описывают переходы от создания к карточке, от закрытия к ответам и от отправки ответа к истории. Поддержка переходов зависит от клиента. Swagger UI не выполняет цепочку автоматически. |

### Как поддерживать документацию

- В [контроллерах](src/main/kotlin/com/induce/questionsservice/controller) задавайте уникальный `operationId`, краткое название и описание через `@Operation`. Для `links` помещайте `ApiResponse` внутрь `@Operation.responses`. При смене `operationId` проверьте ссылки и клиентов, сгенерированных по OpenAPI.
- [QuestionsOpenApiConfig](src/main/kotlin/com/induce/questionsservice/config/openapi/QuestionsOpenApiConfig.kt) берёт роли из `@AllowedRoles` и `@AllRoles`. Список ошибок задаёт `@ApiErrors` рядом с методом. [QuestionResponses](src/main/kotlin/com/induce/questionsservice/config/openapi/QuestionResponses.kt) формирует ответы из [ApiFailure](src/main/kotlin/com/induce/questionsservice/exception/ApiFailure.kt), добавляет подсказки, ошибки Gateway и `Retry-After` для суточного лимита.
- Описывайте поля клиентских DTO через `@field:Schema`. Для необязательных ссылок на объекты конфигурация допускает `null` через `anyOf`. Если появится необязательное поле, у которого `null` запрещён, уточните это правило. Примеры [QuestionExamples](src/main/kotlin/com/induce/questionsservice/config/openapi/QuestionExamples.kt) должны соответствовать реальному JSON и не содержать персональных данных.
- Проверяйте итоговый JSON после сборки. Особое внимание уделяйте `required`, `null`, типам query-параметров и элементам `content` в обобщённых страницах. Swagger-аннотации не заменяют валидацию и проверку доступа.

## HTTP API

Префикс `/api/questions/v1`. Передавайте `Authorization: Bearer <token>`. [Перехватчик](src/main/kotlin/com/induce/questionsservice/interceptor/QuestionAccessInterceptor.kt) проверяет роль и UUID, переданные Gateway, и устанавливает `Cache-Control: no-store`. Во всех путях `{id}` — UUID вопроса.

| Метод и путь | Кто вызывает | Назначение |
|---|---|---|
| `GET /categories` | Любая роль | Активные категории по `sortOrder` и ID |
| `GET /my/limits` | Абитуриент | `dailyLimit`, `used`, `remaining`, `resetsAt` |
| `POST /api/questions/v1` | Абитуриент | Создать вопрос, `201 PENDING` |
| `GET /my` | Абитуриент | Свои вопросы, необязательный `status` вопроса |
| `GET /{id}` | Автор или отвечающий | [MyQuestion](src/main/kotlin/com/induce/questionsservice/dto/response/MyQuestion.kt) или [FacultyQuestion](src/main/kotlin/com/induce/questionsservice/dto/response/FacultyQuestion.kt) в зависимости от роли |
| `POST /{id}/close` | Автор | Закрыть вопрос без тела, получить обновлённую карточку |
| `GET /feed` | Студент, преподаватель | Фильтры `universityId`, `facultyId`, `categoryId` и `sort=NEWEST` или `OLDEST` |
| `POST /{id}/answers` | Студент, преподаватель | Отправить ответ, `201 PENDING` |
| `GET /{id}/answers` | Автор вопроса | Одобренные ответы от старых к новым |
| `GET /answers/my` | Студент, преподаватель | Свои ответы, необязательный `status` ответа |

Лента, истории и список ответов используют `page=0` и `size=10` по умолчанию, размер от 1 до 50. Сортировка по `createdAt`, затем по `id`. Обе истории начинаются с новых записей. [HistoryService](src/main/kotlin/com/induce/questionsservice/service/HistoryService.kt) загружает счётчики или исходные вопросы сразу для всей страницы.

### Тела запросов

Для вопроса подставьте реальные ID вуза и факультета. `categoryId` назначается при модерации. Неизвестные поля приводят к `400`.

```json
{"universityId":1,"facultyId":3,"text":"Как проходит первая неделя занятий?"}
```

Для ответа достаточно текста.

```json
{"text":"В понедельник знакомимся с куратором и получаем расписание."}
```

[DTO запросов](src/main/kotlin/com/induce/questionsservice/dto/request) обрезают пробелы по краям. Длина вопроса — 10–1000 кодовых точек Unicode, ответа — 10–3000. [Настройки JSON](src/main/kotlin/com/induce/questionsservice/config/QuestionJson.kt) требуют целочисленные ID без кавычек, запрещают дубли ключей и лишние поля.

### Подпись ответа

`respondent` сохраняется на момент отправки. Преподаватель подписан только ролью. Для студента курс и название направления определяются независимо по привязкам нужного факультета. Курс берётся при одном уникальном положительном значении. При одной уникальной программе [клиент каталога](src/main/kotlin/com/induce/questionsservice/client/UniversityClient.kt) вызывает [GetProgramDirection](../common-proto/src/main/proto/university_internal.proto). При неоднозначности соответствующее поле остаётся `null`. Ошибка получения названия не мешает сохранить ответ, если проверка доступа прошла. Изменение профиля позже не переписывает ответ.

## Данные и события

[Миграции](src/main/resources/db/migration) · [Схема событий](../common-proto/src/main/proto/moderation_events.proto) · [Преобразование сообщений](src/main/kotlin/com/induce/questionsservice/mapper/ModerationEventMapper.kt)

- [Суточный счётчик](src/main/kotlin/com/induce/questionsservice/repository/DailyUsageRepository.kt) в `question_daily_usage`, запись `questions` и событие `outbox_events` фиксируются одной транзакцией. Для `answers` запись и событие также атомарны. Внешние gRPC-вызовы выполняются до блокировки вопроса.
- `ModerationRequested` уходит в `moderation.requested`. Для ответа в `context` передаётся текст вопроса. Идентификаторы авторов в событие не входят.
- [QuestionModerationService](src/main/kotlin/com/induce/questionsservice/service/QuestionModerationService.kt) принимает `ModerationCompleted` из `moderation.completed.questions`. Меняется только ожидающая запись с актуальным `request_id`. Повтор или запоздалое решение по прежней заявке не перезаписывает результат.
- `questions.id`, `answers.id`, UUID заявки и UUID события — разные идентификаторы. Ключ Kafka имеет вид `questions-service:QUESTION:<uuid>` или `questions-service:ANSWER:<uuid>`.

В обоих сервисах [публикатор Outbox](../common/outbox/src/main/kotlin/com/induce/common/outbox/service/OutboxPublisher.kt) читает исходящие события из локальной базы. `NEW` означает ожидание отправки, `PUBLISHED` — подтверждение брокера, `FAILED` — исчерпание попыток отправки (по умолчанию 10). Подтверждение брокера ещё не гарантирует, что получатель применил событие.

## Запуск

Команды выполняются из корня MyChoice. Для [Compose](../docker-compose.yml) задайте `POSTGRES_USER`, `POSTGRES_PASSWORD` и `JWT_SECRET` в локальном окружении или в `.env`. Не добавляйте секреты в Git. [init.sql](../init-db/init.sql) выполняется при первом запуске PostgreSQL 15 с пустым томом. На существующем томе проверьте наличие базы `mychoice_questions` до старта. Таблицы создаёт Flyway.

```bash
docker compose up -d --build
docker compose logs --tail=80 questions-service
curl -fsS -o /dev/null -w '%{http_code}\n' http://localhost:8080/api/questions/v3/api-docs
```

Это запуск всего проекта. После регистрации в Eureka ожидается `200` от OpenAPI. Внешний HTTP идёт через Gateway на порту `8080`. Для защищённых запросов нужны Redis и JWT от auth-service. Для полного цикла вопроса также нужны Kafka, user-service, university-service и moderation-service.

Для отдельной сборки на JDK 21 и Gradle 9.4 используйте `gradle :questions-service:bootJar`. Если в проекте есть Wrapper, можно заменить `gradle` на `./gradlew` в Bash. Если IDE не видит сгенерированные классы, выполните `gradle :common-proto:generateProto` и обновите Gradle-проект.

**Профиль [local](src/main/resources/application-local.yaml).** Сервис слушает `127.0.0.1:8084`. Для старта нужны база на `127.0.0.1:5432` и переменные `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`. Запуск — `gradle :questions-service:bootRun --args='--spring.profiles.active=local'`. Проверка — `GET http://127.0.0.1:8084/actuator/health`. Eureka, обработчики Kafka и публикатор Outbox отключены. Записи Outbox могут накапливаться. Для сквозного сценария используйте обычный профиль.

Для быстрой проверки авторизации задайте `TOKEN` абитуриента в Bash и прочитайте лимит без расхода попытки.

```bash
curl -i -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/questions/v1/my/limits
```

Сквозной сценарий анонимных вопросов проверен через Gateway для пяти ролей. В Postman на стенде проекта пройдены все 73 шага. При повторном запуске коллекции этапа 14 выбирайте Environment в **Runner**. Значение `none` в отчёте означает запуск без окружения.

## Диагностика

Для проверки доставки сначала найдите UUID исходного вопроса или ответа в `outbox_events.aggregate_id` базы `mychoice_questions`. Затем сопоставьте `questions.moderation_request_id` или `answers.moderation_request_id` с `moderation_requests.id` в отдельной базе модерации. Для вопроса после повторного выбора категории ориентируйтесь на текущий ID заявки.

| Симптом | Что проверить |
|---|---|
| `400 INVALID_FACULTY` или `503 CATALOG_UNAVAILABLE` | В первом случае проверьте пару ID, во втором — gRPC каталога. |
| Пустая лента или `503 AFFILIATIONS_UNAVAILABLE` | При отсутствии подходящей привязки лента пуста. Ошибка gRPC, в том числе отсутствующий профиль, даёт `503`. См. [user-service](../user-service/README.md). |
| `403` или `404 QUESTION_NOT_FOUND` | Проверьте роль, владельца, текущую привязку и состояние. Для скрытых объектов используется тот же ответ, что для отсутствующих. |
| `409 ALREADY_ANSWERED` или `QUESTION_NOT_OPEN` | Откройте личную историю. Учитывайте одновременное закрытие вопроса. |
| `429 DAILY_QUESTION_LIMIT_EXCEEDED` | Проверьте `Retry-After` и `resetsAt`. Gateway также может вернуть собственный `429`. |
| Долго сохраняется `PENDING` | Сверьте статус Outbox, заявку модерации, возможный `CATEGORY_RESELECT` и `moderation.completed.questions.DLT`. [Обработчик Kafka](src/main/kotlin/com/induce/questionsservice/config/ModerationKafkaConfig.kt) задаёт три повтора через секунду для временных сбоев. |

## Технический долг

| Задача | Зачем и как проверить результат |
|---|---|
| Учитывать подтверждение привязки | Совместно с user-service определить источник подтверждения. Проверить, что отзыв закрывает доступ к ленте и новым ответам, сохраняя личную историю. |
| Согласовать изменение лимита | Число 5 задано в сервисе и в ограничении БД. При изменении синхронизировать код, новую миграцию и проверки на границе суток. |
| Проверять конкурентные операции в интеграционных тестах | Зафиксировать сценарии одновременного ответа и закрытия, двух последних попыток на остатке 1, дубликата решения при смене категории. |
| Наблюдать задержки и неполные подписи | Связать возраст `PENDING` с Outbox и DLT. Счётчик `questions.answers.incomplete.signature` уже создаётся, в текущей конфигурации Actuator наружу отдаёт только health. |
