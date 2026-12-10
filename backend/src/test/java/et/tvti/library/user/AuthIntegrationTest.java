package et.tvti.library.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** Login, lockout, refresh and role checks against real embedded PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

  static final String ADMIN = "auth-admin@tvti.local";
  static final String LIBRARIAN = "auth-librarian@tvti.local";
  static final String LOCK_ME = "auth-lock@tvti.local";
  static final String PASSWORD = "Correct-Pass-1";

  @Autowired MockMvc mvc;
  @Autowired UserRepository users;
  @Autowired PasswordEncoder encoder;

  @BeforeEach
  void users() {
    resetUser("Test Admin", ADMIN, Role.ADMIN);
    resetUser("Test Librarian", LIBRARIAN, Role.LIBRARIAN);
    resetUser("Lock Me", LOCK_ME, Role.LIBRARIAN);
  }

  private void resetUser(String name, String email, Role role) {
    User u = users.findByEmail(email).orElseGet(() -> new User(name, email, null, role));
    if (u.getPasswordHash() == null) {
      u.setPasswordHash(encoder.encode(PASSWORD));
    }
    u.setActive(true);
    u.setFailedLoginAttempts((short) 0);
    u.setLockedUntil(null);
    users.save(u);
  }

  private MvcResult login(String email, String password) throws Exception {
    return mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
        .andReturn();
  }

  private String tokenFor(String email) throws Exception {
    return JsonPath.read(
        login(email, PASSWORD).getResponse().getContentAsString(), "$.accessToken");
  }

  @Test
  void login_with_correct_password_returns_access_token_and_refresh_cookie() throws Exception {
    mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"Auth-Admin@TVTI.local\",\"password\":\"" + PASSWORD + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").isNotEmpty())
        .andExpect(jsonPath("$.tokenType").value("Bearer"))
        .andExpect(jsonPath("$.expiresIn").value(3600))
        .andExpect(jsonPath("$.user.email").value(ADMIN))
        .andExpect(jsonPath("$.user.role").value("ADMIN"))
        .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
        .andExpect(cookie().httpOnly("refresh_token", true))
        .andExpect(cookie().secure("refresh_token", true))
        .andExpect(cookie().path("refresh_token", "/api/auth"))
        .andExpect(header().string("Set-Cookie", containsString("SameSite=Strict")));
  }

  @Test
  void login_fails_with_wrong_password() throws Exception {
    mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + ADMIN + "\",\"password\":\"wrong-password\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
        .andExpect(jsonPath("$.message").value("Wrong email or password."))
        .andExpect(jsonPath("$.path").value("/api/auth/login"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty());
  }

  @Test
  void login_fails_with_unknown_email_using_the_same_message() throws Exception {
    mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody@tvti.local\",\"password\":\"whatever-1\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("Wrong email or password."));
  }

  @Test
  void login_with_invalid_body_returns_validation_failed() throws Exception {
    mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"not-an-email\",\"password\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void account_is_locked_after_5_failed_logins_even_with_the_right_password() throws Exception {
    for (int i = 0; i < 4; i++) {
      assertThat(login(LOCK_ME, "wrong-password").getResponse().getStatus()).isEqualTo(401);
    }
    MvcResult fifth = login(LOCK_ME, "wrong-password");
    MvcResult correct = login(LOCK_ME, PASSWORD);

    assertThat(fifth.getResponse().getStatus()).isEqualTo(423);
    assertThat(JsonPath.<String>read(fifth.getResponse().getContentAsString(), "$.code"))
        .isEqualTo("ACCOUNT_LOCKED");
    assertThat(correct.getResponse().getStatus()).isEqualTo(423);
    assertThat(JsonPath.<String>read(correct.getResponse().getContentAsString(), "$.code"))
        .isEqualTo("ACCOUNT_LOCKED");
    assertThat(users.findByEmail(LOCK_ME).orElseThrow().getLockedUntil()).isNotNull();
  }

  @Test
  void librarian_gets_403_on_admin_only_endpoint() throws Exception {
    mvc.perform(get("/api/users").header("Authorization", "Bearer " + tokenFor(LIBRARIAN)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"))
        .andExpect(jsonPath("$.path").value("/api/users"));
  }

  @Test
  void anonymous_gets_401_on_admin_only_endpoint() throws Exception {
    mvc.perform(get("/api/users"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void invalid_token_is_treated_as_anonymous() throws Exception {
    mvc.perform(get("/api/auth/me").header("Authorization", "Bearer not-a-real-token"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void admin_can_list_users_with_pagination() throws Exception {
    mvc.perform(get("/api/users").header("Authorization", "Bearer " + tokenFor(ADMIN)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isArray())
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(20))
        .andExpect(jsonPath("$.totalElements").isNumber());
  }

  @Test
  void me_returns_the_logged_in_user() throws Exception {
    mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenFor(LIBRARIAN)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value(LIBRARIAN))
        .andExpect(jsonPath("$.role").value("LIBRARIAN"));
  }

  @Test
  void disabled_user_loses_access_with_an_existing_token() throws Exception {
    String token = tokenFor(LIBRARIAN);
    User u = users.findByEmail(LIBRARIAN).orElseThrow();
    u.setActive(false);
    users.save(u);

    mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void refresh_cookie_returns_a_new_access_token() throws Exception {
    Cookie refresh = login(ADMIN, PASSWORD).getResponse().getCookie("refresh_token");

    mvc.perform(post("/api/auth/refresh").cookie(refresh))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").isNotEmpty())
        .andExpect(cookie().exists("refresh_token"));
  }

  @Test
  void refresh_is_rejected_for_a_disabled_user() throws Exception {
    Cookie refresh = login(LIBRARIAN, PASSWORD).getResponse().getCookie("refresh_token");
    User u = users.findByEmail(LIBRARIAN).orElseThrow();
    u.setActive(false);
    users.save(u);

    mvc.perform(post("/api/auth/refresh").cookie(refresh))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void refresh_is_rejected_for_a_locked_user() throws Exception {
    Cookie refresh = login(LOCK_ME, PASSWORD).getResponse().getCookie("refresh_token");
    for (int i = 0; i < 5; i++) {
      login(LOCK_ME, "wrong-password");
    }

    mvc.perform(post("/api/auth/refresh").cookie(refresh)).andExpect(status().isUnauthorized());
  }

  @Test
  void refresh_without_cookie_returns_401() throws Exception {
    mvc.perform(post("/api/auth/refresh"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void access_token_cannot_be_used_as_refresh_token() throws Exception {
    mvc.perform(post("/api/auth/refresh").cookie(new Cookie("refresh_token", tokenFor(ADMIN))))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void logout_clears_the_refresh_cookie() throws Exception {
    mvc.perform(post("/api/auth/logout"))
        .andExpect(status().isNoContent())
        .andExpect(cookie().maxAge("refresh_token", 0));
  }
}
