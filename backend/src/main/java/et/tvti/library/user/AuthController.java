package et.tvti.library.user;

import et.tvti.library.security.CurrentUser;
import et.tvti.library.security.JwtProperties;
import et.tvti.library.security.JwtService;
import et.tvti.library.user.dto.LoginRequest;
import et.tvti.library.user.dto.LoginResponse;
import et.tvti.library.user.dto.UserResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

  static final String REFRESH_COOKIE = "refresh_token";
  private static final String COOKIE_PATH = "/api/auth";

  private final AuthService authService;
  private final UserService userService;
  private final UserMapper mapper;
  private final JwtService jwtService;
  private final JwtProperties jwtProperties;

  @PostMapping("/login")
  public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
    return withTokens(authService.login(request.email(), request.password()));
  }

  @PostMapping("/refresh")
  public ResponseEntity<LoginResponse> refresh(
      @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
    return withTokens(authService.refresh(refreshToken));
  }

  /** Clears the refresh cookie. The short-lived access token is dropped by the frontend. */
  @PostMapping("/logout")
  public ResponseEntity<Void> logout() {
    return ResponseEntity.noContent()
        .header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO).toString())
        .build();
  }

  @GetMapping("/me")
  @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
  public UserResponse me() {
    return userService.get(CurrentUser.get().id());
  }

  private ResponseEntity<LoginResponse> withTokens(AuthService.Tokens tokens) {
    var body =
        new LoginResponse(
            tokens.accessToken(),
            "Bearer",
            jwtService.accessTtl().toSeconds(),
            mapper.toResponse(tokens.user()));
    return ResponseEntity.ok()
        .header(
            HttpHeaders.SET_COOKIE,
            refreshCookie(tokens.refreshToken(), jwtService.refreshTtl()).toString())
        .body(body);
  }

  private ResponseCookie refreshCookie(String value, Duration maxAge) {
    return ResponseCookie.from(REFRESH_COOKIE, value)
        .httpOnly(true)
        .secure(jwtProperties.cookieSecure())
        .sameSite("Strict")
        .path(COOKIE_PATH)
        .maxAge(maxAge)
        .build();
  }
}
