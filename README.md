# Messenger

Полноценный десктопный мессенджер реального времени, реализованный в виде многомодульного **Maven**-проекта. Клиентская часть написана на **Java 17** с использованием **Swing** и библиотеки **FlatLaf** — кастомный тёмный UI в стиле Telegram, отрисованный через `Graphics2D` без единого стороннего UI-фреймворка. Серверная часть построена на **Spring Boot 3** с **PostgreSQL** в качестве базы данных, схема которой управляется через **Flyway**-миграции. Аутентификация реализована на **JWT** с парой access/refresh токенов и stateless-сессиями через **Spring Security**. Обмен сообщениями происходит в реальном времени через **WebSocket** с протоколом **STOMP** — сервер делает broadcast входящего сообщения всем участникам чата мгновенно, без polling. Общие DTO и enums вынесены в отдельный `common-module`, который является единственным источником правды для контрактов между клиентом и сервером. Весь стек упакован в **Docker Compose** — одна команда поднимает базу данных и сервер. REST API задокументировано через **Swagger/OpenAPI**.


---

## Screenshots

![Register](docs/screenshots/register.png)

![Chat](docs/screenshots/chat.png)

![Swagger UI](docs/screenshots/swagger.png)

---

## Функционал

- Регистрация и вход по логину или email
- Приватные и групповые чаты
- Мгновенная доставка сообщений через WebSocket — без задержек и polling
- Оптимистичный UI — сообщение отображается сразу при отправке
- Поиск пользователей по логину при создании чата
- Аватары с инициалами и уникальным цветом для каждого пользователя
- Превью последнего сообщения и время в списке чатов
- Разделители по датам в истории переписки
- Профиль пользователя с возможностью удалить аккаунт
- Автоматическое переподключение WebSocket при обрыве соединения
- JWT-аутентификация с автоматическим logout при истечении токена
- Тёмная тема в стиле Telegram

---

## Stack

| Layer | Technologies |
|-------|-------------|
| Client | Java 17, Swing, FlatLaf 3.4.1 |
| Server | Java 21, Spring Boot 3.4.3 |
| Real-time | WebSocket, STOMP |
| Auth | JWT (access 15m / refresh 7d) |
| Database | PostgreSQL 16 |
| Build | Maven 3.8+, multi-module |
| Container | Docker, Docker Compose |

---

## Архитектура

```
.
├── common-module/     # Общие DTO и enums — единственный источник правды
├── messenger/         # Spring Boot server
├── client/            # Swing desktop client
├── docker-compose.yml
├── .env.example
└── pom.xml
```

### common-module

Все DTO и enums живут здесь. Server и client зависят от этого модуля.

```
com.chumachou.common/
├── dto/
│   ├── auth/      AuthResponse, LoginRequest, LoginEmailRequest,
│   │              RegisterRequest, LogoutRequest, RefreshTokenRequest
│   ├── chat/      ChatResponse, CreateChatRequest, CreateChatResponse
│   ├── message/   MessageResponse, SendMessageRequest, SendMessageResponse
│   └── user/      UserSummary, UserResponse, PartisipantResponse,
│                  DeleteUserRequest, DeleteUserResponse
└── enums/         ChatType, MessageType, UserChatRole
```

### Server (`messenger/`)

```
com.chumachou.messenger/
├── config/
│   ├── SecurityConfig.java            JWT filter chain, endpoint permissions
│   ├── WebSocketConfig.java           STOMP broker, Jackson converter
│   └── WebSocketAuthInterceptor.java  JWT validation on WS CONNECT
├── controller/                        REST endpoints
├── service/
│   └── MessageService.java            Save + broadcast to /topic/chat.{id}
├── security/                          JWT generation and validation
└── model/entity/                      JPA entities
```

### Client (`client/`)

```
com.chumachou.client/
├── api/
│   ├── ApiClient.java      Base HTTP client — auth headers, error handling
│   ├── WsClient.java       STOMP client — connect, subscribe, receive
│   ├── AuthClient.java
│   ├── ChatClient.java
│   ├── MessageClient.java
│   └── UserClient.java
├── controller/AppController.java   Screen navigation (Login ↔ Chat)
├── session/SessionManager.java     Singleton — JWT token + current user state
└── ui/frames/
    ├── LoginFrame.java     Sign In / Register с анимированным фоном
    └── ChatFrame.java      Главный экран мессенджера
```

---

## Как работает real-time

```
Client A                    Server                    Client B
   │                           │                          │
   │── POST /api/messages ────>│                          │
   │                           │── save to DB             │
   │                           │── broadcast /topic/chat.N│
   │                           │─────────────────────────>│
   │                           │                 WS frame │
```

1. После логина client подключается к `ws://localhost:8080/ws-messenger` — JWT передаётся в STOMP-заголовке `Authorization`
2. При выборе чата — подписка на `/topic/chat.{chatId}`
3. При отправке — server сохраняет в БД и делает broadcast всем подписчикам топика
4. Сообщение приходит мгновенно, без polling

---

## Запуск

### Вариант 1 — Docker (рекомендуется)

```bash
cp .env.example .env
docker compose up --build
```

Server поднимается на `http://localhost:8080`. База данных создаётся автоматически.

### Вариант 2 — Локально

**1. Database**

```sql
CREATE DATABASE messenger;
```

При необходимости поменяй credentials в `messenger/src/main/resources/application.yml`.

**2. Установить common-module**

```bash
mvn install -N
mvn install -pl common-module
```

**3. Запустить server**

```bash
cd messenger
mvn spring-boot:run
```

**4. Запустить client**

```bash
cd client
mvn compile exec:java -Dexec.mainClass="com.chumachou.client.MessengerApp"
```

Или запустить `MessengerApp.main()` из IDE.

---

## Конфигурация

`.env.example` → скопировать в `.env` и заполнить:

```env
DB_USER=postgres
DB_PASSWORD=postgres

# В продакшене заменить на случайную строку 64+ символов
JWT_SECRET=...
JWT_ACCESS_EXPIRATION=900000      # 15 минут в мс
JWT_REFRESH_EXPIRATION=604800000  # 7 дней в мс
```

Адрес server на клиенте меняется в двух местах:

```java
// ApiClient.java
public static final String BASE_URL = "http://localhost:8080/api";

// WsClient.java
private static final String WS_URL = "ws://localhost:8080/ws-messenger";
```

---

## API Reference

Swagger UI: `http://localhost:8080/swagger-ui.html`

| Method | Endpoint | Описание |
|--------|----------|----------|
| POST | `/api/auth/register` | Регистрация |
| POST | `/api/auth/loginByLogin` | Вход по логину |
| POST | `/api/auth/loginByEmail` | Вход по email |
| POST | `/api/auth/refresh` | Обновить access token |
| POST | `/api/auth/logout` | Инвалидировать refresh token |
| GET | `/api/chats` | Список чатов |
| POST | `/api/chats` | Создать чат |
| GET | `/api/chats/{id}/participants` | Участники чата |
| GET | `/api/chats/{id}/messages` | История сообщений (pagination) |
| POST | `/api/messages` | Отправить сообщение |
| GET | `/api/users/me` | Свой профиль |
| GET | `/api/users/{login}` | Найти пользователя |
| DELETE | `/api/users/me` | Удалить аккаунт |

---

## Автор

**Chumachou Maxim** — [chumachou.maxim@gmail.com](mailto:chumachou.maxim@gmail.com)

---

## License

MIT © 2026 [Chumachou Maxim](mailto:chumachou.maxim@gmail.com)
