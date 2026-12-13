# MyChoice · moderation-service

[План](../PLAN.md) · [Модель данных](../QUESTIONS-DB.md) · [REST API](../QUESTIONS-API.md) · [События Kafka](../QUESTIONS-CONTRACTS.md)

**Этап 7.3.2 · 13.12.2026.** [Spring Boot приложение](src/main/kotlin/com/induce/moderationservice/ModerationServiceApplication.kt) запускает миграции в отдельной базе, подключает [общий Outbox](../common/outbox/README.md) и предоставляет проверку состояния и OpenAPI. Входящие события, служебная очередь и принятие решений через API запланированы на этап 10.

## Подключение и сборка

1. Распакуйте ZIP 7.3.2 в корень проекта поверх этапов 7.1, 7.2 и 7.3.1. Дополнение для подсветки gRPC необязательно.
2. Если в корневом [settings.gradle.kts](../settings.gradle.kts) есть свои изменения, сохраните их и добавьте только `include(":moderation-service")`. Не дублируйте эту строку. Сохраните локальные изменения документации при объединении файлов.
3. Проверьте сборку из корня на JDK 21. Использована версия Gradle 9.4.0. Для Windows с Wrapper используйте `gradlew.bat`. Без Wrapper замените `./gradlew` на `gradle`.

```bash
./gradlew :common-proto:generateProto :moderation-service:clean :moderation-service:build
```

[Модуль](build.gradle.kts) зависит от `:common`, `:common:outbox` и `:common-proto`. Для сборки не нужно запускать другие сервисы. Плагин Protobuf генерирует классы из [контрактов](../common-proto/src/main/proto/moderation_events.proto). В `moderation-service/build/libs/` создаётся один исполняемый JAR.

## Запуск с PostgreSQL 15

До подключения Compose на шаге 7.4 подготовьте отдельную базу `mychoice_moderation`. Если её ещё нет, в сеансе psql с правами создания баз выполните команду один раз. По умолчанию владельцем станет текущая роль. Роли приложения необходимы права на создание объектов в схеме public.

```sql
CREATE DATABASE mychoice_moderation;
```

Используйте выделенную для модерации базу. У questions-service своя история миграций. Команда для запуска в Bash с интерактивным вводом учётных данных приведена ниже.

```bash
export SPRING_PROFILES_ACTIVE=local
export SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:5432/mychoice_moderation
read -r -p "Пользователь PostgreSQL> " SPRING_DATASOURCE_USERNAME
read -rs -p "Пароль PostgreSQL> " SPRING_DATASOURCE_PASSWORD
echo
export SPRING_DATASOURCE_USERNAME SPRING_DATASOURCE_PASSWORD
java -jar moderation-service/build/libs/moderation-service-0.0.1-SNAPSHOT.jar
```

В другом терминале проверьте состояние и спецификацию.

```bash
curl -fsS http://127.0.0.1:8085/actuator/health
curl -fsS http://127.0.0.1:8085/api/moderation/v3/api-docs
```

Ожидается `status=UP`. На этом этапе объект `paths` пуст. Swagger UI доступен по `/api/moderation/swagger-ui.html`. Если порт 8085 занят, задайте перед запуском `SERVER_PORT=18085` через `export` и используйте этот порт в обеих проверках.

### Настройки

| Компонент | [Основной профиль](src/main/resources/application.yaml) | [Профиль local](src/main/resources/application-local.yaml) |
|---|---|---|
| HTTP | 8085 | 127.0.0.1:8085 |
| PostgreSQL | postgres:5432/mychoice_moderation | 127.0.0.1:5432/mychoice_moderation |
| [Eureka](src/main/resources/eureka-client.yaml) | eureka-server:8761 | Отключена |
| [Kafka](src/main/resources/kafka.yaml) | kafka:9092 | 127.0.0.1:9094 |
| Outbox | Запись и публикация | Запись включена, отправка выключена |

Для подключения к другому брокеру используйте `SPRING_KAFKA_BOOTSTRAP_SERVERS`. В профиле local публикатор включается через `OUTBOX_PUBLISHER_ENABLED=true`. Он начнёт отправлять сохранённые события NEW. Перед включением проверьте адрес брокера и создание топиков. Приложение на этом этапе не создаёт рабочие топики.

## Схема и проверка установки

[Миграция V1](src/main/resources/db/migration/V1__init.sql) создаёт таблицы `moderation_requests` и `outbox_events`, индексы и ограничения. Отдельно Flyway ведёт `flyway_schema_history`. Для проверки после запуска выполните запросы в базе модерации.

```sql
SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;
SELECT to_regclass('public.moderation_requests'), to_regclass('public.outbox_events');
```

После чистой установки ожидается одна успешная версия 1 и оба имени таблиц. При повторном запуске Flyway проверяет контрольную сумму. Новые изменения схемы оформляйте следующими миграциями.

| Заявка | Содержимое | Допустимое решение |
|---|---|---|
| REVIEW для QUESTION | Текст вопроса, без контекста | Одобрение с категорией или отказ с причиной |
| REVIEW для ANSWER | Текст ответа и исходный вопрос в context | Одобрение без категории или отказ с причиной |
| CATEGORY_RESELECT | Тот же вопрос, ссылка на предыдущую заявку | Только выбор категории с одобрением |

В схеме разрешён источник `questions-service` и типы `QUESTION`, `ANSWER`. Для нового источника потребуется расширить ограничение миграцией и добавить маршрут результата. У заявки нет полей для имени и идентификатора автора. Модератор хранится только в этой базе. Свободный текст может содержать персональные данные.

База исключает две первичные проверки одного материала и две корректировки с одним предшественником. Составной внешний ключ связывает уточнение с тем же материалом. На этапе 10 при получении уточнения нужно дополнительно проверить одобрение предыдущей заявки и совпадение исходного текста. Активность категории перед публикацией проверит questions-service.

## Проверки выпуска

- На PostgreSQL 15.18 проверены чистая установка, перезапуск, 52 разовые проверки связей, состояний, границ текста, причин отказа, цепочки уточнений и отката.
- На тестовом стенде два соединения одновременно попытались изменить одну заявку с условием `WHERE id = ? AND status = 'PENDING'`. Изменение сохранило одно соединение. Обработчик API с возвратом 409 появится на этапе 10.
- Временный клиент JDBC зафиксировал решение и событие в одной транзакции. Публикатор работающего сервиса отправил `ModerationCompleted` в отдельный тестовый топик Kafka 4.1.0. Подтверждены ключ, байты Protobuf, статус PUBLISHED и время публикации.
- Для HTTP-проверок использован свободный порт 18085. Рабочие маршруты через Gateway, регистрация в Eureka и полный обмен с questions-service в этот запуск не входили.
