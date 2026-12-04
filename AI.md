Запит до Gemini:
Яке може бути рішення щоб організувати власні unchecked-виключення 

Відповідь: 
1. Базовий виняток і модель статусу
Зручно поєднати enum помилок/статусів та базовий RuntimeException:
import org.springframework.http.HttpStatus;

public enum ErrorCode {
    NOT_FOUND(HttpStatus.NOT_FOUND, "ERR_NOT_FOUND"),
    CONFLICT(HttpStatus.CONFLICT, "ERR_CONFLICT"),
    VALIDATION(HttpStatus.BAD_REQUEST, "ERR_VALIDATION");

    private final HttpStatus httpStatus;
    private final String code;

    ErrorCode(HttpStatus httpStatus, String code) {
        this.httpStatus = httpStatus;
        this.code = code;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getCode() {
        return code;
    }
}

Я не погодилася з відповіддю, тому що це не unchecked-виключення.
ErrorCode — це лише enum, тобто перелік можливих помилок. Він не успадковується від RuntimeException, не може самостійно передаватися через throw і перехоплюватися через catch.
Використовується Spring.
org.springframework.http.HttpStatus належить до Spring Framework. Мій проєкт побудований на Jetty 12 та Jakarta Servlet, а не Spring. Додавати Spring-залежність лише заради HTTP-статусів недоцільно.
Не реалізовано передачу помилки до фільтра.
У цьому коді немає механізму, який дозволяє ErrorHandlingFilter перехопити помилку, отримати її статус і сформувати JSON-відповідь.

Натомість я обрала власний unchecked-виняток ApiException, який успадковується від RuntimeException і зберігає HTTP-статус безпосередньо всередині себе.