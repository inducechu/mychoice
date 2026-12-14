# university-service · Каталог вузов и образовательных программ

Сервис хранит вузы, факультеты, программы, направления и профессии. Используется для навигации по каталогу, проверки [привязок профиля](../user-service/README.md) и выбора адресата [анонимного вопроса](../questions-service/README.md). Пилот рассчитан на ННГУ. Схема поддерживает несколько вузов. Публичных оценок вузов и факультетов нет.

| API через Gateway | Внутри Compose | PostgreSQL |
|---|---|---|
| `/api/university/v1` · [OpenAPI](http://localhost:8080/api/university/api-docs) | HTTP `8083`, gRPC `9093` | `mychoice_university` |

**С чего начать** · [Контроллеры](src/main/kotlin/com/induce/universityservice/controller) · [ProgramService](src/main/kotlin/com/induce/universityservice/service/ProgramService.kt) · [Модели](src/main/kotlin/com/induce/universityservice/model) · [Конфигурация](src/main/resources/application.yaml) · [Запуск](#запуск) · [Технический долг](#технический-долг)

## Что означает каждый ID

| Объект | Связь и назначение |
|---|---|
| Город → вуз | Вуз ссылается на существующий `cityId`. У вуза уникальный код. |
| Вуз → факультет | Факультет или институт принадлежит одному вузу. Пара `universityId` и `facultyId` адресует вопрос. |
| Факультет → программа | `programId` обозначает конкретную образовательную программу факультета. В профиле сохраняется именно этот ID. |
| Программа → направление | У программы одно направление. Разные программы могут относиться к одному направлению. При создании программы передают `directionCode`, у направления есть собственный `id`. |
| Направление → укрупнённая группа | При создании направления по первым двум цифрам кода подбирается `study_fields.code`. Для `09.03.04` это `09.00.00`. Без совпадения `field` остаётся пустым. |
| Направление ↔ профессия | Профессия общая. Актуальность и дата обновления относятся к паре направление/профессия. Программа наследует список своего направления. |

[Миграции](src/main/resources/db/migration) удаляют рейтинги в V2, выделяют города в V3, создают и заполняют справочник укрупнённых групп в V5–V6, добавляют профессии в V7. На чистой базе они не создают каталог ННГУ. Названия факультетов уникальны внутри вуза, программ — внутри факультета.

## HTTP API

Рабочий префикс `/api/university/v1` задаёт [ApiVersionConfig](src/main/kotlin/com/induce/universityservice/config/ApiVersionConfig.kt). Передавайте `Authorization: Bearer <token>`. [Правила Gateway](../gateway-service/src/main/resources/access-rules.yaml) разрешают чтение всем вошедшим пользователям, запись — `ADMIN` и `MODERATOR`.

### Чтение

| Метод и путь | Результат |
|---|---|
| `GET /universities?page=0&size=10` | Страница вузов по имени, затем по ID. Поля `content`, `page`, `size`, `totalElements`, `totalPages`. Текстового фильтра в методе нет. |
| `GET /universities/{id}` | Вуз с городом |
| `GET /universities/{id}/faculties` | Массив факультетов с ID и названиями |
| `GET /faculties/{id}` | Факультет с краткими сведениями о вузе |
| `GET /faculties/{id}/programs` | Массив программ со степенью и направлением |
| `GET /programs/{id}` | Программа, её факультет и направление |
| `GET /programs/{id}/professions` | Массив профессий в порядке `HIGH`, `MEDIUM`, `LOW`, внутри группы по названию |

### Создание и обновление

Все пять операций возвращают `200` с объектом. Схемы тел находятся в [DTO](src/main/kotlin/com/induce/universityservice/dto). Для вуза, факультета, программы и профессии можно передать `description`.

| Метод и путь | Что передать |
|---|---|
| `POST /universities` | `code` из заглавных латинских букв, цифр и подчёркивания, `name`, `cityId` |
| `POST /universities/{universityId}/faculties` | `name` |
| **`POST /programs`** | **Создаёт направление** по `code` вида `09.03.04` и `name`. См. [ProgramController](src/main/kotlin/com/induce/universityservice/controller/ProgramController.kt). |
| **`POST /faculties/{facultyId}/programs`** | **Создаёт программу** по `directionCode`, `name`, `degree`. См. [FacultyController](src/main/kotlin/com/induce/universityservice/controller/FacultyController.kt). |
| `POST /directions/{id}/professions` | ID направления в пути, `name` и `relevance` в теле. Добавляет или обновляет связь. |

[ProgramService](src/main/kotlin/com/induce/universityservice/service/ProgramService.kt) сверяет степень со второй частью кода по [Degree](src/main/kotlin/com/induce/universityservice/model/Degree.kt). Для `03` это `BACHELOR`, `04` — `MASTER`, `05` — `SPECIALIST`, `06` — `PHD`. Для других значений проверка соответствия пропускается.

Пример двух последовательных запросов к каталогу, если направления ещё нет и факультет с ID 3 уже создан. Подставьте реальный ID из ответа каталога.

```http
POST /api/university/v1/programs
Content-Type: application/json
Authorization: Bearer <token>

{"code":"09.03.04","name":"Программная инженерия"}

###

POST /api/university/v1/faculties/3/programs
Content-Type: application/json
Authorization: Bearer <token>

{"directionCode":"09.03.04","name":"Разработка ПО","degree":"BACHELOR"}
```

[ProfessionService](src/main/kotlin/com/induce/universityservice/service/ProfessionService.kt) ищет профессию по имени без учёта регистра после обрезки пробелов. Повторный POST обновляет актуальность и время связи. Если передать новое описание существующей профессии, оно изменится для всех связанных направлений.

## Внутренний gRPC

[Контракт](../common-proto/src/main/proto/university_internal.proto) · [Реализация](src/main/kotlin/com/induce/universityservice/grpc/UniversityInternalGrpcService.kt) · [Запрос направления](src/main/kotlin/com/induce/universityservice/repository/ProgramRepository.kt)

- `ValidateAffiliation` проверяет существование вуза, факультета и программы по мере их указания. Возвращает `OK`, код отсутствующего объекта или несовпадения родителя. user-service использует эту проверку при записи привязки, questions-service — перед созданием вопроса.
- `GetProgramDirection` требует три положительных ID и проверяет всю цепочку одним запросом. Возвращает название направления для подписи студента. Неположительные ID дают `INVALID_ARGUMENT`, несовпадение цепочки — `NOT_FOUND`.
- Каталог подтверждает структуру данных. Факт обучения конкретного человека находится вне его ответственности. В текущих сценариях сервис не использует Kafka.

## Запуск

Команды выполняются из корня MyChoice. Для [Compose](../docker-compose.yml) задайте `POSTGRES_USER`, `POSTGRES_PASSWORD` и `JWT_SECRET` в локальном окружении или в `.env`. Не добавляйте секреты в Git. [init.sql](../init-db/init.sql) выполняется при первом запуске PostgreSQL 15 с пустым томом. На существующем томе проверьте наличие базы `mychoice_university` до старта. Таблицы создаёт Flyway.

```bash
docker compose up -d --build
docker compose logs --tail=80 university-service
curl -fsS -o /dev/null -w '%{http_code}\n' http://localhost:8080/api/university/api-docs
```

Это запуск всего проекта. После регистрации в Eureka ожидается `200` от OpenAPI. Внешний HTTP идёт через Gateway на порту `8080`. Для защищённых запросов нужны Redis и JWT от auth-service. Запросы к каталогу не требуют запущенных user-service и questions-service.

Для отдельной сборки на JDK 21 и Gradle 9.4 используйте `gradle :university-service:bootJar`. Если в проекте есть Wrapper, можно заменить `gradle` на `./gradlew` в Bash. Если IDE не видит сгенерированные классы, выполните `gradle :common-proto:generateProto` и обновите Gradle-проект.

Для проверки укажите в `TOKEN` JWT вошедшего пользователя.

```bash
curl -sS -H "Authorization: Bearer $TOKEN" \
  'http://localhost:8080/api/university/v1/universities?page=0&size=10'
```

## Диагностика

- **Пустой каталог.** Проверьте `cities` и `universities` в `mychoice_university`. V3 извлекает города из ранее загруженных вузов. Отдельной HTTP-операции создания города нет. Сначала нужны данные города, затем вуза и факультета.
- **Пустой список дочерних записей.** [UniversityService](src/main/kotlin/com/induce/universityservice/service/UniversityService.kt) и [FacultyService](src/main/kotlin/com/induce/universityservice/service/FacultyService.kt) запрашивают списки по ID родителя. Проверьте саму карточку родителя и принадлежность записей.
- **Ошибка создания.** Проверьте код направления, наличие города, соответствие степени и уникальность имени. [Обработчик](src/main/kotlin/com/induce/universityservice/exception/GlobalExceptionHandler.kt) сопоставляет конфликты с `409` и `InvalidRequestException` с `400`. Единый ответ `404` для отсутствующих сущностей пока не обеспечен.

## Технический долг

| Задача | Зачем и как проверить результат |
|---|---|
| Разделить маршруты направлений и программ | При следующем изменении API предусмотреть `POST /directions`, сохранить совместимость клиентов `POST /programs` на переходный период. |
| Воспроизводимо загрузить пилотный каталог | На пустой базе нужны согласованные города, ННГУ, факультеты и программы. Повторный импорт не должен дублировать данные или менять ID, на которые ссылаются другие сервисы. |
| Согласовать обработку отсутствующих записей | Заменить разнородные исключения доменными. Проверить ответы `404` по всем карточкам и `400` для неверной пагинации. |
| Проверять неизвестный уровень кода | Согласовать допустимые значения со справочником и исключить сохранение несовместимой степени. |

Проходные баллы по годам, сравнение направлений, файлы учебных планов и отдельный калькулятор шансов в текущий API не входят.
