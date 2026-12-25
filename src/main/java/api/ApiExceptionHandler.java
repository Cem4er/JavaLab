
package api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.net.URI;
import java.io.IOException;
import java.util.NoSuchElementException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequest(IllegalArgumentException ex) {
        logger.warn("Ошибка валидации: {}", ex.getMessage(), ex);

        return createProblem(
                HttpStatus.BAD_REQUEST,
                "Ошибка валидации",
                ex.getMessage()
        );
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ProblemDetail handleInvalidRequest(Exception ex) {
        logger.warn("Некорректный HTTP-запрос: {}", ex.getMessage(), ex);

        return createProblem(
                HttpStatus.BAD_REQUEST,
                "Некорректный запрос",
                "Проверьте формат и значения переданных данных"
        );
    }

    @ExceptionHandler(IOException.class)
    public ProblemDetail handleFileError(IOException ex) {
        logger.warn("Ошибка чтения или записи файла: {}", ex.getMessage(), ex);

        return createProblem(
                HttpStatus.BAD_REQUEST,
                "Ошибка файла",
                ex.getMessage()
        );
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ProblemDetail handleNotFound(NoSuchElementException ex) {
        logger.warn("Запись не найдена: {}", ex.getMessage());

        return createProblem(
                HttpStatus.NOT_FOUND,
                "Запись не найдена",
                ex.getMessage()
        );
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleConflict(IllegalStateException ex) {
        logger.warn("Конфликт данных: {}", ex.getMessage());

        return createProblem(
                HttpStatus.CONFLICT,
                "Конфликт данных",
                ex.getMessage()
        );
    }

    @ExceptionHandler(UnsupportedOperationException.class)
    public ProblemDetail handleUnprocessableEntity(UnsupportedOperationException ex) {
        logger.warn("Недопустимая операция: {}", ex.getMessage());

        return createProblem(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Операция невозможна",
                ex.getMessage()
        );
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpectedError(Exception ex) {
        logger.error("Непредвиденная ошибка REST-сервера", ex);
        return createProblem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Внутренняя ошибка сервера",
                "Не удалось выполнить запрос. Повторите попытку позже"
        );
    }

    private ProblemDetail createProblem(
            HttpStatus status,
            String title,
            String detail
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                status,
                detail == null ? "Произошла ошибка" : detail
        );

        problem.setTitle(title);
        problem.setType(URI.create("about:blank"));

        return problem;
    }
}
