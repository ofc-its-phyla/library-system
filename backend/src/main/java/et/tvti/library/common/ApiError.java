package et.tvti.library.common;

import java.time.Instant;

/** The one error body every endpoint returns (CLAUDE.md section 10). */
public record ApiError(int status, String code, String message, String path, Instant timestamp) {

  public static ApiError of(ErrorCode code, String message, String path, Instant timestamp) {
    return new ApiError(code.status().value(), code.name(), message, path, timestamp);
  }
}
