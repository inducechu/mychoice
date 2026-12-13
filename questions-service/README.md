# MyChoice · questions-service

[План](../PLAN.md) · [Схема PostgreSQL](../QUESTIONS-DB.md) · [REST API](../QUESTIONS-API.md) · [Kafka и gRPC](../QUESTIONS-CONTRACTS.md)

**7.3.1 · 13.12.2026.** Сервис запускается на порту 8084 и подготавливает базу `mychoice_questions`. Готовы миграции, [общий Outbox](../common/outbox/README.md), два клиентских канала gRPC и конфигурация Kafka. Пока доступны проверка состояния и OpenAPI. Контроллеры вопросов, проверка ролей, обработка решений модерации и маршруты шлюза появятся на следующих шагах.

## Установка

1. Распакуйте ZIP 7.3.1 в корень проекта поверх этапов 7.1 и 7.2. Модулю нужны `:common`, `:common:outbox`, `:common-proto` и [каталог версий](../gradle/libs.versions.toml).
2. Если в вашем `settings.gradle.kts` есть локальные изменения, сохраните его и добавьте одну строку `include(":questions-service")`. Убедитесь, что строка встречается один раз. При необходимости объедините локальные правки Markdown.
3. Из корня проекта соберите модуль на JDK 21. Проверено с Gradle 9.4.0. Без Wrapper используйте `gradle` вместо `./gradlew`, в Windows с Wrapper используйте `gradlew.bat`.

```bash
./gradlew :questions-service:clean :questions-service:build
```

Сборка не требует запущенных сервисов. Исполняемый JAR окажется в `questions-service/build/libs/`. В [Gradle](build.gradle.kts) отключена сборка дополнительного plain JAR, чтобы [корневой Dockerfile](../Dockerfile) копировал один файл.

## Локальный запуск с PostgreSQL 15

**Нужна отдельная база.** Укажите базу `mychoice_questions`. Flyway при запуске создаёт таблицы в выбранной базе. Базы профилей, каталога и авторизации должны остаться без изменений.

Если базы ещё нет, в сеансе psql с правами создания баз выполните команду один раз. Подключайтесь к тому же экземпляру PostgreSQL, который будет использовать приложение. Команда ниже предполагает, что текущий пользователь будет владельцем базы.

```sql
CREATE DATABASE mychoice_questions;
```

Для запуска в Bash задайте учётные данные роли, которая может создавать объекты в схеме `public`. Пароль вводится без отображения и не сохраняется в истории команд.

```bash
export SPRING_PROFILES_ACTIVE=local
export SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:5432/mychoice_questions
read -r -p "Пользователь PostgreSQL> " SPRING_DATASOURCE_USERNAME
read -rs -p "Пароль PostgreSQL> " SPRING_DATASOURCE_PASSWORD
echo
export SPRING_DATASOURCE_USERNAME SPRING_DATASOURCE_PASSWORD
java -jar questions-service/build/libs/questions-service-0.0.1-SNAPSHOT.jar
```

Из другого терминала проверьте состояние и сгенерированную спецификацию.

```bash
curl -fsS http://127.0.0.1:8084/actuator/health
curl -fsS http://127.0.0.1:8084/api/questions/v3/api-docs
```

Ожидается `status=UP`. Пустой объект `paths` соответствует текущему этапу. Swagger UI доступен по пути `/api/questions/swagger-ui.html`. Ответ 404 для `/api/questions/v1/categories` ожидаем до реализации категорий на этапе 11.

## Конфигурация

| Компонент | Основной профиль | [Профиль local](src/main/resources/application-local.yaml) |
|---|---|---|
| HTTP | Порт 8084 | 127.0.0.1:8084 |
| PostgreSQL | postgres:5432/mychoice_questions | 127.0.0.1:5432/mychoice_questions |
| [Eureka](src/main/resources/eureka-client.yaml) | eureka-server:8761 | Отключена |
| [Клиенты gRPC](src/main/kotlin/com/induce/questionsservice/config/GrpcClientConfig.kt) | user-service:9092, university-service:9093 | 127.0.0.1:9092 и 127.0.0.1:9093 |
| [Kafka](src/main/resources/kafka.yaml) | kafka:9092 | 127.0.0.1:9094 |
| Публикация Outbox | Включена | Отключена, запись событий остаётся доступной |

Стандартные переменные Spring `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `SPRING_KAFKA_BOOTSTRAP_SERVERS` и `SERVER_PORT` имеют приоритет над [application.yaml](src/main/resources/application.yaml). Пароли в архив не входят. Регистрацию в Eureka можно отключить через `EUREKA_CLIENT_ENABLED=false`.

В профиле local можно включить отправку через `OUTBOX_PUBLISHER_ENABLED=true`. Сначала проверьте адрес брокера и доступность нужных топиков. Публикация обработает накопившиеся строки NEW. В этой версии нет автосоздания рабочих топиков, слушателей решений и вызовов удалённых RPC. Сам сервис не создаёт заявки через HTTP.

## Миграции и проверка данных

- [V1](src/main/resources/db/migration/V1__init.sql) создаёт вопросы, ответы, справочник, суточные счётчики и локальную таблицу Outbox. У Flyway дополнительно есть служебная таблица `flyway_schema_history`.
- [V2](src/main/resources/db/migration/V2__seed_question_categories.sql) добавляет четыре категории. Проверить состояние после первого или повторного запуска можно этим запросом.

```sql
SELECT id, code, name, is_active, sort_order
FROM question_categories
ORDER BY sort_order, id;
```

Новые категории добавляйте следующей миграцией, например V3. Фактический ID берите из БД. Для отключения используйте `is_active = false`. Это сохраняет присвоенную категорию в старых вопросах. Применённые миграции остаются неизменными.

## Результат проверки 7.3.1

Сервис запущен с PostgreSQL 15.18. На пустой базе применены V1 и V2. При втором запуске Flyway подтвердил актуальность схемы, сохранились ровно четыре категории. Временная проверка через JDBC охватила 39 условий, включая связи, повторный ответ после отказа, границы счётчика, подпись, позднее одобрение и откат транзакции. Проверены HTTP-статус, OpenAPI и Swagger UI.

При отдельной проверке на Kafka 4.1.0 в тестовую базу через JDBC записали вопрос и событие `ModerationRequested`. Публикатор работающего сервиса отправил его в тестовый топик, сохранил ключ и байты, перевёл запись в PUBLISHED. Проверка не охватывает очередь модератора, боевые топики, Gateway и удалённые вызовы. Интеграционные тесты проекта остаются в конце плана.
