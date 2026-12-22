# Marketplace Backend

Серверная часть и REST API интернет-магазина в рамках лабораторной работы.

**Вариант:** PostgreSQL 15+ + Redis. **Стек:** Java 21 / Spring Boot 3.2.5 / Maven — альтернативный стек, согласованный с преподавателем; требования ТЗ по СУБД, кэшированию, инфраструктуре, Docker и деплою закрыты полностью.

Реализовано: JWT-аутентификация и RBAC (`customer` / `admin`), каталог с поиском, фильтрацией, сортировкой и пагинацией на уровне БД, корзина и промокод `SAVE10`, кэширование каталога в Redis, загрузка изображений в S3-совместимое хранилище (MinIO локально / Supabase Storage в облаке).

Репозиторий: <https://github.com/endlesspoir/LabsBackend>

## Ссылки на деплой и документацию

| Ресурс | URL |
|---|---|
| Рабочий деплой (Render) | `https://<service>.onrender.com` — заменить на фактический URL после деплоя |
| Swagger UI (публичный) | `https://<service>.onrender.com/swagger-ui.html` |
| OpenAPI JSON (публичный) | `https://<service>.onrender.com/v3/api-docs` |
| Swagger UI (локально) | <http://localhost:8080/swagger-ui.html> |
| OpenAPI JSON (локально) | <http://localhost:8080/v3/api-docs> |
| Healthcheck (локально) | <http://localhost:8080/actuator/health> |

## Стек и соответствие ТЗ

| Требование | Реализация |
|---|---|
| Язык и фреймворк | Java 21, Spring Boot 3.2.5, Maven |
| ORM и доступ к данным | Hibernate + Spring Data JPA, `Specification` для фильтров каталога |
| База данных | PostgreSQL 15+, `ddl-auto: validate` |
| Миграции | Flyway: `V1__init_schema.sql`, `V2__seed_promo_codes.sql` |
| Кэширование | Redis 7, ручной `RedisTemplate` через `ProductCatalogCache` (без Spring Cache) |
| Хранилище изображений | S3 SDK: MinIO локально, Supabase Storage в облаке; JSONB-массив URL в `products.images` |
| Аутентификация | JWT (HS256), BCrypt, Spring Security, stateless-сессии |
| Авторизация | RBAC через URL-правила: `customer` и `admin` |
| Документация API | Springdoc OpenAPI + Swagger UI |
| Валидация | Jakarta Bean Validation, единый `GlobalExceptionHandler` |
| CORS | `SecurityConfig#corsConfigurationSource`, настраиваемые origins |
| Контейнеризация | Multi-stage `Dockerfile` (deps → build → runtime), non-root `appuser` (аналог `USER node` для Java), healthcheck |
| Локальный запуск | Docker Compose: `app`, `db`, `redis`, `minio` с named volumes |
| Деплой | `render.yaml` для Render (Docker Web Service); PostgreSQL — Neon.tech / Supabase, Redis — Upstash, медиа — Supabase Storage |

## Локальный запуск через Docker Compose

Требуются Docker и Docker Compose v2.

1. Перейдите в корень проекта:

   ```bash
   cd LabsBackend
   ```

2. Создайте файл `.env` из шаблона:

   ```bash
   cp .env.example .env
   ```

3. При необходимости измените в `.env` пароли, `JWT_SECRET` и другие значения. В репозитории хранится только `.env.example`, реальный `.env` в Git не попадает.

4. Соберите и запустите все сервисы:

   ```bash
   docker compose up --build
   ```

   Для фонового запуска:

   ```bash
   docker compose up -d --build
   ```

5. Дождитесь статуса `healthy` и проверьте API:

   ```bash
   docker compose ps
   curl http://localhost:8080/actuator/health
   curl "http://localhost:8080/api/products?page=1&limit=12"
   ```

6. Откройте Swagger UI: <http://localhost:8080/swagger-ui.html>.

После запуска доступны:

| Сервис | Адрес |
|---|---|
| API | `http://localhost:8080` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |
| Healthcheck | `http://localhost:8080/actuator/health` |
| PostgreSQL | `localhost:5432` |
| Redis | `localhost:6379` |
| MinIO S3 API | `http://localhost:9000` |
| MinIO Console | `http://localhost:9001` |

