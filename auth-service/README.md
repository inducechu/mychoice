# auth-service · Регистрация и вход

Сервис создаёт учётную запись, проверяет пароль, выдаёт JWT и сообщает о регистрации [сервису профилей](../user-service/README.md). Здесь хранится роль, с которой пользователь входит в систему. Имя, фамилию и возраст после регистрации редактируют через `user-service`.

| API через Gateway | Внутри Compose | PostgreSQL |
|---|---|---|
| `/api/auth` · [OpenAPI](http://localhost:8080/api/auth/v3/api-docs) | HTTP `8081` | `mychoice_auth` |

**С чего начать** · [Контроллеры](src/main/kotlin/com/induce/authservice/controller) · [AuthService](src/main/kotlin/com/induce/authservice/service/AuthService.kt) · [Модели](src/main/kotlin/com/induce/authservice/model) · [Конфигурация](src/main/resources/application.yaml) · [Запуск](#запуск) · [Технический долг](#технический-долг)

## Как регистрация превращается в профиль

1. [AuthController](src/main/kotlin/com/induce/authservice/controller/AuthController.kt) валидирует JSON. [AuthService](src/main/kotlin/com/induce/authservice/service/AuthService.kt) проверяет допустимость роли и уникальность email. Пароль хешируется через BCrypt.
2. Одна транзакция сохраняет `users` и запись `outbox_events`. Это очередь исходящих событий в той же БД, которая позволяет продолжить отправку после сбоя Kafka. [OutboxWriter](src/main/kotlin/com/induce/authservice/service/OutboxWriter.kt) добавляет в событие исходные данные профиля, включая возраст. Пароль и его хеш в событие не попадают.
3. После фиксации транзакции клиент получает `200`. [OutboxPublisher](src/main/kotlin/com/induce/authservice/service/OutboxPublisher.kt) отдельно отправляет [UserRegisteredEvent](../common-proto/src/main/proto/user_events.proto) в Kafka. Пользователь уже может войти, хотя `GET /api/users/me` ещё может вернуть `404`.
4. `user-service` создаёт профиль с `external_id = users.id`. Одна учётная запись имеет один UUID во всех сервисах. Для появления профиля после успешного входа повторная регистрация не нужна.

## HTTP API

Обе операции открыты через Gateway. Заголовок тела — `Content-Type: application/json`.

| Метод и путь | Тело | Успех |
|---|---|---|
| `POST /api/auth/register` | [RegisterRequest](src/main/kotlin/com/induce/authservice/dto/RegisterRequest.kt) | `200`, поле `message` |
| `POST /api/auth/login` | [LoginRequest](src/main/kotlin/com/induce/authservice/dto/LoginRequest.kt) с `email` и `password` | `200`, поле `token` |

Пример регистрации на локальном стенде. Для повторного прогона нужен новый адрес.

```json
{
  "email": "applicant-01@example.invalid",
  "password": "<замени на тестовый пароль>",
  "firstName": "Анна",
  "lastName": "Иванова",
  "age": 17,
  "role": "ABITURIENT"
}
```

- Требуются корректный email, непустые имя и фамилия, пароль от 6 символов и возраст от 14 до 100 лет.
- Допустимы `ABITURIENT` по умолчанию, `STUDENT` и `TEACHER`. Попытка указать `ADMIN` или `MODERATOR` даёт `403`. Выбор студенческой или преподавательской роли пока не подтверждает связь с вузом.
- [JwtService](src/main/kotlin/com/induce/authservice/service/JwtService.kt) записывает UUID в `sub`, роль в `role`, время выпуска и истечения в `iat` и `exp`. Срок по умолчанию — 24 часа. Клиент передаёт `Authorization: Bearer <token>`. Методов для обновления или отзыва токена и смены пароля пока нет.
- Gateway проверяет подпись и формирует внутренние заголовки `X-Auth-User-Id` и `X-Auth-User-Role`. Изменение роли в БД не переписывает уже выданный JWT.

## Доставка и хранение

[Миграции](src/main/resources/db/migration) создают `users`, добавляют ограничение ролей и таблицу Outbox. Уникальность email закреплена в PostgreSQL. [Настройки Kafka](src/main/resources/kafka-producer.yaml) включают идемпотентный producer и `acks=all`.

| Что | Как устроено |
|---|---|
| Топик | `user.registered`, ключ — UUID пользователя в виде строки. [Конфигурация топика](src/main/kotlin/com/induce/authservice/config/KafkaTopicConfig.kt) задаёт 3 раздела и 1 реплику. |
| Публикация | Собственная реализация Outbox в этом модуле. [Репозиторий](src/main/kotlin/com/induce/authservice/repository/OutboxEventRepository.kt) выбирает до 50 записей `NEW` по времени с `FOR UPDATE SKIP LOCKED`. Пауза между запусками — 1 секунда. |
| Ошибка | Публикация текущей пачки прерывается. После 10 неудачных попыток запись переходит в `FAILED`. Успех даёт `PUBLISHED`. |
| Повтор | Брокер может подтвердить отправку до фиксации статуса в БД. Получатель проверяет наличие профиля по UUID. |

## Запуск

Команды выполняются из корня MyChoice. Для [Compose](../docker-compose.yml) задайте `POSTGRES_USER`, `POSTGRES_PASSWORD` и `JWT_SECRET` в локальном окружении или в `.env`. Не добавляйте секреты в Git. [init.sql](../init-db/init.sql) выполняется при первом запуске PostgreSQL 15 с пустым томом. На существующем томе проверьте наличие базы `mychoice_auth` до старта. Таблицы создаёт Flyway.

```bash
docker compose up -d --build
docker compose logs --tail=80 auth-service
curl -fsS -o /dev/null -w '%{http_code}\n' http://localhost:8080/api/auth/v3/api-docs
```

Это запуск всего проекта. После регистрации в Eureka ожидается `200` от OpenAPI. Внешний HTTP идёт через Gateway на порту `8080`. Для защищённых запросов нужны Redis и JWT от auth-service. Для регистрации и входа также нужны Kafka для публикации регистраций.

Для отдельной сборки на JDK 21 и Gradle 9.4 используйте `gradle :auth-service:bootJar`. Если в проекте есть Wrapper, можно заменить `gradle` на `./gradlew` в Bash.

Для входа нужен одинаковый `JWT_SECRET` у Gateway и auth-service. Используйте случайный секрет длиной не менее 32 байт. Успешная загрузка OpenAPI сама по себе не проверяет подпись. После входа проверьте JWT запросом `GET /api/users/me`.

## Диагностика

| Симптом | Что проверить |
|---|---|
| `400` или `409` при регистрации | Валидацию тела и наличие учётной записи с таким email. [Обработчик ошибок](src/main/kotlin/com/induce/authservice/exception/AuthExceptionHandler.kt) возвращает `message`, `status` и `timestamp`. |
| `404` или `401` на входе | Сейчас отсутствующий email даёт `404`, неверный пароль — `401`. При `401` уже на защищённом маршруте проверьте срок действия JWT и общий секрет. |
| `429` на входе | [Маршрут входа](../gateway-service/src/main/resources/routes.yaml) допускает 5 запросов подряд при полном запасе. Одна попытка восстанавливается за 12 секунд. |
| Регистрация прошла, профиля долго нет | В `mychoice_auth` проверьте статусы событий запросом ниже. Для `PUBLISHED` переходите к логам обработчика в user-service и топику `user.registered.DLT`. |

```sql
SELECT status, count(*), min(created_at) AS oldest
FROM outbox_events
WHERE status IN ('NEW', 'FAILED')
GROUP BY status;
```

## Технический долг

| Задача | Зачем и как проверить результат |
|---|---|
| Согласовать подтверждение роли с user-service | Сейчас роль выбирает пользователь. До появления подтверждения ограничить привилегии, после отзыва определить поведение действующих JWT и профиля. |
| Унифицировать отказ при входе | По коду ответа можно отличить неизвестный email. Оба неуспешных сценария должны возвращать одинаковые статус и сообщение без адреса. |
| Обработать одновременную регистрацию | Два запроса могут одновременно пройти проверку email. При конфликте уникальности второй должен получить `409`, в БД должны остаться одна учётная запись и одно событие. |
| Определить срок хранения Outbox и порядок восстановления | События содержат персональные данные. После сбоя оператор должен видеть `FAILED`, повторять доставку без дубликата профиля и удалять опубликованные данные по согласованному сроку. |
