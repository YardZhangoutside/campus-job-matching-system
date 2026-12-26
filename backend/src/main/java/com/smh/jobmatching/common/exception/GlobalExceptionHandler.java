package com.smh.jobmatching.common.exception;

import com.smh.jobmatching.common.ErrorCode;
import com.smh.jobmatching.common.Result;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * 将业务异常、参数校验异常和系统异常转换为统一响应。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException exception) {
        return Result.error(exception.getCode(), exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException exception
    ) {
        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::formatFieldError)
                .distinct()
                .collect(Collectors.joining("；"));

        if (message.isBlank()) {
            message = ErrorCode.BAD_REQUEST.getMessage();
        }
        return Result.error(ErrorCode.BAD_REQUEST, message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraintViolationException(
            ConstraintViolationException exception
    ) {
        String message = exception.getConstraintViolations()
                .stream()
                .map(this::formatConstraintViolation)
                .distinct()
                .collect(Collectors.joining("；"));

        if (message.isBlank()) {
            message = ErrorCode.BAD_REQUEST.getMessage();
        }
        return Result.error(ErrorCode.BAD_REQUEST, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleHttpMessageNotReadableException() {
        return Result.error(ErrorCode.BAD_REQUEST, "请求体格式错误");
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception exception) {
        log.error("Unhandled server exception", exception);
        return Result.error(ErrorCode.INTERNAL_ERROR);
    }

    private String formatFieldError(FieldError error) {
        String message = error.getDefaultMessage();
        return message == null || message.isBlank()
                ? error.getField() + "参数错误"
                : error.getField() + "：" + message;
    }

    private String formatConstraintViolation(ConstraintViolation<?> violation) {
        String message = violation.getMessage();
        return message == null || message.isBlank()
                ? "请求参数错误"
                : message;
    }
}
