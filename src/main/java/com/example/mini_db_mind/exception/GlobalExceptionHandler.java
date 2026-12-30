package com.example.mini_db_mind.exception;

import com.example.mini_db_mind.common.Result;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // 创建日志对象
    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 处理业务异常
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusinessException(
            BusinessException e) {

        log.warn("Business exception: code={}, message={}",
                e.getCode(), e.getMessage());

        return ResponseEntity
                .status(e.getCode())
                .body(Result.error(e.getCode(), e.getMessage()));
    }

    // @Valid 参数校验失败（MethodArgumentNotValidException 继承自 BindException）
    @ExceptionHandler(BindException.class)
    public ResponseEntity<Result<Map<String, String>>> handleBindException(
            BindException e) {

        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : e.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(
                    fieldError.getField(),
                    fieldError.getDefaultMessage() != null
                            ? fieldError.getDefaultMessage()
                            : "参数校验失败");
        }

        String message = e.getBindingResult().getAllErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage() != null
                        ? error.getDefaultMessage()
                        : "参数校验失败")
                .orElse("参数校验失败");

        log.debug("Validation failed: {}", fieldErrors);

        return ResponseEntity.badRequest()
                .body(new Result<>(400, message, fieldErrors));
    }

    // @Validated 修饰的路径/查询参数校验失败
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Void>> handleConstraintViolation(
            ConstraintViolationException e) {

        String message = e.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .findFirst()
                .orElse("参数校验失败");

        log.debug("Constraint violation: {}", message);

        return ResponseEntity.badRequest()
                .body(Result.error(400, message));
    }

    // Spring MVC 方法参数校验失败（如 @PathVariable 上的约束）
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Result<Void>> handleMethodValidation(
            HandlerMethodValidationException e) {

        log.debug("Method validation failed: {}", e.getMessage());

        return ResponseEntity.badRequest()
                .body(Result.error(400, "请求参数不合法"));
    }

    // 请求体缺失或 JSON 格式错误
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleNotReadable(
            HttpMessageNotReadableException e) {

        log.debug("Request body not readable: {}", e.getMessage());

        return ResponseEntity.badRequest()
                .body(Result.error(400, "请求体缺失或格式不正确"));
    }

    // 参数类型不匹配、缺少必填查询参数
    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<Result<Void>> handleBadRequest(Exception e) {

        log.debug("Bad request parameter: {}", e.getMessage());

        return ResponseEntity.badRequest()
                .body(Result.error(400, "请求参数格式不正确"));
    }

    // 请求路径不存在
    @ExceptionHandler({
            NoResourceFoundException.class,
            NoHandlerFoundException.class
    })
    public ResponseEntity<Result<Void>> handleNotFound(Exception e) {

        log.debug("Resource not found: {}", e.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Result.error(404, "接口不存在"));
    }

    // 请求方法不支持
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Result<Void>> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException e) {

        log.debug("Method not supported: {}", e.getMethod());

        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(Result.error(405, "请求方法不支持"));
    }

    // Content-Type 不支持
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Result<Void>> handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException e) {

        log.debug("Media type not supported: {}", e.getContentType());

        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(Result.error(415, "Content-Type 不支持"));
    }

    // 唯一键冲突（如并发创建同名数据源）
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Result<Void>> handleDuplicateKey(
            DuplicateKeyException e) {

        log.warn("Duplicate key conflict", e);

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Result.error(409, "数据已存在"));
    }

    // 其他数据库约束冲突
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Result<Void>> handleDataIntegrityViolation(
            DataIntegrityViolationException e) {

        log.warn("Data integrity violation", e);

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Result.error(409, "数据约束冲突，请检查提交内容"));
    }

    // 处理其他系统异常
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleException(
            Exception e) {

        log.error("Unexpected system exception", e);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.error(500, "服务器内部错误"));
    }
}