Контейнеры и volumes:

- `app` — Spring Boot API, порт `8080`;
- `db` — PostgreSQL 15, volume `postgres_data`;
- `redis` — Redis 7 с AOF, volume `redis_data`;
- `minio` — MinIO, volume `minio_data`.

Остановка:

```bash
docker compose down      # сохранить данные в volumes
docker compose down -v   # удалить контейнеры и данные
```

### Dockerfile и контейнеризация

`Dockerfile` построен по схеме multi-stage:

1. `deps` — `maven:3.9.9-eclipse-temurin-21`, загрузка зависимостей (`mvn dependency:go-offline`);
2. `builder` — сборка приложения (`mvn -DskipTests package`);
3. `runtime` — минимальный образ `eclipse-temurin:21-jre-alpine`, запуск от непривилегированного пользователя `appuser` (аналог требования `USER node` для Node.js-варианта), `HEALTHCHECK` на `/actuator/health`.

`docker-compose.yml` поднимает `app`, `db`, `redis` и `minio`, использует named volumes для PostgreSQL, Redis и MinIO и получает настройки из `.env`.

## Демо-данные

При первом старте Flyway создаёт таблицы и промокод `SAVE10`, а `DataInitializer` при `SEED_DATA=true` создаёт:

- администратора и покупателя;
- 30 демо-товаров с рейтингом, ценой, остатком и по 3 SVG-изображения в MinIO.

Сидинг идемпотентный: существующие пользователи и товары с тем же названием повторно не создаются. Если в БД уже есть 8 старых демо-товаров, при следующем старте будут добавлены остальные 22.

| Роль | Email | Пароль |
|---|---|---|
| `admin` | `admin@shop.local` | `admin12345` |
| `customer` | `customer@shop.local` | `customer12345` |

Отключить сид:

```env
SEED_DATA=false
```

Для публичного окружения обязательно замените `ADMIN_PASSWORD`, `DEMO_CUSTOMER_PASSWORD` и `JWT_SECRET`.

## Переменные окружения

Полный список с локальными значениями — в `.env.example`. Для Docker Compose переменные подставляются из `.env`; для Render — из Dashboard или `render.yaml`.

| Переменная | Назначение | Значение по умолчанию |
|---|---|---|
| `APP_PORT` | Внешний порт приложения в Compose | `8080` |
| `PORT` | Порт HTTP, который передаёт Render (автоматически); локально необязателен | `8080` |
| `SERVER_PORT` | Локальный fallback-порт Spring Boot, если `PORT` не задан | `8080` |
| `DB_URL` | JDBC URL PostgreSQL | `jdbc:postgresql://localhost:5432/marketplace` |
| `DB_USERNAME` | Пользователь PostgreSQL | `marketplace` |
| `DB_PASSWORD` | Пароль PostgreSQL | `marketplace_password` |
| `POSTGRES_DB` | Имя БД в контейнере PostgreSQL | `marketplace` |
| `POSTGRES_USER` | Пользователь контейнера PostgreSQL | `marketplace` |
| `POSTGRES_PASSWORD` | Пароль контейнера PostgreSQL | `marketplace_password` |
| `POSTGRES_PORT` | Внешний порт PostgreSQL | `5432` |
| `REDIS_HOST` | Хост Redis | `localhost` / `redis` в Compose |
| `REDIS_PORT` | Порт Redis | `6379` |
| `REDIS_PASSWORD` | Пароль Redis | `redis_password` |
| `REDIS_SSL` | TLS для облачного Redis | `false` |
| `CATALOG_CACHE_TTL` | TTL кэша каталога | `90s` |
| `JWT_SECRET` | Секрет подписи JWT (не короче 32 байт) | dev-секрет, заменить |
| `JWT_EXPIRATION` | Время жизни access token | `24h` |
| `CORS_ALLOWED_ORIGINS` | Разрешённые Origin через запятую или `*` | `*` |
| `S3_ENDPOINT` | S3 endpoint MinIO или облачного S3 | `http://localhost:9000` / `http://minio:9000` |
| `S3_PUBLIC_URL` | Базовый URL для публичных ссылок на изображения | `http://localhost:9000` |
| `S3_ACCESS_KEY` | Access key S3 | `minioadmin` |
| `S3_SECRET_KEY` | Secret key S3 | `minioadmin123` |
| `S3_BUCKET` | Бакет изображений | `product-images` |
| `S3_REGION` | Регион S3 (для Supabase — регион проекта) | `us-east-1` |
| `MINIO_ROOT_USER` | Логин MinIO | `minioadmin` |
| `MINIO_ROOT_PASSWORD` | Пароль MinIO | `minioadmin123` |
| `MINIO_PORT` / `MINIO_CONSOLE_PORT` | Порты MinIO | `9000` / `9001` |
| `SEED_DATA` | Создавать демо-пользователей и 30 товаров | `true` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Демо-администратор | `admin@shop.local` / `admin12345` |
| `DEMO_CUSTOMER_EMAIL` / `DEMO_CUSTOMER_PASSWORD` | Демо-покупатель | `customer@shop.local` / `customer12345` |
| `JPA_SHOW_SQL` | Логировать SQL Hibernate | `false` |

