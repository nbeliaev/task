# Task Catalog REST Service

REST API для управления задачами на Kotlin + Spring Boot.

## Возможности

- Создание задачи
- Получение задачи по `id`
- Получение списка задач с пагинацией и фильтром по статусу
- Обновление только статуса задачи
- Удаление задачи

## Технологии

- Kotlin 1.9
- Java 17
- Spring Boot (Web MVC, Validation, JDBC)
- Project Reactor (реактивный сервисный слой)
- PostgreSQL
- Flyway (миграции БД)
- Maven

## Требования

- JDK 17+
- Docker и Docker Compose

## Быстрый старт

### 1) Подготовить переменные окружения

Скопируйте пример файла окружения:

**PowerShell (Windows):**

```powershell
Copy-Item .env-dev.example .env-dev
```

**bash (Linux/macOS):**

```bash
cp .env-dev.example .env-dev
```

По умолчанию используются значения:

- `DB_HOST=localhost`
- `DB_PORT=5432`
- `DB_NAME=task_catalog`
- `DB_USER=task_user`
- `DB_PASSWORD=task_password`

### 2) Поднять PostgreSQL

```bash
docker compose --env-file .env-dev up -d
```

Проверить, что контейнер в статусе `healthy`:

```bash
docker compose ps
```

### 3) Запустить приложение

**Windows (PowerShell):**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux/macOS:**

```bash
./mvnw spring-boot:run
```

Приложение будет доступно на `http://localhost:8080`.

Flyway-миграции применяются автоматически при старте.

## Проверка API

Базовый URL: `http://localhost:8080/api/tasks`

### Создать задачу

```bash
curl -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d "{\"title\":\"Подготовить README\",\"description\":\"Описать запуск проекта\"}"
```

Ожидается `201 Created`.

### Получить задачу по id

```bash
curl http://localhost:8080/api/tasks/1
```

Ожидается `200 OK`.

### Получить список задач

```bash
curl "http://localhost:8080/api/tasks?page=0&size=10"
```

С фильтром по статусу:

```bash
curl "http://localhost:8080/api/tasks?page=0&size=10&status=NEW"
```

### Обновить статус задачи

```bash
curl -X PATCH http://localhost:8080/api/tasks/1/status \
  -H "Content-Type: application/json" \
  -d "{\"status\":\"IN_PROGRESS\"}"
```

Ожидается `200 OK`.

### Удалить задачу

```bash
curl -X DELETE http://localhost:8080/api/tasks/1
```

Ожидается `204 No Content`.

## Эндпоинты

- `POST /api/tasks`
- `GET /api/tasks?page&size&status?`
- `GET /api/tasks/{id}`
- `PATCH /api/tasks/{id}/status`
- `DELETE /api/tasks/{id}`

Допустимые статусы задач:

- `NEW`
- `IN_PROGRESS`
- `DONE`
- `CANCELLED`

## Формат ответов

### Пагинация

`GET /api/tasks` возвращает:

- `content` - список задач
- `page` - текущая страница
- `size` - размер страницы
- `totalElements` - общее число элементов
- `totalPages` - общее число страниц

### Ошибки

Примеры:

- `404` при отсутствии задачи
- `400` при ошибках валидации

## Тесты

Запуск unit + slice тестов:

**Windows:**

```powershell
.\mvnw.cmd test
```

**Linux/macOS:**

```bash
./mvnw test
```

Полный прогон с интеграционными тестами (`failsafe`):

**Windows:**

```powershell
.\mvnw.cmd verify
```

**Linux/macOS:**

```bash
./mvnw verify
```

Интеграционные тесты используют Testcontainers, поэтому Docker должен быть запущен.

