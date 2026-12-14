# moderation-service · Премодерация вопросов и ответов

Сервис принимает заявки из Kafka, хранит очередь, проверяет решение модератора и отправляет результат владельцу контента. Сейчас поддерживается один источник — [questions-service](../questions-service/README.md), два типа контента — `QUESTION` и `ANSWER`. Сервис вопросов управляет публикацией и справочником категорий.

| API через Gateway | Внутри Compose | PostgreSQL |
|---|---|---|
| `/api/moderation/v1` · [OpenAPI](http://localhost:8080/api/moderation/v3/api-docs) | HTTP `8085` | `mychoice_moderation` |

**С чего начать** · [Контроллеры](src/main/kotlin/com/induce/moderationservice/controller) · [ModerationService](src/main/kotlin/com/induce/moderationservice/service/ModerationService.kt) · [Модели](src/main/kotlin/com/induce/moderationservice/model) · [Конфигурация](src/main/resources/application.yaml) · [Запуск](#запуск) · [Технический долг](#технический-долг)

## Как обработать заявку

1. Войти через [auth-service](../auth-service/README.md) под `MODERATOR` или `ADMIN`. Обычная регистрация этих ролей закрыта. В запросах передавать `Authorization: Bearer <token>`.
2. Запросить очередь `GET /api/moderation/v1/requests?status=PENDING`. Список содержит метаданные. Для чтения текста открыть карточку по `id` заявки.
3. Сверить `contentType`, `taskKind`, `text` и `status`. Для ответа прочитать `context` — исходный вопрос. Для одобрения вопроса получить активные категории через `GET /api/questions/v1/categories`.
4. Отправить одно решение. При `409 ALREADY_DECIDED` перечитать карточку. Если другой модератор успел раньше, повторное решение не применяется.
5. Ответ `200` подтверждает запись решения и исходящего события. Изменение в questions-service появится после доставки через Kafka.

## HTTP API

Базовый путь `/api/moderation/v1/requests`. [Контроллер](src/main/kotlin/com/induce/moderationservice/controller/ModerationController.kt) работает с UUID заявки. [ModeratorInterceptor](src/main/kotlin/com/induce/moderationservice/interceptor/ModeratorInterceptor.kt) проверяет служебные заголовки Gateway и устанавливает `Cache-Control: no-store`.

| Метод и путь | Что возвращается |
|---|---|
| `GET /api/moderation/v1/requests` | [Страница](src/main/kotlin/com/induce/moderationservice/dto/response/RequestPage.kt) с полями `content`, `page`, `size`, `totalElements`, `totalPages`. В списке нет текста. |
| `GET /api/moderation/v1/requests/{id}` | [Карточка](src/main/kotlin/com/induce/moderationservice/dto/response/RequestDetail.kt) с текстом, контекстом и результатом, если он уже принят |
| `POST /api/moderation/v1/requests/{id}/decision` | Обновлённая карточка. Создание заявки через HTTP не предусмотрено. |

По умолчанию `status=PENDING`, `page=0`, `size=10`. Статус можно заменить на `APPROVED` или `REJECTED`. Дополнительные фильтры — `contentType` и `taskKind`. Размер страницы от 1 до 50. Сначала идут старые заявки, при совпадении `createdAt` порядок задаёт `id`. После обработки элемента перечитайте первую страницу ожидающих, чтобы сдвиг очереди не привёл к пропуску.

### Какие решения разрешены

| Контент и задача | Тело POST | Результат |
|---|---|---|
| `QUESTION / REVIEW` | `{"decision":"APPROVED","categoryId":2}` | Вопрос одобрен. ID в примере замените активной категорией. |
| `ANSWER / REVIEW` | `{"decision":"APPROVED"}` | Ответ одобрен без категории |
| Любой `REVIEW` | `{"decision":"REJECTED","reasonCode":"OFF_TOPIC","comment":"Ответ не относится к вопросу"}` | Автор отклонённого текста увидит причину и комментарий |
| `QUESTION / CATEGORY_RESELECT` | `{"decision":"APPROVED","categoryId":3}` | Уточнить категорию уже одобренного вопроса. Отказ недоступен. |

Коды отказа — `SPAM`, `OFFENSIVE_CONTENT`, `PERSONAL_DATA`, `INAPPROPRIATE_CONTENT`, `OFF_TOPIC`, `OTHER`. Комментарий необязателен. При наличии требуется 1–1000 кодовых точек Unicode без пробелов по краям и нулевого символа. Не включайте в него внутренние сведения и данные других участников.

[DecisionRequest](src/main/kotlin/com/induce/moderationservice/dto/request/DecisionRequest.kt) задаёт ограничения полей. [DecisionValidator](src/main/kotlin/com/induce/moderationservice/service/DecisionValidator.kt) проверяет сочетания полей с типом контента и задачи. [ModerationJson](src/main/kotlin/com/induce/moderationservice/config/ModerationJson.kt) отклоняет числовое решение `0`, дубли ключей, лишние поля и строковое значение числового ID.

### Когда требуется повторный выбор категории

Модерация проверяет, что `categoryId` положительный. Активность категории проверяет questions-service при обработке результата. Если она уже выключена или отсутствует, исходная заявка остаётся `APPROVED`. Вопрос остаётся `PENDING` и получает следующую заявку `CATEGORY_RESELECT`. Она ссылается на прежнюю через `previous_request_id`. [Репозиторий](src/main/kotlin/com/induce/moderationservice/repository/ModerationRepository.kt) сверяет предыдущее одобрение, ID вопроса и текст. В новой задаче выбирают действующую категорию.

## Kafka и хранение

[Protobuf](../common-proto/src/main/proto/moderation_events.proto) · [Маппер событий](src/main/kotlin/com/induce/moderationservice/mapper/ModerationEventMapper.kt) · [Сервис](src/main/kotlin/com/induce/moderationservice/service/ModerationService.kt) · [Миграции](src/main/resources/db/migration)

| Идентификатор | Назначение |
|---|---|
| `content_id` | UUID исходного вопроса или ответа. Сохраняется при повторном выборе категории. |
| `request_id` | UUID попытки модерации. Это `moderation_requests.id` и `id` в HTTP API. |
| `event_id` | UUID сообщения. Повторная доставка входного события сохраняет его. Решение получает отдельный UUID. |

- **Вход.** [Слушатель](src/main/kotlin/com/induce/moderationservice/kafka/ModerationListener.kt) группы `moderation-service` принимает `ModerationRequested` из `moderation.requested`. Проверяются источник, UUID, ключ, время, вид задачи и текст. Контекст обязателен только для ответа. Ключ в обоих направлениях — `questions-service:<QUESTION или ANSWER>:<content_id>`.
- **Повторная доставка.** PostgreSQL выполняет `INSERT ... ON CONFLICT DO NOTHING`. При конфликте сверяются ID заявки, ID события и SHA-256 сериализованного Protobuf. Совпадающий повтор безопасен. Изменённое сообщение с теми же ID считается конфликтом. У старых строк до V2 поля идентификации события могут быть пустыми.
- **Решение.** В транзакции сервис берёт блокировку `PESSIMISTIC_WRITE`, проверяет `PENDING`, сохраняет результат и UUID модератора. После `flush` получает время решения из БД и добавляет `ModerationCompleted` в `outbox_events`. При ошибке записи события откатывается и решение.
- **Выход.** Общий Outbox публикует в `moderation.completed.questions`. UUID модератора остаётся в БД. [Обработчик результата](../questions-service/src/main/kotlin/com/induce/questionsservice/service/QuestionModerationService.kt) сверяет текущую заявку перед изменением контента.
- **Сбои.** DLT — топик для сообщений, обработка которых завершилась ошибкой. [Конфигурация Kafka](src/main/kotlin/com/induce/moderationservice/config/ModerationKafkaConfig.kt) задаёт три повтора с паузой в секунду для временных ошибок. Повреждённый Protobuf и `IllegalArgumentException` сразу направляются в `moderation.requested.DLT`. Сбой отправки в DLT также считается ошибкой.

В обоих сервисах [публикатор Outbox](../common/outbox/src/main/kotlin/com/induce/common/outbox/service/OutboxPublisher.kt) читает исходящие события из локальной базы. `NEW` означает ожидание отправки, `PUBLISHED` — подтверждение брокера, `FAILED` — исчерпание попыток отправки (по умолчанию 10). Подтверждение брокера ещё не гарантирует, что получатель применил событие.

## Запуск

Команды выполняются из корня MyChoice. Для [Compose](../docker-compose.yml) задайте `POSTGRES_USER`, `POSTGRES_PASSWORD` и `JWT_SECRET` в локальном окружении или в `.env`. Не добавляйте секреты в Git. [init.sql](../init-db/init.sql) выполняется при первом запуске PostgreSQL 15 с пустым томом. На существующем томе проверьте наличие базы `mychoice_moderation` до старта. Таблицы создаёт Flyway.

```bash
docker compose up -d --build
docker compose logs --tail=80 moderation-service
curl -fsS -o /dev/null -w '%{http_code}\n' http://localhost:8080/api/moderation/v3/api-docs
```

Это запуск всего проекта. После регистрации в Eureka ожидается `200` от OpenAPI. Внешний HTTP идёт через Gateway на порту `8080`. Для защищённых запросов нужны Redis и JWT от auth-service. Для полного цикла проверки также нужны Kafka и questions-service с его зависимостями.

Для отдельной сборки на JDK 21 и Gradle 9.4 используйте `gradle :moderation-service:bootJar`. Если в проекте есть Wrapper, можно заменить `gradle` на `./gradlew` в Bash. Если IDE не видит сгенерированные классы, выполните `gradle :common-proto:generateProto` и обновите Gradle-проект.

**Профиль [local](src/main/resources/application-local.yaml).** Сервис слушает `127.0.0.1:8085`. Для старта нужны база на `127.0.0.1:5432` и переменные `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`. Запуск — `gradle :moderation-service:bootRun --args='--spring.profiles.active=local'`. Проверка — `GET http://127.0.0.1:8085/actuator/health`. Eureka, обработчики Kafka и публикатор Outbox отключены. Записи Outbox могут накапливаться. Для сквозного сценария используйте обычный профиль.

Для проверки без изменения заявок задайте в Bash `MOD_TOKEN` без префикса Bearer.

```bash
curl -i -H "Authorization: Bearer $MOD_TOKEN" \
  'http://localhost:8080/api/moderation/v1/requests?status=PENDING&size=1'
```

Ответ `200` с пустым `content` допустим. Полный сценарий с одобрением, отказом и повторным решением пройден в составе 73 шагов Postman на стенде проекта.

## Диагностика

| Симптом | Куда смотреть |
|---|---|
| `400 INVALID_REQUEST` или `INVALID_DECISION` | [Обработчик ошибок](src/main/kotlin/com/induce/moderationservice/exception/GlobalExceptionHandler.kt) различает ошибки чтения JSON и недопустимое решение. Проверьте строковый enum, обязательные поля и вид задачи. |
| `403` или `404 REQUEST_NOT_FOUND` | Проверьте роль и UUID заявки. UUID вопроса не подходит для запроса карточки модерации. |
| Созданный вопрос не попал в очередь | Проверьте фильтры, Outbox questions-service, `moderation.requested`, отставание группы и `moderation.requested.DLT`. |
| Решение записано, результат не виден автору | Проверьте `outbox_events` в `mychoice_moderation`, затем `moderation.completed.questions.DLT` у получателя. Для вопроса поищите задачу `CATEGORY_RESELECT`. Для ответа проверьте, кому должен быть виден результат. |

В базе `mychoice_moderation` можно проверить, сколько заявок ожидают решения и как давно поступила самая старая, без чтения пользовательских текстов.

```sql
SELECT content_type, task_kind, count(*) AS pending, min(created_at) AS oldest
FROM moderation_requests
WHERE status = 'PENDING'
GROUP BY content_type, task_kind;
```

## Технический долг

| Задача | Зачем и как проверить результат |
|---|---|
| Подготовить подключение новых типов контента | Источник, типы, ограничения SQL, формат контекста и выходной топик сейчас связаны с вопросами. Перед подключением вакансий согласовать контракт, маршрутизацию и ограничения. Проверить, что решения не попадают чужому получателю. |
| Ввести контроль очереди и восстановления | Отслеживать возраст старейших `PENDING`, ошибки Outbox и обе DLT. Проверить восстановление после остановки брокера без повторного решения. |
| Определить срок хранения копий текстов | Тексты и контекст остаются в БД и сообщениях. Согласовать срок и доступ к DLT, сохранить возможность проверки дублей и связанных заявок. |
| Закрепить конкуренцию в интеграционных тестах | При двух одновременных решениях должно сохраниться одно решение и одно исходящее событие. Второй участник получает `409`. |