## API

Базовый путь API — `/api`. Авторизация передаётся заголовком:

```http
Authorization: Bearer <access_token>
```

Публично доступны регистрация/вход, Swagger/OpenAPI, healthcheck и `GET /api/products/**`. Остальные эндпоинты требуют JWT; изменение каталога и загрузка изображений — только роль `admin`.

Ошибки возвращаются в JSON:

```json
{
  "timestamp": "2026-12-22T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/products",
  "errors": {
    "title": "Title is required"
  }
}
```

Используются статусы `400`, `401`, `403`, `404`, `409`, `500`.

### Аутентификация и RBAC

| Метод | Эндпоинт | Доступ | Описание |
|---|---|---|---|
| POST | `/api/auth/register` | public | Регистрация, роль `customer`, пароль в BCrypt, ответ `201` |
| POST | `/api/auth/login` | public | Проверка email/пароля, возврат JWT |

```bash
# Регистрация
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"secret123"}'

# Вход
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"secret123"}'
```

Ответ:

```json
{
  "access_token": "eyJhbGciOiJIUzI1NiJ9..."
}
```

Email и пароль валидируются: корректный email, пароль от 6 до 100 символов. Роль (`customer`/`admin`) хранится в БД и в JWT claim `role`. В Spring Security роль проверяется через `hasRole('ADMIN')`.

### Каталог товаров

`GET /api/products` — публичный каталог с поиском, фильтрацией, сортировкой и пагинацией на уровне PostgreSQL.

| Query-параметр | Описание |
|---|---|
| `page` | Номер страницы, по умолчанию `1` |
| `limit` | Товаров на странице, по умолчанию `12`, допустимо `1..100` |
| `search` | Поиск без учёта регистра по `title` и `description` (`lower(...) LIKE ...` с экранированием `%` и `_`) |
| `min_price`, `max_price` | Диапазон цены, значения `>= 0`, `min_price <= max_price` |
| `min_rating` | Минимальный рейтинг, `0..5` |
| `sort_by` | `price` или `title` (по ТЗ); по умолчанию `created_at` |
| `order` | `asc` или `desc`; по умолчанию `desc` для `created_at`, иначе `asc` |

Пример ответа при `limit=4`:

```json
{
  "items": [
    {
      "id": 1,
      "title": "Смартфон Nova X 128 ГБ",
      "description": "OLED-экран 6.5\", камера 50 Мп, 128 ГБ памяти.",
      "price": 42990.00,
      "rating": 4.7,
      "images": ["http://localhost:9000/product-images/...svg", "...", "..."],
      "stock_quantity": 25,
      "created_at": "2026-12-20T16:27:35Z"
    }
  ],
  "meta": {
    "total_items": 30,
    "total_pages": 8,
    "current_page": 1,
    "limit": 4
  }
}
```

`GET /api/products/{id}` возвращает товар по id или `404`.

Операции администратора:

