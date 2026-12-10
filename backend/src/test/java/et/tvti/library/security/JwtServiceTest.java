package et.tvti.library.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import et.tvti.library.user.Role;
import et.tvti.library.user.User;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Plain unit test: no Spring, time controlled with a fixed Clock. */
class JwtServiceTest {

  static final String SECRET = "unit-test-secret-0123456789-abcdefghijklmnop";
  static final Instant T0 = Instant.parse("2026-12-10T08:00:00Z");

  JwtProperties props = new JwtProperties(SECRET, Duration.ofMinutes(60), Duration.ofDays(7), true);

  private static User user() {
    User u = new User("U", "u@tvti.local", "hash", Role.LIBRARIAN);
    ReflectionTestUtils.setField(u, "id", 42L);
    return u;
  }

  private JwtService at(Instant now) {
    return new JwtService(props, Clock.fixed(now, ZoneOffset.UTC));
  }

  @Test
  void access_token_is_valid_before_expiry() {
    String token = at(T0).createAccessToken(user());

    assertThat(at(T0.plus(Duration.ofMinutes(59))).parseAccessToken(token)).contains(42L);
  }

  @Test
  void access_token_is_rejected_after_60_minutes() {
    String token = at(T0).createAccessToken(user());

    assertThat(at(T0.plus(Duration.ofMinutes(61))).parseAccessToken(token)).isEmpty();
  }

  @Test
  void refresh_token_is_not_accepted_as_access_token_and_vice_versa() {
    JwtService jwt = at(T0);

    assertThat(jwt.parseAccessToken(jwt.createRefreshToken(user()))).isEmpty();
    assertThat(jwt.parseRefreshToken(jwt.createAccessToken(user()))).isEmpty();
  }

  @Test
  void token_signed_with_another_secret_is_rejected() {
    var other =
        new JwtService(
            new JwtProperties(
                "another-secret-0123456789-abcdefghijklmnop",
                Duration.ofMinutes(60),
                Duration.ofDays(7),
                true),
            Clock.fixed(T0, ZoneOffset.UTC));

    assertThat(at(T0).parseAccessToken(other.createAccessToken(user()))).isEmpty();
  }

  @Test
  void short_secret_is_refused_at_startup() {
    var weak = new JwtProperties("too-short", Duration.ofMinutes(60), Duration.ofDays(7), true);

    assertThatThrownBy(() -> new JwtService(weak, Clock.systemUTC()))
        .isInstanceOf(IllegalStateException.class);
  }
}
