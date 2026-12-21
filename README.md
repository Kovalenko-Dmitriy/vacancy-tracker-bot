# Vacancy Tracker Bot

Telegram-бот для отслеживания новых вакансий. Пользователь настраивает фильтры (регион, опыт, зарплата, ключевое слово), выбирает источник вакансий и время ежедневных уведомлений. Бот сохраняет настройки и историю отправленных вакансий в файлы, поэтому данные не теряются после перезапуска.

## Возможности

- Регистрация пользователя и автоматическое определение часового пояса (с возможностью изменить кнопками или командой `UTC+3`).
- Фильтры: регион/город, минимальный опыт, минимальная зарплата, ключевое слово.
- Два источника вакансий: **Работа России** (`trudvsem.ru`) и **SuperJob** (`api.superjob.ru`), переключение командой `/source`.
- Ежедневные уведомления в заданное время по часовому поясу пользователя.
- Пагинация вакансий (по 10) и истории отправленных вакансий (без дублей).
- Команды: `/start`, `/menu`, `/source`, `/region`, `/city`, `/experience`, `/salary`, `/keyword`, `/notify`, `/ready`, `/stop`, `/timezone`.
- Обработка ошибок API (ретраи, сообщения пользователю) и логирование.
- Юнит-тесты для парсинга, планировщика и сервисов.

## Стек

- Java 21
- Gradle 8.14
- TelegramBots 8.0.0 (`telegrambots-longpolling`, `telegrambots-client`, `telegrambots-meta`)
- OkHttp 4.12
- Jackson 2.17 (`jackson-databind`, `jackson-datatype-jsr310`)
- SLF4J Simple
- JUnit 5, AssertJ, Mockito

## Архитектура

Трёхзвенная архитектура с внедрением зависимостей через интерфейсы:

- **Presentation Layer** (`bot/`):
    - `VacancyTrackerBot` — Long Polling, приём `Update`.
    - `dto/` — `IncomingMessage`, `UpdateMapper` (преобразование `Update` в DTO).
    - `command/` — интерфейс `BotCommand`, диспетчер `CommandDispatcher`, отдельные классы команд.
    - `keyboard/` — фабрика inline-клавиатур.
- **Business Logic Layer** (`service/`):
    - `UserService`, `VacancyService`, `RegionService`, `NotificationService`, `SchedulerService`.
    - `VacancyProvider` — интерфейс источника вакансий; реализации `TrudvsemProvider` и `SuperJobProvider`.
- **Data Access Layer** (`repository/`):
    - `UserRepository`, `VacancyHistoryRepository` — интерфейсы.
    - `JsonUserRepository`, `JsonVacancyHistoryRepository` — файловые реализации на Jackson.
    - `AbstractJsonRepository` — общая логика чтения/записи JSON.
- **Модели** (`model/`): `BotUser`, `FilterSettings`, `NotificationSettings`, `Vacancy`, `Region`.

## Требования

- JDK 21.
- Переменные окружения:
    - `VACANCY_BOT_TOKEN` — токен Telegram-бота.
    - `VACANCY_BOT_USERNAME` — username бота (например, `vacancy_tracker_2026_bot`).
    - `SUPERJOB_API_KEY` — ключ приложения SuperJob (необязательно; без него SuperJob недоступен).

## Запуск

1. Установите переменные окружения (Windows PowerShell):

   ```powershell
   setx VACANCY_BOT_TOKEN "ваш_токен"
   setx VACANCY_BOT_USERNAME "vacancy_tracker_2026_bot"
   setx SUPERJOB_API_KEY "ваш_ключ_superjob"
   ```

   После `setx` перезапустите IDEA/терминал.

2. Запуск через Gradle:

   ```powershell
   .\gradlew run
   ```

   или откройте `Main.java` в IDEA и запустите метод `main`.

3. В Telegram отправьте боту `/start`.

## Тесты

```powershell
.\gradlew test
```

## Хранение данных

- `data/users/user_<id>.json` — настройки пользователя.
- `data/history/history_<id>.json` — ID отправленных вакансий (дедупликация).

Папка `data/` добавлена в `.gitignore`.

## Автор

Дмитрий Коваленко — [GitHub](https://github.com/Kovalenko-Dmitriy)