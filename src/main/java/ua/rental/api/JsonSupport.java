package ua.rental.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

import java.io.IOException;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class JsonSupport {

    private final ObjectMapper mapper;
    private final Validator validator;

    public JsonSupport(ObjectMapper mapper, Validator validator) {
        this.mapper = Objects.requireNonNull(mapper);
        this.validator = Objects.requireNonNull(validator);
    }

    public <T> T readValid(HttpServletRequest request, Class<T> type)
            throws IOException {

        String contentType = request.getContentType();

        if (contentType == null ||
                !contentType.toLowerCase(Locale.ROOT)
                        .startsWith("application/json")) {
            throw new ApiException(
                    415,
                    "Потрібен Content-Type application/json");
        }

        T value;

        try {
            value = mapper.readValue(request.getInputStream(), type);

            if (value == null) {
                throw new ApiException(400, "Порожнє JSON-тіло запиту");
            }

        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ApiException(400, "Некоректне JSON-тіло запиту");
        }

        Set<ConstraintViolation<T>> violations = validator.validate(value);

        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }

        return value;
    }

    public <T> void write(
            HttpServletResponse response,
            int status,
            T body) throws IOException {

        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");

        response.setHeader(
                "Content-Type",
                "application/json; charset=UTF-8");

        mapper.writeValue(
                response.getOutputStream(),
                body);
    }
}