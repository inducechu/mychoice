# user-service · Профили и учебные привязки

Сервис создаёт профиль после регистрации, хранит данные пользователя и его связи с вузами, факультетами и программами. [Сервис вопросов](../questions-service/README.md) запрашивает эти связи при построении ленты и при отправке ответа.

| API через Gateway | Внутри Compose | PostgreSQL |
|---|---|---|
| `/api/users` · [OpenAPI](http://localhost:8080/api/users/v3/api-docs) | HTTP `8082`, gRPC `9092` | `mychoice_user` |

**С чего начать** · [Контроллеры](src/main/kotlin/com/induce/userservice/controller) · [AffiliationService](src/main/kotlin/com/induce/userservice/service/AffiliationService.kt) · [Модели](src/main/kotlin/com/induce/userservice/model) · [Конфигурация](src/main/resources/application.yaml) · [Запуск](#запуск) · [Технический долг](#технический-долг)

## Как устроен профиль

[auth-service](../auth-service/README.md) публикует [UserRegisteredEvent](../common-proto/src/main/proto/user_events.proto) в `user.registered`. [UserRegisteredListener](src/main/kotlin/com/induce/userservice/kafka/UserRegisteredListener.kt) разбирает Protobuf и передаёт событие в [UserProfileService](src/main/kotlin/com/induce/userservice/service/UserProfileService.kt). Он создаёт профиль с именем пользователя вида `user_<12 символов UUID>`. Событие для существующего `external_id` пропускается без изменения профиля.

| Идентификатор | Где используется |
|---|---|
| `user_profiles.external_id` | UUID учётной записи из JWT и события. Приходит от Gateway в `X-Auth-User-Id` и служит аргументом gRPC. |
| `user_profiles.id` | Внутренний числовой ключ профиля. На него ссылается `affiliations.user_profile_id`. |
| `username` | Уникальное имя для чтения публичной части профиля. |
| `affiliations.id` | ID конкретной привязки для изменения и удаления. Владелец определяется по JWT. |

[Миграции](src/main/resources/db/migration) задают уникальность UUID, email и username. Профиль хранит копию роли из события. Проверка доступа на Gateway использует роль из JWT. Изменение профиля не меняет данные для входа.

## HTTP API

Префикс `/api/users`. Все запросы требуют `Authorization: Bearer <token>`, включая чтение по username. [Контроллер профиля](src/main/kotlin/com/induce/userservice/controller/UserProfileController.kt) и [контроллер привязок](src/main/kotlin/com/induce/userservice/controller/AffiliationController.kt) используют разные DTO.

| Метод и путь | Результат |
|---|---|
| `GET /me` | `200`, username, email, имя, фамилия, возраст и список привязок |
| `GET /{username}` | `200`, username, имя, фамилия и привязки. Email и возраст скрыты. |
| `PUT /me` | `200`, заменяет `firstName`, `lastName` и `age`. Все три поля нужны. |
| `GET /me/affiliations` | `200`, список собственных привязок с вычисленным курсом |
| `POST /me/affiliations` | `201`, создаёт одну привязку |
| `PUT /me/affiliations/{id}` | `200`, заменяет привязку. Пропущенные необязательные поля очищаются. |
| `DELETE /me/affiliations/{id}` | `204`, удаляет только указанную привязку владельца |

Пример тела POST или PUT. Числовые ID берите из одной ветки [каталога](../university-service/README.md).

```json
{
  "universityId": 1,
  "facultyId": 3,
  "programId": 12,
  "enrollmentYear": 2025
}
```

## Правила привязок

- [AffiliationService](src/main/kotlin/com/induce/userservice/service/AffiliationService.kt) требует вуз. Факультет можно опустить, если нет программы. Программа требует факультет. Год поступления необязателен, допустим интервал от 1950 до текущего года.
- При создании и замене [UniversityClient](src/main/kotlin/com/induce/userservice/grpc/UniversityClient.kt) вызывает [ValidateAffiliation](../common-proto/src/main/proto/university_internal.proto) с дедлайном 2 секунды. Проверяется существование объектов и их принадлежность друг другу. Подтверждения реального зачисления или трудоустройства сейчас нет.
- У одного профиля возможны несколько привязок. Ключ уникальности — профиль, вуз, факультет, программа. Год в ключ не входит. [V4](src/main/resources/db/migration/V4__affiliations_unique_nulls.sql) применяет `UNIQUE NULLS NOT DISTINCT` в PostgreSQL 15, поэтому вторая запись с теми же пустыми полями тоже считается дубликатом.
- [AffiliationMapper](src/main/kotlin/com/induce/userservice/mapper/AffiliationMapper.kt) вычисляет курс при чтении. Учебный год начинается 1 сентября. Для поступившего в 2025 году 31 августа 2026 года это первый курс, 1 сентября — второй. Без года курс равен `null`. До первого сентября в год поступления HTTP может вернуть `0`.

## Что получает сервис вопросов

[GetUserAffiliations](../common-proto/src/main/proto/user_internal.proto) принимает внешний UUID. [Реализация сервера](src/main/kotlin/com/induce/userservice/grpc/UserInternalGrpcService.kt) возвращает вуз, необязательные факультет и программу, только положительный курс. В ответе нет ФИО, username, email или роли.

- Пустой список означает существующий профиль без привязок. Отсутствующий профиль даёт `NOT_FOUND`, некорректный UUID — `INVALID_ARGUMENT`.
- Для ответа нужен вуз и факультет **в одной записи**. Привязка только к вузу не даёт доступ ко всем его факультетам. Роль отвечающего проверяется отдельно.
- Изменение привязки влияет на будущие проверки доступа. Уже сохранённая подпись ответа и личная история остаются в questions-service.

## Запуск

Команды выполняются из корня MyChoice. Для [Compose](../docker-compose.yml) задайте `POSTGRES_USER`, `POSTGRES_PASSWORD` и `JWT_SECRET` в локальном окружении или в `.env`. Не добавляйте секреты в Git. [init.sql](../init-db/init.sql) выполняется при первом запуске PostgreSQL 15 с пустым томом. На существующем томе проверьте наличие базы `mychoice_user` до старта. Таблицы создаёт Flyway.

```bash
docker compose up -d --build
docker compose logs --tail=80 user-service
curl -fsS -o /dev/null -w '%{http_code}\n' http://localhost:8080/api/users/v3/api-docs
```

Это запуск всего проекта. После регистрации в Eureka ожидается `200` от OpenAPI. Внешний HTTP идёт через Gateway на порту `8080`. Для защищённых запросов нужны Redis и JWT от auth-service. Для работы с профилем также нужны Kafka для создания профиля, university-service для добавления и замены привязок.

Для отдельной сборки на JDK 21 и Gradle 9.4 используйте `gradle :user-service:bootJar`. Если в проекте есть Wrapper, можно заменить `gradle` на `./gradlew` в Bash. Если IDE не видит сгенерированные классы, выполните `gradle :common-proto:generateProto` и обновите Gradle-проект.

После регистрации возьмите JWT из `POST /api/auth/login` и передайте его в переменной Bash `TOKEN` без префикса Bearer.

```bash
curl -i -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/users/me
```

## Диагностика

DLT — отдельный топик Kafka для событий, которые обработчик не смог применить.

| Симптом | Куда смотреть |
|---|---|
| `404 USER_NOT_FOUND` сразу после регистрации | Профиль создаётся асинхронно. Повторите чтение. При задержке проверьте Outbox auth-service, группу `user-service` и `user.registered.DLT`. Созданные вручную в БД аккаунты могут не иметь события регистрации. |
| `400 BAD_REQUEST` или `503 SERVICE_UNAVAILABLE` при привязке | Проверьте цепочку идентификаторов. Для `503` проверьте доступность `university-service:9093` из сети приложения. |
| `409 CONFLICT` или `404 AFFILIATION_NOT_FOUND` | Сверьте текущий список привязок. Для замены используйте ID привязки текущего пользователя. |
| В ленте нет вопросов | Проверьте роль, пару вуз/факультет и наличие открытых вопросов, на которые пользователь ещё не отвечал. |

[Обработчик Kafka](src/main/kotlin/com/induce/userservice/config/KafkaConsumerConfig.kt) задаёт три повтора через секунду для временных ошибок. Повреждённый Protobuf и `IllegalArgumentException` направляются в DLT без этих повторов. В сообщениях могут быть персональные данные.

## Технический долг

| Задача | Зачем и как проверить результат |
|---|---|
| Включить валидацию при `PUT /me` | В [UpdateProfileRequest](src/main/kotlin/com/induce/userservice/dto/UpdateProfileRequest.kt) есть ограничения, у `updateMe` отсутствует `@Valid`. Пустое имя и возраст вне 14–100 должны давать `400` без изменения профиля. |
| Ввести подтверждение учебной привязки | Владелец может указать любой существующий факультет. Согласовать статусы с auth-service и questions-service. Проверить выдачу и отзыв права отвечать. |
| Пересмотреть состав публичного DTO | [Маппер](src/main/kotlin/com/induce/userservice/mapper/UserProfileMapper.kt) отдаёт все привязки с годом поступления и курсом. Определить минимальные публичные поля и проверить их отдельно от `/me`. |
| Согласовать вычисление курса | HTTP и gRPC по-разному представляют нулевой курс. Закрепить единое правило до сентября и после завершения обучения. |
