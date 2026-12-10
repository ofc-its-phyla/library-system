package et.tvti.library.config;

import et.tvti.library.user.Role;
import et.tvti.library.user.User;
import et.tvti.library.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dev-only data (CLAUDE.md section 16). These accounts must never exist in production, so this
 * class only loads with the "dev" profile. Books, members and loans are added in later phases.
 */
@Slf4j
@Component
@Profile("dev")
@org.springframework.core.annotation.Order(1)
@RequiredArgsConstructor
public class DevDataSeeder implements ApplicationRunner {

  private final UserRepository users;
  private final PasswordEncoder passwordEncoder;

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    createIfMissing("Dev Admin", "admin@tvti.local", "Admin123!", Role.ADMIN);
    createIfMissing("Dev Librarian", "librarian@tvti.local", "Librarian123!", Role.LIBRARIAN);
  }

  private void createIfMissing(String name, String email, String password, Role role) {
    if (users.findByEmail(email).isEmpty()) {
      users.save(new User(name, email, passwordEncoder.encode(password), role));
      log.info("Dev seed: created {} account {}", role, email);
    }
  }
}
