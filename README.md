# Marketplace Backend

Серверная часть и REST API интернет-магазина в рамках лабораторной работы.
Java-аналог варианта **PostgreSQL + Redis** (стек согласован с преподавателем): монолит на **Spring Boot 3 / Java 21**, **Hibernate + Spring Data JPA**, **PostgreSQL 15+**, **Redis** для кэша каталога, **MinIO** (S3-совместимое хранилище) для изображений товаров, **JWT + BCrypt**, **Flyway**, **Swagger/OpenAPI**, **Docker (multi-stage)**.

## Ссылки

| Ресурс | URL |
|---|---|
| Рабочий деплой (Render) | `https://<ваш-сервис>.onrender.com` — заменить после деплоя |
| Swagger UI | `https://<ваш-сервис>.onrender.com/swagger-ui.html` |
| OpenAPI JSON | `https://<ваш-сервис>.onrender.com/v3/api-docs` |
| Healthcheck | `https://<ваш-сервис>.onrender.com/actuator/health` |

Локально: API — `http://localhost:8080`, Swagger UI — `http://localhost:8080/swagger-ui.html`, OpenAPI — `http://localhost:8080/v3/api-docs`, MinIO Console — `http://localhost:9001`.

## Быстрый запуск через Docker Compose

Требуются Docker и Docker Compose v2.

```bash
cd /home/user/MyProjects/backend
cp .env.example .env      # при необходимости поменяйте пароли/секреты
docker compose up --build
```

Поднимаются 4 сервиса:

- `app` — Spring Boot бэкенд (порт `8080`);
- `db` — PostgreSQL 15 (порт `5432`, named volume `postgres_data`);
- `redis` — Redis 7 с AOF (порт `6379`, named volume `redis_data`);
- `minio` — MinIO S3 (API `9000`, Console `9001`, named volume `minio_data`).

При первом старте Flyway создаёт таблицы, `DataInitializer` создаёт демо-аккаунты и 8 товаров (по 3 SVG-изображения в MinIO), промокод `SAVE10` создаётся миграцией `V2__seed_promo_codes.sql`. Отключить сид: `SEED_DATA=false` в `.env`.

Проверка:

```bash
curl http://localhost:8080/actuator/health
curl "http://localhost:8080/api/products?page=1&limit=12"
```

Остановить: `docker compose down` (с удалением данных: `docker compose down -v`).

### Демо-аккаунты (создаются при `SEED_DATA=true`)

| Роль | Email | Пароль |
|---|---|---|
| admin | `admin@shop.local` | `admin12345` |
| customer | `customer@shop.local` | `customer12345` |

В продакшене обязательно поменяйте `ADMIN_PASSWORD`, `DEMO_CUSTOMER_PASSWORD`, `JWT_SECRET` или отключите сид.

## Environment Variables

Все переменные описаны в `.env.example` (для Docker Compose) и прокинуты в `docker-compose.yml`. Для Render те же переменные задаются в Dashboard / `render.yaml`.

