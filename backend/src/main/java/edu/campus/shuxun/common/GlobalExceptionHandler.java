package edu.campus.shuxun.common;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
  @ExceptionHandler(BizException.class)
  public ResponseEntity<Result<Void>> business(BizException e) {
    log.info("Business rejection code={} http={}", e.code, e.status);
    return ResponseEntity.status(e.status).body(Result.error(e.code, e.getMessage()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Result<Void>> validation(MethodArgumentNotValidException e) {
    String message =
        e.getBindingResult().getFieldErrors().stream()
            .map(x -> x.getField() + ": " + x.getDefaultMessage())
            .distinct()
            .collect(java.util.stream.Collectors.joining("；"));
    return ResponseEntity.badRequest().body(Result.error("VALIDATION_ERROR", message));
  }

  @ExceptionHandler({
    ConstraintViolationException.class,
    HttpMessageNotReadableException.class,
    MethodArgumentTypeMismatchException.class,
    MissingRequestHeaderException.class,
    org.springframework.web.bind.MissingServletRequestParameterException.class,
    org.springframework.web.method.annotation.HandlerMethodValidationException.class
  })
  public ResponseEntity<Result<Void>> malformed(Exception e) {
    return ResponseEntity.badRequest().body(Result.error("VALIDATION_ERROR", "参数格式错误或缺少必要参数"));
  }

  @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
  public ResponseEntity<Result<Void>> notFound(Exception e) {
    return ResponseEntity.status(404).body(Result.error("NOT_FOUND", "资源不存在"));
  }

  @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<Result<Void>> wrongMethod(Exception e) {
    return ResponseEntity.status(405).body(Result.error("METHOD_NOT_ALLOWED", "请求方法不支持"));
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<Result<Void>> duplicate(Exception e) {
    return ResponseEntity.status(409).body(Result.error("DATA_CONFLICT", "数据重复、引用不存在或仍被业务使用"));
  }

  @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
  public ResponseEntity<Result<Void>> unsupportedContent() {
    return ResponseEntity.status(415)
        .body(Result.error("UNSUPPORTED_MEDIA_TYPE", "请使用 application/json 提交请求体"));
  }

  @ExceptionHandler(org.springframework.web.HttpMediaTypeNotAcceptableException.class)
  public ResponseEntity<Void> unsupportedResponse() {
    return ResponseEntity.status(406).build();
  }

  @ExceptionHandler(ConcurrencyFailureException.class)
  public ResponseEntity<Result<Void>> concurrent(Exception e) {
    return ResponseEntity.status(409).body(Result.error("CONCURRENT_CONFLICT", "资源正在被处理，请刷新后重试"));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Result<Void>> unknown(Exception e) {
    String trace = java.util.UUID.randomUUID().toString();
    // Do not print exception messages/SQL parameters: they may contain credentials.
    log.error(
        "System failure trace={} type={} at={}",
        trace,
        e.getClass().getName(),
        e.getStackTrace().length > 0 ? e.getStackTrace()[0] : "unknown");
    Throwable cause = e.getCause();
    int depth = 0;
    while (cause != null && depth++ < 5) {
      log.error(
          "Cause trace={} type={} at={}",
          trace,
          cause.getClass().getName(),
          cause.getStackTrace().length > 0 ? cause.getStackTrace()[0] : "unknown");
      cause = cause.getCause();
    }
    return ResponseEntity.internalServerError()
        .body(Result.error("SYSTEM_ERROR", "系统异常，追踪号：" + trace));
  }
}