| Метод | Эндпоинт | Описание |
|---|---|---|
| POST | `/api/products` | Создать товар, ответ `201`; `images` — минимум 3 URL |
| PUT | `/api/products/{id}` | Полностью обновить товар |
| DELETE | `/api/products/{id}` | Удалить товар, ответ `204`; удаляет позиции из корзин и сбрасывает кэш |
| POST | `/api/products/images` | Multipart-загрузка файлов (`files`) в S3-хранилище (MinIO / Supabase Storage), возвращает `{"urls":[...]}` |

Поля товара: `title` (до 255 символов), `description`, `price >= 0`, `rating` от `0` до `5`, `images` (минимум 3 непустых URL), `stock_quantity >= 0` (по умолчанию `0`).

```bash
# Создать товар (admin)
curl -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Новый товар",
    "description": "Описание товара",
    "price": 1999.90,
    "rating": 4.5,
    "images": ["https://example.com/1.jpg", "https://example.com/2.jpg", "https://example.com/3.jpg"],
    "stock_quantity": 10
  }'

# Загрузить изображения (admin)
curl -X POST http://localhost:8080/api/products/images \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -F "files=@image1.png" \
  -F "files=@image2.png" \
  -F "files=@image3.png"
```

### Кэширование каталога в Redis

- `GET /api/products` кэшируется вручную через `RedisTemplate` в `ProductCatalogCache` (без Spring Cache).
- Ключ: `catalog:` + каноническая query-строка, например
  `catalog:products?page=1&limit=12&search=&min_price=&max_price=&min_rating=&sort_by=created_at&order=desc`.
- Порядок query-параметров в запросе не важен, ключ строится после нормализации.
- TTL задаётся `CATALOG_CACHE_TTL`, по умолчанию `90s` (в пределах требования 60–120 секунд).
- Любое изменение каталога (`POST`, `PUT`, `DELETE` товаров) вызывает `ProductCatalogCache.evictAll()` и удаляет все ключи `catalog:*`.

Проверка ключей локально:

```bash
docker compose exec redis redis-cli -a redis_password --scan
```

### Корзина и промокод

Все эндпоинты требуют JWT. Корзина привязана к текущему пользователю, создаётся лениво при первом обращении.

| Метод | Эндпоинт | Тело запроса | Описание |
|---|---|---|---|
| GET | `/api/cart` | — | Получить корзину |
| POST | `/api/cart/items` | `{"product_id": 1, "quantity": 2}` | Добавить товар; количество суммируется с существующим |
| PATCH | `/api/cart/items/{id}` | `{"quantity": 3}` | Изменить количество позиции |
| DELETE | `/api/cart/items/{id}` | — | Удалить позицию |
| POST | `/api/cart/apply-promo` | `{"code": "SAVE10"}` | Применить активный промокод |

При добавлении и изменении количества проверяется остаток товара; при нехватке возвращается `400`. Промокод `SAVE10` даёт скидку 10%, код ищется без учёта регистра и должен быть активным. В ответе корзины возвращаются `id`, `items`, `subtotal`, `promo_code`, `discount_percentage`, `discount_amount`, `total`; скидка пересчитывается при каждом изменении корзины. При удалении товара из каталога его позиции удаляются из `cart_items` (FK `ON DELETE CASCADE` и явная очистка в сервисе).

## Схема БД

Миграции находятся в `src/main/resources/db/migration`:

- `users`: `id`, `email` (unique), `password_hash`, `role` (`customer`/`admin`), `created_at`;
- `products`: `id`, `title`, `description`, `price`, `rating`, `images` (`jsonb`), `stock_quantity`, `created_at`;
- `promo_codes`: `id`, `code` (unique), `discount_percentage`, `is_active`;
- `carts`: `id`, `user_id` (unique FK → `users`), `promo_code_id` (FK → `promo_codes`), `created_at`;
- `cart_items`: `id`, `cart_id` (FK → `carts`), `product_id` (FK → `products`), `quantity`, unique `(cart_id, product_id)`.

`V1__init_schema.sql` создаёт таблицы и индексы, `V2__seed_promo_codes.sql` добавляет промокод `SAVE10` со скидкой 10%.

## Структура проекта

