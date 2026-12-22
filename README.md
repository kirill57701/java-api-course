# REST API Data Aggregator • этап 2

Java 17, Maven 3.9, Spring Boot. Точка входа — coursach.Application. Консольная версия осталась в main.

## Запуск

В корне проекта выполните

```bash
mvn clean verify
java -jar target/coursework-stage2-1.0.jar
```

Сервер слушает 127.0.0.1:8080. В другом терминале запустите опрос.

```bash
url=http://127.0.0.1:8080
curl -i -X POST "$url/polling/start"
curl -i "$url/polling/status"
curl -i -X POST "$url/polling/start"  # 409
grep -E '\[(START|END)\]' logs/polling.log | tail -12
```

Дождитесь ответов. Для первого полного цикла в журнале должно появиться шесть строк [END].

```bash
curl -i -X POST "$url/polling/stop"
curl "$url/data"
curl "$url/data?source=weather"
curl -i -X POST "$url/polling/start" -H 'Content-Type: application/json' -d '{"n":0}'  # 400
```

### Собственные параметры

```bash
curl -i -X POST "$url/polling/start" -H 'Content-Type: application/json' -d '{
  "n":2, "t":30, "format":"csv", "mode":"new",
  "sources":{"books":[{"title":"Go","limit":"1"},{"title":"Java","limit":"1"}]}
}'
curl "$url/polling/status"
curl -X POST "$url/polling/stop"
curl "$url/data?source=books"
```

| Маршрут | Назначение |
|---|---|
| POST /polling/start | Запуск. Допустимы пустое тело, {} и частичные настройки. Повторный запуск во время опроса даёт 409, некорректные параметры — 400 |
| POST /polling/stop | Отменяет будущие задачи и ждёт завершения активных |
| GET /polling/status | Возвращает running, активные sources, n, t, format |
| GET /data | Записи выбранного файла в JSON, даже при хранении в CSV. Необязательный фильтр ?source=books сравнивается с inp |

После остановки остаётся доступен последний выбранный файл. При перезапуске приложения выбирается формат по умолчанию. Ctrl+C завершает сервер.

## Настройки

В src/main/resources/application.yml указаны n = 3, t = 60 секунд, format = json, mode = append и путь data/results без расширения. Программа добавляет .json или .csv. Путь задаётся только на сервере. Режим new очищает выбранный файл один раз при старте. При append старые записи сохраняются.

В запросе n и t должны быть положительными целыми числами. Если sources отсутствует, используются все шесть задач. Если передан, опрашиваются только перечисленные источники, наборы параметров полностью заменяются. Значения query-параметров передаются строками. Повтор одной задачи запрещён.

| Источник | Наборы по умолчанию | Результат |
|---|---|---|
| weather — [Open-Meteo](https://open-meteo.com/) | latitude и longitude Берлина и Санкт-Петербурга, current=temperature_2m | Координаты и температура |
| books — [Open Library](https://openlibrary.org/dev/docs/api/search) | title=Java или Algorithms, limit=1 | Название и автор первой книги |
| jokes — [JokeAPI](https://v2.jokeapi.dev/) | type=single или twopart, lang=en, safe-mode | Шутка категории Programming |

## Архитектура

- PollingController передаёт команды в PollingService. Сервис объединяет настройки, проверяет параметры и выбирает хранилище.
- AppFactory создаёт зависимости. PollScheduler управляет бином ScheduledThreadPoolExecutor. Одна задача соответствует источнику и набору параметров. scheduleWithFixedDelay отсчитывает паузу после завершения работы, включая сохранение. Размер пула ограничен n.
- PollWorker вызывает Aggregator.fetch. Источник через ApiHttpClient получает JSON, затем parse преобразует его в DataRecord(inp, txt, val). Поля означают источник, описание и значение. Старые collect и defPrm проверяются отдельным тестом.
- В logs/polling.log пишутся [START] и [END] с временем до миллисекунд, параметрами и результатом. Таймаут соединения 5 секунд, запроса 15 секунд. Ошибка одного API не отменяет опрос других.
- Все задачи одного запуска используют один FileStorage. Методы load и save синхронизированы. Файл обновляется через временную копию и атомарное переименование. Расчёт на один процесс, небольшие файлы и файловую систему с атомарным перемещением. Каждая дозапись перечитывает весь файл.
- При stop вызов cancel(false) отменяет будущие запуски. Блокировка записи ждёт освобождения блокировок чтения активными задачами. Номер запуска отсекает старые задания. При закрытии Spring вызывает stop через @PreDestroy, затем shutdown у бина пула.

## Тестирование

mvn test запускает тесты. mvn clean verify дополнительно создаёт target/site/jacoco/index.html и проверяет покрытие строк не ниже 70%. Сетевой клиент подменяется через Mockito. Контроллеры проверяются MockMvc, многопоточность — CountDownLatch, CompletableFuture и Awaitility. Проверки хранилищ используют временные файлы.

[Отчёт второго этапа](report.pdf)
