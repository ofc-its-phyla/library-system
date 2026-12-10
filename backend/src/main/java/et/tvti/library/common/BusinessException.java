package et.tvti.library.common;

import lombok.Getter;

/** A business rule failed. The handler turns it into an ApiError with the code's HTTP status. */
@Getter
public class BusinessException extends RuntimeException {

  private final ErrorCode code;

  public BusinessException(ErrorCode code, String message) {
    super(message);
    this.code = code;
  }
}
