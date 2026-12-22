# Marketplace Backend

REST API интернет-магазина: **Java 21 / Spring Boot 3.2.5** (альтернативный стек, согласованный с преподавателем), **PostgreSQL 15+**, **Redis**, S3-хранилище (MinIO / Supabase Storage), JWT + Spring Security, Flyway, Swagger/OpenAPI.

## Ссылки

| Ресурс | URL |
|---|---|
| Репозиторий | <https://github.com/endlesspoir/LabsBackend> |
| Публичный деплой | `https://<service>.onrender.com` — заполняется после деплоя |
| Swagger UI (публичный) | `https://<service>.onrender.com/swagger-ui.html` |
| OpenAPI JSON (публичный) | `https://<service>.onrender.com/v3/api-docs` |
| Swagger UI (локально) | <http://localhost:8080/swagger-ui.html> |
| OpenAPI JSON (локально) | <http://localhost:8080/v3/api-docs> |

## Локальный запуск

Требуются Docker и Docker Compose v2.

1. Создать `.env` из шаблона:

   ```bash
   cp .env.example .env
   ```

2. Собрать и запустить:

   ```bash
   docker compose up --build
   ```

3. Проверить:

   ```bash
   curl http://localhost:8080/actuator/health
   curl "http://localhost:8080/api/products?page=1&limit=12"
   ```

4. Открыть Swagger UI: <http://localhost:8080/swagger-ui.html>.

`docker-compose.yml` поднимает `app` (8080), `db` (PostgreSQL 15, volume `postgres_data`), `redis` (Redis 7, volume `redis_data`) и `minio` (9000/9001, volume `minio_data`). `Dockerfile` — multi-stage (`deps → builder → runtime`), запуск от non-root пользователя `appuser` (аналог `USER node`), healthcheck на `/actuator/health`.

Временный публичный доступ для приложения и фото: `./scripts/public.sh` (Cloudflare Quick Tunnel, при недоступности — резервный Pinggy).

Остановка: `docker compose down` (данные сохраняются в volumes) или `docker compose down -v` (удалить данные).

## Демо-данные

При `SEED_DATA=true` создаются 30 товаров (по 3 SVG-изображения) и два пользователя. Сидинг идемпотентный.

| Роль | Email | Пароль |
|---|---|---|
| `admin` | `admin@shop.local` | `admin12345` |
| `customer` | `customer@shop.local` | `customer12345` |

В публичном окружении замените `ADMIN_PASSWORD`, `DEMO_CUSTOMER_PASSWORD` и `JWT_SECRET`.

## Environment Variables

| Переменная | Назначение | По умолчанию |
|---|---|---|
| `APP_PORT` | Внешний порт app в Compose | `8080` |
| `PORT` | Порт HTTP от Render (локально необязателен) | `8080` |
| `SERVER_PORT` | Fallback-порт Spring Boot | `8080` |
| `DB_URL` | JDBC URL PostgreSQL | `jdbc:postgresql://localhost:5432/marketplace` |
| `DB_USERNAME` / `DB_PASSWORD` | Доступ к PostgreSQL | `marketplace` / `marketplace_password` |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | Контейнер PostgreSQL | `marketplace` / `marketplace` / `marketplace_password` |
| `POSTGRES_PORT` | Внешний порт PostgreSQL | `5432` |
| `REDIS_HOST` / `REDIS_PORT` | Адрес Redis | `localhost` (`redis` в Compose) / `6379` |
| `REDIS_PASSWORD` / `REDIS_SSL` | Пароль и TLS для Redis | `redis_password` / `false` |
| `CATALOG_CACHE_TTL` | TTL кэша каталога | `90s` |
| `JWT_SECRET` / `JWT_EXPIRATION` | Подпись и время жизни JWT | dev-секрет / `24h` |
| `CORS_ALLOWED_ORIGINS` | Origin через запятую или `*` | `*` |
| `S3_ENDPOINT` / `S3_PUBLIC_URL` | S3 endpoint и публичный URL | `http://localhost:9000` |
| `S3_ACCESS_KEY` / `S3_SECRET_KEY` | Ключи S3 | `minioadmin` / `minioadmin123` |
| `S3_BUCKET` / `S3_REGION` | Бакет и регион S3 | `product-images` / `us-east-1` |
| `MINIO_ROOT_USER` / `MINIO_ROOT_PASSWORD` | Логин/пароль MinIO | `minioadmin` / `minioadmin123` |
| `MINIO_PORT` / `MINIO_CONSOLE_PORT` | Порты MinIO | `9000` / `9001` |
| `SEED_DATA` | Демо-данные при старте | `true` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Демо-администратор | `admin@shop.local` / `admin12345` |
| `DEMO_CUSTOMER_EMAIL` / `DEMO_CUSTOMER_PASSWORD` | Демо-покупатель | `customer@shop.local` / `customer12345` |
| `JPA_SHOW_SQL` | Логи SQL Hibernate | `false` |

Полный шаблон: `.env.example`.

## API

Базовый путь — `/api`. Защищённые эндпоинты принимают `Authorization: Bearer <token>`. Публичны регистрация/вход, каталог (`GET /api/products/**`) и Swagger.

| Метод | Эндпоинт | Доступ | Описание |
|---|---|---|---|
| POST | `/api/auth/register` | public | Регистрация, BCrypt, роль `customer` |
| POST | `/api/auth/login` | public | Вход, выдача JWT |
| GET | `/api/products` | public | Каталог: поиск, фильтры, сортировка, пагинация |
| GET | `/api/products/{id}` | public | Товар по id |
| POST / PUT / DELETE | `/api/products`, `/api/products/{id}` | `admin` | Создание, изменение, удаление товара |
| POST | `/api/products/images` | `admin` | Загрузка изображений в S3 |
| GET | `/api/cart` | JWT | Корзина пользователя |
| POST | `/api/cart/items` | JWT | Добавить товар `{product_id, quantity}` |
| PATCH / DELETE | `/api/cart/items/{id}` | JWT | Изменить количество / удалить позицию |
| POST | `/api/cart/apply-promo` | JWT | Применить промокод `SAVE10` (10%) |

`GET /api/products`: `page`, `limit`, `search` (ILIKE по title/description), `min_price`, `max_price`, `min_rating`, `sort_by` (`price` / `title`), `order` (`asc` / `desc`). Фильтрация, сортировка и пагинация выполняются в PostgreSQL. Ответ: `{ "items": [...], "meta": { "total_items", "total_pages", "current_page", "limit" } }`.

Кэш каталога хранится в Redis по канонической query-строке, TTL `90s`; создание, изменение и удаление товара очищают `catalog:*`. Удаление товара также удаляет его позиции из корзин. Подробные схемы запросов и ответов — в Swagger.

## Деплой

Схема по ТЗ: PostgreSQL — Neon.tech или Supabase, Redis — Upstash, медиа — Supabase Storage, backend — Render (Docker, `render.yaml`, приложение слушает переданный `PORT`). Для CORS задать `CORS_ALLOWED_ORIGINS` с адресом фронтенда. После деплоя заменить `<service>` в ссылках выше.

## Git

Git Flow: `main`, `dev` (интеграционная ветка), `feature/*`; коммиты в формате Conventional Commits.
