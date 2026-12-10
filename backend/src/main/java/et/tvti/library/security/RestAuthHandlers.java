package et.tvti.library.security;

import et.tvti.library.common.ApiError;
import et.tvti.library.common.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** 401 / 403 from the security filter chain, in the same ApiError format as controllers. */
@Component
@RequiredArgsConstructor
public class RestAuthHandlers {

  private final JsonMapper json;
  private final Clock clock;

  public AuthenticationEntryPoint entryPoint() {
    return (req, res, ex) -> write(req, res, ErrorCode.UNAUTHORIZED, "Please log in.");
  }

  public AccessDeniedHandler accessDeniedHandler() {
    return (req, res, ex) ->
        write(req, res, ErrorCode.FORBIDDEN, "You do not have permission to do this.");
  }

  private void write(HttpServletRequest req, HttpServletResponse res, ErrorCode code, String msg)
      throws IOException {
    res.setStatus(code.status().value());
    res.setContentType(MediaType.APPLICATION_JSON_VALUE);
    json.writeValue(
        res.getOutputStream(), ApiError.of(code, msg, req.getRequestURI(), clock.instant()));
  }
}
