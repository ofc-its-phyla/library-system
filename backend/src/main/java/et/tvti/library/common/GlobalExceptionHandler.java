package et.tvti.library.common;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns exceptions into the ApiError format. Never leaks stack traces or input values. */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

  private final Clock clock;

  @ExceptionHandler(BusinessException.class)
  ResponseEntity<ApiError> business(BusinessException ex, HttpServletRequest req) {
    return build(ex.getCode(), ex.getMessage(), req);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex, HttpServletRequest req) {
    String message =
        ex.getBindingResult().getFieldErrors().stream()
            .map(e -> e.getField() + ": " + e.getDefaultMessage())
            .sorted()
            .collect(Collectors.joining("; "));
    return build(ErrorCode.VALIDATION_FAILED, message, req);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  ResponseEntity<ApiError> unreadable(HttpServletRequest req) {
    return build(ErrorCode.VALIDATION_FAILED, "Request body is missing or not valid JSON.", req);
  }

  /** Thrown by @PreAuthorize when the role is wrong. */
  @ExceptionHandler({AccessDeniedException.class, AuthorizationDeniedException.class})
  ResponseEntity<ApiError> denied(HttpServletRequest req) {
    return build(ErrorCode.FORBIDDEN, "You do not have permission to do this.", req);
  }

  private ResponseEntity<ApiError> build(ErrorCode code, String message, HttpServletRequest req) {
    return ResponseEntity.status(code.status())
        .body(ApiError.of(code, message, req.getRequestURI(), clock.instant()));
  }
}
