package et.tvti.library.security;

import et.tvti.library.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/**
 * Creates and checks signed JWTs (HMAC-SHA). Access tokens (60 min) authorize API calls; refresh
 * tokens (7 days) only work on /api/auth/refresh. A "typ" claim keeps the two from being swapped.
 */
@Service
public class JwtService {

  private static final String TYPE_CLAIM = "typ";
  private static final String ACCESS = "access";
  private static final String REFRESH = "refresh";

  private final SecretKey key;
  private final JwtProperties props;
  private final Clock clock;

  public JwtService(JwtProperties props, Clock clock) {
    if (props.secret() == null || props.secret().length() < 32) {
      throw new IllegalStateException("JWT_SECRET must be set and at least 32 characters long");
    }
    this.key = Keys.hmacShaKeyFor(props.secret().getBytes(StandardCharsets.UTF_8));
    this.props = props;
    this.clock = clock;
  }

  public String createAccessToken(User user) {
    return build(user, ACCESS, props.accessTtl());
  }

  public String createRefreshToken(User user) {
    return build(user, REFRESH, props.refreshTtl());
  }

  /** User id from a valid, unexpired access token; empty if anything is wrong. */
  public Optional<Long> parseAccessToken(String token) {
    return parse(token, ACCESS);
  }

  public Optional<Long> parseRefreshToken(String token) {
    return parse(token, REFRESH);
  }

  public Duration accessTtl() {
    return props.accessTtl();
  }

  public Duration refreshTtl() {
    return props.refreshTtl();
  }

  private String build(User user, String type, Duration ttl) {
    Instant now = clock.instant();
    return Jwts.builder()
        .id(UUID.randomUUID().toString())
        .subject(user.getId().toString())
        .claim(TYPE_CLAIM, type)
        .claim("role", user.getRole().name())
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(ttl)))
        .signWith(key)
        .compact();
  }

  private Optional<Long> parse(String token, String expectedType) {
    try {
      Claims claims =
          Jwts.parser()
              .verifyWith(key)
              .clock(() -> Date.from(clock.instant()))
              .build()
              .parseSignedClaims(token)
              .getPayload();
      if (!expectedType.equals(claims.get(TYPE_CLAIM, String.class))) {
        return Optional.empty();
      }
      return Optional.of(Long.valueOf(claims.getSubject()));
    } catch (JwtException | IllegalArgumentException e) {
      return Optional.empty();
    }
  }
}
