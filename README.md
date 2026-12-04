lab7
# Lab 7 — Servlet та REST API

## Запуск
Потрібні Java 21 та Gradle. Запуск: `./gradlew run`; тести: `./gradlew clean test`. Порт і шляхи до вхідних/вихідних файлів задаються в `src/main/resources/app.properties`. Порт `0` призначений для автоматичних тестів.

## Ендпоінти

| Метод | Шлях | Параметри | Успіх | Помилки |
|---|---|---|---|---|
| GET | `/api/equipment` | `q`, `minPrice`, `maxPrice`, `sort`, `order`, `limit`, `offset` | 200 | 400 |
| GET | `/api/equipment/{inventoryNumber}` | — | 200 | 404 |
| POST | `/api/equipment` | JSON | 201 + Location | 400, 409, 415 |
| PUT | `/api/equipment/{inventoryNumber}` | JSON | 200 | 400, 404, 415 |
| DELETE | `/api/equipment/{inventoryNumber}` | — | 204 | 404 |
| GET | `/api/equipment/stats` | — | 200 | 405 |
| GET | `/api/agreements` | `q`, `from`, `to`, `sort`, `order`, `limit`, `offset` | 200 | 400 |
| GET | `/api/agreements/{identity}` | — | 200 | 404 |
| POST | `/api/agreements` | JSON | 201 + Location | 400, 409, 415 |
| PUT | `/api/agreements/{identity}` | JSON | 200 | 400, 404, 415 |
| DELETE | `/api/agreements/{identity}` | — | 204 | 404 |
| GET | `/api/agreements/stats` | — | 200 | 405 |

Успішні відповіді з тілом мають `application/json; charset=UTF-8`. Усі помилки повертаються як `ApiError`.

## Невідомі поля та параметри
Невідомі JSON-поля ігноруються відповідно до налаштування моделей Jackson. Невідомі query-параметри ігноруються. Невідомі значення `sort`, некоректні `order`, `limit`, `offset` та параметри фільтрів відхиляються з HTTP 400.

## Паралельність
Операції додавання, заміни, видалення та читання в `GenericRepository` синхронізовані; перевірка identity і запис під час `add` виконуються в одній критичній секції. Тому два паралельні POST з однаковим ключем не можуть обидва пройти перевірку й створити дублікати: один додає об'єкт, інший отримує конфлікт 409. Потік для пошуку створюється зі snapshot-списку, тому він не обходить змінювану мапу після виходу з критичної секції.








