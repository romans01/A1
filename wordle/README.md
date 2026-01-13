# Wordle Game

Игра Wordle на русском языке с поддержкой до **1 млн активных игр** на одном сервере.

## Технологии

- **Backend**: Java 17, Spring Boot 3.2
- **Хранение**: Caffeine Cache (in-memory с TTL)
- **Метрики**: Micrometer + Prometheus
- **Тесты**: JUnit 5, Selenium WebDriver
- **Frontend**: Vanilla JS, CSS

## Архитектура

```
┌─────────────┐     ┌──────────────┐     ┌─────────────┐
│   Frontend  │────▶│ GameController│────▶│ GameService │
└─────────────┘     └──────────────┘     └──────┬──────┘
                                                │
                    ┌───────────────────────────┼───────────────────────────┐
                    │                           │                           │
                    ▼                           ▼                           ▼
            ┌──────────────┐           ┌──────────────┐           ┌──────────────┐
            │  GameStore   │           │  WordEngine  │           │ StripedLocks │
            │  (Caffeine)  │           │  (Codec)     │           │   (4096)     │
            └──────────────┘           └──────────────┘           └──────────────┘
```

### Оптимизации для масштабирования

| Компонент | Описание |
|-----------|----------|
| `GameState` | Компактное хранение (~56 байт/игру вместо ~700) |
| `WordCodec` | Упаковка 5-буквенных слов в `int` (без String) |
| `InMemoryGameStore` | Caffeine cache с TTL и eviction |
| `StripedLocks` | 4096 locks для конкурентности без глобальной блокировки |

## Запуск

### Требования
- Java 17+
- Maven 3.6+

### Локальный запуск

```bash
cd wordle

# Windows (с локальным JDK)
$env:JAVA_HOME = ".\jdk-17.0.2"
.\apache-maven-3.9.6\bin\mvn.cmd spring-boot:run

# Linux/Mac
mvn spring-boot:run
```

Приложение доступно: http://localhost:8080

### Запуск с оптимальными JVM параметрами (для нагрузки)

```bash
JAVA_OPTS="-Xms4g -Xmx12g -XX:+UseG1GC -XX:MaxGCPauseMillis=50" mvn spring-boot:run
```

### Конфигурация

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `game.store.ttl-minutes` | 60 | TTL игры без активности |
| `game.store.max-size` | 2000000 | Макс. количество игр в памяти |

## API

### Создать игру
```http
POST /api/game/start
Content-Type: application/json

{"playerId": "user-123"}
```

### Сделать попытку
```http
POST /api/game/{id}/guess
Content-Type: application/json

{"word": "КНИГА"}
```

### Получить состояние игры
```http
GET /api/game/{id}
```

### Глобальная статистика
```http
GET /api/stats/global
```

### Статистика игрока
```http
GET /api/stats/player/{playerId}
```

## Метрики

Prometheus метрики: http://localhost:8080/actuator/prometheus

| Метрика | Описание |
|---------|----------|
| `wordle.games.active` | Активные игры |
| `wordle.games.started` | Всего начато игр |
| `wordle.games.finished` | Завершённые игры |
| `wordle.games.evicted` | Удалённые по TTL |
| `wordle.guesses` | Всего попыток |

## Тесты

```bash
# Unit тесты
mvn test -Dtest="GameServiceTest,WordEngineTest"

# Нагрузочный тест (100K игр)
mvn test -Dtest="LoadTest"

# Selenium UI тесты
mvn test -Dtest="WordleUITest"

# Браузерные API тесты
# Открыть http://localhost:8080/tests.html
```

### Результаты нагрузочного теста

| Метрика | Значение |
|---------|----------|
| Создание игр | ~20,000 games/sec |
| Games + Guesses | ~139,000 ops/sec |
| Память на 100K игр | ~59 MB |
| Конкурентный доступ | 0 ошибок |

## Структура проекта

```
wordle/
├── src/main/java/com/wordle/
│   ├── controller/      # REST API
│   ├── service/         # Бизнес-логика
│   ├── store/           # Хранение состояний
│   ├── engine/          # Работа со словами
│   ├── concurrency/     # Потокобезопасность
│   └── model/           # DTO
├── src/main/resources/
│   ├── static/          # Frontend
│   ├── words.txt        # Словарь
│   └── application.properties
└── src/test/java/       # Тесты
```

## Игровой процесс

1. Угадай 5-буквенное русское слово за 6 попыток
2. После каждой попытки буквы окрашиваются:
   - 🟩 **Зелёный** — буква на правильном месте
   - 🟨 **Жёлтый** — буква есть в слове, но не на этом месте
   - ⬜ **Серый** — буквы нет в слове

## Система очков

| Попыток | Очков |
|---------|-------|
| 1 | 1000 |
| 2 | 750 |
| 3 | 500 |
| 4 | 300 |
| 5 | 200 |
| 6 | 100 |

## Лицензия

MIT