| Переменная | Назначение | Значение по умолчанию (локально) |
|---|---|---|
| `APP_PORT` | Внешний порт приложения в Compose | `8080` |
| `SERVER_PORT` | Порт Spring Boot внутри контейнера | `8080` |
| `DB_URL` | JDBC URL PostgreSQL | `jdbc:postgresql://localhost:5432/marketplace` |
| `DB_USERNAME` | Пользователь PostgreSQL | `marketplace` |
| `DB_PASSWORD` | Пароль PostgreSQL | `marketplace_password` |
| `POSTGRES_DB` | Имя БД для контейнера Postgres | `marketplace` |
| `POSTGRES_USER` | Пользователь для контейнера Postgres | `marketplace` |
| `POSTGRES_PASSWORD` | Пароль для контейнера Postgres | `marketplace_password` |
| `POSTGRES_PORT` | Внешний порт Postgres | `5432` |
| `REDIS_HOST` | Хост Redis | `localhost` / `redis` в Compose |
| `REDIS_PORT` | Порт Redis | `6379` |
| `REDIS_PASSWORD` | Пароль Redis | `redis_password` |
| `REDIS_SSL` | TLS для облачного Redis | `false` |
| `CATALOG_CACHE_TTL` | TTL кэша каталога | `90s` |
| `JWT_SECRET` | Секрет подписи JWT (минимум 32 байта) | dev-секрет (заменить!) |
| `JWT_EXPIRATION` | Время жизни access token | `24h` |
| `CORS_ALLOWED_ORIGINS` | Разрешённые Origin через запятую или `*` | `*` |
| `S3_ENDPOINT` | S3 endpoint (MinIO / Supabase Storage) | `http://localhost:9000` / `http://minio:9000` |
| `S3_PUBLIC_URL` | Публичный базовый URL для ссылок на изображения | `http://localhost:9000` |
| `S3_ACCESS_KEY` | Access key S3 | `minioadmin` |
| `S3_SECRET_KEY` | Secret key S3 | `minioadmin123` |
| `S3_BUCKET` | Бакет для изображений | `product-images` |
| `S3_REGION` | Регион S3 | `us-east-1` |
| `MINIO_ROOT_USER` | Логин MinIO | `minioadmin` |
| `MINIO_ROOT_PASSWORD` | Пароль MinIO | `minioadmin123` |
| `MINIO_PORT` / `MINIO_CONSOLE_PORT` | Порты MinIO на хосте | `9000` / `9001` |
| `SEED_DATA` | Создавать демо-пользователей и товары | `true` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Демо-администратор | `admin@shop.local` / `admin12345` |
| `DEMO_CUSTOMER_EMAIL` / `DEMO_CUSTOMER_PASSWORD` | Демо-покупатель | `customer@shop.local` / `customer12345` |
| `JPA_SHOW_SQL` | Логировать SQL Hibernate | `false` |

## API

Базовая часть эндпоинтов — `/api`. Авторизация: `Authorization: Bearer <access_token>`.

### Аутентификация и RBAC

| Метод | Эндпоинт | Доступ | Описание |
|---|---|---|---|
| POST | `/api/auth/register` | public | Регистрация, роль `customer`, пароль хранится как BCrypt-хеш |
| POST | `/api/auth/login` | public | Вход, возвращает JWT (`access_token`) |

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

Ответ входа/регистрации:

```json
{
  "access_token": "eyJhbGciOiJIUzI1NiJ9..."
}
```

Роль (`customer`/`admin`) хранится в JWT claim `role` и в БД. `customer` — каталог, своя корзина, промокод; `admin` — создание/изменение/удаление товаров и загрузка изображений. Проверка роли выполняется в Spring Security (`hasRole('ADMIN')`).

### Каталог

`GET /api/products`

| Query-параметр | Описание |
|---|---|
| `page` | Номер страницы, по умолчанию `1` |
| `limit` | Товаров на странице, по умолчанию `12` (1..100) |
| `search` | Поиск по подстроке в `title` или `description` без учёта регистра (`lower(...) LIKE ...`) |
| `min_price`, `max_price` | Диапазон цен |
| `min_rating` | Минимальный рейтинг (0..5) |
| `sort_by` | `price` или `title` (по умолчанию `created_at`) |
| `order` | `asc` или `desc` |

