package et.tvti.library.common;

import org.springframework.http.HttpStatus;

/** Error codes shared with the frontend (CLAUDE.md section 10). Use these exact names. */
public enum ErrorCode {
  VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
  NOT_FOUND(HttpStatus.NOT_FOUND),
  UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
  FORBIDDEN(HttpStatus.FORBIDDEN),
  MEMBER_INACTIVE(HttpStatus.CONFLICT),
  MEMBER_EXPIRED(HttpStatus.CONFLICT),
  LOAN_LIMIT_REACHED(HttpStatus.CONFLICT),
  UNPAID_FINES(HttpStatus.CONFLICT),
  COPY_NOT_AVAILABLE(HttpStatus.CONFLICT),
  NO_OPEN_LOAN(HttpStatus.NOT_FOUND),
  RENEW_LIMIT_REACHED(HttpStatus.CONFLICT),
  LOAN_OVERDUE(HttpStatus.CONFLICT),
  BOOK_HAS_HISTORY(HttpStatus.CONFLICT),
  DUPLICATE_BARCODE(HttpStatus.CONFLICT),
  DUPLICATE_ISBN(HttpStatus.CONFLICT),
  DEVICE_UNKNOWN(HttpStatus.UNAUTHORIZED),
  ACCOUNT_LOCKED(HttpStatus.LOCKED);

  private final HttpStatus status;

  ErrorCode(HttpStatus status) {
    this.status = status;
  }

  public HttpStatus status() {
    return status;
  }
}
