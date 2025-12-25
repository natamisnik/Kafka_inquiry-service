package com.iprody.inquiry.controller.exception;

import com.iprody.inquiry.service.exception.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler
    ResponseEntity<ErrorDto> handleExceptions(final Throwable exception) {
        log.error(exception.getMessage(), exception);
        var message = exception.getMessage();
        var error = new ErrorDto(message);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    @ExceptionHandler
    ResponseEntity<ErrorDtoDetailed> handleNotFoundExceptions(final NotFoundException exception) {
        log.error(exception.getMessage(), exception);
        var error = new ErrorDtoDetailed(exception.getMessage(), exception.getGuid());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler
    ResponseEntity<ErrorDto> handleValidationExceptions(final MethodArgumentNotValidException exception) {
        StringBuilder errorMessage = new StringBuilder("Validation failed: ");

        exception.getBindingResult().getFieldErrors()
                .forEach(er -> {
                    errorMessage.append(er.getField());
                    errorMessage.append(" - ");
                    errorMessage.append(er.getDefaultMessage());
                    errorMessage.append("; ");
                });

        var error = new ErrorDto(errorMessage.toString());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }


}
