package et.tvti.library.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** app.jwt.* — the secret comes from JWT_SECRET and is never logged. */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
    String secret, Duration accessTtl, Duration refreshTtl, boolean cookieSecure) {

  @Override
  public String toString() {
    return "JwtProperties[accessTtl=" + accessTtl + ", refreshTtl=" + refreshTtl + "]";
  }
}