Поиск, фильтрация, сортировка и пагинация выполняются в PostgreSQL через Spring Data JPA `Specification` + `Pageable` (без фильтрации массива в памяти).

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
    "total_items": 8,
    "total_pages": 2,
    "current_page": 1,
    "limit": 4
  }
}
```

Дополнительно: `GET /api/products/{id}` — товар по id (404, если не найден).

Админские операции (только `admin`):

| Метод | Эндпоинт | Описание |
|---|---|---|
| POST | `/api/products` | Создать товар (`images` — минимум 3 URL) |
| PUT | `/api/products/{id}` | Обновить товар |
| DELETE | `/api/products/{id}` | Удалить товар (чистит `cart_items` по FK и сбрасывает кэш каталога) |
| POST | `/api/products/images` | Multipart-загрузка изображений (`files`) в MinIO, возвращает `{"urls": [...]}` |

Пример создания товара:

```bash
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
```

### Кэширование каталога (Redis)

- `GET /api/products` кэшируется вручную через `RedisTemplate` в `ProductCatalogCache` (без Spring Cache).
- Ключ — `catalog:` + каноническая query-строка: `catalog:products?page=1&limit=12&search=&min_price=&max_price=&min_rating=&sort_by=created_at&order=desc`. Порядок параметров в запросе не важен.
- TTL — `CATALOG_CACHE_TTL` (по умолчанию `90s`, диапазон из ТЗ 60–120 секунд).
- Любое изменение каталога (`POST`, `PUT`, `DELETE /api/products...`) вызывает `ProductCatalogCache.evictAll()` и удаляет ключи `catalog:*`.

Проверить ключи: `docker compose exec redis redis-cli -a redis_password --scan`.

### Корзина и промокод

Все эндпоинты требуют JWT; корзина привязана к текущему пользователю (`sub` из JWT).

| Метод | Эндпоинт | Описание |
|---|---|---|
| GET | `/api/cart` | Получить корзину |
| POST | `/api/cart/items` | Добавить товар: `{"product_id": 1, "quantity": 2}` |
| PATCH | `/api/cart/items/{id}` | Изменить количество: `{"quantity": 3}` |
| DELETE | `/api/cart/items/{id}` | Удалить позицию |
| POST | `/api/cart/apply-promo` | Применить промокод: `{"code": "SAVE10"}` |

Промокод `SAVE10` даёт скидку 10%. В ответе корзины: `items`, `subtotal`, `promo_code`, `discount_percentage`, `discount_amount`, `total`. При изменении состава корзины скидка пересчитывается; при удалении товара из каталога его позиции удаляются из корзин (FK `ON DELETE CASCADE` + явная очистка в сервисе).

## Схема БД

Миграции Flyway: `src/main/resources/db/migration`.

- `users`: `id`, `email` (unique), `password_hash`, `role` (`customer`/`admin`), `created_at`
- `products`: `id`, `title`, `description`, `price`, `rating`, `images` (`jsonb` — массив URL), `stock_quantity`, `created_at`
- `promo_codes`: `id`, `code` (unique), `discount_percentage`, `is_active`
- `carts`: `id`, `user_id` (unique FK → `users`), `promo_code_id` (FK → `promo_codes`), `created_at`
- `cart_items`: `id`, `cart_id` (FK → `carts`), `product_id` (FK → `products`), `quantity`, unique `(cart_id, product_id)`

## Структура проекта

```
backend/
├── src/main/java/com/marketplace/backend/
│   ├── config/       # SecurityConfig, RedisConfig, OpenApiConfig, AmazonConfig, JwtConfig, DataInitializer
│   ├── controller/   # AuthController, ProductController, CartController
│   ├── dto/          # DTO запросов и ответов
│   ├── exception/    # исключения и GlobalExceptionHandler
│   ├── mapper/       # ProductMapper, CartMapper
│   ├── model/        # User, Product, Cart, CartItem, PromoCode, Role
│   ├── repository/   # Spring Data JPA репозитории + ProductSpecifications
│   ├── security/     # JWT-фильтр, AuthenticatedUser, обработчики 401/403
│   └── service/      # интерфейсы и реализации (Auth, Product, Cart, Jwt, S3 storage)
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/ # V1__init_schema.sql, V2__seed_promo_codes.sql
├── Dockerfile        # multi-stage: deps → build → runtime (USER appuser, non-root)
├── docker-compose.yml
├── .env.example
├── render.yaml       # Blueprint для деплоя на Render
└── pom.xml
```

## Деплой в облако

### 1. Облачная БД (Neon или Supabase PostgreSQL)

1. Создайте проект в Neon.tech или Supabase.
2. Возьмите connection string PostgreSQL и преобразуйте в JDBC:
   `jdbc:postgresql://<host>:5432/<db>?sslmode=require`.
