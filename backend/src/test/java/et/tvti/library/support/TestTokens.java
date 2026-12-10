package et.tvti.library.support;

import et.tvti.library.security.JwtService;
import et.tvti.library.user.Role;
import et.tvti.library.user.User;
import et.tvti.library.user.UserRepository;
import org.springframework.stereotype.Component;

/** Creates (once) a test user per role and returns a valid access token, skipping BCrypt login. */
@Component
public class TestTokens {

  private final UserRepository users;
  private final JwtService jwt;

  public TestTokens(UserRepository users, JwtService jwt) {
    this.users = users;
    this.jwt = jwt;
  }

  public String bearer(Role role) {
    String email = "tokens-" + role.name().toLowerCase() + "@tvti.local";
    User user =
        users
            .findByEmail(email)
            .orElseGet(() -> users.save(new User("Token " + role, email, "not-used", role)));
    return "Bearer " + jwt.createAccessToken(user);
  }
}
