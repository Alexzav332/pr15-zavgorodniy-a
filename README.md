# Практическая работа № 15. Базовые паттерны проектирования на прикладной задаче

Студент: Завгородний Алексей, группа ЭФБО-14-25. Вариант 3.

Модуль уведомлений (EMAIL, SMS, INTERNAL): Strategy (`NotificationChannel`), Factory (`ChannelFactory`), DI (`NotificationService`).

- Часть А (вариант 3): при неудаче EMAIL один повтор через INTERNAL (`NotificationService.notify`).
- Часть Б (вариант 3): `SelfCheck.addFallbackCount(NotificationResult r)`.

## Структура

```
src/ru/edu/pr12/   каналы, ChannelFactory, NotificationService, CsvRunner, Main, SelfCheck
data/sample.csv    type;recipient;message
diagrams/          activity.dot/.png, class.dot/.png
DECISIONS.md, REPORT.docx
```

## Сборка и запуск

```
./run_selfcheck.sh                                  # компиляция и SelfCheck (27 проверок)
java -cp out ru.edu.pr12.Main data                  # data-driven режим
java -cp out ru.edu.pr12.Main data email-down       # EMAIL «недоступен»: демонстрация резервного канала
java -cp out ru.edu.pr12.Main                       # интерактивный режим
```

Отчёт: [REPORT.docx](REPORT.docx).