```text
backend/
├── src/main/java/com/marketplace/backend/
│   ├── config/       # SecurityConfig, RedisConfig, OpenApiConfig, AmazonConfig, JwtConfig, DataInitializer
│   ├── controller/   # AuthController, ProductController, CartController
│   ├── dto/          # DTO запросов, ответов и пагинации
│   ├── exception/    # доменные исключения и GlobalExceptionHandler
│   ├── mapper/       # ProductMapper, CartMapper
│   ├── model/        # User, Product, Cart, CartItem, PromoCode, Role
│   ├── repository/   # Spring Data репозитории и ProductSpecifications
│   ├── security/     # JwtAuthenticationFilter, AuthenticatedUser, обработчики 401/403
│   └── service/      # интерфейсы и реализации Auth, Product, Cart, Jwt, S3
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/ # V1__init_schema.sql, V2__seed_promo_codes.sql
├── Dockerfile
├── docker-compose.yml
├── .env.example
├── render.yaml
└── pom.xml
```

## Деплой в облако

Схема деплоя по ТЗ:

- **PostgreSQL 15+:** Neon.tech (Serverless Postgres) или Supabase (PostgreSQL);
- **Redis:** Upstash Redis Free;
- **медиа:** Supabase Storage (S3-совместимый режим);
- **backend:** Render, деплой Docker-сервиса через `render.yaml` и `Dockerfile`;
- **CORS:** настроен для запросов клиентского приложения.

### 1. PostgreSQL (Neon.tech / Supabase)

1. Создайте проект в Neon.tech или Supabase.
2. Получите параметры подключения и сформируйте JDBC URL:

   ```env
   DB_URL=jdbc:postgresql://<host>:5432/<database>?sslmode=require
   DB_USERNAME=<user>
   DB_PASSWORD=<password>
   ```

3. Flyway автоматически применит миграции `V1__init_schema.sql` и `V2__seed_promo_codes.sql` при первом старте приложения.

### 2. Redis (Upstash)

1. Создайте бесплатную Redis-базу в Upstash.
2. Укажите в Render:

   ```env
   REDIS_HOST=<upstash-host>
   REDIS_PORT=6379
   REDIS_PASSWORD=<upstash-password>
   REDIS_SSL=true
   ```

Для TLS-подключения к Upstash обязательно `REDIS_SSL=true`.

### 3. Медиа (Supabase Storage)

1. Создайте проект Supabase и публичный бакет `product-images` (или дайте приложению создать его при первом запуске).
2. Включите S3 Protocol в настройках Storage и создайте S3 access keys.
3. Задайте переменные:

   ```env
   S3_ENDPOINT=https://<project-ref>.storage.supabase.co/storage/v1/s3
   S3_PUBLIC_URL=https://<project-ref>.supabase.co/storage/v1/object/public
   S3_ACCESS_KEY=<access-key-id>
   S3_SECRET_KEY=<secret-access-key>
   S3_BUCKET=product-images
   S3_REGION=<регион проекта Supabase>
   ```

Приложение использует path-style S3-запросы, создаёт бакет при отсутствии и выставляет public-read policy.

### 4. Backend на Render (Docker)

В проекте уже есть `render.yaml` для Render Blueprint:

- тип сервиса — `web`, runtime — `docker`;
- сборка из `Dockerfile` в корне;
- healthcheck — `/actuator/health`;
- план — `free`;
- `PORT` Render задаёт автоматически (по умолчанию `10000`), приложение читает его из окружения и слушает на `0.0.0.0`.

Порядок деплоя:

1. Запушить репозиторий в GitHub:

   ```bash
   git remote add origin https://github.com/endlesspoir/LabsBackend.git
   git push -u origin main
   git push --all origin
   ```

2. В Render выбрать **New → Blueprint**, подключить репозиторий `LabsBackend` и применить `render.yaml` (либо **New → Web Service → Docker** с `Dockerfile` в корне).
3. Заполнить в Dashboard переменные окружения, помеченные в `render.yaml` как `sync: false`:
   `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, `S3_ENDPOINT`, `S3_PUBLIC_URL`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_BUCKET`, `S3_REGION`, `ADMIN_PASSWORD`, `DEMO_CUSTOMER_PASSWORD`.
