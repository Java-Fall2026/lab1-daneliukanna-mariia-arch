package ua.rental.api.filter;

import ua.rental.api.ApiError;
import ua.rental.api.ApiException;
import ua.rental.api.JsonSupport;
import ua.rental.repository.DuplicateIdentityException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

public class ErrorHandlingFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(ErrorHandlingFilter.class);

    private final JsonSupport json;

    public ErrorHandlingFilter(JsonSupport json) {
        this.json = json;
    }

    @Override
    public void doFilter(
            ServletRequest req,
            ServletResponse res,
            FilterChain chain) throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        try {
            chain.doFilter(req, res);

        } catch (Exception ex) {

            Throwable cause = ex;

            while (cause instanceof ServletException
                    && cause.getCause() != null) {
                cause = cause.getCause();
            }

            int status = 500;
            String message = "Внутрішня помилка сервера";

            List<ApiError.Violation> violations = List.of();

            if (cause instanceof ApiException apiException) {

                status = apiException.status();
                message = apiException.getMessage();

            } else if (cause instanceof DuplicateIdentityException) {

                status = 409;
                message = "Об'єкт із такою identity вже існує";

            } else if (cause instanceof ConstraintViolationException validationException) {

                status = 400;
                message = "Тіло запиту не пройшло валідацію";

                violations = validationException.getConstraintViolations()
                        .stream()
                        .map(violation -> new ApiError.Violation(
                                violation.getPropertyPath().toString(),
                                violation.getMessage()))
                        .toList();

            } else {

                log.error("Unhandled API exception", cause);
            }

            if (!response.isCommitted()) {

                response.resetBuffer();

                String error = switch (status) {
                    case 400 -> "Bad Request";
                    case 404 -> "Not Found";
                    case 405 -> "Method Not Allowed";
                    case 409 -> "Conflict";
                    case 415 -> "Unsupported Media Type";
                    default -> "Internal Server Error";
                };

                ApiError apiError = new ApiError(
                        status,
                        error,
                        message,
                        request.getRequestURI(),
                        violations);

                json.write(response, status, apiError);
            }
        }
    }
}