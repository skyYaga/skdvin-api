package in.skdv.skdvinbackend.controller.api.advice;

import in.skdv.skdvinbackend.api.model.ErrorResultDto;
import in.skdv.skdvinbackend.exception.*;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

@Slf4j
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionAdvice {

    private final MessageSource messageSource;

    @ResponseBody
    @ExceptionHandler({InvalidRequestException.class, InvalidDeletionException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorResultDto invalidRequestHandler(InvalidRequestException ex) {
        log.warn("Exception: Bad request.", ex);
        return error(messageSource.getMessage(ex.getErrorMessage().toString(), null, LocaleContextHolder.getLocale()));
    }

    @ResponseBody
    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ErrorResultDto notFoundHandler(NotFoundException ex) {
        log.warn("Exception: Not found.", ex);
        return error(messageSource.getMessage(ex.getErrorMessage().toString(), null, LocaleContextHolder.getLocale()));
    }

    @ResponseBody
    @ExceptionHandler(JumpdayInternalException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    ErrorResultDto jumpdayInternalErrorHandler(JumpdayInternalException ex) {
        log.error("Exception: Internal Server Error.", ex);
        return error(messageSource.getMessage(ex.getErrorMessage().toString(), null, LocaleContextHolder.getLocale()));
    }

    @ResponseBody
    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorResultDto validationErrorHandler(BindException ex) {
        log.warn("Exception: Bad Request.", ex);
        return error(ex.getAllErrors().toString());
    }

    @ResponseBody
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorResultDto constraintViolationHandler(ConstraintViolationException ex) {
        log.warn("Exception: Bad Request.", ex);
        return error(ex.getMessage());
    }

    @ResponseBody
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    ErrorResultDto accessDeniedHandler(AccessDeniedException ex) {
        log.warn("Exception: Forbidden. {}", ex.getMessage());
        return error(ex.getMessage());
    }

    @ResponseBody
    @ExceptionHandler({AlreadyConfirmedException.class, NoSlotsLeftException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    ErrorResultDto alreadyConfirmedHandler(ConflictException ex) {
        log.warn("Exception: Conflict.", ex);
        return error(messageSource.getMessage(ex.getErrorMessage().toString(), null, LocaleContextHolder.getLocale()));
    }

    @ResponseBody
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    ErrorResultDto fallbackErrorHandler(Exception e) {
        log.error("Exception Fallback: Returning HTTP 500", e);
        return error(messageSource.getMessage(ErrorMessage.INTERNAL_SERVICE_EXCEPTION.toString(), null, LocaleContextHolder.getLocale()));
    }

    private static ErrorResultDto error(String message) {
        return new ErrorResultDto().success(false).message(message);
    }
}