4. `JWT_SECRET` Render сгенерирует автоматически (`generateValue: true`), остальные значения (`JWT_EXPIRATION`, `CORS_ALLOWED_ORIGINS`, `SEED_DATA`, `CATALOG_CACHE_TTL` и др.) уже заданы в `render.yaml`.
5. После деплоя проверить публичные адреса и заменить `<service>` в ссылках в начале README:
   - `https://<service>.onrender.com/actuator/health`;
   - `https://<service>.onrender.com/swagger-ui.html`;
   - `https://<service>.onrender.com/v3/api-docs`.

Ограничения бесплатного Render: web service засыпает после 15 минут без входящего трафика и просыпается около минуты (готовый Swagger стоит открыть заранее перед показом); локальный диск контейнера эфемерный, поэтому PostgreSQL, Redis и медиа должны быть внешними/облачными. Лимит — 750 instance-hours в месяц на workspace, 512 MB RAM.

### CORS для фронтенда

По умолчанию разрешены все источники (`CORS_ALLOWED_ORIGINS=*`). Для конкретного фронтенда:

```env
CORS_ALLOWED_ORIGINS=http://localhost:3000,https://your-frontend.onrender.com
```

Разрешены методы `GET, POST, PUT, PATCH, DELETE, OPTIONS`, любые заголовки, включая `Authorization` и `Content-Type`.

## Git Flow и коммиты

Репозиторий ведётся по Git Flow:

- `main` — стабильная ветка;
- `dev` — интеграционная ветка (в терминах ТЗ выполняет роль `develop`);
- `feature/*` — ветки фич (`feature/database-schema`, `feature/auth-jwt`, `feature/catalog`, `feature/minio-storage`, `feature/redis-cache`, `feature/cart-promo`, `feature/docker-deploy`, `feature/seed-openapi`, `feature/docs` и др.);
- фичи вливаются в `dev` через `merge --no-ff`, затем `dev` вливается в `main` пачками (релизами);
- сообщения коммитов — Conventional Commits: `feat:`, `fix:`, `docs:`, `chore:`, `refactor:`.

## Проверка ТЗ

- [x] Модели `User`, `Product`, `Cart`, `CartItem`, `PromoCode` в PostgreSQL через Flyway + JPA/Hibernate.
- [x] Регистрация с BCrypt, вход с JWT, `Authorization: Bearer <token>`, роли `customer`/`admin` и RBAC.
- [x] Каталог: поиск без учёта регистра, фильтры цены и рейтинга, сортировка `price`/`title`/`created_at`, пагинация на уровне БД, формат `{items, meta}`.
- [x] `POST`/`PUT`/`DELETE /api/products/**` только для `admin`; удаление товара очищает `cart_items` и сбрасывает кэш.
- [x] Кэш Redis по канонической query-строке, TTL 90s, инвалидация при изменении каталога.
- [x] Корзина: получение, добавление, изменение количества, удаление, проверка остатка.
- [x] Промокод `SAVE10` (−10%) и пересчёт итогов.
- [x] Загрузка изображений в S3-хранилище (MinIO локально / Supabase Storage в облаке) и публичные URL в JSONB.
- [x] Multi-stage Dockerfile (`deps → build → runtime`), non-root `appuser` (аналог `USER node`), Docker Compose с `app`, `db`, `redis`, `minio`, named volumes и `.env.example`.
- [x] Swagger/OpenAPI, healthcheck Actuator, CORS.
- [x] 30 демо-товаров и демо-аккаунты при `SEED_DATA=true`.
- [x] Подготовлен `render.yaml` для деплоя на Render; приложение читает `PORT`, который передаёт Render.
- [x] Git Flow (`main`, `dev`, `feature/*`), Conventional Commits.
- [x] README: пошаговый запуск через `docker compose up --build`, список Environment Variables, ссылки на деплой и Swagger/OpenAPI.
- [x] Java 21 / Spring Boot 3.2.5 — альтернативный стек, согласованный с преподавателем; требования варианта PostgreSQL 15+ + Redis закрыты.
