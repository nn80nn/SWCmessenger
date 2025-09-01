# SWCmessenger

**SpeakWithCoffee** - безопасный мессенджер с шифрованием на стороне клиента и встроенными возможностями ИИ.

## Описание

Студенческий проект, реализующий современную платформу мгновенных сообщений с акцентом на безопасность и производительность. Система включает серверную часть на Spring Boot и планируемое Android приложение.

## Основные возможности

- ✅ **JWT аутентификация** с настраиваемым временем жизни токенов
- ✅ **WebSocket соединения** с поддержкой SockJS fallback
- ✅ **Статусы сообщений** (отправлено/доставлено/прочитано)
- ✅ **Очередь сообщений** для оффлайн пользователей
- ✅ **Валидация входных данных** с подробными сообщениями об ошибках
- ✅ **Структурированное логирование** для мониторинга и отладки
- ✅ **Безопасная конфигурация** CORS и шифрование паролей
- 📱 Планируется Android клиент с E2E шифрованием

## Быстрый старт

### Требования
- Java 17+
- PostgreSQL
- Maven 3.6+

### Запуск
```bash
# Сборка проекта
./mvnw clean compile

# Запуск сервера
./mvnw spring-boot:run

# Тестирование
./mvnw test
```

### Конфигурация

Создайте файл `.env` или настройте `application.properties`:
```properties
# Database
spring.datasource.url=jdbc:postgresql://localhost:5432/swcmessenger
spring.datasource.username=your_username
spring.datasource.password=your_password

# JWT
jwt.secret=your-256-bit-secret-key-here
jwt.expiration=86400000

# Logging
logging.level.nvi.server.swcmessenger=INFO
```

## API Endpoints

### Аутентификация
```http
POST /api/auth/register
Content-Type: application/json

{
  "name": "Имя пользователя",
  "email": "user@example.com",
  "phone": "+1234567890"
}
?password=your_password
```

```http
POST /api/auth/login
Content-Type: application/x-www-form-urlencoded

email=user@example.com&password=your_password
```

### WebSocket подключение
```javascript
// Подключение с JWT токеном
const ws = new WebSocket('ws://localhost:8080/ws?token=your_jwt_token');

// Отправка сообщения
ws.send(JSON.stringify({
  getter: "recipient@example.com",
  content: "Привет!",
  type: "CHAT"
}));
```

## Архитектура

### Безопасность
- **JWT токены** для аутентификации с HMAC-SHA256
- **BCrypt** с 12 раундами для хеширования паролей
- **Валидация** всех входящих данных
- **CORS** ограничения без wildcard origins
- **Обработка исключений** с сокрытием внутренних ошибок

### Messaging Flow
1. Клиент аутентифицируется и получает JWT токен
2. WebSocket соединение устанавливается с токеном в URL
3. Сообщения валидируются и сохраняются в БД
4. Статус обновляется при доставке (SENT → DELIVERED)
5. Оффлайн сообщения сохраняются в очереди

### Компоненты
- **JwtService**: Генерация и валидация JWT токенов
- **MessageQueueService**: Обработка сообщений и статусов доставки
- **AuthWebSocketHandler**: WebSocket аутентификация и обработка сообщений
- **GlobalExceptionHandler**: Централизованная обработка ошибок

## Статусы сообщений

- `SENT`: Сообщение отправлено на сервер
- `DELIVERED`: Сообщение доставлено получателю
- `READ`: Сообщение прочитано (планируется в будущих версиях)

## Логирование

Приложение использует SLF4J с различными уровнями:
- `INFO`: Успешные операции и подключения
- `WARN`: Неудачные попытки аутентификации
- `ERROR`: Критические ошибки и исключения
- `DEBUG`: Детальная информация для отладки

## Разработка

При работе с кодом учитывайте:
- Все новые endpoint'ы должны иметь валидацию
- Используйте `@Slf4j` для логирования вместо `System.out.println`
- JWT токены обязательны для всех защищенных операций
- Статусы сообщений должны обновляться корректно