3. На Render задайте `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`. Flyway сам накатит миграции при старте.

### 2. Кэш Redis

Подойдёт Upstash Redis / Redis Cloud (бесплатный тариф). На Render задайте `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, `REDIS_SSL=true`.

### 3. Медиа (MinIO / Supabase Storage)

Локально используется MinIO. В облаке можно:

- **Supabase Storage (S3-совместимый режим):** `S3_ENDPOINT=https://<project-ref>.supabase.co/storage/v1/s3`, `S3_PUBLIC_URL=https://<project-ref>.supabase.co/storage/v1/object/public`, `S3_BUCKET=product-images`, ключи из Supabase → Storage → S3 access keys. Бакет должен быть публичным.
- **MinIO в облаке / на VPS:** укажите публичный `S3_ENDPOINT`, `S3_PUBLIC_URL` и ключи.

Приложение само создаёт бакет (если его нет) и выставляет public-read policy.

### 4. Render (Docker)

1. Запушьте проект в GitHub (папка `backend` — корень репозитория или укажите Root Directory).
2. В Render: **New → Blueprint** (использует `render.yaml`) или **New → Web Service → Docker** (`Dockerfile` в корне).
3. Заполните переменные окружения из раздела выше (в `render.yaml` секреты помечены `sync: false`).
4. После деплоя проверьте `https://<service>.onrender.com/actuator/health`, Swagger и обновите ссылки в начале README.

### 5. CORS для фронтенда прошлого семестра

Бэкенд отдаёт CORS-заголовки для всех источников при `CORS_ALLOWED_ORIGINS=*` (по умолчанию) либо для списка через запятую:

```env
CORS_ALLOWED_ORIGINS=http://localhost:3000,https://your-frontend.onrender.com
```

Разрешены методы `GET, POST, PUT, PATCH, DELETE, OPTIONS` и любые заголовки (включая `Authorization`, `Content-Type`).

## Git Flow и коммиты (для сдачи)

Рекомендуемая схема ветвления:

- `main` — стабильная версия;
- `develop` — интеграционная ветка;
- фичи: `feature/auth`, `feature/products-cache`, `feature/cart`, `feature/docker-deploy`;
- коммиты в формате Conventional Commits: `feat: ...`, `fix: ...`, `chore: ...`, `refactor: ...`.

## Проверка ТЗ (чек-лист)

- [x] Модели `User`, `Product`, `Cart`/`CartItem`, `PromoCode` в PostgreSQL (Flyway + JPA/Hibernate)
- [x] Регистрация с BCrypt, логин с JWT, `Authorization: Bearer <token>`, RBAC `customer`/`admin`
- [x] Каталог: поиск `ILIKE`, фильтры цены/рейтинга, сортировка `price`/`title`, пагинация на уровне БД, формат `{items, meta}`
- [x] `DELETE /api/products/{id}` только для admin, обработка FK `cart_items`, сброс кэша
- [x] Кэш Redis по query-строке, TTL 90s, инвалидация при create/update/delete
- [x] Корзина CRUD + `POST /api/cart/apply-promo` (`SAVE10`, −10%)
- [x] Multi-stage Dockerfile, non-root `appuser`, Compose с app + postgres + redis (+ MinIO), named volumes, `.env.example`
- [x] Swagger/OpenAPI, CORS
- [ ] Заменить placeholder-ссылки на реальный деплой Render и облачные БД/хранилище (требуются аккаунты Neon/Supabase/Render)
