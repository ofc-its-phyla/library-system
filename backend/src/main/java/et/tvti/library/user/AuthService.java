package et.tvti.library.user;

import et.tvti.library.common.BusinessException;
import et.tvti.library.common.ErrorCode;
import et.tvti.library.security.JwtService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Login, refresh and lockout rules (CLAUDE.md section 11). Wrong email and wrong password give the
 * same message so nobody can probe which emails exist.
 */
@Slf4j
@Service
public class AuthService {

  static final int MAX_FAILED_ATTEMPTS = 5;
  static final Duration LOCK_DURATION = Duration.ofMinutes(15);
  static final String BAD_CREDENTIALS = "Wrong email or password.";
  static final String LOCKED = "Too many failed logins. The account is locked for 15 minutes.";

  private final UserRepository users;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final Clock clock;

  /** Hash compared when the email is unknown, so both cases take the same time. */
  private final String dummyHash;

  public AuthService(
      UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService, Clock clock) {
    this.users = users;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.clock = clock;
    this.dummyHash = passwordEncoder.encode("timing-equaliser-not-a-password");
  }

  public record Tokens(String accessToken, String refreshToken, User user) {}

  /** noRollbackFor: a failed login must still save the failed-attempt counter. */
  @Transactional(noRollbackFor = BusinessException.class)
  public Tokens login(String rawEmail, String password) {
    String email = normaliseEmail(rawEmail);
    User user = users.findByEmail(email).orElse(null);
    if (user == null || !user.isActive()) {
      passwordEncoder.matches(password, dummyHash);
      throw new BusinessException(ErrorCode.UNAUTHORIZED, BAD_CREDENTIALS);
    }

    Instant now = clock.instant();
    if (user.isLockedAt(now)) {
      throw new BusinessException(ErrorCode.ACCOUNT_LOCKED, LOCKED);
    }

    if (!passwordEncoder.matches(password, user.getPasswordHash())) {
      int attempts = user.getFailedLoginAttempts() + 1;
      if (attempts >= MAX_FAILED_ATTEMPTS) {
        user.setFailedLoginAttempts((short) 0);
        user.setLockedUntil(now.plus(LOCK_DURATION));
        log.warn("User id {} locked after {} failed logins", user.getId(), attempts);
        throw new BusinessException(ErrorCode.ACCOUNT_LOCKED, LOCKED);
      }
      user.setFailedLoginAttempts((short) attempts);
      throw new BusinessException(ErrorCode.UNAUTHORIZED, BAD_CREDENTIALS);
    }

    user.setFailedLoginAttempts((short) 0);
    user.setLockedUntil(null);
    user.setLastLoginAt(now);
    log.info("User id {} logged in", user.getId());
    return issue(user);
  }

  @Transactional(readOnly = true)
  public Tokens refresh(String refreshToken) {
    if (refreshToken == null || refreshToken.isBlank()) {
      throw new BusinessException(ErrorCode.UNAUTHORIZED, "Please log in.");
    }
    User user =
        jwtService
            .parseRefreshToken(refreshToken)
            .flatMap(users::findById)
            .filter(u -> u.isActive() && !u.isLockedAt(clock.instant()))
            .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "Please log in."));
    return issue(user);
  }

  private Tokens issue(User user) {
    return new Tokens(
        jwtService.createAccessToken(user), jwtService.createRefreshToken(user), user);
  }

  static String normaliseEmail(String email) {
    return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
  }
}
