package floopy.dev.cybercore.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {
    public record Problem(String message) {}

    @ExceptionHandler(ClubException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Problem businessRule(ClubException error) {
        return new Problem(error.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Problem conflict() {
        return new Problem("Такая запись уже существует. Проверьте данные и обновите страницу.");
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Problem invalid() {
        return new Problem("Проверьте значения полей.");
    }
}
